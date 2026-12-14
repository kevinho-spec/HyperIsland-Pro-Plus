package com.hyperisland.redminote13proplus.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.cubicTo
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.graphics.vector.quadraticBezierTo
import androidx.compose.ui.unit.dp

/**
 * Iconos vectoriales propios de iOSKK, dibujados a mano sobre un lienzo de 24×24.
 *
 * Motivo: la UI anterior usaba caracteres Unicode ("♪", "☏", "⏱"…), que dependen de la fuente del
 * sistema y en HyperOS pueden salir como "tofu" o con trazos distintos. Aquí cada glifo es un
 * [ImageVector] real, se colorea con `ColorFilter.tint` y escala sin pérdida.
 *
 * Sin nuevas dependencias: Material Icons Extended pesa más de 10 MB y no hace falta.
 */
object IslandIcons {

    private fun vector(build: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(build).build()

    private fun ImageVector.Builder.fill(block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit) {
        path(fill = SolidColor(Color.White), pathFillType = androidx.compose.ui.graphics.PathFillType.NonZero, pathBuilder = block)
    }

    private fun ImageVector.Builder.stroke(width: Float, block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit) {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        )
    }

    // ------------------------------------------------------------------ reproducción

    val Play: ImageVector = vector {
        fill {
            moveTo(7.5f, 4.5f); lineTo(19.5f, 12f); lineTo(7.5f, 19.5f); close()
        }
    }

    val Pause: ImageVector = vector {
        fill {
            moveTo(6.4f, 4.5f); lineTo(9.9f, 4.5f); lineTo(9.9f, 19.5f); lineTo(6.4f, 19.5f); close()
            moveTo(14.1f, 4.5f); lineTo(17.6f, 4.5f); lineTo(17.6f, 19.5f); lineTo(14.1f, 19.5f); close()
        }
    }

    val Next: ImageVector = vector {
        fill {
            moveTo(5.5f, 5f); lineTo(15.5f, 12f); lineTo(5.5f, 19f); close()
            moveTo(17.4f, 5f); lineTo(20.4f, 5f); lineTo(20.4f, 19f); lineTo(17.4f, 19f); close()
        }
    }

    val Previous: ImageVector = vector {
        fill {
            moveTo(18.5f, 5f); lineTo(8.5f, 12f); lineTo(18.5f, 19f); close()
            moveTo(3.6f, 5f); lineTo(6.6f, 5f); lineTo(6.6f, 19f); lineTo(3.6f, 19f); close()
        }
    }

    val Close: ImageVector = vector {
        stroke(2.2f) {
            moveTo(6.5f, 6.5f); lineTo(17.5f, 17.5f)
            moveTo(17.5f, 6.5f); lineTo(6.5f, 17.5f)
        }
    }

    val Check: ImageVector = vector {
        stroke(2.4f) {
            moveTo(4.5f, 12.5f); lineTo(9.5f, 17.5f); lineTo(19.5f, 6.5f)
        }
    }

    // ------------------------------------------------------------------ teléfono

    /** Auricular clásico inclinado 45°: dos auriculares redondeados unidos por el mango. */
    private fun ImageVector.Builder.handset() {
        stroke(3.3f) {
            moveTo(5.2f, 6.4f); lineTo(8.4f, 9.6f)
            lineTo(15.6f, 14.4f); lineTo(18.8f, 17.6f)
        }
        stroke(3.1f) {
            moveTo(4.4f, 8.4f); lineTo(8.6f, 4.2f)
            moveTo(15.4f, 19.8f); lineTo(19.6f, 15.6f)
        }
    }

    /** Descolgar / responder. */
    val CallAnswer: ImageVector = vector { handset() }

    /** Colgar / rechazar: el mismo auricular girado 135°, como en iOS. */
    val CallEnd: ImageVector = vector {
        group(rotate = 135f, pivotX = 12f, pivotY = 12f) { handset() }
    }

    // ------------------------------------------------------------------ actividades

    val MusicNote: ImageVector = vector {
        fill { moveTo(8.2f, 17.4f); lineTo(8.2f, 6.6f); lineTo(18.4f, 4.2f); lineTo(18.4f, 15.2f) }
        fill {
            // corchea: cabeza + plica + bandera se resuelven con dos círculos aproximados
            moveTo(5.2f, 14.2f); lineTo(8.9f, 14.2f); lineTo(8.9f, 18.6f); lineTo(5.2f, 18.6f); close()
            moveTo(15.4f, 11.8f); lineTo(19.1f, 11.8f); lineTo(19.1f, 16.2f); lineTo(15.4f, 16.2f); close()
        }
    }

