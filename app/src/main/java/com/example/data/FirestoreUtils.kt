package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

val ADMIN_EMAILS = setOf(
  "imransaim609@gmail.com",
  "sohaib587453@gmail.com",
)

enum class OperationType(val value: String) {
  CREATE("create"),
  UPDATE("update"),
  DELETE("delete"),
  LIST("list"),
  GET("get"),
  WRITE("write"),
}

/**
 * Provides the provisioned named Cloud Firestore instance configured with MemoryCacheSettings
 * ONLY so zero tournament, wallet, or player data is persisted to local device storage.
 */
object FirestoreProvider {
  @Volatile private var configuredDatabaseId: String? = null

  fun getDatabase(databaseId: String): FirebaseFirestore {
    val db = FirebaseFirestore.getInstance(databaseId)
    if (configuredDatabaseId != databaseId) {
      synchronized(this) {
        if (configuredDatabaseId != databaseId) {
          try {
            val settings =
              FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
                .build()
            db.firestoreSettings = settings
          } catch (e: IllegalStateException) {
            Log.w("FirestoreProvider", "Firestore settings already initialized: ${e.message}")
          }
          configuredDatabaseId = databaseId
        }
      }
    }
    return db
  }
}

fun handleFirestoreError(
  exception: Throwable,
  operationType: OperationType,
  path: String?,
): String {
  val causes = generateSequence(exception) { it.cause }
  val rootError =
    causes.firstOrNull { it is FirebaseFirestoreException }
      ?: causes.firstOrNull { it !is CancellationException }
      ?: exception

  val currentUser = Firebase.auth.currentUser
  val providerInfoList =
    currentUser?.providerData?.map { provider ->
      JSONObject().apply {
        put("providerId", provider.providerId)
        put("email", provider.email)
      }
    } ?: emptyList()

  val authInfoJson =
    JSONObject().apply {
      put("userId", currentUser?.uid)
      put("email", currentUser?.email)
      put("emailVerified", currentUser?.isEmailVerified)
      put("tenantId", currentUser?.tenantId)
      put("providerInfo", JSONArray(providerInfoList))
    }

  val errorInfoJson =
    JSONObject().apply {
      put("error", rootError.message ?: rootError.toString())
      put("operationType", operationType.value)
      put("path", path)
      put("authInfo", authInfoJson)
    }

  val jsonString = errorInfoJson.toString()
  Log.e("FirestoreError", "Firestore Error: $jsonString")
  return jsonString
}

fun extractFirestoreRootError(error: Throwable): Throwable? {
  val firestoreError =
    generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
  if (firestoreError == null && error is CancellationException) {
    return null
  }
  return firestoreError ?: error
}

fun isAdminUser(email: String?, emailVerified: Boolean): Boolean =
  emailVerified && email?.trim()?.lowercase() in ADMIN_EMAILS
