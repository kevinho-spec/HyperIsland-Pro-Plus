package com.hyperisland.redminote13proplus.ui

import android.app.PendingIntent
import androidx.compose.foundation.Image
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperisland.redminote13proplus.config.IslandPreferences
import com.hyperisland.redminote13proplus.designsystem.liquidGlass
import com.hyperisland.redminote13proplus.config.UnlockAnimStyle
import com.hyperisland.redminote13proplus.state.ActivitySlot
import com.hyperisland.redminote13proplus.state.IslandAction
import com.hyperisland.redminote13proplus.state.IslandMode
import com.hyperisland.redminote13proplus.state.IslandState
import com.hyperisland.redminote13proplus.state.IslandStateHolder
import com.hyperisland.redminote13proplus.state.LiveActivityKind
import com.hyperisland.redminote13proplus.state.UnlockPhase
import java.util.Locale
import kotlinx.coroutines.delay
import kotlin.math.abs

// Paleta estilo Apple iOS sobre AMOLED puro (#000000)
internal val AppleGreen = Color(0xFF30D158)
internal val AppleOrange = Color(0xFFFF9F0A)
internal val AppleRed = Color(0xFFFF453A)
internal val ApplePurple = Color(0xFFBF5AF2)
internal val SkyBlue = Color(0xFF38BDF8)
internal val SecondaryText = Color(0xFFA1A1AA)

/**
 * Raíz de la Isla Dinámica montada dentro de la ventana `TYPE_ACCESSIBILITY_OVERLAY`.
 *
 * Gestos estilo Apple:
 * - 1 toque sobre la Isla expande/contrae la actividad.
 * - Doble toque abre la app activa (`contentIntent` real o launcher seguro).
 * - Tocar fuera de la Isla contrae automáticamente la expansión (`ACTION_OUTSIDE`).
 * - Sin botón «Contraer» ni «Minimizar»; se conservan los controles propios de cada actividad.
 */
