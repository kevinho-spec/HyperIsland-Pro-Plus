package com.hyperisland.redminote13proplus.icons

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Logotipo real de la aplicación que originó la actividad de la Isla.
 *
 * Esta clase sólo aporta la parte de Android (decodificar el icono de lanzador); el orden de
 * resolución —caché, recurso, respaldo— vive en [IconResolver], que se prueba en JVM.
 *
 * Qué se obtiene, por paquete: icono de lanzador (`getApplicationIcon`), con lo que funcionan los
 * iconos adaptativos (API 26+) y los antiguos; si el paquete no es visible o desapareció, el icono
 * pequeño de su notificación; si tampoco, `null` y la interfaz dibuja el glifo de la actividad.
 *
 * Sin `QUERY_ALL_PACKAGES`: el manifiesto ya declara visibilidad `<queries>` de `MAIN`/`LAUNCHER`,
 * que es exactamente el conjunto de apps con logotipo de lanzador.
 *
 * `load` hace E/S y decodificación: **siempre** desde `Dispatchers.IO` (`loadAsync` ya lo hace).
 */
internal object AppIcons {

    /** Lado en píxeles del bitmap cacheado: cubre tiles de 52 dp a 440 dpi sin reescalado suave. */
    const val TILE_PX = 128

    private val resolver = IconResolver<Bitmap>(maxEntries = 64)

    fun cached(packageName: String): Bitmap? = resolver.cached(packageName)

    fun load(context: Context, packageName: String): Bitmap? =
        resolver.resolve(packageName) { pkg -> loadPackageIcon(context, pkg) }

    suspend fun loadAsync(context: Context, packageName: String): Bitmap? =
        withContext(Dispatchers.IO) { load(context, packageName) }

    /**
     * Guarda el icono pequeño (de estado) de una notificación como último recurso de su paquete.
     * No sustituye al logotipo de lanzador si éste se puede resolver.
     */
    fun rememberNotificationIcon(packageName: String, bitmap: Bitmap?) {
        resolver.rememberFallback(packageName, bitmap)
    }

    /** Se llama cuando un paquete se actualiza o desaparece: su logotipo puede haber cambiado. */
    fun invalidate(packageName: String) = resolver.invalidate(packageName)

    fun clearAll() = resolver.clear()

    private fun loadPackageIcon(context: Context, pkg: String): Bitmap? = runCatching {
        drawableToTile(context.packageManager.getApplicationIcon(pkg))
    }.getOrNull()

    private fun drawableToTile(drawable: Drawable): Bitmap {
        // El tamaño explícito aplana por igual iconos adaptativos (dos capas), vectoriales y
        // bitmaps: toBitmap crea el lienzo, fija los bounds y dibuja. Sin tamaño intrínseco no
        // habría nada que dibujar, por eso nunca se llama sin anchura y altura.
        return drawable.toBitmap(TILE_PX, TILE_PX)
    }
}
