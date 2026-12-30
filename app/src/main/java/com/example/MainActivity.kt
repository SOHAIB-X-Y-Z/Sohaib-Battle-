package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.FirestoreProvider
import com.example.ads.AdMobRewardedManager
import com.example.data.SohaibBattleRepository
import com.example.data.TournamentCategory
import com.example.data.UiState
import com.example.data.isAdminUser
import com.example.ui.SohaibBattleViewModel
import com.example.ui.components.BattleTab
import com.example.ui.components.FloatingBattleBottomBar
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.ArenaScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DirectAdminChatScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MatchDetailsScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RankingScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.DeepVioletContainer
import com.example.ui.theme.NeonVioletBright
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SohaibBattleTheme
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private enum class OverlayScreen {
  NONE,
  ARENA,
  MATCH_DETAILS,
  NOTIFICATIONS,
  TRANSACTIONS,
  ADMIN,
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    AdMobRewardedManager.initializeIfConfigured(this)
    setContent {
      SohaibBattleTheme {
        SohaibBattleApp()
      }
    }
  }
}

@Composable
private fun SohaibBattleApp() {
  var showSplash by remember { mutableStateOf(true) }

  // Firebase Auth persists the signed-in session automatically on Android across restarts.
  val auth = remember { Firebase.auth }
  var currentUser by remember { mutableStateOf(auth.currentUser) }

  DisposableEffect(auth) {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
      currentUser = firebaseAuth.currentUser
    }
    auth.addAuthStateListener(listener)
    onDispose { auth.removeAuthStateListener(listener) }
  }

  if (showSplash) {
    SplashScreen(
      durationMillis = 3000L,
      onTimeout = { showSplash = false },
    )
    return
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(
      onAuthSuccess = { currentUser = auth.currentUser },
    )
  } else {
    val uid = user.uid
    val isAdmin = isAdminUser(user.email, user.isEmailVerified)
    key(uid) {
      AuthenticatedBattleShell(currentUserId = uid, isAdmin = isAdmin)
    }
  }
}

