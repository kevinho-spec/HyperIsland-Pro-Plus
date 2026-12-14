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

        stroke(3.2f) {
            moveTo(5.20f, 6.40f)
            lineTo(8.40f, 9.60f)
            lineTo(15.60f, 14.40f)
            lineTo(18.80f, 17.60f)
        }
        stroke(3.0f) {
            moveTo(4.40f, 8.40f)
            lineTo(8.60f, 4.20f)
            moveTo(15.40f, 19.80f)
            lineTo(19.60f, 15.60f)
        }
    val CallEnd: ImageVector = vector {
        stroke(3.2f) {
            moveTo(20.77f, 11.15f)
            lineTo(16.24f, 11.15f)
            lineTo(7.76f, 12.85f)
            lineTo(3.23f, 12.85f)
        }
        stroke(3.0f) {
            moveTo(19.92f, 9.17f)
            lineTo(19.92f, 15.11f)
            moveTo(4.08f, 8.89f)
            lineTo(4.08f, 14.83f)
        }
    }

    // ------------------------------------------------------------------ actividades

    val MusicNote: ImageVector = vector {
        polygon(listOf(9.4f to 16.6f, 9.4f to 5.4f, 18.6f to 3.2f, 18.6f to 14.4f))
        polygon(
            listOf(
            10.00f to 17.20f,
            9.91f to 17.87f,
            9.65f to 18.50f,
            9.24f to 19.04f,
            8.70f to 19.45f,
            8.07f to 19.71f,
            7.40f to 19.80f,
            6.73f to 19.71f,
            6.10f to 19.45f,
            5.56f to 19.04f,
            5.15f to 18.50f,
            4.89f to 17.87f,
            4.80f to 17.20f,
            4.89f to 16.53f,
            5.15f to 15.90f,
            5.56f to 15.36f,
            6.10f to 14.95f,
            6.73f to 14.69f,
            7.40f to 14.60f,
            8.07f to 14.69f,
            8.70f to 14.95f,
            9.24f to 15.36f,
            9.65f to 15.90f,
            9.91f to 16.53f,
            ),
        )
        polygon(
            listOf(
            19.20f to 15.00f,
            19.11f to 15.67f,
            18.85f to 16.30f,
            18.44f to 16.84f,
            17.90f to 17.25f,
            17.27f to 17.51f,
            16.60f to 17.60f,
            15.93f to 17.51f,
            15.30f to 17.25f,
            14.76f to 16.84f,
            14.35f to 16.30f,
            14.09f to 15.67f,
            14.00f to 15.00f,
            14.09f to 14.33f,
            14.35f to 13.70f,
            14.76f to 13.16f,
            15.30f to 12.75f,
            15.93f to 12.49f,
            16.60f to 12.40f,
            17.27f to 12.49f,
            17.90f to 12.75f,
            18.44f to 13.16f,
            18.85f to 13.70f,
            19.11f to 14.33f,
            ),
        )
    }

    val Timer: ImageVector = vector {
        polygon(
            listOf(
            21.10f to 13.60f,
            20.87f to 15.62f,
            20.20f to 17.55f,
            19.11f to 19.27f,
            17.67f to 20.71f,
            15.95f to 21.80f,
            14.02f to 22.47f,
            12.00f to 22.70f,
            9.98f to 22.47f,
            8.05f to 21.80f,
            6.33f to 20.71f,
            4.89f to 19.27f,
            3.80f to 17.55f,
            3.13f to 15.62f,
            2.90f to 13.60f,
            3.13f to 11.58f,
            3.80f to 9.65f,
            4.89f to 7.93f,
            6.33f to 6.49f,
            8.05f to 5.40f,
            9.98f to 4.73f,
            12.00f to 4.50f,
            14.02f to 4.73f,
            15.95f to 5.40f,
            17.67f to 6.49f,
            19.11f to 7.93f,
            20.20f to 9.65f,
            20.87f to 11.58f,
            ),
        )
        polygon(
            listOf(
            19.30f to 13.60f,
            19.12f to 11.98f,
            18.58f to 10.43f,
            17.71f to 9.05f,
            16.55f to 7.89f,
            15.17f to 7.02f,
            13.62f to 6.48f,
            12.00f to 6.30f,
            10.38f to 6.48f,
            8.83f to 7.02f,
            7.45f to 7.89f,
            6.29f to 9.05f,
            5.42f to 10.43f,
            4.88f to 11.98f,
            4.70f to 13.60f,
            4.88f to 15.22f,
            5.42f to 16.77f,
            6.29f to 18.15f,
            7.45f to 19.31f,
            8.83f to 20.18f,
            10.38f to 20.72f,
            12.00f to 20.90f,
            13.62f to 20.72f,
            15.17f to 20.18f,
            16.55f to 19.31f,
            17.71f to 18.15f,
            18.58f to 16.77f,
            19.12f to 15.22f,
            ),
        )
        polygon(
            listOf(
            12.85f to 13.60f,
            12.85f to 8.40f,
            11.15f to 8.40f,
            11.15f to 13.60f,
            12.00f to 14.45f,
            15.80f to 14.45f,
            15.80f to 12.75f,
            12.00f to 12.75f,
            ),
        )
        polygon(
            listOf(
            10.40f to 1.40f,
            13.60f to 1.40f,
            13.60f to 3.40f,
            10.40f to 3.40f,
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
        stroke(2.2f) {
            moveTo(3.80f, 14.20f)
            lineTo(3.90f, 12.92f)
            lineTo(4.20f, 11.67f)
            lineTo(4.69f, 10.48f)
            lineTo(5.37f, 9.38f)
            lineTo(6.20f, 8.40f)
            lineTo(7.18f, 7.57f)
            lineTo(8.28f, 6.89f)
            lineTo(9.47f, 6.40f)
            lineTo(10.72f, 6.10f)
            lineTo(12.00f, 6.00f)
            lineTo(13.28f, 6.10f)
            lineTo(14.53f, 6.40f)
            lineTo(15.72f, 6.89f)
            lineTo(16.82f, 7.57f)
            lineTo(17.80f, 8.40f)
            lineTo(18.63f, 9.38f)
            lineTo(19.31f, 10.48f)
            lineTo(19.80f, 11.67f)
            lineTo(20.10f, 12.92f)
            lineTo(20.20f, 14.20f)
        }
        polygon(
            listOf(
            2.60f to 12.60f,
            6.80f to 12.60f,
            6.80f to 20.60f,
            2.60f to 20.60f,
            17.20f to 12.60f,
            21.40f to 12.60f,
            21.40f to 20.60f,
            17.20f to 20.60f,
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
            15.10f to 6.60f,
            14.99f to 7.40f,
            14.68f to 8.15f,
            14.19f to 8.79f,
            13.55f to 9.28f,
            12.80f to 9.59f,
            12.00f to 9.70f,
            11.20f to 9.59f,
            10.45f to 9.28f,
            9.81f to 8.79f,
            9.32f to 8.15f,
            9.01f to 7.40f,
            8.90f to 6.60f,
            9.01f to 5.80f,
            9.32f to 5.05f,
            9.81f to 4.41f,
            10.45f to 3.92f,
            11.20f to 3.61f,
            12.00f to 3.50f,
            12.80f to 3.61f,
            13.55f to 3.92f,
            14.19f to 4.41f,
            14.68f to 5.05f,
            14.99f to 5.80f,
            15.10f to 11.40f,
            14.99f to 12.20f,
            14.68f to 12.95f,
            14.19f to 13.59f,
            13.55f to 14.08f,
            12.80f to 14.39f,
            12.00f to 14.50f,
            11.20f to 14.39f,
            10.45f to 14.08f,
            9.81f to 13.59f,
            9.32f to 12.95f,
            9.01f to 12.20f,
            8.90f to 11.40f,
            9.01f to 10.60f,
            9.32f to 9.85f,
            9.81f to 9.21f,
            10.45f to 8.72f,
            11.20f to 8.41f,
            12.00f to 8.30f,
            12.80f to 8.41f,
            13.55f to 8.72f,
            14.19f to 9.21f,
            14.68f to 9.85f,
            14.99f to 10.60f,
            8.90f to 6.60f,
            15.10f to 6.60f,
            15.10f to 11.40f,
            8.90f to 11.40f,
            ),
        )
        stroke(1.9f) {
            moveTo(17.36f, 13.75f)
            lineTo(17.00f, 14.54f)
            lineTo(16.52f, 15.27f)
            lineTo(15.94f, 15.92f)
            lineTo(15.27f, 16.47f)
            lineTo(14.52f, 16.91f)
            lineTo(13.71f, 17.24f)
            lineTo(12.87f, 17.43f)
            lineTo(12.00f, 17.50f)
            lineTo(11.13f, 17.43f)
            lineTo(10.29f, 17.24f)
            lineTo(9.48f, 16.91f)
            lineTo(8.73f, 16.47f)
            lineTo(8.06f, 15.92f)
            lineTo(7.48f, 15.27f)
            lineTo(7.00f, 14.54f)
            lineTo(6.64f, 13.75f)
        }
        stroke(1.9f) {
            moveTo(12f, 17.5f); lineTo(12f, 21.2f)
            moveTo(9f, 21.2f); lineTo(15f, 21.2f)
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
