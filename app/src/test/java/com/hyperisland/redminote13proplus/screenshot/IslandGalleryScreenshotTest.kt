package com.hyperisland.redminote13proplus.screenshot

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.hyperisland.redminote13proplus.icons.AppIcons
import com.hyperisland.redminote13proplus.ui.preview.IslandGallery
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas deterministas de la Isla en la JVM (Robolectric + Roborazzi), sin emulador ni
 * dispositivo. El CI las commitea en `app/screenshots/` para poder revisar el diseño.
 *
 * Calificadores: `w411dp-h891dp-xxhdpi` aproxima la densidad del Redmi Note 13 Pro+ 5G
 * (1220x2712 px). Como todas las medidas de la Isla son en dp, la aproximación es suficiente para
 * revisar proporciones, luces y jerarquía; la validación final sigue siendo el dispositivo.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class IslandGalleryScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun islandGallery() {
        // La galería incluye una tarjeta de notificación con el paquete real de iOSKK. Precalentar
        // la caché ejercita el resolutor de verdad antes de componer. Aviso honesto: el
        // PackageManager sombreado de Robolectric no entrega iconos de lanzador de apps instaladas,
        // así que en esta captura la tarjeta muestra la rama de respaldo (glifo de la actividad),
        // que es justamente lo que verá el usuario si un paquete no se puede resolver.
        val context = RuntimeEnvironment.getApplication()
        AppIcons.load(context, context.packageName)
        compose.setContent { IslandGallery() }
        compose.onRoot().captureRoboImage("screenshots/island-gallery.png")
    }
}
