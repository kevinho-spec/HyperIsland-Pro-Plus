package com.hyperisland.redminote13proplus

import android.graphics.Bitmap
import com.hyperisland.redminote13proplus.icons.AppIcons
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
 * El borde Android del sistema de iconos: que el resolutor real no lance excepciones con paquetes
 * que no existen y que el respaldo funcione con bitmaps de verdad.
 *
 * Alcance declarado: el `PackageManager` sombreado de Robolectric **no** entrega iconos de lanzador
 * de apps instaladas (devuelve `null`), así que el camino "icono de lanzador" se prueba con la
 * política pura en `AppIconsCacheTest` y con el propio dispositivo en uso real. Ninguna prueba aquí
 * afirma lo que no puede comprobar.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class AppIconsResolveTest {

    private val context get() = RuntimeEnvironment.getApplication()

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
        val small = Bitmap.createBitmap(AppIcons.TILE_PX, AppIcons.TILE_PX, Bitmap.Config.ARGB_8888)

        AppIcons.rememberNotificationIcon(pkg, small)

        // El paquete no se resuelve, pero el icono que traía su notificación sí está disponible.
        assertSame(small, AppIcons.load(context, pkg))
        assertSame(small, AppIcons.cached(pkg))
    }

    @Test
    fun `invalidar un paquete descarta su respaldo cacheado`() {
        AppIcons.clearAll()
        val pkg = "com.app.con.respaldo"
        AppIcons.rememberNotificationIcon(
            pkg,
            Bitmap.createBitmap(AppIcons.TILE_PX, AppIcons.TILE_PX, Bitmap.Config.ARGB_8888),
        )
        assertNotNull(AppIcons.load(context, pkg))
        AppIcons.invalidate(pkg)
        assertNull(AppIcons.cached(pkg))
    }
}