@Composable
fun DynamicIslandRoot(
    onSingleTap: () -> Unit,
    onDoubleTap: () -> Unit,
    onSplitPillTap: () -> Unit,
    onAction: (PendingIntent) -> Unit,
) {
    val state by IslandStateHolder.state.collectAsState()
    val cfg by IslandPreferences.settings.collectAsState()
    val haptic = LocalHapticFeedback.current

    val isUnlocking = state.unlockPhase != UnlockPhase.NONE && state.unlockStyleActive != UnlockAnimStyle.OFF
    val isIdle = state.mode == IslandMode.IDLE
    val showPrivacy = cfg.enablePrivacyDots && state.hasPrivacyIndicator
    val isVisible = isUnlocking || !isIdle || cfg.alwaysVisiblePermanent || showPrivacy

    val hasSplitPill = !isUnlocking &&
        cfg.enableDualSplitPill &&
        state.mode == IslandMode.COMPACT &&
        state.secondary != null

    // Cada actividad tiene su altura natural: una llamada no necesita el alto de un reproductor.
    val expandedHeight = when (state.primaryKind) {
        LiveActivityKind.MUSIC -> 134.dp
        LiveActivityKind.CALL -> 100.dp
        LiveActivityKind.NAVIGATION -> 104.dp
        LiveActivityKind.TIMER, LiveActivityKind.RECORDING -> 100.dp
        LiveActivityKind.HYPERCHARGE -> 118.dp
        else -> if (state.actions.isNotEmpty()) 146.dp else 112.dp
    }

    val targetWidth: Dp = when {
        isUnlocking && state.unlockStyleActive == UnlockAnimStyle.FACE_ID -> 138.dp
        isUnlocking -> 208.dp
        isIdle -> if (showPrivacy) (cfg.baseWidthDp + 18f).dp else cfg.baseWidthDp.dp
        state.mode == IslandMode.COMPACT -> if (hasSplitPill) 186.dp else 228.dp
        else -> 352.dp
    }
    val targetHeight: Dp = when {
        isUnlocking && state.unlockStyleActive == UnlockAnimStyle.FACE_ID -> 138.dp
        isUnlocking -> 54.dp
        isIdle -> cfg.baseHeightDp.dp
        state.mode == IslandMode.COMPACT -> (cfg.baseHeightDp + 5f).dp
        else -> expandedHeight
    }
    val targetRadius: Dp = when {
        isUnlocking && state.unlockStyleActive == UnlockAnimStyle.FACE_ID -> 36.dp
        isUnlocking -> 27.dp
        state.mode == IslandMode.EXPANDED -> 36.dp
        else -> cfg.cornerRadiusDp.dp
    }

    val springSpec = spring<Dp>(
        dampingRatio = cfg.springDampingRatio,
        stiffness = cfg.springStiffness,
    )
    val animWidth by animateDpAsState(targetWidth, springSpec, label = "islandWidth")
    val animHeight by animateDpAsState(targetHeight, springSpec, label = "islandHeight")
    val animRadius by animateDpAsState(targetRadius, springSpec, label = "islandRadius")

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn() + scaleIn(initialScale = 0.84f),
        exit = fadeOut() + scaleOut(targetScale = 0.84f),
        label = "islandVisibility",
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // ---------------- Cápsula principal AMOLED #000000 ----------------
            Box(
                modifier = Modifier
                    .width(animWidth)
                    .height(animHeight)
                    .clip(RoundedCornerShape(animRadius))
                    .liquidGlass(
                        radius = animRadius,
                        expanded = state.mode == IslandMode.EXPANDED || isUnlocking,
                        accent = kindColor(state.primaryKind),
                        // La isla expandida es negra de verdad: el color vive en la carátula,
                        // los controles y el aura, no en un velo sobre toda la superficie.
                        tintStrength = if (state.mode == IslandMode.EXPANDED) 0.7f else 1f,
                        showRim = cfg.showOledRim,
                    )
                    .pointerInput(isIdle, isUnlocking) {
                        if (isIdle || isUnlocking) return@pointerInput
                        detectTapGestures(
                            onTap = {
                                if (cfg.hapticFeedback) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSingleTap()
                            },
                            onDoubleTap = {
                                if (cfg.hapticFeedback) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                onDoubleTap()
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (isUnlocking) {
                    BiometricUnlockContent(style = state.unlockStyleActive, phase = state.unlockPhase)
                } else {
                    AnimatedContent(targetState = state.mode, label = "islandMode") { mode ->
                        when (mode) {
                            IslandMode.IDLE -> IdlePrivacyContent(
                                showPrivacy = showPrivacy,
                                cameraActive = state.privacyCameraActive,
                                micActive = state.privacyMicActive,
                            )
                            IslandMode.COMPACT -> IslandCompactSurface(
                                state = state,
                                showPrivacy = showPrivacy,
                            )
                            IslandMode.EXPANDED -> IslandExpandedSurface(
                                state = state,
                                showPrivacy = showPrivacy,
                                onAction = onAction,
                            )
                        }
                    }
                }
            }

            // ---------------- Dual Split-Pill (segunda cápsula simultánea) ----------------
            val secondarySlot = state.secondary
            if (hasSplitPill && secondarySlot != null) {
                Box(
                    modifier = Modifier
                        .size(animHeight)
                        .clip(CircleShape)
                        .background(Color.Black)
                        .then(
                            if (cfg.showOledRim) {
                                Modifier.border(0.85.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                            } else {
                                Modifier
                            },
                        )
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = {
                                    if (cfg.hapticFeedback) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSplitPillTap()
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    KindGlyph(
                        kind = secondarySlot.kind,
                        activePulse = secondarySlot.kind == LiveActivityKind.CALL ||
                            secondarySlot.kind == LiveActivityKind.RECORDING ||
                            (secondarySlot.kind == LiveActivityKind.HYPERCHARGE && state.isCharging),
                        size = 15.dp,
                    )
                }
            }
        }
    }
}

// ====================================================================== contenido

@Composable
private fun IdlePrivacyContent(
    showPrivacy: Boolean,
    cameraActive: Boolean,
    micActive: Boolean,
) {
    if (!showPrivacy) {
        Spacer(Modifier.fillMaxSize())
        return
    }
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PrivacyDots(cameraActive = cameraActive, micActive = micActive)
    }
}

@Composable
internal fun PrivacyDots(cameraActive: Boolean, micActive: Boolean) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (cameraActive) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(AppleGreen),
            )
        }
        if (micActive) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(AppleOrange),
            )
        }
    }
}

@Composable
private fun KindGlyph(kind: LiveActivityKind, activePulse: Boolean, size: Dp) {
    val alpha = if (activePulse) {
        val transition = rememberInfiniteTransition(label = "glyphPulse")
        val animated by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.42f,
            animationSpec = infiniteRepeatable(tween(650, easing = LinearEasing), RepeatMode.Reverse),
            label = "glyphAlpha",
        )
        animated
    } else {
        1f
    }
    Image(
        imageVector = kindIcon(kind),
        contentDescription = null,
        colorFilter = ColorFilter.tint(kindColor(kind).copy(alpha = alpha)),
        modifier = Modifier.size(size),
    )
}

