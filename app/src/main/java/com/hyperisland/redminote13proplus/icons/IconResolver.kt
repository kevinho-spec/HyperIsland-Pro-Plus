package com.hyperisland.redminote13proplus.icons

/**
 * Política de resolución de imágenes por paquete, sin dependencias de Android.
 *
 * Orden del contrato, igual para el logotipo de una app y para cualquier otra imagen:
 * 1. Caché principal (ya resuelto antes) → no se repite la consulta.
 * 2. Carga real del recurso (`load`), que el llamador implementa con lo que tenga: `PackageManager`,
 *    un icono de notificación ya decodificado, etc.
 * 3. Respaldo registrado previamente ([rememberFallback]) — el icono pequeño de la notificación.
 * 4. `null`: la interfaz dibuja su glifo; nunca se inventa una imagen.
 *
 * Al resolver con éxito el valor **también** queda en la caché principal, así que la siguiente
 * consulta del mismo paquete sale de memoria. Un fallo no se cachea: si el paquete aparece después
 * (app recién instalada), la siguiente consulta lo encuentra.
 */
internal class IconResolver<T>(maxEntries: Int) {

    private val main = IconCache<T>(maxEntries)
    private val fallbacks = IconCache<T>(maxEntries)

    fun cached(packageName: String): T? = key(packageName)?.let { main[it] }

    fun resolve(packageName: String, load: (String) -> T?): T? {
        val pkg = key(packageName) ?: return null
        main[pkg]?.let { return it }
        val resolved = load(pkg) ?: fallbacks[pkg]
        if (resolved != null) main.put(pkg, resolved)
        return resolved
    }

    /**
     * Registra el respaldo de un paquete. No entra en la caché principal: si el paquete sí se puede
     * resolver, su logotipo de lanzador manda sobre el icono de estado de la notificación.
     */
    fun rememberFallback(packageName: String, value: T?) {
        val pkg = key(packageName) ?: return
        if (value == null) return
        if (main[pkg] != null) return
        fallbacks.put(pkg, value)
    }

    fun invalidate(packageName: String) {
        val pkg = key(packageName) ?: return
        main.remove(pkg)
        fallbacks.remove(pkg)
    }

    fun clear() {
        main.clear()
        fallbacks.clear()
    }

    fun size(): Int = main.size

    val fallbackSize: Int get() = fallbacks.size

    private fun key(packageName: String): String? = packageName.trim().takeIf { it.isNotEmpty() }
}
