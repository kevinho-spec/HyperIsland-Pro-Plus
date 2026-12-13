package com.hyperisland.redminote13proplus.service

import android.accessibilityservice.AccessibilityService
import android.app.ActivityOptions
import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.display.DisplayManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Display
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.FrameLayout
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.hyperisland.redminote13proplus.biometric.BiometricCapabilities
import com.hyperisland.redminote13proplus.biometric.UnlockMethodResolver
import com.hyperisland.redminote13proplus.config.IslandPreferences
import com.hyperisland.redminote13proplus.config.IslandSettings
import com.hyperisland.redminote13proplus.config.UnlockAnimStyle
import com.hyperisland.redminote13proplus.overlay.OverlayDiagnostics
import com.hyperisland.redminote13proplus.state.ActivitySlot
import com.hyperisland.redminote13proplus.state.ChargingEstimator
import com.hyperisland.redminote13proplus.state.IslandStateHolder
import com.hyperisland.redminote13proplus.state.LiveActivityKind
import com.hyperisland.redminote13proplus.state.PrivacySource
import com.hyperisland.redminote13proplus.ui.DynamicIslandRoot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Servicio de accesibilidad que muestra la Isla Dinámica sobre la cámara frontal del
 * Redmi Note 13 Pro+ 5G (`TYPE_ACCESSIBILITY_OVERLAY`, `canRetrieveWindowContent=false`).
 *
 * - Recorte de cámara: `LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS` + `FLAG_LAYOUT_NO_LIMITS`.
 * - Toques exteriores: `FLAG_WATCH_OUTSIDE_TOUCH` contrae la Isla expandida sin bloquear
 *   ni interceptar los toques hacia la aplicación situada debajo.
 * - 120 Hz: solicita únicamente mediante APIs públicas (`DisplayManager`, `supportedModes`
 *   compatibles con la resolución activa, `preferredDisplayModeId` y `preferredRefreshRate`)
 *   y degrada limpiamente si el modo no está disponible o si HyperOS lo limita.
 * - Auriculares Bluetooth y puntos de privacidad: detectados mediante APIs públicas de
 *   `AudioManager` y `CameraManager` sin requerir permisos Bluetooth, `CAMERA` ni `RECORD_AUDIO`.
 */
class DynamicIslandOverlayService : AccessibilityService(), LifecycleOwner, SavedStateRegistryOwner {

