package com.example.ui.sanctuary

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.GameSoundEngine
import com.example.audio.SoundEvent
import com.example.data.ALL_DECK_CARDS
import com.example.data.AvatarPreset
import com.example.data.CombatAspect
import com.example.data.DeckCodec
import com.example.data.ExpeditionRun
import com.example.data.GAME_SECTORS
import com.example.data.GameMode
import com.example.data.GameProgressRepository
import com.example.data.MAX_DECK_SIZE
import com.example.data.MINIGAME_SECTORS
import com.example.data.STORY_STAGES
import com.example.data.SectorConfig
import com.example.data.SentrySkin
import com.example.data.ShopItemId
import com.example.data.ShopPersistenceState
import com.example.data.SkillNodeDef
import com.example.data.SkillTreeCodec
import com.example.data.StoryDeckPersistenceState
import com.example.data.WardenAvatarState
import com.example.data.WardenProfile
import com.example.data.isShopUnlocked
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
    val skillRanks: Map<String, Int> = emptyMap(),
    val deckCardIds: List<String> = emptyList(),
    val shopState: ShopPersistenceState = ShopPersistenceState(),
    val activeSupplies: List<ShopItemId> = emptyList(),
    val storySpeakerRu: String? = null,
    val storyDialogueRu: String? = null
)

