package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppNotification
import com.example.data.ChatMessage
import com.example.data.LeaderboardEntry
import com.example.data.MatchParticipant
import com.example.data.NotificationCategory
import com.example.data.PreparedAttachment
import com.example.data.RedeemCode
import com.example.data.Registration
import com.example.data.RoomCredential
import com.example.data.SohaibBattleRepository
import com.example.data.SupportChat
import com.example.data.Tournament
import com.example.data.TournamentCategory
import com.example.data.TournamentMode
import com.example.data.TournamentStatus
import com.example.data.TxMethod
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.data.extractFirestoreRootError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SohaibBattleViewModel(
  private val repository: SohaibBattleRepository,
  val currentUserId: String,
  val isAdmin: Boolean,
) : ViewModel() {

  private fun <T> Flow<T>.toUiStateFlow(tag: String, fallbackMsg: String): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val rootError = extractFirestoreRootError(error)
        if (rootError == null && error is CancellationException) throw error
        Log.w(TAG, "$tag stream failed", rootError ?: error)
        emit(UiState.Error(rootError?.localizedMessage ?: fallbackMsg))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val userProfile: StateFlow<UiState<UserProfile?>> =
    repository.observeUserProfile(currentUserId).toUiStateFlow("userProfile", "Failed to load profile.")

  // In-memory deleted IDs for immediate removal across all screens, filters, and search while Firestore propagates
  private val _deletedTournamentIds = MutableStateFlow<Set<String>>(emptySet())

  val tournaments: StateFlow<UiState<List<Tournament>>> =
    combine(
      repository.observeTournaments(currentUserId),
      _deletedTournamentIds,
    ) { list, deletedIds ->
      if (deletedIds.isEmpty()) list else list.filterNot { it.id in deletedIds }
    }.toUiStateFlow("tournaments", "Failed to load tournaments.")

  val myRegistrations: StateFlow<UiState<List<Registration>>> =
    repository.observeMyRegistrations(currentUserId).toUiStateFlow("registrations", "Failed to load matches.")

  val walletTransactions: StateFlow<UiState<List<WalletTransaction>>> =
    repository.observeWalletTransactions(currentUserId).toUiStateFlow("wallet", "Failed to load wallet ledger.")

  val leaderboard: StateFlow<UiState<List<LeaderboardEntry>>> =
    repository.observeLeaderboard(currentUserId).toUiStateFlow("leaderboard", "Failed to load rankings.")

  val notifications: StateFlow<UiState<List<AppNotification>>> =
    repository.observeNotifications(currentUserId).toUiStateFlow("notifications", "Failed to load alerts.")

  val pendingRequests: StateFlow<UiState<List<WalletTransaction>>> =
    if (isAdmin) {
      repository.observePendingWalletRequests(currentUserId).toUiStateFlow("pendingRequests", "Failed to load requests.")
    } else {
      MutableStateFlow<UiState<List<WalletTransaction>>>(UiState.Success(emptyList())).asStateFlow()
    }

  val redeemCodes: StateFlow<UiState<List<RedeemCode>>> =
    if (isAdmin) {
      repository.observeRedeemCodes(currentUserId).toUiStateFlow("redeemCodes", "Failed to load redeem codes.")
    } else {
      MutableStateFlow<UiState<List<RedeemCode>>>(UiState.Success(emptyList())).asStateFlow()
    }

  val allSupportChats: StateFlow<UiState<List<SupportChat>>> =
    if (isAdmin) {
      repository.observeAllSupportChats(currentUserId).toUiStateFlow("supportChats", "Failed to load user chats.")
    } else {
      MutableStateFlow<UiState<List<SupportChat>>>(UiState.Success(emptyList())).asStateFlow()
    }

  val mySupportChat: StateFlow<UiState<SupportChat?>> =
    repository.observeMySupportChat(currentUserId).toUiStateFlow("mySupportChat", "Failed to load support chat.")

  val unreadAdminChatsCount: StateFlow<Int> =
    allSupportChats.map { state ->
      (state as? UiState.Success)?.data?.count { it.unreadByAdmin } ?: 0
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = 0,
    )

  val unreadUserChatReply: StateFlow<Boolean> =
    mySupportChat.map { state ->
      (state as? UiState.Success)?.data?.unreadByUser == true
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = false,
    )

  // In-memory read tracking so zero local disk storage is used.
  private val _readNotificationIds = MutableStateFlow<Set<String>>(emptySet())
  val readNotificationIds: StateFlow<Set<String>> = _readNotificationIds.asStateFlow()

  val unreadNotificationsCount: StateFlow<Int> =
    combine(notifications, _readNotificationIds) { state, readIds ->
      val list = (state as? UiState.Success)?.data ?: return@combine 0
      list.count { it.id !in readIds }
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = 0,
    )

  private val _busy = MutableStateFlow(false)
  val busy: StateFlow<Boolean> = _busy.asStateFlow()

  private val _feedbackMessage = MutableStateFlow<String?>(null)
  val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

  private val _errorMessage = MutableStateFlow<String?>(null)
  val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

  init {
    viewModelScope.launch {
      repository.ensureUserProfile().onFailure { e ->
        _errorMessage.value = e.localizedMessage ?: "Unable to initialize player profile."
      }
    }
  }

  fun clearMessages() {
    _feedbackMessage.value = null
    _errorMessage.value = null
  }

  fun markNotificationRead(id: String) {
    _readNotificationIds.value = _readNotificationIds.value + id
  }

  fun markAllNotificationsRead() {
    val list = (notifications.value as? UiState.Success)?.data ?: return
    _readNotificationIds.value = _readNotificationIds.value + list.map { it.id }
  }

  fun observeRoomCredentials(tournamentId: String): Flow<UiState<RoomCredential?>> =
    repository.observeRoomCredentials(tournamentId, currentUserId)
      .map<RoomCredential?, UiState<RoomCredential?>> { UiState.Success(it) }
      .catch { error ->
        val rootError = extractFirestoreRootError(error)
        if (rootError == null && error is CancellationException) throw error
        emit(UiState.Error(rootError?.localizedMessage ?: "Room details not available yet."))
      }

  fun observeParticipants(tournamentId: String): Flow<UiState<List<Registration>>> =
    repository.observeTournamentParticipants(tournamentId, currentUserId)
      .map<List<Registration>, UiState<List<Registration>>> { UiState.Success(it) }
      .catch { error ->
        val rootError = extractFirestoreRootError(error)
        if (rootError == null && error is CancellationException) throw error
        emit(UiState.Error(rootError?.localizedMessage ?: "Failed to load participants."))
      }

  fun observeMatchParticipants(tournamentId: String): Flow<UiState<List<MatchParticipant>>> =
    repository.observeMatchParticipants(tournamentId, currentUserId)
      .map<List<MatchParticipant>, UiState<List<MatchParticipant>>> { UiState.Success(it) }
      .catch { error ->
        val rootError = extractFirestoreRootError(error)
        if (rootError == null && error is CancellationException) throw error
        emit(UiState.Error(rootError?.localizedMessage ?: "Failed to load joined players."))
      }

  fun observeChatMessages(chatUserId: String): Flow<UiState<List<ChatMessage>>> =
    repository.observeChatMessages(chatUserId, currentUserId)
      .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
      .catch { error ->
        val rootError = extractFirestoreRootError(error)
        if (rootError == null && error is CancellationException) throw error
        emit(UiState.Error(rootError?.localizedMessage ?: "Failed to load messages."))
      }

  suspend fun loadChatVideoBytes(chatUserId: String, messageId: String): Result<ByteArray> =
    repository.loadChatVideoBytes(chatUserId, messageId)

  fun sendChatMessage(
    chatUserId: String,
    isAdminSender: Boolean,
    text: String,
    attachment: PreparedAttachment? = null,
    onSuccess: () -> Unit = {},
  ) {
    runMutation(
      action = { repository.sendChatMessage(chatUserId, isAdminSender, text, attachment) },
      onOk = { onSuccess() },
    )
  }

  fun markChatReadByAdmin(chatUserId: String) {
    runMutation(
      action = { repository.markChatReadByAdmin(chatUserId) },
      onOk = {
        _feedbackMessage.value = "Marked read successfully and moved to All chats."
      },
    )
  }

  fun markChatReadByUser() {
    viewModelScope.launch {
      repository.markChatReadByUser(currentUserId)
    }
  }

  fun joinTournament(tournamentId: String, ffIgn: String, ffUid: String, onSuccess: () -> Unit) {
    runMutation(
      action = { repository.joinTournament(tournamentId, ffIgn, ffUid) },
      onOk = { slot ->
        _feedbackMessage.value = "Joined successfully! Your slot is #$slot."
        onSuccess()
      },
    )
  }

  fun updatePlayerProfile(displayName: String, ffIgn: String, ffUid: String, onSuccess: () -> Unit = {}) {
    runMutation(
      action = { repository.updatePlayerProfile(displayName, ffIgn, ffUid) },
      onOk = {
        _feedbackMessage.value = "Player profile saved to cloud."
        onSuccess()
      },
    )
  }

  fun redeemCode(code: String, onSuccess: () -> Unit) {
    runMutation(
      action = { repository.redeemCode(code) },
      onOk = { amount ->
        _feedbackMessage.value = "Code redeemed! Rs. $amount added to your wallet."
        onSuccess()
      },
    )
  }

  fun convertWinnings(amountPkr: Long, onSuccess: () -> Unit) {
    runMutation(
      action = { repository.convertWinningsToDeposit(amountPkr) },
      onOk = {
        _feedbackMessage.value = "Converted Rs. $amountPkr from winnings to deposit balance."
        onSuccess()
      },
    )
  }

  fun submitDeposit(
    amountPkr: Long,
    method: TxMethod,
    senderNumber: String,
    referenceId: String,
    accountTitle: String,
    onSuccess: () -> Unit,
  ) {
    runMutation(
      action = { repository.submitDepositRequest(amountPkr, method, senderNumber, referenceId, accountTitle) },
      onOk = {
        _feedbackMessage.value = "Deposit request submitted for organizer verification."
        onSuccess()
      },
    )
  }

  fun claimAdMobRewardCoin(onSuccess: () -> Unit = {}) {
    runMutation(
      action = { repository.submitAdMobRewardClaim(coins = 1L) },
      onOk = {
        _feedbackMessage.value = "Google AdMob reward logged: +1 Deposit Coin submitted to Wallet."
        onSuccess()
      },
    )
  }

  fun submitWithdraw(
    amountPkr: Long,
    currentBalancePkr: Long,
    method: TxMethod,
    accountNumber: String,
    accountTitle: String,
    onSuccess: () -> Unit,
  ) {
    runMutation(
      action = { repository.submitWithdrawRequest(amountPkr, currentBalancePkr, method, accountNumber, accountTitle) },
      onOk = {
        _feedbackMessage.value = "Withdrawal request submitted for payout."
        onSuccess()
      },
    )
  }

  // --- ADMIN ---

  fun createTournament(
    title: String,
    mode: TournamentMode,
    category: TournamentCategory,
    mapName: String,
    entryFeePkr: Long,
    prizePoolPkr: Long,
    perKillPkr: Long,
    maxSlots: Long,
    scheduledAtText: String,
    prizeBreakdownNote: String,
    rulesNote: String,
    onSuccess: () -> Unit,
  ) {
    runMutation(
      action = {
        repository.createTournament(
          title, mode, category, mapName, entryFeePkr, prizePoolPkr, perKillPkr, maxSlots, scheduledAtText, prizeBreakdownNote, rulesNote
        )
      },
      onOk = {
        _feedbackMessage.value = "Tournament published live."
        onSuccess()
      },
    )
  }

  fun updateTournament(
    tournamentId: String,
    title: String,
    mode: TournamentMode,
    category: TournamentCategory,
    mapName: String,
    entryFeePkr: Long,
    prizePoolPkr: Long,
    perKillPkr: Long,
    maxSlots: Long,
    scheduledAtText: String,
    prizeBreakdownNote: String,
    rulesNote: String,
    onSuccess: () -> Unit,
  ) {
    runMutation(
      action = {
        repository.updateTournament(
          tournamentId, title, mode, category, mapName, entryFeePkr, prizePoolPkr, perKillPkr, maxSlots, scheduledAtText, prizeBreakdownNote, rulesNote
        )
      },
      onOk = {
        _feedbackMessage.value = "Tournament updated."
        onSuccess()
      },
    )
  }

  fun deleteTournament(tournamentId: String, onSuccess: () -> Unit = {}) {
    if (_busy.value) return
    _busy.value = true
    _errorMessage.value = null
    _deletedTournamentIds.value = _deletedTournamentIds.value + tournamentId
    viewModelScope.launch {
      try {
        repository.deleteTournament(tournamentId)
          .onSuccess {
            _feedbackMessage.value = "Tournament permanently deleted."
            onSuccess()
          }
          .onFailure { err ->
            _deletedTournamentIds.value = _deletedTournamentIds.value - tournamentId
            _errorMessage.value = err.localizedMessage ?: "Failed to delete tournament."
          }
      } finally {
        _busy.value = false
      }
    }
  }

  fun seedStarterTournaments() {
    runMutation(
      action = { repository.seedStarterTournaments() },
      onOk = { count -> _feedbackMessage.value = "Published $count starter Free Fire tournaments." },
    )
  }

  fun postNotification(title: String, body: String, category: NotificationCategory, onSuccess: () -> Unit) {
    runMutation(
      action = { repository.postNotification(title, body, category) },
      onOk = {
        _feedbackMessage.value = "Announcement pushed to Notification Center."
        onSuccess()
      },
    )
  }

  fun createRedeemCode(code: String, amountPkr: Long, onSuccess: () -> Unit) {
    runMutation(
      action = { repository.createRedeemCode(code, amountPkr) },
      onOk = { created ->
        _feedbackMessage.value = "Created redeem code $created (Rs. $amountPkr)."
        onSuccess()
      },
    )
  }

  fun publishRoomCredentials(
    tournamentId: String,
    roomId: String,
    roomPassword: String,
    serverRegion: String,
    note: String,
    onSuccess: () -> Unit,
  ) {
    runMutation(
      action = { repository.publishRoomCredentials(tournamentId, roomId, roomPassword, serverRegion, note) },
      onOk = {
        _feedbackMessage.value = "Room ID & Password unlocked for registered players."
        onSuccess()
      },
    )
  }

  fun updateTournamentStatus(tournamentId: String, status: TournamentStatus, winnerName: String = "") {
    runMutation(
      action = { repository.updateTournamentStatus(tournamentId, status, winnerName) },
      onOk = { _feedbackMessage.value = "Tournament marked ${status.label}." },
    )
  }

  fun updateTournamentRegistrationOpen(tournamentId: String, open: Boolean) {
    runMutation(
      action = { repository.updateTournamentRegistrationOpen(tournamentId, open) },
      onOk = {
        _feedbackMessage.value = if (open) "Registration opened (JOIN NOW)." else "Registration closed."
      },
    )
  }

  fun processWalletRequest(tx: WalletTransaction, approve: Boolean, note: String = "") {
    runMutation(
      action = { repository.processWalletRequest(tx, approve, note) },
      onOk = {
        _feedbackMessage.value = if (approve) "Request approved & balance updated." else "Request rejected."
      },
    )
  }

  fun awardParticipant(
    registration: Registration,
    kills: Long,
    prizeWonPkr: Long,
    markWinner: Boolean,
    onSuccess: () -> Unit,
  ) {
    runMutation(
      action = { repository.awardPlayerMatchResult(registration, kills, prizeWonPkr, markWinner) },
      onOk = {
        _feedbackMessage.value = "Awarded ${registration.ffIgn} (${kills} kills, Rs. $prizeWonPkr)."
        onSuccess()
      },
    )
  }

  private fun <T> runMutation(action: suspend () -> Result<T>, onOk: (T) -> Unit) {
    if (_busy.value) return
    _busy.value = true
    _errorMessage.value = null
    viewModelScope.launch {
      try {
        action()
          .onSuccess(onOk)
          .onFailure { err -> _errorMessage.value = err.localizedMessage ?: "Operation failed." }
      } finally {
        _busy.value = false
      }
    }
  }

  private companion object {
    const val TAG = "SohaibBattleVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
