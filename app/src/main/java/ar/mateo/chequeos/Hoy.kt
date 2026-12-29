package ar.mateo.chequeos

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.net.Uri
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * El ícono con la fecha. Desde v6 es el widget 1×1 IconoHoy (Samsung les pone un loguito a los accesos directos);
 * el acceso directo fijado «hoy» de v4/v5 se sigue actualizando para quien lo tenga puesto.
 * Una vez por día (alarma de medianoche, sin nada andando de fondo) se le cambia la imagen.
 * No se usan 31 íconos de la app (activity-alias): al cambiar el ícono, el launcher lo saca del inicio cada noche.
 */
object Hoy {
    const val URL_APP = "https://mateomarkous.github.io/chequeos/"
    const val ID = "hoy"
    const val ACCION_MEDIANOCHE = "ar.mateo.chequeos.MEDIANOCHE"
    const val ACCION_FIJADO = "ar.mateo.chequeos.FIJADO"
    private const val PREFS = "hoy"

    private fun hoyTxt() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
    private fun sm(c: Context) = c.getSystemService(ShortcutManager::class.java)
    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun info(c: Context): ShortcutInfo {
        val abrir = Intent(Intent.ACTION_VIEW).setClass(c, Abrir::class.java).putExtra("atajo", true)
        return ShortcutInfo.Builder(c, ID)
            .setShortLabel("Chequeos")
            .setLongLabel("Chequeos de hoy")
            .setIcon(Icon.createWithAdaptiveBitmap(Icono.dibujar(c)))
            .setIntent(abrir)
            .build()
    }

    fun fijado(c: Context): Boolean = try {
        sm(c)?.pinnedShortcuts?.any { it.id == ID && it.isEnabled } == true
    } catch (e: Exception) { false }

    /** ¿Hay un ícono con la fecha en el inicio (widget v6 o acceso directo viejo)? */
    fun puesto(c: Context) = IconoHoy.hay(c) || fijado(c)

    fun sePuedeFijar(c: Context) = sm(c)?.isRequestPinShortcutSupported == true

    /** Abre el cartel de Android «Agregar a la pantalla de inicio». */
    fun fijar(c: Context): Boolean {
        val m = sm(c) ?: return false
        if (!m.isRequestPinShortcutSupported) return false
        val aviso = PendingIntent.getBroadcast(
            c, 2, Intent(c, Medianoche::class.java).setAction(ACCION_FIJADO),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return m.requestPinShortcut(info(c), aviso.intentSender)
    }

    /** Si cambió el día, le pone la imagen nueva. [forzar] la pone igual. */
    fun actualizar(c: Context, forzar: Boolean = false) {
        if (!fijado(c)) return
        val hoy = hoyTxt()
        if (!forzar && prefs(c).getString("dia", "") == hoy) return
        val ok = try { sm(c)?.updateShortcuts(listOf(info(c))) == true } catch (e: Exception) { false }
        if (ok) prefs(c).edit().putString("dia", hoy).apply()
    }

    fun marcarHoy(c: Context) = prefs(c).edit().putString("dia", hoyTxt()).apply()

    /** Una sola alarma, pasada la medianoche. No despierta el celu: si está dormido, se cambia cuando lo prendés. */
    fun programar(c: Context) {
        val pi = PendingIntent.getBroadcast(
            c, 1, Intent(c, Medianoche::class.java).setAction(ACCION_MEDIANOCHE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        if (!puesto(c)) { am.cancel(pi); return }
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 5); set(Calendar.MILLISECOND, 0)
        }
        am.setAndAllowWhileIdle(AlarmManager.RTC, cal.timeInMillis, pi)
    }

    private fun ver(u: String) = Intent(Intent.ACTION_VIEW, Uri.parse(u)).addCategory(Intent.CATEGORY_BROWSABLE)

    /**
     * Tu Chequeos instalado desde el link (la app web instalada, de Chrome o de Samsung Internet).
     * Es la app que abre la dirección de Chequeos pero no abre cualquier página (los navegadores sí).
     * v5: antes solo se buscaba con el permiso de ver navegadores y la app instalada quedaba invisible.
     */
    fun appInstalada(c: Context): ResolveInfo? {
        val navegadores = buscar(c, ver("https://example.com/")).map { it.activityInfo.packageName }.toSet()
        return buscar(c, ver(URL_APP))
            .filter { it.activityInfo.packageName != c.packageName && it.activityInfo.packageName !in navegadores }
            .sortedBy { if (it.activityInfo.packageName.startsWith("org.chromium.webapk")) 0 else 1 }
            .firstOrNull()
    }

    fun chequeosInstalado(c: Context) = appInstalada(c) != null

    /** Abre tu Chequeos instalado, a pantalla completa. Devuelve false si no lo encuentra. */
    fun abrirInstalada(c: Context): Boolean {
        val a = appInstalada(c) ?: return false
        return try {
            c.startActivity(ver(URL_APP).setClassName(a.activityInfo.packageName, a.activityInfo.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: Exception) { false }
    }

    /** Último recurso: el navegador común. */
    fun abrirNavegador(c: Context) {
        try { c.startActivity(ver(URL_APP).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) { }
    }

    @Suppress("DEPRECATION")
    private fun buscar(c: Context, i: Intent): List<ResolveInfo> = try {
        c.packageManager.queryIntentActivities(i, PackageManager.MATCH_ALL)
    } catch (e: Exception) { emptyList() }
}
