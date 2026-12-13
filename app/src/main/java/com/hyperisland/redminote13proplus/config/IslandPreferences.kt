package com.hyperisland.redminote13proplus.config

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Estilo elegido explícitamente por el usuario para la animación de desbloqueo.
 * Android no expone a apps de terceros mediante APIs públicas qué método biométrico
 * desbloqueó el dispositivo; se reproduce la preferencia elegida al recibir ACTION_USER_PRESENT.
 */
enum class UnlockAnimStyle { AUTO, FACE_ID, FINGERPRINT, OFF }

/** Ajustes inmutables de la Isla Dinámica. Se actualizan a través de [IslandPreferences]. */
data class IslandSettings(
    val offsetYDp: Float = IslandDefaults.OFFSET_Y_DP,
    val offsetXDp: Float = IslandDefaults.OFFSET_X_DP,
    val baseWidthDp: Float = IslandDefaults.BASE_WIDTH_DP,
    val baseHeightDp: Float = IslandDefaults.BASE_HEIGHT_DP,
    val cornerRadiusDp: Float = IslandDefaults.CORNER_RADIUS_DP,
    val alwaysVisiblePermanent: Boolean = IslandDefaults.ALWAYS_VISIBLE_PERMANENT,
    val force120Hz: Boolean = IslandDefaults.FORCE_120HZ,
    val showOledRim: Boolean = IslandDefaults.SHOW_OLED_RIM,
    val hapticFeedback: Boolean = IslandDefaults.HAPTIC_FEEDBACK,
    val showOnLockScreen: Boolean = IslandDefaults.SHOW_ON_LOCKSCREEN,
    val hideInLandscape: Boolean = IslandDefaults.HIDE_IN_LANDSCAPE,
    val unlockStyle: UnlockAnimStyle = IslandDefaults.UNLOCK_STYLE,
    /** Servicio en primer plano opcional (decisión 6.1). Apagado por defecto. */
    val persistentServiceEnabled: Boolean = IslandDefaults.PERSISTENT_SERVICE,
    val springStiffness: Float = IslandDefaults.SPRING_STIFFNESS,
    val springDampingRatio: Float = IslandDefaults.SPRING_DAMPING_RATIO,
    val enableMediaSession: Boolean = IslandDefaults.ENABLE_MEDIA_SESSION,
    val enableNotifications: Boolean = IslandDefaults.ENABLE_NOTIFICATIONS,
    val enableHyperCharge120W: Boolean = IslandDefaults.ENABLE_HYPERCHARGE_120W,
    val enableCalls: Boolean = IslandDefaults.ENABLE_CALLS,
    val enableTimer: Boolean = IslandDefaults.ENABLE_TIMER,
    val enableNavigation: Boolean = IslandDefaults.ENABLE_NAVIGATION,
    val enableBluetoothBuds: Boolean = IslandDefaults.ENABLE_BLUETOOTH_BUDS,
    val enablePrivacyDots: Boolean = IslandDefaults.ENABLE_PRIVACY_DOTS,
    val enableDualSplitPill: Boolean = IslandDefaults.ENABLE_DUAL_SPLIT_PILL,
)

/**
 * Fuente única de verdad de los ajustes. La Activity escribe; el servicio de superposición
 * y el listener de notificaciones observan [settings] en tiempo real.
 */
object IslandPreferences {

    private const val PREFS_NAME = "hyperisland_settings"

    private const val KEY_OFFSET_Y = "offsetYDp"
    private const val KEY_OFFSET_X = "offsetXDp"
    private const val KEY_BASE_WIDTH = "baseWidthDp"
    private const val KEY_BASE_HEIGHT = "baseHeightDp"
    private const val KEY_CORNER_RADIUS = "cornerRadiusDp"
    private const val KEY_PERMANENT = "alwaysVisiblePermanent"
    private const val KEY_FORCE_120HZ = "force120Hz"
    private const val KEY_OLED_RIM = "showOledRim"
    private const val KEY_HAPTIC = "hapticFeedback"
    private const val KEY_LOCKSCREEN = "showOnLockScreen"
    private const val KEY_HIDE_LANDSCAPE = "hideInLandscape"
    private const val KEY_UNLOCK_STYLE = "unlockStyle"
    private const val KEY_MEDIA = "enableMediaSession"
    private const val KEY_NOTIFICATIONS = "enableNotifications"
    private const val KEY_HYPERCHARGE = "enableHyperCharge120W"
    private const val KEY_CALLS = "enableCalls"
    private const val KEY_TIMER = "enableTimer"
    private const val KEY_NAVIGATION = "enableNavigation"
    private const val KEY_BLUETOOTH_BUDS = "enableBluetoothBuds"
    private const val KEY_PRIVACY_DOTS = "enablePrivacyDots"
    private const val KEY_DUAL = "enableDualSplitPill"
    private const val KEY_PERSISTENT_SERVICE = "persistentServiceEnabled"

    private val _settings = MutableStateFlow(IslandSettings())
    val settings: StateFlow<IslandSettings> = _settings.asStateFlow()

    @Volatile
    private var loaded = false

