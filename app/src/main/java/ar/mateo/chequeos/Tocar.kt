package ar.mateo.chequeos

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Recibe el toque en una fila del widget. No muestra nada: anota y se cierra, o abre Chequeos. */
class Tocar : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val i = intent
        val t = i.getStringExtra("t") ?: ""
        val id = i.getStringExtra("id") ?: ""
        val hecho = i.getBooleanExtra("hecho", false)
        val pide = i.getStringExtra("pide") ?: ""
        if (t == "item" && id.isNotEmpty() && !hecho && pide.isEmpty() && Datos.clave(this).isNotEmpty()) {
            val f = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = TimeZone.getTimeZone("America/Argentina/Buenos_Aires") }
            Datos.marcarLocal(this, id, f.format(Date()))
            Widget.pintarTodos(this)
            Trabajo.marcar(this, id)
        } else {
            // ya hecho, pide nota u horarios, o es el nombre de una lista: se ve y se cambia en la app
            runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Api.URL_APP)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
        finish()
        overridePendingTransition(0, 0)
    }
}