@Composable
internal fun MusicBars(playing: Boolean) {
    val colors = listOf(SkyBlue, ApplePurple, Color(0xFFE879F9), Color(0xFF7DD3FC))
    val fractions = if (playing) {
        val transition = rememberInfiniteTransition(label = "musicBars")
        val b1 by transition.animateFloat(0.3f, 1f, infiniteRepeatable(tween(620, easing = LinearEasing), RepeatMode.Reverse), label = "b1")
        val b2 by transition.animateFloat(0.9f, 0.35f, infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse), label = "b2")
        val b3 by transition.animateFloat(0.45f, 1f, infiniteRepeatable(tween(740, easing = LinearEasing), RepeatMode.Reverse), label = "b3")
        val b4 by transition.animateFloat(0.7f, 0.25f, infiniteRepeatable(tween(580, easing = LinearEasing), RepeatMode.Reverse), label = "b4")
        listOf(b1, b2, b3, b4)
    } else {
        listOf(0.30f, 0.30f, 0.30f, 0.30f)
    }
    Row(
        modifier = Modifier.height(14.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        fractions.forEachIndexed { index, fraction ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .fillMaxHeight(fraction)
                    .clip(CircleShape)
                    .background(colors[index]),
            )
        }
    }
}

@Composable
internal fun rememberChronometerText(slot: ActivitySlot): String? {
    val base = slot.chronometerBaseMs ?: return null
    var nowMs by remember(base) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(base) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val diffSec = if (slot.isCountDown) {
        ((base - nowMs) / 1000L).coerceAtLeast(0L)
    } else {
        abs(nowMs - base) / 1000L
    }
    val hours = diffSec / 3600L
    val mins = (diffSec % 3600L) / 60L
    val secs = diffSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

// ====================================================================== desbloqueo estilo Apple

@Composable
private fun BiometricUnlockContent(style: UnlockAnimStyle, phase: UnlockPhase) {
    val unlocked = phase == UnlockPhase.UNLOCKED
    val accent = if (unlocked) AppleGreen else SkyBlue
    val glowAlpha = if (unlocked) {
        1f
    } else {
        val transition = rememberInfiniteTransition(label = "unlockPulse")
        val pulse by transition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse),
            label = "unlockAlpha",
        )
        pulse
    }

    if (style == UnlockAnimStyle.FACE_ID) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Canvas(modifier = Modifier.size(60.dp).alpha(glowAlpha)) {
                drawFaceIdGlyph(accent, unlocked)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (unlocked) "Desbloqueado" else "Face ID",
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    } else {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Canvas(modifier = Modifier.size(30.dp).alpha(glowAlpha)) {
                val stroke = Stroke(width = 3.2f, cap = StrokeCap.Round)
                drawCircle(color = accent, radius = size.minDimension * 0.46f, style = stroke)
                drawCircle(color = accent.copy(alpha = 0.7f), radius = size.minDimension * 0.28f, style = stroke)
                drawCircle(color = accent, radius = size.minDimension * 0.10f)
            }
            Text(
                text = if (unlocked) "Huella verificada" else "Huella óptica…",
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(text = if (unlocked) "✓" else "◎", color = accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun DrawScope.drawFaceIdGlyph(color: Color, unlocked: Boolean) {
    val stroke = Stroke(width = 5f, cap = StrokeCap.Round)
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = color,
        topLeft = Offset(6f, 6f),
        size = Size(w - 12f, h - 12f),
        cornerRadius = CornerRadius(22f, 22f),
        style = stroke,
    )
    if (unlocked) {
        drawLine(color, Offset(w * 0.30f, h * 0.52f), Offset(w * 0.45f, h * 0.67f), 6f, StrokeCap.Round)
        drawLine(color, Offset(w * 0.45f, h * 0.67f), Offset(w * 0.72f, h * 0.36f), 6f, StrokeCap.Round)
    } else {
        drawLine(color, Offset(w * 0.36f, h * 0.36f), Offset(w * 0.36f, h * 0.45f), 5f, StrokeCap.Round)
        drawLine(color, Offset(w * 0.64f, h * 0.36f), Offset(w * 0.64f, h * 0.45f), 5f, StrokeCap.Round)
        drawLine(color, Offset(w * 0.50f, h * 0.38f), Offset(w * 0.50f, h * 0.52f), 5f, StrokeCap.Round)
        drawArc(
            color = color,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.31f, h * 0.46f),
            size = Size(w * 0.38f, h * 0.26f),
            style = stroke,
        )
    }
}

// ====================================================================== utilidades

internal fun compactLabel(state: IslandState): String = when (state.primaryKind) {
    LiveActivityKind.HYPERCHARGE -> state.title.ifBlank { "Cargando" }
    LiveActivityKind.MUSIC -> state.title.ifBlank { state.appLabel }
    else -> state.title.ifBlank { state.appLabel }
}

internal fun kindColor(kind: LiveActivityKind): Color = when (kind) {
    LiveActivityKind.MUSIC -> ApplePurple
    LiveActivityKind.CALL -> AppleGreen
    LiveActivityKind.TIMER -> AppleOrange
    LiveActivityKind.HYPERCHARGE -> SkyBlue
    LiveActivityKind.NOTIFICATION -> AppleGreen
    LiveActivityKind.NAVIGATION -> AppleGreen
    LiveActivityKind.EARBUDS -> SkyBlue
    LiveActivityKind.RECORDING -> AppleRed
    LiveActivityKind.NONE -> AppleRed
}
