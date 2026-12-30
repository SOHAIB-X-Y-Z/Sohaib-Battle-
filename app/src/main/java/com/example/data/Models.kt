package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

enum class TournamentMode(val label: String) {
  SOLO("Solo"),
  DUO("Duo"),
  SQUAD("Squad"),
  CLASH_SQUAD("Clash Squad"),
  LONE_WOLF("Lone Wolf");

  companion object {
    fun safeValueOf(raw: String): TournamentMode =
      entries.firstOrNull { it.name == raw } ?: SOLO
  }
}

enum class TournamentCategory(val label: String, val shortLabel: String) {
  PER_KILL("Per Kill Tourney", "Per Kill"),
  SURVIVAL("Survival Match", "Survival"),
  CLASH_SQUAD("Clash Squad", "Clash Squad"),
  LONE_WOLF("Lone Wolf 1v1", "Lone Wolf");

  companion object {
    fun safeValueOf(raw: String, fallbackMode: TournamentMode = TournamentMode.SOLO): TournamentCategory =
      entries.firstOrNull { it.name == raw }
        ?: when (fallbackMode) {
          TournamentMode.CLASH_SQUAD -> CLASH_SQUAD
          TournamentMode.LONE_WOLF -> LONE_WOLF
          TournamentMode.SQUAD -> SURVIVAL
          else -> PER_KILL
        }
  }
}

enum class TournamentStatus(val label: String) {
  UPCOMING("Upcoming"),
  LIVE("Live"),
  COMPLETED("Completed"),
  CANCELLED("Cancelled");

  companion object {
    fun safeValueOf(raw: String): TournamentStatus =
      entries.firstOrNull { it.name == raw } ?: UPCOMING
  }
}

enum class RegistrationStatus(val label: String) {
  REGISTERED("Registered"),
  PLAYED("Played"),
  WON("Winner"),
  REFUNDED("Refunded");

  companion object {
    fun safeValueOf(raw: String): RegistrationStatus =
      entries.firstOrNull { it.name == raw } ?: REGISTERED
  }
}

enum class TxType(val label: String) {
  DEPOSIT("Deposit"),
  WITHDRAW("Withdraw"),
  ENTRY_FEE("Match Entry"),
  WINNING("Prize Won"),
  REFUND("Refund"),
  CONVERT("Convert"),
  REDEEM("Redeem Code");

  companion object {
    fun safeValueOf(raw: String): TxType =
      entries.firstOrNull { it.name == raw } ?: DEPOSIT
  }
}

enum class TxMethod(val label: String) {
  JAZZCASH("JazzCash"),
  EASYPAISA("EasyPaisa"),
  NAYAPAY("NayaPay"),
  SADAPAY("SadaPay"),
  WALLET("Wallet"),
  PRIZE("Prize"),
  REDEEM("Redeem");

  companion object {
    fun safeValueOf(raw: String): TxMethod =
      entries.firstOrNull { it.name == raw } ?: JAZZCASH

    val userPaymentMethods = listOf(JAZZCASH, EASYPAISA, NAYAPAY, SADAPAY)
  }
}

enum class TxStatus(val label: String) {
  PENDING("Pending"),
  COMPLETED("Completed"),
  REJECTED("Rejected");

  companion object {
    fun safeValueOf(raw: String): TxStatus =
      entries.firstOrNull { it.name == raw } ?: PENDING
  }
}

enum class NotificationCategory(val label: String) {
  MATCH("Matches"),
  WALLET("Wallet"),
  ADMIN("Admin");

  companion object {
    fun safeValueOf(raw: String): NotificationCategory =
      entries.firstOrNull { it.name == raw } ?: ADMIN
  }
}

enum class ChatMessageType(val label: String) {
  TEXT("Text"),
  PHOTO("Photo"),
  FILE("File"),
  VIDEO("Video");

  companion object {
    fun safeValueOf(raw: String): ChatMessageType =
      entries.firstOrNull { it.name == raw } ?: TEXT
  }
}

