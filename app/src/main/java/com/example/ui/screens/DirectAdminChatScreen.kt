package com.example.ui.screens

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ChatMediaHelper
import com.example.data.ChatMessage
import com.example.data.ChatMessageType
import com.example.data.ChatSenderRole
import com.example.data.PreparedAttachment
import com.example.data.UiState
import com.example.data.formatFileSize
import com.example.data.formatTimeOnly
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.SohaibLogoBadge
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
import com.example.ui.theme.PlasmaCrimson
import com.example.ui.theme.PlasmaEmerald
import com.example.ui.theme.PlasmaEmeraldContainer
import com.example.ui.theme.PureBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold
import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Composable
fun DirectAdminChatScreen(
  chatUserId: String,
  headerTitle: String,
  headerSubtitle: String,
  isAdminViewer: Boolean,
  unreadByAdmin: Boolean = false,
  isBottomBarVisible: Boolean = false,
  busy: Boolean,
  messagesFlow: Flow<UiState<List<ChatMessage>>>,
  onSendMessage: (text: String, attachment: PreparedAttachment?, onDone: () -> Unit) -> Unit,
  onLoadVideoBytes: suspend (messageId: String) -> Result<ByteArray>,
  onMarkReadByUser: (() -> Unit)? = null,
  onConfirmReadByAdmin: (() -> Unit)? = null,
  onBack: (() -> Unit)? = null,
) {
  if (onBack != null) {
    BackHandler(onBack = onBack)
  }

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val messagesState by messagesFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
  val listState = rememberLazyListState()

  var draftText by remember { mutableStateOf("") }
  var pendingAttachment by remember { mutableStateOf<PreparedAttachment?>(null) }
  var preparingMedia by remember { mutableStateOf(false) }
  var attachError by remember { mutableStateOf<String?>(null) }
  var showReadConfirmDialog by remember { mutableStateOf(false) }
  var fullscreenPhoto by remember { mutableStateOf<ChatMessage?>(null) }
  var viewingFile by remember { mutableStateOf<ChatMessage?>(null) }
  var playingVideo by remember { mutableStateOf<ChatMessage?>(null) }

  // Clear player's unread indicator when they view their chat thread.
  LaunchedEffect(chatUserId, isAdminViewer) {
    if (!isAdminViewer) {
      onMarkReadByUser?.invoke()
    }
  }

  val messageCount = (messagesState as? UiState.Success)?.data?.size ?: 0
  LaunchedEffect(messageCount) {
    if (messageCount > 0) {
      listState.animateScrollToItem(messageCount - 1)
    }
  }

  val photoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri: Uri? ->
    if (uri == null) return@rememberLauncherForActivityResult
    scope.launch {
      preparingMedia = true
      attachError = null
      ChatMediaHelper.preparePhoto(context, uri)
        .onSuccess { pendingAttachment = it }
        .onFailure { attachError = it.localizedMessage ?: "Failed to attach photo." }
      preparingMedia = false
    }
  }

  val videoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri: Uri? ->
    if (uri == null) return@rememberLauncherForActivityResult
    scope.launch {
      preparingMedia = true
      attachError = null
      ChatMediaHelper.prepareVideo(context, uri)
        .onSuccess { pendingAttachment = it }
        .onFailure { attachError = it.localizedMessage ?: "Failed to attach video (max 4 MB)." }
      preparingMedia = false
    }
  }

  val filePicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri: Uri? ->
    if (uri == null) return@rememberLauncherForActivityResult
    scope.launch {
      preparingMedia = true
      attachError = null
      ChatMediaHelper.prepareFile(context, uri)
        .onSuccess { pendingAttachment = it }
        .onFailure { attachError = it.localizedMessage ?: "Failed to attach file (max 480 KB)." }
      preparingMedia = false
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(PureBlack)
      .padding(bottom = if (isBottomBarVisible) 90.dp else 0.dp),
  ) {
    // Header
    Surface(
      color = CosmicSurface,
      border = BorderStroke(1.dp, ArenaBorder),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = if (onBack != null) 6.dp else 14.dp, vertical = 10.dp),
      ) {
        if (onBack != null) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.cd_back),
              tint = TextPrimary,
            )
          }
        } else {
          SohaibLogoBadge(size = 42.dp)
          Spacer(Modifier.width(10.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = headerTitle,
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              color = TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (!isAdminViewer) {
              Spacer(Modifier.width(6.dp))
              StatusPill(
                text = "Direct",
                containerColor = DeepVioletContainer,
                contentColor = NeonVioletBright,
                showDot = true,
              )
            }
          }
          Text(
            text = headerSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        if (isAdminViewer && onConfirmReadByAdmin != null) {
          if (unreadByAdmin) {
            Button(
              onClick = { showReadConfirmDialog = true },
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = PlasmaEmerald,
                contentColor = Color(0xFF041F14),
              ),
              modifier = Modifier
                .height(48.dp)
                .testTag("chat_header_read_success_button"),
            ) {
              Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Read OK", style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
          } else {
            StatusPill(
              text = "Read",
              containerColor = PlasmaEmeraldContainer,
              contentColor = PlasmaEmerald,
            )
          }
        }
      }
    }

    // Message list
    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      when (val state = messagesState) {
        UiState.Loading -> {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            CircularProgressIndicator(color = ElectricPurple)
          }
        }
        is UiState.Error -> {
          Box(modifier = Modifier.padding(16.dp)) {
            ErrorStateBanner(state.message)
          }
        }
        is UiState.Success -> {
          if (state.data.isEmpty()) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier.fillMaxSize().padding(20.dp),
            ) {
              EmptyStateCard(
                icon = Icons.Rounded.SupportAgent,
                title = if (isAdminViewer) "No Messages Yet" else "Direct Admin Chat",
                subtitle = if (isAdminViewer) {
                  "Send a reply, photo, text file, or video directly to this player."
                } else {
                  "Message the Sohaib Battle admin directly with text, payment photos, text files, or match videos."
                },
              )
            }
          } else {
            LazyColumn(
              state = listState,
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.fillMaxSize(),
            ) {
              items(state.data, key = { it.id }) { msg ->
                val isMine = if (isAdminViewer) {
                  msg.senderRoleEnum == ChatSenderRole.ADMIN
                } else {
                  msg.senderRoleEnum == ChatSenderRole.USER
                }
                ChatMessageBubble(
                  message = msg,
                  isMine = isMine,
                  onOpenPhoto = { fullscreenPhoto = msg },
                  onOpenFile = { viewingFile = msg },
                  onPlayVideo = { playingVideo = msg },
                )
              }
            }
          }
        }
      }
    }

    // Attachment error notice
    if (attachError != null) {
      Surface(
        color = ArenaCard,
        border = BorderStroke(1.dp, PlasmaCrimson.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
          Text(
            text = attachError.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = PlasmaCrimson,
            modifier = Modifier.weight(1f),
          )
          IconButton(onClick = { attachError = null }) {
            Icon(Icons.Rounded.Close, contentDescription = "Dismiss error", tint = TextSecondary, modifier = Modifier.size(18.dp))
          }
        }
      }
    }

    // Pending attachment preview
    pendingAttachment?.let { att ->
      PendingAttachmentBar(
        attachment = att,
        onClear = { pendingAttachment = null },
      )
    }

    // Preparing media progress indicator
    if (preparingMedia) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
          .fillMaxWidth()
          .background(CosmicSurface)
          .padding(horizontal = 16.dp, vertical = 8.dp),
      ) {
        CircularProgressIndicator(color = NeonVioletBright, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
        Text("Preparing attachment…", style = MaterialTheme.typography.bodySmall, color = NeonVioletBright)
      }
    }

    // Composer bar
    Surface(
      color = CosmicSurface,
      border = BorderStroke(1.dp, ArenaBorder),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
        // Quick attachment buttons row
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
        ) {
          AttachQuickButton(
            icon = Icons.Rounded.Image,
            label = "Photo",
            tint = CyberBlue,
            enabled = !busy && !preparingMedia,
            tag = "chat_attach_photo_button",
            onClick = {
              photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
          )
          AttachQuickButton(
            icon = Icons.Rounded.AttachFile,
            label = "File",
            tint = TrophyGold,
            enabled = !busy && !preparingMedia,
            tag = "chat_attach_file_button",
            onClick = {
              filePicker.launch(arrayOf("text/*", "application/json", "application/pdf", "*/*"))
            },
          )
          AttachQuickButton(
            icon = Icons.Rounded.Videocam,
            label = "Video",
            tint = MagentaAccent,
            enabled = !busy && !preparingMedia,
            tag = "chat_attach_video_button",
            onClick = {
              videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            },
          )
        }

        // Input + Send button
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          OutlinedTextField(
            value = draftText,
            onValueChange = { draftText = it.take(2000) },
            placeholder = {
              Text(
                text = if (isAdminViewer) "Type admin reply…" else "Message admin directly…",
                color = TextMuted,
              )
            },
            maxLines = 4,
            colors = purpleFieldColors(),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("chat_message_input"),
          )

          val canSend = !busy && !preparingMedia && (draftText.trim().isNotEmpty() || pendingAttachment != null)
          Surface(
            onClick = {
              if (!canSend) return@Surface
              val sendText = draftText
              val sendAtt = pendingAttachment
              onSendMessage(sendText, sendAtt) {
                draftText = ""
                pendingAttachment = null
              }
            },
            enabled = canSend,
            shape = CircleShape,
            color = if (canSend) ElectricPurple else ArenaCardElevated,
            modifier = Modifier
              .size(50.dp)
              .testTag("chat_send_button"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              if (busy) {
                CircularProgressIndicator(color = TextPrimary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
              } else {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.Send,
                  contentDescription = "Send message",
                  tint = if (canSend) TextPrimary else TextMuted,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }
        }
      }
    }
  }

  // Read Successfully confirmation dialog (Admin only)
  if (showReadConfirmDialog && onConfirmReadByAdmin != null) {
    AlertDialog(
      onDismissRequest = { showReadConfirmDialog = false },
      containerColor = CosmicSurface,
      titleContentColor = TextPrimary,
      textContentColor = TextSecondary,
      title = { Text("Mark Chat as Read Successfully?") },
      text = {
        Text("This will remove $headerTitle from the Unread tab and keep it in the All tab.")
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showReadConfirmDialog = false },
          border = BorderStroke(1.dp, ArenaBorder),
          modifier = Modifier.height(48.dp).testTag("chat_read_cancel_button"),
        ) {
          Text("Cancel", color = TextSecondary)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showReadConfirmDialog = false
            onConfirmReadByAdmin()
          },
          colors = ButtonDefaults.buttonColors(containerColor = PlasmaEmerald, contentColor = Color(0xFF041F14)),
          modifier = Modifier.height(48.dp).testTag("chat_read_confirm_button"),
        ) {
          Text("Confirm")
        }
      },
    )
  }

  // Fullscreen photo viewer
  fullscreenPhoto?.let { msg ->
    val bmp = remember(msg.mediaData) { ChatMediaHelper.decodeBase64Bitmap(msg.mediaData) }
    Dialog(
      onDismissRequest = { fullscreenPhoto = null },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .fillMaxSize()
          .background(PureBlack.copy(alpha = 0.96f))
          .padding(16.dp),
      ) {
        if (bmp != null) {
          Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = msg.fileName.ifBlank { "Chat photo" },
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Text("Unable to display photo.", color = TextSecondary)
        }
        IconButton(
          onClick = { fullscreenPhoto = null },
          modifier = Modifier.align(Alignment.TopEnd).background(ArenaCard, CircleShape),
        ) {
          Icon(Icons.Rounded.Close, contentDescription = "Close photo", tint = TextPrimary)
        }
      }
    }
  }

  // File content viewer
  viewingFile?.let { msg ->
    val isTextFile = remember(msg.mimeType, msg.fileName) {
      ChatMediaHelper.isTextMimeOrName(msg.mimeType, msg.fileName)
    }
    val decodedText = remember(msg.mediaData, isTextFile) {
      if (isTextFile) ChatMediaHelper.decodeBase64Utf8(msg.mediaData) else ""
    }
    AlertDialog(
      onDismissRequest = { viewingFile = null },
      containerColor = CosmicSurface,
      titleContentColor = TextPrimary,
      textContentColor = TextPrimary,
      title = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Rounded.Description, contentDescription = null, tint = TrophyGold)
          Spacer(Modifier.width(8.dp))
          Text(
            text = msg.fileName.ifBlank { "Attachment" },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      },
      text = {
        Column(modifier = Modifier.heightIn(max = 360.dp)) {
          Text(
            text = "${msg.mimeType.ifBlank { "file" }} • ${formatFileSize(msg.fileSizeBytes)}",
            style = MaterialTheme.typography.labelSmall,
            color = CyberBlue,
          )
          Spacer(Modifier.height(10.dp))
          if (isTextFile && decodedText.isNotBlank()) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = ArenaCard,
              border = BorderStroke(1.dp, ArenaBorder),
              modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            ) {
              Text(
                text = decodedText,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = TextPrimary,
                modifier = Modifier.padding(12.dp),
              )
            }
          } else {
            Text(
              text = "Stored securely in Firebase Firestore (${formatFileSize(msg.fileSizeBytes)}).",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { viewingFile = null }) {
          Text("Close", color = NeonVioletBright)
        }
      },
    )
  }

  // Video player modal (downloads chunks from Firestore, plays, deletes temp file on dismiss)
  playingVideo?.let { msg ->
    VideoPlaybackDialog(
      message = msg,
      onLoadBytes = { onLoadVideoBytes(msg.id) },
      onDismiss = { playingVideo = null },
    )
  }
}

