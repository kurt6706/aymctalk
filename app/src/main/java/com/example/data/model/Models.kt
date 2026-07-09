package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ClubRank(val label: String, val level: Int) {
    OWNER("Owner", 6),
    SUPER_ADMIN("Super Admin", 5),
    ADMIN("Admin", 4),
    MODERATOR("Moderator", 3),
    ROAD_CAPTAIN("Road Captain", 2),
    MEMBER("Member", 1),
    GUEST("Guest", 0)
}

enum class UserStatus(val label: String) {
    ONLINE("Online"),
    OFFLINE("Offline"),
    AWAY("Away"),
    BUSY("Busy"),
    INVISIBLE("Invisible")
}

@Entity(tableName = "users")
data class User(
    @PrimaryKey val id: String,
    val username: String,
    val nickname: String,
    val rank: ClubRank,
    val status: UserStatus,
    val customStatus: String = "",
    val avatarUrl: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val speed: Float = 0.0f,
    val lastActive: Long = System.currentTimeMillis()
)

@Entity(tableName = "rooms")
data class Room(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val iconUrl: String = "",
    val isPrivate: Boolean = false,
    val passwordHash: String = "",
    val category: String = "General",
    val isTemporary: Boolean = false,
    val memberCount: Int = 0,
    val pinned: Boolean = false,
    val favorite: Boolean = false,
    val creatorId: String = ""
)

@Entity(tableName = "messages")
data class Message(
    @PrimaryKey val id: String,
    val roomId: String,
    val userId: String,
    val username: String,
    val userRank: ClubRank,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val imageUrl: String = "",
    val voiceDuration: Int = 0, // In seconds, for audio messages
    val isPinned: Boolean = false
)

@Entity(tableName = "system_logs")
data class LogEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val level: String, // INFO, WARN, ERROR, ACTION
    val message: String
)
