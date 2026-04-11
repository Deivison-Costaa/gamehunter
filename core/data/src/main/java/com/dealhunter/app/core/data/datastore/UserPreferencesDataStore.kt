package com.dealhunter.app.core.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userPrefsDataStore: DataStore<Preferences>
    by preferencesDataStore(name = "user_preferences")

@Singleton
class UserPreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val dataStore = context.userPrefsDataStore

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val CURRENCY = stringPreferencesKey("currency")
        val COUNTRY = stringPreferencesKey("country")
        val SHOW_ONLY_ON_SALE = booleanPreferencesKey("show_only_on_sale")
        val MIN_DISCOUNT = stringPreferencesKey("min_discount")
        val PRICE_RANGE_MAX = stringPreferencesKey("price_range_max")
        val DEALS_VIEW_MODE = stringPreferencesKey("deals_view_mode")
        val MY_LIST_VIEW_MODE = stringPreferencesKey("my_list_view_mode")
    }

    fun getDarkTheme(): Flow<Boolean> = dataStore.data.map { it[Keys.DARK_THEME] ?: true }
    fun getCurrency(): Flow<String> = dataStore.data.map { it[Keys.CURRENCY] ?: "USD" }
    fun getCountry(): Flow<String> = dataStore.data.map { it[Keys.COUNTRY] ?: "US" }
    fun getShowOnlyOnSale(): Flow<Boolean> = dataStore.data.map { it[Keys.SHOW_ONLY_ON_SALE] ?: false }
    fun getMinDiscount(): Flow<Int> = dataStore.data.map { it[Keys.MIN_DISCOUNT]?.toIntOrNull() ?: 0 }
    fun getMaxPrice(): Flow<Double?> = dataStore.data.map { it[Keys.PRICE_RANGE_MAX]?.toDoubleOrNull() }

    suspend fun saveDarkTheme(enabled: Boolean) =
        dataStore.edit { it[Keys.DARK_THEME] = enabled }

    suspend fun saveCurrency(currency: String) =
        dataStore.edit { it[Keys.CURRENCY] = currency }

    suspend fun saveCountry(country: String) =
        dataStore.edit { it[Keys.COUNTRY] = country }

    suspend fun saveShowOnlyOnSale(value: Boolean) =
        dataStore.edit { it[Keys.SHOW_ONLY_ON_SALE] = value }

    suspend fun saveMinDiscount(value: Int) =
        dataStore.edit { it[Keys.MIN_DISCOUNT] = value.toString() }

    suspend fun saveMaxPrice(value: Double?) =
        dataStore.edit { prefs ->
            if (value == null) prefs.remove(Keys.PRICE_RANGE_MAX)
            else prefs[Keys.PRICE_RANGE_MAX] = value.toString()
        }

    fun getDealsViewMode(): Flow<String> = dataStore.data.map { it[Keys.DEALS_VIEW_MODE] ?: "GRID" }

    suspend fun saveDealsViewMode(mode: String) =
        dataStore.edit { it[Keys.DEALS_VIEW_MODE] = mode }

    fun getMyListViewMode(): Flow<String> = dataStore.data.map { it[Keys.MY_LIST_VIEW_MODE] ?: "GRID" }

    suspend fun saveMyListViewMode(mode: String) =
        dataStore.edit { it[Keys.MY_LIST_VIEW_MODE] = mode }
}
