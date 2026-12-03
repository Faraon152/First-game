package com.example.ui.sanctuary

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CombatAspect
import com.example.data.ExpeditionRun
import com.example.data.GAME_SECTORS
import com.example.data.SectorConfig
import com.example.data.TalentType
import com.example.data.WardenProfile
import com.example.data.WardenRepository
import com.example.game.RunSummary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class SanctuaryViewModel(
    private val repository: WardenRepository,
    private val currentUserId: String
) : ViewModel() {

    val profileState: StateFlow<UiState<WardenProfile?>> = repository.observeProfile(currentUserId)
        .map<WardenProfile?, UiState<WardenProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Не удалось загрузить профиль"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val runsState: StateFlow<UiState<List<ExpeditionRun>>> = repository.observeRuns(currentUserId)
        .map<List<ExpeditionRun>, UiState<List<ExpeditionRun>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing runs", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Не удалось загрузить хронику"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _selectedSector = MutableStateFlow(GAME_SECTORS.first())
    val selectedSector: StateFlow<SectorConfig> = _selectedSector.asStateFlow()

    private val _actionStatusMessage = MutableStateFlow<String?>(null)
    val actionStatusMessage: StateFlow<String?> = _actionStatusMessage.asStateFlow()

    init {
        viewModelScope.launch {
            val defaultName = Firebase.auth.currentUser?.displayName ?: "Хранитель Врат"
            repository.ensureProfile(currentUserId, defaultName).onFailure { err ->
                _actionStatusMessage.value = err.localizedMessage ?: "Ошибка инициализации профиля"
            }
        }
    }

    fun selectSector(sector: SectorConfig) {
        _selectedSector.value = sector
    }

    fun clearStatusMessage() {
        _actionStatusMessage.value = null
    }

    fun selectAspect(aspect: CombatAspect) {
        viewModelScope.launch {
            repository.setAspect(currentUserId, aspect).onFailure { err ->
                _actionStatusMessage.value = err.localizedMessage ?: "Не удалось сменить аспект"
            }
        }
    }

    fun upgradeTalent(talent: TalentType, currentProfile: WardenProfile) {
        viewModelScope.launch {
            repository.upgradeTalent(currentUserId, talent, currentProfile)
                .onSuccess {
                    _actionStatusMessage.value = "${talent.titleRu} усилен!"
                }
                .onFailure { err ->
                    _actionStatusMessage.value = err.localizedMessage ?: "Не удалось улучшить талант"
                }
        }
    }

    fun updateDisplayName(newName: String) {
        viewModelScope.launch {
            repository.updateDisplayName(currentUserId, newName)
                .onSuccess {
                    _actionStatusMessage.value = "Имя Хранителя обновлено"
                }
                .onFailure { err ->
                    _actionStatusMessage.value = err.localizedMessage ?: "Недопустимое имя"
                }
        }
    }

    fun recordRun(
        currentProfile: WardenProfile,
        sector: SectorConfig,
        summary: RunSummary
    ) {
        viewModelScope.launch {
            repository.recordExpeditionResult(
                userId = currentUserId,
                currentProfile = currentProfile,
                sectorName = sector.nameRu,
                aspectUsed = currentProfile.aspectEnum(),
                victory = summary.victory,
                waveReached = summary.waveReached,
                score = summary.score,
                kills = summary.kills,
                chronoKills = summary.chronoKills,
                sentriesBuilt = summary.sentriesBuilt,
                shardsEarned = summary.shardsEarned,
                durationSec = summary.durationSec
            ).onFailure { err ->
                _actionStatusMessage.value = err.localizedMessage ?: "Не удалось сохранить экспедицию"
            }
        }
    }

    fun deleteRun(runId: String) {
        viewModelScope.launch {
            repository.deleteRun(currentUserId, runId).onFailure { err ->
                _actionStatusMessage.value = err.localizedMessage ?: "Не удалось удалить запись"
            }
        }
    }

    private companion object {
        const val TAG = "SanctuaryVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
