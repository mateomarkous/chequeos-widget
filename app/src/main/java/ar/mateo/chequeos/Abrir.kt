package ar.mateo.chequeos

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/** Lo que se abre al tocar el ícono: pone al día la fecha y abre tu Chequeos. Sin pantalla propia. */
class Abrir : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Hoy.actualizar(this)
        Hoy.programar(this)
        if (intent?.getBooleanExtra("atajo", false) == true || Hoy.fijado(this)) Hoy.abrirChequeos(this)
        else startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
