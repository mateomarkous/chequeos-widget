package ar.mateo.chequeos

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews

/** Widget «Chequeos de hoy». Se actualiza cada 30 min (lo decide Android), al tocar ↻ y al marcar algo. */
class Widget : AppWidgetProvider() {

    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        pintar(c, m, ids)
        Trabajo.actualizar(c)
    }

    override fun onReceive(c: Context, i: Intent) {
        super.onReceive(c, i)
        if (i.action == ACCION_ACTUALIZAR) { Trabajo.actualizar(c); pintarTodos(c, cargando = true) }
    }

    companion object {
        const val ACCION_ACTUALIZAR = "ar.mateo.chequeos.ACTUALIZAR"

        fun pintarTodos(c: Context, cargando: Boolean = false) {
            val m = AppWidgetManager.getInstance(c)
            val ids = m.getAppWidgetIds(ComponentName(c, Widget::class.java))
            if (ids.isEmpty()) return
            pintar(c, m, ids, cargando)
            m.notifyAppWidgetViewDataChanged(ids, R.id.lista)
        }

        private fun pintar(c: Context, m: AppWidgetManager, ids: IntArray, cargando: Boolean = false) {
            val clave = Datos.clave(c)
            val j = Datos.estado(c)
            val err = Datos.error(c)
            for (id in ids) {
                val v = RemoteViews(c.packageName, R.layout.widget)
                val titulo: String
                var sub: String
                var vacio: String
                if (clave.isEmpty()) {
                    titulo = "Chequeos"; sub = "Sin conectar"; vacio = "Tocá acá para conectar el widget"
                } else if (j == null) {
                    titulo = "Hoy"; sub = if (err == "red") "Sin conexión" else "Cargando…"; vacio = if (err == "clave") "La clave cambió. Tocá acá para conectarlo de nuevo" else "Cargando…"
                } else {
                    val total = j.optInt("total"); val hechos = j.optInt("hechos")
                    titulo = if (total > 0) "Hoy · $hechos de $total" else "Hoy"
                    val fer = j.optString("feriado")
                    val leido = j.optString("leido")
                    sub = j.optString("titulo").replaceFirstChar { it.uppercase() } + (if (fer.isNotEmpty()) " · $fer" else "") +
                        (if (leido.length >= 16) " · " + leido.substring(11, 16) else "")
                    vacio = "Hoy no te toca nada"
                }
                when {
                    clave.isEmpty() -> {}
                    err == "clave" -> sub = "La clave cambió · tocá para conectar"
                    err == "red" && j != null -> sub += " · sin señal"
                    err.isNotEmpty() && err != "red" -> sub = "No se pudo actualizar"
                }
                if (cargando) sub = "Actualizando…"
                v.setTextViewText(R.id.titulo, titulo)
                v.setTextViewText(R.id.sub, sub)
                v.setTextViewText(R.id.vacio, vacio)

                // la lista
                val adapter = Intent(c, FilasService::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                adapter.data = Uri.parse(adapter.toUri(Intent.URI_INTENT_SCHEME))
                v.setRemoteAdapter(R.id.lista, adapter)
                v.setEmptyView(R.id.lista, R.id.vacio)
                v.setPendingIntentTemplate(R.id.lista, PendingIntent.getActivity(c, 1,
                    Intent(c, Tocar::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE))

                // ↻ y cabecera
                v.setOnClickPendingIntent(R.id.btn_act, PendingIntent.getBroadcast(c, 2,
                    Intent(c, Widget::class.java).setAction(ACCION_ACTUALIZAR),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                val abrir = if (clave.isEmpty() || err == "clave") abrirConfig(c) else abrirApp(c)
                v.setOnClickPendingIntent(R.id.cabeza, abrir)
                v.setOnClickPendingIntent(R.id.vacio, abrir)
                v.setViewVisibility(R.id.btn_act, if (clave.isEmpty()) View.GONE else View.VISIBLE)
                m.updateAppWidget(id, v)
            }
        }

        fun abrirApp(c: Context): PendingIntent = PendingIntent.getActivity(c, 3,
            Intent(Intent.ACTION_VIEW, Uri.parse(Api.URL_APP)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        private fun abrirConfig(c: Context): PendingIntent = PendingIntent.getActivity(c, 4,
            Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
}
