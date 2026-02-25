package com.dealhunter.app.core.data.database.converter

import androidx.room.TypeConverter
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val json = Json { ignoreUnknownKeys = true }
private val stringListSerializer = ListSerializer(String.serializer())

class Converters {

    @TypeConverter
    fun fromStringList(value: List<String>): String = json.encodeToString(value)

    @TypeConverter
    fun toStringList(value: String): List<String> =
        runCatching { json.decodeFromString(stringListSerializer, value) }.getOrDefault(emptyList())

    @TypeConverter
    fun fromStringSet(value: Set<String>): String = json.encodeToString(value.toList())

    @TypeConverter
    fun toStringSet(value: String): Set<String> =
        runCatching { json.decodeFromString(stringListSerializer, value).toSet() }.getOrDefault(emptySet())
}