@Composable
private fun AttachQuickButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  tint: Color,
  enabled: Boolean,
  tag: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(50),
    color = ArenaCard,
    border = BorderStroke(1.dp, tint.copy(alpha = if (enabled) 0.55f else 0.2f)),
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .height(36.dp)
      .testTag(tag),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 12.dp),
    ) {
      Icon(icon, contentDescription = null, tint = if (enabled) tint else TextMuted, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(5.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = if (enabled) TextPrimary else TextMuted,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun PendingAttachmentBar(
  attachment: PreparedAttachment,
  onClear: () -> Unit,
) {
  Surface(
    color = DeepVioletContainer,
    border = BorderStroke(1.dp, ArenaBorderGlow),
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
      val previewBmp = remember(attachment.mediaData, attachment.thumbnailData, attachment.type) {
        when (attachment.type) {
          ChatMessageType.PHOTO -> ChatMediaHelper.decodeBase64Bitmap(attachment.mediaData)
          ChatMessageType.VIDEO -> ChatMediaHelper.decodeBase64Bitmap(attachment.thumbnailData)
          else -> null
        }
      }
      if (previewBmp != null) {
        Image(
          bitmap = previewBmp.asImageBitmap(),
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)),
        )
      } else {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.InsertDriveFile,
          contentDescription = null,
          tint = TrophyGold,
          modifier = Modifier.size(28.dp),
        )
      }
      Spacer(Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = attachment.fileName,
          style = MaterialTheme.typography.labelLarge,
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${attachment.type.label} • ${formatFileSize(attachment.fileSizeBytes)}",
          style = MaterialTheme.typography.labelSmall,
          color = NeonVioletBright,
        )
      }
      IconButton(onClick = onClear) {
        Icon(Icons.Rounded.Close, contentDescription = "Remove attachment", tint = TextPrimary, modifier = Modifier.size(18.dp))
      }
    }
  }
}

