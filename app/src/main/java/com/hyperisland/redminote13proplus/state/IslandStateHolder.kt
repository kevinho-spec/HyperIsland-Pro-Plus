package com.hyperisland.redminote13proplus.state

import android.app.PendingIntent
import android.os.Handler
import android.os.Looper
import com.hyperisland.redminote13proplus.config.UnlockAnimStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class IslandMode { IDLE, COMPACT, EXPANDED }

enum class LiveActivityKind {
    NONE,
    MUSIC,
    CALL,
    TIMER,
    HYPERCHARGE,
    NOTIFICATION,
    NAVIGATION,
    EARBUDS,
    RECORDING,
}

enum class UnlockPhase { NONE, SCANNING, UNLOCKED }

/** Acción ejecutable desde la Isla expandida (botones reales de la notificación origen). */
data class IslandAction(
    val title: String,
    val intent: PendingIntent,
    val isPrimary: Boolean = false,
    val isDestructive: Boolean = false,
)

/**
 * Datos completos de una actividad en vivo. Guardar un [ActivitySlot] completo tanto para la
 * cápsula principal como para la secundaria evita perder títulos, acciones o PendingIntent al
 * alternar o cerrar actividades en el modo Dual Split-Pill.
 */
data class ActivitySlot(
    val kind: LiveActivityKind,
    val title: String = "",
    val subtitle: String = "",
    val appLabel: String = "",
    val packageName: String = "",
    val notificationKey: String? = null,
    val contentIntent: PendingIntent? = null,
    val actions: List<IslandAction> = emptyList(),
    val isPlaying: Boolean = false,
    val chronometerBaseMs: Long? = null,
    val isCountDown: Boolean = false,
)

data class IslandState(
    val mode: IslandMode = IslandMode.IDLE,
    val primary: ActivitySlot? = null,
    val secondary: ActivitySlot? = null,
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val estimatedWatts: Float = 0f,
    // Indicadores de privacidad reales (cámara vía CameraManager, micrófono vía notificaciones/audio)
    val privacyCameraActive: Boolean = false,
    val privacyMicActive: Boolean = false,
    // Animación al desbloquear según preferencia del usuario
    val unlockStyleActive: UnlockAnimStyle = UnlockAnimStyle.OFF,
    val unlockPhase: UnlockPhase = UnlockPhase.NONE,
) {
    val primaryKind: LiveActivityKind get() = primary?.kind ?: LiveActivityKind.NONE
    val secondaryKind: LiveActivityKind get() = secondary?.kind ?: LiveActivityKind.NONE
    val title: String get() = primary?.title.orEmpty()
    val subtitle: String get() = primary?.subtitle.orEmpty()
    val appLabel: String get() = primary?.appLabel.orEmpty()
    val isPlaying: Boolean get() = primary?.isPlaying == true
    val packageName: String get() = primary?.packageName.orEmpty()
    val notificationKey: String? get() = primary?.notificationKey
    val contentIntent: PendingIntent? get() = primary?.contentIntent
    val actions: List<IslandAction> get() = primary?.actions.orEmpty()
    val hasLiveActivity: Boolean get() = primary != null
    val hasPrivacyIndicator: Boolean get() = privacyCameraActive || privacyMicActive
}

/** Abstracción mínima para temporizadores internos (facilita pruebas unitarias en JVM). */
internal interface DelayedScheduler {
    fun postDelayed(token: Any, delayMs: Long, action: () -> Unit)
    fun cancel(token: Any)
}

private object MainHandlerScheduler : DelayedScheduler {
    private val handler by lazy { Handler(Looper.getMainLooper()) }

    override fun postDelayed(token: Any, delayMs: Long, action: () -> Unit) {
        handler.postDelayed(action, token, delayMs)
    }

    override fun cancel(token: Any) {
        handler.removeCallbacksAndMessages(token)
    }
}

/**
 * Estado compartido de la Isla Dinámica en el proceso de la app entre
 * [com.hyperisland.redminote13proplus.service.DynamicIslandOverlayService],
 * [com.hyperisland.redminote13proplus.service.IslandNotificationListener] y la Activity.
 */
