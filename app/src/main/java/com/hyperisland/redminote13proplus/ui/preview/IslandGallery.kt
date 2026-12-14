package com.hyperisland.redminote13proplus.ui.preview

import android.app.PendingIntent
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperisland.redminote13proplus.designsystem.liquidGlass
import com.hyperisland.redminote13proplus.state.ActivitySlot
import com.hyperisland.redminote13proplus.state.IslandAction
import com.hyperisland.redminote13proplus.state.IslandState
import com.hyperisland.redminote13proplus.state.LiveActivityKind
import com.hyperisland.redminote13proplus.ui.IslandCompactSurface
import com.hyperisland.redminote13proplus.ui.IslandExpandedSurface
import com.hyperisland.redminote13proplus.ui.kindColor

/**
 * Galería de diseño de iOSKK.
 *
 * No se ejecuta en la app: existe para que el CI genere capturas reales en la JVM (Roborazzi) con
 * **las mismas superficies que usa la isla** ([IslandCompactSurface] e [IslandExpandedSurface]), no
 * con maquetas paralelas que puedan desviarse del producto.
 *
 * Los datos son de ejemplo y el propio nombre lo dice: la galería es una previsualización de
 * diseño, no una fuente de datos de actividad.
 */
@Composable
fun IslandGallery() {
    val context = LocalContext.current
    val dummyIntent = remember(context) {
        PendingIntent.getActivity(
            context,
            0,
            Intent(Intent.ACTION_MAIN).setPackage(context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    val music = IslandState(
        primary = ActivitySlot(
            kind = LiveActivityKind.MUSIC,
            title = "Bohemian Rhapsody",
            subtitle = "Queen · A Night at the Opera",
            appLabel = "Spotify",
            isPlaying = true,
            actions = listOf(
                IslandAction("Anterior", dummyIntent),
                IslandAction("Pausar", dummyIntent, isPrimary = true),
                IslandAction("Siguiente", dummyIntent),
            ),
        ),
    )
    val call = IslandState(
        primary = ActivitySlot(
            kind = LiveActivityKind.CALL,
            title = "Ana · móvil",
            subtitle = "Llamada entrante",
            appLabel = "Teléfono",
            actions = listOf(
                IslandAction("Rechazar", dummyIntent, isDestructive = true),
                IslandAction("Contestar", dummyIntent, isPrimary = true),
            ),
        ),
    )
    // Paquete real (el propio iOSKK): en la captura se ve el logotipo que devuelve PackageManager,
    // así la galería demuestra el sistema de iconos con un recurso auténtico y no con un mock.
    val notification = IslandState(
        primary = ActivitySlot(
            kind = LiveActivityKind.NOTIFICATION,
            title = "Nueva actualización disponible",
            subtitle = "Toca para revisar los cambios",
            appLabel = "iOSKK",
            packageName = context.packageName,
            actions = listOf(
                IslandAction("Marcar leído", dummyIntent, isPrimary = true),
                IslandAction("Descartar", dummyIntent, isDestructive = true),
            ),
        ),
    )
    val navigation = IslandState(
        primary = ActivitySlot(
            kind = LiveActivityKind.NAVIGATION,
            title = "Gira a la derecha en Page St",
            subtitle = "A 275 m · Google Maps",
            appLabel = "Maps",
        ),
    )
    val timer = IslandState(
        primary = ActivitySlot(
            kind = LiveActivityKind.TIMER,
            title = "Temporizador",
            subtitle = "Reloj",
            appLabel = "Reloj",
            chronometerBaseMs = System.currentTimeMillis() - 22_000L,
            actions = listOf(IslandAction("Pausar", dummyIntent), IslandAction("Cancelar", dummyIntent, isDestructive = true)),
        ),
    )
    val charge = IslandState(
        primary = ActivitySlot(
            kind = LiveActivityKind.HYPERCHARGE,
            title = "Cargando",
            subtitle = "HyperCharge",
            appLabel = "Sistema",
        ),
        batteryPercent = 87,
        isCharging = true,
        estimatedWatts = 95f,
    )
    val recording = IslandState(
        primary = ActivitySlot(
            kind = LiveActivityKind.RECORDING,
            title = "Grabando",
            subtitle = "Grabadora",
            chronometerBaseMs = System.currentTimeMillis() - 7_000L,
            actions = listOf(IslandAction("Detener", dummyIntent, isDestructive = true)),
        ),
        privacyMicActive = true,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF1E2A3A), Color(0xFF0B0F16), Color(0xFF05070A))),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "iOSKK · superficies de la isla",
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IdlePill()
                CompactCard(state = music, width = 198.dp)
                CompactCard(state = charge, width = 94.dp)
            }

            ExpandedCard(state = music, height = 128.dp)
            ExpandedCard(state = call, height = 84.dp)
            ExpandedCard(state = recording, height = 84.dp)
            ExpandedCard(state = navigation, height = 88.dp)
            ExpandedCard(state = charge, height = 104.dp)
            ExpandedCard(state = notification, height = 96.dp)
        }
    }
}

@Composable
private fun IdlePill() {
    Box(
        modifier = Modifier
            .width(84.dp)
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .liquidGlass(radius = 17.dp, expanded = false, showRim = true),
    )
}

@Composable
private fun CompactCard(state: IslandState, width: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .width(width)
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .liquidGlass(radius = 17.dp, expanded = false, accent = kindColor(state.primaryKind)),
    ) {
        IslandCompactSurface(state = state, showPrivacy = state.hasPrivacyIndicator)
    }
}

@Composable
private fun ExpandedCard(state: IslandState, height: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(36.dp))
            .liquidGlass(
                radius = 36.dp,
                expanded = true,
                accent = kindColor(state.primaryKind),
                tintStrength = 0.7f,
            ),
    ) {
        IslandExpandedSurface(state = state, showPrivacy = state.hasPrivacyIndicator, onAction = {})
    }
}
