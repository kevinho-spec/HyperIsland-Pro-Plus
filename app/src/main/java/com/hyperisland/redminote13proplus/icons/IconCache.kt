package com.hyperisland.redminote13proplus.icons

/**
 * Caché LRU con límite de entradas, sin dependencias de Android para poder probarla en JVM.
 *
 * El orden de inserción es el orden de uso (`accessOrder = true`): cada lectura mueve la entrada al
 * final, así que al desbordar se descarta siempre la menos usada recientemente y no la más antigua.
 * Las dos cachés de la Isla (logotipos de app y portadas de notificación) comparten esta clase.
 */
internal class IconCache<T>(private val maxEntries: Int) {

    init {
        require(maxEntries > 0) { "maxEntries debe ser mayor que cero" }
    }

    private val entries = LinkedHashMap<String, T>(maxEntries, 0.75f, true)

    val size: Int get() = entries.size

    operator fun get(key: String): T? = entries[key]

    fun put(key: String, value: T) {
        entries[key] = value
        trim()
    }

    fun remove(key: String) {
        entries.remove(key)
    }

    fun clear() {
        entries.clear()
    }

    private fun trim() {
        if (entries.size <= maxEntries) return
        val iterator = entries.keys.iterator()
        while (entries.size > maxEntries && iterator.hasNext()) {
            iterator.next()
            iterator.remove()
        }
    }
}
