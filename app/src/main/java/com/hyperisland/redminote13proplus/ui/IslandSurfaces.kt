package com.hyperisland.redminote13proplus.ui

import android.app.PendingIntent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperisland.redminote13proplus.state.IslandAction
import com.hyperisland.redminote13proplus.state.IslandState
import com.hyperisland.redminote13proplus.state.LiveActivityKind
import com.hyperisland.redminote13proplus.ui.icons.IslandIcons
import java.util.Locale

/**
 * Superficies visuales de iOSKK: la pastilla compacta y la expandida, con el lenguaje de la isla
 * real de iOS (negro puro, radio completo, glifos vectoriales, un acento por actividad y un
 * control blanco dominante).
 *
 * Todo lo que se pinta aquí está conectado a datos reales del estado. Cuando el sistema no ofrece
 * un dato (por ejemplo la portada del álbum o la posición de la pista), **no se inventa**: la UI
 * simplemente no muestra ese elemento.
 */

// ---------------------------------------------------------------------- compacta

@Composable
internal fun IslandCompactSurface(state: IslandState, showPrivacy: Boolean) {
    val chrono = state.primary?.let { rememberChronometerText(it) }
    val accent = kindColor(state.primaryKind)

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IslandIcon(icon = kindIcon(state.primaryKind), tint = accent, size = 15.dp)
        Spacer(Modifier.width(9.dp))

        // En carga el protagonista es el porcentaje: no se duplica con el título de la tarjeta.
        val headline = if (state.primaryKind == LiveActivityKind.HYPERCHARGE && state.isCharging) {
            "${state.batteryPercent}%"
        } else {
            compactLabel(state)
        }
        Text(
            text = headline,
            color = Color.White,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))

        when (state.primaryKind) {
            LiveActivityKind.MUSIC -> MusicBars(playing = state.isPlaying)
            LiveActivityKind.HYPERCHARGE -> if (state.isCharging && state.estimatedWatts > 1f) {
                Text(
                    text = String.format(Locale.US, "%.0f W", state.estimatedWatts),
                    color = AppleGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            LiveActivityKind.TIMER,
            LiveActivityKind.RECORDING,
            LiveActivityKind.CALL,
            -> if (!chrono.isNullOrBlank()) {
                Text(
                    text = chrono,
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                )
            }
            else -> Unit
        }

        if (showPrivacy) {
            Spacer(Modifier.width(7.dp))
            PrivacyDots(cameraActive = state.privacyCameraActive, micActive = state.privacyMicActive)
        }
    }
}

// ---------------------------------------------------------------------- expandida

@Composable
internal fun IslandExpandedSurface(
    state: IslandState,
    showPrivacy: Boolean,
    onAction: (PendingIntent) -> Unit,
) {
    val body: @Composable () -> Unit = {
        when (state.primaryKind) {
            LiveActivityKind.MUSIC -> MusicExpanded(state, showPrivacy, onAction)
            LiveActivityKind.CALL -> CallExpanded(state, showPrivacy, onAction)
            LiveActivityKind.NAVIGATION -> NavigationExpanded(state, showPrivacy)
            LiveActivityKind.TIMER, LiveActivityKind.RECORDING -> TimerExpanded(state, showPrivacy, onAction)
            LiveActivityKind.HYPERCHARGE -> ChargeExpanded(state)
            else -> GenericExpanded(state, showPrivacy, onAction)
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        body()
    }
}

@Composable
private fun MusicExpanded(
    state: IslandState,
    showPrivacy: Boolean,
    onAction: (PendingIntent) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ArtworkTile(size = 52.dp, accent = kindColor(LiveActivityKind.MUSIC))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.title.ifBlank { "Reproduciendo" },
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (state.subtitle.isNotBlank()) {
                    Text(
                        text = state.subtitle,
                        color = SecondaryText,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (showPrivacy) {
                Spacer(Modifier.width(6.dp))
                PrivacyDots(cameraActive = state.privacyCameraActive, micActive = state.privacyMicActive)
            }
            Spacer(Modifier.width(8.dp))
            MusicBars(playing = state.isPlaying)
        }

        MediaControls(state = state, onAction = onAction)
    }
}

@Composable
private fun MediaControls(state: IslandState, onAction: (PendingIntent) -> Unit) {
    val controls = state.actions
    if (controls.isEmpty()) {
        HintLine("Doble toque para abrir ${state.appLabel.ifBlank { "la app" }}")
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        controls.take(3).forEach { action ->
            MediaControlButton(action = action, isPlaying = state.isPlaying, onAction = onAction)
        }
    }
}

@Composable
private fun MediaControlButton(
    action: IslandAction,
    isPlaying: Boolean,
    onAction: (PendingIntent) -> Unit,
) {
    val icon = mediaIconFor(action, isPlaying)
    when {
        icon == null -> ActionPill(
            label = action.title,
            bg = Color.White.copy(alpha = 0.14f),
            fg = Color.White,
            onClick = { onAction(action.intent) },
        )
        action.isPrimary -> CircleButton(
            size = 42.dp,
            bg = Color.White,
            icon = icon,
            tint = Color.Black,
            onClick = { onAction(action.intent) },
        )
        else -> Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .clickable { onAction(action.intent) },
            contentAlignment = Alignment.Center,
        ) {
            IslandIcon(icon = icon, tint = Color.White.copy(alpha = 0.9f), size = 20.dp)
        }
    }
}