    val Timer: ImageVector = vector {
        stroke(2f) {
            moveTo(12f, 4.2f); lineTo(12f, 2.6f)
            moveTo(9.4f, 2.6f); lineTo(14.6f, 2.6f)
        }
        stroke(2f) {
            moveTo(19.2f, 14f); lineTo(21f, 14f)
            moveTo(3f, 14f); lineTo(4.8f, 14f)
        }
        stroke(2f) {
            moveTo(18.3f, 7.7f)
            cubicTo(18.3f, 7.7f, 12f, 2.6f, 5.7f, 7.7f)
            cubicTo(-0.6f, 12.8f, 12f, 22.6f, 12f, 22.6f)
            cubicTo(12f, 22.6f, 24.6f, 12.8f, 18.3f, 7.7f)
            close()
        }
        stroke(2f) { moveTo(12f, 13.6f); lineTo(12f, 9.4f); lineTo(15.2f, 9.4f) }
    }

    val Bolt: ImageVector = vector {
        fill {
            moveTo(13.2f, 2f); lineTo(4.8f, 13.6f); lineTo(10.6f, 13.6f)
            lineTo(9.6f, 22f); lineTo(19.2f, 10.2f); lineTo(12.4f, 10.2f); close()
        }
    }

    val Mail: ImageVector = vector {
        stroke(1.9f) {
            moveTo(3.2f, 5.4f); lineTo(20.8f, 5.4f); lineTo(20.8f, 18.6f); lineTo(3.2f, 18.6f); close()
        }
        stroke(1.9f) {
            moveTo(3.6f, 6.2f); lineTo(12f, 13.2f); lineTo(20.4f, 6.2f)
        }
    }

    val NavigationArrow: ImageVector = vector {
        fill {
            moveTo(12f, 2.4f); lineTo(21f, 21.6f); lineTo(12f, 17.4f); lineTo(3f, 21.6f); close()
        }
    }

    val Headphones: ImageVector = vector {
        stroke(2.2f) {
            moveTo(4.6f, 14.4f)
            quadraticBezierTo(4.6f, 5.2f, 12f, 5.2f)
            quadraticBezierTo(19.4f, 5.2f, 19.4f, 14.4f)
        }
        fill {
            moveTo(2.6f, 13.6f); lineTo(6.6f, 13.6f); lineTo(6.6f, 20.4f); lineTo(2.6f, 20.4f); close()
            moveTo(17.4f, 13.6f); lineTo(21.4f, 13.6f); lineTo(21.4f, 20.4f); lineTo(17.4f, 20.4f); close()
        }
    }

    val RecordDot: ImageVector = vector {
        fill { moveTo(12f, 6f); lineTo(18f, 12f); lineTo(12f, 18f); lineTo(6f, 12f); close() }
    }

    val Mic: ImageVector = vector {
        fill {
            moveTo(9.2f, 3.2f); lineTo(14.8f, 3.2f); lineTo(14.8f, 13f); lineTo(9.2f, 13f); close()
        }
        stroke(1.9f) {
            moveTo(6f, 11.6f)
            quadraticBezierTo(6f, 17.6f, 12f, 17.6f)
            quadraticBezierTo(18f, 17.6f, 18f, 11.6f)
        }
        stroke(1.9f) {
            moveTo(12f, 17.8f); lineTo(12f, 21f)
            moveTo(9f, 21.2f); lineTo(15f, 21.2f)
        }
    }

    val Battery: ImageVector = vector {
        stroke(1.8f) {
            moveTo(2.4f, 7.2f); lineTo(18.4f, 7.2f); lineTo(18.4f, 16.8f); lineTo(2.4f, 16.8f); close()
        }
        fill {
            moveTo(19.8f, 10.2f); lineTo(21.6f, 10.2f); lineTo(21.6f, 13.8f); lineTo(19.8f, 13.8f); close()
        }
    }

    val Sparkle: ImageVector = vector {
        fill {
            moveTo(12f, 2.6f); lineTo(13.7f, 10.3f); lineTo(21.4f, 12f); lineTo(13.7f, 13.7f)
            lineTo(12f, 21.4f); lineTo(10.3f, 13.7f); lineTo(2.6f, 12f); lineTo(10.3f, 10.3f); close()
        }
    }
}
