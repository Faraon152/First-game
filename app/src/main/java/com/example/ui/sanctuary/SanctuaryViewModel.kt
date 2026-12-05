package com.example.ui.sanctuary

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AvatarPreset
import com.example.data.CombatAspect
import com.example.data.ExpeditionRun
import com.example.data.GAME_SECTORS
import com.example.data.GameProgressRepository
import com.example.data.SectorConfig
import com.example.data.SentrySkin
import com.example.data.SkillNodeDef
import com.example.data.SkillTreeCodec
import com.example.data.TalentType
import com.example.data.WardenAvatarState
import com.example.data.WardenProfile
import com.example.game.RunSummary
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

data class ActiveBattleSession(
    val sector: SectorConfig,
    val profileSnapshot: WardenProfile,
    val sentrySkin: SentrySkin = SentrySkin.RUNIC,
    val skillRanks: Map<String, Int> = emptyMap()
)

class SanctuaryViewModel(
    private val repository: GameProgressRepository,
    defaultDisplayName: String,
    initialSkin: SentrySkin = SentrySkin.RUNIC,
    private val onSkinPersisted: (SentrySkin) -> Unit = {},
    initialSkillRanks: Map<String, Int> = emptyMap(),
    private val onSkillRanksPersisted: (Map<String, Int>) -> Unit = {},
    initialAvatar: WardenAvatarState = WardenAvatarState(),
    private val onAvatarPresetSelected: (AvatarPreset) -> WardenAvatarState = { WardenAvatarState(preset = it) }
) : ViewModel() {

    val isCloudBacked: Boolean = repository.isCloudBacked

    val profileState: StateFlow<UiState<WardenProfile?>> = repository.observeProfile()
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

    val runsState: StateFlow<UiState<List<ExpeditionRun>>> = repository.observeRuns()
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

    private val _selectedSkin = MutableStateFlow(initialSkin)
    val selectedSkin: StateFlow<SentrySkin> = _selectedSkin.asStateFlow()

    private val _skillRanks = MutableStateFlow(initialSkillRanks)
    val skillRanks: StateFlow<Map<String, Int>> = _skillRanks.asStateFlow()

    private val _avatarState = MutableStateFlow(initialAvatar)
    val avatarState: StateFlow<WardenAvatarState> = _avatarState.asStateFlow()

    private val _activeBattle = MutableStateFlow<ActiveBattleSession?>(null)
    val activeBattle: StateFlow<ActiveBattleSession?> = _activeBattle.asStateFlow()

    private val _actionStatusMessage = MutableStateFlow<String?>(null)
    val actionStatusMessage: StateFlow<String?> = _actionStatusMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureProfile(defaultDisplayName).onFailure { err ->
                _actionStatusMessage.value = err.localizedMessage ?: "Ошибка инициализации профиля"
            }
        }
    }

    fun selectSector(sector: SectorConfig) {
        _selectedSector.value = sector
    }

    fun selectSentrySkin(skin: SentrySkin) {
        _selectedSkin.value = skin
        onSkinPersisted(skin)
    }

    fun selectAvatarPreset(preset: AvatarPreset) {
        _avatarState.value = onAvatarPresetSelected(preset)
        _actionStatusMessage.value = "Аватар обновлён: ${preset.titleRu}"
    }

    fun setGalleryAvatar(newState: WardenAvatarState) {
        _avatarState.value = newState
        _actionStatusMessage.value = "Аватар из галереи установлен!"
    }

    fun startBattle(sector: SectorConfig, profile: WardenProfile) {
        _activeBattle.value = ActiveBattleSession(
            sector = sector,
            profileSnapshot = profile,
            sentrySkin = _selectedSkin.value,
            skillRanks = _skillRanks.value
        )
    }

    fun endBattle() {
        _activeBattle.value = null
    }

    fun clearStatusMessage() {
        _actionStatusMessage.value = null
    }

    fun selectAspect(aspect: CombatAspect) {
        viewModelScope.launch {
            repository.setAspect(aspect).onFailure { err ->
                _actionStatusMessage.value = err.localizedMessage ?: "Не удалось сменить аспект"
            }
        }
    }

    fun upgradeTalent(talent: TalentType, currentProfile: WardenProfile) {
        viewModelScope.launch {
            repository.upgradeTalent(talent, currentProfile)
                .onSuccess {
                    _actionStatusMessage.value = "${talent.titleRu} усилен!"
                }
                .onFailure { err ->
                    _actionStatusMessage.value = err.localizedMessage ?: "Не удалось улучшить талант"
                }
        }
    }

    fun upgradeSkillNode(node: SkillNodeDef, currentProfile: WardenProfile) {
        val currentMap = _skillRanks.value
        if (!SkillTreeCodec.isNodeUnlocked(node, currentMap)) {
            _actionStatusMessage.value = "Сначала изучите предыдущий узел ветви"
            return
        }
        val currentRank = currentMap[node.id] ?: 0
        if (currentRank >= node.maxRank) {
            _actionStatusMessage.value = "Узел уже максимального ранга"
            return
        }
        val cost = node.costForNextRank(currentRank)
        if (currentProfile.ashShards < cost) {
            _actionStatusMessage.value = "Недостаточно Осколков Пепла (нужно $cost)"
            return
        }
        viewModelScope.launch {
            repository.spendShards(cost, currentProfile)
                .onSuccess {
                    val nextMap = _skillRanks.value.toMutableMap().apply {
                        put(node.id, currentRank + 1)
                    }
                    _skillRanks.value = nextMap
                    onSkillRanksPersisted(nextMap)
                    _actionStatusMessage.value = "${node.titleRu}: ранг ${currentRank + 1}/${node.maxRank}!"
                }
                .onFailure { err ->
                    _actionStatusMessage.value = err.localizedMessage ?: "Не удалось улучшить узел древа"
                }
        }
    }

    fun updateDisplayName(newName: String) {
        viewModelScope.launch {
            repository.updateDisplayName(newName)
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
            repository.deleteRun(runId).onFailure { err ->
                _actionStatusMessage.value = err.localizedMessage ?: "Не удалось удалить запись"
            }
        }
    }

    private companion object {
        const val TAG = "SanctuaryVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