object IslandStateHolder {

    internal const val UNLOCK_SCAN_MS = 520L
    internal const val UNLOCK_TOTAL_MS = 1650L
    internal const val TRANSIENT_NOTIFICATION_MS = 6000L
    internal const val TRANSIENT_EARBUDS_MS = 4500L

    private val unlockToken = Any()
    private val transientToken = Any()

    @Volatile
    internal var scheduler: DelayedScheduler = MainHandlerScheduler

    private val _state = MutableStateFlow(IslandState())
    val state: StateFlow<IslandState> = _state.asStateFlow()

    /** Fuentes de privacidad activas (cada una con su dueño; ver [PrivacySignals]). */
    private val privacySources = java.util.concurrent.CopyOnWriteArraySet<PrivacySource>()

    /**
     * Estado previo al aviso transitorio. Guarda también el [IslandMode] para que al restaurar no se
     * pierda la expansión (defecto 5.5 de `docs/PLAN-E1.md`).
     */
    private data class TransientSnapshot(
        val primary: ActivitySlot?,
        val secondary: ActivitySlot?,
        val mode: IslandMode,
    )

    @Volatile
    private var snapshotBeforeTransient: TransientSnapshot? = null

    fun update(transform: (IslandState) -> IslandState) = _state.update(transform)

    /** 1 toque sobre la Isla: alterna compacta ↔ expandida (sin botón "Contraer"). */
    fun expandOrToggle() = update { cur ->
        when (cur.mode) {
            IslandMode.IDLE -> cur
            IslandMode.COMPACT -> cur.copy(mode = IslandMode.EXPANDED)
            IslandMode.EXPANDED -> cur.copy(mode = IslandMode.COMPACT)
        }
    }

    /** Toque fuera de la Isla (ACTION_OUTSIDE): contrae automáticamente como en iOS. */
    fun collapseIfExpanded() = update { cur ->
        if (cur.mode == IslandMode.EXPANDED) cur.copy(mode = IslandMode.COMPACT) else cur
    }

    /** Intercambia completamente la actividad principal y la secundaria del Dual Split-Pill. */
    fun swapDual() = update { cur ->
        val p = cur.primary ?: return@update cur
        val s = cur.secondary ?: return@update cur
        cur.copy(primary = s, secondary = p)
    }

    /**
     * Publica o actualiza una actividad en vivo persistente (música, llamada, navegación,
     * temporizador, grabación). Gestiona automáticamente el modo Dual Split-Pill sin perder
     * los datos ni acciones de ninguna de las dos actividades.
     */
    fun showActivity(
        slot: ActivitySlot,
        preferredMode: IslandMode = IslandMode.COMPACT,
        allowDualSplit: Boolean = true,
    ) {
        // Si hay una llamada activa y llega algo de menor prioridad, no interrumpimos la llamada.
        val currentPrimary = _state.value.primary
        if (currentPrimary?.kind == LiveActivityKind.CALL && slot.kind != LiveActivityKind.CALL) {
            if (allowDualSplit) {
                update { cur -> cur.copy(secondary = slot) }
            }
            return
        }

        // Si hay un aviso transitorio en pantalla, actualizamos el snapshot subyacente salvo que sea llamada.
        val savedSnapshot = snapshotBeforeTransient
        if (savedSnapshot != null && slot.kind != LiveActivityKind.CALL &&
            (_state.value.primaryKind == LiveActivityKind.NOTIFICATION || _state.value.primaryKind == LiveActivityKind.EARBUDS)
        ) {
            val (nextPrimary, nextSecondary) =
                mergeIntoSlots(savedSnapshot.primary, savedSnapshot.secondary, slot, allowDualSplit)
            snapshotBeforeTransient = savedSnapshot.copy(primary = nextPrimary, secondary = nextSecondary)
            return
        }

        cancelTransient()
        update { cur ->
            val (nextPrimary, nextSecondary) = mergeIntoSlots(cur.primary, cur.secondary, slot, allowDualSplit)
            val keepExpanded = cur.mode == IslandMode.EXPANDED && cur.primaryKind == nextPrimary.kind
            cur.copy(
                mode = if (keepExpanded || preferredMode == IslandMode.EXPANDED) IslandMode.EXPANDED else preferredMode,
                primary = nextPrimary,
                secondary = nextSecondary,
            )
        }
    }

