package com.example.data.repository

import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

interface IUserRepository {
    val allUsers: Flow<List<User>>
    suspend fun getUserById(id: String): User?
    suspend fun saveUser(user: User)
    suspend fun deleteUser(user: User)
}

interface IRoomRepository {
    val allRooms: Flow<List<Room>>
    suspend fun getRoomById(id: String): Room?
    suspend fun saveRoom(room: Room)
    suspend fun updateRoom(room: Room)
    suspend fun deleteRoomById(id: String)
}

interface IMessageRepository {
    fun getMessagesForRoom(roomId: String): Flow<List<Message>>
    suspend fun saveMessage(message: Message)
    suspend fun deleteMessageById(id: String)
}
