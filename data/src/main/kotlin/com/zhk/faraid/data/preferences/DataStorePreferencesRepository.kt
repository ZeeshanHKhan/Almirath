package com.zhk.faraid.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.zhk.faraid.core.model.Madhhab
import com.zhk.faraid.core.money.CurrencyCode
import com.zhk.faraid.core.repository.PreferencesRepository
import com.zhk.faraid.core.repository.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "faraid_settings")

/**
 * Settings only.
 *
 * Nothing about an estate, an heir or a calculation is ever written here. DataStore files are
 * included in Android's automatic cloud backup by default, so keeping this store limited to
 * preferences is what stops a family's financial details leaving the device.
 */
@Singleton
class DataStorePreferencesRepository @Inject constructor(
    private val context: Context,
) : PreferencesRepository {

    override val preferences: Flow<UserPreferences> = context.dataStore.data
        .catch { throwable ->
            // A corrupt preferences file must not stop the calculator from opening.
            if (throwable is IOException) emit(emptyPreferences()) else throw throwable
        }
        .map { prefs ->
            UserPreferences(
                currency = prefs[KEY_CURRENCY]?.let { code ->
                    runCatching { CurrencyCode.fromCode(code) }.getOrDefault(CurrencyCode.USD)
                } ?: CurrencyCode.USD,
                madhhab = prefs[KEY_MADHHAB]?.let { name ->
                    runCatching { Madhhab.valueOf(name) }.getOrDefault(Madhhab.HANAFI)
                } ?: Madhhab.HANAFI,
                showCalculationTrace = prefs[KEY_SHOW_TRACE] ?: false,
                languageTag = prefs[KEY_LANGUAGE] ?: UserPreferences.SYSTEM_LANGUAGE,
                themeMode = prefs[KEY_THEME] ?: UserPreferences.THEME_SYSTEM,
            )
        }

    override suspend fun setCurrency(currency: CurrencyCode) {
        context.dataStore.edit { it[KEY_CURRENCY] = currency.code }
    }

    override suspend fun setMadhhab(madhhab: Madhhab) {
        context.dataStore.edit { it[KEY_MADHHAB] = madhhab.name }
    }

    override suspend fun setShowCalculationTrace(show: Boolean) {
        context.dataStore.edit { it[KEY_SHOW_TRACE] = show }
    }

    override suspend fun setLanguageTag(tag: String) {
        context.dataStore.edit { it[KEY_LANGUAGE] = tag }
    }

    override suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { it[KEY_THEME] = mode }
    }

    private companion object {
        val KEY_CURRENCY = stringPreferencesKey("currency")
        val KEY_MADHHAB = stringPreferencesKey("madhhab")
        val KEY_SHOW_TRACE = booleanPreferencesKey("show_trace")
        val KEY_LANGUAGE = stringPreferencesKey("language_tag")
        val KEY_THEME = stringPreferencesKey("theme_mode")
    }
}
