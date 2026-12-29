package ar.mateo.chequeos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import java.util.Calendar

/**
 * Dibuja el ícono del día (v5, logo «Oscuro» que eligió Mateo el 29/12): fondo negro con brillo turquesa
 * arriba a la derecha, el mes en turquesa, el número grande en blanco y un check turquesa abajo.
 * Ícono adaptable: 108 unidades; todo queda dentro de la zona segura.
 */
object Icono {
    private val MESES = arrayOf("ENE", "FEB", "MAR", "ABR", "MAY", "JUN", "JUL", "AGO", "SEP", "OCT", "NOV", "DIC")
    private const val FONDO = 0xFF0B0C0F.toInt()
    private const val TURQUESA = 0x2DD4BF
    private const val MES = 0xFF5EEAD4.toInt()
    private const val NUMERO = 0xFFFFFFFF.toInt()
    private const val CHECK = 0xFF2DD4BF.toInt()
    private const val TILDE = 0xFF042F2E.toInt()
    @Volatile private var bold: Typeface? = null
    @Volatile private var extra: Typeface? = null

    private fun letra(c: Context, archivo: String, guardada: Typeface?): Typeface = guardada ?: try {
        Typeface.createFromAsset(c.assets, archivo)
    } catch (e: Exception) {
        Typeface.create("sans-serif", Typeface.BOLD)
    }

    fun dia(cal: Calendar = Calendar.getInstance()) = cal.get(Calendar.DAY_OF_MONTH)
    fun mes(cal: Calendar = Calendar.getInstance()) = MESES[cal.get(Calendar.MONTH)]

    /** [n] = lado en px. Devuelve el bitmap entero (fondo incluido) para Icon.createWithAdaptiveBitmap. */
    fun dibujar(c: Context, cal: Calendar = Calendar.getInstance(), n: Int = 432): Bitmap {
        val fb = letra(c, "inter_bold.otf", bold).also { bold = it }
        val fx = letra(c, "inter_extrabold.otf", extra).also { extra = it }
        val b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val cv = Canvas(b)
        val u = n / 108f
        cv.drawColor(FONDO)

        // brillo turquesa arriba a la derecha
        val brillo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                80 * u, 22 * u, 72 * u,
                intArrayOf(conAlfa(TURQUESA, 0.45f), conAlfa(TURQUESA, 0.22f), conAlfa(TURQUESA, 0f)),
                floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP
            )
        }
        cv.drawRect(0f, 0f, n.toFloat(), n.toFloat(), brillo)

        val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
        t.typeface = fb; t.color = MES; t.textSize = 8.5f * u
        centrado(cv, mes(cal), 54 * u, 35 * u, t)
        t.typeface = fx; t.color = NUMERO; t.textSize = 30 * u
        centrado(cv, dia(cal).toString(), 54 * u, 56 * u, t)

        check(cv, 54 * u, 77.5f * u, 7.2f * u)
        return b
    }

    private fun conAlfa(rgb: Int, a: Float) = ((a * 255).toInt() shl 24) or rgb

    private fun centrado(cv: Canvas, s: String, cx: Float, cy: Float, t: Paint) {
        // centra por la altura de las mayúsculas y los números (0,727 en Inter), no por la línea entera
        cv.drawText(s, cx, cy + t.textSize * 0.727f / 2, t)
    }

    private fun check(cv: Canvas, cx: Float, cy: Float, rr: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = CHECK; cv.drawCircle(cx, cy, rr, p)
        val k = rr / 10
        val camino = Path().apply {
            moveTo(cx - 4.4f * k, cy + 0.3f * k); lineTo(cx - 1.2f * k, cy + 3.5f * k); lineTo(cx + 4.8f * k, cy - 3.3f * k)
        }
        p.color = TILDE; p.style = Paint.Style.STROKE; p.strokeWidth = 2.9f * k
        p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
        cv.drawPath(camino, p)
    }
}
