package com.zhk.faraid.feature.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zhk.faraid.core.repository.SavedCaseRepository
import com.zhk.faraid.core.repository.SavedCaseSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SavedCasesUiState(
    val cases: List<SavedCaseSummary> = emptyList(),
    val isLoading: Boolean = true,
    val message: String? = null,
)

@HiltViewModel
class SavedCasesViewModel @Inject constructor(
    private val repository: SavedCaseRepository,
) : ViewModel() {

    private val messages = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SavedCasesUiState> =
        combine(repository.observeSummaries(), messages) { cases, message ->
            SavedCasesUiState(cases = cases, isLoading = false, message = message)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SavedCasesUiState())

    fun delete(id: Long) = viewModelScope.launch {
        runCatching { repository.delete(id) }
            .onFailure { messages.value = "That calculation could not be deleted." }
    }

    fun deleteAll() = viewModelScope.launch {
        runCatching { repository.deleteAll() }
            .onSuccess { messages.value = "All saved calculations were deleted." }
            .onFailure { messages.value = "Some calculations could not be deleted." }
    }

    fun dismissMessage() { messages.value = null }
}
