package com.hyperisland.redminote13proplus.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperisland.redminote13proplus.R
import com.hyperisland.redminote13proplus.config.IslandPreferences
import com.hyperisland.redminote13proplus.overlay.OverlayDiagnostics
import com.hyperisland.redminote13proplus.config.IslandSettings
import com.hyperisland.redminote13proplus.config.UnlockAnimStyle
import kotlin.math.roundToInt

/** Estado real de permisos y servicios del sistema (recalculado en onResume). */
data class PermissionStatus(
    val overlay: Boolean = false,
    val accessibility: Boolean = false,
    val notificationListener: Boolean = false,
    val serviceRunning: Boolean = false,
    val listenerConnected: Boolean = false,
    /** Servicio en primer plano activo (decisión 6.1). */
    val persistentService: Boolean = false,
    val postNotifications: Boolean = false,
    /** Qué animación de desbloqueo se mostrará realmente (resuelta con capacidades reales). */
    val biometricSummary: String = "",
    val deviceLabel: String = "",
) {
    val coreGranted: Boolean get() = accessibility && notificationListener
}

private val Background = Color(0xFF090A0E)
private val Surface = Color(0xFF131620)
private val SurfaceAlt = Color(0xFF1E2230)
private val Accent = Color(0xFF38BDF8)
private val Success = Color(0xFF30D158)
private val Warning = Color(0xFFFF9F0A)
private val Muted = Color(0xFF9CA3AF)
private val TextPrimary = Color(0xFFF2F4F8)

