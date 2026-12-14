package com.hyperisland.redminote13proplus.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Liquid Glass v0 — sistema de cristal para la Isla.
 *
 * Android no permite desenfocar el fondo ajeno desde una ventana superpuesta (ver
 * `docs/DIAGNOSTICO-FASE0.md` §5.5), así que el cristal se construye por **capas**:
 *
 * 1. Base opaca (máscara de privacidad sobre la cámara, #000000).
 * 2. Tinte vertical (blanco 10 % → 3 %): da volumen de vidrio.
 * 3. Aura de actividad: radial inferior con el color de la actividad.
 * 4. Reflejo diagonal (*sheen*): simula la incidencia de luz en la cara superior.
 * 5. Bisel: trazo de ~0.9 dp con degradado (arriba luminoso, abajo tenue).
 *
 * Todo son degradados de Compose (`Brush`) y dibujo por hardware: sin dependencias, sin shaders y
 * con coste de GPU mínimo a 120 Hz. La refracción real por AGSL llega en la fase E4.
 */
object LiquidGlass {

    // Tintes del cuerpo del cristal
    val TintTop = Color(0x1AFFFFFF)     // 10 %
    val TintBottom = Color(0x08FFFFFF)  // 3 %

    // Bisel (rim)
    val RimTop = Color(0x66FFFFFF)      // 40 % (antes 55 %: se leía como alambre)
    val RimMid = Color(0x14FFFFFF)      // 8 %
    val RimBottom = Color(0x2BFFFFFF)   // 17 %

    val AccentDefault = Color(0xFF38BDF8)

    /** Grosor del bisel: por debajo de 1 dp se ve como cabello, estilo iOS. */
    val RimWidth: Dp = 0.75.dp

    /** Radio por defecto de tarjetas y chips. */
    val RadiusM: Dp = 18.dp
    val RadiusS: Dp = 12.dp
}

/**
 * Aplica el efecto de cristal sobre un tamaño ya definido (usa `Modifier.width/height` antes).
 *
 * @param radius radio de las esquinas en dp.
 * @param expanded si el cristal se muestra con tinte y reflejos (isla expandida) o solo como
 *   máscara negra opaca con bisel (reposo / compacta), que es lo que tapa la cámara.
 * @param accent color de la actividad en curso; alimenta el aura inferior.
 * @param baseColor base opaca. Negro puro en AMOLED.
 * @param showRim respeta el ajuste `showOledRim` del usuario.
 */
fun Modifier.liquidGlass(
    radius: Dp,
    expanded: Boolean = true,
    accent: Color = LiquidGlass.AccentDefault,
    baseColor: Color = Color.Black,
    tintStrength: Float = 1f,
    showRim: Boolean = true,
): Modifier = drawWithContent {
    val cornerRadius = CornerRadius(radius.toPx(), radius.toPx())
    val w = size.width
    val h = size.height
    val tint = tintStrength.coerceIn(0f, 1f)

    // 1 · Base opaca (máscara sobre el agujero de la cámara)
    drawRoundRect(color = baseColor, size = size, cornerRadius = cornerRadius)

    if (expanded) {
        // 2 · Tinte de vidrio
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(LiquidGlass.TintTop, LiquidGlass.TintBottom),
                startY = 0f,
                endY = h,
            ),
            size = size,
            cornerRadius = cornerRadius,
            alpha = tint,
        )

        // 3 · Aura de la actividad (nace en el borde inferior)
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.075f * tint), Color.Transparent),
                center = Offset(w / 2f, h * 1.15f),
                radius = h * 0.72f,
            ),
            size = size,
            cornerRadius = cornerRadius,
        )

        // 4 · Reflejo diagonal
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.08f * tint),
                    Color.Transparent,
                    Color.Transparent,
                ),
                start = Offset(0f, 0f),
                end = Offset(w * 0.9f, h),
            ),
            size = size,
            cornerRadius = cornerRadius,
        )
    }

    // 5 · Bisel
    if (showRim) {
        val stroke = LiquidGlass.RimWidth.toPx()
        val inset = stroke / 2f
        val rimRadius = (radius.toPx() - inset).coerceAtLeast(0f)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(LiquidGlass.RimTop, LiquidGlass.RimMid, LiquidGlass.RimBottom),
                startY = 0f,
                endY = h,
            ),
            topLeft = Offset(inset, inset),
            size = Size(w - stroke, h - stroke),
            cornerRadius = CornerRadius(rimRadius, rimRadius),
            style = Stroke(width = stroke),
        )
    }

    drawContent()
}

/**
 * Tarjeta de cristal lista para usar (chips de acción, tarjetas del panel de ajustes, futuras
 * ventanas expandidas). Recorta el contenido a las esquinas.
 */
@Composable
fun LiquidGlassPanel(
    modifier: Modifier = Modifier,
    radius: Dp = LiquidGlass.RadiusM,
    accent: Color = LiquidGlass.AccentDefault,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(radius))
            .liquidGlass(radius = radius, expanded = true, accent = accent),
        contentAlignment = contentAlignment,
        content = content,
    )
}
