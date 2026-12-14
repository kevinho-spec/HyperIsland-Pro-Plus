package com.hyperisland.redminote13proplus.screenshot

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.hyperisland.redminote13proplus.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas del icono de iOSKK tal como lo dibuja Android: fondo negro + primer plano recortado
 * por las tres máscaras habituales (círculo, squircle y cuadrado redondeado), más el icono
 * clásico que se usa cuando el launcher no soporta iconos adaptativos.
 *
 * Sirve para comprobar de un vistazo que el logotipo entra dentro de la zona segura y no se
 * recorta en ninguna máscara. Se genera en JVM, sin emulador.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class IconScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun iconMasks() {
        compose.setContent {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF16181D)),
                contentAlignment = Alignment.Center,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    AdaptiveMask(CircleShape)
                    AdaptiveMask(RoundedCornerShape(percent = 30))
                    AdaptiveMask(RoundedCornerShape(22.dp))
                    LegacyIcon()
                }
            }
        }
        compose.onRoot().captureRoboImage("screenshots/icon-masks.png")
    }

    /**
     * Simula una máscara adaptativa: el primer plano ocupa 108dp pero solo se ve el recorte
     * central (≈72dp), por eso se dibuja a 1.5× y se recorta.
     */
    @androidx.compose.runtime.Composable
    private fun AdaptiveMask(shape: Shape) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(shape),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.fillMaxSize().background(Color.Black))
            Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(R.mipmap.ic_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun LegacyIcon() {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.ioskk_legacy_icon),
                contentDescription = null,
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(22.dp)),
            )
        }
    }
}