@Composable
fun SetupScreen(
    permissions: PermissionStatus,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
    onResetDefaults: () -> Unit,
    onPreviewUnlock: (UnlockAnimStyle) -> Unit,
    onTogglePersistentService: (Boolean) -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenAppDetails: () -> Unit,
    onOpenAutostart: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onRefresh: () -> Unit,
) {
    val cfg by IslandPreferences.settings.collectAsState()
    val diagnostics by OverlayDiagnostics.state.collectAsState()
    val context = LocalContext.current
    val versionLabel = remember {
        runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            "${info.versionName} (${info.longVersionCode})"
        }.getOrDefault("1.0.2")
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            background = Background,
            surface = Surface,
            onPrimary = Color.Black,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "iOSKK",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Isla Dinámica nativa · Redmi Note 13 Pro+ 5G (zircon) · HyperOS 3 / Android 16",
                color = Accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
            if (permissions.deviceLabel.isNotBlank()) {
                Text(text = permissions.deviceLabel, color = Muted, fontSize = 11.sp)
            }

            StatusBanner(permissions)

            SectionCard(title = "1. Permisos y estabilidad en HyperOS") {
                PermissionRow(
                    title = "Accesibilidad (obligatorio) · superpone la Isla sobre la cámara",
                    granted = permissions.accessibility,
                    actionLabel = "Activar",
                    onClick = onOpenAccessibilitySettings,
                )
                PermissionRow(
                    title = "Acceso a notificaciones (obligatorio) · música, llamadas, mensajes, navegación",
                    granted = permissions.notificationListener,
                    actionLabel = "Conceder",
                    onClick = onOpenNotificationAccess,
                )
                PermissionRow(
                    title = "Superposición (opcional) · mejora la apertura de apps con doble toque en HyperOS",
                    granted = permissions.overlay,
                    actionLabel = "Permitir",
                    onClick = onOpenOverlaySettings,
                )
                Text(
                    text = "Bloqueo «Ajuste restringido» (Android 13+): si el interruptor de Accesibilidad aparece bloqueado al instalar por APK, pulsa «Info de la app» → menú ⋮ → «Permitir ajustes restringidos» y vuelve a Accesibilidad.",
                    color = Muted,
                    fontSize = 11.sp,
                )
                Text(
                    text = "Recomendado en HyperOS: activa «Inicio automático» y establece «Ahorro de batería → Sin restricciones» para evitar que el sistema detenga el servicio.",
                    color = Muted,
                    fontSize = 11.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton(label = "Info de la app", modifier = Modifier.weight(1f), onClick = onOpenAppDetails)
                    SecondaryButton(label = "Inicio automático", modifier = Modifier.weight(1f), onClick = onOpenAutostart)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton(label = "Batería sin restr.", modifier = Modifier.weight(1f), onClick = onOpenBatterySettings)
                    SecondaryButton(label = "Comprobar estado", modifier = Modifier.weight(1f), onClick = onRefresh)
                }
                SettingSwitch(
                    title = "Servicio persistente (opcional)",
                    subtitle = "Mantiene la Isla viva en segundo plano con una notificación fija que puedes detener. " +
                        "No hace trabajo en segundo plano: sin wakelocks ni temporizadores.",
                    checked = cfg.persistentServiceEnabled,
                    onCheckedChange = onTogglePersistentService,
                )
            }

            SectionCard(title = "2. Editor de posición y tamaño (en tiempo real)") {
                SettingSlider("Posición vertical (Y)", cfg.offsetYDp, 0f..36f, "dp") { v ->
                    onUpdateSettings { it.copy(offsetYDp = v) }
                }
                SettingSlider("Posición horizontal (X)", cfg.offsetXDp, -24f..24f, "dp") { v ->
                    onUpdateSettings { it.copy(offsetXDp = v) }
                }
                SettingSlider("Ancho en reposo", cfg.baseWidthDp, 80f..170f, "dp") { v ->
                    onUpdateSettings { it.copy(baseWidthDp = v) }
                }
                SettingSlider("Altura en reposo", cfg.baseHeightDp, 22f..44f, "dp") { v ->
                    onUpdateSettings { it.copy(baseHeightDp = v) }
                }
                SettingSlider("Radio de esquinas", cfg.cornerRadiusDp, 12f..30f, "dp") { v ->
                    onUpdateSettings { it.copy(cornerRadiusDp = v) }
                }
                Text(
                    text = "La calibración inicial está centrada para la perforación superior del Redmi Note 13 Pro+ 5G (X = 0 dp). Ajusta libremente si tu versión de HyperOS o DPI desplaza la cámara.",
                    color = Muted,
                    fontSize = 11.sp,
                )
                TextButton(onClick = onResetDefaults) {
                    Text("Restablecer calibración centrada Redmi Note 13 Pro+ 5G", color = Accent)
                }
            }

            SectionCard(title = "3. Apariencia AMOLED y rendimiento") {
                SettingSwitch(
                    title = "Modo permanente",
                    subtitle = "Mantiene la cápsula negra #000000 visible aunque no haya actividades activas",
                    checked = cfg.alwaysVisiblePermanent,
                ) { v -> onUpdateSettings { it.copy(alwaysVisiblePermanent = v) } }
                SettingSwitch(
                    title = "Solicitar fluidez a 120 Hz",
                    subtitle = "Vota un modo compatible con la resolución activa mediante APIs públicas (HyperOS decide la tasa efectiva)",
                    checked = cfg.force120Hz,
                ) { v -> onUpdateSettings { it.copy(force120Hz = v) } }
                SettingSwitch(
                    title = "Borde OLED sutil",
                    subtitle = "Aumenta la legibilidad sobre apps con cabecera blanca o clara",
                    checked = cfg.showOledRim,
                ) { v -> onUpdateSettings { it.copy(showOledRim = v) } }
                SettingSwitch(
                    title = "Respuesta háptica",
                    subtitle = "Vibración sutil al expandir o abrir la aplicación activa",
                    checked = cfg.hapticFeedback,
                ) { v -> onUpdateSettings { it.copy(hapticFeedback = v) } }
                SettingSwitch(
                    title = "Mostrar en pantalla de bloqueo",
                    subtitle = "Mantiene la Isla visible sobre el bloqueo si el sistema lo permite",
                    checked = cfg.showOnLockScreen,
                ) { v -> onUpdateSettings { it.copy(showOnLockScreen = v) } }
                SettingSwitch(
                    title = "Ocultar en horizontal",
                    subtitle = "Evita interferir en juegos y vídeo a pantalla completa",
                    checked = cfg.hideInLandscape,
                ) { v -> onUpdateSettings { it.copy(hideInLandscape = v) } }
                Text(
                    text = "Gestos: 1 toque expande · doble toque abre la app activa · tocar fuera contrae automáticamente.",
                    color = Muted,
                    fontSize = 11.sp,
                )
            }

            SectionCard(title = "4. Animación de desbloqueo estilo Apple") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip("Auto", cfg.unlockStyle == UnlockAnimStyle.AUTO, Modifier.weight(1f)) {
                        onUpdateSettings { it.copy(unlockStyle = UnlockAnimStyle.AUTO) }
                        onPreviewUnlock(UnlockAnimStyle.AUTO)
                    }
                    ChoiceChip("Face ID", cfg.unlockStyle == UnlockAnimStyle.FACE_ID, Modifier.weight(1f)) {
                        onUpdateSettings { it.copy(unlockStyle = UnlockAnimStyle.FACE_ID) }
                        onPreviewUnlock(UnlockAnimStyle.FACE_ID)
                    }
                    ChoiceChip("Huella", cfg.unlockStyle == UnlockAnimStyle.FINGERPRINT, Modifier.weight(1f)) {
                        onUpdateSettings { it.copy(unlockStyle = UnlockAnimStyle.FINGERPRINT) }
                        onPreviewUnlock(UnlockAnimStyle.FINGERPRINT)
                    }
                    ChoiceChip("Off", cfg.unlockStyle == UnlockAnimStyle.OFF, Modifier.weight(1f)) {
                        onUpdateSettings { it.copy(unlockStyle = UnlockAnimStyle.OFF) }
                    }
                }
                if (permissions.biometricSummary.isNotBlank()) {
                    Text(
                        text = permissions.biometricSummary,
                        color = Accent,
                        fontSize = 11.sp,
                    )
                }
                Text(
                    text = "Limitación real de Android: el sistema NO revela si desbloqueaste con rostro, huella o PIN. " +
                        "HyperIsland detecta qué biometría existe en el equipo y reproduce una única animación coherente; " +
                        "no simula información que el sistema no proporciona.",
                    color = Muted,
                    fontSize = 11.sp,
                )
            }

            SectionCard(title = "5. Actividades en vivo") {
                SettingSwitch("Música (MediaSession / MediaStyle)", "Estado de reproducción real y controles de la app", cfg.enableMediaSession) { v ->
                    onUpdateSettings { it.copy(enableMediaSession = v) }
                }
                SettingSwitch("Llamadas", "Controles directos para contestar o colgar", cfg.enableCalls) { v ->
                    onUpdateSettings { it.copy(enableCalls = v) }
                }
                SettingSwitch("Mensajes (WhatsApp, Telegram…)", "Aviso temporal de 6 s que restaura la actividad previa", cfg.enableNotifications) { v ->
                    onUpdateSettings { it.copy(enableNotifications = v) }
                }
                SettingSwitch("Navegación (Google Maps, Waze)", "Indicaciones activas giro a giro", cfg.enableNavigation) { v ->
                    onUpdateSettings { it.copy(enableNavigation = v) }
                }
                SettingSwitch("Temporizador y cronómetro", "Tiempo en vivo desde notificaciones con cronómetro", cfg.enableTimer) { v ->
                    onUpdateSettings { it.copy(enableTimer = v) }
                }
                SettingSwitch("Carga HyperCharge (potencia estimada)", "Porcentaje real y potencia estimada vía BatteryManager", cfg.enableHyperCharge120W) { v ->
                    onUpdateSettings { it.copy(enableHyperCharge120W = v) }
                }
                SettingSwitch("Auriculares Bluetooth", "Detectados con AudioManager sin permisos Bluetooth", cfg.enableBluetoothBuds) { v ->
                    onUpdateSettings { it.copy(enableBluetoothBuds = v) }
                }
                SettingSwitch("Indicadores de privacidad (cámara / mic)", "Punto verde por CameraManager y naranja en llamadas/grabaciones", cfg.enablePrivacyDots) { v ->
                    onUpdateSettings { it.copy(enablePrivacyDots = v) }
                }
                SettingSwitch("Dual Split-Pill", "Dos cápsulas separadas para dos actividades simultáneas", cfg.enableDualSplitPill) { v ->
                    onUpdateSettings { it.copy(enableDualSplitPill = v) }
                }
            }

            SectionCard(title = "6. Privacidad y permisos") {
                Text(
                    text = "• Sin permiso de Internet: los datos de notificaciones se procesan exclusivamente en el teléfono y nunca salen del dispositivo.\n" +
                        "• Accesibilidad con canRetrieveWindowContent=false: no lee textos, pantallas ni contraseñas; solo dibuja la ventana TYPE_ACCESSIBILITY_OVERLAY.\n" +
                        "• Notificaciones: lee únicamente las notificaciones activas para mostrar controles y PendingIntent reales.\n" +
                        "• Sin QUERY_ALL_PACKAGES, sin permisos Bluetooth, sin CAMERA ni RECORD_AUDIO.",
                    color = Muted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                )
            }

            SectionCard(title = "7. Diagnóstico") {
                Text(
                    text = diagnostics.summary,
                    color = if (diagnostics.windowAttached) Success else Warning,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "Pantalla: ${diagnostics.screenSummary}",
                    color = Muted,
                    fontSize = 11.sp,
                )
                Text(
                    text = "Recorte de cámara: ${diagnostics.cutoutSummary}",
                    color = Muted,
                    fontSize = 11.sp,
                )
                Text(
                    text = "Accesibilidad: " + (if (permissions.accessibility) "activa" else "desactivada") +
                        " · Oyente de notificaciones: " + (if (permissions.listenerConnected) "conectado" else "desconectado") +
                        " · Servicio persistente: " + (if (permissions.persistentService) "activo" else "detenido"),
                    color = Muted,
                    fontSize = 11.sp,
                )
                Text(
                    text = "Notificaciones permitidas: " +
                        (if (permissions.postNotifications) "sí" else "no (el servicio persistente no mostrará su aviso)"),
                    color = Muted,
                    fontSize = 11.sp,
                )
            }

            SectionCard(title = stringResource(R.string.about_title)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.ioskk_logo),
                        contentDescription = "Logotipo de iOSKK",
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(18.dp)),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("iOSKK", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text("Versión $versionLabel", color = Muted, fontSize = 11.sp)
                        Text(
                            "com.hyperisland.redminote13proplus",
                            color = Muted,
                            fontSize = 10.sp,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.about_privacy),
                    color = Muted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                )
                Text(
                    text = "Diseño e ingeniería originales. Logotipo del propietario del proyecto. " +
                        "Sin dependencias de terceros con acceso a red.",
                    color = Muted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                )
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