@Composable
private fun CallExpanded(
    state: IslandState,
    showPrivacy: Boolean,
    onAction: (PendingIntent) -> Unit,
) {
    val decline = state.actions.firstOrNull { it.isDestructive }
    val answer = state.actions.firstOrNull { it.isPrimary }

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(AppleGreen.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            IslandIcon(IslandIcons.CallAnswer, AppleGreen, 20.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = state.title.ifBlank { "Llamada" },
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = state.subtitle.ifBlank { state.appLabel },
                color = SecondaryText,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (showPrivacy) {
                Spacer(Modifier.height(4.dp))
                PrivacyDots(cameraActive = state.privacyCameraActive, micActive = state.privacyMicActive)
            }
        }
        if (decline != null) {
            CircleButton(44.dp, AppleRed, IslandIcons.CallEnd, Color.White) { onAction(decline.intent) }
            Spacer(Modifier.width(10.dp))
        }
        if (answer != null) {
            CircleButton(44.dp, AppleGreen, IslandIcons.CallAnswer, Color.White) { onAction(answer.intent) }
        }
    }
}

@Composable
private fun NavigationExpanded(state: IslandState, showPrivacy: Boolean) {
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(AppleGreen.copy(alpha = 0.20f)),
            contentAlignment = Alignment.Center,
        ) {
            IslandIcon(IslandIcons.NavigationArrow, AppleGreen, 22.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = state.title.ifBlank { "Navegación" },
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (state.subtitle.isNotBlank()) {
                Text(
                    text = state.subtitle,
                    color = SecondaryText,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (showPrivacy) {
            PrivacyDots(cameraActive = state.privacyCameraActive, micActive = state.privacyMicActive)
        }
    }
}

@Composable
private fun TimerExpanded(
    state: IslandState,
    showPrivacy: Boolean,
    onAction: (PendingIntent) -> Unit,
) {
    val chrono = state.primary?.let { rememberChronometerText(it) }
    val accent = kindColor(state.primaryKind)

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.20f)),
            contentAlignment = Alignment.Center,
        ) {
            IslandIcon(kindIcon(state.primaryKind), accent, 20.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (state.primaryKind == LiveActivityKind.RECORDING) "Grabando" else "Temporizador",
                color = SecondaryText,
                fontSize = 11.sp,
            )
            Text(
                text = chrono ?: state.title.ifBlank { "—" },
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            )
        }
        state.actions.take(2).forEach { action ->
            CircleButton(
                size = 38.dp,
                bg = Color.White.copy(alpha = 0.14f),
                icon = if (action.isDestructive) IslandIcons.Close else IslandIcons.Pause,
                tint = Color.White,
            ) { onAction(action.intent) }
            Spacer(Modifier.width(8.dp))
        }
        if (showPrivacy) {
            PrivacyDots(cameraActive = state.privacyCameraActive, micActive = state.privacyMicActive)
        }
    }
}

@Composable
private fun ChargeExpanded(state: IslandState) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SkyBlue.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                IslandIcon(IslandIcons.Bolt, SkyBlue, 22.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${state.batteryPercent}%",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = chargeSubtitle(state),
                    color = SecondaryText,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (state.isCharging) {
                IslandIcon(IslandIcons.Battery, AppleGreen, 22.dp)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(state.batteryPercent.coerceIn(0, 100) / 100f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(SkyBlue, AppleGreen))),
            )
        }
    }
}

