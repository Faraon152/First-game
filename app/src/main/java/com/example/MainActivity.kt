package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.data.LocalRoomRepository
import com.example.data.SectorConfig
import com.example.data.WardenProfile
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
        setContent {
            VrataPeplaTheme {
                AppNavigation()
            }
        }
    }
}

private data class ActiveBattleSession(
    val sector: SectorConfig,
    val profileSnapshot: WardenProfile
)

private const val PREFS_ENTRY = "vrata_entry_prefs"
private const val KEY_OFFLINE_MODE = "offline_mode_enabled"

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
                SanctuaryViewModel(
                    repository = repo,
                    defaultDisplayName = defaultDisplayName
                )
            }
        }
    )

    var activeBattle by remember { mutableStateOf<ActiveBattleSession?>(null) }

    val battle = activeBattle
    if (battle != null) {
        GameArenaScreen(
            sector = battle.sector,
            profile = battle.profileSnapshot,
            onRunFinished = { summary ->
                sanctuaryViewModel.recordRun(
                    currentProfile = battle.profileSnapshot,
                    sector = battle.sector,
                    summary = summary
                )
            },
            onAbandonRun = {
                activeBattle = null
            }
        )
    } else {
        SanctuaryScreen(
            viewModel = sanctuaryViewModel,
            onLaunchExpedition = { sector, profile ->
                activeBattle = ActiveBattleSession(sector = sector, profileSnapshot = profile)
            },
            onExitOfflineMode = onExitOfflineMode
        )
    }
}
