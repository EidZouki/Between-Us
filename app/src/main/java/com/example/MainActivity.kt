package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.authStateFlow
import com.example.data.local.PreferencesManager
import com.example.data.local.SoundAndHaptics
import com.example.data.remote.BetweenUsRepository
import com.example.model.GameMode
import com.example.model.GameMood
import com.example.model.RoomStatus
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.screens.AuthSplashScreen
import com.example.ui.screens.CreateRoomScreen
import com.example.ui.screens.DailyQuestionScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.JoinRoomScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.MemoryBookScreen
import com.example.ui.screens.OurStoryScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WelcomeHomeScreen
import com.example.ui.theme.BetweenUsTheme
import com.example.ui.theme.ElevatedPlumCard
import com.example.ui.theme.WarmRose
import com.example.ui.theme.WarmWhite
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

private object Routes {
    const val HOME = "home"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"
    const val CREATE_ROOM = "create_room"
    const val JOIN_ROOM = "join_room"
    const val ROOM_PATTERN = "room/{roomCode}"
    const val MEMORIES = "memories"
    const val OUR_STORY = "our_story"
    const val DAILY = "daily"

    fun room(code: String): String = "room/$code"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BetweenUsTheme {
                val currentUser by Firebase.auth.authStateFlow()
                    .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

                val user = currentUser
                if (user == null) {
                    AuthSplashScreen(
                        onAuthSuccess = {
                            // AuthStateListener automatically emits the signed-in user
                        }
                    )
                } else {
                    key(user.uid) {
                        AuthenticatedBetweenUsApp(
                            currentUserId = user.uid,
                            defaultDisplayName = user.displayName ?: "Partner"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedBetweenUsApp(
    currentUserId: String,
    defaultDisplayName: String
) {
    val context = LocalContext.current.applicationContext
    val repository = remember(currentUserId) { BetweenUsRepository(context) }
    val prefsManager = remember(currentUserId) { PreferencesManager(context) }
    val soundAndHaptics = remember(currentUserId) { SoundAndHaptics(context) }

    val mainViewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                MainViewModel(
                    repository = repository,
                    prefsManager = prefsManager,
                    soundAndHaptics = soundAndHaptics,
                    currentUserId = currentUserId,
                    defaultDisplayName = defaultDisplayName
                )
            }
        }
    )

    val userProfileState by mainViewModel.userProfile.collectAsStateWithLifecycle()
    val coupleSpace by mainViewModel.coupleSpace.collectAsStateWithLifecycle()
    val myRooms by mainViewModel.myRooms.collectAsStateWithLifecycle()
    val memories by mainViewModel.memories.collectAsStateWithLifecycle()
    val milestones by mainViewModel.milestones.collectAsStateWithLifecycle()
    val dailyQuestion by mainViewModel.dailyQuestion.collectAsStateWithLifecycle()
    val dailyAnswers by mainViewModel.dailyAnswers.collectAsStateWithLifecycle()
    val localPrefs by mainViewModel.localPrefs.collectAsStateWithLifecycle()
    val isBusy by mainViewModel.isBusy.collectAsStateWithLifecycle()
    val actionError by mainViewModel.actionError.collectAsStateWithLifecycle()
    val actionMessage by mainViewModel.actionMessage.collectAsStateWithLifecycle()

    val profile = (userProfileState as? UiState.Success)?.data
        ?: UserProfile(userId = currentUserId, displayName = defaultDisplayName)
    val animationsEnabled = localPrefs.animationsEnabled
    val coupleConnected = profile.coupleId.isNotBlank() && (coupleSpace?.partnerIds?.size ?: 0) >= 2

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            mainViewModel.clearFeedback()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.safeDrawingPadding()
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = ElevatedPlumCard,
                    contentColor = WarmWhite,
                    actionColor = WarmRose
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME
            ) {
                composable(Routes.HOME) {
                    WelcomeHomeScreen(
                        profile = profile,
                        coupleSpace = coupleSpace,
                        dailyQuestion = dailyQuestion,
                        dailyPrompt = mainViewModel.todayQuestionPrompt,
                        activeRooms = myRooms,
                        animationsEnabled = animationsEnabled,
                        onCreateRoomClick = {
                            mainViewModel.clearFeedback()
                            navController.navigate(Routes.CREATE_ROOM)
                        },
                        onJoinRoomClick = {
                            mainViewModel.clearFeedback()
                            navController.navigate(Routes.JOIN_ROOM)
                        },
                        onContinueRoomClick = { code ->
                            mainViewModel.clearFeedback()
                            navController.navigate(Routes.room(code))
                        },
                        onProfileClick = {
                            mainViewModel.clearFeedback()
                            navController.navigate(Routes.PROFILE)
                        },
                        onMemoryBookClick = {
                            mainViewModel.clearFeedback()
                            navController.navigate(Routes.MEMORIES)
                        },
                        onOurStoryClick = {
                            mainViewModel.clearFeedback()
                            navController.navigate(Routes.OUR_STORY)
                        },
                        onDailyQuestionClick = {
                            mainViewModel.clearFeedback()
                            navController.navigate(Routes.DAILY)
                        },
                        onSettingsClick = {
                            mainViewModel.clearFeedback()
                            navController.navigate(Routes.SETTINGS)
                        }
                    )
                }

                composable(Routes.PROFILE) {
                    ProfileScreen(
                        profile = profile,
                        isBusy = isBusy,
                        errorMessage = actionError,
                        onDismissError = mainViewModel::clearFeedback,
                        onSaveProfile = { name, avatarId, partnerNickname ->
                            mainViewModel.updateProfile(name, avatarId, partnerNickname) {
                                navController.popBackStack()
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        profile = profile,
                        soundEnabled = localPrefs.soundEnabled,
                        animationsEnabled = localPrefs.animationsEnabled,
                        silentMode = localPrefs.silentMode,
                        notificationsOptIn = profile.notificationsOptIn,
                        exportText = mainViewModel.buildExportText(),
                        onEditProfile = { navController.navigate(Routes.PROFILE) },
                        onPreferencesChange = mainViewModel::updatePreferences,
                        onDeleteMemories = mainViewModel::deleteAllMemories,
                        onDeleteAccountData = mainViewModel::deleteMyAccountData,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.CREATE_ROOM) {
                    CreateRoomScreen(
                        isBusy = isBusy,
                        errorMessage = actionError,
                        animationsEnabled = animationsEnabled,
                        onDismissError = mainViewModel::clearFeedback,
                        onCreateRoom = { mode, mood, totalRounds ->
                            mainViewModel.createRoom(mode, mood, totalRounds) { code ->
                                navController.navigate(Routes.room(code)) {
                                    popUpTo(Routes.HOME)
                                }
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.JOIN_ROOM) {
                    JoinRoomScreen(
                        isBusy = isBusy,
                        errorMessage = actionError,
                        animationsEnabled = animationsEnabled,
                        onDismissError = mainViewModel::clearFeedback,
                        onJoinRoom = { code ->
                            mainViewModel.joinRoom(code) { joinedCode ->
                                navController.navigate(Routes.room(joinedCode)) {
                                    popUpTo(Routes.HOME)
                                }
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.MEMORIES) {
                    MemoryBookScreen(
                        memories = memories,
                        coupleConnected = coupleConnected,
                        exportText = mainViewModel.buildExportText(),
                        animationsEnabled = animationsEnabled,
                        onToggleFavorite = mainViewModel::toggleMemoryFavorite,
                        onUpdateNote = mainViewModel::updateMemoryNote,
                        onRedactMyAnswer = mainViewModel::redactMyAnswerFromMemory,
                        onDeleteMemory = mainViewModel::deleteMemory,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.OUR_STORY) {
                    OurStoryScreen(
                        coupleSpace = coupleSpace,
                        milestones = milestones,
                        currentUserId = currentUserId,
                        coupleConnected = coupleConnected,
                        animationsEnabled = animationsEnabled,
                        errorMessage = actionError,
                        onDismissError = mainViewModel::clearFeedback,
                        onProposeReunion = mainViewModel::proposeReunion,
                        onConfirmReunion = mainViewModel::confirmReunionProposal,
                        onAddMilestone = mainViewModel::addMilestone,
                        onDeleteMilestone = mainViewModel::deleteMilestone,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.DAILY) {
                    DailyQuestionScreen(
                        dateId = mainViewModel.todayDateId,
                        promptText = mainViewModel.todayQuestionPrompt,
                        dailyQuestion = dailyQuestion,
                        dailyAnswers = dailyAnswers,
                        currentUserId = currentUserId,
                        coupleConnected = coupleConnected,
                        isBusy = isBusy,
                        errorMessage = actionError,
                        animationsEnabled = animationsEnabled,
                        onDismissError = mainViewModel::clearFeedback,
                        onSubmitDailyAnswer = mainViewModel::submitDailyAnswer,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Routes.ROOM_PATTERN,
                    arguments = listOf(navArgument("roomCode") { type = NavType.StringType })
                ) { backStackEntry ->
                    val roomCode = backStackEntry.arguments?.getString("roomCode").orEmpty()
                    val gameViewModel: GameViewModel = viewModel(
                        key = "${currentUserId}_$roomCode",
                        factory = viewModelFactory {
                            initializer {
                                GameViewModel(
                                    repository = repository,
                                    prefsManager = prefsManager,
                                    soundAndHaptics = soundAndHaptics,
                                    currentUserId = currentUserId,
                                    roomCode = roomCode
                                )
                            }
                        }
                    )

                    val lifecycleOwner = LocalLifecycleOwner.current
                    DisposableEffect(lifecycleOwner, roomCode) {
                        val observer = LifecycleEventObserver { _, event ->
                            when (event) {
                                Lifecycle.Event.ON_RESUME -> gameViewModel.updateConnectionStatus("CONNECTED")
                                Lifecycle.Event.ON_STOP -> gameViewModel.updateConnectionStatus("RECONNECTING")
                                else -> Unit
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose {
                            lifecycleOwner.lifecycle.removeObserver(observer)
                        }
                    }

                    val roomState by gameViewModel.roomState.collectAsStateWithLifecycle()
                    val hostPlayer by gameViewModel.hostPlayer.collectAsStateWithLifecycle()
                    val guestPlayer by gameViewModel.guestPlayer.collectAsStateWithLifecycle()
                    val currentRound by gameViewModel.currentRound.collectAsStateWithLifecycle()
                    val submissions by gameViewModel.submissions.collectAsStateWithLifecycle()
                    val isSubmitting by gameViewModel.isSubmitting.collectAsStateWithLifecycle()
                    val timerRemaining by gameViewModel.timerRemaining.collectAsStateWithLifecycle()
                    val timerRunning by gameViewModel.timerRunning.collectAsStateWithLifecycle()
                    val savedRoundIds by gameViewModel.savedRoundIds.collectAsStateWithLifecycle()
                    val gameError by gameViewModel.actionError.collectAsStateWithLifecycle()
                    val gameNotice by gameViewModel.actionNotice.collectAsStateWithLifecycle()

                    val room = (roomState as? UiState.Success)?.data
                    when (RoomStatus.fromRaw(room?.status)) {
                        RoomStatus.PLAYING, RoomStatus.PAUSED -> {
                            if (room != null) {
                                GameScreen(
                                    room = room,
                                    round = currentRound,
                                    hostPlayer = hostPlayer,
                                    guestPlayer = guestPlayer,
                                    submissions = submissions,
                                    currentUserId = currentUserId,
                                    isSubmitting = isSubmitting,
                                    timerRemaining = timerRemaining,
                                    timerRunning = timerRunning,
                                    savedRoundIds = savedRoundIds,
                                    errorMessage = gameError,
                                    noticeMessage = gameNotice,
                                    animationsEnabled = animationsEnabled,
                                    onDismissFeedback = gameViewModel::clearFeedback,
                                    onSubmitAnswer = gameViewModel::submitAnswer,
                                    onConfirmMindReader = gameViewModel::confirmMindReader,
                                    onStartTimer = gameViewModel::startChallengeTimer,
                                    onCompleteChallenge = gameViewModel::completeChallenge,
                                    onAwardAdventureBonus = gameViewModel::awardAdventureBonus,
                                    onSkipRound = gameViewModel::skipCurrentRound,
                                    onNextRound = gameViewModel::advanceToNextRound,
                                    onSaveMemory = { note -> gameViewModel.saveRoundToMemoryBook(personalNote = note) },
                                    onEndGameEarly = gameViewModel::endGameNow,
                                    onExitToHome = {
                                        navController.popBackStack(Routes.HOME, inclusive = false)
                                    }
                                )
                            }
                        }
                        RoomStatus.GAME_COMPLETED -> {
                            if (room != null) {
                                ResultsScreen(
                                    room = room,
                                    hostPlayer = hostPlayer,
                                    guestPlayer = guestPlayer,
                                    animationsEnabled = animationsEnabled,
                                    onPlayAgain = {
                                        mainViewModel.createRoom(
                                            mode = GameMode.fromRaw(room.selectedMode),
                                            mood = GameMood.fromRaw(room.mood),
                                            totalRounds = room.totalRounds.toInt()
                                        ) { newCode ->
                                            navController.navigate(Routes.room(newCode)) {
                                                popUpTo(Routes.HOME)
                                            }
                                        }
                                    },
                                    onViewMemories = { navController.navigate(Routes.MEMORIES) },
                                    onViewOurStory = { navController.navigate(Routes.OUR_STORY) },
                                    onReturnHome = {
                                        navController.popBackStack(Routes.HOME, inclusive = false)
                                    }
                                )
                            }
                        }
                        RoomStatus.LOBBY, RoomStatus.READY -> {
                            LobbyScreen(
                                roomState = roomState,
                                hostPlayer = hostPlayer,
                                guestPlayer = guestPlayer,
                                currentUserId = currentUserId,
                                isBusy = isSubmitting,
                                errorMessage = gameError,
                                animationsEnabled = animationsEnabled,
                                onDismissError = gameViewModel::clearFeedback,
                                onUpdateConfig = gameViewModel::updateLobbyConfig,
                                onToggleReady = gameViewModel::toggleReady,
                                onStartGame = gameViewModel::startGame,
                                onLeaveLobby = {
                                    navController.popBackStack(Routes.HOME, inclusive = false)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
