package com.zhk.faraid.feature.saved

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zhk.faraid.core.model.CalculationResult
import com.zhk.faraid.core.repository.PreferencesRepository
import com.zhk.faraid.core.repository.SavedCaseRepository
import com.zhk.faraid.data.export.ReportBuilder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class SavedResultUiState(
    val isLoading: Boolean = true,
    val label: String = "",
    val result: CalculationResult.Completed? = null,
    val showTrace: Boolean = false,
    val missing: Boolean = false,
)

@HiltViewModel
class SavedResultViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: SavedCaseRepository,
    preferencesRepository: PreferencesRepository,
    private val reportBuilder: ReportBuilder,
) : ViewModel() {

    private val caseId: Long = checkNotNull(savedStateHandle.get<Long>("id"))

    val uiState: StateFlow<SavedResultUiState> = combine(
        flow {
            emit(repository.load(caseId))
        },
        preferencesRepository.preferences,
    ) { saved, prefs ->
        if (saved == null) {
            SavedResultUiState(isLoading = false, missing = true)
        } else {
            SavedResultUiState(
                isLoading = false,
                label = saved.label,
                result = saved.result,
                showTrace = prefs.showCalculationTrace,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SavedResultUiState())

    fun reportText(): String? {
        val state = uiState.value
        val completed = state.result ?: return null
        return reportBuilder.buildPlainText(
            state.label.ifBlank { "Inheritance calculation" },
            completed,
            estateOf = state.label.removePrefix("Estate of ").takeIf {
                state.label.startsWith("Estate of ") && it.isNotBlank()
            },
        )
    }
}
