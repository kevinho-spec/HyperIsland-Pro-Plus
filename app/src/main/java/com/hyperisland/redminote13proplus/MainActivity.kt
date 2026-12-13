package com.hyperisland.redminote13proplus

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.hyperisland.redminote13proplus.biometric.BiometricCapabilities
import com.hyperisland.redminote13proplus.biometric.UnlockMethodResolver
import com.hyperisland.redminote13proplus.config.IslandPreferences
import com.hyperisland.redminote13proplus.service.DynamicIslandOverlayService
import com.hyperisland.redminote13proplus.service.IslandForegroundService
import com.hyperisland.redminote13proplus.service.IslandNotificationListener
import com.hyperisland.redminote13proplus.state.IslandStateHolder
import com.hyperisland.redminote13proplus.ui.PermissionStatus
import com.hyperisland.redminote13proplus.ui.SetupScreen

/**
 * Pantalla principal de HyperIsland Pro+.
 * Muestra el estado real de los permisos del sistema, enlaces directos a Ajustes de Android/HyperOS
 * y el editor en tiempo real de posición, tamaño, apariencia y actividades en vivo.
 */
class MainActivity : ComponentActivity() {

    private var permissionStatus by mutableStateOf(PermissionStatus())

    /** Si el usuario concede POST_NOTIFICATIONS, arrancamos el servicio persistente que pidió. */
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) IslandForegroundService.start(this)
        refreshPermissions()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        IslandPreferences.load(this)

        // Servicio persistente: se arranca desde primer plano (la Activity) si el usuario lo dejó activo.
        if (IslandPreferences.settings.value.persistentServiceEnabled) {
            startPersistentServiceIfPermitted()
        }

        setContent {
            SetupScreen(
                permissions = permissionStatus,
                onUpdateSettings = { transform -> IslandPreferences.update(this, transform) },
                onResetDefaults = { IslandPreferences.resetToDefaults(this) },
                onPreviewUnlock = { style ->
                    IslandStateHolder.playUnlockAnimation(
                        UnlockMethodResolver.resolve(style, currentBiometricCapabilities()),
                    )
                },
                onTogglePersistentService = ::setPersistentService,
                onOpenOverlaySettings = ::openOverlaySettings,
                onOpenAccessibilitySettings = ::openAccessibilitySettings,
                onOpenNotificationAccess = ::openNotificationAccess,
                onOpenAppDetails = ::openAppDetails,
                onOpenAutostart = ::openHyperOsAutostart,
                onOpenBatterySettings = ::openBatterySettings,
                onRefresh = ::refreshPermissions,
            )
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissions()
    }

    // ------------------------------------------------------------------ permisos

    private fun refreshPermissions() {
        permissionStatus = PermissionStatus(
            overlay = Settings.canDrawOverlays(this),
            accessibility = isAccessibilityServiceEnabled(),
            notificationListener = NotificationManagerCompat
                .getEnabledListenerPackages(this)
                .contains(packageName),
            serviceRunning = DynamicIslandOverlayService.isRunning,
            listenerConnected = IslandNotificationListener.isConnected,
            persistentService = IslandForegroundService.isRunning,
            postNotifications = hasNotificationPermission(),
            biometricSummary = UnlockMethodResolver.describe(
                IslandPreferences.settings.value.unlockStyle,
                currentBiometricCapabilities(),
            ),
            deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        )
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expected = ComponentName(this, DynamicIslandOverlayService::class.java)
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabled)
        return splitter.any { ComponentName.unflattenFromString(it) == expected }
    }

    // ------------------------------------------------------------------ accesos a Ajustes

    private fun openOverlaySettings() {
        startActivitySafely(
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:$packageName".toUri()),
        )
    }

    private fun openAccessibilitySettings() {
        startActivitySafely(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun openNotificationAccess() {
        val component = ComponentName(this, IslandNotificationListener::class.java)
        val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
            Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
            component.flattenToString(),
        )
        if (!startActivitySafely(detail)) {
            startActivitySafely(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
    }

    /** Info de la app: permite habilitar «Permitir ajustes restringidos» (Android 13+). */
    private fun openAppDetails() {
        startActivitySafely(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()),
        )
    }

    /** Inicio automático de HyperOS/MIUI (Seguridad → Permisos → Inicio automático). */
    private fun openHyperOsAutostart() {
        val intent = Intent().setComponent(
            ComponentName(
                "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity",
            ),
        )
        if (!startActivitySafely(intent)) openAppDetails()
    }

    /** Ahorro de batería de HyperOS/Android para configurar «Sin restricciones». */
    private fun openBatterySettings() {
        val miuiBattery = Intent().setComponent(
            ComponentName(
                "com.miui.powerkeeper",
                "com.miui.powerkeeper.ui.HiddenAppsConfigActivity",
            ),
        ).putExtra("package_name", packageName)
            .putExtra("package_label", getString(R.string.app_name))
        if (!startActivitySafely(miuiBattery)) {
            if (!startActivitySafely(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))) {
                openAppDetails()
            }
        }
    }

    // ------------------------------------------------------------------ servicio persistente

    private fun setPersistentService(enabled: Boolean) {
        IslandPreferences.update(this) { it.copy(persistentServiceEnabled = enabled) }
        if (enabled) {
            startPersistentServiceIfPermitted()
        } else {
            IslandForegroundService.stop(this)
        }
        refreshPermissions()
    }

    private fun startPersistentServiceIfPermitted() {
        if (hasNotificationPermission()) {
            IslandForegroundService.start(this)
        } else {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun hasNotificationPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    private fun currentBiometricCapabilities(): BiometricCapabilities = BiometricCapabilities(
        hasFingerprint = packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT),
        hasFace = packageManager.hasSystemFeature(PackageManager.FEATURE_FACE),
        deviceSecure = getSystemService(android.app.KeyguardManager::class.java)?.isDeviceSecure == true,
    )

    private fun startActivitySafely(intent: Intent): Boolean =
        runCatching { startActivity(intent) }.isSuccess
}
