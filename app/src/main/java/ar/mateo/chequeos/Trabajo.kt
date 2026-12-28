package ar.mateo.chequeos

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

/** Trae lo de hoy o anota una cosa. Corre solo cuando hace falta (nada queda andando en segundo plano). */
class Trabajo(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        val c = applicationContext
        val k = Datos.clave(c)
        if (k.isEmpty()) { Widget.pintarTodos(c); return Result.success() }
        val item = inputData.getString("item")
        return try {
            val j = if (item != null) Api.pedir(k, "marcar", item) else Api.pedir(k)
            if (j.optBoolean("ok")) Datos.guardar(c, j) else Datos.setError(c, j.optString("error", "error"))
            Widget.pintarTodos(c)
            Result.success()
        } catch (e: Exception) {
            Datos.setError(c, "red")
            Widget.pintarTodos(c)
            // una cosa marcada sin señal se vuelve a mandar sola cuando vuelve la conexión
            if (item != null && runAttemptCount < 8) Result.retry() else Result.success()
        }
    }

    companion object {
        private val conRed = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        fun actualizar(c: Context) {
            val r = OneTimeWorkRequestBuilder<Trabajo>().setConstraints(conRed).build()
            WorkManager.getInstance(c).enqueueUniqueWork("actualizar", ExistingWorkPolicy.KEEP, r)
        }

        fun marcar(c: Context, item: String) {
            val r = OneTimeWorkRequestBuilder<Trabajo>()
                .setInputData(workDataOf("item" to item))
                .setConstraints(conRed)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 20, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(c).enqueueUniqueWork("marcar-$item", ExistingWorkPolicy.KEEP, r)
        }
    }
}