@Composable
private fun AuthenticatedBattleShell(
  currentUserId: String,
  isAdmin: Boolean,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val viewModel: SohaibBattleViewModel = viewModel(
    key = currentUserId,
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY]) {
          "APPLICATION_KEY missing from CreationExtras"
        }
        val dbId = app.getString(R.string.firestore_database_id)
        val db = FirestoreProvider.getDatabase(dbId)
        SohaibBattleViewModel(
          repository = SohaibBattleRepository(db),
          currentUserId = currentUserId,
          isAdmin = isAdmin,
        )
      }
    },
  )

  val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
  val tournamentsState by viewModel.tournaments.collectAsStateWithLifecycle()
  val registrationsState by viewModel.myRegistrations.collectAsStateWithLifecycle()
  val walletState by viewModel.walletTransactions.collectAsStateWithLifecycle()
  val leaderboardState by viewModel.leaderboard.collectAsStateWithLifecycle()
  val notificationsState by viewModel.notifications.collectAsStateWithLifecycle()
  val readNotificationIds by viewModel.readNotificationIds.collectAsStateWithLifecycle()
  val unreadNotificationsCount by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
  val pendingRequestsState by viewModel.pendingRequests.collectAsStateWithLifecycle()
  val allSupportChatsState by viewModel.allSupportChats.collectAsStateWithLifecycle()
  val unreadAdminChatsCount by viewModel.unreadAdminChatsCount.collectAsStateWithLifecycle()
  val unreadUserChatReply by viewModel.unreadUserChatReply.collectAsStateWithLifecycle()
  val busy by viewModel.busy.collectAsStateWithLifecycle()
  val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()
  val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()

  var currentTab by remember { mutableStateOf(BattleTab.HOME) }
  var arenaCategoryFilter by remember { mutableStateOf<TournamentCategory?>(null) }
  var selectedMatchId by remember { mutableStateOf<String?>(null) }
  var matchReturnOverlay by remember { mutableStateOf(OverlayScreen.NONE) }
  var overlayScreen by remember { mutableStateOf(OverlayScreen.NONE) }

  val chatNavBadgeCount = if (unreadUserChatReply) 1 else 0

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(feedback, errorMsg) {
    val msg = errorMsg ?: feedback
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearMessages()
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 840.dp
    val showBottomNav = !useNavRail && overlayScreen == OverlayScreen.NONE

    Scaffold(
      containerColor = PureBlack,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = {
        SnackbarHost(
          hostState = snackbarHostState,
          modifier = if (showBottomNav) Modifier.padding(bottom = 84.dp) else Modifier,
        )
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        Row(modifier = Modifier.fillMaxSize()) {
          if (useNavRail && overlayScreen == OverlayScreen.NONE) {
            NavigationRail(containerColor = CosmicSurface) {
              BattleTab.entries.forEach { tab ->
                val selected = currentTab == tab
                NavigationRailItem(
                  selected = selected,
                  onClick = { currentTab = tab },
                  icon = {
                    Icon(
                      imageVector = tab.icon,
                      contentDescription = stringResource(tab.labelRes),
                    )
                  },
                  label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                  colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = NeonVioletBright,
                    selectedTextColor = NeonVioletBright,
                    indicatorColor = DeepVioletContainer,
                  ),
                  modifier = Modifier.testTag("${tab.tag}_rail"),
                )
              }
            }
          }

          Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
              .fillMaxSize()
              .weight(1f),
          ) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            ) {
              when (overlayScreen) {
                OverlayScreen.ADMIN -> if (isAdmin) {
                  AdminScreen(
                    tournamentsState = tournamentsState,
                    pendingRequestsState = pendingRequestsState,
                    supportChatsState = allSupportChatsState,
                    unreadChatsCount = unreadAdminChatsCount,
                    busy = busy,
                    observeParticipants = viewModel::observeParticipants,
                    observeChatMessages = viewModel::observeChatMessages,
                    onLoadVideoBytes = viewModel::loadChatVideoBytes,
                    onSendChatReply = { chatUserId, text, att, onDone ->
                      viewModel.sendChatMessage(chatUserId, isAdminSender = true, text = text, attachment = att, onSuccess = onDone)
                    },
                    onMarkChatRead = viewModel::markChatReadByAdmin,
                    onBack = { overlayScreen = OverlayScreen.NONE },
                    onCreateTournament = viewModel::createTournament,
                    onUpdateTournament = viewModel::updateTournament,
                    onDeleteTournament = viewModel::deleteTournament,
                    onSeedTournaments = viewModel::seedStarterTournaments,
                    onPublishRoom = viewModel::publishRoomCredentials,
                    onUpdateStatus = viewModel::updateTournamentStatus,
                    onToggleRegistration = viewModel::updateTournamentRegistrationOpen,
                    onProcessRequest = viewModel::processWalletRequest,
                    onAwardParticipant = viewModel::awardParticipant,
                    onPostNotification = viewModel::postNotification,
                  )
                }

                OverlayScreen.ARENA -> ArenaScreen(
                  profileState = profileState,
                  tournamentsState = tournamentsState,
                  registrationsState = registrationsState,
                  selectedCategory = arenaCategoryFilter,
                  isAdmin = isAdmin,
                  busy = busy,
                  observeRoomCredentials = viewModel::observeRoomCredentials,
                  onOpenMatchDetails = { match ->
                    selectedMatchId = match.id
                    matchReturnOverlay = OverlayScreen.ARENA
                    overlayScreen = OverlayScreen.MATCH_DETAILS
                  },
                  onOpenWallet = {
                    overlayScreen = OverlayScreen.NONE
                    currentTab = BattleTab.WALLET
                  },
                  onOpenAdmin = { if (isAdmin) overlayScreen = OverlayScreen.ADMIN },
                  onJoinTournament = viewModel::joinTournament,
                  onSeedTournaments = viewModel::seedStarterTournaments,
                  onBack = { overlayScreen = OverlayScreen.NONE },
                )

                OverlayScreen.MATCH_DETAILS -> {
                  val liveMatch = (tournamentsState as? UiState.Success)?.data?.firstOrNull { it.id == selectedMatchId }
                  if (liveMatch == null) {
                    overlayScreen = matchReturnOverlay
                  } else {
                    val profile = (profileState as? UiState.Success)?.data
                    val isJoined = (registrationsState as? UiState.Success)?.data?.any { it.tournamentId == liveMatch.id } == true
                    val participantsFlow = remember(liveMatch.id) { viewModel.observeMatchParticipants(liveMatch.id) }
                    MatchDetailsScreen(
                      tournament = liveMatch,
                      profile = profile,
                      isJoined = isJoined,
                      busy = busy,
                      participantsFlow = participantsFlow,
                      observeRoomCredentials = viewModel::observeRoomCredentials,
                      onOpenWallet = {
                        overlayScreen = OverlayScreen.NONE
                        currentTab = BattleTab.WALLET
                      },
                      onJoinTournament = viewModel::joinTournament,
                      onBack = { overlayScreen = matchReturnOverlay },
                    )
                  }
                }

                OverlayScreen.NOTIFICATIONS -> NotificationsScreen(
                  notificationsState = notificationsState,
                  readIds = readNotificationIds,
                  onMarkRead = viewModel::markNotificationRead,
                  onMarkAllRead = viewModel::markAllNotificationsRead,
                  onBack = { overlayScreen = OverlayScreen.NONE },
                )

                OverlayScreen.TRANSACTIONS -> TransactionsScreen(
                  transactionsState = walletState,
                  onBack = { overlayScreen = OverlayScreen.NONE },
                )

                OverlayScreen.NONE -> when (currentTab) {
                  BattleTab.HOME -> HomeScreen(
                    profileState = profileState,
                    tournamentsState = tournamentsState,
                    registrationsState = registrationsState,
                    unreadNotificationsCount = unreadNotificationsCount,
                    busy = busy,
                    observeRoomCredentials = viewModel::observeRoomCredentials,
                    onOpenWallet = { currentTab = BattleTab.WALLET },
                    onOpenNotifications = { overlayScreen = OverlayScreen.NOTIFICATIONS },
                    onOpenArenaCategory = { cat ->
                      arenaCategoryFilter = cat
                      overlayScreen = OverlayScreen.ARENA
                    },
                    onOpenMatchDetails = { match ->
                      selectedMatchId = match.id
                      matchReturnOverlay = OverlayScreen.NONE
                      overlayScreen = OverlayScreen.MATCH_DETAILS
                    },
                    onJoinTournament = viewModel::joinTournament,
                  )

                  BattleTab.RANKING -> RankingScreen(
                    leaderboardState = leaderboardState,
                    currentUserId = currentUserId,
                  )

                  BattleTab.CHAT -> {
                    // Player/viewer Chat tab always displays ONLY direct chat with Admin.
                    // All chat inbox management (All/Unread/Read Successfully/Search) lives exclusively in Admin Panel.
                    val myChatMessagesFlow = remember(currentUserId) { viewModel.observeChatMessages(currentUserId) }
                    DirectAdminChatScreen(
                      chatUserId = currentUserId,
                      headerTitle = "Direct Admin Chat",
                      headerSubtitle = "Sohaib Battle • Text, Photo, File & Video",
                      isAdminViewer = false,
                      isBottomBarVisible = showBottomNav,
                      busy = busy,
                      messagesFlow = myChatMessagesFlow,
                      onSendMessage = { text, att, onDone ->
                        viewModel.sendChatMessage(currentUserId, isAdminSender = false, text = text, attachment = att, onSuccess = onDone)
                      },
                      onLoadVideoBytes = { messageId -> viewModel.loadChatVideoBytes(currentUserId, messageId) },
                      onMarkReadByUser = viewModel::markChatReadByUser,
                    )
                  }

                  BattleTab.WALLET -> WalletScreen(
                    profileState = profileState,
                    transactionsState = walletState,
                    busy = busy,
                    onOpenHistory = { overlayScreen = OverlayScreen.TRANSACTIONS },
                    onAdMobRewardEarned = { viewModel.claimAdMobRewardCoin() },
                    onSubmitWithdraw = viewModel::submitWithdraw,
                    onConvertWinnings = viewModel::convertWinnings,
                  )

                  BattleTab.PROFILE -> ProfileScreen(
                    profileState = profileState,
                    isAdmin = isAdmin,
                    pendingRequestsCount = (pendingRequestsState as? UiState.Success)?.data?.size ?: 0,
                    unreadNotificationsCount = unreadNotificationsCount,
                    busy = busy,
                    onSaveProfile = { name, ign, ffUid -> viewModel.updatePlayerProfile(name, ign, ffUid) },
                    onOpenNotifications = { overlayScreen = OverlayScreen.NOTIFICATIONS },
                    onOpenHistory = { overlayScreen = OverlayScreen.TRANSACTIONS },
                    onOpenAdmin = { if (isAdmin) overlayScreen = OverlayScreen.ADMIN },
                    onSignOut = {
                      signOut(credentialManager = credentialManager, scope = scope)
                    },
                  )
                }
              }
            }
          }
        }

        if (showBottomNav) {
          FloatingBattleBottomBar(
            currentTab = currentTab,
            onSelectTab = { currentTab = it },
            chatBadgeCount = chatNavBadgeCount,
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .navigationBarsPadding(),
          )
        }
      }
    }
  }
}