    private fun mergeIntoSlots(
        curPrimary: ActivitySlot?,
        curSecondary: ActivitySlot?,
        incoming: ActivitySlot,
        allowDualSplit: Boolean,
    ): Pair<ActivitySlot, ActivitySlot?> {
        // Mismo tipo o misma notificación que el primario -> actualizar en su sitio.
        if (curPrimary == null || matchesSlot(curPrimary, incoming)) {
            val cleanedSecondary = if (curSecondary != null && matchesSlot(curSecondary, incoming)) null else curSecondary
            return incoming to if (allowDualSplit) cleanedSecondary else null
        }
        // Mismo tipo o misma notificación que el secundario -> actualizar el secundario sin desplazar al primario
        // (salvo llamadas, que siempre pasan a primer plano).
        if (curSecondary != null && matchesSlot(curSecondary, incoming) && incoming.kind != LiveActivityKind.CALL) {
            return curPrimary to if (allowDualSplit) incoming else null
        }
        // Dos actividades distintas: si Dual Split está permitido, mantenemos la anterior en la segunda cápsula.
        if (!allowDualSplit) {
            return incoming to null
        }
        // Prioridad: CALL > RECORDING > NAVIGATION/TIMER > MUSIC > HYPERCHARGE
        return if (priorityOf(incoming.kind) >= priorityOf(curPrimary.kind)) {
            incoming to curPrimary
        } else {
            curPrimary to incoming
        }
    }

    private fun matchesSlot(existing: ActivitySlot, incoming: ActivitySlot): Boolean =
        (existing.notificationKey != null && existing.notificationKey == incoming.notificationKey) ||
            existing.kind == incoming.kind

    private fun priorityOf(kind: LiveActivityKind): Int = when (kind) {
        LiveActivityKind.CALL -> 100
        LiveActivityKind.RECORDING -> 80
        LiveActivityKind.TIMER -> 70
        LiveActivityKind.NAVIGATION -> 65
        LiveActivityKind.MUSIC -> 50
        LiveActivityKind.HYPERCHARGE -> 20
        LiveActivityKind.EARBUDS -> 15
        LiveActivityKind.NOTIFICATION -> 10
        LiveActivityKind.NONE -> 0
    }

    /** Mensajes (WhatsApp, Telegram…) o conexión de auriculares: banner temporal que restaura el estado previo. */
    fun showTransientActivity(
        slot: ActivitySlot,
        durationMs: Long = TRANSIENT_NOTIFICATION_MS,
        expanded: Boolean = true,
    ) {
        val current = _state.value
        if (current.primaryKind == LiveActivityKind.CALL) return
        if (snapshotBeforeTransient == null) {
            snapshotBeforeTransient = TransientSnapshot(current.primary, current.secondary, current.mode)
        }
        scheduler.cancel(transientToken)
        update { cur ->
            cur.copy(
                mode = if (expanded) IslandMode.EXPANDED else IslandMode.COMPACT,
                primary = slot,
                secondary = if (expanded) cur.secondary else null,
            )
        }
        scheduler.postDelayed(transientToken, durationMs) { restoreAfterTransient() }
    }

    private fun restoreAfterTransient() {
        val previous = snapshotBeforeTransient
        snapshotBeforeTransient = null
        update { cur ->
            if (cur.primaryKind != LiveActivityKind.NOTIFICATION && cur.primaryKind != LiveActivityKind.EARBUDS) {
                return@update cur
            }
            val prevPrimary = previous?.primary
            val restoredMode = when {
                prevPrimary == null -> IslandMode.IDLE
                previous?.mode == IslandMode.EXPANDED -> IslandMode.EXPANDED
                else -> IslandMode.COMPACT
            }
            cur.copy(
                mode = restoredMode,
                primary = prevPrimary,
                secondary = previous?.secondary,
            )
        }
    }

