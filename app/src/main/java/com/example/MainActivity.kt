package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fastfood
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.SportsEsports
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.launch
import com.example.audio.GameAudioManager
import com.example.appcheck.configureAppCheck
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutGoogle
import com.example.data.AiAdvisorRepository
import com.example.data.LocalShopStorage
import com.example.data.ShopRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BangBudiScreen
import com.example.ui.screens.DenahScreen
import com.example.ui.screens.KantinRiwayatScreen
import com.example.ui.screens.KonsolTempatScreen
import com.example.ui.theme.BosRentalPsTheme
import com.example.ui.theme.LoungeSurface
import com.example.ui.theme.LoungeSurfaceHigh
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.BangBudiViewModel
import com.example.viewmodel.GameViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

enum class AppTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DENAH("denah", "Denah", Icons.Rounded.GridView, Icons.Outlined.GridView, "nav_denah"),
    KONSOL("konsol_tempat", "Konsol", Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports, "nav_konsol"),
    KANTIN("kantin_riwayat", "Kantin", Icons.Rounded.Fastfood, Icons.Outlined.Fastfood, "nav_kantin"),
    BANG_BUDI("bang_budi", "Bang Budi", Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq, "nav_bang_budi")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            BosRentalPsTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MidnightBg
                ) {
                    BosRentalAppRoot()
                }
            }
        }
    }
}

@Composable
private fun BosRentalAppRoot() {
    val context = LocalContext.current
    val localStorage = remember(context) { LocalShopStorage(context.applicationContext) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var playLocalMode by remember { mutableStateOf(localStorage.skipLoginScreen) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null && !playLocalMode) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
                playLocalMode = false
            },
            onPlayLocal = {
                localStorage.skipLoginScreen = true
                playLocalMode = true
            }
        )
    } else {
        val isSignedIn = currentUser != null
        val sessionKey = currentUser?.uid ?: "local_guest"
        val email = currentUser?.email
        key(sessionKey) {
            BosRentalMainShell(
                sessionKey = sessionKey,
                isSignedIn = isSignedIn,
                userEmail = email,
                localStorage = localStorage,
                onSwitchToSignIn = {
                    currentUser = Firebase.auth.currentUser
                },
                onSignedOut = {
                    localStorage.skipLoginScreen = false
                    playLocalMode = false
                }
            )
        }
    }
}

@Composable
private fun BosRentalMainShell(
    sessionKey: String,
    isSignedIn: Boolean,
    userEmail: String?,
    localStorage: LocalShopStorage,
    onSwitchToSignIn: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val gameViewModel: GameViewModel = viewModel(
        key = "game_$sessionKey",
        factory = viewModelFactory {
            initializer {
                val repo = if (isSignedIn) ShopRepository(context.applicationContext) else null
                GameViewModel(repo, localStorage)
            }
        }
    )

    val bangBudiViewModel: BangBudiViewModel = viewModel(
        key = "budi_$sessionKey",
        factory = viewModelFactory {
            initializer {
                BangBudiViewModel(AiAdvisorRepository())
            }
        }
    )

    val gameState by gameViewModel.gameState.collectAsStateWithLifecycle()
    val logsState by gameViewModel.dailyLogsState.collectAsStateWithLifecycle()
    val cloudError by gameViewModel.cloudError.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    val audioManager = remember(context) { GameAudioManager(context.applicationContext) }
    val bgmEnabled by audioManager.bgmEnabled.collectAsStateWithLifecycle()
    val sfxEnabled by audioManager.sfxEnabled.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.DENAH) }
    val snackbarHostState = remember { SnackbarHostState() }

    DisposableEffect(lifecycleOwner, audioManager) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> audioManager.setAppForeground(true)
                Lifecycle.Event.ON_PAUSE -> audioManager.setAppForeground(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            audioManager.release()
        }
    }

    LaunchedEffect(currentTab, audioManager) {
        audioManager.setVoiceScreenActive(currentTab == AppTab.BANG_BUDI)
    }

    LaunchedEffect(gameViewModel, audioManager) {
        gameViewModel.sfxEvent.collect { sfx ->
            audioManager.play(sfx)
        }
    }

    LaunchedEffect(gameViewModel) {
        gameViewModel.toastEvent.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Back from secondary tabs returns to Denah
    if (currentTab != AppTab.DENAH) {
        BackHandler {
            currentTab = AppTab.DENAH
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MidnightBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = LoungeSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NeonCyan,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = LoungeSurfaceHigh,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(tab.testTag)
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
                if (useRail) {
                    NavigationRail(
                        containerColor = LoungeSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NeonCyan,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = LoungeSurfaceHigh,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentTab) {
                        AppTab.DENAH -> DenahScreen(
                            state = gameState,
                            cloudError = cloudError,
                            viewModel = gameViewModel,
                            onOpenBangBudi = { currentTab = AppTab.BANG_BUDI },
                            onOpenKonsolTempat = { currentTab = AppTab.KONSOL },
                            onOpenKantin = { currentTab = AppTab.KANTIN },
                            bgmEnabled = bgmEnabled,
                            sfxEnabled = sfxEnabled,
                            onToggleBgm = { audioManager.toggleBgm() },
                            onToggleSfx = { audioManager.toggleSfx() }
                        )
                        AppTab.KONSOL -> KonsolTempatScreen(
                            state = gameState,
                            viewModel = gameViewModel
                        )
                        AppTab.KANTIN -> KantinRiwayatScreen(
                            state = gameState,
                            logsState = logsState,
                            userEmail = userEmail,
                            isSignedIn = isSignedIn,
                            viewModel = gameViewModel,
                            onSignInGoogle = {
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = { onSwitchToSignIn() },
                                    onAuthError = { msg ->
                                        scope.launch {
                                            snackbarHostState.showSnackbar(msg)
                                        }
                                    },
                                    scope = scope
                                )
                            },
                            onSignOut = {
                                bangBudiViewModel.stopVoiceConversation()
                                signOutGoogle(credentialManager, scope) {
                                    onSignedOut()
                                }
                            },
                            bgmEnabled = bgmEnabled,
                            sfxEnabled = sfxEnabled,
                            onToggleBgm = { audioManager.toggleBgm() },
                            onToggleSfx = { audioManager.toggleSfx() }
                        )
                        AppTab.BANG_BUDI -> BangBudiScreen(
                            gameState = gameState,
                            viewModel = bangBudiViewModel
                        )
                    }
                }
            }
        }
    }
}
