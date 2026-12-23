package com.dealhunter.app.core.data.util

/**
 * Cache LRU em Kotlin puro, seguro para uso concorrente.
 *
 * Substitui `android.util.LruCache`, que não existe nos testes unitários da JVM
 * (`Method get in android.util.LruCache not mocked`). Mantém a mesma API usada pelos
 * repositórios: [get] e [put]. A entrada menos recentemente usada é descartada quando
 * o tamanho passa de [maxSize].
 */
class LruCache<K : Any, V : Any>(
    private val maxSize: Int,
) {
    init {
        require(maxSize > 0) { "maxSize deve ser maior que zero" }
    }

    private val map =
        object : LinkedHashMap<K, V>(INITIAL_CAPACITY, LOAD_FACTOR, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean = size > maxSize
        }

    @Synchronized
    operator fun get(key: K): V? = map[key]

    @Synchronized
    fun put(
        key: K,
        value: V,
    ): V? = map.put(key, value)

    @Synchronized
    fun size(): Int = map.size

    private companion object {
        const val INITIAL_CAPACITY = 16
        const val LOAD_FACTOR = 0.75f
    }
}
