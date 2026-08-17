package com.zhk.faraid.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zhk.faraid.core.model.Madhhab
import com.zhk.faraid.core.money.CurrencyCode
import com.zhk.faraid.core.repository.PreferencesRepository
import com.zhk.faraid.core.repository.SavedCaseRepository
import com.zhk.faraid.core.repository.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: PreferencesRepository,
    private val savedCases: SavedCaseRepository,
) : ViewModel() {

    val uiState: StateFlow<UserPreferences> = preferences.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    fun setCurrency(currency: CurrencyCode) = viewModelScope.launch { preferences.setCurrency(currency) }
    fun setMadhhab(madhhab: Madhhab) = viewModelScope.launch { preferences.setMadhhab(madhhab) }
    fun setShowTrace(show: Boolean) = viewModelScope.launch { preferences.setShowCalculationTrace(show) }
    fun setLanguage(tag: String) = viewModelScope.launch { preferences.setLanguageTag(tag) }
    fun setThemeMode(mode: String) = viewModelScope.launch { preferences.setThemeMode(mode) }

    /** Backs the destructive control in settings. Irreversible by design and confirmed in the UI. */
    fun deleteAllData() = viewModelScope.launch { savedCases.deleteAll() }
}
