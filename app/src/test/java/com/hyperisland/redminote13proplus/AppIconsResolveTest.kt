package com.hyperisland.redminote13proplus

import android.graphics.Bitmap
import com.hyperisland.redminote13proplus.icons.AppIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * El resolutor de logotipos contra el `PackageManager` real (sombreando el del sistema).
 *
 * Prueba las tres ramas del contrato de [AppIcons]: icono de lanzador, caché por paquete y
 * respaldo con el icono pequeño de la notificación cuando el paquete no se puede resolver.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class AppIconsResolveTest {

    private val context get() = RuntimeEnvironment.getApplication()

    @Test
    fun `resuelve el logotipo del propio paquete y lo deja en cache`() {
        AppIcons.clearAll()
        val logo = AppIcons.load(context, context.packageName)

        assertNotNull("PackageManager debe devolver el logotipo del paquete bajo prueba", logo)
        assertEquals("el tile se aplana a 128 px de lado", AppIcons.TILE_PX, logo!!.width)
        assertEquals(AppIcons.TILE_PX, logo.height)

        // La segunda consulta sale de la caché: mismo objeto, sin volver a decodificar.
        val cached = AppIcons.cached(context.packageName)
        assertSame(logo, cached)
    }

    @Test
    fun `un paquete inexistente devuelve null para que la UI use su glifo`() {
        AppIcons.clearAll()
        assertNull(AppIcons.load(context, "com.paquete.que.no.existe"))
        assertNull(AppIcons.cached("com.paquete.que.no.existe"))
    }

    @Test
    fun `el icono pequeno de la notificacion es el ultimo recurso`() {
        AppIcons.clearAll()
        val pkg = "com.app.sin.logotipo"
        val small = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888)

        AppIcons.rememberNotificationIcon(pkg, small)

        // El paquete no se resuelve, pero el icono que traía su notificación sí está disponible.
        assertSame(small, AppIcons.load(context, pkg))
    }

    @Test
    fun `invalidar un paquete descarta su logotipo cacheado`() {
        val pkg = context.packageName
        AppIcons.clearAll()
        assertNotNull(AppIcons.load(context, pkg))
        AppIcons.invalidate(pkg)
        assertNull(AppIcons.cached(pkg))
    }
}
