package com.hyperisland.redminote13proplus.state

import java.util.Locale
import kotlin.math.abs

/**
 * Estimación de potencia de carga a partir de APIs públicas de Android ([android.os.BatteryManager]).
 *
 * Android no expone una API pública estándar para la potencia exacta negociada por protocolos
 * propietarios como Xiaomi HyperCharge 120 W. Esta clase calcula una estimación aproximada
 * (V × I) y siempre la etiqueta explícitamente como estimación.
 */
object ChargingEstimator {

    const val MAX_ESTIMATED_WATTS: Float = 120f

    /**
     * Normaliza [rawCurrent] (algunos kernels Xiaomi/HyperOS reportan mA en vez de µA AOSP)
     * y calcula la potencia estimada en vatios. Devuelve 0f si la lectura no está disponible.
     */
    fun estimateWatts(rawCurrent: Int, voltageMv: Int): Float {
        if (rawCurrent == Int.MIN_VALUE || rawCurrent == 0) return 0f
        val magnitude = abs(rawCurrent.toLong())
        val microAmps = if (magnitude < 100_000L) magnitude * 1000L else magnitude
        val volts = if (voltageMv > 0) voltageMv / 1000f else 3.9f
        return (volts * microAmps / 1_000_000f).coerceIn(0f, MAX_ESTIMATED_WATTS)
    }

    /** Título descriptivo sin presentar potencia estimada como lectura exacta del cargador. */
    fun formatTitle(estimatedWatts: Float, batteryPercent: Int): String = when {
        batteryPercent >= 100 -> "Carga completa"
        estimatedWatts >= 60f -> "HyperCharge (est.)"
        estimatedWatts >= 25f -> "Carga rápida (est.)"
        else -> "Cargando"
    }

    /** Subtítulo con porcentaje real y potencia estimada explícitamente etiquetada. */
    fun formatSubtitle(batteryPercent: Int, estimatedWatts: Float): String =
        if (estimatedWatts >= 1f) {
            String.format(Locale.US, "%d%% · ~%.0f W (est.)", batteryPercent, estimatedWatts)
        } else {
            "$batteryPercent% · potencia no disponible"
        }
}
