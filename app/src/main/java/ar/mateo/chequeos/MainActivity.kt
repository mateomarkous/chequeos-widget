package ar.mateo.chequeos

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.concurrent.thread

/** Pantalla para conectar el widget con la clave de Ajustes de Chequeos. */
class MainActivity : Activity() {
    private lateinit var estado: TextView
    private lateinit var campo: EditText
    private lateinit var conectar: Button

    private fun dp(x: Int) = (x * resources.displayMetrics.density).toInt()
    private fun col(id: Int) = getColor(id)

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val raiz = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(28), dp(20), dp(28)) }

        raiz.addView(TextView(this).apply {
            text = "Chequeos Widget"; textSize = 28f; setTypeface(typeface, Typeface.BOLD); setTextColor(col(R.color.tinta))
        })
        raiz.addView(texto("Pone en la pantalla de inicio lo que te toca hoy. Tocás una cosa y queda anotada en tu planilla, igual que en la app.", 15f, R.color.suave).apply { setPadding(0, dp(6), 0, dp(18)) })

        // tarjeta de conexión
        val t1 = tarjeta()
        t1.addView(titulo("1. Conectar"))
        estado = texto("", 14f, R.color.suave).apply { setPadding(0, dp(4), 0, dp(12)) }
        t1.addView(estado)
        campo = EditText(this).apply {
            hint = "Pegá acá tu clave"; isSingleLine = true; textSize = 15f
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            setTextColor(col(R.color.tinta)); setHintTextColor(col(R.color.suave))
            background = getDrawable(R.drawable.bg_campo); setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        t1.addView(campo, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        val fila = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(10), 0, 0) }
        fila.addView(boton("Pegar", false) { pegar() }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(8) })
        conectar = boton("Conectar", true) { probar(campo.text.toString().trim()) }
        fila.addView(conectar, LinearLayout.LayoutParams(0, dp(48), 1f))
        t1.addView(fila)
        t1.addView(texto("La clave la creás en Chequeos → Ajustes → Widget del celular. Si tocás «Conectar» ahí, se abre esta app con la clave puesta.", 13f, R.color.suave).apply { setPadding(0, dp(12), 0, 0) })
        raiz.addView(t1)

        // tarjeta del widget
        val t2 = tarjeta()
        t2.addView(titulo("2. Poner el widget"))
        t2.addView(texto("Mantené apretado un lugar vacío de la pantalla de inicio → Widgets → Chequeos Widget. O tocá el botón:", 14f, R.color.suave).apply { setPadding(0, dp(4), 0, dp(12)) })
        t2.addView(boton("Agregar a la pantalla de inicio", true) { fijar() }, LinearLayout.LayoutParams(MATCH_PARENT, dp(48)))
        raiz.addView(t2)

        val t3 = tarjeta()
        t3.addView(titulo("Cómo funciona"))
        t3.addView(texto("• Tocá una cosa pendiente y queda anotada con la hora.\n• Las que ya hiciste, las que piden nota y las alarmas con horarios se abren en Chequeos.\n• Se actualiza solo cada media hora y cuando tocás ↻. No queda nada andando en segundo plano.", 14f, R.color.suave).apply { setPadding(0, dp(6), 0, dp(12)); setLineSpacing(0f, 1.25f) })
        t3.addView(boton("Abrir Chequeos", false) { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Api.URL_APP))) }, LinearLayout.LayoutParams(MATCH_PARENT, dp(48)))
        raiz.addView(t3)

        setContentView(ScrollView(this).apply { addView(raiz); isFillViewport = true })
        mostrarEstado()
        leerLink(intent)
    }

    override fun onNewIntent(i: Intent) { super.onNewIntent(i); setIntent(i); leerLink(i) }

    private fun leerLink(i: Intent?) {
        val d = i?.data ?: return
        if (d.scheme == "chequeos" && d.host == "conectar") {
            val k = d.getQueryParameter("k") ?: ""
            if (Api.claveValida(k)) { campo.setText(k); probar(k) }
        }
    }

    private fun mostrarEstado() {
        val k = Datos.clave(this)
        val j = Datos.estado(this)
        estado.text = when {
            k.isEmpty() -> "Todavía no está conectado."
            Datos.error(this) == "clave" -> "La clave cambió en Chequeos. Volvé a conectarlo."
            j != null -> "Conectado ✓  Hoy: ${j.optInt("hechos")} de ${j.optInt("total")}."
            else -> "Conectado ✓"
        }
        if (k.isNotEmpty() && campo.text.isEmpty()) campo.setText(k)
    }

    private fun pegar() {
        val cm = getSystemService(ClipboardManager::class.java)
        val t = cm?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()?.trim() ?: ""
        if (t.isEmpty()) { estado.text = "No hay nada copiado. Copiá la clave en Chequeos → Ajustes."; return }
        campo.setText(t)
    }

    private fun probar(k: String) {
        if (!Api.claveValida(k)) { estado.text = "Esa clave no parece completa. Copiala de nuevo en Chequeos → Ajustes."; return }
        estado.text = "Probando…"; conectar.isEnabled = false
        thread {
            val msj = try {
                val j = Api.pedir(k)
                if (j.optBoolean("ok")) {
                    Datos.setClave(this, k); Datos.guardar(this, j)
                    "Conectado ✓  Hoy: ${j.optInt("hechos")} de ${j.optInt("total")}."
                } else if (j.optString("error") == "clave") "La clave no coincide. Tocá «Conectar» en Chequeos → Ajustes y probá de nuevo."
                else "La planilla contestó con un error. Probá de nuevo en un rato."
            } catch (e: Exception) { "No hay conexión. Probá de nuevo cuando tengas señal." }
            runOnUiThread { estado.text = msj; conectar.isEnabled = true; Widget.pintarTodos(this) }
        }
    }

    private fun fijar() {
        val m = AppWidgetManager.getInstance(this)
        if (m.isRequestPinAppWidgetSupported) m.requestPinAppWidget(ComponentName(this, Widget::class.java), null, null)
        else estado.text = "Tu pantalla de inicio no deja agregarlo desde acá: hacelo desde Widgets."
    }

    // ---- piezas de la pantalla ----
    private fun tarjeta() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = getDrawable(R.drawable.bg_tarjeta)
        setPadding(dp(18), dp(16), dp(18), dp(18)); elevation = dp(2).toFloat()
        layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { bottomMargin = dp(14) }
    }
    private fun titulo(t: String) = TextView(this).apply { text = t; textSize = 17f; setTypeface(typeface, Typeface.BOLD); setTextColor(col(R.color.tinta)) }
    private fun texto(t: String, tam: Float, c: Int) = TextView(this).apply { text = t; textSize = tam; setTextColor(col(c)) }
    private fun boton(t: String, pri: Boolean, f: () -> Unit) = Button(this).apply {
        text = t; isAllCaps = false; textSize = 15f; setTypeface(typeface, Typeface.BOLD); gravity = Gravity.CENTER
        setTextColor(col(if (pri) R.color.acentoTinta else R.color.tinta))
        background = getDrawable(if (pri) R.drawable.bg_pri else R.drawable.bg_fila)
        stateListAnimator = null; elevation = if (pri) dp(2).toFloat() else 0f
        setOnClickListener { f() }
    }
}
