package com.example.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SavedScenario
import com.example.data.UserRepository
import com.example.model.SimulationInputs
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AccountUiState(
    val scenarios: List<SavedScenario> = emptyList(),
    val saving: Boolean = false,
    val message: String? = null,
)

/** Loads and saves the signed-in user's simulator scenarios in Firestore. */
class AccountViewModel(
    private val repo: UserRepository = UserRepository(),
) : ViewModel() {

    private val _ui = MutableStateFlow(AccountUiState())
    val ui: StateFlow<AccountUiState> = _ui.asStateFlow()

    private var uid: String? = null
    private var listenJob: Job? = null

    /** Starts listening to the given user's scenarios (null stops listening). */
    fun bind(userId: String?) {
        if (userId == uid) return
        uid = userId
        listenJob?.cancel()
        _ui.value = AccountUiState()
        if (userId == null) return
        listenJob = viewModelScope.launch {
            repo.observeScenarios(userId)
                .catch { e -> _ui.update { it.copy(message = "Couldn't load scenarios: ${e.localizedMessage}") } }
                .collect { list -> _ui.update { it.copy(scenarios = list) } }
        }
    }

    fun save(name: String, inputs: SimulationInputs) {
        val id = uid ?: return
        val finalName = name.ifBlank { inputs.preset.label }
        viewModelScope.launch {
            _ui.update { it.copy(saving = true, message = null) }
            runCatching { repo.saveScenario(id, finalName, inputs) }
                .onSuccess { _ui.update { it.copy(message = "Saved \"$finalName\".") } }
                .onFailure { e -> _ui.update { it.copy(message = "Save failed: ${e.localizedMessage}") } }
            _ui.update { it.copy(saving = false) }
        }
    }

    fun delete(scenarioId: String) {
        val id = uid ?: return
        viewModelScope.launch {
            runCatching { repo.deleteScenario(id, scenarioId) }
                .onFailure { e -> _ui.update { it.copy(message = "Delete failed: ${e.localizedMessage}") } }
        }
    }

    fun clearMessage() = _ui.update { it.copy(message = null) }
}
