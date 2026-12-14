package com.hyperisland.redminote13proplus

import com.hyperisland.redminote13proplus.icons.IconCache
import com.hyperisland.redminote13proplus.icons.IconResolver
import com.hyperisland.redminote13proplus.icons.NotificationArt
import com.hyperisland.redminote13proplus.icons.AppIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * La política de iconos es lo que evita consultar `PackageManager` y decodificar bitmaps en cada
 * recomposición. Se prueba en JVM con valores de texto: ni la caché ni el orden de resolución
 * dependen de Android, así que corre sin emulador ni sombras de Robolectric.
 */
class AppIconsCacheTest {

    // ------------------------------------------------------------------ caché LRU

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

    // ------------------------------------------------------------------ orden de resolución

    @Test
    fun `resuelve una sola vez y sirve las siguientes consultas de la cache`() {
        val resolver = IconResolver<String>(maxEntries = 4)
        var llamadas = 0
        val cargar: (String) -> String? = { llamadas++; "logo-$it" }

        assertEquals("logo-com.spotify", resolver.resolve("com.spotify", cargar))
        assertEquals("logo-com.spotify", resolver.resolve("com.spotify", cargar))
        assertEquals("una sola consulta real al recurso", 1, llamadas)
        assertEquals(1, resolver.size())
    }

    @Test
    fun `espacios alrededor del paquete no crean entradas distintas`() {
        val resolver = IconResolver<String>(maxEntries = 4)
        var llamadas = 0
        val cargar: (String) -> String? = { llamadas++; "logo" }

        resolver.resolve("  com.whatsapp  ", cargar)
        resolver.resolve("com.whatsapp", cargar)
        assertEquals(1, llamadas)
    }

    @Test
    fun `sin paquete no se consulta nada`() {
        val resolver = IconResolver<String>(maxEntries = 4)
        var llamadas = 0
        assertNull(resolver.resolve("   ") { llamadas++; "logo" })
        assertEquals(0, llamadas)
        assertNull(resolver.cached(""))
    }

    @Test
    fun `el respaldo se usa solo cuando el paquete no se puede resolver`() {
        val resolver = IconResolver<String>(maxEntries = 4)
        resolver.rememberFallback("com.app.oculta", "icono-de-estado")

        // El paquete no es visible: se devuelve el respaldo y queda cacheado.
        assertEquals("icono-de-estado", resolver.resolve("com.app.oculta") { null })
        assertSame("icono-de-estado", resolver.cached("com.app.oculta"))

        // Si el paquete pasara a ser visible, manda su logotipo real.
        val visible = IconResolver<String>(maxEntries = 4)
        visible.rememberFallback("com.app", "icono-de-estado")
        assertEquals("logo-real", visible.resolve("com.app") { "logo-real" })
    }

    @Test
    fun `un fallo no se cachea y se reintenta`() {
        val resolver = IconResolver<String>(maxEntries = 4)
        var llamadas = 0
        assertNull(resolver.resolve("com.recien.instalada") { llamadas++; null })
        assertEquals("logo", resolver.resolve("com.recien.instalada") { llamadas++; "logo" })
        assertEquals(2, llamadas)
    }

    @Test
    fun `invalidar descarta recurso y respaldo`() {
        val resolver = IconResolver<String>(maxEntries = 4)
        resolver.rememberFallback("com.app", "respaldo")
        resolver.resolve("com.app") { null }
        resolver.invalidate("com.app")
        assertEquals(0, resolver.size())
        assertEquals(0, resolver.fallbackSize)
        assertNull(resolver.cached("com.app"))
    }

    // ------------------------------------------------------------------ claves en blanco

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
