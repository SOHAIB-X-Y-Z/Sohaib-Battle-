package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.NotificationCategory
import com.example.data.Tournament
import com.example.data.TournamentStatus
import com.example.data.TxType
import com.example.data.UiState
import com.example.data.WalletTransaction
import com.example.data.formatPkr
import com.example.data.formatTimestamp
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.PurpleActionButton
import com.example.ui.components.StatusPill
import com.example.ui.components.TournamentStatusPill
import com.example.ui.components.purpleFieldColors
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaBorderGlow
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaCardElevated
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
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.ClosedBorder
import com.example.ui.theme.ClosedSlate
import com.example.ui.theme.ClosedText
import com.example.ui.theme.HotCrimson
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCardInner
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.TrophyGoldContainer

@Composable
internal fun AdminFilterPill(
  label: String,
  selected: Boolean,
  accent: Color = ElectricPurple,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color = if (selected) accent.copy(alpha = 0.22f) else ArenaCard,
    border = BorderStroke(
      width = if (selected) 1.4.dp else 1.dp,
      color = if (selected) accent else ArenaBorder,
    ),
    modifier = modifier
      .minimumInteractiveComponentSize()
      .height(38.dp),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(horizontal = 14.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        ),
        color = if (selected) TextPrimary else TextSecondary,
        maxLines = 1,
      )
    }
  }
}

