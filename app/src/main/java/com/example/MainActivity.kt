package com.example

import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.GameSoundEngine
import com.example.audio.SoundEvent
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.data.AvatarStorage
import com.example.data.LocalRoomRepository
import com.example.data.SentrySkin
import com.example.data.ShopStorage
import com.example.data.SkillTreeStorage
import com.example.data.StoryDeckStorage
import com.example.data.WardenRepository
import com.example.data.WardenRoomDatabase
import com.example.game.GameArenaScreen
import com.example.ui.sanctuary.SanctuaryScreen
import com.example.ui.sanctuary.SanctuaryViewModel
import com.example.ui.theme.VrataPeplaTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.flowOf

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        applyImmersiveFullscreen()
        setContent {
            VrataPeplaTheme {
                AppNavigation()
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyImmersiveFullscreen()
        }
    }

    override fun onPause() {
        GameSoundEngine.onAppBackgrounded()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        GameSoundEngine.onAppForegrounded()
    }

    private fun applyImmersiveFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        @Suppress("DEPRECATION")
        window.statusBarColor = Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}

private const val PREFS_ENTRY = "vrata_entry_prefs"
private const val KEY_OFFLINE_MODE = "offline_mode_enabled"
private const val KEY_SENTRY_SKIN = "selected_sentry_skin"
private const val KEY_ABILITY_HINT_COUNT = "ability_hint_count_v13"
private const val KEY_SOUND_ENABLED = "sound_effects_enabled"