class SanctuaryViewModel(
    private val repository: GameProgressRepository,
    defaultDisplayName: String,
    initialSkin: SentrySkin = SentrySkin.RUNIC,
    private val onSkinPersisted: (SentrySkin) -> Unit = {},
    initialSkillRanks: Map<String, Int> = emptyMap(),
    private val onSkillRanksPersisted: (Map<String, Int>) -> Unit = {},
    initialAvatar: WardenAvatarState = WardenAvatarState(),
    private val onAvatarPresetSelected: (AvatarPreset) -> WardenAvatarState = { WardenAvatarState(preset = it) },
    initialStoryDeck: StoryDeckPersistenceState = StoryDeckPersistenceState(),
    private val onStoryDeckPersisted: (StoryDeckPersistenceState) -> Unit = {},
    initialShopState: ShopPersistenceState = ShopPersistenceState(),
    private val onShopStatePersisted: (ShopPersistenceState) -> Unit = {}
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

    private val _storyDeckState = MutableStateFlow(initialStoryDeck)
    val storyDeckState: StateFlow<StoryDeckPersistenceState> = _storyDeckState.asStateFlow()

    private val _shopState = MutableStateFlow(initialShopState)
    val shopState: StateFlow<ShopPersistenceState> = _shopState.asStateFlow()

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
        GameSoundEngine.play(SoundEvent.UI_CLICK)
    }

    fun selectGameMode(mode: GameMode) {
        val next = _storyDeckState.value.copy(mode = mode)
        _storyDeckState.value = next
        onStoryDeckPersisted(next)
        GameSoundEngine.play(SoundEvent.UI_CLICK)
    }

    fun selectStoryStage(stageNumber: Int) {
        val current = _storyDeckState.value
        val maxUnlocked = (current.completedStoryStages + 1).coerceIn(1, STORY_STAGES.size)
        val clamped = stageNumber.coerceIn(1, maxUnlocked)
        val next = current.copy(selectedStoryStage = clamped)
        _storyDeckState.value = next
        onStoryDeckPersisted(next)
        GameSoundEngine.play(SoundEvent.UI_CLICK)
    }

    fun selectMinigame(minigameId: String) {
        val current = _storyDeckState.value
        val validId = MINIGAME_SECTORS.firstOrNull { it.id == minigameId }?.id
            ?: MINIGAME_SECTORS.first().id
        val next = current.copy(selectedMinigameId = validId)
        _storyDeckState.value = next
        onStoryDeckPersisted(next)
        GameSoundEngine.play(SoundEvent.UI_CLICK)
    }

    fun toggleDeckCard(cardId: String) {
        val current = _storyDeckState.value
        val isStory = current.mode == GameMode.STORY
        val unlockedIds = if (isStory) {
            DeckCodec.unlockedStoryCardIds(current.completedStoryStages)
        } else {
            ALL_DECK_CARDS.map { it.id }.toSet()
        }
        if (cardId !in unlockedIds) return

        val deck = (if (isStory) current.storyDeckIds else current.wavesDeckIds).toMutableList()
        if (cardId in deck) {
            if (deck.size <= 1) return // Always keep at least 1 card in deck
            deck.remove(cardId)
        } else {
            if (deck.size >= MAX_DECK_SIZE) {
                deck.removeAt(0)
            }
            deck.add(cardId)
        }
        val next = if (isStory) {
            current.copy(storyDeckIds = deck)
        } else {
            current.copy(wavesDeckIds = deck)
        }
        _storyDeckState.value = next
        onStoryDeckPersisted(next)
        GameSoundEngine.play(SoundEvent.UI_CLICK)
    }

    fun selectAvatarPreset(preset: AvatarPreset) {
        _avatarState.value = onAvatarPresetSelected(preset)
        GameSoundEngine.play(SoundEvent.UI_CLICK)
    }

    fun setGalleryAvatar(newState: WardenAvatarState) {
        _avatarState.value = newState
        GameSoundEngine.play(SoundEvent.UPGRADE_SENTRY)
    }

    fun startBattle(profile: WardenProfile) {
        val sd = _storyDeckState.value
        val sector: SectorConfig
        val deckIds: List<String>
        var speaker: String? = null
        var dialogue: String? = null
        if (sd.mode == GameMode.STORY) {
            val stage = STORY_STAGES.firstOrNull { it.stageNumber == sd.selectedStoryStage } ?: STORY_STAGES.first()
            sector = stage.sector
            speaker = "${stage.storyChapterRu} • ${stage.storySpeakerRu}"
            dialogue = stage.storyDialogueRu
            val unlocked = DeckCodec.unlockedStoryCardIds(sd.completedStoryStages)
            deckIds = DeckCodec.normalizeDeck(sd.storyDeckIds, unlocked)
        } else if (sd.mode == GameMode.MINIGAMES) {
            val minigame = MINIGAME_SECTORS.firstOrNull { it.id == sd.selectedMinigameId }
                ?: MINIGAME_SECTORS.first()
            sector = minigame
            speaker = "Мини-игра Цитадели • ${minigame.difficultyLabelRu}"
            dialogue = minigame.loreRu
            val allIds = ALL_DECK_CARDS.map { it.id }.toSet()
            deckIds = DeckCodec.normalizeDeck(sd.wavesDeckIds, allIds)
        } else {
            sector = _selectedSector.value
            val allIds = ALL_DECK_CARDS.map { it.id }.toSet()
            deckIds = DeckCodec.normalizeDeck(sd.wavesDeckIds, allIds)
        }

        val currentShop = _shopState.value
        val (nextShopState, consumedSupplies) = if (isShopUnlocked(sd.completedStoryStages)) {
            currentShop.consumeBattleSupplies()
        } else {
            currentShop to emptyList()
        }
        if (consumedSupplies.isNotEmpty()) {
            _shopState.value = nextShopState
            onShopStatePersisted(nextShopState)
        }

        GameSoundEngine.play(SoundEvent.WAVE_START)
        _activeBattle.value = ActiveBattleSession(
            sector = sector,
            profileSnapshot = profile,
            sentrySkin = _selectedSkin.value,
            skillRanks = _skillRanks.value,
            deckCardIds = deckIds,
            shopState = nextShopState,
            activeSupplies = consumedSupplies,
            storySpeakerRu = speaker,
            storyDialogueRu = dialogue
        )
    }

    fun purchaseShopItem(item: ShopItemId, currentProfile: WardenProfile) {
        if (!isShopUnlocked(_storyDeckState.value.completedStoryStages)) return
        val current = _shopState.value
        val cost = current.costForNextPurchase(item) ?: return
        if (currentProfile.ashShards < cost) return

        viewModelScope.launch {
            repository.spendShards(cost, currentProfile)
                .onSuccess {
                    val updated = _shopState.value.withPurchased(item)
                    _shopState.value = updated
                    onShopStatePersisted(updated)
                    GameSoundEngine.play(SoundEvent.SHOP_BUY)
                }
        }
    }

    fun endBattle() {
        _activeBattle.value = null
    }

    fun clearStatusMessage() {
        _actionStatusMessage.value = null
    }

    fun selectAspect(aspect: CombatAspect) {
        GameSoundEngine.play(SoundEvent.UI_CLICK)
        viewModelScope.launch {
            repository.setAspect(aspect).onFailure { err ->
                _actionStatusMessage.value = err.localizedMessage ?: "Не удалось сменить аспект"
            }
        }
    }

    // Silent Skill Tree upgrades (no snackbar notifications!)
    fun upgradeSkillNode(node: SkillNodeDef, currentProfile: WardenProfile) {
        val currentMap = _skillRanks.value
        if (!SkillTreeCodec.isNodeUnlocked(node, currentMap)) return
        val currentRank = currentMap[node.id] ?: 0
        if (currentRank >= node.maxRank) return
        val cost = node.costForNextRank(currentRank)
        if (currentProfile.ashShards < cost) return

        viewModelScope.launch {
            repository.spendShards(cost, currentProfile)
                .onSuccess {
                    val nextMap = _skillRanks.value.toMutableMap().apply {
                        put(node.id, currentRank + 1)
                    }
                    _skillRanks.value = nextMap
                    onSkillRanksPersisted(nextMap)
                    GameSoundEngine.play(SoundEvent.SKILL_UPGRADE)
                }
        }
    }

    fun updateDisplayName(newName: String) {
        viewModelScope.launch {
            repository.updateDisplayName(newName)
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
        var bonusShards = 0L
        if (summary.victory && summary.storyStageNumber > 0) {
            val current = _storyDeckState.value
            val stageNum = summary.storyStageNumber
            val firstTimeClear = stageNum > current.completedStoryStages
            val stageDef = STORY_STAGES.firstOrNull { it.stageNumber == stageNum }
            if (firstTimeClear && stageDef != null) {
                bonusShards = stageDef.bonusShards
                val newCompleted = stageNum.coerceAtMost(STORY_STAGES.size)
                val unlocked = DeckCodec.unlockedStoryCardIds(newCompleted)
                val nextDeck = current.storyDeckIds.toMutableList()
                stageDef.rewardCardIds.forEach { cardId ->
                    if (cardId !in nextDeck && nextDeck.size < MAX_DECK_SIZE) {
                        nextDeck.add(cardId)
                    }
                }
                val nextState = current.copy(
                    completedStoryStages = newCompleted,
                    selectedStoryStage = (newCompleted + 1).coerceIn(1, STORY_STAGES.size),
                    storyDeckIds = DeckCodec.normalizeDeck(nextDeck, unlocked)
                )
                _storyDeckState.value = nextState
                onStoryDeckPersisted(nextState)
            }
        }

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
                shardsEarned = summary.shardsEarned + bonusShards.toInt(),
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
