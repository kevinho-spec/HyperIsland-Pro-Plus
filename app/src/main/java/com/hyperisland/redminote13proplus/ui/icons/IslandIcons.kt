package com.hyperisland.redminote13proplus.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Iconos vectoriales propios de iOSKK (lienzo 24x24), sin dependencias nuevas.
 *
 * Solo segmentos rectos: los nombres de las curvas cambiaron entre versiones de Compose y asi el
 * set queda estable. Los circulos y arcos son poligonos precalculados (densidad 20-28 lados).
 * Sustituyen a los caracteres Unicode, que en HyperOS dependian de la fuente del sistema.
 */
object IslandIcons {

    private fun vector(build: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(build).build()

    private fun ImageVector.Builder.polygon(points: List<Pair<Float, Float>>) {
        path(fill = SolidColor(Color.White)) {
            points.forEachIndexed { index, (x, y) ->
                if (index == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
    }

    private fun ImageVector.Builder.stroke(width: Float, block: PathBuilder.() -> Unit) {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        )
    }

    // ------------------------------------------------------------------ reproduccion

    val Play: ImageVector = vector { polygon(listOf(7.5f to 4.5f, 19.5f to 12f, 7.5f to 19.5f)) }

    val Pause: ImageVector = vector {
        polygon(listOf(6.4f to 4.5f, 9.9f to 4.5f, 9.9f to 19.5f, 6.4f to 19.5f))
        polygon(listOf(14.1f to 4.5f, 17.6f to 4.5f, 17.6f to 19.5f, 14.1f to 19.5f))
    }

    val Next: ImageVector = vector {
        polygon(listOf(5.5f to 5f, 15.5f to 12f, 5.5f to 19f))
        polygon(listOf(17.4f to 5f, 20.4f to 5f, 20.4f to 19f, 17.4f to 19f))
    }

    val Previous: ImageVector = vector {
        polygon(listOf(18.5f to 5f, 8.5f to 12f, 18.5f to 19f))
        polygon(listOf(3.6f to 5f, 6.6f to 5f, 6.6f to 19f, 3.6f to 19f))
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

    // ------------------------------------------------------------------ telefono

    val CallAnswer: ImageVector = vector {
        stroke(4.6f) {
            moveTo(7.90f, 7.90f)
            lineTo(16.10f, 16.10f)
        }
        stroke(3.9f) {
            moveTo(5.40f, 11.40f)
            lineTo(11.40f, 5.40f)
            moveTo(12.60f, 18.60f)
            lineTo(18.60f, 12.60f)
        }
    }

    val CallEnd: ImageVector = vector {
        stroke(4.6f) {
            moveTo(7.90f, 16.10f)
            lineTo(16.10f, 7.90f)
        }
        stroke(3.9f) {
            moveTo(5.40f, 12.60f)
            lineTo(11.40f, 18.60f)
            moveTo(12.60f, 5.40f)
            lineTo(18.60f, 11.40f)
        }
    }

    // ------------------------------------------------------------------ actividades

    val MusicNote: ImageVector = vector {
        polygon(
            listOf(
            9.20f to 4.40f,
            18.40f to 2.40f,
            18.40f to 6.00f,
            9.20f to 8.00f,
            ),
        )
        polygon(
            listOf(
            9.20f to 4.40f,
            10.70f to 4.40f,
            10.70f to 17.00f,
            9.20f to 17.00f,
            ),
        )
        polygon(
            listOf(
            16.90f to 2.60f,
            18.40f to 2.60f,
            18.40f to 15.00f,
            16.90f to 15.00f,
            ),
        )
        polygon(
            listOf(
            10.80f to 17.60f,
            10.72f to 18.27f,
            10.48f to 18.90f,
            10.10f to 19.46f,
            9.59f to 19.90f,
            8.99f to 20.22f,
            8.34f to 20.38f,
            7.66f to 20.38f,
            7.01f to 20.22f,
            6.41f to 19.90f,
            5.90f to 19.46f,
            5.52f to 18.90f,
            5.28f to 18.27f,
            5.20f to 17.60f,
            5.28f to 16.93f,
            5.52f to 16.30f,
            5.90f to 15.74f,
            6.41f to 15.30f,
            7.01f to 14.98f,
            7.66f to 14.82f,
            8.34f to 14.82f,
            8.99f to 14.98f,
            9.59f to 15.30f,
            10.10f to 15.74f,
            10.48f to 16.30f,
            10.72f to 16.93f,
            ),
        )
        polygon(
            listOf(
            18.60f to 15.60f,
            18.52f to 16.27f,
            18.28f to 16.90f,
            17.90f to 17.46f,
            17.39f to 17.90f,
            16.79f to 18.22f,
            16.14f to 18.38f,
            15.46f to 18.38f,
            14.81f to 18.22f,
            14.21f to 17.90f,
            13.70f to 17.46f,
            13.32f to 16.90f,
            13.08f to 16.27f,
            13.00f to 15.60f,
            13.08f to 14.93f,
            13.32f to 14.30f,
            13.70f to 13.74f,
            14.21f to 13.30f,
            14.81f to 12.98f,
            15.46f to 12.82f,
            16.14f to 12.82f,
            16.79f to 12.98f,
            17.39f to 13.30f,
            17.90f to 13.74f,
            18.28f to 14.30f,
            18.52f to 14.93f,
            ),
        )
    }

    val Timer: ImageVector = vector {
        stroke(2.4f) {
            moveTo(19.90f, 13.20f)
            lineTo(19.70f, 14.96f)
            lineTo(19.12f, 16.63f)
            lineTo(18.18f, 18.13f)
            lineTo(16.93f, 19.38f)
            lineTo(15.43f, 20.32f)
            lineTo(13.76f, 20.90f)
            lineTo(12.00f, 21.10f)
            lineTo(10.24f, 20.90f)
            lineTo(8.57f, 20.32f)
            lineTo(7.07f, 19.38f)
            lineTo(5.82f, 18.13f)
            lineTo(4.88f, 16.63f)
            lineTo(4.30f, 14.96f)
            lineTo(4.10f, 13.20f)
            lineTo(4.30f, 11.44f)
            lineTo(4.88f, 9.77f)
            lineTo(5.82f, 8.27f)
            lineTo(7.07f, 7.02f)
            lineTo(8.57f, 6.08f)
            lineTo(10.24f, 5.50f)
            lineTo(12.00f, 5.30f)
            lineTo(13.76f, 5.50f)
            lineTo(15.43f, 6.08f)
            lineTo(16.93f, 7.02f)
            lineTo(18.18f, 8.27f)
            lineTo(19.12f, 9.77f)
            lineTo(19.70f, 11.44f)
            close()
        }
        polygon(
            listOf(
                12.85f to 13.20f,
                12.85f to 8.60f,
                11.15f to 8.60f,
                11.15f to 13.20f,
                12.00f to 14.05f,
                15.40f to 14.05f,
                15.40f to 12.35f,
                12.00f to 12.35f,
            ),
        )
        polygon(
            listOf(
                10.40f to 1.80f,
                13.60f to 1.80f,
                13.60f to 3.90f,
                10.40f to 3.90f,
            ),
        )
    }

    val Bolt: ImageVector = vector {
        polygon(listOf(13.2f to 2f, 4.8f to 13.6f, 10.6f to 13.6f, 9.6f to 22f, 19.2f to 10.2f, 12.4f to 10.2f))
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
        polygon(listOf(12f to 2.4f, 21f to 21.6f, 12f to 17.4f, 3f to 21.6f))
    }

    val Headphones: ImageVector = vector {
        stroke(2.3f) {
            moveTo(3.90f, 13.90f)
            lineTo(3.97f, 12.84f)
            lineTo(4.18f, 11.80f)
            lineTo(4.52f, 10.80f)
            lineTo(4.99f, 9.85f)
            lineTo(5.57f, 8.97f)
            lineTo(6.27f, 8.17f)
            lineTo(7.07f, 7.47f)
            lineTo(7.95f, 6.89f)
            lineTo(8.90f, 6.42f)
            lineTo(9.90f, 6.08f)
            lineTo(10.94f, 5.87f)
            lineTo(12.00f, 5.80f)
            lineTo(13.06f, 5.87f)
            lineTo(14.10f, 6.08f)
            lineTo(15.10f, 6.42f)
            lineTo(16.05f, 6.89f)
            lineTo(16.93f, 7.47f)
            lineTo(17.73f, 8.17f)
            lineTo(18.43f, 8.97f)
            lineTo(19.01f, 9.85f)
            lineTo(19.48f, 10.80f)
            lineTo(19.82f, 11.80f)
            lineTo(20.03f, 12.84f)
            lineTo(20.10f, 13.90f)
        }
        polygon(
            listOf(
            2.80f to 12.20f,
            6.90f to 12.20f,
            6.90f to 19.40f,
            2.80f to 19.40f,
            ),
        )
        polygon(
            listOf(
            17.10f to 12.20f,
            21.20f to 12.20f,
            21.20f to 19.40f,
            17.10f to 19.40f,
            ),
        )
    }

    val RecordDot: ImageVector = vector {
        polygon(
            listOf(
            18.00f to 12.00f,
            17.80f to 13.55f,
            17.20f to 15.00f,
            16.24f to 16.24f,
            15.00f to 17.20f,
            13.55f to 17.80f,
            12.00f to 18.00f,
            10.45f to 17.80f,
            9.00f to 17.20f,
            7.76f to 16.24f,
            6.80f to 15.00f,
            6.20f to 13.55f,
            6.00f to 12.00f,
            6.20f to 10.45f,
            6.80f to 9.00f,
            7.76f to 7.76f,
            9.00f to 6.80f,
            10.45f to 6.20f,
            12.00f to 6.00f,
            13.55f to 6.20f,
            15.00f to 6.80f,
            16.24f to 7.76f,
            17.20f to 9.00f,
            17.80f to 10.45f,
            ),
        )
    }

    val Mic: ImageVector = vector {
        polygon(
            listOf(
            9.10f to 6.40f,
            9.13f to 5.99f,
            9.22f to 5.58f,
            9.36f to 5.20f,
            9.56f to 4.83f,
            9.81f to 4.50f,
            10.10f to 4.21f,
            10.43f to 3.96f,
            10.80f to 3.76f,
            11.18f to 3.62f,
            11.59f to 3.53f,
            12.00f to 3.50f,
            12.41f to 3.53f,
            12.82f to 3.62f,
            13.20f to 3.76f,
            13.57f to 3.96f,
            13.90f to 4.21f,
            14.19f to 4.50f,
            14.44f to 4.83f,
            14.64f to 5.20f,
            14.78f to 5.58f,
            14.87f to 5.99f,
            14.90f to 6.40f,
            14.90f to 10.20f,
            14.87f to 10.61f,
            14.78f to 11.02f,
            14.64f to 11.40f,
            14.44f to 11.77f,
            14.19f to 12.10f,
            13.90f to 12.39f,
            13.57f to 12.64f,
            13.20f to 12.84f,
            12.82f to 12.98f,
            12.41f to 13.07f,
            12.00f to 13.10f,
            11.59f to 13.07f,
            11.18f to 12.98f,
            10.80f to 12.84f,
            10.43f to 12.64f,
            10.10f to 12.39f,
            9.81f to 12.10f,
            9.56f to 11.77f,
            9.36f to 11.40f,
            9.22f to 11.02f,
            9.13f to 10.61f,
            9.10f to 10.20f,
            ),
        )
        stroke(1.9f) {
            moveTo(17.08f, 13.97f)
            lineTo(16.74f, 14.59f)
            lineTo(16.32f, 15.16f)
            lineTo(15.84f, 15.67f)
            lineTo(15.30f, 16.12f)
            lineTo(14.71f, 16.50f)
            lineTo(14.07f, 16.80f)
            lineTo(13.40f, 17.02f)
            lineTo(12.70f, 17.16f)
            lineTo(12.00f, 17.20f)
            lineTo(11.30f, 17.16f)
            lineTo(10.60f, 17.02f)
            lineTo(9.93f, 16.80f)
            lineTo(9.29f, 16.50f)
            lineTo(8.70f, 16.12f)
            lineTo(8.16f, 15.67f)
            lineTo(7.68f, 15.16f)
            lineTo(7.26f, 14.59f)
            lineTo(6.92f, 13.97f)
        }
        stroke(1.9f) {
            moveTo(12.00f, 17.20f)
            lineTo(12.00f, 20.60f)
            moveTo(9.20f, 20.60f)
            lineTo(14.80f, 20.60f)
        }
    }

    val Battery: ImageVector = vector {
        stroke(1.8f) {
            moveTo(2.4f, 7.2f); lineTo(18.4f, 7.2f); lineTo(18.4f, 16.8f); lineTo(2.4f, 16.8f); close()
        }
        polygon(listOf(19.8f to 10.2f, 21.6f to 10.2f, 21.6f to 13.8f, 19.8f to 13.8f))
    }

    val Sparkle: ImageVector = vector {
        polygon(
            listOf(
                12f to 2.6f, 13.7f to 10.3f, 21.4f to 12f, 13.7f to 13.7f,
                12f to 21.4f, 10.3f to 13.7f, 2.6f to 12f, 10.3f to 10.3f,
            ),
        )
    }
}
