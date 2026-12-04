package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.AudioSynthEngine
import com.example.data.PreferencesStore
import com.example.data.TournamentDoc
import com.example.data.UiState
import com.example.data.UserProfileDoc
import com.example.data.WordMasterRepository
import com.example.domain.DictionaryEngine
import com.example.domain.GameMode
import com.example.ui.AppViewModel
import com.example.ui.components.AtmosphericBackground
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DailyAndRankingsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SpeedBattleScreen
import com.example.ui.screens.StoreScreen
import com.example.ui.screens.WordChallengeScreen
import com.example.ui.screens.WordDetectiveScreen
import com.example.ui.screens.WordMasterScreen
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.WordMasterTheme
import com.example.ui.theme.WordMasterThemeExtras
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private enum class TopNavTab(
    val routeId: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    PLAY("play", R.string.nav_play, Icons.Filled.Home, Icons.Outlined.Home),
    BATTLE("battle", R.string.nav_battle, Icons.Filled.Bolt, Icons.Outlined.Bolt),
    DAILY("daily", R.string.nav_rankings, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    STORE("store", R.string.nav_store, Icons.Filled.Storefront, Icons.Outlined.Storefront),
    PROFILE("profile", R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person)
}

private sealed interface ActivePlayRoute {
    data object None : ActivePlayRoute
    data object WordChallenge : ActivePlayRoute
    data object WordDetective : ActivePlayRoute
    data object WordMaster : ActivePlayRoute
    data object DailyChallenge : ActivePlayRoute
    data class TournamentRound(val tournament: TournamentDoc) : ActivePlayRoute
}

class MainActivity : ComponentActivity() {

    private val audioEngine by lazy { AudioSynthEngine() }
    private val dictionaryEngine by lazy { DictionaryEngine() }
    private val preferencesStore by lazy { PreferencesStore(applicationContext) }
    private val repository by lazy { WordMasterRepository(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        setContent {
            var currentUid by remember { mutableStateOf(Firebase.auth.currentUser?.uid) }

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                    currentUid = firebaseAuth.currentUser?.uid
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose {
                    Firebase.auth.removeAuthStateListener(listener)
                }
            }

            val uid = currentUid
            if (uid.isNullOrBlank()) {
                WordMasterTheme(themeId = "cyber_neon") {
                    AuthScreen(
                        onAuthSuccess = {
                            currentUid = Firebase.auth.currentUser?.uid
                        }
                    )
                }
            } else {
                // Strictly scope ViewModel & navigation state to active Google Sign-In UID
                key(uid) {
                    val appContext = LocalContext.current.applicationContext
                    val appViewModel: AppViewModel = viewModel(
                        key = "wm_vm_$uid",
                        factory = viewModelFactory {
                            initializer {
                                AppViewModel(
                                    userId = uid,
                                    appContext = appContext,
                                    repository = repository,
                                    preferencesStore = preferencesStore,
                                    dictionary = dictionaryEngine,
                                    audio = audioEngine
                                )
                            }
                        }
                    )
                    WordMasterAuthenticatedShell(viewModel = appViewModel)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        audioEngine.onForeground()
    }

    override fun onStop() {
        super.onStop()
        audioEngine.onBackground()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            audioEngine.release()
        }
    }
}

@Composable
private fun WordMasterAuthenticatedShell(viewModel: AppViewModel) {
    val activeThemeId by viewModel.activeThemeId.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val audioPrefs by viewModel.audioPrefs.collectAsStateWithLifecycle()
    val dictionaryReady by viewModel.dictionaryReady.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val profile: UserProfileDoc = (profileState as? UiState.Success)?.data ?: viewModel.currentProfile
    val dictionaryCount = if (dictionaryReady) viewModel.dictionary.wordCount else 0

    var selectedTab by remember { mutableStateOf(TopNavTab.PLAY) }
    var activePlayRoute by remember { mutableStateOf<ActivePlayRoute>(ActivePlayRoute.None) }

    WordMasterTheme(themeId = activeThemeId) {
        val scheme = MaterialTheme.colorScheme
        val ext = WordMasterThemeExtras.colors

        AtmosphericBackground {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 600.dp
                val inFullscreenGame = activePlayRoute != ActivePlayRoute.None

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        )
                    },
                    bottomBar = {
                        if (!isWideScreen && !inFullscreenGame) {
                            NavigationBar(
                                containerColor = ext.glassSurfaceStrong,
                                contentColor = scheme.onSurface,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                TopNavTab.entries.forEach { tab ->
                                    val selected = selectedTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { selectedTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(tab.labelRes),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = scheme.primary,
                                            selectedTextColor = scheme.primary,
                                            indicatorColor = scheme.primary.copy(alpha = 0.18f),
                                            unselectedIconColor = ext.textMuted,
                                            unselectedTextColor = ext.textMuted
                                        ),
                                        modifier = Modifier.testTag("nav_${tab.routeId}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        // Tablet / Desktop NavigationRail
                        if (isWideScreen && !inFullscreenGame) {
                            NavigationRail(
                                containerColor = ext.glassSurfaceStrong,
                                contentColor = scheme.onSurface,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .windowInsetsPadding(WindowInsets.safeDrawing)
                            ) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "WM",
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = scheme.primary
                                )
                                Spacer(Modifier.height(18.dp))
                                TopNavTab.entries.forEach { tab ->
                                    val selected = selectedTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { selectedTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(tab.labelRes),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = scheme.primary,
                                            selectedTextColor = scheme.primary,
                                            indicatorColor = scheme.primary.copy(alpha = 0.2f),
                                            unselectedIconColor = ext.textMuted,
                                            unselectedTextColor = ext.textMuted
                                        ),
                                        modifier = Modifier.testTag("rail_${tab.routeId}")
                                    )
                                }
                            }
                        }

                        // Primary Content Column
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .then(
                                    if (inFullscreenGame) Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                                    else Modifier.windowInsetsPadding(WindowInsets.statusBars)
                                )
                        ) {
                            // Subtle retry bar if profile stream errored
                            val err = (profileState as? UiState.Error)?.message
                            if (!err.isNullOrBlank() && !inFullscreenGame) {
                                Surface(
                                    color = scheme.errorContainer.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, scheme.error.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = err,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onErrorContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = { viewModel.retryProfileInit() }) {
                                            Text(stringResource(R.string.action_retry), color = scheme.onErrorContainer)
                                        }
                                    }
                                }
                            }

                            AnimatedContent(
                                targetState = Pair(inFullscreenGame, activePlayRoute to selectedTab),
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "mainRouter",
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            ) { (fullscreen, pair) ->
                                val (playRoute, tab) = pair
                                if (fullscreen) {
                                    when (playRoute) {
                                        ActivePlayRoute.WordChallenge -> WordChallengeScreen(
                                            mode = GameMode.WORD_CHALLENGE,
                                            viewModel = viewModel,
                                            audioPrefs = audioPrefs,
                                            isWideScreen = isWideScreen,
                                            onOpenStore = {
                                                activePlayRoute = ActivePlayRoute.None
                                                selectedTab = TopNavTab.STORE
                                            },
                                            onBack = { activePlayRoute = ActivePlayRoute.None }
                                        )

                                        ActivePlayRoute.DailyChallenge -> WordChallengeScreen(
                                            mode = GameMode.DAILY_CHALLENGE,
                                            viewModel = viewModel,
                                            audioPrefs = audioPrefs,
                                            isWideScreen = isWideScreen,
                                            fixedRack = viewModel.dictionary.generateDailyRack(viewModel.todayDateKey),
                                            fixedDurationSec = 90,
                                            dailyDateKey = viewModel.todayDateKey,
                                            onOpenStore = {
                                                activePlayRoute = ActivePlayRoute.None
                                                selectedTab = TopNavTab.STORE
                                            },
                                            onBack = {
                                                activePlayRoute = ActivePlayRoute.None
                                                selectedTab = TopNavTab.DAILY
                                            }
                                        )

                                        is ActivePlayRoute.TournamentRound -> WordChallengeScreen(
                                            mode = GameMode.TOURNAMENT,
                                            viewModel = viewModel,
                                            audioPrefs = audioPrefs,
                                            isWideScreen = isWideScreen,
                                            fixedRack = playRoute.tournament.letters,
                                            fixedDurationSec = playRoute.tournament.durationSec.toInt(),
                                            tournamentCode = playRoute.tournament.code,
                                            tournamentTitle = playRoute.tournament.title,
                                            onOpenStore = {
                                                activePlayRoute = ActivePlayRoute.None
                                                selectedTab = TopNavTab.STORE
                                            },
                                            onBack = {
                                                activePlayRoute = ActivePlayRoute.None
                                                selectedTab = TopNavTab.DAILY
                                            }
                                        )

                                        ActivePlayRoute.WordDetective -> WordDetectiveScreen(
                                            viewModel = viewModel,
                                            audioPrefs = audioPrefs,
                                            unlockedDetectiveLevel = profile.detectiveLevel.toInt(),
                                            onOpenStore = {
                                                activePlayRoute = ActivePlayRoute.None
                                                selectedTab = TopNavTab.STORE
                                            },
                                            onBack = { activePlayRoute = ActivePlayRoute.None }
                                        )

                                        ActivePlayRoute.WordMaster -> WordMasterScreen(
                                            viewModel = viewModel,
                                            audioPrefs = audioPrefs,
                                            solvedIds = profile.crosswordSolvedIds,
                                            isWideScreen = isWideScreen,
                                            onOpenStore = {
                                                activePlayRoute = ActivePlayRoute.None
                                                selectedTab = TopNavTab.STORE
                                            },
                                            onBack = { activePlayRoute = ActivePlayRoute.None }
                                        )

                                        ActivePlayRoute.None -> Unit
                                    }
                                } else {
                                    when (tab) {
                                        TopNavTab.PLAY -> HomeScreen(
                                            profile = profile,
                                            audioPrefs = audioPrefs,
                                            todayDateKey = viewModel.todayDateKey,
                                            dictionaryCount = dictionaryCount,
                                            onToggleMusic = viewModel::toggleMusicMute,
                                            onToggleSfx = viewModel::toggleSfxMute,
                                            onLaunchWordChallenge = { activePlayRoute = ActivePlayRoute.WordChallenge },
                                            onLaunchWordDetective = { activePlayRoute = ActivePlayRoute.WordDetective },
                                            onLaunchWordMaster = { activePlayRoute = ActivePlayRoute.WordMaster },
                                            onLaunchSpeedBattle = { selectedTab = TopNavTab.BATTLE },
                                            onLaunchDailyChallenge = {
                                                if (profile.lastDailyDate == viewModel.todayDateKey) {
                                                    selectedTab = TopNavTab.DAILY
                                                } else {
                                                    activePlayRoute = ActivePlayRoute.DailyChallenge
                                                }
                                            },
                                            onOpenProfile = { selectedTab = TopNavTab.PROFILE },
                                            isWideScreen = isWideScreen
                                        )

                                        TopNavTab.BATTLE -> SpeedBattleScreen(
                                            viewModel = viewModel,
                                            profile = profile,
                                            audioPrefs = audioPrefs,
                                            isWideScreen = isWideScreen
                                        )

                                        TopNavTab.DAILY -> DailyAndRankingsScreen(
                                            viewModel = viewModel,
                                            profile = profile,
                                            audioPrefs = audioPrefs,
                                            onPlayDailyChallenge = { activePlayRoute = ActivePlayRoute.DailyChallenge },
                                            onPlayTournament = { t -> activePlayRoute = ActivePlayRoute.TournamentRound(t) },
                                            onOpenStore = { selectedTab = TopNavTab.STORE }
                                        )

                                        TopNavTab.STORE -> StoreScreen(
                                            viewModel = viewModel,
                                            audioPrefs = audioPrefs
                                        )

                                        TopNavTab.PROFILE -> ProfileScreen(
                                            viewModel = viewModel,
                                            profile = profile,
                                            audioPrefs = audioPrefs,
                                            onOpenStore = { selectedTab = TopNavTab.STORE }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