enum class ChatSenderRole {
  USER,
  ADMIN,
  SYSTEM;

  companion object {
    fun safeValueOf(raw: String): ChatSenderRole =
      entries.firstOrNull { it.name == raw } ?: USER
  }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val email: String = "",
  val photoUrl: String = "",
  val ffIgn: String = "",
  val ffUid: String = "",
  val pkrBalance: Long = 0L,
  val winningPkrBalance: Long = 0L,
  val totalWithdrawnPkr: Long = 0L,
  val matchesPlayed: Long = 0L,
  val totalKills: Long = 0L,
  val totalWonPkr: Long = 0L,
  val lastJoinTournamentId: String = "",
  val lastRedeemCode: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val effectiveWinningPkr: Long get() = winningPkrBalance.coerceIn(0L, pkrBalance.coerceAtLeast(0L))
  val effectiveDepositPkr: Long get() = (pkrBalance - effectiveWinningPkr).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class Tournament(
  @DocumentId val id: String = "",
  val title: String = "",
  val mode: String = TournamentMode.SOLO.name,
  val category: String = "",
  val mapName: String = "Bermuda",
  val entryFeePkr: Long = 0L,
  val prizePoolPkr: Long = 0L,
  val perKillPkr: Long = 0L,
  val maxSlots: Long = 48L,
  val filledSlots: Long = 0L,
  val status: String = TournamentStatus.UPCOMING.name,
  val scheduledAtText: String = "",
  val prizeBreakdownNote: String = "",
  val rulesNote: String = "",
  val roomReady: Boolean = false,
  val registrationOpen: Boolean = true,
  val winnerName: String = "",
  val createdBy: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val modeEnum: TournamentMode get() = TournamentMode.safeValueOf(mode)
  val categoryEnum: TournamentCategory get() = TournamentCategory.safeValueOf(category, modeEnum)
  val statusEnum: TournamentStatus get() = TournamentStatus.safeValueOf(status)
  val slotsRemaining: Long get() = (maxSlots - filledSlots).coerceAtLeast(0L)
  val fillProgress: Float get() = if (maxSlots > 0L) (filledSlots.toFloat() / maxSlots.toFloat()).coerceIn(0f, 1f) else 0f
  val fillPercentage: Int get() = if (maxSlots > 0L) ((filledSlots.toFloat() / maxSlots.toFloat()) * 100f).toInt().coerceIn(0, 100) else 0
  val effectiveRegistrationOpen: Boolean get() = statusEnum == TournamentStatus.UPCOMING && registrationOpen
}

@Keep
@IgnoreExtraProperties
data class MatchParticipant(
  @DocumentId val id: String = "",
  val userId: String = "",
  val tournamentId: String = "",
  val slotNumber: Long = 1L,
  val ffIgn: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RoomCredential(
  @DocumentId val id: String = "",
  val roomId: String = "",
  val roomPassword: String = "",
  val serverRegion: String = "Pakistan",
  val note: String = "",
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Registration(
  @DocumentId val id: String = "",
  val userId: String = "",
  val tournamentId: String = "",
  val tournamentTitle: String = "",
  val mode: String = TournamentMode.SOLO.name,
  val mapName: String = "Bermuda",
  val entryFeePkr: Long = 0L,
  val slotNumber: Long = 1L,
  val ffIgn: String = "",
  val ffUid: String = "",
  val status: String = RegistrationStatus.REGISTERED.name,
  val kills: Long = 0L,
  val prizeWonPkr: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val modeEnum: TournamentMode get() = TournamentMode.safeValueOf(mode)
  val statusEnum: RegistrationStatus get() = RegistrationStatus.safeValueOf(status)
}

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
  @DocumentId val id: String = "",
  val userId: String = "",
  val userEmail: String = "",
  val type: String = TxType.DEPOSIT.name,
  val amountPkr: Long = 0L,
  val method: String = TxMethod.JAZZCASH.name,
  val accountNumber: String = "",
  val accountTitle: String = "",
  val referenceId: String = "",
  val tournamentId: String = "",
  val note: String = "",
  val status: String = TxStatus.PENDING.name,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val typeEnum: TxType get() = TxType.safeValueOf(type)
  val methodEnum: TxMethod get() = TxMethod.safeValueOf(method)
  val statusEnum: TxStatus get() = TxStatus.safeValueOf(status)
  val creditTransaction: Boolean
    get() = typeEnum == TxType.DEPOSIT || typeEnum == TxType.WINNING || typeEnum == TxType.REFUND || typeEnum == TxType.REDEEM
}

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val photoUrl: String = "",
  val totalWonPkr: Long = 0L,
  val totalKills: Long = 0L,
  val matchesPlayed: Long = 0L,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val levelNumber: Int get() = (1 + (matchesPlayed / 3L) + (totalKills / 10L)).coerceAtMost(99L).toInt()
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
  @DocumentId val id: String = "",
  val title: String = "",
  val body: String = "",
  val category: String = NotificationCategory.ADMIN.name,
  val createdBy: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  val categoryEnum: NotificationCategory get() = NotificationCategory.safeValueOf(category)
}

@Keep
@IgnoreExtraProperties
data class RedeemCode(
  @DocumentId val id: String = "",
  val code: String = "",
  val amountPkr: Long = 0L,
  val redeemed: Boolean = false,
  val redeemedBy: String = "",
  val createdBy: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SupportChat(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val email: String = "",
  val photoUrl: String = "",
  val lastMessageText: String = "",
  val lastMessageType: String = ChatMessageType.TEXT.name,
  val lastSenderRole: String = ChatSenderRole.SYSTEM.name,
  val unreadByAdmin: Boolean = true,
  val unreadCountAdmin: Long = 0L,
  val unreadByUser: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val lastMessageTypeEnum: ChatMessageType get() = ChatMessageType.safeValueOf(lastMessageType)
  val lastSenderRoleEnum: ChatSenderRole get() = ChatSenderRole.safeValueOf(lastSenderRole)
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
  @DocumentId val id: String = "",
  val chatUserId: String = "",
  val senderId: String = "",
  val senderRole: String = ChatSenderRole.USER.name,
  val senderName: String = "",
  val type: String = ChatMessageType.TEXT.name,
  val text: String = "",
  val fileName: String = "",
  val mimeType: String = "",
  val fileSizeBytes: Long = 0L,
  val mediaData: String = "",
  val thumbnailData: String = "",
  val chunkCount: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  val typeEnum: ChatMessageType get() = ChatMessageType.safeValueOf(type)
  val senderRoleEnum: ChatSenderRole get() = ChatSenderRole.safeValueOf(senderRole)
}

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

fun formatPkr(amount: Long): String {
  val formatted = NumberFormat.getIntegerInstance(Locale.US).format(amount)
  return "Rs. $formatted"
}

fun formatPkrCompact(amount: Long): String {
  val formatted = NumberFormat.getIntegerInstance(Locale.US).format(amount)
  return "$formatted PKR"
}

fun formatTimestamp(timestamp: Timestamp?): String {
  val ts = timestamp ?: return "Just now"
  val formatter = SimpleDateFormat("dd MMM, h:mm a", Locale.US)
  return formatter.format(ts.toDate())
}

fun formatTimeOnly(timestamp: Timestamp?): String {
  val ts = timestamp ?: return "Now"
  val formatter = SimpleDateFormat("hh:mm a", Locale.US)
  return formatter.format(ts.toDate())
}

fun formatFileSize(bytes: Long): String {
  if (bytes <= 0L) return "0 B"
  return when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
    else -> String.format(Locale.US, "%.1f MB", bytes.toDouble() / (1024.0 * 1024.0))
  }
}

val FREE_FIRE_MAPS = listOf("Bermuda", "Purgatory", "Kalahari", "Alpine", "NeXTerra")
