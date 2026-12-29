package ar.mateo.chequeos

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.browser.trusted.TrustedWebActivityIntentBuilder
import com.google.androidbrowserhelper.trusted.TwaLauncher

/**
 * Lo que se abre al tocar el ícono: pone al día la fecha y abre tu Chequeos, sin pantalla propia.
 * 1) tu Chequeos instalado (pantalla completa); 2) si no está, Chequeos como app de pantalla completa
 * (Trusted Web Activity; sin barra cuando el sitio confirma esta app); 3) el navegador.
 */
class Abrir : Activity() {
    private var twa: TwaLauncher? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Hoy.actualizar(this)
        IconoHoy.pintarTodos(this)
        Hoy.programar(this)
        if (intent?.getBooleanExtra("atajo", false) != true && !Hoy.puesto(this)) {
            startActivity(Intent(this, MainActivity::class.java)); finish(); return
        }
        if (Hoy.abrirInstalada(this)) { finish(); return }
        sinBarras()
    }

    private fun sinBarras() {
        try {
            val claro = CustomTabColorSchemeParams.Builder().setToolbarColor(0xFFF4F4F5.toInt()).setNavigationBarColor(0xFFF4F4F5.toInt()).build()
            val oscuro = CustomTabColorSchemeParams.Builder().setToolbarColor(0xFF0C0C0E.toInt()).setNavigationBarColor(0xFF0C0C0E.toInt()).build()
            val b = TrustedWebActivityIntentBuilder(Uri.parse(Hoy.URL_APP))
                .setDefaultColorSchemeParams(claro)
                .setColorSchemeParams(CustomTabsIntent.COLOR_SCHEME_DARK, oscuro)
            twa = TwaLauncher(this).also { it.launch(b, null, null, Runnable { finish() }) }
        } catch (e: Exception) {
            Hoy.abrirNavegador(this); finish()
        }
    }

    override fun onDestroy() { twa?.destroy(); super.onDestroy() }
}
