package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.MatchStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.configureAppCheck
import com.example.data.signOut
import com.example.ui.CourtPulseViewModel
import com.example.ui.components.ErrorBannerCard
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.AuthWelcomeScreen
import com.example.ui.screens.BookClubScreen
import com.example.ui.screens.ClubAdminDashboardScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MatchDetailModalSheet
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.OnboardingAndSkillQuizScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.AthleticMist
import com.example.ui.theme.CourtPulseTheme
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeepCourtNavy
import com.example.ui.theme.NeonCourtLime
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private enum class CourtPulseTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    BOOK("book", "Book", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    MATCHES("matches", "Matches", Icons.Filled.Groups, Icons.Outlined.Groups),
    AI_COACH("ai_coach", "AI Coach", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    PROFILE("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1 (MANDATORY): Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        // STEP 2: Enable Edge-to-Edge with dark status bar icons styling over Deep Navy headers
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            CourtPulseTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = AthleticMist
                ) {
                    CourtPulseAuthGate()
                }
            }
        }
    }
}

@Composable
private fun CourtPulseAuthGate() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthWelcomeScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            AuthenticatedCourtPulseShell(currentUserId = uid)
        }
    }
}

@Composable
private fun AuthenticatedCourtPulseShell(currentUserId: String) {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: CourtPulseViewModel = viewModel(
        key = currentUserId,
        factory = CourtPulseViewModel.Factory(application, currentUserId)
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val historyState by viewModel.matchHistoryState.collectAsStateWithLifecycle()
    val clubsState by viewModel.clubsState.collectAsStateWithLifecycle()
    val openMatchesState by viewModel.openMatchesState.collectAsStateWithLifecycle()
    val myMatchesState by viewModel.myMatchesState.collectAsStateWithLifecycle()
    val allKnownMatches by viewModel.allKnownMatches.collectAsStateWithLifecycle()
    val bookingFilters by viewModel.bookingFilters.collectAsStateWithLifecycle()
    val matchFilters by viewModel.matchFilters.collectAsStateWithLifecycle()
    val skillQuizState by viewModel.skillQuizState.collectAsStateWithLifecycle()
    val matchmakerState by viewModel.matchmakerState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val chatBusy by viewModel.chatBusy.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val actionBusy by viewModel.actionBusy.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val postMatchResult by viewModel.postMatchRatingResult.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showRetakeQuiz by remember { mutableStateOf(false) }
    var activeMatchDetailId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DeepCourtNavy),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = NeonCourtLime)
                    Text(
                        text = "Loading CourtPulse...",
                        style = MaterialTheme.typography.titleMedium,
                        color = CrispWhite,
                        modifier = Modifier.padding(top = 14.dp)
                    )
                }
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AthleticMist)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                ErrorBannerCard(message = pState.message)
            }
        }
        is UiState.Success -> {
            val profile: UserProfile = pState.data ?: UserProfile(
                id = currentUserId,
                userId = currentUserId,
                displayName = Firebase.auth.currentUser?.displayName ?: "Court Player"
            )

            // 1. First-Time Onboarding + AI Skill Estimator Quiz right after sign-in
            if (!profile.onboardingCompleted) {
                OnboardingAndSkillQuizScreen(
                    initialProfile = profile,
                    quizOnlyMode = false,
                    skillQuizState = skillQuizState,
                    isSaving = actionBusy,
                    onEvaluateQuiz = viewModel::evaluateSkillQuiz,
                    onCompleteOnboarding = viewModel::completeOnboarding,
                    onApplyRetake = {},
                    onDismissQuizOnly = {}
                )
                return
            }

            // 2. Retake AI Skill Estimator Quiz overlay (from Profile or AI Coach)
            if (showRetakeQuiz) {
                BackHandler {
                    viewModel.resetSkillQuizState()
                    showRetakeQuiz = false
                }
                OnboardingAndSkillQuizScreen(
                    initialProfile = profile,
                    quizOnlyMode = true,
                    skillQuizState = skillQuizState,
                    isSaving = actionBusy,
                    onEvaluateQuiz = viewModel::evaluateSkillQuiz,
                    onCompleteOnboarding = { _, _, _, _, _ -> },
                    onApplyRetake = { est ->
                        viewModel.applyRetakenSkillEstimate(est)
                        showRetakeQuiz = false
                    },
                    onDismissQuizOnly = {
                        viewModel.resetSkillQuizState()
                        showRetakeQuiz = false
                    }
                )
                return
            }

            // 3. Club Admin Dashboard Mode (toggled from Profile role switcher)
            if (profile.clubManagerMode) {
                val clubs = (clubsState as? UiState.Success)?.data.orEmpty()
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    containerColor = AthleticMist,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { paddingValues ->
                    Box(modifier = Modifier.padding(paddingValues)) {
                        ClubAdminDashboardScreen(
                            currentUserId = currentUserId,
                            clubs = clubs,
                            allMatches = allKnownMatches,
                            upcomingDates = viewModel.upcomingDates,
                            onExitAdminMode = { viewModel.setClubManagerMode(false) },
                            onAddCourt = viewModel::addCourt,
                            onUpdateCourtRate = viewModel::updateCourtHourlyRate,
                            onToggleBlockSlot = viewModel::toggleBlockedSlot,
                            onCreateClub = viewModel::createNewClub
                        )
                    }
                }
                return
            }

            // 4. Primary 5-Tab Player Shell (Home, Book, Matches, AI Coach, Profile)
            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route ?: CourtPulseTab.HOME.route

            fun navigateToTab(tab: CourtPulseTab) {
                navController.navigate(tab.route) {
                    popUpTo(CourtPulseTab.HOME.route) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            Scaffold(
                containerColor = AthleticMist,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    NavigationBar(
                        containerColor = DeepCourtNavy,
                        contentColor = CrispWhite,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        CourtPulseTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = DeepCourtNavy,
                                    selectedTextColor = NeonCourtLime,
                                    indicatorColor = NeonCourtLime,
                                    unselectedIconColor = CrispWhite.copy(alpha = 0.65f),
                                    unselectedTextColor = CrispWhite.copy(alpha = 0.65f)
                                )
                            )
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = CourtPulseTab.HOME.route,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding())
                ) {
                    composable(CourtPulseTab.HOME.route) {
                        HomeScreen(
                            profile = profile,
                            clubsState = clubsState,
                            openMatchesState = openMatchesState,
                            myMatchesState = myMatchesState,
                            matchmakerState = matchmakerState,
                            onNavigateToBook = { sport ->
                                if (sport != null) viewModel.setBookingSportFilter(sport)
                                navigateToTab(CourtPulseTab.BOOK)
                            },
                            onNavigateToMatches = { navigateToTab(CourtPulseTab.MATCHES) },
                            onNavigateToAiCoach = { navigateToTab(CourtPulseTab.AI_COACH) },
                            onLaunchSkillQuiz = {
                                viewModel.resetSkillQuizState()
                                showRetakeQuiz = true
                            },
                            onRunAiMatchmaker = viewModel::runAiMatchmaker,
                            onOpenMatchDetail = { m -> activeMatchDetailId = m.id },
                            onJoinMatch = viewModel::joinOpenMatch
                        )
                    }

                    composable(CourtPulseTab.BOOK.route) {
                        BookClubScreen(
                            profile = profile,
                            clubsState = clubsState,
                            allMatches = allKnownMatches,
                            upcomingDates = viewModel.upcomingDates,
                            filters = bookingFilters,
                            isBookingBusy = actionBusy,
                            availableHoursProvider = viewModel::availableHoursForCourt,
                            onSportChange = viewModel::setBookingSportFilter,
                            onDateChange = viewModel::setBookingDateFilter,
                            onTimeWindowChange = viewModel::setBookingTimeWindow,
                            onMaxPriceChange = viewModel::setBookingMaxPrice,
                            onConfirmBooking = { club, court, dateKey, hour, duration, type, minS, maxS, payNow, onBooked ->
                                viewModel.bookCourt(
                                    club = club,
                                    court = court,
                                    dateKey = dateKey,
                                    startHour = hour,
                                    durationMinutes = duration,
                                    matchType = type,
                                    minSkill = minS,
                                    maxSkill = maxS,
                                    payHostShareNow = payNow
                                ) { matchId ->
                                    onBooked(matchId)
                                    activeMatchDetailId = matchId
                                }
                            }
                        )
                    }

                    composable(CourtPulseTab.MATCHES.route) {
                        MatchesScreen(
                            profile = profile,
                            openMatchesState = openMatchesState,
                            myMatchesState = myMatchesState,
                            filters = matchFilters,
                            onSportFilterChange = viewModel::setMatchSportFilter,
                            onToggleOnlyMyLevel = viewModel::toggleMatchOnlyMyLevel,
                            onCreateMatchClick = { navigateToTab(CourtPulseTab.BOOK) },
                            onOpenMatchDetail = { m -> activeMatchDetailId = m.id },
                            onJoinMatch = viewModel::joinOpenMatch
                        )
                    }

                    composable(CourtPulseTab.AI_COACH.route) {
                        val liveClubs = (clubsState as? UiState.Success)?.data.orEmpty()
                        val liveOpenMatches = ((openMatchesState as? UiState.Success)?.data.orEmpty())
                            .filter { it.statusEnum == MatchStatus.UPCOMING }
                        AiCoachScreen(
                            profile = profile,
                            clubs = liveClubs,
                            openMatches = liveOpenMatches,
                            chatMessages = chatMessages,
                            chatBusy = chatBusy,
                            chatError = chatError,
                            matchmakerState = matchmakerState,
                            onSendChat = viewModel::sendChatMessage,
                            onRunMatchmaker = viewModel::runAiMatchmaker,
                            onLaunchSkillQuiz = {
                                viewModel.resetSkillQuizState()
                                showRetakeQuiz = true
                            },
                            onOpenMatchDetail = { m -> activeMatchDetailId = m.id },
                            onJoinMatch = viewModel::joinOpenMatch,
                            onJumpToBookClub = { navigateToTab(CourtPulseTab.BOOK) }
                        )
                    }

                    composable(CourtPulseTab.PROFILE.route) {
                        ProfileScreen(
                            profile = profile,
                            historyState = historyState,
                            onRetakeSkillQuiz = {
                                viewModel.resetSkillQuizState()
                                showRetakeQuiz = true
                            },
                            onUpdatePreferences = viewModel::updateProfilePreferences,
                            onSwitchToClubAdmin = { viewModel.setClubManagerMode(true) },
                            onSignOut = {
                                signOut(credentialManager = credentialManager, scope = scope)
                            }
                        )
                    }
                }
            }

            // Shared Match Detail & Split Payments Modal Sheet
            val selectedMatch = activeMatchDetailId?.let { id ->
                allKnownMatches.firstOrNull { it.id == id }
            }
            if (selectedMatch != null) {
                MatchDetailModalSheet(
                    match = selectedMatch,
                    profile = profile,
                    isBusy = actionBusy,
                    postMatchResult = postMatchResult,
                    onDismiss = {
                        activeMatchDetailId = null
                        viewModel.clearPostMatchResult()
                    },
                    onJoinMatch = viewModel::joinOpenMatch,
                    onLeaveMatch = { m ->
                        viewModel.leaveMatch(m)
                        activeMatchDetailId = null
                    },
                    onPayPlayerShare = viewModel::payShareForPlayer,
                    onCancelMatch = { m ->
                        viewModel.cancelMatch(m)
                        activeMatchDetailId = null
                    },
                    onLogMatchResult = viewModel::logMatchResultWithAiRating,
                    onLogMatchResultManual = viewModel::logMatchResultManual,
                    onClearPostMatchResult = viewModel::clearPostMatchResult
                )
            }
        }
    }
}
