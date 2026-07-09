package com.example.data.repository

import com.example.data.local.*
import com.example.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class UserRepository(private val userDao: UserDao) : IUserRepository {
    override val allUsers: Flow<List<User>> = userDao.getAllUsers()

    override suspend fun getUserById(id: String): User? = withContext(Dispatchers.IO) {
        userDao.getUserById(id)
    }

    override suspend fun saveUser(user: User) = withContext(Dispatchers.IO) {
        userDao.insertUser(user)
    }

    override suspend fun deleteUser(user: User) = withContext(Dispatchers.IO) {
        userDao.deleteUser(user)
    }
}

class RoomRepository(private val roomDao: RoomDao) : IRoomRepository {
    override val allRooms: Flow<List<Room>> = roomDao.getAllRooms()

    override suspend fun getRoomById(id: String): Room? = withContext(Dispatchers.IO) {
        roomDao.getRoomById(id)
    }

    override suspend fun saveRoom(room: Room) = withContext(Dispatchers.IO) {
        roomDao.insertRoom(room)
    }

    override suspend fun updateRoom(room: Room) = withContext(Dispatchers.IO) {
        roomDao.updateRoom(room)
    }

    override suspend fun deleteRoomById(id: String) = withContext(Dispatchers.IO) {
        roomDao.deleteRoomById(id)
    }
}

class MessageRepository(private val messageDao: MessageDao) : IMessageRepository {
    override fun getMessagesForRoom(roomId: String): Flow<List<Message>> = messageDao.getMessagesForRoom(roomId)

    override suspend fun saveMessage(message: Message) = withContext(Dispatchers.IO) {
        messageDao.insertMessage(message)
    }

    override suspend fun deleteMessageById(id: String) = withContext(Dispatchers.IO) {
        messageDao.deleteMessageById(id)
    }
}

class LogRepository(private val logDao: LogDao) {
    val allLogs: Flow<List<LogEntry>> = logDao.getAllLogs()

    suspend fun saveLog(level: String, message: String) = withContext(Dispatchers.IO) {
        val log = LogEntry(level = level, message = message)
        logDao.insertLog(log)
    }
}