@Composable
internal fun AdminTournamentsTab(
  tournamentsState: UiState<List<Tournament>>,
  onSeedTournaments: () -> Unit,
  onSetRoom: (Tournament) -> Unit,
  onViewPlayers: (Tournament) -> Unit,
  onEditTournament: (Tournament) -> Unit,
  onDeleteTournament: (Tournament) -> Unit,
  onUpdateStatus: (String, TournamentStatus, String) -> Unit,
  onToggleRegistration: (String, Boolean) -> Unit,
) {
  var statusFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Live, 2=Open, 3=Ended

  when (tournamentsState) {
    is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      CircularProgressIndicator(color = ElectricPurple)
    }
    is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateBanner(tournamentsState.message) }
    is UiState.Success -> {
      val all = tournamentsState.data
      if (all.isEmpty()) {
        Box(Modifier.padding(16.dp)) {
          EmptyStateCard(
            icon = Icons.Rounded.EmojiEvents,
            title = "No Tournaments Hosted",
            subtitle = "Create a custom Free Fire match or seed 4 starter PKR cups to launch the arena.",
            actionLabel = "Seed Starter Cups",
            onAction = onSeedTournaments,
          )
        }
      } else {
        val liveCount = remember(all) { all.count { it.statusEnum == TournamentStatus.LIVE } }
        val openCount = remember(all) { all.count { it.statusEnum == TournamentStatus.UPCOMING } }
        val endedCount = remember(all) {
          all.count { it.statusEnum == TournamentStatus.COMPLETED || it.statusEnum == TournamentStatus.CANCELLED }
        }
        val filtered = remember(all, statusFilter) {
          when (statusFilter) {
            1 -> all.filter { it.statusEnum == TournamentStatus.LIVE }
            2 -> all.filter { it.statusEnum == TournamentStatus.UPCOMING }
            3 -> all.filter { it.statusEnum == TournamentStatus.COMPLETED || it.statusEnum == TournamentStatus.CANCELLED }
            else -> all
          }
        }

        Column(modifier = Modifier.fillMaxSize()) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(horizontal = 16.dp, vertical = 10.dp),
          ) {
            AdminFilterPill("All (${all.size})", statusFilter == 0, NeonVioletBright) { statusFilter = 0 }
            AdminFilterPill("Live ($liveCount)", statusFilter == 1, PlasmaCrimson) { statusFilter = 1 }
            AdminFilterPill("Open ($openCount)", statusFilter == 2, PlasmaEmerald) { statusFilter = 2 }
            AdminFilterPill("Ended ($endedCount)", statusFilter == 3, TrophyGold) { statusFilter = 3 }
          }

          if (filtered.isEmpty()) {
            Box(Modifier.padding(16.dp)) {
              EmptyStateCard(
                icon = Icons.Rounded.EmojiEvents,
                title = "No Matches In This Filter",
                subtitle = "Switch filters above or tap + New to publish a new custom room.",
              )
            }
          } else {
            LazyColumn(
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp, top = 4.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.fillMaxSize(),
            ) {
              items(filtered, key = { it.id }) { t ->
                AdminTournamentControlCard(
                  tournament = t,
                  onSetRoom = { onSetRoom(t) },
                  onViewPlayers = { onViewPlayers(t) },
                  onEdit = { onEditTournament(t) },
                  onDelete = { onDeleteTournament(t) },
                  onUpdateStatus = { newStatus -> onUpdateStatus(t.id, newStatus, "") },
                  onToggleRegistration = { open -> onToggleRegistration(t.id, open) },
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AdminTournamentControlCard(
  tournament: Tournament,
  onSetRoom: () -> Unit,
  onViewPlayers: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onUpdateStatus: (TournamentStatus) -> Unit,
  onToggleRegistration: (Boolean) -> Unit,
) {
  val accentColor = when (tournament.statusEnum) {
    TournamentStatus.LIVE -> PlasmaCrimson
    TournamentStatus.UPCOMING -> PlasmaEmerald
    TournamentStatus.COMPLETED -> ElectricPurple
    TournamentStatus.CANCELLED -> TextMuted
  }

  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaCard),
    border = BorderStroke(1.dp, if (tournament.statusEnum == TournamentStatus.LIVE) PlasmaCrimson.copy(alpha = 0.55f) else ArenaBorder),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Top status hairline accent
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(3.dp)
          .background(
            Brush.horizontalGradient(listOf(accentColor, accentColor.copy(alpha = 0.1f))),
          ),
      )

      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(14.dp),
      ) {
        Row(
          verticalAlignment = Alignment.Top,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              StatusPill(
                text = tournament.modeEnum.label,
                containerColor = DeepVioletContainer,
                contentColor = NeonVioletBright,
              )
              if (tournament.roomReady) {
                StatusPill(
                  text = "Room Set",
                  containerColor = PlasmaEmeraldContainer,
                  contentColor = PlasmaEmerald,
                  showDot = true,
                )
              }
            }
            Spacer(Modifier.height(6.dp))
            Text(
              text = tournament.title,
              style = MaterialTheme.typography.titleLarge,
              color = TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
              Icon(Icons.Rounded.Schedule, contentDescription = null, tint = TextMuted, modifier = Modifier.size(13.dp))
              Spacer(Modifier.width(4.dp))
              Text(
                text = "${tournament.mapName} • ${tournament.scheduledAtText}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Spacer(Modifier.width(8.dp))
          TournamentStatusPill(tournament.statusEnum)
        }

        // Compact metrics strip
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          AdminMetricChip(
            label = "PRIZE",
            value = formatPkr(tournament.prizePoolPkr),
            valueColor = TrophyGold,
            modifier = Modifier.weight(1.1f),
          )
          AdminMetricChip(
            label = "ENTRY",
            value = if (tournament.entryFeePkr == 0L) "FREE" else formatPkr(tournament.entryFeePkr),
            valueColor = if (tournament.entryFeePkr == 0L) PlasmaEmerald else NeonVioletBright,
            modifier = Modifier.weight(1f),
          )
          AdminMetricChip(
            label = "KILL",
            value = if (tournament.perKillPkr > 0L) formatPkr(tournament.perKillPkr) else "—",
            valueColor = CyberBlue,
            modifier = Modifier.weight(0.9f),
          )
        }

        // Slot capacity bar
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "Roster Capacity",
              style = MaterialTheme.typography.labelSmall,
              color = TextMuted,
            )
            Text(
              text = "${tournament.filledSlots} / ${tournament.maxSlots} players",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = TextPrimary,
            )
          }
          LinearProgressIndicator(
            progress = { tournament.fillProgress },
            color = accentColor,
            trackColor = ArenaCardElevated,
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(RoundedCornerShape(50)),
          )
        }

        // Manual Registration ON/OFF Toggle (synced live via Firebase)
        val regActive = tournament.registrationOpen && tournament.statusEnum == TournamentStatus.UPCOMING
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = if (regActive) CyanContainer else NavyCardInner,
          border = BorderStroke(
            width = 1.dp,
            color = if (regActive) CyanNeon.copy(alpha = 0.6f) else ClosedBorder,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_reg_toggle_row_${tournament.id}"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 6.dp),
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (tournament.registrationOpen) "REGISTRATION: OPEN" else "REGISTRATION: CLOSED",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (tournament.registrationOpen) CyanNeon else HotCrimson,
                maxLines = 1,
              )
              Text(
                text = when {
                  tournament.statusEnum != TournamentStatus.UPCOMING -> "Status is ${tournament.statusEnum.label} • Toggle updates saved flag"
                  tournament.registrationOpen -> "Players see JOIN NOW live"
                  else -> "Players see REGISTRATION CLOSED live"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (regActive) TextSecondary else ClosedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Spacer(Modifier.width(8.dp))
            Switch(
              checked = tournament.registrationOpen,
              onCheckedChange = onToggleRegistration,
              colors = SwitchDefaults.colors(
                checkedThumbColor = NavyDeep,
                checkedTrackColor = CyanNeon,
                checkedBorderColor = CyanNeon,
                uncheckedThumbColor = ClosedText,
                uncheckedTrackColor = ClosedSlate,
                uncheckedBorderColor = ClosedBorder,
              ),
              modifier = Modifier.testTag("admin_reg_switch_${tournament.id}"),
            )
          }
        }

        HorizontalDivider(color = ArenaBorder.copy(alpha = 0.55f))

        // Action row
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
          OutlinedButton(
            onClick = onSetRoom,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, CyberBlue.copy(alpha = 0.6f)),
            modifier = Modifier.height(48.dp),
          ) {
            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp), tint = CyberBlue)
            Spacer(Modifier.width(6.dp))
            Text(if (tournament.roomReady) "Edit Room" else "Set Room ID", color = CyberBlue)
          }
          OutlinedButton(
            onClick = onViewPlayers,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, ArenaBorderGlow),
            modifier = Modifier.height(48.dp),
          ) {
            Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(16.dp), tint = NeonVioletBright)
            Spacer(Modifier.width(6.dp))
            Text("Players", color = NeonVioletBright)
          }
          if (tournament.statusEnum == TournamentStatus.UPCOMING) {
            Button(
              onClick = { onUpdateStatus(TournamentStatus.LIVE) },
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = PlasmaEmerald, contentColor = Color(0xFF041F14)),
              modifier = Modifier.height(48.dp),
            ) {
              Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Go Live", fontWeight = FontWeight.Bold)
            }
          }
          if (tournament.statusEnum == TournamentStatus.LIVE) {
            Button(
              onClick = { onUpdateStatus(TournamentStatus.COMPLETED) },
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = TrophyGold, contentColor = Color(0xFF1A1200)),
              modifier = Modifier.height(48.dp),
            ) {
              Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("End Match", fontWeight = FontWeight.Bold)
            }
          }
          OutlinedButton(
            onClick = onEdit,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.65f)),
            modifier = Modifier
              .height(48.dp)
              .testTag("admin_edit_tournament_${tournament.id}"),
          ) {
            Icon(Icons.Rounded.Edit, contentDescription = "Edit tournament", modifier = Modifier.size(16.dp), tint = TrophyGold)
            Spacer(Modifier.width(6.dp))
            Text("Edit", color = TrophyGold, fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = onDelete,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, PlasmaCrimson.copy(alpha = 0.75f)),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = PlasmaCrimsonContainer.copy(alpha = 0.55f),
              contentColor = PlasmaCrimson,
            ),
            modifier = Modifier
              .height(48.dp)
              .testTag("admin_delete_tournament_${tournament.id}"),
          ) {
            Icon(Icons.Rounded.Delete, contentDescription = "Delete tournament", modifier = Modifier.size(16.dp), tint = PlasmaCrimson)
            Spacer(Modifier.width(6.dp))
            Text("Delete", color = PlasmaCrimson, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun AdminMetricChip(
  label: String,
  value: String,
  valueColor: Color,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .background(ArenaCardElevated)
      .border(1.dp, ArenaBorder.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
      .padding(horizontal = 10.dp, vertical = 7.dp),
  ) {
    Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1)
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
      color = valueColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
internal fun AdminRequestsTab(
  pendingRequestsState: UiState<List<WalletTransaction>>,
  busy: Boolean,
  onProcessRequest: (WalletTransaction, Boolean, String) -> Unit,
) {
  var reqFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Deposits, 2=Withdrawals
  val clipboard = LocalClipboardManager.current

  when (pendingRequestsState) {
    is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      CircularProgressIndicator(color = ElectricPurple)
    }
    is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateBanner(pendingRequestsState.message) }
    is UiState.Success -> {
      val all = pendingRequestsState.data
      val deposits = remember(all) { all.filter { it.typeEnum == TxType.DEPOSIT } }
      val withdrawals = remember(all) { all.filter { it.typeEnum == TxType.WITHDRAW } }
      val withdrawPendingPkr = remember(withdrawals) { withdrawals.sumOf { it.amountPkr } }
      val totalPendingPkr = remember(all) { all.sumOf { it.amountPkr } }
      val hasWithdrawals = withdrawals.isNotEmpty()
      val displayed = when (reqFilter) {
        1 -> deposits
        2 -> withdrawals
        else -> all
      }

      Column(modifier = Modifier.fillMaxSize()) {
        // Live Withdrawal Request Status Indicator (always visible in Admin Wallet tab)
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = ArenaCard,
          border = BorderStroke(
            width = if (hasWithdrawals) 1.5.dp else 1.dp,
            color = if (hasWithdrawals) TrophyGold.copy(alpha = 0.75f) else PlasmaEmerald.copy(alpha = 0.45f),
          ),
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .testTag("admin_wallet_status_banner"),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (hasWithdrawals) TrophyGoldContainer else PlasmaEmeraldContainer),
                ) {
                  Icon(
                    imageVector = if (hasWithdrawals) Icons.Rounded.AccountBalanceWallet else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = if (hasWithdrawals) TrophyGold else PlasmaEmerald,
                    modifier = Modifier.size(22.dp),
                  )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (hasWithdrawals) "New withdrawal requests received" else "No withdrawal requests yet",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                  )
                  Text(
                    text = if (hasWithdrawals) {
                      "${withdrawals.size} pending withdrawal${if (withdrawals.size == 1) "" else "s"} • ${formatPkr(withdrawPendingPkr)}"
                    } else {
                      "Live player withdrawal submissions will appear here."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (hasWithdrawals) TrophyGold else TextSecondary,
                  )
                }
              }
              Spacer(Modifier.width(8.dp))
              StatusPill(
                text = if (hasWithdrawals) "${withdrawals.size} New" else "Clear",
                containerColor = if (hasWithdrawals) TrophyGoldContainer else PlasmaEmeraldContainer,
                contentColor = if (hasWithdrawals) TrophyGold else PlasmaEmerald,
                showDot = hasWithdrawals,
              )
            }

            if (all.isNotEmpty()) {
              HorizontalDivider(color = ArenaBorder.copy(alpha = 0.55f))
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = "Total Pending Volume: ${formatPkr(totalPendingPkr)}",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = NeonVioletBright,
                )
                Text(
                  text = "${all.size} queued",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary,
                )
              }
            }
          }
        }

        if (all.isEmpty()) {
          Box(Modifier.padding(16.dp)) {
            EmptyStateCard(
              icon = Icons.Rounded.AccountBalanceWallet,
              title = "Wallet Queue Clear",
              subtitle = "No withdrawal or wallet requests are waiting for review right now.",
            )
          }
        } else {

          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(horizontal = 16.dp, vertical = 10.dp),
          ) {
            AdminFilterPill("All (${all.size})", reqFilter == 0, NeonVioletBright) { reqFilter = 0 }
            AdminFilterPill("Deposits (${deposits.size})", reqFilter == 1, PlasmaEmerald) { reqFilter = 1 }
            AdminFilterPill("Withdraws (${withdrawals.size})", reqFilter == 2, TrophyGold) { reqFilter = 2 }
          }

          LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            items(displayed, key = { it.id }) { req ->
              val isDeposit = req.typeEnum == TxType.DEPOSIT
              val accent = if (isDeposit) PlasmaEmerald else TrophyGold
              val accentBg = if (isDeposit) PlasmaEmeraldContainer else TrophyGoldContainer
              Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ArenaCard),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                          .size(40.dp)
                          .clip(RoundedCornerShape(12.dp))
                          .background(accentBg),
                      ) {
                        Icon(
                          imageVector = if (isDeposit) Icons.Rounded.SouthWest else Icons.Rounded.NorthEast,
                          contentDescription = null,
                          tint = accent,
                          modifier = Modifier.size(20.dp),
                        )
                      }
                      Spacer(Modifier.width(10.dp))
                      Column {
                        Text(
                          text = "${req.typeEnum.label} Request",
                          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                          color = TextPrimary,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                          StatusPill(req.methodEnum.label, accentBg, accent)
                          Text(formatTimestamp(req.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                      }
                    }
                    Text(
                      text = formatPkr(req.amountPkr),
                      style = MaterialTheme.typography.headlineMedium,
                      color = accent,
                    )
                  }

                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ArenaCardElevated,
                    border = BorderStroke(1.dp, ArenaBorder.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(12.dp)) {
                      if (req.userEmail.isNotBlank()) {
                        Text("Player: ${req.userEmail}", style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                      }
                      if (req.accountNumber.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                          Text(
                            text = "${req.accountNumber}${if (req.accountTitle.isNotBlank()) " • ${req.accountTitle}" else ""}",
                            style = MaterialTheme.typography.labelLarge,
                            color = CyberBlue,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                          IconButton(onClick = { clipboard.setText(AnnotatedString(req.accountNumber)) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy account", tint = NeonVioletBright, modifier = Modifier.size(16.dp))
                          }
                        }
                      }
                      if (req.referenceId.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                          Text(
                            text = "TXN Ref: ${req.referenceId}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                            color = TrophyGold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                          IconButton(onClick = { clipboard.setText(AnnotatedString(req.referenceId)) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy TXN reference", tint = TrophyGold, modifier = Modifier.size(16.dp))
                          }
                        }
                      }
                    }
                  }

                  Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                      onClick = { onProcessRequest(req, false, "Rejected by organizer") },
                      enabled = !busy,
                      shape = RoundedCornerShape(12.dp),
                      border = BorderStroke(1.dp, PlasmaCrimson.copy(alpha = 0.75f)),
                      colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PlasmaCrimsonContainer.copy(alpha = 0.5f),
                        contentColor = PlasmaCrimson,
                      ),
                      modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                      Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("Reject", fontWeight = FontWeight.Bold)
                    }
                    Button(
                      onClick = { onProcessRequest(req, true, "Verified by organizer") },
                      enabled = !busy,
                      shape = RoundedCornerShape(12.dp),
                      colors = ButtonDefaults.buttonColors(containerColor = PlasmaEmerald, contentColor = Color(0xFF041F14)),
                      modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                      Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("Approve", fontWeight = FontWeight.Bold)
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

@Composable
internal fun AdminPostAlertTab(
  busy: Boolean,
  onPostNotification: (String, String, NotificationCategory, () -> Unit) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var body by remember { mutableStateOf("") }
  var category by remember { mutableStateOf(NotificationCategory.MATCH) }

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = Modifier.fillMaxSize(),
  ) {
    item {
      Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaCard),
        border = BorderStroke(1.dp, ArenaBorderGlow.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(DeepVioletContainer),
            ) {
              Icon(Icons.Rounded.Campaign, contentDescription = null, tint = NeonVioletBright, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
              Text("BROADCAST COMPOSER", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
              Text("Push instant alerts to every player", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            NotificationCategory.entries.forEach { cat ->
              AdminFilterPill(
                label = cat.label,
                selected = category == cat,
                accent = when (cat) {
                  NotificationCategory.MATCH -> ElectricPurple
                  NotificationCategory.WALLET -> TrophyGold
                  NotificationCategory.ADMIN -> MagentaAccent
                },
                onClick = { category = cat },
              )
            }
          }

          OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(100) },
            label = { Text("Headline") },
            supportingText = { Text("${title.length}/100", color = TextMuted) },
            singleLine = true,
            colors = purpleFieldColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("admin_alert_title_input"),
          )
          OutlinedTextField(
            value = body,
            onValueChange = { body = it.take(400) },
            label = { Text("Announcement Message") },
            supportingText = { Text("${body.length}/400", color = TextMuted) },
            minLines = 3,
            colors = purpleFieldColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("admin_alert_body_input"),
          )
          PurpleActionButton(
            text = "Publish Live Alert",
            onClick = {
              onPostNotification(title, body, category) {
                title = ""
                body = ""
              }
            },
            loading = busy,
            enabled = title.trim().length >= 2 && body.trim().length >= 2,
            modifier = Modifier.fillMaxWidth().testTag("admin_alert_publish_button"),
          )
        }
      }
    }

    // Real-time player alert preview card
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("LIVE PLAYER PREVIEW", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = ArenaCard,
          border = BorderStroke(1.dp, ArenaBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.padding(14.dp),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(DeepVioletContainer),
            ) {
              Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = NeonVioletBright, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusPill(category.label, DeepVioletContainer, NeonVioletBright)
                Text("Just now", style = MaterialTheme.typography.labelSmall, color = TextMuted)
              }
              Text(
                text = title.ifBlank { "Match Starting Soon!" },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (title.isBlank()) TextMuted else TextPrimary,
              )
              Text(
                text = body.ifBlank { "Your broadcast message will appear here for all players." },
                style = MaterialTheme.typography.bodySmall,
                color = if (body.isBlank()) TextMuted else TextSecondary,
              )
            }
          }
        }
      }
    }
  }
}
