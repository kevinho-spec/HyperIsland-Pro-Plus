package com.hyperisland.redminote13proplus.icons

import android.graphics.Bitmap

/**
 * Portada (o icono grande) que la notificación de origen ya trae.
 *
 * La clave es la clave de la notificación, no el paquete: dos pistas del mismo reproductor tienen
 * portadas distintas y una canción nueva reemplaza a la anterior en la misma clave. Cuando la
 * notificación desaparece, el listener llama a [forget] para no dejar bitmaps vivos.
 *
 * Se guarda siempre reducida a [MAX_EDGE_PX]: algunos reproductores envían carátulas de 1024 px y
 * doce de esas ocupan memoria que la Isla no necesita para un tile de 52 dp.
 */
internal object NotificationArt {

    const val MAX_EDGE_PX = 192

    private val cache = IconCache<Bitmap>(maxEntries = 8)

    fun put(notificationKey: String?, bitmap: Bitmap?) {
        val key = notificationKey?.takeIf { it.isNotBlank() } ?: return
        if (bitmap == null) {
            cache.remove(key)
            return
        }
        cache.put(key, downscale(bitmap))
    }

    fun get(notificationKey: String?): Bitmap? {
        val key = notificationKey?.takeIf { it.isNotBlank() } ?: return null
        return cache[key]
    }

    fun forget(notificationKey: String?) {
        val key = notificationKey?.takeIf { it.isNotBlank() } ?: return
        cache.remove(key)
    }

    fun clearAll() {
        cache.clear()
    }

    private fun downscale(source: Bitmap): Bitmap {
        val longest = maxOf(source.width, source.height)
        if (longest <= MAX_EDGE_PX || source.width <= 0 || source.height <= 0) return source
        val ratio = MAX_EDGE_PX.toFloat() / longest
        val width = (source.width * ratio).toInt().coerceAtLeast(1)
        val height = (source.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, width, height, true)
    }
}
