package com.dealhunter.app.core.data.datastore

import android.content.SharedPreferences

/**
 * [SharedPreferences] só em memória. Usado quando o armazenamento cifrado das chaves de API não
 * abre: as chaves valem enquanto o app estiver aberto e **nunca** vão para disco em texto puro.
 */
internal class MemorySharedPreferences : SharedPreferences {
    private val values = HashMap<String, Any?>()

    @Synchronized
    override fun getAll(): MutableMap<String, *> = HashMap(values)

    @Synchronized
    override fun getString(
        key: String?,
        defValue: String?,
    ): String? = values[key] as? String ?: defValue

    @Synchronized
    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(
        key: String?,
        defValues: MutableSet<String>?,
    ): MutableSet<String>? = (values[key] as? Set<String>)?.toMutableSet() ?: defValues

    @Synchronized
    override fun getInt(
        key: String?,
        defValue: Int,
    ): Int = values[key] as? Int ?: defValue

    @Synchronized
    override fun getLong(
        key: String?,
        defValue: Long,
    ): Long = values[key] as? Long ?: defValue

    @Synchronized
    override fun getFloat(
        key: String?,
        defValue: Float,
    ): Float = values[key] as? Float ?: defValue

    @Synchronized
    override fun getBoolean(
        key: String?,
        defValue: Boolean,
    ): Boolean = values[key] as? Boolean ?: defValue

    @Synchronized
    override fun contains(key: String?): Boolean = values.containsKey(key)

    override fun edit(): SharedPreferences.Editor = MemoryEditor()

    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

    private inner class MemoryEditor : SharedPreferences.Editor {
        private val pending = HashMap<String, Any?>()
        private val removed = HashSet<String>()
        private var clearAll = false

        override fun putString(
            key: String?,
            value: String?,
        ) = apply { if (key != null) pending[key] = value }

        override fun putStringSet(
            key: String?,
            values: MutableSet<String>?,
        ) = apply { if (key != null) pending[key] = values?.toSet() }

        override fun putInt(
            key: String?,
            value: Int,
        ) = apply { if (key != null) pending[key] = value }

        override fun putLong(
            key: String?,
            value: Long,
        ) = apply { if (key != null) pending[key] = value }

        override fun putFloat(
            key: String?,
            value: Float,
        ) = apply { if (key != null) pending[key] = value }

        override fun putBoolean(
            key: String?,
            value: Boolean,
        ) = apply { if (key != null) pending[key] = value }

        override fun remove(key: String?) = apply { if (key != null) removed += key }

        override fun clear() = apply { clearAll = true }

        override fun commit(): Boolean {
            synchronized(this@MemorySharedPreferences) {
                if (clearAll) values.clear()
                removed.forEach { values.remove(it) }
                pending.forEach { (k, v) -> if (v == null) values.remove(k) else values[k] = v }
            }
            return true
        }

        override fun apply() {
            commit()
        }
    }
}
