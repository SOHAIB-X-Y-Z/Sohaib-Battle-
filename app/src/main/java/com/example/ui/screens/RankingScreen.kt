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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.LeaderboardEntry
import com.example.data.UiState
import com.example.data.formatPkrCompact
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateBanner
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaCardElevated
import com.example.ui.theme.BronzeMedal
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.DeepVioletContainer
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonVioletBright
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SilverMedal
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.TrophyGoldContainer

private enum class RankingSortTab(val label: String) {
  ALL_TIME("All-Time PKR"),
  TOP_KILLS("Top Kills"),
}

@Composable
fun RankingScreen(
  leaderboardState: UiState<List<LeaderboardEntry>>,
  currentUserId: String,
) {
  var sortTab by remember { mutableStateOf(RankingSortTab.ALL_TIME) }

  LazyColumn(
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = Modifier.fillMaxSize().background(PureBlack),
  ) {
    item {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = "LEADERBOARD",
          style = MaterialTheme.typography.displayMedium,
          color = NeonVioletBright,
          textAlign = TextAlign.Center,
        )
        Text(
          text = "Top Ranked Players & Season Champions",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
          textAlign = TextAlign.Center,
        )
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(50),
        color = ArenaCard,
        border = BorderStroke(1.dp, ArenaBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(4.dp).fillMaxWidth(),
        ) {
          RankingSortTab.entries.forEach { tab ->
            val selected = sortTab == tab
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(50))
                .background(if (selected) DeepVioletContainer else Color.Transparent)
                .border(
                  width = if (selected) 1.dp else 0.dp,
                  color = if (selected) ElectricPurple else Color.Transparent,
                  shape = RoundedCornerShape(50),
                )
                .clickable { sortTab = tab }
                .testTag("ranking_tab_${tab.name}"),
            ) {
              Text(
                text = tab.label,
                style = MaterialTheme.typography.labelLarge.copy(
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) NeonVioletBright else TextSecondary,
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    when (leaderboardState) {
      UiState.Loading -> {
        item {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(32.dp)) {
            CircularProgressIndicator(color = ElectricPurple)
          }
        }
      }
      is UiState.Error -> {
        item { ErrorStateBanner(leaderboardState.message) }
      }
      is UiState.Success -> {
        val sorted = when (sortTab) {
          RankingSortTab.ALL_TIME -> leaderboardState.data.sortedWith(
            compareByDescending<LeaderboardEntry> { it.totalWonPkr }
              .thenByDescending { it.totalKills }
              .thenByDescending { it.matchesPlayed },
          )
          RankingSortTab.TOP_KILLS -> leaderboardState.data.sortedWith(
            compareByDescending<LeaderboardEntry> { it.totalKills }
              .thenByDescending { it.totalWonPkr }
              .thenByDescending { it.matchesPlayed },
          )
        }

        if (sorted.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Rounded.EmojiEvents,
              title = "No Rankings Yet",
              subtitle = "Play tournaments and earn kills or PKR prizes to climb the leaderboard.",
            )
          }
        } else {
          // Top 3 Podium
          item {
            Row(
              verticalAlignment = Alignment.Bottom,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            ) {
              PodiumCard(
                entry = sorted.getOrNull(1),
                rank = 2,
                accentColor = SilverMedal,
                sortTab = sortTab,
                heightDp = 196,
                modifier = Modifier.weight(1f),
              )
              PodiumCard(
                entry = sorted.getOrNull(0),
                rank = 1,
                accentColor = TrophyGold,
                sortTab = sortTab,
                heightDp = 224,
                modifier = Modifier.weight(1.12f),
              )
              PodiumCard(
                entry = sorted.getOrNull(2),
                rank = 3,
                accentColor = BronzeMedal,
                sortTab = sortTab,
                heightDp = 186,
                modifier = Modifier.weight(1f),
              )
            }
          }

          // Remaining Ranked Rows (#4+)
          val rest = sorted.drop(3)
          itemsIndexed(rest, key = { _, entry -> entry.userId }) { index, entry ->
            RankedRowCard(
              rank = index + 4,
              entry = entry,
              sortTab = sortTab,
              isMe = entry.userId == currentUserId,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PodiumCard(
  entry: LeaderboardEntry?,
  rank: Int,
  accentColor: Color,
  sortTab: RankingSortTab,
  heightDp: Int,
  modifier: Modifier = Modifier,
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (rank == 1) TrophyGoldContainer.copy(alpha = 0.42f) else ArenaCard,
    ),
    border = BorderStroke(
      width = if (rank == 1) 1.5.dp else 1.dp,
      color = if (entry != null) accentColor.copy(alpha = 0.7f) else ArenaBorder,
    ),
    modifier = modifier.height(heightDp.dp),
  ) {
    if (entry == null) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().padding(10.dp),
      ) {
        Text("#$rank", style = MaterialTheme.typography.headlineMedium, color = TextSecondary)
        Spacer(Modifier.height(4.dp))
        Text("Open", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
      }
    } else {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 12.dp),
      ) {
        Icon(
          imageVector = when (rank) {
            1 -> Icons.Rounded.Star
            2 -> Icons.Rounded.WorkspacePremium
            else -> Icons.Rounded.MilitaryTech
          },
          contentDescription = "Rank $rank",
          tint = accentColor,
          modifier = Modifier.size(if (rank == 1) 26.dp else 22.dp),
        )
        PlayerAvatar(
          name = entry.displayName,
          photoUrl = entry.photoUrl,
          sizeDp = if (rank == 1) 58 else 48,
          borderColor = accentColor,
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "LVL ${entry.levelNumber}",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = CyberBlue,
            maxLines = 1,
          )
          Text(
            text = entry.displayName,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = if (rank == 1) TrophyGold else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
          )
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = ArenaCardElevated,
          border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
        ) {
          Text(
            text = when (sortTab) {
              RankingSortTab.ALL_TIME -> formatPkrCompact(entry.totalWonPkr)
              RankingSortTab.TOP_KILLS -> "${entry.totalKills} Kills"
            },
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (rank == 1) TrophyGold else TextPrimary,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
        Text(
          text = "#$rank",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = accentColor,
        )
      }
    }
  }
}

@Composable
private fun RankedRowCard(
  rank: Int,
  entry: LeaderboardEntry,
  sortTab: RankingSortTab,
  isMe: Boolean,
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = if (isMe) DeepVioletContainer else ArenaCard),
    border = BorderStroke(1.dp, if (isMe) ElectricPurple else ArenaBorder),
    modifier = Modifier.fillMaxWidth().testTag("rank_row_$rank"),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
      Text(
        text = "#$rank",
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = NeonVioletBright,
        modifier = Modifier.width(38.dp),
      )
      PlayerAvatar(
        name = entry.displayName,
        photoUrl = entry.photoUrl,
        sizeDp = 42,
        borderColor = ElectricPurple,
      )
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = if (isMe) "${entry.displayName} (You)" else entry.displayName,
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "LVL ${entry.levelNumber} • ${entry.matchesPlayed} matches",
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
          maxLines = 1,
        )
      }
      Spacer(Modifier.width(8.dp))
      Surface(
        shape = RoundedCornerShape(50),
        color = ArenaCardElevated,
        border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.5f)),
      ) {
        Text(
          text = when (sortTab) {
            RankingSortTab.ALL_TIME -> formatPkrCompact(entry.totalWonPkr)
            RankingSortTab.TOP_KILLS -> "${entry.totalKills} Kills"
          },
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = TrophyGold,
          maxLines = 1,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
      }
    }
  }
}

@Composable
private fun PlayerAvatar(
  name: String,
  photoUrl: String,
  sizeDp: Int,
  borderColor: Color,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier = Modifier
      .size(sizeDp.dp)
      .clip(CircleShape)
      .background(DeepVioletContainer)
      .border(2.dp, borderColor, CircleShape),
  ) {
    if (photoUrl.isNotBlank()) {
      AsyncImage(
        model = photoUrl,
        contentDescription = name,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "P"
      Text(
        text = initial,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = NeonVioletBright,
      )
    }
  }
}