@Composable
fun AppNavigation() {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(PREFS_ENTRY, Context.MODE_PRIVATE)
    }
    var offlineMode by remember {
        mutableStateOf(prefs.getBoolean(KEY_OFFLINE_MODE, false))
    }

    val cloudAvailable = remember(context) {
        BuildConfig.CLOUD_AUTH_ENABLED && FirebaseApp.getApps(context).isNotEmpty()
    }
    val auth = remember(cloudAvailable) {
        if (cloudAvailable) Firebase.auth else null
    }
    val authFlow = remember(auth) {
        auth?.authStateFlow() ?: flowOf<FirebaseUser?>(null)
    }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = auth?.currentUser)
    val user = currentUser

    when {
        user != null && cloudAvailable -> {
            val uid = user.uid
            val defaultName = user.displayName ?: "Хранитель Врат"
            key(uid) {
                AuthenticatedGameRoot(
                    sessionKey = uid,
                    useCloud = true,
                    defaultDisplayName = defaultName,
                    onExitOfflineMode = {}
                )
            }
        }
        offlineMode -> {
            key("local_warden") {
                AuthenticatedGameRoot(
                    sessionKey = "local_warden",
                    useCloud = false,
                    defaultDisplayName = "Хранитель Врат",
                    onExitOfflineMode = {
                        prefs.edit().putBoolean(KEY_OFFLINE_MODE, false).apply()
                        offlineMode = false
                    }
                )
            }
        }
        else -> {
            AuthScreen(
                onAuthSuccess = {
                    prefs.edit().putBoolean(KEY_OFFLINE_MODE, false).apply()
                    offlineMode = false
                },
                onContinueOffline = {
                    prefs.edit().putBoolean(KEY_OFFLINE_MODE, true).apply()
                    offlineMode = true
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedGameRoot(
    sessionKey: String,
    useCloud: Boolean,
    defaultDisplayName: String,
    onExitOfflineMode: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(PREFS_ENTRY, Context.MODE_PRIVATE)
    }
    var soundEnabled by remember {
        mutableStateOf(prefs.getBoolean(KEY_SOUND_ENABLED, true))
    }
    var abilityHintCount by remember {
        mutableIntStateOf(prefs.getInt(KEY_ABILITY_HINT_COUNT, 0))
    }
    LaunchedEffect(soundEnabled) {
        GameSoundEngine.soundEnabled = soundEnabled
    }
    val onToggleSound = {
        val next = !soundEnabled
        soundEnabled = next
        GameSoundEngine.soundEnabled = next
        prefs.edit().putBoolean(KEY_SOUND_ENABLED, next).apply()
        if (next) GameSoundEngine.play(SoundEvent.UI_CLICK)
    }

    val sanctuaryViewModel: SanctuaryViewModel = viewModel(
        key = "${sessionKey}_${useCloud}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val repo = if (useCloud) {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    WardenRepository(db = db, currentUserId = sessionKey)
                } else {
                    LocalRoomRepository(WardenRoomDatabase.getInstance(app).gameDao())
                }
                val savedSkin = SentrySkin.fromRaw(prefs.getString(KEY_SENTRY_SKIN, null))
                val savedSkillRanks = SkillTreeStorage.load(prefs, sessionKey)
                val savedAvatar = AvatarStorage.loadAvatar(prefs, sessionKey)
                val savedStoryDeck = StoryDeckStorage.load(prefs, sessionKey)
                val savedShopState = ShopStorage.load(prefs, sessionKey)
                SanctuaryViewModel(
                    repository = repo,
                    defaultDisplayName = defaultDisplayName,
                    initialSkin = savedSkin,
                    onSkinPersisted = { skin ->
                        prefs.edit().putString(KEY_SENTRY_SKIN, skin.name).apply()
                    },
                    initialSkillRanks = savedSkillRanks,
                    onSkillRanksPersisted = { ranks ->
                        SkillTreeStorage.save(prefs, sessionKey, ranks)
                    },
                    initialAvatar = savedAvatar,
                    onAvatarPresetSelected = { preset ->
                        AvatarStorage.selectPreset(prefs, sessionKey, preset)
                    },
                    initialStoryDeck = savedStoryDeck,
                    onStoryDeckPersisted = { state ->
                        StoryDeckStorage.save(prefs, sessionKey, state)
                    },
                    initialShopState = savedShopState,
                    onShopStatePersisted = { state ->
                        ShopStorage.save(prefs, sessionKey, state)
                    }
                )
            }
        }
    )

    val battle by sanctuaryViewModel.activeBattle.collectAsStateWithLifecycle()
    val currentBattle = battle
    if (currentBattle != null) {
        val showAbilityHint = remember(currentBattle) {
            abilityHintCount < 3
        }
        GameArenaScreen(
            sector = currentBattle.sector,
            profile = currentBattle.profileSnapshot,
            sentrySkin = currentBattle.sentrySkin,
            skillRanks = currentBattle.skillRanks,
            deckCardIds = currentBattle.deckCardIds,
            shopState = currentBattle.shopState,
            activeSupplies = currentBattle.activeSupplies,
            storySpeakerRu = currentBattle.storySpeakerRu,
            storyDialogueRu = currentBattle.storyDialogueRu,
            soundEnabled = soundEnabled,
            onToggleSound = onToggleSound,
            showAbilityHint = showAbilityHint,
            onAbilityHintShown = {
                val nextCount = (abilityHintCount + 1).coerceAtMost(3)
                abilityHintCount = nextCount
                prefs.edit().putInt(KEY_ABILITY_HINT_COUNT, nextCount).apply()
            },
            onRunFinished = { summary ->
                sanctuaryViewModel.recordRun(
                    currentProfile = currentBattle.profileSnapshot,
                    sector = currentBattle.sector,
                    summary = summary
                )
            },
            onAbandonRun = {
                sanctuaryViewModel.endBattle()
            }
        )
    } else {
        SanctuaryScreen(
            viewModel = sanctuaryViewModel,
            soundEnabled = soundEnabled,
            onToggleSound = onToggleSound,
            onLaunchExpedition = { profile ->
                sanctuaryViewModel.startBattle(profile = profile)
            },
            onPickGalleryAvatar = { uri ->
                val updated = AvatarStorage.saveGalleryPhoto(context, prefs, sessionKey, uri)
                if (updated != null) {
                    sanctuaryViewModel.setGalleryAvatar(updated)
                }
            },
            onExitOfflineMode = onExitOfflineMode
        )
    }
}