@Composable
private fun ChatMessageBubble(
  message: ChatMessage,
  isMine: Boolean,
  onOpenPhoto: () -> Unit,
  onOpenFile: () -> Unit,
  onPlayVideo: () -> Unit,
) {
  val bubbleShape = RoundedCornerShape(
    topStart = 18.dp,
    topEnd = 18.dp,
    bottomStart = if (isMine) 18.dp else 4.dp,
    bottomEnd = if (isMine) 4.dp else 18.dp,
  )

  Row(
    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
      modifier = Modifier.widthIn(max = 290.dp),
    ) {
      if (!isMine) {
        Text(
          text = if (message.senderRoleEnum == ChatSenderRole.ADMIN) "Admin • ${message.senderName}" else message.senderName,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = if (message.senderRoleEnum == ChatSenderRole.ADMIN) TrophyGold else CyberBlue,
          modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
        )
      }

      Box(
        modifier = Modifier
          .clip(bubbleShape)
          .background(
            if (isMine) {
              Brush.linearGradient(listOf(ElectricPurple, MagentaAccent))
            } else {
              Brush.linearGradient(listOf(ArenaCardElevated, ArenaCard))
            },
          )
          .border(
            width = 1.dp,
            color = if (isMine) NeonVioletBright.copy(alpha = 0.5f) else ArenaBorder,
            shape = bubbleShape,
          )
          .padding(10.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          when (message.typeEnum) {
            ChatMessageType.PHOTO -> {
              val bmp = remember(message.mediaData) {
                ChatMediaHelper.decodeBase64Bitmap(message.mediaData)
              }
              if (bmp != null) {
                Image(
                  bitmap = bmp.asImageBitmap(),
                  contentDescription = message.fileName.ifBlank { "Photo attachment" },
                  contentScale = ContentScale.Crop,
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 220.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenPhoto),
                )
              } else {
                Text("[Photo unavailable]", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
              }
            }

            ChatMessageType.FILE -> {
              Surface(
                onClick = onOpenFile,
                shape = RoundedCornerShape(12.dp),
                color = PureBlack.copy(alpha = 0.32f),
                border = BorderStroke(1.dp, ArenaBorderGlow.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(10.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = null,
                    tint = TrophyGold,
                    modifier = Modifier.size(28.dp),
                  )
                  Spacer(Modifier.width(8.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = message.fileName.ifBlank { "Text file" },
                      style = MaterialTheme.typography.labelLarge,
                      color = TextPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "Tap to open • ${formatFileSize(message.fileSizeBytes)}",
                      style = MaterialTheme.typography.labelSmall,
                      color = CyberBlue,
                    )
                  }
                }
              }
            }

            ChatMessageType.VIDEO -> {
              val thumbBmp = remember(message.thumbnailData) {
                ChatMediaHelper.decodeBase64Bitmap(message.thumbnailData)
              }
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(150.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(PureBlack.copy(alpha = 0.65f))
                  .clickable(onClick = onPlayVideo),
              ) {
                if (thumbBmp != null) {
                  Image(
                    bitmap = thumbBmp.asImageBitmap(),
                    contentDescription = message.fileName.ifBlank { "Video attachment" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                }
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(PureBlack.copy(alpha = 0.72f))
                    .border(2.dp, NeonVioletBright, CircleShape),
                ) {
                  Icon(Icons.Rounded.PlayArrow, contentDescription = "Play video", tint = TextPrimary, modifier = Modifier.size(28.dp))
                }
                Surface(
                  color = PureBlack.copy(alpha = 0.75f),
                  shape = RoundedCornerShape(6.dp),
                  modifier = Modifier.align(Alignment.BottomStart).padding(6.dp),
                ) {
                  Text(
                    text = "VIDEO • ${formatFileSize(message.fileSizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              }
            }

            ChatMessageType.TEXT -> Unit
          }

          if (message.text.isNotBlank()) {
            Text(
              text = message.text,
              style = MaterialTheme.typography.bodyMedium,
              color = TextPrimary,
            )
          }
        }
      }

      Text(
        text = formatTimeOnly(message.createdAt),
        style = MaterialTheme.typography.labelSmall,
        color = TextMuted,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
      )
    }
  }
}

@Composable
private fun VideoPlaybackDialog(
  message: ChatMessage,
  onLoadBytes: suspend () -> Result<ByteArray>,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  var loading by remember { mutableStateOf(true) }
  var errorText by remember { mutableStateOf<String?>(null) }
  var tempFile by remember { mutableStateOf<File?>(null) }

  LaunchedEffect(message.id) {
    loading = true
    errorText = null
    onLoadBytes()
      .onSuccess { bytes ->
        val file = File(context.cacheDir, "chat_vid_${message.id}.mp4")
        runCatching {
          file.writeBytes(bytes)
          tempFile = file
        }.onFailure {
          errorText = it.localizedMessage ?: "Failed to prepare video."
        }
      }
      .onFailure {
        errorText = it.localizedMessage ?: "Could not load video."
      }
    loading = false
  }

  DisposableEffect(tempFile) {
    onDispose {
      tempFile?.let { file ->
        if (file.exists()) file.delete()
      }
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .fillMaxSize()
        .background(PureBlack.copy(alpha = 0.96f))
        .padding(16.dp),
    ) {
      when {
        loading -> {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = NeonVioletBright)
            Spacer(Modifier.height(10.dp))
            Text("Loading video from cloud…", color = TextSecondary)
          }
        }
        errorText != null -> {
          ErrorStateBanner(errorText.orEmpty())
        }
        tempFile != null -> {
          val videoFile = tempFile!!
          AndroidView(
            factory = { ctx ->
              VideoView(ctx).apply {
                val controller = MediaController(ctx)
                controller.setAnchorView(this)
                setMediaController(controller)
                setVideoURI(Uri.fromFile(videoFile))
                setOnPreparedListener { mp ->
                  mp.isLooping = false
                  start()
                }
              }
            },
            modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp),
          )
        }
      }

      IconButton(
        onClick = onDismiss,
        modifier = Modifier.align(Alignment.TopEnd).background(ArenaCard, CircleShape),
      ) {
        Icon(Icons.Rounded.Close, contentDescription = "Close video", tint = TextPrimary)
      }
    }
  }
}
