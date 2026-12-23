package com.dealhunter.app.core.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dealhunter.app.core.data.util.ExcludedStoreKeys
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userPrefsDataStore: DataStore<Preferences>
    by preferencesDataStore(name = "user_preferences", corruptionHandler = preferencesCorruptionHandler)

@Singleton
class UserPreferencesDataStore
    @Inject
    constructor(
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
            val MY_LIST_SORT_FIELD = stringPreferencesKey("my_list_sort_field")
            val MY_LIST_SORT_DIRECTION = stringPreferencesKey("my_list_sort_direction")
            val IGNORED_KEYSHOP_GAME_IDS = stringSetPreferencesKey("ignored_keyshop_game_ids")
            val KEYSHOP_ENABLED = booleanPreferencesKey("keyshop_enabled")
            val ALLOW_MATURE_CONTENT = booleanPreferencesKey("allow_mature_content")
            val HLTB_ENABLED = booleanPreferencesKey("hltb_enabled")
            val PROTONDB_ENABLED = booleanPreferencesKey("protondb_enabled")
            val DYNAMIC_COLORS_ENABLED = booleanPreferencesKey("dynamic_colors_enabled")
            val TWITCH_STREAMS_ENABLED = booleanPreferencesKey("twitch_streams_enabled")
            val STEAM_PLAYERS_ENABLED = booleanPreferencesKey("steam_players_enabled")
            val DISABLED_STORES = stringSetPreferencesKey("disabled_stores")
        }

        fun getDarkTheme(): Flow<Boolean> = dataStore.data.map { it[Keys.DARK_THEME] ?: true }

        fun getCurrency(): Flow<String> = dataStore.data.map { it[Keys.CURRENCY] ?: "USD" }

        fun getCountry(): Flow<String> = dataStore.data.map { it[Keys.COUNTRY] ?: "US" }

        fun getShowOnlyOnSale(): Flow<Boolean> = dataStore.data.map { it[Keys.SHOW_ONLY_ON_SALE] ?: false }

        fun getMinDiscount(): Flow<Int> = dataStore.data.map { it[Keys.MIN_DISCOUNT]?.toIntOrNull() ?: 0 }

        fun getMaxPrice(): Flow<Double?> = dataStore.data.map { it[Keys.PRICE_RANGE_MAX]?.toDoubleOrNull() }

        suspend fun saveDarkTheme(enabled: Boolean) = dataStore.edit { it[Keys.DARK_THEME] = enabled }

        suspend fun saveCurrency(currency: String) = dataStore.edit { it[Keys.CURRENCY] = currency }

        suspend fun saveCountry(country: String) = dataStore.edit { it[Keys.COUNTRY] = country }

        suspend fun saveShowOnlyOnSale(value: Boolean) = dataStore.edit { it[Keys.SHOW_ONLY_ON_SALE] = value }

        suspend fun saveMinDiscount(value: Int) = dataStore.edit { it[Keys.MIN_DISCOUNT] = value.toString() }

        suspend fun saveMaxPrice(value: Double?) = dataStore.edit { prefs ->
            if (value == null) {
                prefs.remove(Keys.PRICE_RANGE_MAX)
            } else {
                prefs[Keys.PRICE_RANGE_MAX] = value.toString()
            }
        }

        fun getDealsViewMode(): Flow<String> = dataStore.data.map { it[Keys.DEALS_VIEW_MODE] ?: "GRID" }

        suspend fun saveDealsViewMode(mode: String) = dataStore.edit { it[Keys.DEALS_VIEW_MODE] = mode }

        fun getMyListViewMode(): Flow<String> = dataStore.data.map { it[Keys.MY_LIST_VIEW_MODE] ?: "GRID" }

        suspend fun saveMyListViewMode(mode: String) = dataStore.edit { it[Keys.MY_LIST_VIEW_MODE] = mode }

        fun getMyListSortField(): Flow<String> = dataStore.data.map { it[Keys.MY_LIST_SORT_FIELD] ?: "DISCOUNT" }

        fun getMyListSortDirection(): Flow<String> = dataStore.data.map { it[Keys.MY_LIST_SORT_DIRECTION] ?: "DESCENDING" }

        suspend fun saveMyListSort(
            field: String,
            direction: String,
        ) = dataStore.edit {
            it[Keys.MY_LIST_SORT_FIELD] = field
            it[Keys.MY_LIST_SORT_DIRECTION] = direction
        }

        fun getIgnoredKeyshopGameIds(): Flow<Set<String>> = dataStore.data.map { it[Keys.IGNORED_KEYSHOP_GAME_IDS] ?: emptySet() }

        suspend fun setIgnoredKeyshopGameId(
            gameId: String,
            ignore: Boolean,
        ) = dataStore.edit { prefs ->
            val current = prefs[Keys.IGNORED_KEYSHOP_GAME_IDS] ?: emptySet()
            prefs[Keys.IGNORED_KEYSHOP_GAME_IDS] = if (ignore) current + gameId else current - gameId
        }

        fun getKeyshopEnabled(): Flow<Boolean> = dataStore.data.map { it[Keys.KEYSHOP_ENABLED] ?: true }

        suspend fun saveKeyshopEnabled(enabled: Boolean) = dataStore.edit { it[Keys.KEYSHOP_ENABLED] = enabled }

        /** Permite o cookie de bypass do age gate da Steam. Ligado por padrão (decisão D11). */
        fun getAllowMatureContent(): Flow<Boolean> = dataStore.data.map { it[Keys.ALLOW_MATURE_CONTENT] ?: true }

        suspend fun saveAllowMatureContent(enabled: Boolean) = dataStore.edit { it[Keys.ALLOW_MATURE_CONTENT] = enabled }

        // HLTB integration is opt-in (default OFF) — labeled "beta" in UI because it
        // depends on a non-official endpoint that may break unannounced.
        fun getHltbEnabled(): Flow<Boolean> = dataStore.data.map { it[Keys.HLTB_ENABLED] ?: false }

        suspend fun saveHltbEnabled(enabled: Boolean) = dataStore.edit { it[Keys.HLTB_ENABLED] = enabled }

        // ProtonDB integration is opt-out (default ON) — public/official API,
        // no risk of unannounced breakage like HLTB.
        fun getProtonDbEnabled(): Flow<Boolean> = dataStore.data.map { it[Keys.PROTONDB_ENABLED] ?: true }

        suspend fun saveProtonDbEnabled(enabled: Boolean) = dataStore.edit { it[Keys.PROTONDB_ENABLED] = enabled }

        // Material You / cores dinâmicas é opt-in (default OFF) — só tem efeito em Android 12+
        // (API 31+); em versões anteriores o toggle nem aparece em Settings.
        fun getDynamicColorsEnabled(): Flow<Boolean> = dataStore.data.map { it[Keys.DYNAMIC_COLORS_ENABLED] ?: false }

        suspend fun saveDynamicColorsEnabled(enabled: Boolean) = dataStore.edit { it[Keys.DYNAMIC_COLORS_ENABLED] = enabled }

        // Twitch Helix (streamers ao vivo) é opt-out (default ON) — API oficial
        // pública, reusa OAuth Twitch já configurado pra IGDB. Card faz graceful
        // hide quando não há streams, então não polui visualmente.
        fun getTwitchStreamsEnabled(): Flow<Boolean> = dataStore.data.map { it[Keys.TWITCH_STREAMS_ENABLED] ?: true }

        suspend fun saveTwitchStreamsEnabled(enabled: Boolean) = dataStore.edit { it[Keys.TWITCH_STREAMS_ENABLED] = enabled }

        // Steam jogadores online é opt-out (default ON) — API oficial Steam pra
        // 'agora' + steamcharts.com como best-effort pros picos. Card faz graceful
        // hide se Steam oficial falhar ou jogo não tiver steamAppId.
        fun getSteamPlayersEnabled(): Flow<Boolean> = dataStore.data.map { it[Keys.STEAM_PLAYERS_ENABLED] ?: true }

        suspend fun saveSteamPlayersEnabled(enabled: Boolean) = dataStore.edit { it[Keys.STEAM_PLAYERS_ENABLED] = enabled }

        // Controle individual de lojas — cada elemento do Set é uma chave de loja desativada
        // (ver ExcludedStoreKeys). Default: Set vazio = todas as lojas visíveis (opt-out).
        fun getDisabledStores(): Flow<Set<String>> = dataStore.data.map { it[Keys.DISABLED_STORES] ?: emptySet() }

        suspend fun setStoreDisabled(
            storeKey: String,
            disabled: Boolean,
        ) = dataStore.edit { prefs ->
            require(ExcludedStoreKeys.ALL.any { it.first == storeKey }) {
                "Unknown store key: $storeKey"
            }
            val current = prefs[Keys.DISABLED_STORES] ?: emptySet()
            prefs[Keys.DISABLED_STORES] = if (disabled) current + storeKey else current - storeKey
        }
    }
