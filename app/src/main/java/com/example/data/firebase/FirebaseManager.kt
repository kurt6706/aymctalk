package com.example.data.firebase

import android.content.Context
import android.util.Log
import com.example.data.model.*
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class FirebaseManager private constructor(private val context: Context) {
    private val TAG = "FirebaseManager"
    private var firestore: FirebaseFirestore? = null
    private var isInitialized = false

    init {
        try {
            // Securely initialize Firebase app with safety checks
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            firestore = FirebaseFirestore.getInstance()
            isInitialized = true
            Log.i(TAG, "Firebase initialized successfully.")
        } catch (e: Exception) {
            Log.e(TAG, "Firebase initialization failed: ${e.message}. Please check google-services.json configuration.", e)
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: FirebaseManager? = null

        fun getInstance(context: Context): FirebaseManager {
            return INSTANCE ?: synchronized(this) {
                val instance = FirebaseManager(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }

    fun isFirebaseReady(): Boolean = isInitialized && firestore != null

    // ----------------------------------------------------
    // User Sync Methods
    // ----------------------------------------------------
    fun syncUserToCloud(user: User) {
        if (!isFirebaseReady()) return
        val data = hashMapOf(
            "id" to user.id,
            "username" to user.username,
            "nickname" to user.nickname,
            "rank" to user.rank.name,
            "status" to user.status.name,
            "customStatus" to user.customStatus,
            "avatarUrl" to user.avatarUrl,
            "latitude" to user.latitude,
            "longitude" to user.longitude,
            "speed" to user.speed,
            "lastActive" to user.lastActive
        )
        firestore?.collection("users")?.document(user.id)?.set(data)
            ?.addOnFailureListener { Log.e(TAG, "Error syncing user to cloud", it) }
    }

    // ----------------------------------------------------
    // Room Sync Methods
    // ----------------------------------------------------
    fun syncRoomToCloud(room: Room) {
        if (!isFirebaseReady()) return
        val data = hashMapOf(
            "id" to room.id,
            "name" to room.name,
            "description" to room.description,
            "iconUrl" to room.iconUrl,
            "isPrivate" to room.isPrivate,
            "passwordHash" to room.passwordHash,
            "category" to room.category,
            "isTemporary" to room.isTemporary,
            "memberCount" to room.memberCount,
            "pinned" to room.pinned,
            "favorite" to room.favorite,
            "creatorId" to room.creatorId
        )
        firestore?.collection("rooms")?.document(room.id)?.set(data)
            ?.addOnFailureListener { Log.e(TAG, "Error syncing room to cloud", it) }
    }

    fun deleteRoomFromCloud(roomId: String) {
        if (!isFirebaseReady()) return
        firestore?.collection("rooms")?.document(roomId)?.delete()
            ?.addOnFailureListener { Log.e(TAG, "Error deleting room from cloud", it) }
    }

    // ----------------------------------------------------
    // Message Sync Methods
    // ----------------------------------------------------
    fun syncMessageToCloud(message: Message) {
        if (!isFirebaseReady()) return
        val data = hashMapOf(
            "id" to message.id,
            "roomId" to message.roomId,
            "userId" to message.userId,
            "username" to message.username,
            "userRank" to message.userRank.name,
            "text" to message.text,
            "timestamp" to message.timestamp,
            "imageUrl" to message.imageUrl,
            "voiceDuration" to message.voiceDuration,
            "isPinned" to message.isPinned
        )
        firestore?.collection("messages")?.document(message.id)?.set(data)
            ?.addOnFailureListener { Log.e(TAG, "Error syncing message to cloud", it) }
    }

    // Real-time remote room chat stream flow
    fun listenToRoomMessages(roomId: String): Flow<List<Message>> = callbackFlow {
        if (!isFirebaseReady()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener: ListenerRegistration? = firestore?.collection("messages")
            ?.whereEqualTo("roomId", roomId)
            ?.orderBy("timestamp")
            ?.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Error listening to messages for room $roomId", error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val messages = snapshot.documents.mapNotNull { doc ->
                        try {
                            Message(
                                id = doc.getString("id") ?: doc.id,
                                roomId = doc.getString("roomId") ?: roomId,
                                userId = doc.getString("userId") ?: "",
                                username = doc.getString("username") ?: "",
                                userRank = ClubRank.valueOf(doc.getString("userRank") ?: "MEMBER"),
                                text = doc.getString("text") ?: "",
                                timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis(),
                                imageUrl = doc.getString("imageUrl") ?: "",
                                voiceDuration = doc.getLong("voiceDuration")?.toInt() ?: 0,
                                isPinned = doc.getBoolean("isPinned") ?: false
                            )
                        } catch (e: Exception) {
                            null
                        }
                    }
                    trySend(messages)
                }
            }

        awaitClose {
            listener?.remove()
        }
    }
}
