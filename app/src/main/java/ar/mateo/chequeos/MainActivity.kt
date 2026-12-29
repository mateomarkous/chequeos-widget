package ar.mateo.chequeos

import android.app.Activity
import android.graphics.Outline
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.ViewOutlineProvider
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Pantalla para poner el ícono con la fecha en el inicio. Se abre la primera vez o manteniendo apretado el ícono de la app. */
class MainActivity : Activity() {
    private lateinit var estado: TextView
    private lateinit var poner: Button
    private lateinit var muestra: ImageView

    private fun dp(x: Int) = (x * resources.displayMetrics.density).toInt()
    private fun col(id: Int) = getColor(id)

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val raiz = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(28), dp(20), dp(28)) }

        raiz.addView(TextView(this).apply {
            text = "Chequeos"; textSize = 28f; setTypeface(typeface, Typeface.BOLD); setTextColor(col(R.color.tinta))
        })
        raiz.addView(texto("Un ícono para tu pantalla de inicio que muestra la fecha de hoy, como el del calendario. Al tocarlo se abre tu Chequeos de siempre.", 15f, R.color.suave).apply { setPadding(0, dp(6), 0, dp(18)) })

        val t1 = tarjeta()
        t1.gravity = Gravity.CENTER_HORIZONTAL
        muestra = ImageView(this).apply {
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(v: View, o: Outline) { o.setRoundRect(0, 0, v.width, v.height, v.width * 0.28f) }
            }
            clipToOutline = true; elevation = dp(3).toFloat()
        }
        t1.addView(muestra, LinearLayout.LayoutParams(dp(96), dp(96)).apply { topMargin = dp(6); bottomMargin = dp(14) })
        estado = texto("", 14f, R.color.suave).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(14)) }
        t1.addView(estado, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        poner = boton("Poner en la pantalla de inicio", true) { ponerIcono() }
        t1.addView(poner, LinearLayout.LayoutParams(MATCH_PARENT, dp(48)))
        raiz.addView(t1)

        val t2 = tarjeta()
        t2.addView(titulo("Cómo funciona"))
        t2.addView(texto("• El número cambia solo pasada la medianoche. Si el celu está dormido, cambia cuando lo prendés.\n• No queda nada andando en segundo plano.\n• Abre tu Chequeos instalado, a pantalla completa.\n• El ícono viejo de Chequeos (el del check solo) sacalo del inicio con «Quitar», sin desinstalarlo: este lo usa para abrirse.\n• Si tu pantalla de inicio no muestra el cartel, mantené apretado un lugar vacío → Widgets → Chequeos.", 14f, R.color.suave).apply { setPadding(0, dp(6), 0, dp(12)); setLineSpacing(0f, 1.25f) })
        t2.addView(boton("Abrir Chequeos", false) { startActivity(android.content.Intent(this, Abrir::class.java).putExtra("atajo", true)) }, LinearLayout.LayoutParams(MATCH_PARENT, dp(48)))
        raiz.addView(t2)

        setContentView(ScrollView(this).apply { addView(raiz); isFillViewport = true })
    }

    override fun onResume() {
        super.onResume()
        muestra.setImageBitmap(Icono.dibujar(this, n = dp(96)))
        Hoy.actualizar(this)
        IconoHoy.pintarTodos(this)
        Hoy.programar(this)
        mostrarEstado()
    }

    private fun mostrarEstado() {
        val fijo = IconoHoy.hay(this)
        estado.text = when {
            fijo -> "Ya está en tu pantalla de inicio ✓"
            else -> "Todavía no está en tu pantalla de inicio."
        }
        if (Hoy.fijado(this)) estado.append("\nTenés el ícono anterior (el del loguito en la esquina): sacalo del inicio con «Quitar».")
        estado.append(if (Hoy.chequeosInstalado(this)) "\nTu Chequeos instalado: encontrado ✓ (se abre a pantalla completa)." else "\nNo encontré tu Chequeos instalado: se abre como app aparte.")
        poner.text = if (fijo) "Ponerlo otra vez" else "Poner en la pantalla de inicio"
    }

    private fun ponerIcono() {
        if (!IconoHoy.fijar(this)) estado.text = "Tu pantalla de inicio no deja agregarlo desde acá: mantené apretado un lugar vacío del inicio → Widgets → Chequeos."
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
