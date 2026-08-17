package com.zhk.faraid.core.repository

import com.zhk.faraid.core.model.CalculationResult
import com.zhk.faraid.core.model.InheritanceCase
import com.zhk.faraid.core.model.Madhhab
import com.zhk.faraid.core.money.CurrencyCode
import kotlinx.coroutines.flow.Flow

/**
 * A calculation the user chose to keep.
 *
 * [engineVersion] and [ruleSetVersion] are stored alongside the numbers on purpose. If the rules are
 * later corrected, a saved case must still show what it showed on the day it was produced — a family
 * may already have acted on it — so the app displays "calculated with rule set 1.0.0" rather than
 * silently recomputing history.
 */
data class SavedCase(
    val id: Long,
    val label: String,
    val savedAtEpochMillis: Long,
    val case: InheritanceCase,
    val result: CalculationResult.Completed,
    val engineVersion: String,
    val ruleSetVersion: String,
)

data class SavedCaseSummary(
    val id: Long,
    val label: String,
    val savedAtEpochMillis: Long,
    val madhhab: Madhhab,
    val heirCount: Int,
    val estateDisplay: String,
)

interface SavedCaseRepository {
    fun observeSummaries(): Flow<List<SavedCaseSummary>>
    suspend fun load(id: Long): SavedCase?

    /** Persists the case, its result, the excluded heirs and the full trace in one transaction. */
    suspend fun save(label: String, case: InheritanceCase, result: CalculationResult.Completed): Long
    suspend fun delete(id: Long)

    /** Backs the "delete everything" control in settings. Must leave no row behind. */
    suspend fun deleteAll()
}

data class UserPreferences(
    val currency: CurrencyCode = CurrencyCode.USD,
    val madhhab: Madhhab = Madhhab.HANAFI,
    val showCalculationTrace: Boolean = false,
    val languageTag: String = SYSTEM_LANGUAGE,
    val themeMode: String = THEME_SYSTEM,
) {
    companion object {
        const val SYSTEM_LANGUAGE = "system"
        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"
    }

    fun isDarkTheme(systemIsDark: Boolean): Boolean = when (themeMode) {
        THEME_LIGHT -> false
        THEME_DARK -> true
        else -> systemIsDark
    }
}

interface PreferencesRepository {
    val preferences: Flow<UserPreferences>
    suspend fun setCurrency(currency: CurrencyCode)
    suspend fun setMadhhab(madhhab: Madhhab)
    suspend fun setShowCalculationTrace(show: Boolean)
    suspend fun setLanguageTag(tag: String)
    suspend fun setThemeMode(mode: String)
}
