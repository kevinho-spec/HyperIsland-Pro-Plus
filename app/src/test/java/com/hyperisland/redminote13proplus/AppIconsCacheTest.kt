package com.hyperisland.redminote13proplus

import com.hyperisland.redminote13proplus.icons.AppIcons
import com.hyperisland.redminote13proplus.icons.IconCache
import com.hyperisland.redminote13proplus.icons.NotificationArt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * La caché de iconos es la pieza que evita consultar `PackageManager` y decodificar bitmaps en cada
 * recomposición. Se prueba en JVM con valores de texto: la política de desalojo no depende de
 * Android, y así la prueba corre sin emulador ni sombras de Robolectric.
 */
class AppIconsCacheTest {

    @Test
    fun `guarda y devuelve el valor por clave`() {
        val cache = IconCache<String>(maxEntries = 4)
        cache.put("com.whatsapp", "icono")
        assertEquals("icono", cache["com.whatsapp"])
        assertNull(cache["com.telegram"])
    }

    @Test
    fun `desaloja la menos usada recientemente, no la mas antigua`() {
        val cache = IconCache<String>(maxEntries = 2)
        cache.put("a", "1")
        cache.put("b", "2")
        // Leer "a" la convierte en la más reciente; "b" queda como la menos usada.
        assertEquals("1", cache["a"])
        cache.put("c", "3")
        assertEquals("1", cache["a"])
        assertNull(cache["b"])
        assertEquals("3", cache["c"])
    }

    @Test
    fun `nunca crece por encima del limite`() {
        val cache = IconCache<Int>(maxEntries = 3)
        repeat(50) { cache.put("pkg$it", it) }
        assertEquals(3, cache.size)
        assertNull(cache["pkg0"])
        assertEquals(49, cache["pkg49"])
    }

    @Test
    fun `remove y clear dejan la cache vacia`() {
        val cache = IconCache<String>(maxEntries = 3)
        cache.put("a", "1")
        cache.put("b", "2")
        cache.remove("a")
        assertNull(cache["a"])
        assertEquals(1, cache.size)
        cache.clear()
        assertEquals(0, cache.size)
        assertNull(cache["b"])
    }

    @Test
    fun `exige un limite positivo`() {
        val failure = runCatching { IconCache<String>(maxEntries = 0) }.exceptionOrNull()
        assertTrue(failure is IllegalArgumentException)
    }

    @Test
    fun `claves en blanco no entran en las caches de imagenes`() {
        // Sin paquete no hay logo que resolver y no debe quedar una entrada basura en la caché.
        AppIcons.rememberNotificationIcon("   ", null)
        assertNull(AppIcons.cached("   "))
        AppIcons.invalidate("")
        NotificationArt.forget(null)
        NotificationArt.forget("  ")
        assertNull(NotificationArt.get(null))
    }
}
