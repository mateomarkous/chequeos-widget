package ar.mateo.chequeos

import android.content.Context
import org.json.JSONObject

/** Lo que el widget guarda en el celular: la clave y la última foto de «hoy». */
object Datos {
    private fun p(c: Context) = c.getSharedPreferences("chq", Context.MODE_PRIVATE)

    fun clave(c: Context) = p(c).getString("clave", "") ?: ""
    fun setClave(c: Context, k: String) = p(c).edit().putString("clave", k).putString("error", "").apply()

    fun estado(c: Context): JSONObject? = p(c).getString("estado", null)?.let { runCatching { JSONObject(it) }.getOrNull() }
    fun guardar(c: Context, j: JSONObject) = p(c).edit().putString("estado", j.toString()).putString("error", "").apply()

    /** "" = todo bien · "clave" = la clave ya no sirve · "red" = sin conexión · otro = error del servidor */
    fun error(c: Context) = p(c).getString("error", "") ?: ""
    fun setError(c: Context, e: String) = p(c).edit().putString("error", e).apply()

    /** Marca en el celular al instante (después llega lo de la planilla). */
    fun marcarLocal(c: Context, itemId: String, hora: String) {
        val j = estado(c) ?: return
        val filas = j.optJSONArray("filas") ?: return
        var lista: JSONObject? = null
        for (i in 0 until filas.length()) {
            val f = filas.getJSONObject(i)
            if (f.optString("t") == "lista") lista = f
            if (f.optString("t") == "item" && f.optString("id") == itemId && !f.optBoolean("hecho")) {
                f.put("hecho", true); f.put("hora", hora); f.put("nota", "")
                lista?.put("hechos", lista.optInt("hechos") + 1)
                j.put("hechos", j.optInt("hechos") + 1)
                break
            }
        }
        guardar(c, j)
    }
}