    companion object {
        private const val TAG = "HyperIslandOverlay"

        /** true mientras el servicio está vinculado y la superposición está activa. */
        @Volatile
        var isRunning: Boolean = false
            private set
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    private val mainHandler = Handler(Looper.getMainLooper())

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var settingsJob: Job? = null

    private var windowManager: WindowManager? = null
    private var keyguardManager: KeyguardManager? = null
    private var audioManager: AudioManager? = null
    private var cameraManager: CameraManager? = null
    private var container: IslandWindowContainer? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    /** Capacidades biométricas declaradas por el sistema (no dicen qué método se usó). */
    private var biometricCaps = BiometricCapabilities()

    private var receiverRegistered = false
    private var audioCallbackRegistered = false
    private var recordingCallbackRegistered = false
    private var cameraCallbackRegistered = false

    private val knownBluetoothDeviceIds = mutableSetOf<Int>()
    /** Cámaras cuyo uso enciende el punto verde (solo la frontal: es la que tapa la Isla). */
    private val frontCameraIds = mutableSetOf<String>()
    /** Cámaras frontales ahora mismo no disponibles (en uso o reservadas). */
    private val unavailableCameraIds = mutableSetOf<String>()

    /**
     * Broadcasts protegidos del sistema: solo Android puede emitirlos, por lo que
     * `RECEIVER_EXPORTED` es seguro y necesario en Android 14–16 para broadcasts del sistema.
     */
    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_USER_PRESENT -> {
                    // Android no revela qué biometría desbloqueó: se usa la capacidad detectada.
                    val style = IslandPreferences.settings.value.unlockStyle
                    val effective = UnlockMethodResolver.resolve(style, biometricCaps)
                    if (effective != UnlockAnimStyle.OFF) {
                        IslandStateHolder.playUnlockAnimation(effective)
                    }
                    refreshVisibility()
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_SCREEN_OFF -> refreshVisibility()
                Intent.ACTION_BATTERY_CHANGED -> handleBatteryUpdate(intent)
                Intent.ACTION_POWER_DISCONNECTED -> IslandStateHolder.onBatteryChanged(
                    percent = IslandStateHolder.state.value.batteryPercent,
                    charging = false,
                    estimatedWatts = 0f,
                    enabled = IslandPreferences.settings.value.enableHyperCharge120W,
                    allowDualSplit = IslandPreferences.settings.value.enableDualSplitPill,
                )
            }
        }
    }

    /**
     * Detecta auriculares Bluetooth (A2DP, SCO, BLE Audio) usando `AudioDeviceCallback`
     * sin solicitar permisos peligrosos de Bluetooth.
     */
    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
            val cfg = IslandPreferences.settings.value
            val newlyConnected = addedDevices.firstOrNull { device ->
                isBluetoothHeadset(device) && knownBluetoothDeviceIds.add(device.id)
            } ?: return
            if (!cfg.enableBluetoothBuds) return

            val deviceName = newlyConnected.productName?.toString()?.trim()
                ?.takeIf { it.isNotBlank() } ?: "Auriculares Bluetooth"
            IslandStateHolder.showTransientActivity(
                slot = ActivitySlot(
                    kind = LiveActivityKind.EARBUDS,
                    title = deviceName,
                    subtitle = "Conectados · audio Bluetooth",
                    appLabel = "Audio",
                ),
                durationMs = IslandStateHolder.TRANSIENT_EARBUDS_MS,
                expanded = false,
            )
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
            removedDevices.forEach { knownBluetoothDeviceIds.remove(it.id) }
        }
    }

    /**
     * Detecta apertura/cierre de cámara mediante `CameraManager.AvailabilityCallback`
     * sin requerir permiso `CAMERA`.
     */
    private val cameraAvailabilityCallback = object : CameraManager.AvailabilityCallback() {
        override fun onCameraUnavailable(cameraId: String) {
            // Ignorar cámaras traseras: antes encendían el punto verde al hacer una foto (5.2).
            if (frontCameraIds.isNotEmpty() && cameraId !in frontCameraIds) return
            unavailableCameraIds.add(cameraId)
            syncPrivacy()
        }

        override fun onCameraAvailable(cameraId: String) {
            if (cameraId !in unavailableCameraIds) return
            unavailableCameraIds.remove(cameraId)
            syncPrivacy()
        }
    }

    /**
     * Hook complementario de grabación de audio sin requerir permiso `RECORD_AUDIO`.
     */
    private val audioRecordingCallback = object : AudioManager.AudioRecordingCallback() {
        override fun onRecordingConfigChanged(configs: List<AudioRecordingConfiguration>) {
            if (!IslandPreferences.settings.value.enablePrivacyDots) {
                IslandStateHolder.setPrivacySource(PrivacySource.MIC_AUDIO, false)
                return
            }
            // Antes solo se encendía y nunca se apagaba (el punto quedaba fijo, defecto 5.1).
            IslandStateHolder.setPrivacySource(PrivacySource.MIC_AUDIO, configs.isNotEmpty())
        }
    }

    // ------------------------------------------------------------------ ciclo de vida

    override fun onCreate() {
        super.onCreate()
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        IslandPreferences.load(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        cameraManager = getSystemService(Context.CAMERA_SERVICE) as? CameraManager

        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        biometricCaps = resolveBiometricCapabilities()

        attachIslandWindow()
        publishGeometryDiagnostics()
        registerSystemReceiver()
        registerDeviceCallbacks()
        observeSettings()
        isRunning = true
        Log.i(TAG, "HyperIsland Pro+ activo (API ${Build.VERSION.SDK_INT}, ${Build.MODEL})")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            refreshVisibility()
        }
    }

    override fun onInterrupt() = Unit

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        publishGeometryDiagnostics()
        refreshVisibility()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        tearDown()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        tearDown()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun tearDown() {
        if (!isRunning && container == null && !receiverRegistered) return
        isRunning = false
        settingsJob?.cancel()
        settingsJob = null
        unregisterDeviceCallbacks()
        if (receiverRegistered) {
            runCatching { unregisterReceiver(systemReceiver) }
            receiverRegistered = false
        }
        container?.let { view -> runCatching { windowManager?.removeViewImmediate(view) } }
        container = null
        layoutParams = null
        OverlayDiagnostics.update { it.copy(windowAttached = false) }
        IslandStateHolder.clearPrivacy()
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
    }

    // ------------------------------------------------------------------ ventana

    private fun attachIslandWindow() {
        if (container != null) return
        val wm = windowManager ?: return
        val cfg = IslandPreferences.settings.value
        val params = buildLayoutParams(cfg)

        val root = IslandWindowContainer(this).apply {
            setViewTreeLifecycleOwner(this@DynamicIslandOverlayService)
            setViewTreeSavedStateRegistryOwner(this@DynamicIslandOverlayService)
            addView(
                ComposeView(context).apply {
                    setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
                    setContent {
                        DynamicIslandRoot(
                            onSingleTap = { IslandStateHolder.expandOrToggle() },
                            onDoubleTap = { openActiveApp() },
                            onSplitPillTap = { IslandStateHolder.swapDual() },
                            onAction = { pendingIntent -> sendPendingIntent(pendingIntent) },
                        )
                    }
                },
            )
        }

        try {
            wm.addView(root, params)
            container = root
            layoutParams = params
            OverlayDiagnostics.update { it.copy(windowAttached = true, lastError = null) }
            refreshVisibility()
        } catch (t: Throwable) {
            Log.e(TAG, "No se pudo añadir la ventana TYPE_ACCESSIBILITY_OVERLAY", t)
            OverlayDiagnostics.update {
                it.copy(
                    windowAttached = false,
                    lastError = t.javaClass.simpleName + ": " + (t.message ?: "sin detalle"),
                )
            }
        }
    }

    private fun buildLayoutParams(cfg: IslandSettings): WindowManager.LayoutParams {
        val density = resources.displayMetrics.density
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = (cfg.offsetXDp * density).toInt()
            y = (cfg.offsetYDp * density).toInt()
            title = "HyperIslandProPlus"
            // Permite dibujar dentro del recorte superior de la cámara frontal (API 30+).
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            applyRefreshRate(this, cfg)
        }
    }

    /**
     * Solicita 120 Hz únicamente con APIs públicas y modos de pantalla compatibles con la
     * resolución activa (`physicalWidth × physicalHeight`). Usa `DisplayManager` como fuente
     * fiable (ya que `Service.getDisplay()` puede lanzar `UnsupportedOperationException` en
     * servicios de accesibilidad). Respeta la preferencia del usuario y degrada si no hay
     * un modo de alta tasa disponible o si HyperOS prioriza el ahorro energético.
     */
    private fun applyRefreshRate(params: WindowManager.LayoutParams, cfg: IslandSettings) {
        if (!cfg.force120Hz) {
            params.preferredDisplayModeId = 0
            params.preferredRefreshRate = 0f
            OverlayDiagnostics.update { it.copy(refreshRateHz = 0f, displayModeId = 0) }
            return
        }
        val bestMode = runCatching {
            val dm = getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val currentDisplay = dm?.getDisplay(Display.DEFAULT_DISPLAY) ?: return@runCatching null
            val activeMode = currentDisplay.mode
            currentDisplay.supportedModes
                .filter {
                    it.physicalWidth == activeMode.physicalWidth &&
                        it.physicalHeight == activeMode.physicalHeight &&
                        it.refreshRate <= 120.5f
                }
                .maxByOrNull { it.refreshRate }
        }.getOrNull()

        if (bestMode != null && bestMode.refreshRate > 60.5f) {
            params.preferredDisplayModeId = bestMode.modeId
            params.preferredRefreshRate = bestMode.refreshRate
        } else {
            params.preferredDisplayModeId = 0
            params.preferredRefreshRate = 0f
        }
        OverlayDiagnostics.update {
            it.copy(
                refreshRateHz = params.preferredRefreshRate,
                displayModeId = params.preferredDisplayModeId,
            )
        }
    }

    /** Observa [IslandPreferences] y actualiza posición, 120 Hz y visibilidad al instante. */
    private fun observeSettings() {
        settingsJob?.cancel()
        settingsJob = serviceScope.launch {
            IslandPreferences.settings.collectLatest { cfg ->
                if (!cfg.enableHyperCharge120W) IslandStateHolder.clearKind(LiveActivityKind.HYPERCHARGE)
                if (!cfg.enableMediaSession) IslandStateHolder.clearKind(LiveActivityKind.MUSIC)
                if (!cfg.enableNavigation) IslandStateHolder.clearKind(LiveActivityKind.NAVIGATION)
                if (!cfg.enableTimer) IslandStateHolder.clearKind(LiveActivityKind.TIMER)
                if (!cfg.enableBluetoothBuds) IslandStateHolder.clearKind(LiveActivityKind.EARBUDS)
                if (!cfg.enablePrivacyDots) {
                    IslandStateHolder.clearPrivacy()
                    IslandStateHolder.clearKind(LiveActivityKind.RECORDING)
                } else {
                    syncPrivacy()
                }

                val view = container ?: return@collectLatest
                val params = layoutParams ?: return@collectLatest
                val density = resources.displayMetrics.density
                params.x = (cfg.offsetXDp * density).toInt()
                params.y = (cfg.offsetYDp * density).toInt()
                applyRefreshRate(params, cfg)
                runCatching { windowManager?.updateViewLayout(view, params) }
                    .onFailure { Log.w(TAG, "updateViewLayout falló", it) }
                refreshVisibility()
            }
        }
    }

    /** Oculta la Isla en pantalla de bloqueo (si el usuario lo desactivó) y en modo horizontal. */
    private fun refreshVisibility() {
        val view = container ?: return
        val cfg = IslandPreferences.settings.value
        val locked = keyguardManager?.isKeyguardLocked == true
        val landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val hidden = (locked && !cfg.showOnLockScreen) || (landscape && cfg.hideInLandscape)
        view.visibility = if (hidden) View.GONE else View.VISIBLE
    }

    // ------------------------------------------------------------------ broadcasts y callbacks

    private fun registerSystemReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        val stickyBattery = ContextCompat.registerReceiver(
            this,
            systemReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED,
        )
        receiverRegistered = true
        // Procesar estado de batería actual si el dispositivo ya estaba conectado al cargador
        stickyBattery?.let { if (it.action == Intent.ACTION_BATTERY_CHANGED) handleBatteryUpdate(it) }
    }

    private fun registerDeviceCallbacks() {
        audioManager?.let { am ->
            knownBluetoothDeviceIds.clear()
            runCatching {
                am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                    .filter(::isBluetoothHeadset)
                    .forEach { knownBluetoothDeviceIds.add(it.id) }
                am.registerAudioDeviceCallback(audioDeviceCallback, mainHandler)
                audioCallbackRegistered = true
            }.onFailure { Log.w(TAG, "No se pudo registrar AudioDeviceCallback", it) }

            runCatching {
                am.registerAudioRecordingCallback(audioRecordingCallback, mainHandler)
                recordingCallbackRegistered = true
            }.onFailure { Log.w(TAG, "No se pudo registrar AudioRecordingCallback", it) }
        }

        cameraManager?.let { cm ->
            unavailableCameraIds.clear()
            frontCameraIds.clear()
            runCatching {
                cm.cameraIdList.forEach { id ->
                    val facing = cm.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.LENS_FACING)
                    if (facing == CameraCharacteristics.LENS_FACING_FRONT) frontCameraIds.add(id)
                }
            }.onFailure { Log.w(TAG, "No se pudo enumerar las cámaras", it) }
            runCatching {
                cm.registerAvailabilityCallback(cameraAvailabilityCallback, mainHandler)
                cameraCallbackRegistered = true
            }.onFailure { Log.w(TAG, "No se pudo registrar CameraManager.AvailabilityCallback", it) }
        }
    }

    private fun unregisterDeviceCallbacks() {
        if (audioCallbackRegistered) {
            runCatching { audioManager?.unregisterAudioDeviceCallback(audioDeviceCallback) }
            audioCallbackRegistered = false
        }
        if (recordingCallbackRegistered) {
            runCatching { audioManager?.unregisterAudioRecordingCallback(audioRecordingCallback) }
            recordingCallbackRegistered = false
        }
        if (cameraCallbackRegistered) {
            runCatching { cameraManager?.unregisterAvailabilityCallback(cameraAvailabilityCallback) }
            cameraCallbackRegistered = false
        }
        knownBluetoothDeviceIds.clear()
        unavailableCameraIds.clear()
        frontCameraIds.clear()
        IslandStateHolder.clearPrivacy()
    }

    private fun isBluetoothHeadset(device: AudioDeviceInfo): Boolean = when (device.type) {
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
        AudioDeviceInfo.TYPE_HEARING_AID,
        AudioDeviceInfo.TYPE_BLE_HEADSET,
        AudioDeviceInfo.TYPE_BLE_SPEAKER,
        -> true
        else -> false
    }

    /** Recalcula el punto verde a partir de las cámaras frontales ocupadas. */
    private fun syncPrivacy() {
        val enabled = IslandPreferences.settings.value.enablePrivacyDots
        IslandStateHolder.setPrivacySource(
            PrivacySource.CAMERA_FRONT,
            enabled && unavailableCameraIds.isNotEmpty(),
        )
    }

    private fun handleBatteryUpdate(intent: Intent) {
        val cfg = IslandPreferences.settings.value
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
        val charging = plugged != 0 &&
            (status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL)
        val percent = if (level >= 0) (level * 100 / scale).coerceIn(0, 100) else 0
        val watts = if (charging) readEstimatedWatts(voltageMv) else 0f
        IslandStateHolder.onBatteryChanged(
            percent = percent,
            charging = charging,
            estimatedWatts = watts,
            enabled = cfg.enableHyperCharge120W,
            allowDualSplit = cfg.enableDualSplitPill,
        )
    }

    private fun readEstimatedWatts(voltageMv: Int): Float {
        val bm = getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return 0f
        val rawCurrent = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        return ChargingEstimator.estimateWatts(rawCurrent, voltageMv)
    }

    private fun resolveBiometricCapabilities(): BiometricCapabilities = BiometricCapabilities(
        hasFingerprint = packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT),
        hasFace = packageManager.hasSystemFeature(PackageManager.FEATURE_FACE),
        deviceSecure = keyguardManager?.isDeviceSecure == true,
    )

    /** Publica la geometría real de pantalla y el recorte de cámara para la pantalla de ajustes. */
    private fun publishGeometryDiagnostics() {
        val wm = windowManager ?: return
        val metrics = runCatching { wm.currentWindowMetrics }.getOrNull() ?: return
        val bounds = metrics.bounds
        val density = resources.displayMetrics.density
        val cutout = runCatching { metrics.windowInsets.displayCutout }.getOrNull()
        val cutoutSummary = if (cutout == null) {
            "sin recorte detectado"
        } else {
            val rects = cutout.boundingRects.joinToString(" · ") { rect ->
                "[" + rect.left + "," + rect.top + " " + rect.width() + "x" + rect.height() + "]"
            }
            "recorte: " + rects.ifBlank { "vacío" }
        }
        OverlayDiagnostics.update {
            it.copy(
                screenSummary = bounds.width().toString() + "x" + bounds.height() +
                    " px · densidad " + density,
                cutoutSummary = cutoutSummary,
            )
        }
    }

    // ------------------------------------------------------------------ acciones

    /**
     * Doble toque: prefiere el `contentIntent` real de la notificación activa; si no existe
     * o fue cancelado, usa el launcher de la aplicación de forma segura y compatible con las
     * restricciones de inicio en segundo plano de Android 14–16.
     */
    private fun openActiveApp() {
        val current = IslandStateHolder.state.value
        current.contentIntent?.let { pending ->
            if (sendPendingIntent(pending)) {
                IslandStateHolder.collapseIfExpanded()
                return
            }
        }
        val pkg = current.packageName
        if (pkg.isBlank()) return
        val launchIntent = packageManager.getLaunchIntentForPackage(pkg)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        } ?: return
        runCatching { startActivity(launchIntent) }
            .onSuccess { IslandStateHolder.collapseIfExpanded() }
            .onFailure { Log.w(TAG, "No se pudo abrir $pkg desde la Isla", it) }
    }

    /**
     * Envía un `PendingIntent` de la actividad activa (abrir app, play/pausa, contestar, detener…).
     * Protege las constantes de Android 14–15 (API 34–35) y Android 16 (API 36 / BAKLAVA).
     */
    private fun sendPendingIntent(pending: PendingIntent): Boolean {
        val options = ActivityOptions.makeBasic().apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
                setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS,
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                @Suppress("DEPRECATION")
                setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
                )
            }
        }
        return runCatching { pending.send(this, 0, null, null, null, null, options.toBundle()) }
            .onFailure { Log.w(TAG, "PendingIntent cancelado o no disponible", it) }
            .isSuccess
    }
}

/**
 * Contenedor raíz de la ventana. Gracias a `FLAG_WATCH_OUTSIDE_TOUCH` recibe `ACTION_OUTSIDE`
 * cuando el usuario toca cualquier punto fuera de la Isla y la contrae automáticamente
 * sin impedir que la app situada debajo reciba el toque.
 */
private class IslandWindowContainer(context: Context) : FrameLayout(context) {
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE) {
            IslandStateHolder.collapseIfExpanded()
            return true
        }
        return super.dispatchTouchEvent(ev)
    }
}
