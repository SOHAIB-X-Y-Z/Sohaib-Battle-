package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Registration
import com.example.data.RoomCredential
import com.example.data.Tournament
import com.example.data.TournamentCategory
import com.example.data.TournamentMode
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.CyberBalanceChip
import com.example.ui.components.CyberEmptyStateCard
import com.example.ui.components.CyberModeFilterPill
import com.example.ui.components.CyberTournamentCard
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.JoinTournamentSheet
import com.example.ui.components.MatchRulesDialog
import com.example.ui.components.PrizePoolBreakdownSheet
import com.example.ui.components.RoomCredentialsSheet
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyTextMuted
import com.example.ui.theme.NavyTextPrimary
import com.example.ui.theme.NavyTextSecondary
import com.example.ui.theme.TrophyGold
import kotlinx.coroutines.flow.Flow

private enum class ModeFilterPill(val label: String) {
  ALL("ALL"),
  SOLO("SOLO"),
  DUO("DUO"),
  SQUAD("SQUAD");

  fun matches(tournament: Tournament): Boolean =
    when (this) {
      ALL -> true
      SOLO -> tournament.modeEnum == TournamentMode.SOLO || tournament.modeEnum == TournamentMode.LONE_WOLF
      DUO -> tournament.modeEnum == TournamentMode.DUO
      SQUAD -> tournament.modeEnum == TournamentMode.SQUAD || tournament.modeEnum == TournamentMode.CLASH_SQUAD
    }
}

