package com.hyperisland.redminote13proplus.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperisland.redminote13proplus.designsystem.LiquidGlass
import com.hyperisland.redminote13proplus.designsystem.LiquidGlassPanel
import com.hyperisland.redminote13proplus.designsystem.liquidGlass

/**
 * Galería de diseño de la Isla. **No** forma parte del flujo de la app: existe para generar
 * capturas deterministas en CI (Roborazzi) y poder revisar el cristal sin dispositivo.
 *
 * Cada bloque muestra un estado real de la Isla con las mismas piezas que usa
 * `DynamicIslandComposable`.
 */
private val AccentMusic = Color(0xFFBF5AF2)
private val AccentCharge = Color(0xFF30D158)
private val AccentCall = Color(0xFF30D158)
private val SecondaryText = Color(0xFFA1A1AA)

@Composable
fun IslandGallery() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1B3A52), Color(0xFF102133), Color(0xFF060B11)),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 26.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Text(
                text = "HyperIsland · Liquid Glass v0",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )

            // --- Fila 1: reposo y compacta ------------------------------------------------
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                PillIdle(showRim = true)
                PillIdle(showRim = false)
                PillCompact()
            }

            // --- Fila 2: expandida con música --------------------------------------------
            ExpandedSample(
                accent = AccentMusic,
                kind = "♪",
                title = "Bohemian Rhapsody",
                subtitle = "Queen · A Night at the Opera",
                progress = 0.42f,
                actions = listOf("prev", "play", "next"),
            )

            // --- Fila 3: expandida con carga 120 W ---------------------------------------
            ExpandedSample(
                accent = AccentCharge,
                kind = "W",
                title = "Cargando · 87 %",
                subtitle = "HyperCharge 120 W · 38 min restantes",
                progress = 0.87f,
                actions = emptyList(),
            )

            // --- Fila 4: llamada entrante ------------------------------------------------
            ExpandedSample(
                accent = AccentCall,
                kind = "TEL",
                title = "Ana · móvil",
                subtitle = "Llamada entrante",
                progress = null,
                actions = listOf("rechazar", "aceptar"),
            )

            // --- Fila 5: cristal sobre distintos fondos --------------------------------
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassSwatch("Chip", LiquidGlass.AccentDefault)
                GlassSwatch("Acción", AccentMusic)
                GlassSwatch("Peligro", Color(0xFFFF453A))
            }
        }
    }
}

@Composable
private fun PillIdle(showRim: Boolean) {
    Box(
        modifier = Modifier
            .width(104.dp)
            .height(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .liquidGlass(radius = 15.dp, expanded = false, showRim = showRim),
    )
}

@Composable
private fun PillCompact() {
    Box(
        modifier = Modifier
            .width(220.dp)
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .liquidGlass(radius = 17.dp, expanded = true, accent = AccentMusic)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(AccentMusic.copy(alpha = 0.30f)),
                contentAlignment = Alignment.Center,
            ) {
                Text("♪", color = Color.White, fontSize = 11.sp)
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = "Bohemian Rhapsody",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Queen",
                    color = SecondaryText,
                    fontSize = 8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.weight(1f))
            MusicBarsPreview()
        }
    }
}

@Composable
private fun ExpandedSample(
    accent: Color,
    kind: String,
    title: String,
    subtitle: String,
    progress: Float?,
    actions: List<String>,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (actions.isEmpty()) 128.dp else 148.dp)
            .clip(RoundedCornerShape(34.dp))
            .liquidGlass(radius = 34.dp, expanded = true, accent = accent)
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(kind, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(text = subtitle, color = SecondaryText, fontSize = 11.sp)
                }
                if (actions.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("·", color = Color.White, fontSize = 9.sp)
                    }
                }
            }

            if (progress != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(LiquidGlass.AccentDefault, accent),
                                ),
                            ),
                    )
                }
            }

            if (actions.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    actions.forEach { label ->
                        LiquidGlassPanel(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp),
                            radius = 17.dp,
                            accent = accent,
                        ) {
                            Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            } else {
                Text(
                    text = "Toca para abrir la app",
                    color = SecondaryText,
                    fontSize = 10.sp,
                )
            }
        }
    }
}

@Composable
private fun GlassSwatch(label: String, accent: Color) {
    LiquidGlassPanel(
        modifier = Modifier
            .width(96.dp)
            .height(38.dp),
        radius = 19.dp,
        accent = accent,
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun MusicBarsPreview() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        listOf(0.5f, 1f, 0.7f, 0.35f).forEach { factor ->
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height((6 + 10 * factor).dp)
                    .clip(CircleShape)
                    .background(AccentMusic),
            )
        }
    }
}