    private fun cancelTransient() {
        scheduler.cancel(transientToken)
        snapshotBeforeTransient = null
    }

    /** Elimina la actividad asociada a una notificación retirada (primaria, secundaria o en snapshot). */
    @Suppress("UNUSED_PARAMETER")
    fun clearActivity(notificationKey: String?, packageName: String) {
        // Limpiar también del snapshot pendiente si existiera
        snapshotBeforeTransient?.let { snap ->
            val pRemoved = snap.primary != null && matchesKey(snap.primary, notificationKey)
            val sRemoved = snap.secondary != null && matchesKey(snap.secondary, notificationKey)
            if (pRemoved || sRemoved) {
                snapshotBeforeTransient = when {
                    pRemoved && sRemoved -> null
                    pRemoved -> snap.copy(primary = snap.secondary, secondary = null)
                    else -> snap.copy(secondary = null)
                }
            }
        }

        update { cur ->
            val pMatches = cur.primary != null && matchesKey(cur.primary, notificationKey)
            val sMatches = cur.secondary != null && matchesKey(cur.secondary, notificationKey)
            if (!pMatches && !sMatches) return@update cur

            when {
                pMatches && sMatches -> cur.copy(mode = IslandMode.IDLE, primary = null, secondary = null)
                pMatches -> {
                    val promoted = cur.secondary
                    if (promoted != null) {
                        cur.copy(mode = IslandMode.COMPACT, primary = promoted, secondary = null)
                    } else {
                        cur.copy(mode = IslandMode.IDLE, primary = null, secondary = null)
                    }
                }
                else -> cur.copy(secondary = null)
            }
        }
    }

    /**
     * Empareja SOLO por clave de notificación.
     *
     * El respaldo anterior por `packageName` borraba actividades que no provenían de esa
     * notificación: retirar cualquier aviso de `com.miui.securitycenter` apagaba la tarjeta de
     * carga, y uno de Spotify podía apagar la música (defecto 5.4 de `docs/PLAN-E1.md`).
     */
    private fun matchesKey(slot: ActivitySlot, notificationKey: String?): Boolean =
        notificationKey != null && slot.notificationKey == notificationKey

    /** Elimina cualquier actividad activa de un tipo específico (p. ej. al desactivar un módulo). */
    fun clearKind(kind: LiveActivityKind) {
        snapshotBeforeTransient?.let { snap ->
            val pMatch = snap.primary?.kind == kind
            val sMatch = snap.secondary?.kind == kind
            if (pMatch || sMatch) {
                snapshotBeforeTransient = when {
                    pMatch && sMatch -> null
                    pMatch -> snap.copy(primary = snap.secondary, secondary = null)
                    else -> snap.copy(secondary = null)
                }
            }
        }
        update { cur ->
            val pMatch = cur.primary?.kind == kind
            val sMatch = cur.secondary?.kind == kind
            if (!pMatch && !sMatch) return@update cur
            when {
                pMatch && sMatch -> cur.copy(mode = IslandMode.IDLE, primary = null, secondary = null)
                pMatch -> {
                    val promoted = cur.secondary
                    cur.copy(
                        mode = if (promoted != null) IslandMode.COMPACT else IslandMode.IDLE,
                        primary = promoted,
                        secondary = null,
                    )
                }
                else -> cur.copy(secondary = null)
            }
        }
    }

    fun collapseToIdle() {
        cancelTransient()
        update { cur ->
            cur.copy(
                mode = IslandMode.IDLE,
                primary = null,
                secondary = null,
            )
        }
    }

