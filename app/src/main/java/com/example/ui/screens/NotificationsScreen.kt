package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Notifications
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppNotification
import com.example.data.NotificationCategory
import com.example.data.UiState
import com.example.data.formatTimeOnly
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.HeaderCircleIconButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.DeepVioletContainer
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.MagentaAccent
import com.example.ui.theme.NeonVioletBright
import com.example.ui.theme.PlasmaEmerald
import com.example.ui.theme.PlasmaEmeraldContainer
import com.example.ui.theme.PureBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold

@Composable
fun NotificationsScreen(
  notificationsState: UiState<List<AppNotification>>,
  readIds: Set<String>,
  onMarkRead: (String) -> Unit,
  onMarkAllRead: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  var selectedFilter by remember { mutableStateOf<NotificationCategory?>(null) }
  val allAlerts = (notificationsState as? UiState.Success)?.data.orEmpty()
  val unreadCount = remember(allAlerts, readIds) { allAlerts.count { it.id !in readIds } }

  LazyColumn(
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    modifier = Modifier.fillMaxSize().background(PureBlack),
  ) {
    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          HeaderCircleIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            onClick = onBack,
            modifier = Modifier.testTag("notifications_back_button"),
          )
          Spacer(Modifier.width(10.dp))
          Column {
            Text(
              text = "Notification Center",
              style = MaterialTheme.typography.headlineMedium,
              color = TextPrimary,
              maxLines = 1,
            )
            Text(
              text = "$unreadCount Unread • ${allAlerts.size} Total Alerts",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
          }
        }
        Surface(
          onClick = onMarkAllRead,
          shape = RoundedCornerShape(50),
          color = ArenaCard,
          border = BorderStroke(1.dp, ElectricPurple),
          modifier = Modifier.height(40.dp).testTag("notifications_read_all_button"),
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
            Text(
              text = "Read All",
              style = MaterialTheme.typography.labelLarge,
              color = NeonVioletBright,
              maxLines = 1,
            )
          }
        }
      }
    }

    // Category filter pills
    item {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        FilterPillButton(
          label = "All",
          selected = selectedFilter == null,
          onClick = { selectedFilter = null },
          modifier = Modifier.weight(1f),
        )
        NotificationCategory.entries.forEach { cat ->
          FilterPillButton(
            label = cat.label,
            selected = selectedFilter == cat,
            onClick = { selectedFilter = cat },
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    when (notificationsState) {
      UiState.Loading -> {
        item {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(32.dp)) {
            CircularProgressIndicator(color = ElectricPurple)
          }
        }
      }
      is UiState.Error -> {
        item { ErrorStateBanner(notificationsState.message) }
      }
      is UiState.Success -> {
        val filtered = if (selectedFilter == null) {
          allAlerts
        } else {
          allAlerts.filter { it.categoryEnum == selectedFilter }
        }
        if (filtered.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Rounded.Notifications,
              title = "No Alerts Yet",
              subtitle = "Live tournament announcements, wallet updates, and admin notices will appear here.",
            )
          }
        } else {
          items(filtered, key = { it.id }) { alert ->
            val unread = alert.id !in readIds
            NotificationCard(
              alert = alert,
              unread = unread,
              onClick = { onMarkRead(alert.id) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun FilterPillButton(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier
      .height(48.dp)
      .clip(RoundedCornerShape(50))
      .background(if (selected) ElectricPurple else ArenaCard)
      .border(1.dp, if (selected) NeonVioletBright else ArenaBorder, RoundedCornerShape(50))
      .clickable(onClick = onClick)
      .testTag("notif_filter_$label"),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = if (selected) TextPrimary else TextSecondary,
      maxLines = 1,
    )
  }
}

@Composable
private fun NotificationCard(
  alert: AppNotification,
  unread: Boolean,
  onClick: () -> Unit,
) {
  val (containerColor, contentColor) = when (alert.categoryEnum) {
    NotificationCategory.MATCH -> DeepVioletContainer to NeonVioletBright
    NotificationCategory.WALLET -> PlasmaEmeraldContainer to PlasmaEmerald
    NotificationCategory.ADMIN -> ArenaCard to TrophyGold
  }

  Card(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaCard),
    border = BorderStroke(
      width = if (unread) 1.5.dp else 1.dp,
      color = if (unread) ElectricPurple else ArenaBorder,
    ),
    modifier = Modifier.fillMaxWidth().testTag("notification_card_${alert.id}"),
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
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Campaign,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(6.dp))
          StatusPill(
            text = alert.categoryEnum.label,
            containerColor = containerColor,
            contentColor = contentColor,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = formatTimeOnly(alert.createdAt),
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
          )
          if (unread) {
            Spacer(Modifier.width(8.dp))
            Box(
              modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(MagentaAccent),
            )
          }
        }
      }
      Text(
        text = alert.title,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = TextPrimary,
      )
      Text(
        text = alert.body,
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )
    }
  }
}
