package ar.mateo.chequeos

import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import org.json.JSONObject

class FilasService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory = Fabrica(applicationContext)
}

private class Fabrica(val c: Context) : RemoteViewsService.RemoteViewsFactory {
    private var filas = listOf<JSONObject>()

    override fun onCreate() {}
    override fun onDestroy() {}
    override fun onDataSetChanged() {
        val j = if (Datos.clave(c).isEmpty()) null else Datos.estado(c)
        val a = j?.optJSONArray("filas")
        filas = if (a == null) emptyList() else (0 until a.length()).map { a.getJSONObject(it) }
    }
    override fun getCount() = filas.size
    override fun getViewTypeCount() = 2
    override fun getItemId(p: Int) = p.toLong()
    override fun hasStableIds() = false
    override fun getLoadingView(): RemoteViews? = null

    override fun getViewAt(p: Int): RemoteViews {
        val f = filas.getOrNull(p) ?: return RemoteViews(c.packageName, R.layout.fila_lista)
        val relleno = Intent().putExtra("t", f.optString("t")).putExtra("id", f.optString("id"))
        if (f.optString("t") == "lista") {
            val v = RemoteViews(c.packageName, R.layout.fila_lista)
            v.setTextViewText(R.id.nombre, f.optString("texto"))
            v.setTextViewText(R.id.cuenta, "${f.optInt("hechos")}/${f.optInt("total")}")
            v.setOnClickFillInIntent(R.id.fila, relleno)
            return v
        }
        val v = RemoteViews(c.packageName, R.layout.fila_item)
        val hecho = f.optBoolean("hecho")
        val pide = f.optString("pide")
        v.setTextViewText(R.id.texto, f.optString("texto"))
        v.setImageViewResource(R.id.chk, if (hecho) R.drawable.chk_hecho else if (pide.isNotEmpty()) R.drawable.chk_mano else R.drawable.chk_pend)
        // solo se muestran los horarios de alarma; otras notas quedan en la app (privacidad en la pantalla de inicio)
        val det = when {
            hecho -> "a las " + f.optString("hora") + (if (pide == "hora" && f.optString("nota").isNotEmpty()) " · para " + f.optString("nota") else "")
            pide == "hora" -> "Tocá para anotar los horarios en la app"
            pide.isNotEmpty() -> "Se anota en la app, con nota"
            else -> ""
        }
        v.setTextViewText(R.id.detalle, det)
        v.setViewVisibility(R.id.detalle, if (det.isEmpty()) View.GONE else View.VISIBLE)
        relleno.putExtra("hecho", hecho).putExtra("pide", pide)
        v.setOnClickFillInIntent(R.id.fila, relleno)
        return v
    }
}
