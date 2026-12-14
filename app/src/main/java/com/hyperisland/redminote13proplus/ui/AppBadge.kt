package com.hyperisland.redminote13proplus.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hyperisland.redminote13proplus.icons.AppIcons
import com.hyperisland.redminote13proplus.icons.NotificationArt

/**
 * Tile cuadrado con el **logotipo real** de la app que originó la actividad.
 *
 * Mientras la consulta corre en `Dispatchers.IO` se muestra el glifo de la actividad: el tile
 * nunca aparece vacío ni cambia de tamaño al llegar el logo, así que no hay salto de layout.
 * Si el paquete no se puede resolver (no visible, desinstalado) se queda el glifo.
 */
@Composable
internal fun AppBadge(
    packageName: String,
    accent: Color,
    fallback: ImageVector,
    size: Dp,
    shapeRadius: Dp = size * 0.28f,
) {
    val context = LocalContext.current
    // Primero la caché en memoria: un logo ya resuelto se pinta en el mismo fotograma, sin el
    // destello del glifo de respaldo que sí aparece la primera vez que se ve un paquete.
    val cached = remember(packageName) {
        if (packageName.isBlank()) null else AppIcons.cached(packageName)?.asImageBitmap()
    }
    var loaded by remember(packageName) { mutableStateOf(cached) }
    LaunchedEffect(packageName) {
        if (loaded == null && packageName.isNotBlank()) {
            loaded = AppIcons.loadAsync(context.applicationContext, packageName)?.asImageBitmap()
        }
    }
    val logo = loaded

    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(shapeRadius))
            .background(accent.copy(alpha = 0.20f)),
        contentAlignment = Alignment.Center,
    ) {
        val bitmap = logo
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size).clip(RoundedCornerShape(shapeRadius)),
            )
        } else {
            IslandIcon(fallback, accent, size * 0.48f)
        }
    }
}

/**
 * Portada de la pista tal como la envía el reproductor. Si la notificación no trae arte (o ya se
 * retiró), se dibuja el marcador de vidrio con la nota: no se inventa ninguna imagen.
 */
@Composable
internal fun CoverArt(
    notificationKey: String?,
    accent: Color,
    size: Dp,
    fallback: ImageVector,
) {
    val art = produceState<ImageBitmap?>(initialValue = null, notificationKey) {
        value = NotificationArt.get(notificationKey)?.asImageBitmap()
    }
    val bitmap = art.value

    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(13.dp))
            .background(
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.55f), accent.copy(alpha = 0.18f), Color(0xFF1A1A22)),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size).clip(RoundedCornerShape(13.dp)),
            )
        } else {
            IslandIcon(fallback, Color.White.copy(alpha = 0.92f), size * 0.42f)
        }
    }
}

/**
 * Avatar de una llamada: foto del contacto si la notificación la trae, después logotipo de la app
 * que llama y, por último, el glifo de la actividad. No se pide READ_CONTACTS en ningún caso.
 */
@Composable
internal fun CallerAvatar(
    notificationKey: String?,
    packageName: String,
    accent: Color,
    fallback: ImageVector,
    size: Dp,
) {
    val photo by produceState<ImageBitmap?>(initialValue = null, notificationKey) {
        value = NotificationArt.get(notificationKey)?.asImageBitmap()
    }
    val bitmap = photo
    if (bitmap == null) {
        AppBadge(
            packageName = packageName,
            accent = accent,
            fallback = fallback,
            size = size,
            shapeRadius = size / 2,
        )
        return
    }
    Image(
        bitmap = bitmap,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(size).clip(CircleShape),
    )
}
