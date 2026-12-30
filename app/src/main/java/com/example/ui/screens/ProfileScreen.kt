package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatPkr
import com.example.ui.components.PurpleActionButton
import com.example.ui.components.SohaibLogoBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.purpleFieldColors
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaBorderGlow
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.DeepVioletContainer
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.MagentaAccent
import com.example.ui.theme.NeonVioletBright
import com.example.ui.theme.PlasmaCrimson
import com.example.ui.theme.PlasmaEmerald
import com.example.ui.theme.PureBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold

@Composable
fun ProfileScreen(
  profileState: UiState<UserProfile?>,
  isAdmin: Boolean,
  pendingRequestsCount: Int,
  unreadNotificationsCount: Int,
  busy: Boolean,
  onSaveProfile: (displayName: String, ffIgn: String, ffUid: String) -> Unit,
  onOpenNotifications: () -> Unit,
  onOpenHistory: () -> Unit,
  onOpenAdmin: () -> Unit,
  onSignOut: () -> Unit,
) {
  val profile = (profileState as? UiState.Success)?.data
  var displayName by remember { mutableStateOf("") }
  var ffIgn by remember { mutableStateOf("") }
  var ffUid by remember { mutableStateOf("") }

  LaunchedEffect(profile?.userId, profile?.displayName, profile?.ffIgn, profile?.ffUid) {
    if (profile != null) {
      displayName = profile.displayName
      ffIgn = profile.ffIgn
      ffUid = profile.ffUid
    }
  }

  LazyColumn(
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = Modifier.fillMaxSize().background(PureBlack),
  ) {
    // Profile Header Card
    item {
      Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaCard),
        border = BorderStroke(1.dp, ArenaBorderGlow.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(18.dp),
        ) {
          Box(modifier = Modifier.size(68.dp)) {
            if (!profile?.photoUrl.isNullOrBlank()) {
              AsyncImage(
                model = profile!!.photoUrl,
                contentDescription = stringResource(R.string.cd_player_avatar),
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(68.dp).clip(CircleShape),
              )
            } else {
              SohaibLogoBadge(size = 68.dp)
            }
          }
          Spacer(Modifier.width(14.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = profile?.displayName?.ifBlank { "Player" } ?: "Loading...",
              style = MaterialTheme.typography.headlineMedium,
              color = TextPrimary,
            )
            Text(
              text = profile?.email.orEmpty(),
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
            Spacer(Modifier.height(6.dp))
            StatusPill(
              text = if (isAdmin) "Organizer" else "Player",
              containerColor = DeepVioletContainer,
              contentColor = if (isAdmin) TrophyGold else NeonVioletBright,
            )
          }
        }
      }
    }

    // Career Stats
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        StatCard(
          icon = Icons.Rounded.SportsEsports,
          label = "Matches",
          value = "${profile?.matchesPlayed ?: 0L}",
          tint = NeonVioletBright,
          modifier = Modifier.weight(1f),
        )
        StatCard(
          icon = Icons.Rounded.LocalFireDepartment,
          label = "Kills",
          value = "${profile?.totalKills ?: 0L}",
          tint = CyberBlue,
          modifier = Modifier.weight(1f),
        )
        StatCard(
          icon = Icons.Rounded.EmojiEvents,
          label = "Won",
          value = formatPkr(profile?.totalWonPkr ?: 0L),
          tint = TrophyGold,
          modifier = Modifier.weight(1.25f),
        )
      }
    }

    // Quick Shortcuts
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        ShortcutCard(
          icon = Icons.Rounded.Notifications,
          title = "Alerts",
          badge = if (unreadNotificationsCount > 0) "$unreadNotificationsCount new" else null,
          tint = MagentaAccent,
          onClick = onOpenNotifications,
          modifier = Modifier.weight(1f).testTag("profile_notifications_button"),
        )
        ShortcutCard(
          icon = Icons.Rounded.History,
          title = "Transactions",
          badge = null,
          tint = ElectricPurple,
          onClick = onOpenHistory,
          modifier = Modifier.weight(1f).testTag("profile_history_button"),
        )
      }
    }

    // Admin Console Entry (Only visible for verified admin emails)
    if (isAdmin) {
      item {
        Card(
          onClick = onOpenAdmin,
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = DeepVioletContainer),
          border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.65f)),
          modifier = Modifier.fillMaxWidth().testTag("open_admin_console_card"),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(stringResource(R.string.admin_console), style = MaterialTheme.typography.titleLarge, color = TrophyGold)
              Text(
                text = "Host cups, alerts, wallet & support chats",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
              )
            }
            if (pendingRequestsCount > 0) {
              StatusPill("$pendingRequestsCount new", TrophyGold, Color(0xFF1A1200))
            }
          }
        }
      }
    }

    // Free Fire ID Form
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaCard),
        border = BorderStroke(1.dp, ArenaBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text("FREE FIRE PROFILE", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
          Text(
            text = "Saved directly to Firebase cloud (no local storage)",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
          Spacer(Modifier.height(12.dp))
          OutlinedTextField(
            value = displayName,
            onValueChange = { if (it.length <= 60) displayName = it },
            label = { Text("Display Name") },
            singleLine = true,
            colors = purpleFieldColors(),
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(Modifier.height(10.dp))
          OutlinedTextField(
            value = ffIgn,
            onValueChange = { if (it.length <= 32) ffIgn = it },
            label = { Text("Free Fire IGN") },
            singleLine = true,
            colors = purpleFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("profile_ign_input"),
          )
          Spacer(Modifier.height(10.dp))
          OutlinedTextField(
            value = ffUid,
            onValueChange = { text -> ffUid = text.filter { it.isDigit() }.take(20) },
            label = { Text("Free Fire UID") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = purpleFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("profile_uid_input"),
          )
          Spacer(Modifier.height(14.dp))
          PurpleActionButton(
            text = "Save Free Fire Details",
            onClick = { onSaveProfile(displayName, ffIgn, ffUid) },
            loading = busy,
            enabled = displayName.isNotBlank(),
            modifier = Modifier.fillMaxWidth().testTag("save_profile_button"),
          )
        }
      }
    }

    // Cloud Status Badge
    item {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = ArenaCard,
        border = BorderStroke(1.dp, PlasmaEmerald.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
          Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = PlasmaEmerald, modifier = Modifier.size(20.dp))
          Spacer(Modifier.width(10.dp))
          Text(
            text = stringResource(R.string.no_local_storage_badge),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
        }
      }
    }

    // Sign Out
    item {
      OutlinedButton(
        onClick = onSignOut,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, PlasmaCrimson.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button"),
      ) {
        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = PlasmaCrimson, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.sign_out), color = PlasmaCrimson)
      }
    }
  }
}

@Composable
private fun ShortcutCard(
  icon: ImageVector,
  title: String,
  badge: String?,
  tint: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaCard),
    border = BorderStroke(1.dp, ArenaBorder),
    modifier = modifier,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier.fillMaxWidth().padding(14.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1)
      }
      if (badge != null) {
        StatusPill(badge, DeepVioletContainer, NeonVioletBright)
      }
    }
  }
}

@Composable
private fun StatCard(
  icon: ImageVector,
  label: String,
  value: String,
  tint: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaCard),
    border = BorderStroke(1.dp, ArenaBorder),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
      Spacer(Modifier.height(6.dp))
      Text(value, style = MaterialTheme.typography.titleLarge, color = tint, maxLines = 1)
      Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
  }
}
