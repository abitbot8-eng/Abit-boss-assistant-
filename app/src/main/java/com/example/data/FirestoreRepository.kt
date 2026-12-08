package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.model.EmergencyContact
import com.example.model.MemoryItem
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

class FirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth? = runCatching { Firebase.auth }.getOrNull()
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth?.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to sync with Firestore.")
    }

    fun observeMemories(userId: String): Flow<List<MemoryItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/memories"
        emitAll(
            db.collection("users").document(uid).collection("memories")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MemoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.pinned }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addMemory(title: String, content: String, category: String, pinned: Boolean): Result<Unit> {
        var path = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/memories"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            val cleanContent = content.trim().take(2000)
            val cleanCat = category.trim().ifBlank { "General" }.take(40)
            require(cleanTitle.isNotEmpty() && cleanContent.isNotEmpty()) { "Title and content are required." }
            val ref = db.collection("users").document(uid).collection("memories").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "content" to cleanContent,
                "category" to cleanCat,
                "pinned" to pinned,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMemory(memoryId: String, title: String, content: String, category: String, pinned: Boolean): Result<Unit> {
        var path = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/memories/$memoryId"
        return try {
            val uid = requireUserId()
            require(memoryId.isNotBlank()) { "Memory ID must not be blank." }
            val ref = db.collection("users").document(uid).collection("memories").document(memoryId)
            path = ref.path
            ref.update(
                mapOf(
                    "title" to title.trim().take(120),
                    "content" to content.trim().take(2000),
                    "category" to category.trim().ifBlank { "General" }.take(40),
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(memoryId: String): Result<Unit> {
        var path = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/memories/$memoryId"
        return try {
            val uid = requireUserId()
            require(memoryId.isNotBlank()) { "Memory ID must not be blank." }
            val ref = db.collection("users").document(uid).collection("memories").document(memoryId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllMemories(): Result<Unit> {
        var path = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/memories"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("memories")
            path = col.path
            val docs = col.get().await().documents
            val batch = db.batch()
            docs.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeEmergencyContacts(userId: String): Flow<List<EmergencyContact>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/emergencyContacts"
        emitAll(
            db.collection("users").document(uid).collection("emergencyContacts")
                .snapshots()
                .map { snap -> snap.toObjects(EmergencyContact::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addEmergencyContact(name: String, phone: String, relationship: String): Result<Unit> {
        var path = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/emergencyContacts"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            val cleanPhone = phone.trim().take(30)
            val cleanRel = relationship.trim().ifBlank { "Family" }.take(40)
            require(cleanName.isNotEmpty() && cleanPhone.length >= 3) { "Valid name and phone number required." }
            val ref = db.collection("users").document(uid).collection("emergencyContacts").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "phoneNumber" to cleanPhone,
                    "relationship" to cleanRel,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteEmergencyContact(contactId: String): Result<Unit> {
        var path = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/emergencyContacts/$contactId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("emergencyContacts").document(contactId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertUserProfile(profile: UserProfile): Result<Unit> {
        var path = "users/${auth?.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "ownerName" to profile.ownerName.ifBlank { "Owner" }.take(80),
                        "preferredLanguage" to profile.preferredLanguage,
                        "preferredVoice" to profile.preferredVoice.ifBlank { "Natural Female" }.take(80),
                        "characterStyle" to profile.characterStyle.ifBlank { "Cute Anime Girl" }.take(60),
                        "wakePhrase" to profile.wakePhrase.ifBlank { "LUMI TURN ON" }.take(60),
                        "avatarMode" to profile.avatarMode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "ownerName" to profile.ownerName.ifBlank { "Owner" }.take(80),
                        "preferredLanguage" to profile.preferredLanguage,
                        "preferredVoice" to profile.preferredVoice.ifBlank { "Natural Female" }.take(80),
                        "characterStyle" to profile.characterStyle.ifBlank { "Cute Anime Girl" }.take(60),
                        "wakePhrase" to profile.wakePhrase.ifBlank { "LUMI TURN ON" }.take(60),
                        "avatarMode" to profile.avatarMode,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
