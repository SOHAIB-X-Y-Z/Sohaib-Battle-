package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private val ALL_TOURNAMENT_STATUSES =
  listOf(
    TournamentStatus.UPCOMING.name,
    TournamentStatus.LIVE.name,
    TournamentStatus.COMPLETED.name,
    TournamentStatus.CANCELLED.name,
  )

private val ALL_NOTIFICATION_CATEGORIES =
  listOf(
    NotificationCategory.MATCH.name,
    NotificationCategory.WALLET.name,
    NotificationCategory.ADMIN.name,
  )

private val REDEEM_CODE_REGEX = Regex("^[A-Z0-9_-]{4,32}$")

class SohaibBattleRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("Please sign in with Google before continuing.")

  private fun logFlowError(error: Throwable, operationType: OperationType, path: String, expectedUid: String) {
    val firestoreError =
      generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    if (firestoreError == null && error is CancellationException) return
    val ex = firestoreError ?: (error as? Exception) ?: return
    if (auth.currentUser?.uid == expectedUid) {
      handleFirestoreError(ex, operationType, path)
    }
  }

  // --- REAL-TIME STREAMS ---

  fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
    val path = "users/$userId"
    emitAll(
      db.collection("users").document(userId)
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .catch { error ->
          logFlowError(error, OperationType.GET, path, userId)
          throw error
        }
    )
  }

  fun observeTournaments(userId: String): Flow<List<Tournament>> = flow {
    val path = "tournaments"
    emitAll(
      db.collection(path)
        .whereIn("status", ALL_TOURNAMENT_STATUSES)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(
              compareBy<Tournament> {
                when (it.statusEnum) {
                  TournamentStatus.LIVE -> 0
                  TournamentStatus.UPCOMING -> 1
                  TournamentStatus.COMPLETED -> 2
                  TournamentStatus.CANCELLED -> 3
                }
              }.thenByDescending { it.createdAt ?: Timestamp(0, 0) }
            )
        }
        .catch { error ->
          logFlowError(error, OperationType.LIST, path, userId)
          throw error
        }
    )
  }

  fun observeMyRegistrations(userId: String): Flow<List<Registration>> = flow {
    val path = "registrations"
    emitAll(
      db.collection(path)
        .whereEqualTo("userId", userId)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(Registration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          logFlowError(error, OperationType.LIST, path, userId)
          throw error
        }
    )
  }

  fun observeWalletTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
    val path = "walletTransactions"
    emitAll(
      db.collection(path)
        .whereEqualTo("userId", userId)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          logFlowError(error, OperationType.LIST, path, userId)
          throw error
        }
    )
  }

  fun observeLeaderboard(userId: String): Flow<List<LeaderboardEntry>> = flow {
    val path = "leaderboard"
    emitAll(
      db.collection(path)
        .whereGreaterThanOrEqualTo("totalWonPkr", 0L)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(
              compareByDescending<LeaderboardEntry> { it.totalWonPkr }
                .thenByDescending { it.totalKills }
                .thenByDescending { it.matchesPlayed }
            )
        }
        .catch { error ->
          logFlowError(error, OperationType.LIST, path, userId)
          throw error
        }
    )
  }

  fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
    val path = "notifications"
    emitAll(
      db.collection(path)
        .whereIn("category", ALL_NOTIFICATION_CATEGORIES)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          logFlowError(error, OperationType.LIST, path, userId)
          throw error
        }
    )
  }

  fun observeRedeemCodes(adminUid: String): Flow<List<RedeemCode>> = flow {
    val path = "redeemCodes"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(RedeemCode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          logFlowError(error, OperationType.LIST, path, adminUid)
          throw error
        }
    )
  }

  fun observeRoomCredentials(tournamentId: String, userId: String): Flow<RoomCredential?> = flow {
    val path = "tournaments/$tournamentId/roomCredentials/info"
    emitAll(
      db.collection("tournaments").document(tournamentId)
        .collection("roomCredentials").document("info")
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(RoomCredential::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .catch { error ->
          logFlowError(error, OperationType.GET, path, userId)
          throw error
        }
    )
  }

  fun observePendingWalletRequests(adminUid: String): Flow<List<WalletTransaction>> = flow {
    val path = "walletTransactions"
    emitAll(
      db.collection(path)
        .whereEqualTo("status", TxStatus.PENDING.name)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          logFlowError(error, OperationType.LIST, path, adminUid)
          throw error
        }
    )
  }

  fun observeTournamentParticipants(tournamentId: String, adminUid: String): Flow<List<Registration>> = flow {
    val path = "registrations"
    emitAll(
      db.collection(path)
        .whereEqualTo("tournamentId", tournamentId)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(Registration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.slotNumber }
        }
        .catch { error ->
          logFlowError(error, OperationType.LIST, path, adminUid)
          throw error
        }
    )
  }

  fun observeMatchParticipants(tournamentId: String, viewerUid: String): Flow<List<MatchParticipant>> = flow {
    val path = "tournaments/$tournamentId/participants"
    emitAll(
      db.collection("tournaments").document(tournamentId)
        .collection("participants")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(MatchParticipant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.slotNumber }
        }
        .catch { error ->
          logFlowError(error, OperationType.LIST, path, viewerUid)
          throw error
        }
    )
  }

  fun observeAllSupportChats(adminUid: String): Flow<List<SupportChat>> = flow {
    val path = "supportChats"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(SupportChat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(
              compareByDescending<SupportChat> { it.unreadByAdmin }
                .thenByDescending { it.updatedAt ?: Timestamp(0, 0) }
            )
        }
        .catch { error ->
          logFlowError(error, OperationType.LIST, path, adminUid)
          throw error
        }
    )
  }

  fun observeMySupportChat(userId: String): Flow<SupportChat?> = flow {
    val path = "supportChats/$userId"
    emitAll(
      db.collection("supportChats").document(userId)
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(SupportChat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .catch { error ->
          logFlowError(error, OperationType.GET, path, userId)
          throw error
        }
    )
  }

  fun observeChatMessages(chatUserId: String, viewerUid: String): Flow<List<ChatMessage>> = flow {
    val path = "supportChats/$chatUserId/messages"
    emitAll(
      db.collection("supportChats").document(chatUserId)
        .collection("messages")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.createdAt ?: Timestamp(Long.MAX_VALUE / 1000L, 0) }
        }
        .catch { error ->
          logFlowError(error, OperationType.LIST, path, viewerUid)
          throw error
        }
    )
  }

  // --- PLAYER MUTATIONS ---

  suspend fun ensureUserProfile(): Result<Unit> {
    val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in."))
    val path = "users/${user.uid}"
    return try {
      val docRef = db.collection("users").document(user.uid)
      val lbRef = db.collection("leaderboard").document(user.uid)
      val snap = docRef.get().await()
      val safeName =
        (user.displayName?.trim().orEmpty().ifBlank { user.email?.substringBefore("@").orEmpty().ifBlank { "Player" } })
          .take(60)
      val safeEmail = user.email?.trim().orEmpty().ifBlank { "${user.uid}@user.local" }.take(120)
      val safePhoto = user.photoUrl?.toString()?.takeIf { it.isNotBlank() && it.length <= 500 }

      if (!snap.exists()) {
        val payload =
          buildMap<String, Any> {
            put("userId", user.uid)
            put("displayName", safeName)
            put("email", safeEmail)
            if (safePhoto != null) put("photoUrl", safePhoto)
            put("ffIgn", "")
            put("ffUid", "")
            put("pkrBalance", 0L)
            put("winningPkrBalance", 0L)
            put("totalWithdrawnPkr", 0L)
            put("matchesPlayed", 0L)
            put("totalKills", 0L)
            put("totalWonPkr", 0L)
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
          }
        docRef.set(payload).await()
      }

      val lbSnap = lbRef.get().await()
      if (!lbSnap.exists()) {
        val lbPayload =
          buildMap<String, Any> {
            put("userId", user.uid)
            put("displayName", snap.getString("displayName")?.take(60).orEmpty().ifBlank { safeName })
            val existingPhoto = snap.getString("photoUrl")?.takeIf { it.isNotBlank() && it.length <= 500 } ?: safePhoto
            if (existingPhoto != null) put("photoUrl", existingPhoto)
            put("totalWonPkr", 0L)
            put("totalKills", 0L)
            put("matchesPlayed", 0L)
            put("updatedAt", FieldValue.serverTimestamp())
          }
        lbRef.set(lbPayload).await()
      }

      val chatRef = db.collection("supportChats").document(user.uid)
      val chatSnap = chatRef.get().await()
      if (!chatSnap.exists()) {
        val chatName = snap.getString("displayName")?.take(60).orEmpty().ifBlank { safeName }
        val chatEmail = snap.getString("email")?.take(120).orEmpty().ifBlank { safeEmail }
        val chatPhoto = snap.getString("photoUrl")?.takeIf { it.isNotBlank() && it.length <= 500 } ?: safePhoto
        val chatPayload =
          buildMap<String, Any> {
            put("userId", user.uid)
            put("displayName", chatName)
            put("email", chatEmail)
            if (chatPhoto != null) put("photoUrl", chatPhoto)
            put("lastMessageText", "New player joined — ready to chat")
            put("lastMessageType", ChatMessageType.TEXT.name)
            put("lastSenderRole", ChatSenderRole.SYSTEM.name)
            put("unreadByAdmin", true)
            put("unreadCountAdmin", 1L)
            put("unreadByUser", false)
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
          }
        chatRef.set(chatPayload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updatePlayerProfile(displayName: String, ffIgn: String, ffUid: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
    val cleanName = displayName.trim()
    val cleanIgn = ffIgn.trim()
    val cleanUid = ffUid.trim()
    if (cleanName.isEmpty() || cleanName.length > 60) {
      return Result.failure(IllegalArgumentException("Display name must be 1–60 characters."))
    }
    if (cleanIgn.length > 32) {
      return Result.failure(IllegalArgumentException("Free Fire IGN must be under 32 characters."))
    }
    if (cleanUid.isNotEmpty() && (cleanUid.length < 5 || cleanUid.length > 20 || !cleanUid.all { it.isDigit() })) {
      return Result.failure(IllegalArgumentException("Free Fire UID must be 5–20 digits."))
    }
    val userRef = db.collection("users").document(uid)
    val lbRef = db.collection("leaderboard").document(uid)
    return try {
      db.runTransaction { tx ->
        val lbSnap = tx.get(lbRef)
        tx.update(
          userRef,
          mapOf(
            "displayName" to cleanName,
            "ffIgn" to cleanIgn,
            "ffUid" to cleanUid,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        if (lbSnap.exists()) {
          tx.update(
            lbRef,
            mapOf(
              "displayName" to cleanName,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, userRef.path)
      Result.failure(e)
    }
  }

  suspend fun joinTournament(
    tournamentId: String,
    ffIgn: String,
    ffUid: String,
  ): Result<Long> {
    val uid = try {
      requireUserId()
    } catch (e: IllegalStateException) {
      return Result.failure(e)
    }
    val cleanIgn = ffIgn.trim()
    val cleanFfUid = ffUid.trim()
    if (cleanIgn.length !in 2..32) {
      return Result.failure(IllegalArgumentException("Enter your Free Fire IGN (2–32 chars)."))
    }
    if (cleanFfUid.length !in 5..20 || !cleanFfUid.all { it.isDigit() }) {
      return Result.failure(IllegalArgumentException("Enter a valid numeric Free Fire UID (5–20 digits)."))
    }

    val userRef = db.collection("users").document(uid)
    val lbRef = db.collection("leaderboard").document(uid)
    val tournRef = db.collection("tournaments").document(tournamentId)
    val regRef = db.collection("registrations").document("${tournamentId}_$uid")
    val txRef = db.collection("walletTransactions").document()

    return try {
      val assignedSlot =
        db.runTransaction { tx ->
          val userSnap = tx.get(userRef)
          val lbSnap = tx.get(lbRef)
          val tournSnap = tx.get(tournRef)
          val existingReg = tx.get(regRef)

          if (!userSnap.exists()) throw IllegalStateException("Profile not ready yet. Please retry.")
          if (!tournSnap.exists()) throw IllegalStateException("Tournament no longer exists.")
          if (existingReg.exists()) throw IllegalStateException("You already joined this tournament.")

          val status = tournSnap.getString("status") ?: TournamentStatus.UPCOMING.name
          val regOpen = tournSnap.getBoolean("registrationOpen") ?: true
          if (!regOpen || status != TournamentStatus.UPCOMING.name) {
            throw IllegalStateException("Registration is closed for this match.")
          }

          val entryFee = tournSnap.getLong("entryFeePkr") ?: 0L
          val maxSlots = tournSnap.getLong("maxSlots") ?: 0L
          val filledSlots = tournSnap.getLong("filledSlots") ?: 0L
          val title = tournSnap.getString("title") ?: "Tournament"
          val mode = tournSnap.getString("mode") ?: TournamentMode.SOLO.name
          val mapName = tournSnap.getString("mapName") ?: "Bermuda"

          if (filledSlots >= maxSlots) throw IllegalStateException("This custom room is already full.")

          val balance = userSnap.getLong("pkrBalance") ?: 0L
          val matchesPlayed = userSnap.getLong("matchesPlayed") ?: 0L
          if (balance < entryFee) {
            throw IllegalStateException(
              "Insufficient balance (${formatPkr(balance)}). Deposit ${formatPkr(entryFee - balance)} more to join."
            )
          }

          val newSlot = filledSlots + 1L
          val newBalance = balance - entryFee

          tx.update(
            userRef,
            mapOf(
              "pkrBalance" to newBalance,
              "matchesPlayed" to matchesPlayed + 1L,
              "lastJoinTournamentId" to tournamentId,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          if (lbSnap.exists()) {
            val lbMatches = lbSnap.getLong("matchesPlayed") ?: 0L
            tx.update(
              lbRef,
              mapOf(
                "matchesPlayed" to lbMatches + 1L,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
          tx.update(
            tournRef,
            mapOf(
              "filledSlots" to newSlot,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          tx.set(
            regRef,
            mapOf(
              "userId" to uid,
              "tournamentId" to tournamentId,
              "tournamentTitle" to title.take(80),
              "mode" to mode,
              "mapName" to mapName.take(30),
              "entryFeePkr" to entryFee,
              "slotNumber" to newSlot,
              "ffIgn" to cleanIgn,
              "ffUid" to cleanFfUid,
              "status" to RegistrationStatus.REGISTERED.name,
              "kills" to 0L,
              "prizeWonPkr" to 0L,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          val participantRef = tournRef.collection("participants").document(uid)
          tx.set(
            participantRef,
            mapOf(
              "userId" to uid,
              "tournamentId" to tournamentId,
              "slotNumber" to newSlot,
              "ffIgn" to cleanIgn,
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )
          if (entryFee > 0L) {
            tx.set(
              txRef,
              mapOf(
                "userId" to uid,
                "type" to TxType.ENTRY_FEE.name,
                "amountPkr" to entryFee,
                "method" to TxMethod.WALLET.name,
                "tournamentId" to tournamentId,
                "note" to "Joined $title".take(200),
                "status" to TxStatus.COMPLETED.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
          newSlot
        }.await()
      Result.success(assignedSlot)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "registrations/${tournamentId}_$uid")
      Result.failure(e)
    }
  }

  suspend fun redeemCode(rawCode: String): Result<Long> {
    val uid = try {
      requireUserId()
    } catch (e: IllegalStateException) {
      return Result.failure(e)
    }
    val code = rawCode.trim().uppercase(Locale.US)
    if (!REDEEM_CODE_REGEX.matches(code)) {
      return Result.failure(IllegalArgumentException("Enter a valid redeem code (4–32 letters/numbers)."))
    }
    val codeRef = db.collection("redeemCodes").document(code)
    val userRef = db.collection("users").document(uid)
    val txRef = db.collection("walletTransactions").document()
    return try {
      val credited =
        db.runTransaction { tx ->
          val codeSnap = tx.get(codeRef)
          val userSnap = tx.get(userRef)
          if (!codeSnap.exists()) throw IllegalStateException("Redeem code not found.")
          if (codeSnap.getBoolean("redeemed") == true) {
            throw IllegalStateException("This code has already been redeemed.")
          }
          if (!userSnap.exists()) throw IllegalStateException("Profile not ready yet.")
          val amount = codeSnap.getLong("amountPkr") ?: 0L
          if (amount <= 0L) throw IllegalStateException("Invalid code value.")
          val currentBalance = userSnap.getLong("pkrBalance") ?: 0L

          tx.update(
            codeRef,
            mapOf(
              "redeemed" to true,
              "redeemedBy" to uid,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          tx.update(
            userRef,
            mapOf(
              "pkrBalance" to currentBalance + amount,
              "lastRedeemCode" to code,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          tx.set(
            txRef,
            buildMap<String, Any> {
              put("userId", uid)
              auth.currentUser?.email?.takeIf { it.isNotBlank() }?.let { put("userEmail", it.take(120)) }
              put("type", TxType.REDEEM.name)
              put("amountPkr", amount)
              put("method", TxMethod.REDEEM.name)
              put("referenceId", code)
              put("note", "Redeemed code $code".take(200))
              put("status", TxStatus.COMPLETED.name)
              put("createdAt", FieldValue.serverTimestamp())
              put("updatedAt", FieldValue.serverTimestamp())
            },
          )
          amount
        }.await()
      Result.success(credited)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, codeRef.path)
      Result.failure(e)
    }
  }

  suspend fun convertWinningsToDeposit(amountPkr: Long): Result<Unit> {
    val uid = try {
      requireUserId()
    } catch (e: IllegalStateException) {
      return Result.failure(e)
    }
    if (amountPkr !in 10L..500_000L) {
      return Result.failure(IllegalArgumentException("Convert between Rs. 10 and Rs. 500,000."))
    }
    val userRef = db.collection("users").document(uid)
    val txRef = db.collection("walletTransactions").document()
    return try {
      db.runTransaction { tx ->
        val userSnap = tx.get(userRef)
        if (!userSnap.exists()) throw IllegalStateException("Profile not ready yet.")
        val totalBalance = userSnap.getLong("pkrBalance") ?: 0L
        val winningRaw = userSnap.getLong("winningPkrBalance") ?: 0L
        val effectiveWinning = winningRaw.coerceIn(0L, totalBalance.coerceAtLeast(0L))
        if (effectiveWinning < amountPkr) {
          throw IllegalStateException("Insufficient Winning PKR (${formatPkr(effectiveWinning)}).")
        }
        tx.update(
          userRef,
          mapOf(
            "winningPkrBalance" to (winningRaw - amountPkr).coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.set(
          txRef,
          buildMap<String, Any> {
            put("userId", uid)
            auth.currentUser?.email?.takeIf { it.isNotBlank() }?.let { put("userEmail", it.take(120)) }
            put("type", TxType.CONVERT.name)
            put("amountPkr", amountPkr)
            put("method", TxMethod.WALLET.name)
            put("note", "Converted winnings to deposit balance".take(200))
            put("status", TxStatus.COMPLETED.name)
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
          },
        )
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, userRef.path)
      Result.failure(e)
    }
  }

  suspend fun submitDepositRequest(
    amountPkr: Long,
    method: TxMethod,
    senderNumber: String,
    referenceId: String,
    accountTitle: String,
  ): Result<Unit> {
    val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in."))
    if (amountPkr !in 50L..500_000L) {
      return Result.failure(IllegalArgumentException("Deposit must be between Rs. 50 and Rs. 500,000."))
    }
    val cleanNumber = senderNumber.trim()
    val cleanRef = referenceId.trim()
    val cleanTitle = accountTitle.trim()
    if (cleanNumber.length !in 10..20) {
      return Result.failure(IllegalArgumentException("Enter a valid sender account number."))
    }
    if (cleanRef.length !in 4..60) {
      return Result.failure(IllegalArgumentException("Enter the payment TXN / Reference ID."))
    }
    val docRef = db.collection("walletTransactions").document()
    return try {
      val payload =
        buildMap<String, Any> {
          put("userId", user.uid)
          user.email?.takeIf { it.isNotBlank() }?.let { put("userEmail", it.take(120)) }
          put("type", TxType.DEPOSIT.name)
          put("amountPkr", amountPkr)
          put("method", method.name)
          put("accountNumber", cleanNumber.take(40))
          if (cleanTitle.isNotEmpty()) put("accountTitle", cleanTitle.take(60))
          put("referenceId", cleanRef.take(60))
          put("note", "Deposit request via ${method.label}".take(200))
          put("status", TxStatus.PENDING.name)
          put("createdAt", FieldValue.serverTimestamp())
          put("updatedAt", FieldValue.serverTimestamp())
        }
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun submitAdMobRewardClaim(coins: Long = 1L): Result<Unit> {
    val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in."))
    if (coins !in 1L..10L) {
      return Result.failure(IllegalArgumentException("Invalid ad reward amount."))
    }
    val docRef = db.collection("walletTransactions").document()
    return try {
      val payload =
        buildMap<String, Any> {
          put("userId", user.uid)
          user.email?.takeIf { it.isNotBlank() }?.let { put("userEmail", it.take(120)) }
          put("type", TxType.DEPOSIT.name)
          put("amountPkr", coins)
          put("method", TxMethod.WALLET.name)
          put("referenceId", "ADMOB_${System.currentTimeMillis()}")
          put("note", "Google AdMob Rewarded Ad (+$coins Deposit Coin)")
          put("status", TxStatus.PENDING.name)
          put("createdAt", FieldValue.serverTimestamp())
          put("updatedAt", FieldValue.serverTimestamp())
        }
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun submitWithdrawRequest(
    amountPkr: Long,
    currentBalancePkr: Long,
    method: TxMethod,
    accountNumber: String,
    accountTitle: String,
  ): Result<Unit> {
    val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in."))
    if (amountPkr !in 100L..500_000L) {
      return Result.failure(IllegalArgumentException("Minimum withdrawal is Rs. 100."))
    }
    if (amountPkr > currentBalancePkr) {
      return Result.failure(IllegalArgumentException("Amount exceeds your PKR balance (${formatPkr(currentBalancePkr)})."))
    }
    val cleanNumber = accountNumber.trim()
    val cleanTitle = accountTitle.trim()
    if (cleanNumber.length !in 10..20) {
      return Result.failure(IllegalArgumentException("Enter a valid payout number (10–20 chars)."))
    }
    if (cleanTitle.length !in 2..60) {
      return Result.failure(IllegalArgumentException("Enter the account holder title."))
    }
    val docRef = db.collection("walletTransactions").document()
    return try {
      val payload =
        buildMap<String, Any> {
          put("userId", user.uid)
          user.email?.takeIf { it.isNotBlank() }?.let { put("userEmail", it.take(120)) }
          put("type", TxType.WITHDRAW.name)
          put("amountPkr", amountPkr)
          put("method", method.name)
          put("accountNumber", cleanNumber.take(40))
          put("accountTitle", cleanTitle.take(60))
          put("note", "Withdrawal request via ${method.label}".take(200))
          put("status", TxStatus.PENDING.name)
          put("createdAt", FieldValue.serverTimestamp())
          put("updatedAt", FieldValue.serverTimestamp())
        }
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      Result.failure(e)
    }
  }

  // --- ADMIN OPERATIONS (VERIFIED BY firestore.rules isAdmin()) ---

  private fun normalizeMultiline(raw: String, maxChars: Int): String =
    raw.replace("\r\n", "\n").replace('\r', '\n').trim().take(maxChars)

  suspend fun createTournament(
    title: String,
    mode: TournamentMode,
    category: TournamentCategory,
    mapName: String,
    entryFeePkr: Long,
    prizePoolPkr: Long,
    perKillPkr: Long,
    maxSlots: Long,
    scheduledAtText: String,
    prizeBreakdownNote: String = "",
    rulesNote: String = "",
  ): Result<String> {
    val uid = try {
      requireUserId()
    } catch (e: IllegalStateException) {
      return Result.failure(e)
    }
    val cleanTitle = title.trim()
    val cleanTime = scheduledAtText.trim()
    val cleanPrizeNote = normalizeMultiline(prizeBreakdownNote, 1000)
    val cleanRules = normalizeMultiline(rulesNote, 1500)
    if (cleanTitle.length !in 3..80) return Result.failure(IllegalArgumentException("Title must be 3–80 chars."))
    if (maxSlots !in 2L..100L) return Result.failure(IllegalArgumentException("Max slots must be 2–100."))
    if (entryFeePkr < 0L || prizePoolPkr < 0L || perKillPkr < 0L) {
      return Result.failure(IllegalArgumentException("PKR values cannot be negative."))
    }
    if (cleanTime.length !in 2..60) return Result.failure(IllegalArgumentException("Enter schedule time."))

    val docRef = db.collection("tournaments").document()
    return try {
      val payload =
        buildMap<String, Any> {
          put("title", cleanTitle)
          put("mode", mode.name)
          put("category", category.name)
          put("mapName", mapName.trim().take(30).ifBlank { "Bermuda" })
          put("entryFeePkr", entryFeePkr)
          put("prizePoolPkr", prizePoolPkr)
          put("perKillPkr", perKillPkr)
          put("maxSlots", maxSlots)
          put("filledSlots", 0L)
          put("status", TournamentStatus.UPCOMING.name)
          put("scheduledAtText", cleanTime)
          if (cleanPrizeNote.isNotEmpty()) put("prizeBreakdownNote", cleanPrizeNote)
          if (cleanRules.isNotEmpty()) put("rulesNote", cleanRules)
          put("roomReady", false)
          put("registrationOpen", true)
          put("createdBy", uid)
          put("createdAt", FieldValue.serverTimestamp())
          put("updatedAt", FieldValue.serverTimestamp())
        }
      docRef.set(payload).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun updateTournament(
    tournamentId: String,
    title: String,
    mode: TournamentMode,
    category: TournamentCategory,
    mapName: String,
    entryFeePkr: Long,
    prizePoolPkr: Long,
    perKillPkr: Long,
    maxSlots: Long,
    scheduledAtText: String,
    prizeBreakdownNote: String,
    rulesNote: String,
  ): Result<Unit> {
    val cleanTitle = title.trim()
    val cleanTime = scheduledAtText.trim()
    val cleanPrizeNote = normalizeMultiline(prizeBreakdownNote, 1000)
    val cleanRules = normalizeMultiline(rulesNote, 1500)
    if (cleanTitle.length !in 3..80) return Result.failure(IllegalArgumentException("Title must be 3–80 chars."))
    if (maxSlots !in 2L..100L) return Result.failure(IllegalArgumentException("Max slots must be 2–100."))
    if (entryFeePkr < 0L || prizePoolPkr < 0L || perKillPkr < 0L) {
      return Result.failure(IllegalArgumentException("PKR values cannot be negative."))
    }
    if (cleanTime.length !in 2..60) return Result.failure(IllegalArgumentException("Enter schedule time."))

    val docRef = db.collection("tournaments").document(tournamentId)
    return try {
      db.runTransaction { tx ->
        val snap = tx.get(docRef)
        if (!snap.exists()) throw IllegalStateException("Tournament no longer exists.")
        val currentFilled = snap.getLong("filledSlots") ?: 0L
        if (maxSlots < currentFilled) {
          throw IllegalArgumentException("Max slots cannot be less than joined players ($currentFilled).")
        }
        tx.update(
          docRef,
          mapOf(
            "title" to cleanTitle,
            "mode" to mode.name,
            "category" to category.name,
            "mapName" to mapName.trim().take(30).ifBlank { "Bermuda" },
            "entryFeePkr" to entryFeePkr,
            "prizePoolPkr" to prizePoolPkr,
            "perKillPkr" to perKillPkr,
            "maxSlots" to maxSlots,
            "scheduledAtText" to cleanTime,
            "prizeBreakdownNote" to cleanPrizeNote,
            "rulesNote" to cleanRules,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun deleteTournament(tournamentId: String): Result<Unit> {
    val docRef = db.collection("tournaments").document(tournamentId)
    return try {
      val participantsSnap = docRef.collection("participants").get().await()
      val participantRefs = participantsSnap.documents.map { it.reference }
      // Delete participants in safe chunks before removing roomCredentials and parent doc
      participantRefs.chunked(400).forEach { chunk ->
        db.runBatch { batch ->
          chunk.forEach { batch.delete(it) }
        }.await()
      }
      val roomCredRef = docRef.collection("roomCredentials").document("info")
      db.runBatch { batch ->
        batch.delete(roomCredRef)
        batch.delete(docRef)
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun seedStarterTournaments(): Result<Int> {
    data class SeedItem(
      val title: String,
      val mode: TournamentMode,
      val category: TournamentCategory,
      val map: String,
      val entry: Long,
      val prize: Long,
      val perKill: Long,
      val slots: Long,
      val time: String,
      val prizeNote: String,
      val rules: String,
    )
    val items =
      listOf(
        SeedItem(
          "Bermuda Per-Kill Rush",
          TournamentMode.SOLO,
          TournamentCategory.PER_KILL,
          "Bermuda",
          100L,
          4000L,
          40L,
          48L,
          "Tonight 9:00 PM PKT",
          "Per Kill: Rs. 40\nPosition Prizes: Rs. 0 (Per-Kill Only)",
          "Mobile only — no emulators or triggers.\nNo teaming or hacking allowed.\nJoin custom room 10 mins early.",
        ),
        SeedItem(
          "Purgatory Survival Cup",
          TournamentMode.SQUAD,
          TournamentCategory.SURVIVAL,
          "Purgatory",
          200L,
          5000L,
          50L,
          12L,
          "Tonight 10:30 PM PKT",
          "1st Position: Rs. 2,500\n2nd Position: Rs. 1,250\n3rd Position: Rs. 750\n4th Position: Rs. 500\nPer Kill Bonus: Rs. 50",
          "Mobile only — no emulators or triggers.\nNo teaming or ghosting allowed.\nJoin custom room 10 mins early.",
        ),
        SeedItem(
          "CS 4v4 One-Tap Arena",
          TournamentMode.CLASH_SQUAD,
          TournamentCategory.CLASH_SQUAD,
          "Kalahari",
          150L,
          1200L,
          0L,
          8L,
          "Tomorrow 6:00 PM PKT",
          "1st Position: Rs. 840\n2nd Position: Rs. 360",
          "Headshot friendly — no grenades.\nMobile only — no PC players.\nJoin room 10 mins before match.",
        ),
        SeedItem(
          "Lone Wolf 1v1 Headshot",
          TournamentMode.LONE_WOLF,
          TournamentCategory.LONE_WOLF,
          "Bermuda",
          80L,
          140L,
          0L,
          2L,
          "Live Queue • Tonight",
          "1st Position: Rs. 140",
          "1v1 headshot rules only.\nNo character skills if restricted in lobby.\nNo teaming or third-party tools.",
        ),
      )
    var created = 0
    for (item in items) {
      val res =
        createTournament(
          title = item.title,
          mode = item.mode,
          category = item.category,
          mapName = item.map,
          entryFeePkr = item.entry,
          prizePoolPkr = item.prize,
          perKillPkr = item.perKill,
          maxSlots = item.slots,
          scheduledAtText = item.time,
          prizeBreakdownNote = item.prizeNote,
          rulesNote = item.rules,
        )
      if (res.isSuccess) created++ else return Result.failure(res.exceptionOrNull() ?: Exception("Seed failed"))
    }
    return Result.success(created)
  }

  suspend fun postNotification(
    title: String,
    body: String,
    category: NotificationCategory,
  ): Result<Unit> {
    val uid = try {
      requireUserId()
    } catch (e: IllegalStateException) {
      return Result.failure(e)
    }
    val cleanTitle = title.trim()
    val cleanBody = body.trim()
    if (cleanTitle.length !in 2..100) return Result.failure(IllegalArgumentException("Title must be 2–100 chars."))
    if (cleanBody.length !in 2..400) return Result.failure(IllegalArgumentException("Message must be 2–400 chars."))
    val docRef = db.collection("notifications").document()
    return try {
      docRef.set(
        mapOf(
          "title" to cleanTitle,
          "body" to cleanBody,
          "category" to category.name,
          "createdBy" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun createRedeemCode(rawCode: String, amountPkr: Long): Result<String> {
    val uid = try {
      requireUserId()
    } catch (e: IllegalStateException) {
      return Result.failure(e)
    }
    val code = rawCode.trim().uppercase(Locale.US)
    if (!REDEEM_CODE_REGEX.matches(code)) {
      return Result.failure(IllegalArgumentException("Code must be 4–32 letters, numbers, _ or -."))
    }
    if (amountPkr !in 10L..500_000L) {
      return Result.failure(IllegalArgumentException("Amount must be between Rs. 10 and Rs. 500,000."))
    }
    val docRef = db.collection("redeemCodes").document(code)
    return try {
      val existing = docRef.get().await()
      if (existing.exists()) {
        return Result.failure(IllegalStateException("Code $code already exists."))
      }
      docRef.set(
        mapOf(
          "code" to code,
          "amountPkr" to amountPkr,
          "redeemed" to false,
          "createdBy" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(code)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun publishRoomCredentials(
    tournamentId: String,
    roomId: String,
    roomPassword: String,
    serverRegion: String,
    note: String,
  ): Result<Unit> {
    val cleanId = roomId.trim()
    val cleanPw = roomPassword.trim()
    val cleanRegion = serverRegion.trim().ifBlank { "Pakistan" }.take(30)
    if (cleanId.isEmpty() || cleanId.length > 40) {
      return Result.failure(IllegalArgumentException("Enter a valid Room ID (1–40 chars)."))
    }
    if (cleanPw.length > 40) {
      return Result.failure(IllegalArgumentException("Room password must be under 40 chars."))
    }
    val credRef = db.collection("tournaments").document(tournamentId).collection("roomCredentials").document("info")
    val tournRef = db.collection("tournaments").document(tournamentId)
    return try {
      db.runBatch { batch ->
        val credPayload =
          buildMap<String, Any> {
            put("roomId", cleanId)
            put("roomPassword", cleanPw)
            put("serverRegion", cleanRegion)
            if (note.isNotBlank()) put("note", note.trim().take(200))
            put("updatedAt", FieldValue.serverTimestamp())
          }
        batch.set(credRef, credPayload)
        batch.update(
          tournRef,
          mapOf(
            "roomReady" to true,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, credRef.path)
      Result.failure(e)
    }
  }

  suspend fun updateTournamentStatus(
    tournamentId: String,
    newStatus: TournamentStatus,
    winnerName: String = "",
  ): Result<Unit> {
    val ref = db.collection("tournaments").document(tournamentId)
    return try {
      val updates =
        buildMap<String, Any> {
          put("status", newStatus.name)
          if (winnerName.isNotBlank()) put("winnerName", winnerName.trim().take(60))
          put("updatedAt", FieldValue.serverTimestamp())
        }
      ref.update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, ref.path)
      Result.failure(e)
    }
  }

  suspend fun updateTournamentRegistrationOpen(
    tournamentId: String,
    open: Boolean,
  ): Result<Unit> {
    val ref = db.collection("tournaments").document(tournamentId)
    return try {
      ref.update(
        mapOf(
          "registrationOpen" to open,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, ref.path)
      Result.failure(e)
    }
  }

  suspend fun processWalletRequest(
    tx: WalletTransaction,
    approve: Boolean,
    adminNote: String,
  ): Result<Unit> {
    val txRef = db.collection("walletTransactions").document(tx.id)
    val userRef = db.collection("users").document(tx.userId)
    return try {
      db.runTransaction { transaction ->
        val txSnap = transaction.get(txRef)
        val userSnap = transaction.get(userRef)
        if (!txSnap.exists()) throw IllegalStateException("Request no longer exists.")
        if (txSnap.getString("status") != TxStatus.PENDING.name) {
          throw IllegalStateException("Request already processed.")
        }
        val currentBalance = userSnap.getLong("pkrBalance") ?: 0L
        val currentWinning = userSnap.getLong("winningPkrBalance") ?: 0L
        val currentWithdrawn = userSnap.getLong("totalWithdrawnPkr") ?: 0L
        val amount = txSnap.getLong("amountPkr") ?: 0L
        val type = TxType.safeValueOf(txSnap.getString("type").orEmpty())

        if (approve && userSnap.exists()) {
          when (type) {
            TxType.DEPOSIT -> {
              transaction.update(
                userRef,
                mapOf(
                  "pkrBalance" to currentBalance + amount,
                  "updatedAt" to FieldValue.serverTimestamp(),
                ),
              )
            }
            TxType.WITHDRAW -> {
              if (currentBalance < amount) {
                throw IllegalStateException("User balance (${formatPkr(currentBalance)}) is below withdrawal amount.")
              }
              transaction.update(
                userRef,
                mapOf(
                  "pkrBalance" to currentBalance - amount,
                  "winningPkrBalance" to (currentWinning - amount).coerceAtLeast(0L),
                  "totalWithdrawnPkr" to currentWithdrawn + amount,
                  "updatedAt" to FieldValue.serverTimestamp(),
                ),
              )
            }
            else -> Unit
          }
        }
        val finalNote =
          adminNote.trim().ifBlank { if (approve) "Approved by organizer" else "Rejected by organizer" }.take(200)
        transaction.update(
          txRef,
          mapOf(
            "status" to if (approve) TxStatus.COMPLETED.name else TxStatus.REJECTED.name,
            "note" to finalNote,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, txRef.path)
      Result.failure(e)
    }
  }

  suspend fun awardPlayerMatchResult(
    registration: Registration,
    kills: Long,
    prizeWonPkr: Long,
    markWinner: Boolean,
  ): Result<Unit> {
    if (kills !in 0L..100L) return Result.failure(IllegalArgumentException("Kills must be 0–100."))
    if (prizeWonPkr !in 0L..5_000_000L) return Result.failure(IllegalArgumentException("Invalid PKR prize."))

    val regRef = db.collection("registrations").document(registration.id)
    val userRef = db.collection("users").document(registration.userId)
    val lbRef = db.collection("leaderboard").document(registration.userId)
    val txRef = db.collection("walletTransactions").document()

    return try {
      db.runTransaction { transaction ->
        val regSnap = transaction.get(regRef)
        val userSnap = transaction.get(userRef)
        val lbSnap = transaction.get(lbRef)
        if (!regSnap.exists() || !userSnap.exists()) {
          throw IllegalStateException("Participant or user document missing.")
        }
        val prevKills = regSnap.getLong("kills") ?: 0L
        val prevPrize = regSnap.getLong("prizeWonPkr") ?: 0L
        val deltaKills = kills - prevKills
        val deltaPrize = prizeWonPkr - prevPrize

        val userBalance = userSnap.getLong("pkrBalance") ?: 0L
        val userWinning = userSnap.getLong("winningPkrBalance") ?: 0L
        val userMatches = userSnap.getLong("matchesPlayed") ?: 0L
        val userTotalKills = userSnap.getLong("totalKills") ?: 0L
        val userTotalWon = userSnap.getLong("totalWonPkr") ?: 0L
        val displayName = userSnap.getString("displayName")?.take(60).orEmpty().ifBlank { registration.ffIgn.ifBlank { "Player" } }
        val photoUrl = userSnap.getString("photoUrl")?.takeIf { it.isNotBlank() && it.length <= 500 }

        val updatedTotalKills = (userTotalKills + deltaKills).coerceAtLeast(0L)
        val updatedTotalWon = (userTotalWon + deltaPrize).coerceAtLeast(0L)

        transaction.update(
          regRef,
          mapOf(
            "kills" to kills,
            "prizeWonPkr" to prizeWonPkr,
            "status" to if (markWinner) RegistrationStatus.WON.name else RegistrationStatus.PLAYED.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        transaction.update(
          userRef,
          mapOf(
            "pkrBalance" to (userBalance + deltaPrize).coerceAtLeast(0L),
            "winningPkrBalance" to (userWinning + deltaPrize).coerceAtLeast(0L),
            "totalKills" to updatedTotalKills,
            "totalWonPkr" to updatedTotalWon,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        val lbData =
          buildMap<String, Any> {
            put("userId", registration.userId)
            put("displayName", displayName)
            if (photoUrl != null) put("photoUrl", photoUrl)
            put("totalWonPkr", updatedTotalWon)
            put("totalKills", updatedTotalKills)
            put("matchesPlayed", userMatches)
            put("updatedAt", FieldValue.serverTimestamp())
          }
        if (lbSnap.exists()) {
          transaction.update(lbRef, lbData)
        } else {
          transaction.set(lbRef, lbData)
        }
        if (deltaPrize > 0L) {
          transaction.set(
            txRef,
            mapOf(
              "userId" to registration.userId,
              "type" to TxType.WINNING.name,
              "amountPkr" to deltaPrize,
              "method" to TxMethod.PRIZE.name,
              "tournamentId" to registration.tournamentId,
              "note" to "Prize: ${registration.tournamentTitle} ($kills kills)".take(200),
              "status" to TxStatus.COMPLETED.name,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, regRef.path)
      Result.failure(e)
    }
  }

  // --- DIRECT ADMIN CHAT ---

  suspend fun sendChatMessage(
    chatUserId: String,
    isAdminSender: Boolean,
    text: String,
    attachment: PreparedAttachment? = null,
  ): Result<Unit> {
    val sender = auth.currentUser ?: return Result.failure(IllegalStateException("Please sign in with Google first."))
    val cleanText = text.trim().take(2000)
    if (cleanText.isEmpty() && attachment == null) {
      return Result.failure(IllegalArgumentException("Write a message or attach a photo, file, or video."))
    }
    val type = attachment?.type ?: ChatMessageType.TEXT
    val senderName =
      (sender.displayName?.trim().orEmpty()
        .ifBlank { sender.email?.substringBefore("@").orEmpty().ifBlank { if (isAdminSender) "Admin" else "Player" } })
        .take(60)
    val senderRole = if (isAdminSender) ChatSenderRole.ADMIN else ChatSenderRole.USER
    val chatRef = db.collection("supportChats").document(chatUserId)
    val messageRef = chatRef.collection("messages").document()

    return try {
      val msgPayload =
        buildMap<String, Any> {
          put("chatUserId", chatUserId)
          put("senderId", sender.uid)
          put("senderRole", senderRole.name)
          put("senderName", senderName)
          put("type", type.name)
          if (cleanText.isNotEmpty()) put("text", cleanText)
          if (attachment != null) {
            if (attachment.fileName.isNotBlank()) put("fileName", attachment.fileName.take(180))
            if (attachment.mimeType.isNotBlank()) put("mimeType", attachment.mimeType.take(120))
            put("fileSizeBytes", attachment.fileSizeBytes.coerceAtLeast(0L))
            if (attachment.mediaData.isNotBlank()) put("mediaData", attachment.mediaData)
            if (attachment.thumbnailData.isNotBlank()) put("thumbnailData", attachment.thumbnailData)
            if (attachment.chunks.isNotEmpty()) put("chunkCount", attachment.chunks.size.toLong())
          }
          put("createdAt", FieldValue.serverTimestamp())
        }

      // Upload video chunks first so recipients see a ready-to-play message immediately when it appears.
      if (attachment != null && attachment.chunks.isNotEmpty()) {
        attachment.chunks.forEachIndexed { index, chunkBase64 ->
          messageRef.collection("chunks").document(index.toString())
            .set(
              mapOf(
                "chatUserId" to chatUserId,
                "chunkIndex" to index.toLong(),
                "data" to chunkBase64,
              ),
            ).await()
        }
      }

      messageRef.set(msgPayload).await()

      val previewText =
        when {
          cleanText.isNotEmpty() -> cleanText.take(280)
          type == ChatMessageType.PHOTO -> "Sent a photo"
          type == ChatMessageType.VIDEO -> "Sent a video (${attachment?.fileName ?: "video.mp4"})".take(280)
          type == ChatMessageType.FILE -> "Sent a file: ${attachment?.fileName ?: "attachment"}".take(280)
          else -> "New message"
        }

      val chatSnap = chatRef.get().await()
      if (!chatSnap.exists()) {
        val safeEmail = sender.email?.trim().orEmpty().ifBlank { "${chatUserId}@user.local" }.take(120)
        val safePhoto = sender.photoUrl?.toString()?.takeIf { it.isNotBlank() && it.length <= 500 }
        chatRef.set(
          buildMap<String, Any> {
            put("userId", chatUserId)
            put("displayName", senderName)
            put("email", safeEmail)
            if (safePhoto != null) put("photoUrl", safePhoto)
            put("lastMessageText", previewText)
            put("lastMessageType", type.name)
            put("lastSenderRole", senderRole.name)
            put("unreadByAdmin", !isAdminSender)
            put("unreadCountAdmin", if (isAdminSender) 0L else 1L)
            put("unreadByUser", isAdminSender)
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
          },
        ).await()
      } else {
        val existingUnreadCount = chatSnap.getLong("unreadCountAdmin") ?: 0L
        val existingUnreadByAdmin = chatSnap.getBoolean("unreadByAdmin") ?: false
        val updates =
          buildMap<String, Any> {
            put("lastMessageText", previewText)
            put("lastMessageType", type.name)
            put("lastSenderRole", senderRole.name)
            if (isAdminSender) {
              put("unreadByUser", true)
              put("unreadByAdmin", existingUnreadByAdmin)
              put("unreadCountAdmin", existingUnreadCount)
            } else {
              put("displayName", senderName)
              put("unreadByAdmin", true)
              put("unreadCountAdmin", (existingUnreadCount + 1L).coerceAtMost(100_000L))
              put("unreadByUser", false)
            }
            put("updatedAt", FieldValue.serverTimestamp())
          }
        chatRef.update(updates).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, messageRef.path)
      Result.failure(e)
    }
  }

  suspend fun markChatReadByAdmin(chatUserId: String): Result<Unit> {
    val chatRef = db.collection("supportChats").document(chatUserId)
    return try {
      chatRef.update(
        mapOf(
          "unreadByAdmin" to false,
          "unreadCountAdmin" to 0L,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, chatRef.path)
      Result.failure(e)
    }
  }

  suspend fun markChatReadByUser(chatUserId: String): Result<Unit> {
    val chatRef = db.collection("supportChats").document(chatUserId)
    return try {
      val snap = chatRef.get().await()
      if (snap.exists() && snap.getBoolean("unreadByUser") == true) {
        chatRef.update(
          mapOf(
            "unreadByUser" to false,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, chatRef.path)
      Result.failure(e)
    }
  }

  suspend fun loadChatVideoBytes(chatUserId: String, messageId: String): Result<ByteArray> {
    val chunksRef = db.collection("supportChats").document(chatUserId)
      .collection("messages").document(messageId)
      .collection("chunks")
    return try {
      val snap = chunksRef.get().await()
      val ordered = snap.documents
        .sortedBy { it.getLong("chunkIndex") ?: 0L }
      if (ordered.isEmpty()) {
        return Result.failure(IllegalStateException("Video data not found."))
      }
      val output = ByteArrayOutputStream()
      for (doc in ordered) {
        val base64 = doc.getString("data").orEmpty()
        val raw = Base64.decode(base64, Base64.DEFAULT)
        output.write(raw)
      }
      Result.success(output.toByteArray())
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, chunksRef.path)
      Result.failure(e)
    }
  }
}
