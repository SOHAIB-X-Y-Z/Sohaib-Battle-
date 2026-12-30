package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ChatMessage
import com.example.data.FREE_FIRE_MAPS
import com.example.data.NotificationCategory
import com.example.data.PreparedAttachment
import com.example.data.Registration
import com.example.data.SupportChat
import com.example.data.Tournament
import com.example.data.TournamentCategory
import com.example.data.TournamentMode
import com.example.data.TournamentStatus
import com.example.data.TxType
import com.example.data.UiState
import com.example.data.WalletTransaction
import com.example.data.formatPkr
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.PurpleActionButton
import com.example.ui.components.purpleFieldColors
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaBorderGlow
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaCardElevated
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.DeepVioletContainer
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.MagentaAccent
import com.example.ui.theme.NeonVioletBright
import com.example.ui.theme.PlasmaCrimson
import com.example.ui.theme.PlasmaCrimsonContainer
import com.example.ui.theme.PlasmaEmerald
import com.example.ui.theme.PlasmaEmeraldContainer
import com.example.ui.theme.PureBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.TrophyGoldContainer
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
  tournamentsState: UiState<List<Tournament>>,
  pendingRequestsState: UiState<List<WalletTransaction>>,
  supportChatsState: UiState<List<SupportChat>>,
  unreadChatsCount: Int,
  busy: Boolean,
  observeParticipants: (String) -> Flow<UiState<List<Registration>>>,
  observeChatMessages: (String) -> Flow<UiState<List<ChatMessage>>>,
  onLoadVideoBytes: suspend (chatUserId: String, messageId: String) -> Result<ByteArray>,
  onSendChatReply: (chatUserId: String, text: String, attachment: PreparedAttachment?, onDone: () -> Unit) -> Unit,
  onMarkChatRead: (chatUserId: String) -> Unit,
  onBack: () -> Unit,
  onCreateTournament: (
    title: String, mode: TournamentMode, category: TournamentCategory, map: String, entry: Long, prize: Long, perKill: Long, slots: Long, time: String, prizeBreakdown: String, rules: String, onDone: () -> Unit,
  ) -> Unit,
  onUpdateTournament: (
    tid: String, title: String, mode: TournamentMode, category: TournamentCategory, map: String, entry: Long, prize: Long, perKill: Long, slots: Long, time: String, prizeBreakdown: String, rules: String, onDone: () -> Unit,
  ) -> Unit,
  onDeleteTournament: (tid: String, onDone: () -> Unit) -> Unit,
  onSeedTournaments: () -> Unit,
  onPublishRoom: (tid: String, roomId: String, pw: String, region: String, note: String, onDone: () -> Unit) -> Unit,
  onUpdateStatus: (tid: String, status: TournamentStatus, winner: String) -> Unit,
  onToggleRegistration: (tid: String, open: Boolean) -> Unit,
  onProcessRequest: (tx: WalletTransaction, approve: Boolean, note: String) -> Unit,
  onAwardParticipant: (reg: Registration, kills: Long, prize: Long, winner: Boolean, onDone: () -> Unit) -> Unit,
  onPostNotification: (title: String, body: String, category: NotificationCategory, onDone: () -> Unit) -> Unit,
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  var showCreateSheet by remember { mutableStateOf(false) }
  var editTarget by remember { mutableStateOf<Tournament?>(null) }
  var deleteTarget by remember { mutableStateOf<Tournament?>(null) }
  var roomCredTarget by remember { mutableStateOf<Tournament?>(null) }
  var participantsTarget by remember { mutableStateOf<Tournament?>(null) }
  var awardTarget by remember { mutableStateOf<Registration?>(null) }
  var activeChatUserId by remember { mutableStateOf<String?>(null) }

  // Open full chat thread when admin taps a user chat box
  val currentChatsList = (supportChatsState as? UiState.Success)?.data.orEmpty()
  val activeChat = activeChatUserId?.let { id -> currentChatsList.firstOrNull { it.userId == id } }
  if (activeChat != null) {
    val msgFlow = remember(activeChat.userId) { observeChatMessages(activeChat.userId) }
    DirectAdminChatScreen(
      chatUserId = activeChat.userId,
      headerTitle = activeChat.displayName.ifBlank { "Player" },
      headerSubtitle = activeChat.email,
      isAdminViewer = true,
      unreadByAdmin = activeChat.unreadByAdmin,
      isBottomBarVisible = false,
      busy = busy,
      messagesFlow = msgFlow,
      onSendMessage = { text, att, onDone ->
        onSendChatReply(activeChat.userId, text, att, onDone)
      },
      onLoadVideoBytes = { messageId ->
        onLoadVideoBytes(activeChat.userId, messageId)
      },
      onConfirmReadByAdmin = {
        onMarkChatRead(activeChat.userId)
      },
      onBack = { activeChatUserId = null },
    )
    return
  }

  BackHandler(onBack = onBack)

  // Live KPI metrics derived from Firestore streams
  val allTournaments = (tournamentsState as? UiState.Success)?.data.orEmpty()
  val activeRoomsCount = remember(allTournaments) {
    allTournaments.count { it.statusEnum == TournamentStatus.LIVE || it.statusEnum == TournamentStatus.UPCOMING }
  }
  val liveRoomsCount = remember(allTournaments) {
    allTournaments.count { it.statusEnum == TournamentStatus.LIVE }
  }
  val pendingList = (pendingRequestsState as? UiState.Success)?.data.orEmpty()
  val pendingCount = pendingList.size
  val pendingWithdrawals = remember(pendingList) { pendingList.filter { it.typeEnum == TxType.WITHDRAW } }
  val pendingWithdrawPkr = remember(pendingWithdrawals) { pendingWithdrawals.sumOf { it.amountPkr } }

  Column(modifier = Modifier.fillMaxSize().background(PureBlack)) {
    // Sleek Command Center Header
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.verticalGradient(
            listOf(CosmicSurface, ArenaCard.copy(alpha = 0.72f), PureBlack),
          ),
        ),
    ) {
      Column {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 12.dp),
        ) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
            Icon(
              Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.cd_back),
              tint = TextPrimary,
            )
          }

          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .size(42.dp)
              .clip(RoundedCornerShape(13.dp))
              .background(
                Brush.linearGradient(listOf(TrophyGold.copy(alpha = 0.25f), DeepVioletContainer)),
              )
              .border(1.dp, TrophyGold.copy(alpha = 0.65f), RoundedCornerShape(13.dp)),
          ) {
            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(22.dp))
          }

          Spacer(Modifier.width(10.dp))

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "COMMAND CENTER",
              style = MaterialTheme.typography.headlineMedium,
              color = TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(7.dp)
                  .clip(CircleShape)
                  .background(PlasmaEmerald),
              )
              Spacer(Modifier.width(5.dp))
              Text(
                text = "Live Admin Operations",
                style = MaterialTheme.typography.labelSmall,
                color = PlasmaEmerald,
                maxLines = 1,
              )
            }
          }

          Button(
            onClick = { showCreateSheet = true },
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = TextPrimary),
            modifier = Modifier
              .height(48.dp)
              .padding(end = 6.dp)
              .shadow(10.dp, RoundedCornerShape(14.dp), ambientColor = ElectricPurple, spotColor = MagentaAccent)
              .clip(RoundedCornerShape(14.dp))
              .background(Brush.horizontalGradient(listOf(ElectricPurple, MagentaAccent)))
              .testTag("admin_create_tournament_button"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_create_tournament), modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("New Cup", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1)
          }
        }

        // Executive KPI Dashboard Grid (tappable quick jump!)
        Column(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            AdminKpiCard(
              title = "ACTIVE ROOMS",
              value = activeRoomsCount.toString(),
              subtitle = if (liveRoomsCount > 0) "$liveRoomsCount LIVE now" else "Ready to launch",
              icon = Icons.Rounded.EmojiEvents,
              accent = NeonVioletBright,
              accentBg = DeepVioletContainer,
              selected = selectedTab == 0,
              onClick = { selectedTab = 0 },
              modifier = Modifier.weight(1f),
            )
            AdminKpiCard(
              title = "UNREAD CHATS",
              value = unreadChatsCount.toString(),
              subtitle = "${currentChatsList.size} total users",
              icon = Icons.Rounded.Chat,
              accent = MagentaAccent,
              accentBg = DeepVioletContainer,
              selected = selectedTab == 2,
              onClick = { selectedTab = 2 },
              modifier = Modifier.weight(1f),
            )
          }
          val hasWithdrawals = pendingWithdrawals.isNotEmpty()
          AdminKpiCard(
            title = "WALLET REQUESTS",
            value = if (hasWithdrawals) "${pendingWithdrawals.size} New Withdrawal${if (pendingWithdrawals.size == 1) "" else "s"}" else "No withdrawal requests yet",
            subtitle = if (hasWithdrawals) {
              "New withdrawal requests received • ${formatPkr(pendingWithdrawPkr)}"
            } else if (pendingCount > 0) {
              "$pendingCount other pending wallet request${if (pendingCount == 1) "" else "s"}"
            } else {
              "All clear — live updates enabled"
            },
            icon = Icons.Rounded.AccountBalanceWallet,
            accent = if (hasWithdrawals) TrophyGold else PlasmaEmerald,
            accentBg = if (hasWithdrawals) TrophyGoldContainer else PlasmaEmeraldContainer,
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            modifier = Modifier.fillMaxWidth().testTag("admin_wallet_kpi_card"),
          )
        }

        Spacer(Modifier.height(10.dp))

        // Modern Segmented Navigation Bar
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
          AdminNavPill(
            label = "Rooms",
            icon = Icons.Rounded.EmojiEvents,
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
          )
          AdminNavPill(
            label = "Wallet",
            icon = Icons.Rounded.AccountBalanceWallet,
            badgeCount = pendingCount,
            selected = selectedTab == 1,
            tag = "admin_wallet_tab",
            onClick = { selectedTab = 1 },
          )
          AdminNavPill(
            label = "Chats",
            icon = Icons.Rounded.Chat,
            badgeCount = unreadChatsCount,
            selected = selectedTab == 2,
            tag = "admin_chats_tab",
            onClick = { selectedTab = 2 },
          )
          AdminNavPill(
            label = "Alerts",
            icon = Icons.Rounded.Campaign,
            selected = selectedTab == 3,
            onClick = { selectedTab = 3 },
          )
        }

        Spacer(Modifier.height(6.dp))
        HorizontalDivider(color = ArenaBorder.copy(alpha = 0.65f))
      }
    }

    // Active Section Body
    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      when (selectedTab) {
        0 -> AdminTournamentsTab(
          tournamentsState = tournamentsState,
          onSeedTournaments = onSeedTournaments,
          onSetRoom = { roomCredTarget = it },
          onViewPlayers = { participantsTarget = it },
          onEditTournament = { editTarget = it },
          onDeleteTournament = { deleteTarget = it },
          onUpdateStatus = onUpdateStatus,
          onToggleRegistration = onToggleRegistration,
        )
        1 -> AdminRequestsTab(
          pendingRequestsState = pendingRequestsState,
          busy = busy,
          onProcessRequest = onProcessRequest,
        )
        2 -> AdminChatsSection(
          chatsState = supportChatsState,
          busy = busy,
          onOpenChat = { chat -> activeChatUserId = chat.userId },
          onConfirmReadSuccessfully = onMarkChatRead,
        )
        3 -> AdminPostAlertTab(busy = busy, onPostNotification = onPostNotification)
      }
    }
  }

  // --- MODAL BOTTOM SHEETS & DIALOGS ---

  if (showCreateSheet) {
    TournamentEditorSheet(
      existingTournament = null,
      busy = busy,
      onDismiss = { if (!busy) showCreateSheet = false },
      onSubmit = { title, mode, cat, map, entry, prize, perKill, slots, time, prizeBreakdown, rules ->
        onCreateTournament(title, mode, cat, map, entry, prize, perKill, slots, time, prizeBreakdown, rules) {
          showCreateSheet = false
        }
      },
    )
  }

  editTarget?.let { target ->
    TournamentEditorSheet(
      existingTournament = target,
      busy = busy,
      onDismiss = { if (!busy) editTarget = null },
      onSubmit = { title, mode, cat, map, entry, prize, perKill, slots, time, prizeBreakdown, rules ->
        onUpdateTournament(target.id, title, mode, cat, map, entry, prize, perKill, slots, time, prizeBreakdown, rules) {
          editTarget = null
        }
      },
    )
  }

  deleteTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { if (!busy) deleteTarget = null },
      containerColor = CosmicSurface,
      icon = {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(PlasmaCrimsonContainer),
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteForever,
            contentDescription = null,
            tint = PlasmaCrimson,
            modifier = Modifier.size(26.dp),
          )
        }
      },
      title = {
        Text(
          text = "Delete Tournament?",
          style = MaterialTheme.typography.headlineMedium,
          color = TextPrimary,
        )
      },
      text = {
        Text(
          text = "\"${target.title}\" will be permanently deleted from Firebase and removed from all screens, filters, and search results. This action cannot be undone.",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
      },
      dismissButton = {
        OutlinedButton(
          onClick = { deleteTarget = null },
          enabled = !busy,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, ArenaBorder),
          modifier = Modifier
            .height(48.dp)
            .testTag("admin_delete_cancel_button"),
        ) {
          Text("Cancel", color = TextPrimary)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteTournament(target.id) {
              deleteTarget = null
            }
          },
          enabled = !busy,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = PlasmaCrimson,
            contentColor = Color.White,
          ),
          modifier = Modifier
            .height(48.dp)
            .testTag("admin_delete_confirm_button"),
        ) {
          Text("Delete Permanently", fontWeight = FontWeight.Bold)
        }
      },
    )
  }

  roomCredTarget?.let { tourn ->
    var roomId by remember(tourn.id) { mutableStateOf("") }
    var pw by remember(tourn.id) { mutableStateOf("") }
    var region by remember(tourn.id) { mutableStateOf("Pakistan") }
    var note by remember(tourn.id) { mutableStateOf("Join 10 minutes before match start.") }

    ModalBottomSheet(
      onDismissRequest = { if (!busy) roomCredTarget = null },
      sheetState = rememberModalBottomSheetState(true),
      containerColor = CosmicSurface,
    ) {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      ) {
        SheetHeaderRow(
          icon = Icons.Rounded.Key,
          title = "Publish Room Access",
          subtitle = tourn.title,
          accent = CyberBlue,
        )
        OutlinedTextField(value = roomId, onValueChange = { roomId = it }, label = { Text("Room ID") }, singleLine = true, colors = purpleFieldColors(), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = pw, onValueChange = { pw = it }, label = { Text("Room Password") }, singleLine = true, colors = purpleFieldColors(), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = region, onValueChange = { region = it }, label = { Text("Server Region") }, singleLine = true, colors = purpleFieldColors(), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Lobby Instructions") }, colors = purpleFieldColors(), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(4.dp))
        PurpleActionButton(
          text = "Unlock for Joined Players",
          onClick = { onPublishRoom(tourn.id, roomId, pw, region, note) { roomCredTarget = null } },
          loading = busy,
          enabled = roomId.isNotBlank(),
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }

  participantsTarget?.let { tourn ->
    val pFlow = remember(tourn.id) { observeParticipants(tourn.id) }
    val pState by pFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)

    ModalBottomSheet(
      onDismissRequest = { participantsTarget = null },
      sheetState = rememberModalBottomSheetState(true),
      containerColor = CosmicSurface,
    ) {
      Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      ) {
        SheetHeaderRow(
          icon = Icons.Rounded.Verified,
          title = "Registered Players",
          subtitle = "${tourn.title} • ${tourn.filledSlots}/${tourn.maxSlots} slots",
          accent = NeonVioletBright,
        )
        when (val s = pState) {
          is UiState.Loading -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = ElectricPurple)
          }
          is UiState.Error -> ErrorStateBanner(s.message)
          is UiState.Success -> {
            if (s.data.isEmpty()) {
              Text("No players joined this custom room yet.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            } else {
              LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().height(340.dp),
              ) {
                items(s.data, key = { it.id }) { reg ->
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ArenaCard,
                    border = BorderStroke(1.dp, ArenaBorder),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                      Column(Modifier.weight(1f)) {
                        Text(
                          text = "#${reg.slotNumber}  ${reg.ffIgn}",
                          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                          color = TextPrimary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                          text = "UID ${reg.ffUid} • ${reg.kills} kills • Won ${formatPkr(reg.prizeWonPkr)}",
                          style = MaterialTheme.typography.labelSmall,
                          color = CyberBlue,
                        )
                      }
                      Spacer(Modifier.width(8.dp))
                      OutlinedButton(
                        onClick = { awardTarget = reg },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.7f)),
                        modifier = Modifier.height(48.dp),
                      ) {
                        Text("Award", color = TrophyGold, fontWeight = FontWeight.Bold)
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
  }

  awardTarget?.let { reg ->
    var killsText by remember(reg.id) { mutableStateOf(reg.kills.toString()) }
    var prizeText by remember(reg.id) { mutableStateOf(reg.prizeWonPkr.toString()) }
    var markWinner by remember(reg.id) { mutableStateOf(false) }

    ModalBottomSheet(
      onDismissRequest = { if (!busy) awardTarget = null },
      sheetState = rememberModalBottomSheetState(true),
      containerColor = CosmicSurface,
    ) {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      ) {
        SheetHeaderRow(
          icon = Icons.Rounded.EmojiEvents,
          title = "Award ${reg.ffIgn}",
          subtitle = "Credit PKR & update public leaderboard",
          accent = TrophyGold,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedTextField(
            value = killsText,
            onValueChange = { killsText = it.filter(Char::isDigit).take(3) },
            label = { Text("Confirmed Kills") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = purpleFieldColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = prizeText,
            onValueChange = { prizeText = it.filter(Char::isDigit).take(7) },
            label = { Text("Prize (PKR)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = purpleFieldColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f),
          )
        }
        FilterChip(
          selected = markWinner,
          onClick = { markWinner = !markWinner },
          label = { Text("Mark as Tournament Winner (Booyah!)") },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = TrophyGoldContainer,
            selectedLabelColor = TrophyGold,
          ),
          modifier = Modifier.height(48.dp),
        )
        Spacer(Modifier.height(4.dp))
        Button(
          onClick = {
            onAwardParticipant(reg, killsText.toLongOrNull() ?: 0L, prizeText.toLongOrNull() ?: 0L, markWinner) {
              awardTarget = null
            }
          },
          enabled = !busy,
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = TrophyGold, contentColor = Color(0xFF1A1200)),
          modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
          Text("Credit PKR & Update Leaderboard", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun AdminKpiCard(
  title: String,
  value: String,
  subtitle: String,
  icon: ImageVector,
  accent: Color,
  accentBg: Color,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    color = if (selected) ArenaCardElevated else ArenaCard,
    border = BorderStroke(
      width = if (selected) 1.5.dp else 1.dp,
      color = if (selected) accent.copy(alpha = 0.85f) else ArenaBorder,
    ),
    modifier = modifier,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(38.dp)
          .clip(RoundedCornerShape(11.dp))
          .background(accentBg),
      ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
      }
      Spacer(Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.5.sp),
          color = TextMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = value,
          style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
          color = TextPrimary,
          maxLines = 1,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = accent,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun AdminNavPill(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  badgeCount: Int = 0,
  tag: String? = null,
  onClick: () -> Unit,
) {
  val mod = Modifier
    .height(48.dp)
    .clip(RoundedCornerShape(14.dp))
    .background(
      if (selected) {
        Brush.horizontalGradient(listOf(ElectricPurple, MagentaAccent))
      } else {
        Brush.horizontalGradient(listOf(ArenaCard, ArenaCard))
      },
    )
    .border(
      width = 1.dp,
      color = if (selected) NeonVioletBright.copy(alpha = 0.7f) else ArenaBorder,
      shape = RoundedCornerShape(14.dp),
    )
    .clickable(onClick = onClick)
    .let { if (tag != null) it.testTag(tag) else it }
    .padding(horizontal = 14.dp)

  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    modifier = mod,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = if (selected) TextPrimary else TextSecondary,
      modifier = Modifier.size(18.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge.copy(
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      ),
      color = if (selected) TextPrimary else TextSecondary,
      maxLines = 1,
    )
    if (badgeCount > 0) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(20.dp)
          .clip(CircleShape)
          .background(if (selected) PureBlack.copy(alpha = 0.45f) else MagentaAccent),
      ) {
        Text(
          text = if (badgeCount > 9) "9+" else badgeCount.toString(),
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
          color = TextPrimary,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun SheetHeaderRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  accent: Color,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .size(42.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(accent.copy(alpha = 0.16f)),
    ) {
      Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
    }
    Spacer(Modifier.width(10.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.headlineMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TournamentEditorSheet(
  existingTournament: Tournament?,
  busy: Boolean,
  onDismiss: () -> Unit,
  onSubmit: (
    String, TournamentMode, TournamentCategory, String, Long, Long, Long, Long, String, String, String,
  ) -> Unit,
) {
  val isEdit = existingTournament != null
  val minAllowedSlots = existingTournament?.filledSlots ?: 2L
  var title by remember(existingTournament?.id) { mutableStateOf(existingTournament?.title ?: "") }
  var mode by remember(existingTournament?.id) { mutableStateOf(existingTournament?.modeEnum ?: TournamentMode.SOLO) }
  var category by remember(existingTournament?.id) { mutableStateOf(existingTournament?.categoryEnum ?: TournamentCategory.PER_KILL) }
  var mapName by remember(existingTournament?.id) { mutableStateOf(existingTournament?.mapName?.ifBlank { FREE_FIRE_MAPS.first() } ?: FREE_FIRE_MAPS.first()) }
  var entryText by remember(existingTournament?.id) { mutableStateOf((existingTournament?.entryFeePkr ?: 100L).toString()) }
  var prizeText by remember(existingTournament?.id) { mutableStateOf((existingTournament?.prizePoolPkr ?: 4000L).toString()) }
  var perKillText by remember(existingTournament?.id) { mutableStateOf((existingTournament?.perKillPkr ?: 40L).toString()) }
  var slotsText by remember(existingTournament?.id) { mutableStateOf((existingTournament?.maxSlots ?: 48L).toString()) }
  var scheduleText by remember(existingTournament?.id) { mutableStateOf(existingTournament?.scheduledAtText ?: "Tonight 9:00 PM PKT") }
  var prizeBreakdown by remember(existingTournament?.id) {
    mutableStateOf(
      existingTournament?.prizeBreakdownNote ?: "1st Position: Rs. 2,000\n2nd Position: Rs. 1,200\n3rd Position: Rs. 800",
    )
  }
  var rules by remember(existingTournament?.id) {
    mutableStateOf(
      existingTournament?.rulesNote ?: "Mobile only — no emulators or triggers.\nNo teaming or hacking allowed.\nJoin custom room 10 mins early.",
    )
  }

  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(true), containerColor = CosmicSurface) {
    LazyColumn(
      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      item {
        SheetHeaderRow(
          icon = Icons.Rounded.EmojiEvents,
          title = if (isEdit) "Edit Tournament" else "Host New Tournament",
          subtitle = if (isEdit) "Update match details, prize lines & rules" else "Configure match settings & PKR pool",
          accent = NeonVioletBright,
        )
      }
      item {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it.take(80) },
          label = { Text("Tournament Title") },
          singleLine = true,
          colors = purpleFieldColors(),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("admin_tournament_title_input"),
        )
      }
      item {
        Text("Mode", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
          TournamentMode.entries.forEach { m ->
            AdminFilterPill(m.label, mode == m, ElectricPurple) { mode = m }
          }
        }
      }
      item {
        Text("Arena Category", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
          TournamentCategory.entries.forEach { c ->
            AdminFilterPill(c.shortLabel, category == c, MagentaAccent) { category = c }
          }
        }
      }
      item {
        Text("Map", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
          FREE_FIRE_MAPS.forEach { m ->
            AdminFilterPill(m, mapName == m, CyberBlue) { mapName = m }
          }
        }
      }
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = entryText, onValueChange = { entryText = it.filter(Char::isDigit).take(6) }, label = { Text("Entry PKR") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = purpleFieldColors(), shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
          OutlinedTextField(value = prizeText, onValueChange = { prizeText = it.filter(Char::isDigit).take(7) }, label = { Text("Total Prize PKR") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = purpleFieldColors(), shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
        }
      }
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = perKillText, onValueChange = { perKillText = it.filter(Char::isDigit).take(5) }, label = { Text("Per Kill PKR") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = purpleFieldColors(), shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
          OutlinedTextField(value = slotsText, onValueChange = { slotsText = it.filter(Char::isDigit).take(3) }, label = { Text("Max Slots") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = purpleFieldColors(), shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
        }
      }
      item {
        OutlinedTextField(value = scheduleText, onValueChange = { scheduleText = it.take(60) }, label = { Text("Schedule (PKT)") }, singleLine = true, colors = purpleFieldColors(), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
      }
      item {
        OutlinedTextField(
          value = prizeBreakdown,
          onValueChange = { prizeBreakdown = it.take(1000) },
          label = { Text("Prize Pool Distribution") },
          placeholder = { Text("1st Position: Rs. 2,000\n2nd Position: Rs. 1,000\nPer Kill: Rs. 40") },
          supportingText = { Text("Press Enter for a new tier line • ${prizeBreakdown.length}/1000", color = TextMuted) },
          singleLine = false,
          minLines = 3,
          maxLines = 8,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
          colors = purpleFieldColors(),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_tournament_prize_breakdown_input"),
        )
      }
      item {
        OutlinedTextField(
          value = rules,
          onValueChange = { rules = it.take(1500) },
          label = { Text("Match Rules") },
          placeholder = { Text("Rule 1\nRule 2\nRule 3") },
          supportingText = { Text("Press Enter for a new rule line • ${rules.length}/1500", color = TextMuted) },
          singleLine = false,
          minLines = 4,
          maxLines = 10,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
          colors = purpleFieldColors(),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_tournament_rules_input"),
        )
      }
      item {
        Spacer(Modifier.height(4.dp))
        val parsedSlots = (slotsText.toLongOrNull() ?: 48L).coerceIn(2L, 100L)
        PurpleActionButton(
          text = if (isEdit) "Save Changes" else "Publish Tournament Live",
          onClick = {
            onSubmit(
              title, mode, category, mapName,
              entryText.toLongOrNull() ?: 0L,
              prizeText.toLongOrNull() ?: 0L,
              perKillText.toLongOrNull() ?: 0L,
              parsedSlots.coerceAtLeast(minAllowedSlots.coerceIn(2L, 100L)),
              scheduleText, prizeBreakdown, rules,
            )
          },
          loading = busy,
          enabled = title.trim().length >= 3 && scheduleText.trim().length >= 2,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_tournament_save_button"),
        )
      }
    }
  }
}
