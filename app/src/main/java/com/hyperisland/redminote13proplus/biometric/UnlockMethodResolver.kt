package com.hyperisland.redminote13proplus.biometric

import com.hyperisland.redminote13proplus.config.UnlockAnimStyle

/**
 * Capacidades biométricas **declaradas por el sistema**. No dicen qué método se usó para
 * desbloquear: Android no expone esa información a aplicaciones de terceros.
 */
data class BiometricCapabilities(
    val hasFingerprint: Boolean = false,
    val hasFace: Boolean = false,
    val deviceSecure: Boolean = false,
) {
    val hasAnyBiometric: Boolean get() = hasFingerprint || hasFace
}

/**
 * Resuelve qué animación mostrar al desbloquear.
 *
 * Honestidad técnica (objetivo 2 del encargo): es **imposible** saber si el usuario desbloqueó con
 * huella, rostro o PIN; `ACTION_USER_PRESENT` no lo indica y no hay API pública para ello. Por eso:
 *
 * - No se simula información del sistema.
 * - Se detectan **capacidades** y se elige la animación más probable y coherente.
 * - `AUTO` prioriza huella (es el biómétrico fuerte de este dispositivo; el desbloqueo facial 2D de
 *   Xiaomi no es un biómetrico "strong" para Android).
 * - Si no hay hardware biométrico, cae a `OFF` en lugar de mostrar una animación falsa.
 */
object UnlockMethodResolver {

    fun resolve(style: UnlockAnimStyle, caps: BiometricCapabilities): UnlockAnimStyle = when (style) {
        UnlockAnimStyle.OFF -> UnlockAnimStyle.OFF
        UnlockAnimStyle.AUTO -> best(caps)
        UnlockAnimStyle.FINGERPRINT ->
            if (caps.hasFingerprint) UnlockAnimStyle.FINGERPRINT else best(caps)
        UnlockAnimStyle.FACE_ID ->
            if (caps.hasFace) UnlockAnimStyle.FACE_ID else best(caps)
    }

    private fun best(caps: BiometricCapabilities): UnlockAnimStyle = when {
        caps.hasFingerprint -> UnlockAnimStyle.FINGERPRINT
        caps.hasFace -> UnlockAnimStyle.FACE_ID
        else -> UnlockAnimStyle.OFF
    }

    /** Texto para la pantalla de ajustes: qué se va a mostrar realmente. */
    fun describe(style: UnlockAnimStyle, caps: BiometricCapabilities): String {
        val effective = resolve(style, caps)
        return when {
            !caps.deviceSecure -> "El dispositivo no tiene bloqueo de pantalla configurado."
            effective == UnlockAnimStyle.OFF ->
                "Sin biometría detectada en este dispositivo: la animación queda desactivada."
            style == UnlockAnimStyle.AUTO && effective == UnlockAnimStyle.FINGERPRINT ->
                "Automática → huella (biométrico fuerte detectado)."
            style == UnlockAnimStyle.AUTO && effective == UnlockAnimStyle.FACE_ID ->
                "Automática → rostro (no hay huella detectada)."
            effective == UnlockAnimStyle.FINGERPRINT -> "Huella: se reproducirá al desbloquear."
            effective == UnlockAnimStyle.FACE_ID -> "Rostro: se reproducirá al desbloquear."
            else -> "Animación desactivada."
        }
    }
}
