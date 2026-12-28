package ar.mateo.chequeos

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.net.Uri
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * El ícono con la fecha es un acceso directo fijado en la pantalla de inicio («hoy»).
 * Una vez por día (alarma de medianoche, sin nada andando de fondo) se le cambia la imagen.
 * Usar un acceso directo y no 31 íconos de la app evita que el launcher lo saque del inicio cada noche.
 */
object Hoy {
    const val URL_APP = "https://mateomarkous.github.io/chequeos/"
    const val ID = "hoy"
    const val ACCION_MEDIANOCHE = "ar.mateo.chequeos.MEDIANOCHE"
    const val ACCION_FIJADO = "ar.mateo.chequeos.FIJADO"
    private const val PREFS = "hoy"

    private fun hoyTxt() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
    private fun sm(c: Context) = c.getSystemService(ShortcutManager::class.java)
    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun info(c: Context): ShortcutInfo {
        val abrir = Intent(Intent.ACTION_VIEW).setClass(c, Abrir::class.java).putExtra("atajo", true)
        return ShortcutInfo.Builder(c, ID)
            .setShortLabel("Chequeos")
            .setLongLabel("Chequeos de hoy")
            .setIcon(Icon.createWithAdaptiveBitmap(Icono.dibujar(c)))
            .setIntent(abrir)
            .build()
    }

    fun fijado(c: Context): Boolean = try {
        sm(c)?.pinnedShortcuts?.any { it.id == ID && it.isEnabled } == true
    } catch (e: Exception) { false }

    fun sePuedeFijar(c: Context) = sm(c)?.isRequestPinShortcutSupported == true

    /** Abre el cartel de Android «Agregar a la pantalla de inicio». */
    fun fijar(c: Context): Boolean {
        val m = sm(c) ?: return false
        if (!m.isRequestPinShortcutSupported) return false
        val aviso = PendingIntent.getBroadcast(
            c, 2, Intent(c, Medianoche::class.java).setAction(ACCION_FIJADO),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return m.requestPinShortcut(info(c), aviso.intentSender)
    }

    /** Si cambió el día, le pone la imagen nueva. [forzar] la pone igual. */
    fun actualizar(c: Context, forzar: Boolean = false) {
        if (!fijado(c)) return
        val hoy = hoyTxt()
        if (!forzar && prefs(c).getString("dia", "") == hoy) return
        val ok = try { sm(c)?.updateShortcuts(listOf(info(c))) == true } catch (e: Exception) { false }
        if (ok) prefs(c).edit().putString("dia", hoy).apply()
    }

    fun marcarHoy(c: Context) = prefs(c).edit().putString("dia", hoyTxt()).apply()

    /** Una sola alarma, pasada la medianoche. No despierta el celu: si está dormido, se cambia cuando lo prendés. */
    fun programar(c: Context) {
        val pi = PendingIntent.getBroadcast(
            c, 1, Intent(c, Medianoche::class.java).setAction(ACCION_MEDIANOCHE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        if (!fijado(c)) { am.cancel(pi); return }
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 5); set(Calendar.MILLISECOND, 0)
        }
        am.setAndAllowWhileIdle(AlarmManager.RTC, cal.timeInMillis, pi)
    }

    /** Abre tu Chequeos instalado (pantalla completa). Si no está instalado, lo abre en Chrome. */
    fun abrirChequeos(c: Context) {
        val i = Intent(Intent.ACTION_VIEW, Uri.parse(URL_APP))
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val lista = buscar(c, i)
        val instalada = lista.firstOrNull { it.activityInfo.packageName.startsWith("org.chromium.webapk") }
        when {
            instalada != null -> i.setClassName(instalada.activityInfo.packageName, instalada.activityInfo.name)
            lista.any { it.activityInfo.packageName == "com.android.chrome" } -> i.setPackage("com.android.chrome")
        }
        try { c.startActivity(i) } catch (e: Exception) {
            c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(URL_APP)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    /** ¿Está tu Chequeos instalado desde el link? */
    fun chequeosInstalado(c: Context): Boolean {
        val i = Intent(Intent.ACTION_VIEW, Uri.parse(URL_APP)).addCategory(Intent.CATEGORY_BROWSABLE)
        return buscar(c, i).any { it.activityInfo.packageName.startsWith("org.chromium.webapk") }
    }

    @Suppress("DEPRECATION")
    private fun buscar(c: Context, i: Intent): List<ResolveInfo> = try {
        c.packageManager.queryIntentActivities(i, PackageManager.MATCH_ALL)
    } catch (e: Exception) { emptyList() }
}
