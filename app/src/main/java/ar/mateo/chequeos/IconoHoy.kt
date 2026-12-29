package ar.mateo.chequeos

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.os.Bundle
import android.widget.RemoteViews

/**
 * v6: el ícono con la fecha es un widget de 1×1 que se ve como un ícono de app (dibujo + nombre «Chequeos»).
 * Así Samsung no le pone el loguito de la app en la esquina, que sí les pone a los accesos directos,
 * y no desaparece del inicio (como pasaría cambiando el ícono de la app cada noche).
 * Se redibuja solo a medianoche (Medianoche.kt) y al tocarlo. No usa internet ni corre de fondo.
 */
class IconoHoy : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) { ids.forEach { pintar(c, m, it) }; Hoy.programar(c) }
    override fun onAppWidgetOptionsChanged(c: Context, m: AppWidgetManager, id: Int, o: Bundle) = pintar(c, m, id)
    override fun onEnabled(c: Context) = Hoy.programar(c)
    override fun onDisabled(c: Context) = Hoy.programar(c)

    companion object {
        fun ids(c: Context): IntArray = try {
            AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c, IconoHoy::class.java))
        } catch (e: Exception) { IntArray(0) }

        fun hay(c: Context) = ids(c).isNotEmpty()

        fun pintarTodos(c: Context) {
            val m = AppWidgetManager.getInstance(c)
            ids(c).forEach { pintar(c, m, it) }
        }

        /** Pide a la pantalla de inicio que agregue el ícono (Android muestra su cartel). */
        fun fijar(c: Context): Boolean {
            val m = AppWidgetManager.getInstance(c)
            if (!m.isRequestPinAppWidgetSupported) return false
            return m.requestPinAppWidget(ComponentName(c, IconoHoy::class.java), null, null)
        }

        private fun pintar(c: Context, m: AppWidgetManager, id: Int) {
            val dm = c.resources.displayMetrics
            val o = try { m.getAppWidgetOptions(id) } catch (e: Exception) { Bundle() }
            // v6.1: Samsung informa la celda más chica de lo que es (el ícono salía ~30 % chico).
            // La celda es por lo menos el ancho de la pantalla (en vertical) / 5 columnas;
            // si la pantalla de inicio informa una celda más ancha, se usa esa.
            val pantalla = minOf(dm.widthPixels, dm.heightPixels).toFloat()
            val informada = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) * dm.density
            val celda = maxOf(pantalla / 5f, informada).coerceAtMost(pantalla / 3f)
            // los íconos de Samsung ocupan ~73,5 % del ancho de la celda (medido en la captura de Mateo: 159 de 216 px)
            val lado = (celda * 0.735f).toInt()

            val v = RemoteViews(c.packageName, R.layout.icono_hoy)
            v.setImageViewBitmap(R.id.icono, recortado(c, lado))
            v.setContentDescription(R.id.icono, "Chequeos, hoy ${Icono.dia()} de ${Icono.mes().lowercase()}")
            val abrir = Intent(c, Abrir::class.java).putExtra("atajo", true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            v.setOnClickPendingIntent(R.id.raiz, PendingIntent.getActivity(c, 7, abrir, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            try { m.updateAppWidget(id, v) } catch (e: Exception) { }
        }

        /** El dibujo del día recortado como los íconos de Samsung (cuadrado de puntas redondeadas). */
        private fun recortado(c: Context, lado: Int): Bitmap {
            // el dibujo es de 108 unidades y lo visible de un ícono son las 72 del centro
            val n = (lado * 108f / 72f).toInt()
            val todo = Icono.dibujar(c, n = n)
            val corte = (n * 18f / 108f).toInt()
            val b = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888)
            val cv = Canvas(b)
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            val r = lado * 0.30f
            cv.drawRoundRect(RectF(0f, 0f, lado.toFloat(), lado.toFloat()), r, r, p)
            p.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            cv.drawBitmap(todo, -corte.toFloat(), -corte.toFloat(), p)
            todo.recycle()
            return b
        }
    }
}
