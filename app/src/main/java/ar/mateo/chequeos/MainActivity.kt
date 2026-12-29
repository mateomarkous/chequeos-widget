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

/** Pantalla de ayuda: se abre manteniendo apretado el ícono de la app → «Ayuda». */
class MainActivity : Activity() {
    private lateinit var estado: TextView
    private lateinit var muestra: ImageView

    private fun dp(x: Int) = (x * resources.displayMetrics.density).toInt()
    private fun col(id: Int) = getColor(id)

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val raiz = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(28), dp(20), dp(28)) }

        raiz.addView(TextView(this).apply {
            text = "Chequeos"; textSize = 28f; setTypeface(typeface, Typeface.BOLD); setTextColor(col(R.color.tinta))
        })
        raiz.addView(texto("Tocá el ícono de Chequeos y se abre tu Chequeos de siempre, a pantalla completa.", 15f, R.color.suave).apply { setPadding(0, dp(6), 0, dp(18)) })

        val t1 = tarjeta()
        t1.gravity = Gravity.CENTER_HORIZONTAL
        muestra = ImageView(this).apply {
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(v: View, o: Outline) { o.setRoundRect(0, 0, v.width, v.height, v.width * 0.30f) }
            }
            clipToOutline = true; elevation = dp(3).toFloat()
            setImageResource(R.mipmap.ic_launcher)
        }
        t1.addView(muestra, LinearLayout.LayoutParams(dp(96), dp(96)).apply { topMargin = dp(6); bottomMargin = dp(14) })
        estado = texto("", 14f, R.color.suave).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(14)) }
        t1.addView(estado, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        t1.addView(boton("Abrir Chequeos", true) { startActivity(android.content.Intent(this, Abrir::class.java)) }, LinearLayout.LayoutParams(MATCH_PARENT, dp(48)))
        raiz.addView(t1)

        val t2 = tarjeta()
        t2.addView(titulo("Cómo ponerlo en el inicio"))
        t2.addView(texto("1. Si tenés el ícono anterior con la fecha, mantenelo apretado y tocá «Quitar».\n2. Abrí la lista de apps, mantené apretado Chequeos y tocá «Agregar a Inicio» (o arrastralo).\n3. El ícono viejo de Chequeos (el del check solo) también lo podés quitar del inicio con «Quitar», sin desinstalarlo: esta app lo usa para abrirse a pantalla completa.", 14f, R.color.suave).apply { setPadding(0, dp(6), 0, dp(4)); setLineSpacing(0f, 1.25f) })
        raiz.addView(t2)

        setContentView(ScrollView(this).apply { addView(raiz); isFillViewport = true })
    }

    override fun onResume() {
        super.onResume()
        Hoy.apagarAccesoViejo(this)
        estado.text = if (Hoy.chequeosInstalado(this)) "Tu Chequeos instalado: encontrado ✓\nSe abre a pantalla completa."
            else "No encontré tu Chequeos instalado: se abre como app aparte. Instalalo desde mateomarkous.github.io/chequeos."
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
