package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Registration
import com.example.data.RoomCredential
import com.example.data.Tournament
import com.example.data.TournamentCategory
import com.example.data.TournamentStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatPkr
import com.example.ui.components.BalanceChip
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.HeaderCircleIconButton
import com.example.ui.components.JoinTournamentSheet
import com.example.ui.components.ModeArtCard
import com.example.ui.components.RoomCredentialsSheet
import com.example.ui.components.SohaibLogoBadge
import com.example.ui.components.StatusPill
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold
import kotlinx.coroutines.flow.Flow

@Composable
fun HomeScreen(
  profileState: UiState<UserProfile?>,
  tournamentsState: UiState<List<Tournament>>,
  registrationsState: UiState<List<Registration>>,
  unreadNotificationsCount: Int,
  busy: Boolean,
  observeRoomCredentials: (String) -> Flow<UiState<RoomCredential?>>,
  onOpenWallet: () -> Unit,
  onOpenNotifications: () -> Unit,
  onOpenArenaCategory: (TournamentCategory?) -> Unit,
  onOpenMatchDetails: (Tournament) -> Unit,
  onJoinTournament: (tournamentId: String, ffIgn: String, ffUid: String, onSuccess: () -> Unit) -> Unit,
) {
  val profile = (profileState as? UiState.Success)?.data
  val registrations = (registrationsState as? UiState.Success)?.data.orEmpty()
  val joinedIds = remember(registrations) { registrations.map { it.tournamentId }.toSet() }
  val allTournaments = (tournamentsState as? UiState.Success)?.data.orEmpty()
  val activeTournaments = remember(allTournaments) {
    allTournaments.filter { it.statusEnum == TournamentStatus.LIVE || it.statusEnum == TournamentStatus.UPCOMING }
  }

  var selectedForJoin by remember { mutableStateOf<Tournament?>(null) }
  var selectedForRoom by remember { mutableStateOf<Tournament?>(null) }

  LazyColumn(
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    modifier = Modifier.fillMaxSize().background(PureBlack),
  ) {
    // Top Header
    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          SohaibLogoBadge(size = 44.dp)
          Spacer(Modifier.width(10.dp))
          Column {
            Text(
              text = "SOHAIB BATTLE",
              style = MaterialTheme.typography.headlineMedium,
              color = TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Welcome, ${profile?.displayName?.ifBlank { "Warrior" } ?: "Warrior"}",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Spacer(Modifier.width(8.dp))
        HeaderCircleIconButton(
          icon = Icons.Rounded.Notifications,
          contentDescription = stringResource(R.string.cd_notifications),
          badgeCount = unreadNotificationsCount,
          onClick = onOpenNotifications,
          modifier = Modifier.testTag("home_notifications_button"),
        )
        Spacer(Modifier.width(8.dp))
        BalanceChip(
          balancePkr = profile?.pkrBalance ?: 0L,
          onClick = onOpenWallet,
        )
      }
    }

    // Live ticker pill
    item {
      Surface(
        shape = RoundedCornerShape(50),
        color = ArenaCard,
        border = BorderStroke(1.dp, ArenaBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
          Box(
            modifier = Modifier
              .size(8.dp)
              .clip(CircleShape)
              .background(ElectricPurple),
          )
          Spacer(Modifier.width(10.dp))
          Text(
            text = "SOHAIB BATTLE ESPORTS • LIVE PKR ROOMS",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = NeonVioletBright,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    // Featured Events Header + Banner
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column {
            Text(
              text = "Featured Events",
              style = MaterialTheme.typography.headlineMedium,
              color = TextPrimary,
            )
            Text(
              text = "Updates & Live Alerts",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
          }
          Surface(
            onClick = { onOpenArenaCategory(null) },
            shape = RoundedCornerShape(50),
            color = DeepVioletContainer,
            border = BorderStroke(1.dp, ElectricPurple),
            modifier = Modifier.testTag("home_open_arena_pill"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = NeonVioletBright,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = "Arena",
                style = MaterialTheme.typography.labelLarge,
                color = NeonVioletBright,
              )
            }
          }
        }

        FeaturedBannerCard(onExploreClick = { onOpenArenaCategory(null) })
      }
    }

    // Earnings Overview Card
    item {
      EarningsOverviewCard(
        profile = profile,
        onOpenWallet = onOpenWallet,
      )
    }

    // Filling Fast & Starting Soon
    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.LocalFireDepartment,
            contentDescription = null,
            tint = TrophyGold,
            modifier = Modifier.size(20.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = "Filling Fast & Starting Soon",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Text(
          text = "${activeTournaments.size} LIVE",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = MagentaAccent,
        )
      }
    }

    item {
      when (tournamentsState) {
        UiState.Loading -> {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth().padding(24.dp),
          ) {
            CircularProgressIndicator(color = ElectricPurple)
          }
        }
        is UiState.Error -> ErrorStateBanner(tournamentsState.message)
        is UiState.Success -> {
          if (activeTournaments.isEmpty()) {
            EmptyStateCard(
              icon = Icons.Rounded.SportsEsports,
              title = "No Active Matches",
              subtitle = "Check back soon or browse the 1v1 Arena for upcoming custom rooms.",
              actionLabel = "Open 1v1 Arena",
              onAction = { onOpenArenaCategory(null) },
            )
          } else {
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              items(activeTournaments, key = { it.id }) { tournament ->
                val isJoined = tournament.id in joinedIds
                HotTournamentTile(
                  tournament = tournament,
                  isJoined = isJoined,
                  onClick = { onOpenMatchDetails(tournament) },
                )
              }
            }
          }
        }
      }
    }

    // Free Fire Modes quick showcase
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Free Fire Modes",
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
        )
        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          TournamentCategory.entries.forEach { cat ->
            ModeArtCard(
              category = cat,
              selected = false,
              onClick = { onOpenArenaCategory(cat) },
              modifier = Modifier.weight(1f),
            )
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
}

