package com.hyperisland.redminote13proplus.config

/**
 * Calibración inicial de HyperIsland Pro+ orientada al Redmi Note 13 Pro+ 5G
 * (`zircon` · AMOLED curva 6,67" · 1220×2712 · 446 ppi · hasta 120 Hz · cámara perforada centrada).
 *
 * Nota: la posición exacta del recorte puede variar según versión de HyperOS, densidad DPI
 * o escala de pantalla; el usuario puede reajustar todos los parámetros en tiempo real desde la app.
 */
object IslandDefaults {
    // Posición y tamaño inicial en dp (cámara perforada centrada horizontalmente: X = 0 dp)
    const val OFFSET_Y_DP: Float = 11f
    const val OFFSET_X_DP: Float = 0f
    const val BASE_WIDTH_DP: Float = 114f
    const val BASE_HEIGHT_DP: Float = 31f
    const val CORNER_RADIUS_DP: Float = 22f

    // Comportamiento estilo Apple iOS
    const val ALWAYS_VISIBLE_PERMANENT: Boolean = true
    const val FORCE_120HZ: Boolean = true
    const val SHOW_OLED_RIM: Boolean = true
    const val HAPTIC_FEEDBACK: Boolean = true
    const val SHOW_ON_LOCKSCREEN: Boolean = true
    const val HIDE_IN_LANDSCAPE: Boolean = true
    // AUTO: se resuelve con las capacidades reales del dispositivo (huella en este Redmi).
    val UNLOCK_STYLE: UnlockAnimStyle = UnlockAnimStyle.AUTO

    // Servicio en primer plano: apagado hasta que el usuario lo active explícitamente.
    const val PERSISTENT_SERVICE: Boolean = false

    // Física spring de Jetpack Compose (estilo Apple)
    const val SPRING_STIFFNESS: Float = 450f
    const val SPRING_DAMPING_RATIO: Float = 0.76f

    // Módulos de actividades en vivo
    const val ENABLE_MEDIA_SESSION: Boolean = true
    const val ENABLE_NOTIFICATIONS: Boolean = true
    const val ENABLE_HYPERCHARGE_120W: Boolean = true
    const val ENABLE_CALLS: Boolean = true
    const val ENABLE_TIMER: Boolean = true
    const val ENABLE_NAVIGATION: Boolean = true
    const val ENABLE_BLUETOOTH_BUDS: Boolean = true
    const val ENABLE_PRIVACY_DOTS: Boolean = true
    const val ENABLE_DUAL_SPLIT_PILL: Boolean = true
}
