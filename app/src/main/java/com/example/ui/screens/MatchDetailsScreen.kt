package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.MatchParticipant
import com.example.data.RoomCredential
import com.example.data.Tournament
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.CyberBalanceChip
import com.example.ui.components.CyberMatchBanner
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.JoinTournamentSheet
import com.example.ui.components.MatchActionButton
import com.example.ui.components.MatchInfoGrid
import com.example.ui.components.MatchRulesDialog
import com.example.ui.components.MatchSlotsProgress
import com.example.ui.components.PrizePoolBreakdownSheet
import com.example.ui.components.RoomCredentialsSheet
import com.example.ui.components.parseCustomPrizeLines
import com.example.ui.components.parseRulesList
import com.example.ui.components.rememberLiveRegistrationStatus
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyCardInner
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyTextPrimary
import com.example.ui.theme.NavyTextSecondary
import com.example.ui.theme.TrophyGold
import kotlinx.coroutines.flow.Flow

@Composable
fun MatchDetailsScreen(
  tournament: Tournament,
  profile: UserProfile?,
  isJoined: Boolean,
  busy: Boolean,
  participantsFlow: Flow<UiState<List<MatchParticipant>>>,
  observeRoomCredentials: (String) -> Flow<UiState<RoomCredential?>>,
  onOpenWallet: () -> Unit,
  onJoinTournament: (tournamentId: String, ffIgn: String, ffUid: String, onSuccess: () -> Unit) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val participantsState by participantsFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
  var showPrizeSheet by remember { mutableStateOf(false) }
  var showRulesDialog by remember { mutableStateOf(false) }
  var showJoinSheet by remember { mutableStateOf(false) }
  var showRoomSheet by remember { mutableStateOf(false) }

  val full = tournament.filledSlots >= tournament.maxSlots
  val isOpen = tournament.effectiveRegistrationOpen
  val canJoin = !isJoined && !full && isOpen
  val (statusLine, statusLineColor) = rememberLiveRegistrationStatus(tournament, isJoined)
  val customPrizeRows = remember(tournament.prizeBreakdownNote) { parseCustomPrizeLines(tournament.prizeBreakdownNote) }
  val rulesList = remember(tournament.rulesNote) { parseRulesList(tournament.rulesNote) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(NavyDeep),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Top bar: Back button + MATCH DETAILS header
      Surface(
        color = NavySurface,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp, vertical = 10.dp),
          ) {
            IconButton(
              onClick = onBack,
              modifier = Modifier.testTag("match_details_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = NavyTextPrimary,
              )
            }
            Text(
              text = "MATCH DETAILS",
              style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
              ),
              color = NavyTextPrimary,
              maxLines = 1,
              modifier = Modifier.weight(1f),
            )
            CyberBalanceChip(
              balancePkr = profile?.pkrBalance ?: 0L,
              onClick = onOpenWallet,
              modifier = Modifier.padding(end = 6.dp),
            )
          }
          HorizontalDivider(color = NavyBorder.copy(alpha = 0.7f))
        }
      }

      // Main scrollable content
      LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
      ) {
        // Full rounded match banner image
        item {
          CyberMatchBanner(
            tournament = tournament,
            showHotBadge = canJoin,
            onRulesClick = { showRulesDialog = true },
            cornerRadius = 18,
            modifier = Modifier.border(1.dp, NavyBorder, RoundedCornerShape(18.dp)),
          )
        }

        // Title + Category subtitle + live status line
        item {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(NavyCard)
                .border(1.5.dp, CyanNeon.copy(alpha = 0.75f), RoundedCornerShape(14.dp)),
            ) {
              Image(
                painter = painterResource(id = R.drawable.sohaib_battle_logo),
                contentDescription = "Tournament emblem",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .fillMaxSize()
                  .clip(RoundedCornerShape(14.dp)),
              )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = tournament.title,
                  style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                  color = NavyTextPrimary,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(5.dp))
                Icon(
                  imageVector = Icons.Rounded.Bolt,
                  contentDescription = null,
                  tint = CyanNeon,
                  modifier = Modifier.size(20.dp),
                )
              }
              Spacer(Modifier.height(2.dp))
              Text(
                text = "Category: ${tournament.categoryEnum.label}",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = CyanBright,
              )
              Spacer(Modifier.height(3.dp))
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.Schedule,
                  contentDescription = null,
                  tint = statusLineColor,
                  modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                  text = statusLine,
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                  color = statusLineColor,
                )
              }
            }
          }
        }

        // Info Grid & Slots bar
        item {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = NavyCard,
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              verticalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.padding(14.dp),
            ) {
              MatchInfoGrid(
                tournament = tournament,
                onViewTiersClick = { showPrizeSheet = true },
              )
              MatchSlotsProgress(
                tournament = tournament,
                full = full,
                closed = !isOpen && !isJoined,
              )
            }
          }
        }

        // VIEW PRIZE DISTRIBUTION button
        item {
          Button(
            onClick = { showPrizeSheet = true },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = CyanContainer,
              contentColor = CyanNeon,
            ),
            border = BorderStroke(1.2.dp, CyanNeon.copy(alpha = 0.85f)),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("view_prize_distribution_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Star,
              contentDescription = null,
              tint = TrophyGold,
              modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = "VIEW PRIZE DISTRIBUTION",
              style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
              ),
              maxLines = 1,
            )
          }
        }

        // Custom multi-line Prize Breakdown card when configured by admin
        if (customPrizeRows.isNotEmpty()) {
          item {
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = NavyCard,
              border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.35f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(14.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                      .size(32.dp)
                      .clip(RoundedCornerShape(9.dp))
                      .background(CyanContainer),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Star,
                      contentDescription = null,
                      tint = TrophyGold,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = "PRIZE BREAKDOWN",
                    style = MaterialTheme.typography.titleLarge.copy(
                      fontWeight = FontWeight.Bold,
                      letterSpacing = 0.7.sp,
                    ),
                    color = NavyTextPrimary,
                  )
                }
                HorizontalDivider(color = NavyBorder.copy(alpha = 0.55f))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  customPrizeRows.forEach { row ->
                    Surface(
                      shape = RoundedCornerShape(12.dp),
                      color = NavyCardInner,
                      border = BorderStroke(1.dp, row.accent.copy(alpha = 0.32f)),
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                          .fillMaxWidth()
                          .padding(horizontal = 12.dp, vertical = 10.dp),
                      ) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          modifier = Modifier.weight(1f),
                        ) {
                          Icon(
                            imageVector = row.icon,
                            contentDescription = null,
                            tint = row.accent,
                            modifier = Modifier.size(18.dp),
                          )
                          Spacer(Modifier.width(10.dp))
                          Text(
                            text = row.title,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = NavyTextPrimary,
                          )
                        }
                        if (row.amountText.isNotBlank()) {
                          Spacer(Modifier.width(8.dp))
                          Text(
                            text = row.amountText,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = row.accent,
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

        // MATCH RULES box
        item {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = NavyCard,
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              verticalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.padding(14.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(CyanContainer),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Gavel,
                    contentDescription = null,
                    tint = CyanNeon,
                    modifier = Modifier.size(18.dp),
                  )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                  text = "MATCH RULES",
                  style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                  ),
                  color = NavyTextPrimary,
                )
              }
              HorizontalDivider(color = NavyBorder.copy(alpha = 0.55f))
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rulesList.forEachIndexed { idx, rule ->
                  Row(verticalAlignment = Alignment.Top) {
                    Text(
                      text = "${idx + 1}.",
                      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                      color = CyanNeon,
                      modifier = Modifier.width(22.dp),
                    )
                    Text(
                      text = rule,
                      style = MaterialTheme.typography.bodyMedium,
                      color = NavyTextSecondary,
                      modifier = Modifier.weight(1f),
                    )
                  }
                }
              }
            }
          }
        }

        // JOINED PARTICIPANTS header
        item {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 2.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Groups,
                contentDescription = null,
                tint = CyanNeon,
                modifier = Modifier.size(20.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = "JOINED PARTICIPANTS",
                style = MaterialTheme.typography.titleLarge.copy(
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.6.sp,
                ),
                color = NavyTextPrimary,
              )
            }
            Surface(
              shape = RoundedCornerShape(50),
              color = CyanContainer,
              border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.6f)),
            ) {
              Text(
                text = "${tournament.filledSlots}/${tournament.maxSlots}",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = CyanNeon,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
              )
            }
          }
        }

        // JOINED PARTICIPANTS list
        when (val state = participantsState) {
          UiState.Loading -> {
            item {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(20.dp),
              ) {
                CircularProgressIndicator(color = CyanNeon, modifier = Modifier.size(28.dp))
              }
            }
          }

          is UiState.Error -> {
            item { ErrorStateBanner(state.message) }
          }

          is UiState.Success -> {
            val list = state.data
            if (list.isEmpty() && tournament.filledSlots == 0L) {
              item {
                Surface(
                  shape = RoundedCornerShape(16.dp),
                  color = NavyCard,
                  border = BorderStroke(1.dp, NavyBorder),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Person,
                      contentDescription = null,
                      tint = CyanBright,
                      modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                      text = "No players have joined yet. Claim Slot #1 now!",
                      style = MaterialTheme.typography.bodyMedium,
                      color = NavyTextSecondary,
                    )
                  }
                }
              }
            } else {
              items(list, key = { it.id.ifBlank { "${it.userId}_${it.slotNumber}" } }) { participant ->
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = NavyCard,
                  border = BorderStroke(1.dp, NavyBorder.copy(alpha = 0.75f)),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 14.dp, vertical = 12.dp),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier.weight(1f),
                    ) {
                      Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                          .size(34.dp)
                          .clip(CircleShape)
                          .background(CyanContainer)
                          .border(1.dp, CyanNeon.copy(alpha = 0.6f), CircleShape),
                      ) {
                        Text(
                          text = "#${participant.slotNumber}",
                          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                          color = CyanNeon,
                        )
                      }
                      Spacer(Modifier.width(12.dp))
                      Text(
                        text = participant.ffIgn,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = NavyTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    Surface(
                      shape = RoundedCornerShape(50),
                      color = NavyCardInner,
                      border = BorderStroke(1.dp, NavyBorder),
                    ) {
                      Text(
                        text = "CONFIRMED",
                        style = MaterialTheme.typography.labelSmall.copy(
                          fontWeight = FontWeight.Bold,
                          fontSize = 10.sp,
                        ),
                        color = CyanBright,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                      )
                    }
                  }
                }
              }

              val hiddenCount = (tournament.filledSlots - list.size.toLong()).coerceAtLeast(0L)
              if (hiddenCount > 0L) {
                item {
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NavyCardInner,
                    border = BorderStroke(1.dp, NavyBorder.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text(
                      text = "+ $hiddenCount earlier registered player${if (hiddenCount == 1L) "" else "s"} confirmed",
                      style = MaterialTheme.typography.bodySmall,
                      color = NavyTextSecondary,
                      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // Sticky Bottom Action Button
    Surface(
      color = NavySurface,
      border = BorderStroke(1.dp, NavyBorder.copy(alpha = 0.8f)),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth(),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 16.dp, vertical = 12.dp),
      ) {
        MatchActionButton(
          tournament = tournament,
          isJoined = isJoined,
          full = full,
          isOpen = isOpen,
          onClick = {
            if (isJoined) {
              showRoomSheet = true
            } else {
              showJoinSheet = true
            }
          },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }

  if (showPrizeSheet) {
    PrizePoolBreakdownSheet(
      tournament = tournament,
      onDismiss = { showPrizeSheet = false },
    )
  }

  if (showRulesDialog) {
    MatchRulesDialog(
      tournament = tournament,
      onDismiss = { showRulesDialog = false },
    )
  }

  if (showJoinSheet) {
    JoinTournamentSheet(
      tournament = tournament,
      profile = profile,
      busy = busy,
      onDismiss = { showJoinSheet = false },
      onConfirmJoin = { ign, uid ->
        onJoinTournament(tournament.id, ign, uid) { showJoinSheet = false }
      },
      onOpenWallet = onOpenWallet,
    )
  }

  if (showRoomSheet) {
    RoomCredentialsSheet(
      tournamentTitle = tournament.title,
      roomFlow = observeRoomCredentials(tournament.id),
      onDismiss = { showRoomSheet = false },
    )
  }
}
