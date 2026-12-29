package ar.mateo.chequeos

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.pm.ShortcutManager
import android.net.Uri

/**
 * v7 (29/12/2026): Chequeos es un ícono de app común y fijo que abre tu Chequeos instalado a pantalla completa.
 * Se sacó el ícono con la fecha del día (acceso directo de v4/v5 y widget de v6): en Samsung el acceso directo
 * lleva un loguito, el widget queda chico o recortado y cambiar el ícono de la app cada noche lo saca del inicio.
 */
object Hoy {
    const val URL_APP = "https://mateomarkous.github.io/chequeos/"
    private const val ID_VIEJO = "hoy"

    private fun ver(u: String) = Intent(Intent.ACTION_VIEW, Uri.parse(u)).addCategory(Intent.CATEGORY_BROWSABLE)

    /**
     * Tu Chequeos instalado desde el link (la app web instalada, de Chrome o de Samsung Internet).
     * Es la app que abre la dirección de Chequeos pero no abre cualquier página (los navegadores sí).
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

    /** El acceso directo con la fecha de v4/v5, si quedó en el inicio: se apaga con un aviso. */
    fun apagarAccesoViejo(c: Context) {
        try {
            val sm = c.getSystemService(ShortcutManager::class.java) ?: return
            if (sm.pinnedShortcuts.any { it.id == ID_VIEJO && it.isEnabled })
                sm.disableShortcuts(listOf(ID_VIEJO), "Este ícono ya no se usa: quitalo y usá el ícono de la app Chequeos")
        } catch (e: Exception) { }
    }

    @Suppress("DEPRECATION")
    private fun buscar(c: Context, i: Intent): List<ResolveInfo> = try {
        c.packageManager.queryIntentActivities(i, PackageManager.MATCH_ALL)
    } catch (e: Exception) { emptyList() }
}
