package ar.mateo.chequeos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import java.util.Calendar

/** Dibuja el ícono del día: hoja de calendario con el mes, el número y un check. Tamaño de ícono adaptable (108 unidades). */
object Icono {
    private val MESES = arrayOf("ENE", "FEB", "MAR", "ABR", "MAY", "JUN", "JUL", "AGO", "SEP", "OCT", "NOV", "DIC")
    private const val FONDO = 0xFF0C0C0E.toInt()
    private const val HOJA = 0xFFFAFAFA.toInt()
    private const val BANDA = 0xFF14B8A6.toInt()
    private const val CHECK = 0xFF2DD4BF.toInt()
    private const val TILDE = 0xFF042F2E.toInt()
    private const val TINTA = 0xFF09090B.toInt()
    @Volatile private var letra: Typeface? = null

    private fun letra(c: Context): Typeface = letra ?: try {
        Typeface.createFromAsset(c.assets, "inter_bold.otf")
    } catch (e: Exception) {
        Typeface.create("sans-serif", Typeface.BOLD)
    }.also { letra = it }

    fun dia(cal: Calendar = Calendar.getInstance()) = cal.get(Calendar.DAY_OF_MONTH)
    fun mes(cal: Calendar = Calendar.getInstance()) = MESES[cal.get(Calendar.MONTH)]

    /** [n] = lado en px. Devuelve el bitmap entero (fondo incluido) para Icon.createWithAdaptiveBitmap. */
    fun dibujar(c: Context, cal: Calendar = Calendar.getInstance(), n: Int = 432): Bitmap {
        val b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val cv = Canvas(b)
        val u = n / 108f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        cv.drawColor(FONDO)

        // hoja
        val x0 = 31 * u; val y0 = 30 * u; val x1 = 77 * u; val y1 = 78 * u; val r = 9 * u
        p.color = HOJA
        cv.drawRoundRect(RectF(x0, y0, x1, y1), r, r, p)
        // banda del mes (redondeada solo arriba)
        val hb = y0 + 14 * u
        p.color = BANDA
        cv.save()
        cv.clipRect(x0, y0, x1, hb)
        cv.drawRoundRect(RectF(x0, y0, x1, y1), r, r, p)
        cv.restore()

        val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = letra(c); textAlign = Paint.Align.CENTER }
        t.color = 0xFFFFFFFF.toInt(); t.textSize = 8 * u
        centrado(cv, mes(cal), (x0 + x1) / 2, (y0 + hb) / 2 + 0.3f * u, t)
        t.color = TINTA; t.textSize = 21 * u
        centrado(cv, dia(cal).toString(), 49.5f * u, 58 * u, t)

        check(cv, 71.5f * u, 73.5f * u, 8 * u, 2.2f * u)
        return b
    }

    private fun centrado(cv: Canvas, s: String, cx: Float, cy: Float, t: Paint) {
        // centra por la altura de las mayúsculas y los números, no por la línea entera
        cv.drawText(s, cx, cy + t.textSize * 0.73f / 2, t)
    }

    private fun check(cv: Canvas, cx: Float, cy: Float, rr: Float, anillo: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = FONDO; cv.drawCircle(cx, cy, rr + anillo, p)
        p.color = CHECK; cv.drawCircle(cx, cy, rr, p)
        val k = rr / 10
        val camino = Path().apply {
            moveTo(cx - 4.6f * k, cy + 0.2f * k); lineTo(cx - 1.2f * k, cy + 3.6f * k); lineTo(cx + 5f * k, cy - 3.4f * k)
        }
        p.color = TILDE; p.style = Paint.Style.STROKE; p.strokeWidth = 2.8f * k
        p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
        cv.drawPath(camino, p)
    }
}
