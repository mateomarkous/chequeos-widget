package ar.mateo.chequeos

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Corre unos milisegundos: a medianoche, al prender el celu, si cambia la hora o la zona, o al actualizar la app. */
class Medianoche : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == Hoy.ACCION_FIJADO) Hoy.marcarHoy(c)
        Hoy.actualizar(c, forzar = i.action == Intent.ACTION_MY_PACKAGE_REPLACED || i.action == Intent.ACTION_TIMEZONE_CHANGED)
        IconoHoy.pintarTodos(c)
        Hoy.programar(c)
    }
}
