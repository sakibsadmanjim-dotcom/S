package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.DateFormatOption
import com.example.core.model.MarketType
import com.example.core.util.FormatUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.tradifyDataStore: DataStore<Preferences> by preferencesDataStore(name = "tradify_prefs")

data class AppPreferences(
    val darkMode: Boolean = true,
    val currency: String = FormatUtils.DEFAULT_CURRENCY, // USD
    val dateFormat: DateFormatOption = DateFormatOption.TEXT,
    val use24HourTime: Boolean = false,
    val defaultMarket: MarketType = MarketType.FOREX
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val CURRENCY = stringPreferencesKey("currency")
        val DATE_FORMAT = stringPreferencesKey("date_format")
        val USE_24H = booleanPreferencesKey("use_24h_time")
        val DEFAULT_MARKET = stringPreferencesKey("default_market")
    }

    val preferences: Flow<AppPreferences> = context.tradifyDataStore.data.map { prefs ->
        AppPreferences(
            darkMode = prefs[Keys.DARK_MODE] ?: true,
            currency = FormatUtils.DEFAULT_CURRENCY, // Enforced single reporting currency: USD
            dateFormat = prefs[Keys.DATE_FORMAT]
                ?.let { runCatching { DateFormatOption.valueOf(it) }.getOrNull() }
                ?: DateFormatOption.TEXT,
            use24HourTime = prefs[Keys.USE_24H] ?: false,
            defaultMarket = prefs[Keys.DEFAULT_MARKET]
                ?.let { runCatching { MarketType.valueOf(it) }.getOrNull() }
                ?: MarketType.FOREX
        )
    }

    suspend fun current(): AppPreferences = preferences.first()

    suspend fun setDarkMode(enabled: Boolean) {
        context.tradifyDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setDateFormat(format: DateFormatOption) {
        context.tradifyDataStore.edit { it[Keys.DATE_FORMAT] = format.name }
    }

    suspend fun setUse24HourTime(enabled: Boolean) {
        context.tradifyDataStore.edit { it[Keys.USE_24H] = enabled }
    }

    suspend fun setDefaultMarket(market: MarketType) {
        context.tradifyDataStore.edit { it[Keys.DEFAULT_MARKET] = market.name }
    }

    suspend fun restoreFromBackup(prefs: AppPreferences) {
        context.tradifyDataStore.edit {
            it[Keys.DARK_MODE] = prefs.darkMode
            it[Keys.CURRENCY] = FormatUtils.DEFAULT_CURRENCY
            it[Keys.DATE_FORMAT] = prefs.dateFormat.name
            it[Keys.USE_24H] = prefs.use24HourTime
            it[Keys.DEFAULT_MARKET] = prefs.defaultMarket.name
        }
    }
}
