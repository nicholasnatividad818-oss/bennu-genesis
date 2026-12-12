package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ScenarioRepository
import com.example.model.SavedScenario
import com.example.model.SimulationInputs
import com.example.model.SimulationOutputs
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface VaultListUiState {
    data object Loading : VaultListUiState
    data class Success(val scenarios: List<SavedScenario>) : VaultListUiState
    data class Error(val message: String) : VaultListUiState
}

data class VaultActionState(
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val comparePrimaryId: String? = null,
    val compareSecondaryId: String? = null,
)

class ScenarioVaultViewModel(
    private val userId: String,
    private val repository: ScenarioRepository,
) : ViewModel() {

    val scenariosState: StateFlow<VaultListUiState> = repository.observeScenarios(userId)
        .map<List<SavedScenario>, VaultListUiState> { VaultListUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(VaultListUiState.Error(rootError.message ?: "Failed to load Cloud Scenario Vault"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = VaultListUiState.Loading,
        )

    private val _actionState = MutableStateFlow(VaultActionState())
    val actionState: StateFlow<VaultActionState> = _actionState.asStateFlow()

    fun saveScenario(
        name: String,
        siteName: String,
        notes: String,
        inputs: SimulationInputs,
        outputs: SimulationOutputs,
    ) {
        _actionState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.saveScenario(name, siteName, notes, inputs, outputs)
            result.fold(
                onSuccess = {
                    _actionState.update {
                        it.copy(isBusy = false, statusMessage = "Saved \"$name\" to Cloud Vault.")
                    }
                },
                onFailure = { err ->
                    _actionState.update {
                        it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Save failed")
                    }
                },
            )
        }
    }

    fun updateScenarioMeta(scenarioId: String, name: String, notes: String) {
        _actionState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.updateScenarioMeta(scenarioId, name, notes)
            result.fold(
                onSuccess = {
                    _actionState.update {
                        it.copy(isBusy = false, statusMessage = "Updated scenario metadata.")
                    }
                },
                onFailure = { err ->
                    _actionState.update {
                        it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Update failed")
                    }
                },
            )
        }
    }

    fun deleteScenario(scenarioId: String) {
        _actionState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.deleteScenario(scenarioId)
            result.fold(
                onSuccess = {
                    _actionState.update { state ->
                        state.copy(
                            isBusy = false,
                            statusMessage = "Scenario deleted.",
                            comparePrimaryId = if (state.comparePrimaryId == scenarioId) null else state.comparePrimaryId,
                            compareSecondaryId = if (state.compareSecondaryId == scenarioId) null else state.compareSecondaryId,
                        )
                    }
                },
                onFailure = { err ->
                    _actionState.update {
                        it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Delete failed")
                    }
                },
            )
        }
    }

    fun toggleCompareSelection(scenarioId: String) {
        _actionState.update { state ->
            when {
                state.comparePrimaryId == scenarioId -> state.copy(
                    comparePrimaryId = state.compareSecondaryId,
                    compareSecondaryId = null,
                )
                state.compareSecondaryId == scenarioId -> state.copy(compareSecondaryId = null)
                state.comparePrimaryId == null -> state.copy(comparePrimaryId = scenarioId)
                state.compareSecondaryId == null -> state.copy(compareSecondaryId = scenarioId)
                else -> state.copy(
                    comparePrimaryId = state.compareSecondaryId,
                    compareSecondaryId = scenarioId,
                )
            }
        }
    }

    fun clearMessages() {
        _actionState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    class Factory(
        private val userId: String,
        private val repository: ScenarioRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ScenarioVaultViewModel(userId, repository) as T
        }
    }
}