    /** Telemetría de batería con potencia estimada claramente etiquetada. */
    fun onBatteryChanged(
        percent: Int,
        charging: Boolean,
        estimatedWatts: Float,
        enabled: Boolean = true,
        allowDualSplit: Boolean = true,
    ) {
        if (!enabled) {
            update { it.copy(batteryPercent = percent, isCharging = charging, estimatedWatts = estimatedWatts) }
            clearKind(LiveActivityKind.HYPERCHARGE)
            return
        }

        if (!charging) {
            update { it.copy(batteryPercent = percent, isCharging = false, estimatedWatts = 0f) }
            clearKind(LiveActivityKind.HYPERCHARGE)
            return
        }

        val chargeSlot = ActivitySlot(
            kind = LiveActivityKind.HYPERCHARGE,
            title = ChargingEstimator.formatTitle(estimatedWatts, percent),
            subtitle = ChargingEstimator.formatSubtitle(percent, estimatedWatts),
            appLabel = "Batería",
            packageName = "com.miui.securitycenter",
        )
        update { it.copy(batteryPercent = percent, isCharging = true, estimatedWatts = estimatedWatts) }

        val cur = _state.value
        when {
            cur.primary == null || cur.primaryKind == LiveActivityKind.HYPERCHARGE -> {
                showActivity(
                    slot = chargeSlot,
                    preferredMode = if (cur.mode == IslandMode.EXPANDED) IslandMode.EXPANDED else IslandMode.COMPACT,
                    allowDualSplit = allowDualSplit,
                )
            }
            allowDualSplit && (cur.secondary == null || cur.secondaryKind == LiveActivityKind.HYPERCHARGE) -> {
                update { state -> state.copy(secondary = chargeSlot) }
            }
        }
    }

    /**
     * Enciende/apaga la ranura de una fuente de privacidad y recalcula el indicador.
     * Varias fuentes pueden estar activas a la vez sin pisarse.
     */
    fun setPrivacySource(source: PrivacySource, active: Boolean) {
        val next = PrivacySignals.apply(privacySources.toSet(), source, active)
        privacySources.clear()
        privacySources.addAll(next)
        update {
            it.copy(
                privacyCameraActive = PrivacySignals.isCameraActive(next),
                privacyMicActive = PrivacySignals.isMicActive(next),
            )
        }
    }

    /** Indicador de cámara (fuente: cámara frontal en uso). */
    fun setPrivacyCamera(active: Boolean) = setPrivacySource(PrivacySource.CAMERA_FRONT, active)

    /** Indicador de micrófono (fuente: grabación de audio del sistema). */
    fun setPrivacyMic(active: Boolean) = setPrivacySource(PrivacySource.MIC_AUDIO, active)

    /** Apaga todas las fuentes (módulo desactivado o servicio destruido). */
    fun clearPrivacy() {
        privacySources.clear()
        update { it.copy(privacyCameraActive = false, privacyMicActive = false) }
    }

    /** Secuencia Face ID / Huella: escaneo → verificado → estado anterior. */
    fun playUnlockAnimation(style: UnlockAnimStyle) {
        // AUTO necesita las capacidades del dispositivo: se resuelve antes de llamar aquí.
        if (style == UnlockAnimStyle.OFF || style == UnlockAnimStyle.AUTO) return
        scheduler.cancel(unlockToken)
        update { it.copy(unlockStyleActive = style, unlockPhase = UnlockPhase.SCANNING) }
        scheduler.postDelayed(unlockToken, UNLOCK_SCAN_MS) {
            update { it.copy(unlockPhase = UnlockPhase.UNLOCKED) }
        }
        scheduler.postDelayed(unlockToken, UNLOCK_TOTAL_MS) {
            update { it.copy(unlockStyleActive = UnlockAnimStyle.OFF, unlockPhase = UnlockPhase.NONE) }
        }
    }

    /** Reinicio completo (útil para pruebas unitarias y limpieza del servicio). */
    internal fun resetForTesting() {
        scheduler.cancel(unlockToken)
        scheduler.cancel(transientToken)
        snapshotBeforeTransient = null
        privacySources.clear()
        _state.value = IslandState()
    }
}