    /** Carga los ajustes persistidos en SharedPreferences (idempotente). */
    @Synchronized
    fun load(context: Context, force: Boolean = false) {
        if (loaded && !force) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val defaults = IslandSettings()
        val storedStyle = sp.getString(KEY_UNLOCK_STYLE, defaults.unlockStyle.name)
            ?: defaults.unlockStyle.name
        val unlockStyle = runCatching { UnlockAnimStyle.valueOf(storedStyle) }
            .getOrDefault(defaults.unlockStyle)

        _settings.value = defaults.copy(
            offsetYDp = sp.getFloat(KEY_OFFSET_Y, defaults.offsetYDp),
            offsetXDp = sp.getFloat(KEY_OFFSET_X, defaults.offsetXDp),
            baseWidthDp = sp.getFloat(KEY_BASE_WIDTH, defaults.baseWidthDp),
            baseHeightDp = sp.getFloat(KEY_BASE_HEIGHT, defaults.baseHeightDp),
            cornerRadiusDp = sp.getFloat(KEY_CORNER_RADIUS, defaults.cornerRadiusDp),
            alwaysVisiblePermanent = sp.getBoolean(KEY_PERMANENT, defaults.alwaysVisiblePermanent),
            force120Hz = sp.getBoolean(KEY_FORCE_120HZ, defaults.force120Hz),
            showOledRim = sp.getBoolean(KEY_OLED_RIM, defaults.showOledRim),
            hapticFeedback = sp.getBoolean(KEY_HAPTIC, defaults.hapticFeedback),
            showOnLockScreen = sp.getBoolean(KEY_LOCKSCREEN, defaults.showOnLockScreen),
            hideInLandscape = sp.getBoolean(KEY_HIDE_LANDSCAPE, defaults.hideInLandscape),
            unlockStyle = unlockStyle,
            persistentServiceEnabled = sp.getBoolean(
                KEY_PERSISTENT_SERVICE,
                defaults.persistentServiceEnabled,
            ),
            enableMediaSession = sp.getBoolean(KEY_MEDIA, defaults.enableMediaSession),
            enableNotifications = sp.getBoolean(KEY_NOTIFICATIONS, defaults.enableNotifications),
            enableHyperCharge120W = sp.getBoolean(KEY_HYPERCHARGE, defaults.enableHyperCharge120W),
            enableCalls = sp.getBoolean(KEY_CALLS, defaults.enableCalls),
            enableTimer = sp.getBoolean(KEY_TIMER, defaults.enableTimer),
            enableNavigation = sp.getBoolean(KEY_NAVIGATION, defaults.enableNavigation),
            enableBluetoothBuds = sp.getBoolean(KEY_BLUETOOTH_BUDS, defaults.enableBluetoothBuds),
            enablePrivacyDots = sp.getBoolean(KEY_PRIVACY_DOTS, defaults.enablePrivacyDots),
            enableDualSplitPill = sp.getBoolean(KEY_DUAL, defaults.enableDualSplitPill),
        )
        loaded = true
    }

    /** Aplica un cambio, lo publica al servicio vía StateFlow y lo persiste de inmediato. */
    @Synchronized
    fun update(context: Context, transform: (IslandSettings) -> IslandSettings) {
        load(context)
        val updated = transform(_settings.value)
        _settings.value = updated
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putFloat(KEY_OFFSET_Y, updated.offsetYDp)
            putFloat(KEY_OFFSET_X, updated.offsetXDp)
            putFloat(KEY_BASE_WIDTH, updated.baseWidthDp)
            putFloat(KEY_BASE_HEIGHT, updated.baseHeightDp)
            putFloat(KEY_CORNER_RADIUS, updated.cornerRadiusDp)
            putBoolean(KEY_PERMANENT, updated.alwaysVisiblePermanent)
            putBoolean(KEY_FORCE_120HZ, updated.force120Hz)
            putBoolean(KEY_OLED_RIM, updated.showOledRim)
            putBoolean(KEY_HAPTIC, updated.hapticFeedback)
            putBoolean(KEY_LOCKSCREEN, updated.showOnLockScreen)
            putBoolean(KEY_HIDE_LANDSCAPE, updated.hideInLandscape)
            putString(KEY_UNLOCK_STYLE, updated.unlockStyle.name)
            putBoolean(KEY_MEDIA, updated.enableMediaSession)
            putBoolean(KEY_NOTIFICATIONS, updated.enableNotifications)
            putBoolean(KEY_HYPERCHARGE, updated.enableHyperCharge120W)
            putBoolean(KEY_CALLS, updated.enableCalls)
            putBoolean(KEY_TIMER, updated.enableTimer)
            putBoolean(KEY_NAVIGATION, updated.enableNavigation)
            putBoolean(KEY_BLUETOOTH_BUDS, updated.enableBluetoothBuds)
            putBoolean(KEY_PRIVACY_DOTS, updated.enablePrivacyDots)
            putBoolean(KEY_DUAL, updated.enableDualSplitPill)
            putBoolean(KEY_PERSISTENT_SERVICE, updated.persistentServiceEnabled)
        }
    }

    /** Restaura la calibración inicial centrada para Redmi Note 13 Pro+ 5G. */
    fun resetToDefaults(context: Context) = update(context) { IslandSettings() }
}
