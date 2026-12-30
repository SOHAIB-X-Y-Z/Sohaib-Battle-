package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ChatMessageType
import com.example.data.SupportChat
import com.example.data.UiState
import com.example.data.formatTimestamp
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.StatusPill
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
import com.example.ui.theme.PlasmaEmerald
import com.example.ui.theme.PlasmaEmeraldContainer
import com.example.ui.theme.PureBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold

@Composable
fun AdminChatsSection(
  chatsState: UiState<List<SupportChat>>,
  busy: Boolean,
  onOpenChat: (SupportChat) -> Unit,
  onConfirmReadSuccessfully: (userId: String) -> Unit,
) {
  var subTab by remember { mutableIntStateOf(0) } // 0 = All Chats, 1 = Unread Chats, 2 = Read Chats
  var searchQuery by remember { mutableStateOf("") }
  var confirmReadTarget by remember { mutableStateOf<SupportChat?>(null) }

  val allChats = (chatsState as? UiState.Success)?.data.orEmpty()
  val unreadChats = remember(allChats) { allChats.filter { it.unreadByAdmin } }
  val readChats = remember(allChats) { allChats.filter { !it.unreadByAdmin } }
  val baseList = when (subTab) {
    1 -> unreadChats
    2 -> readChats
    else -> allChats
  }
  val displayed = remember(baseList, searchQuery) {
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) baseList
    else baseList.filter {
      it.displayName.lowercase().contains(q) ||
        it.email.lowercase().contains(q) ||
        it.lastMessageText.lowercase().contains(q)
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    // Segmented All / Unread control
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = ArenaCard,
      border = BorderStroke(1.dp, ArenaBorder),
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 16.dp, end = 16.dp, top = 12.dp),
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(5.dp),
      ) {
        ChatFilterTabPill(
          label = "All (${allChats.size})",
          selected = subTab == 0,
          tag = "admin_chats_all_tab",
          onClick = { subTab = 0 },
          modifier = Modifier.weight(1f),
        )
        ChatFilterTabPill(
          label = "Unread (${unreadChats.size})",
          selected = subTab == 1,
          highlightBadge = unreadChats.isNotEmpty(),
          tag = "admin_chats_unread_tab",
          onClick = { subTab = 1 },
          modifier = Modifier.weight(1f),
        )
        ChatFilterTabPill(
          label = "Read (${readChats.size})",
          selected = subTab == 2,
          tag = "admin_chats_read_tab",
          onClick = { subTab = 2 },
          modifier = Modifier.weight(1f),
        )
      }
    }

    // Inline player search bar
    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it.take(60) },
      placeholder = { Text("Search player name or email…", color = TextMuted) },
      leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonVioletBright) },
      trailingIcon = {
        if (searchQuery.isNotEmpty()) {
          IconButton(onClick = { searchQuery = "" }) {
            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = TextSecondary)
          }
        }
      },
      singleLine = true,
      colors = purpleFieldColors(),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp)
        .testTag("admin_chats_search_input"),
    )

    when (chatsState) {
      is UiState.Loading -> {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
          CircularProgressIndicator(color = ElectricPurple)
        }
      }
      is UiState.Error -> {
        Box(modifier = Modifier.padding(16.dp)) {
          ErrorStateBanner(chatsState.message)
        }
      }
      is UiState.Success -> {
        if (displayed.isEmpty()) {
          Box(modifier = Modifier.padding(16.dp)) {
            EmptyStateCard(
              icon = if (subTab == 1) Icons.Rounded.MarkChatUnread else Icons.Rounded.Chat,
              title = when {
                searchQuery.isNotBlank() -> "No Matching Players"
                subTab == 1 -> "All Chats Read"
                subTab == 2 -> "No Read Chats Yet"
                else -> "No User Chats Yet"
              },
              subtitle = when {
                searchQuery.isNotBlank() -> "Try a different player name or email address."
                subTab == 1 -> "Every user chat box has been confirmed Read Successfully."
                subTab == 2 -> "Confirm a chat as Read Successfully to see it listed here."
                else -> "Whenever a new player creates an account, their chat box appears here automatically."
              },
            )
          }
        } else {
          LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            items(displayed, key = { it.userId }) { chat ->
              UserChatBoxCard(
                chat = chat,
                busy = busy,
                onOpen = { onOpenChat(chat) },
                onReadSuccessClick = { confirmReadTarget = chat },
              )
            }
            item { Spacer(Modifier.height(18.dp)) }
          }
        }
      }
    }
  }

  // Per-user confirmation dialog (Cancel / Confirm)
  confirmReadTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { confirmReadTarget = null },
      containerColor = CosmicSurface,
      titleContentColor = TextPrimary,
      textContentColor = TextSecondary,
      title = { Text("Read Successfully?") },
      text = {
        Text(
          "Confirm marking ${target.displayName.ifBlank { target.email }}'s chat as read. It will be removed from the Unread tab and kept in the All Chats tab.",
        )
      },
      dismissButton = {
        OutlinedButton(
          onClick = { confirmReadTarget = null },
          border = BorderStroke(1.dp, ArenaBorder),
          modifier = Modifier.height(48.dp).testTag("admin_chat_read_cancel_button"),
        ) {
          Text("Cancel", color = TextSecondary)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            confirmReadTarget = null
            onConfirmReadSuccessfully(target.userId)
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = PlasmaEmerald,
            contentColor = Color(0xFF041F14),
          ),
          modifier = Modifier.height(48.dp).testTag("admin_chat_read_confirm_button"),
        ) {
          Text("Confirm", fontWeight = FontWeight.Bold)
        }
      },
    )
  }
}

