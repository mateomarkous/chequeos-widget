package ar.mateo.chequeos

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Habla con «Chequeos Widget» (Apps Script). Solo contesta si va la clave de Ajustes de Chequeos. */
object Api {
    const val URL_API = "https://script.google.com/macros/s/AKfycbxyrtZmArCjZsGB_Wkoob7vmABVRTPxY8qonf4DOk9xLMNOOYtWk9V2Vc4DJ0zuNzc0Pg/exec"
    const val URL_APP = "https://mateomarkous.github.io/chequeos/"
    private val CLAVE_OK = Regex("^[A-Za-z0-9_-]{24,64}$")

    fun claveValida(k: String) = CLAVE_OK.matches(k)

    /** op = null → lo de hoy; op = "marcar" → anota [item] con la hora de ahora y devuelve lo de hoy. */
    fun pedir(clave: String, op: String? = null, item: String? = null): JSONObject {
        val q = StringBuilder(URL_API).append("?k=").append(URLEncoder.encode(clave, "UTF-8"))
        if (op != null) q.append("&op=").append(op)
        if (item != null) q.append("&item=").append(URLEncoder.encode(item, "UTF-8"))
        var u = URL(q.toString())
        var saltos = 0
        while (true) {
            val c = u.openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            c.connectTimeout = 15000
            c.readTimeout = 30000
            try {
                val code = c.responseCode
                if (code in 300..399) {
                    val loc = c.getHeaderField("Location") ?: throw IOException("sin destino")
                    val sig = URL(u, loc)
                    if (sig.protocol != "https" || ++saltos > 5) throw IOException("redirección rara")
                    u = sig
                    continue
                }
                if (code != 200) throw IOException("HTTP $code")
                val body = c.inputStream.bufferedReader().use { it.readText() }
                return JSONObject(body)
            } finally {
                c.disconnect()
            }
        }
    }
}
