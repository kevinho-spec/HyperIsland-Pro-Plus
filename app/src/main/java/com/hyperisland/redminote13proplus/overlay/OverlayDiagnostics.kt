package com.hyperisland.redminote13proplus.overlay

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Diagnóstico observable del overlay.
 *
 * Motivo: si `WindowManager.addView` falla (o HyperOS retira la ventana), antes solo quedaba un
 * `Log.e` y la app seguía mostrando "Isla activa". Con esto la pantalla de ajustes puede decir la
 * verdad: si la ventana está adjunta, cuál fue el último error y qué geometría/modo de refresco se
 * está aplicando realmente (defecto 5.10 de `docs/PLAN-E1.md`).
 */
data class OverlayDiagnosticsState(
    val windowAttached: Boolean = false,
    val lastError: String? = null,
    /** Tasa de refresco solicitada a la ventana (0 = sin preferencia). */
    val refreshRateHz: Float = 0f,
    val displayModeId: Int = 0,
    /** Resumen del `DisplayCutout` detectado por el servicio. */
    val cutoutSummary: String = "sin datos",
    /** Resumen de la pantalla actual (px y densidad). */
    val screenSummary: String = "sin datos",
) {
    val summary: String
        get() = buildString {
            append(if (windowAttached) "Ventana adjunta" else "Ventana NO adjunta")
            if (!lastError.isNullOrBlank()) append(" · error: ").append(lastError)
            if (refreshRateHz > 0f) append(" · ").append(refreshRateHz.toInt()).append(" Hz solicitados")
            else append(" · sin preferencia de refresco")
        }
}

object OverlayDiagnostics {

    private val _state = MutableStateFlow(OverlayDiagnosticsState())
    val state: StateFlow<OverlayDiagnosticsState> = _state.asStateFlow()

    fun update(transform: (OverlayDiagnosticsState) -> OverlayDiagnosticsState) {
        _state.update(transform)
    }

    fun reset() {
        _state.value = OverlayDiagnosticsState()
    }
}