@Composable
private fun ChatFilterTabPill(
  label: String,
  selected: Boolean,
  highlightBadge: Boolean = false,
  tag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    color = Color.Transparent,
    border = if (!selected && highlightBadge) BorderStroke(1.dp, MagentaAccent.copy(alpha = 0.7f)) else null,
    modifier = modifier
      .height(48.dp)
      .clip(RoundedCornerShape(12.dp))
      .background(
        if (selected) {
          Brush.horizontalGradient(listOf(ElectricPurple, MagentaAccent))
        } else {
          Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
        },
      )
      .testTag(tag),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = if (selected) TextPrimary else if (highlightBadge) MagentaAccent else TextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun UserChatBoxCard(
  chat: SupportChat,
  busy: Boolean,
  onOpen: () -> Unit,
  onReadSuccessClick: () -> Unit,
) {
  val isUnread = chat.unreadByAdmin
  Card(
    onClick = onOpen,
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaCard),
    border = BorderStroke(
      width = if (isUnread) 1.5.dp else 1.dp,
      color = if (isUnread) ArenaBorderGlow else ArenaBorder,
    ),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("admin_chat_box_${chat.userId}"),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      if (isUnread) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(2.5.dp)
            .background(Brush.horizontalGradient(listOf(MagentaAccent, ElectricPurple, Color.Transparent))),
        )
      }

      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(14.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(modifier = Modifier.size(48.dp)) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(DeepVioletContainer)
                .border(1.5.dp, if (isUnread) MagentaAccent else ArenaBorder, CircleShape),
            ) {
              if (chat.photoUrl.isNotBlank()) {
                AsyncImage(
                  model = chat.photoUrl,
                  contentDescription = chat.displayName,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize().clip(CircleShape),
                )
              } else {
                Text(
                  text = chat.displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "P",
                  style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                  color = NeonVioletBright,
                )
              }
            }
            if (isUnread) {
              Box(
                modifier = Modifier
                  .align(Alignment.BottomEnd)
                  .size(13.dp)
                  .clip(CircleShape)
                  .background(MagentaAccent)
                  .border(2.dp, PureBlack, CircleShape),
              )
            }
          }

          Spacer(Modifier.width(12.dp))

          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = chat.displayName.ifBlank { "Player" },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Spacer(Modifier.width(6.dp))
              StatusPill(
                text = if (isUnread) {
                  if (chat.unreadCountAdmin > 1L) "Unread (${chat.unreadCountAdmin})" else "Unread"
                } else {
                  "Read"
                },
                containerColor = if (isUnread) DeepVioletContainer else PlasmaEmeraldContainer,
                contentColor = if (isUnread) MagentaAccent else PlasmaEmerald,
                showDot = isUnread,
              )
            }

            Text(
              text = chat.email,
              style = MaterialTheme.typography.bodySmall,
              color = CyberBlue,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
              when (chat.lastMessageTypeEnum) {
                ChatMessageType.PHOTO -> {
                  Icon(Icons.Rounded.Image, contentDescription = null, tint = CyberBlue, modifier = Modifier.size(14.dp))
                  Spacer(Modifier.width(4.dp))
                }
                ChatMessageType.FILE -> {
                  Icon(Icons.Rounded.Description, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(14.dp))
                  Spacer(Modifier.width(4.dp))
                }
                ChatMessageType.VIDEO -> {
                  Icon(Icons.Rounded.Videocam, contentDescription = null, tint = MagentaAccent, modifier = Modifier.size(14.dp))
                  Spacer(Modifier.width(4.dp))
                }
                ChatMessageType.TEXT -> Unit
              }
              Text(
                text = chat.lastMessageText.ifBlank { "Tap to open chat" },
                style = MaterialTheme.typography.bodySmall,
                color = if (isUnread) TextPrimary else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }

        HorizontalDivider(color = ArenaBorder.copy(alpha = 0.5f))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = formatTimestamp(chat.updatedAt),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
          )

          if (isUnread) {
            Button(
              onClick = onReadSuccessClick,
              enabled = !busy,
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = PlasmaEmerald,
                contentColor = Color(0xFF041F14),
              ),
              modifier = Modifier
                .height(48.dp)
                .testTag("read_success_button_${chat.userId}"),
            ) {
              Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Read Successfully", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1)
            }
          } else {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = ArenaCardElevated,
              border = BorderStroke(1.dp, ArenaBorder),
              modifier = Modifier.height(34.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp),
              ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = PlasmaEmerald, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Read", style = MaterialTheme.typography.labelSmall, color = PlasmaEmerald)
              }
            }
          }
        }
      }
    }
  }
}