@Composable
private fun FeaturedBannerCard(onExploreClick: () -> Unit) {
  val inPreview = LocalInspectionMode.current
  val fallback = if (inPreview) painterResource(id = R.drawable.sohaib_battle_logo) else null

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .aspectRatio(16f / 9f)
      .clip(RoundedCornerShape(22.dp))
      .border(
        width = 1.5.dp,
        brush = Brush.linearGradient(listOf(NeonVioletBright, ElectricPurple, MagentaAccent)),
        shape = RoundedCornerShape(22.dp),
      )
      .clickable(onClick = onExploreClick)
      .testTag("home_featured_banner"),
  ) {
    AsyncImage(
      model = R.drawable.img_featured_banner,
      contentDescription = "Sohaib Battle featured Free Fire esports banner",
      placeholder = fallback,
      error = fallback,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.horizontalGradient(
            listOf(
              PureBlack.copy(alpha = 0.88f),
              PureBlack.copy(alpha = 0.45f),
              Color.Transparent,
            ),
          ),
        ),
    )
    Column(
      verticalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier
        .fillMaxSize()
        .padding(16.dp),
    ) {
      StatusPill(
        text = "Season Live",
        containerColor = DeepVioletContainer.copy(alpha = 0.9f),
        contentColor = NeonVioletBright,
        showDot = true,
      )
      Column {
        Text(
          text = "WIN REAL PKR",
          style = MaterialTheme.typography.headlineLarge,
          color = TextPrimary,
        )
        Text(
          text = "Daily Free Fire Solo, Squad & Lone Wolf",
          style = MaterialTheme.typography.bodyMedium,
          color = CyberBlue,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(10.dp))
        Button(
          onClick = onExploreClick,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = ElectricPurple,
            contentColor = TextPrimary,
          ),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
          modifier = Modifier.height(40.dp),
        ) {
          Text("Play Now", style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }
}

@Composable
private fun EarningsOverviewCard(
  profile: UserProfile?,
  onOpenWallet: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaCard),
    border = BorderStroke(1.dp, ArenaBorder),
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onOpenWallet)
      .testTag("home_earnings_card"),
  ) {
    Column(
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.padding(16.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = "EARNINGS OVERVIEW",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = NeonVioletBright,
        )
        Icon(
          imageVector = Icons.Rounded.TrendingUp,
          contentDescription = null,
          tint = PlasmaEmerald,
          modifier = Modifier.size(18.dp),
        )
      }
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        OverviewBox(
          label = "Total Earned",
          value = formatPkr(profile?.totalWonPkr ?: 0L),
          valueColor = NeonVioletBright,
          modifier = Modifier.weight(1f),
        )
        OverviewBox(
          label = "Withdrawn",
          value = formatPkr(profile?.totalWithdrawnPkr ?: 0L),
          valueColor = TextPrimary,
          modifier = Modifier.weight(1f),
        )
      }
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = ArenaCardElevated,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceEvenly,
          modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
        ) {
          Text(
            text = "Deposit: ${profile?.effectiveDepositPkr ?: 0L}",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
            maxLines = 1,
          )
          Text(
            text = "Winning: ${profile?.effectiveWinningPkr ?: 0L}",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = TrophyGold,
            maxLines = 1,
          )
          Text(
            text = "Matches: ${profile?.matchesPlayed ?: 0L}",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = CyberBlue,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun OverviewBox(
  label: String,
  value: String,
  valueColor: Color,
  modifier: Modifier = Modifier,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(ArenaCardElevated)
      .border(1.dp, ArenaBorder.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
      .padding(vertical = 14.dp, horizontal = 10.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = TextSecondary,
      maxLines = 1,
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.headlineMedium,
      color = valueColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun HotTournamentTile(
  tournament: Tournament,
  isJoined: Boolean,
  onClick: () -> Unit,
) {
  val isLive = tournament.statusEnum == TournamentStatus.LIVE
  val isClosed = !tournament.effectiveRegistrationOpen && !isLive && !isJoined
  Card(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaCard),
    border = BorderStroke(
      1.dp,
      when {
        isJoined -> ElectricPurple
        isLive -> PlasmaCrimson.copy(alpha = 0.7f)
        isClosed -> ArenaBorder
        else -> ArenaBorderGlow.copy(alpha = 0.7f)
      },
    ),
    modifier = Modifier
      .width(236.dp)
      .testTag("hot_tournament_${tournament.id}"),
  ) {
    Column(
      verticalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.padding(14.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        StatusPill(
          text = when {
            isJoined -> "Joined"
            isLive -> "Live Now"
            isClosed -> "Closed"
            else -> "Hot • Open"
          },
          containerColor = when {
            isJoined -> DeepVioletContainer
            isLive || isClosed -> PlasmaCrimsonContainer
            else -> PlasmaEmeraldContainer
          },
          contentColor = when {
            isJoined -> NeonVioletBright
            isLive || isClosed -> PlasmaCrimson
            else -> PlasmaEmerald
          },
          showDot = true,
        )
        Text(
          text = "${tournament.filledSlots}/${tournament.maxSlots}",
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
        )
      }
      Text(
        text = tournament.title,
        style = MaterialTheme.typography.titleLarge,
        color = TextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "${tournament.modeEnum.label} • ${tournament.mapName}",
        style = MaterialTheme.typography.labelMedium,
        color = TextSecondary,
        maxLines = 1,
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = TrophyGold,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text(
            text = formatPkr(tournament.prizePoolPkr),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = TrophyGold,
          )
        }
        if (isJoined) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Key, contentDescription = null, tint = NeonVioletBright, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(3.dp))
            Text("Room ID", style = MaterialTheme.typography.labelSmall, color = NeonVioletBright)
          }
        } else {
          Text(
            text = if (tournament.entryFeePkr == 0L) "FREE" else formatPkr(tournament.entryFeePkr),
            style = MaterialTheme.typography.labelLarge,
            color = if (tournament.entryFeePkr == 0L) PlasmaEmerald else CyberBlue,
          )
        }
      }
    }
  }
}
