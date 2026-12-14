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
 * Qué resuelve, en este orden:
 * 1. **Caché** por `packageName` — un icono no se decodifica dos veces.
 * 2. **Icono de lanzamiento del paquete** (`PackageManager.getApplicationIcon`). Funciona con
 *    iconos adaptativos (`AdaptiveIconDrawable`, API 26+) y con los antiguos, porque Compose
 *    sólo necesita un `Bitmap` cuadrado ya aplanado.
 * 3. **Icono pequeño de la notificación** que el listener guardó para ese paquete. Es la red de
 *    seguridad cuando el paquete no es visible (app desinstalada mientras la actividad seguía
 *    viva, o un paquete sin intent de lanzador). Suele ser monocromo: la UI lo pinta en blanco.
 * 4. `null` — la UI dibuja entonces el glifo vectorial de la actividad, nunca un hueco.
 *
 * Sin `QUERY_ALL_PACKAGES`: el manifiesto declara visibilidad de paquetes con un `<queries>` de
 * `MAIN`/`LAUNCHER`, que es justo el conjunto de apps con logotipo de lanzador.
 *
 * `load` hace E/S y decodificación: **siempre** desde `Dispatchers.IO` (`loadAsync` ya lo hace).
 */
internal object AppIcons {

    /** Lado en píxeles del bitmap cacheado: cubre tiles de 52 dp a 440 dpi sin reescalado suave. */
    const val TILE_PX = 128

    private val cache = IconCache<Bitmap>(maxEntries = 64)
    private val notificationFallbacks = IconCache<Bitmap>(maxEntries = 32)

    fun cached(packageName: String): Bitmap? = cache[normalize(packageName)]

    fun load(context: Context, packageName: String): Bitmap? {
        val pkg = normalize(packageName)
        if (pkg.isEmpty()) return null
        cache[pkg]?.let { return it }
        val resolved = loadPackageIcon(context, pkg) ?: notificationFallbacks[pkg]
        if (resolved != null) cache.put(pkg, resolved)
        return resolved
    }

    suspend fun loadAsync(context: Context, packageName: String): Bitmap? =
        withContext(Dispatchers.IO) { load(context, packageName) }

    /**
     * Guarda el icono pequeño (de estado) de una notificación como último recurso de su paquete.
     * No entra en la caché principal: si el paquete se puede resolver, manda el icono de lanzador.
     */
    fun rememberNotificationIcon(packageName: String, bitmap: Bitmap?) {
        val pkg = normalize(packageName)
        if (pkg.isEmpty() || bitmap == null) return
        if (cache[pkg] != null) return
        notificationFallbacks.put(pkg, bitmap)
    }

    /** Se llama cuando un paquete se actualiza o desaparece: su logotipo puede haber cambiado. */
    fun invalidate(packageName: String) {
        val pkg = normalize(packageName)
        cache.remove(pkg)
        notificationFallbacks.remove(pkg)
    }

    fun clearAll() {
        cache.clear()
        notificationFallbacks.clear()
    }

    private fun loadPackageIcon(context: Context, pkg: String): Bitmap? = runCatching {
        drawableToTile(context.packageManager.getApplicationIcon(pkg))
    }.getOrNull()

    private fun drawableToTile(drawable: Drawable): Bitmap {
        // El tamaño explícito aplana por igual iconos adaptativos (dos capas), vectoriales y
        // bitmaps: toBitmap crea el lienzo, fija los bounds y dibuja. Sin tamaño intrínseco no
        // habría nada que dibujar, por eso nunca se llama sin ancho/alto.
        return drawable.toBitmap(TILE_PX, TILE_PX)
    }

    private fun normalize(packageName: String): String = packageName.trim()
}