@Composable
private fun GenericExpanded(
    state: IslandState,
    showPrivacy: Boolean,
    onAction: (PendingIntent) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(kindColor(state.primaryKind).copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                IslandIcon(kindIcon(state.primaryKind), kindColor(state.primaryKind), 20.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.title.ifBlank { state.appLabel.ifBlank { "Actividad" } },
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val sub = state.subtitle.ifBlank { state.appLabel }
                if (sub.isNotBlank()) {
                    Text(
                        text = sub,
                        color = SecondaryText,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (showPrivacy) {
                PrivacyDots(cameraActive = state.privacyCameraActive, micActive = state.privacyMicActive)
            }
        }

        if (state.actions.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.actions.take(3).forEach { action ->
                    ActionPill(
                        label = action.title,
                        bg = when {
                            action.isDestructive -> AppleRed.copy(alpha = 0.26f)
                            action.isPrimary -> AppleGreen.copy(alpha = 0.24f)
                            else -> Color.White.copy(alpha = 0.14f)
                        },
                        fg = when {
                            action.isDestructive -> Color(0xFFFF8A80)
                            action.isPrimary -> AppleGreen
                            else -> Color.White
                        },
                        onClick = { onAction(action.intent) },
                    )
                }
            }
        } else {
            HintLine("Doble toque para abrir ${state.appLabel.ifBlank { "la app" }}")
        }
    }
}

// ---------------------------------------------------------------------- piezas

@Composable
private fun IslandIcon(
    icon: ImageVector,
    tint: Color,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Image(
        imageVector = icon,
        contentDescription = null,
        colorFilter = ColorFilter.tint(tint),
        modifier = modifier.size(size),
    )
}

@Composable
private fun CircleButton(
    size: Dp,
    bg: Color,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        IslandIcon(icon = icon, tint = tint, size = size * 0.52f)
    }
}

@Composable
private fun ActionPill(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HintLine(text: String) {
    Text(
        text = text,
        color = SecondaryText,
        fontSize = 10.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Portada provisional. El estado todavía no recibe `largeIcon` de la notificación, así que no se
 * simula una carátula real: se dibuja un cristal con el acento de la actividad y la nota musical.
 * Cuando el módulo multimedia exponga la imagen real, este tile la mostrará sin cambiar el resto.
 */
@Composable
private fun ArtworkTile(size: Dp, accent: Color) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(13.dp))
            .background(
                Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.55f), accent.copy(alpha = 0.18f), Color(0xFF1A1A22)),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        IslandIcon(IslandIcons.MusicNote, Color.White.copy(alpha = 0.92f), size * 0.42f)
    }
}

// ---------------------------------------------------------------------- utilidades

private fun String.hasAny(vararg needles: String): Boolean {
    val lower = lowercase(Locale.ROOT)
    return needles.any { lower.contains(it) }
}

private fun mediaIconFor(action: IslandAction, isPlaying: Boolean): ImageVector? = when {
    action.title.hasAny("pausa", "pause", "detener la reproducción") -> IslandIcons.Pause
    action.title.hasAny("reproduc", "play", "continuar", "resume") -> IslandIcons.Play
    action.title.hasAny("siguiente", "next", "saltar") -> IslandIcons.Next
    action.title.hasAny("anterior", "previous", "prev", "retroceder") -> IslandIcons.Previous
    action.isDestructive -> IslandIcons.Close
    action.isPrimary -> if (isPlaying) IslandIcons.Pause else IslandIcons.Play
    else -> null
}

internal fun kindIcon(kind: LiveActivityKind): ImageVector = when (kind) {
    LiveActivityKind.MUSIC -> IslandIcons.MusicNote
    LiveActivityKind.CALL -> IslandIcons.CallAnswer
    LiveActivityKind.TIMER -> IslandIcons.Timer
    LiveActivityKind.HYPERCHARGE -> IslandIcons.Bolt
    LiveActivityKind.NOTIFICATION -> IslandIcons.Mail
    LiveActivityKind.NAVIGATION -> IslandIcons.NavigationArrow
    LiveActivityKind.EARBUDS -> IslandIcons.Headphones
    LiveActivityKind.RECORDING -> IslandIcons.RecordDot
    LiveActivityKind.NONE -> IslandIcons.Sparkle
}

private fun chargeSubtitle(state: IslandState): String {
    if (!state.isCharging) return "En batería"
    val watts = state.estimatedWatts
    return if (watts > 1f) {
        String.format(Locale.US, "Cargando · %.0f W (est.)", watts)
    } else {
        "Cargando · potencia no disponible"
    }
}