// ====================================================================== componentes

@Composable
private fun StatusBanner(permissions: PermissionStatus) {
    val ready = permissions.coreGranted && permissions.serviceRunning
    val color = if (ready) Success else Warning
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
            .padding(14.dp),
    ) {
        Text(
            text = if (ready) "● Isla Dinámica activa" else "● Configuración pendiente",
            color = color,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = when {
                ready -> buildString {
                    append("Superposición activa")
                    if (permissions.listenerConnected) append(" · oyente de notificaciones conectado")
                    if (!permissions.overlay) append(" · permiso de superposición opcional sin conceder")
                }
                !permissions.accessibility -> "Activa el servicio de Accesibilidad para dibujar la Isla sobre la cámara."
                !permissions.notificationListener -> "Concede Acceso a notificaciones para mostrar actividades en vivo."
                else -> "Permisos concedidos; esperando a que HyperOS vincule el servicio…"
            },
            color = Color.White.copy(alpha = 0.88f),
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Surface, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(text = title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        content()
    }
}

@Composable
private fun PermissionRow(title: String, granted: Boolean, actionLabel: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (granted) "✓" else "!",
            color = if (granted) Success else Warning,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            color = Color.White,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f),
        )
        if (!granted) {
            Button(
                onClick = onClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color.Black),
            ) {
                Text(actionLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        } else {
            TextButton(onClick = onClick) { Text("Abrir", color = Muted, fontSize = 12.sp) }
        }
    }
}

@Composable
private fun SecondaryButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(42.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = SurfaceAlt, contentColor = Color.White),
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SettingSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    suffix: String,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = label, color = Color(0xFFD4D4D8), fontSize = 12.sp)
            Text(
                text = "${value.roundToInt()} $suffix",
                color = Accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
        )
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = Muted, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) Accent else SurfaceAlt,
            contentColor = if (selected) Color.Black else Color.White,
        ),
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