@Composable
fun ArenaScreen(
  profileState: UiState<UserProfile?>,
  tournamentsState: UiState<List<Tournament>>,
  registrationsState: UiState<List<Registration>>,
  selectedCategory: TournamentCategory?,
  isAdmin: Boolean,
  busy: Boolean,
  observeRoomCredentials: (String) -> Flow<UiState<RoomCredential?>>,
  onOpenMatchDetails: (Tournament) -> Unit,
  onOpenWallet: () -> Unit,
  onOpenAdmin: () -> Unit,
  onJoinTournament: (tournamentId: String, ffIgn: String, ffUid: String, onSuccess: () -> Unit) -> Unit,
  onSeedTournaments: () -> Unit,
  onBack: (() -> Unit)? = null,
) {
  if (onBack != null) {
    BackHandler(onBack = onBack)
  }

  val profile = (profileState as? UiState.Success)?.data
  val joinedIds = remember(registrationsState) {
    (registrationsState as? UiState.Success)?.data?.map { it.tournamentId }?.toSet().orEmpty()
  }

  var selectedMode by remember { mutableStateOf(ModeFilterPill.ALL) }
  var searchQuery by remember { mutableStateOf("") }

  var selectedForJoin by remember { mutableStateOf<Tournament?>(null) }
  var selectedForRoom by remember { mutableStateOf<Tournament?>(null) }
  var selectedForRules by remember { mutableStateOf<Tournament?>(null) }
  var selectedForPrizes by remember { mutableStateOf<Tournament?>(null) }

  val filteredList = remember(tournamentsState, selectedCategory, selectedMode, searchQuery) {
    val all = (tournamentsState as? UiState.Success)?.data.orEmpty()
    val q = searchQuery.trim().lowercase()
    all.filter { t ->
      val catOk = selectedCategory == null || t.categoryEnum == selectedCategory
      val modeOk = selectedMode.matches(t)
      val queryOk = q.isEmpty() ||
        t.title.lowercase().contains(q) ||
        t.mapName.lowercase().contains(q) ||
        t.scheduledAtText.lowercase().contains(q) ||
        t.modeEnum.label.lowercase().contains(q) ||
        t.categoryEnum.label.lowercase().contains(q)
      catOk && modeOk && queryOk
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(NavyDeep),
  ) {
    // Top Header + Mode Filter Pills + Search Bar (NO fee filters, NO bottom Upcoming/Ongoing bar)
    Surface(
      color = NavySurface,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 10.dp, bottom = 12.dp),
      ) {
        // Header Row
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        ) {
          if (onBack != null) {
            IconButton(
              onClick = onBack,
              modifier = Modifier.testTag("arena_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = NavyTextPrimary,
              )
            }
          } else {
            Spacer(Modifier.width(8.dp))
          }

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = (selectedCategory?.label ?: "ALL TOURNAMENTS").uppercase(),
              style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
              ),
              color = NavyTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Choose mode & join your room",
              style = MaterialTheme.typography.bodySmall,
              color = NavyTextSecondary,
              maxLines = 1,
            )
          }

          if (isAdmin) {
            IconButton(
              onClick = onOpenAdmin,
              modifier = Modifier.testTag("arena_admin_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.AdminPanelSettings,
                contentDescription = "Admin panel",
                tint = TrophyGold,
              )
            }
          }

          CyberBalanceChip(
            balancePkr = profile?.pkrBalance ?: 0L,
            onClick = onOpenWallet,
            modifier = Modifier.padding(end = 8.dp),
          )
        }

        // Mode Filter Pills: ALL, SOLO, DUO, SQUAD
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        ) {
          ModeFilterPill.entries.forEach { pill ->
            CyberModeFilterPill(
              label = pill.label,
              selected = selectedMode == pill,
              onClick = { selectedMode = pill },
            )
          }
        }

        // Search Bar directly below Mode Pills
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = {
            Text(
              text = "Search match title, map, time...",
              style = MaterialTheme.typography.bodyMedium,
              color = NavyTextMuted,
            )
          },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = "Search matches",
              tint = CyanNeon,
              modifier = Modifier.size(20.dp),
            )
          },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "Clear search",
                  tint = NavyTextSecondary,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CyanNeon,
            unfocusedBorderColor = NavyBorder,
            focusedContainerColor = NavyCard,
            unfocusedContainerColor = NavyCard,
            focusedTextColor = NavyTextPrimary,
            unfocusedTextColor = NavyTextPrimary,
            cursorColor = CyanNeon,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("arena_search_input"),
        )
      }
    }

    HorizontalDivider(color = NavyBorder.copy(alpha = 0.65f))

    // Match List
    LazyColumn(
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
    ) {
      when (tournamentsState) {
        UiState.Loading -> {
          item {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .fillMaxWidth()
                .padding(36.dp),
            ) {
              CircularProgressIndicator(color = CyanNeon)
            }
          }
        }

        is UiState.Error -> {
          item { ErrorStateBanner(tournamentsState.message) }
        }

        is UiState.Success -> {
          if (filteredList.isEmpty()) {
            item {
              CyberEmptyStateCard(
                icon = Icons.Rounded.SportsEsports,
                title = when {
                  searchQuery.isNotBlank() -> "No Matches Found"
                  selectedMode != ModeFilterPill.ALL -> "No ${selectedMode.label} Matches"
                  selectedCategory != null -> "No ${selectedCategory.shortLabel} Matches"
                  else -> "Arena Is Empty"
                },
                subtitle = when {
                  searchQuery.isNotBlank() -> "Try searching another title, map, or time."
                  selectedMode != ModeFilterPill.ALL -> "Switch back to ALL to view every room in this category."
                  isAdmin -> "Create a new tournament or seed starter Free Fire cups from Admin."
                  else -> "New matches will appear here in real time once posted by the organizer."
                },
                actionLabel = when {
                  searchQuery.isNotBlank() -> "Clear Search"
                  selectedMode != ModeFilterPill.ALL -> "Show ALL Modes"
                  isAdmin && selectedCategory == null -> "Seed Starter Cups"
                  else -> null
                },
                onAction = when {
                  searchQuery.isNotBlank() -> { { searchQuery = "" } }
                  selectedMode != ModeFilterPill.ALL -> { { selectedMode = ModeFilterPill.ALL } }
                  isAdmin && selectedCategory == null -> onSeedTournaments
                  else -> null
                },
              )
            }
          } else {
            item {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = "${filteredList.size} ${if (filteredList.size == 1) "MATCH" else "MATCHES"} FOUND",
                  style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                  ),
                  color = NavyTextSecondary,
                )
                if (selectedCategory != null) {
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = CyanContainer,
                    border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.45f)),
                  ) {
                    Text(
                      text = selectedCategory.shortLabel.uppercase(),
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      color = CyanNeon,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                  }
                }
              }
            }

            items(filteredList, key = { it.id }) { tournament ->
              val isJoined = tournament.id in joinedIds
              CyberTournamentCard(
                tournament = tournament,
                isJoined = isJoined,
                onCardClick = { onOpenMatchDetails(tournament) },
                onRulesClick = { selectedForRules = tournament },
                onViewTiersClick = { selectedForPrizes = tournament },
                onActionClick = {
                  if (isJoined) {
                    selectedForRoom = tournament
                  } else {
                    selectedForJoin = tournament
                  }
                },
              )
            }
          }
        }
      }
    }
  }

  selectedForJoin?.let { tournament ->
    JoinTournamentSheet(
      tournament = tournament,
      profile = profile,
      busy = busy,
      onDismiss = { selectedForJoin = null },
      onConfirmJoin = { ign, uid ->
        onJoinTournament(tournament.id, ign, uid) { selectedForJoin = null }
      },
      onOpenWallet = onOpenWallet,
    )
  }

  selectedForRoom?.let { tournament ->
    RoomCredentialsSheet(
      tournamentTitle = tournament.title,
      roomFlow = observeRoomCredentials(tournament.id),
      onDismiss = { selectedForRoom = null },
    )
  }

  selectedForRules?.let { tournament ->
    MatchRulesDialog(
      tournament = tournament,
      onDismiss = { selectedForRules = null },
    )
  }

  selectedForPrizes?.let { tournament ->
    PrizePoolBreakdownSheet(
      tournament = tournament,
      onDismiss = { selectedForPrizes = null },
    )
  }
}
