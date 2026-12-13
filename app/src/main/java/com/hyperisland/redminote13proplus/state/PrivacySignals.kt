package com.hyperisland.redminote13proplus.state

/**
 * Fuente que enciende un indicador de privacidad.
 *
 * Motivo de existir: antes, `privacyCameraActive` y `privacyMicActive` eran dos booleanos escritos
 * por varias fuentes independientes (callback de audio del sistema, oyente de notificaciones,
 * servicio de overlay). Cualquier fuente podía apagarlos o encenderlos pisando a otra, y el punto
 * de micrófono podía quedarse encendido para siempre porque el callback de grabación nunca lo
 * apagaba (ver `docs/PLAN-E1.md` §5.1).
 *
 * Ahora cada fuente tiene su ranura y el indicador se deriva del conjunto. Es lógica pura: se prueba
 * en la JVM sin Android.
 */
enum class PrivacySource {
    /** Cámara **frontal** en uso (la Isla tapa esa cámara). */
    CAMERA_FRONT,

    /** Grabación de audio detectada por `AudioManager.AudioRecordingCallback`. */
    MIC_AUDIO,

    /** Micrófono implicado según notificaciones de llamada/grabación. */
    MIC_NOTIFICATION,

    /** Llamada activa según su notificación. */
    CALL,
}

object PrivacySignals {

    /** Añade o quita una fuente del conjunto activo. */
    fun apply(current: Set<PrivacySource>, source: PrivacySource, active: Boolean): Set<PrivacySource> =
        if (active) current + source else current - source

    fun isCameraActive(sources: Set<PrivacySource>): Boolean =
        PrivacySource.CAMERA_FRONT in sources

    /** El punto de micrófono se enciende si CUALQUIERA de sus fuentes está activa. */
    fun isMicActive(sources: Set<PrivacySource>): Boolean =
        sources.any {
            it == PrivacySource.MIC_AUDIO ||
                it == PrivacySource.MIC_NOTIFICATION ||
                it == PrivacySource.CALL
        }
}
