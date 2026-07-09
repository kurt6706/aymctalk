package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.*
import com.example.data.repository.*
import com.example.map.LocationTracker
import com.example.service.BackgroundVoiceService
import com.example.voice.AudioEngine
import com.example.voice.ConnectionState
import com.example.voice.LiveKitConnectionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.util.UUID

class VoiceViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "VoiceViewModel"

    // Database and Repositories setup
    private val db = AppDatabase.getDatabase(application)
    val userRepository = UserRepository(db.userDao())
    val roomRepository = RoomRepository(db.roomDao())
    val messageRepository = MessageRepository(db.messageDao())
    val logRepository = LogRepository(db.logDao())
    val authRepository: IAuthRepository = AuthRepository()

    // Voice Engine and LiveKit state
    val audioEngine = AudioEngine(application)
    val connectionManager = LiveKitConnectionManager(application, audioEngine)
    val locationTracker = LocationTracker(application)

    // UI state flows
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError

    private val _linkedGoogleEmail = MutableStateFlow<String?>(null)
    val linkedGoogleEmail: StateFlow<String?> = _linkedGoogleEmail

    fun linkGoogleAccount(email: String) {
        _linkedGoogleEmail.value = email
        viewModelScope.launch {
            logRepository.saveLog("INFO", "Google Account linked: $email")
        }
    }

    fun unlinkGoogleAccount() {
        _linkedGoogleEmail.value = null
        viewModelScope.launch {
            logRepository.saveLog("INFO", "Google Account unlinked")
        }
    }

    val rooms: StateFlow<List<Room>> = roomRepository.allRooms
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeRoom = connectionManager.connectedRoom
    val connectionState = connectionManager.connectionState
    val activeRiders = connectionManager.activeRiders

    private val _currentRoomId = MutableStateFlow("")
    val messages: StateFlow<List<Message>> = _currentRoomId
        .flatMapLatest { id ->
            if (id.isEmpty()) flowOf(emptyList()) else messageRepository.getMessagesForRoom(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val speedKmh = locationTracker.speedKmh
    val distanceToRun = locationTracker.distanceToRun
    val etaMinutes = locationTracker.etaMinutes
    val currentUserLocation = locationTracker.currentLocation

    val systemLogs: StateFlow<List<LogEntry>> = logRepository.allLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Settings
    private val _themeMode = MutableStateFlow("dark") // dark, light, system
    val themeMode: StateFlow<String> = _themeMode

    private val _language = MutableStateFlow("en") // en, tr
    val language: StateFlow<String> = _language

    private val _micGain = MutableStateFlow(1.0f)
    val micGain: StateFlow<Float> = _micGain

    private val _speakerVolume = MutableStateFlow(1.0f)
    val speakerVolume: StateFlow<Float> = _speakerVolume

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted

    private val _isPttMode = MutableStateFlow(true)
    val isPttMode: StateFlow<Boolean> = _isPttMode

    private val _vadSensitivityDb = MutableStateFlow(-45f)
    val vadSensitivityDb: StateFlow<Float> = _vadSensitivityDb

    init {
        // Pre-populate core permanent motorcycle club channels if none exist
        viewModelScope.launch(Dispatchers.IO) {
            prepopulateDefaultChannels()
            logRepository.saveLog("INFO", "AYMC Voice Engine initialized successfully.")
        }
    }

    private suspend fun prepopulateDefaultChannels() {
        val existing = db.roomDao().getRoomById("room_main")
        if (existing == null) {
            val mainClubhouse = Room(
                id = "room_main",
                name = "Main Clubhouse",
                description = "General voice channel for all club members to congregate and talk bikes.",
                category = "General Channels",
                pinned = true,
                favorite = true,
                memberCount = 14
            )
            val ridePlanning = Room(
                id = "room_planning",
                name = "Ride Run Prep",
                description = "Road Captains and members plan upcoming Sunday cruise runs.",
                category = "General Channels",
                memberCount = 8
            )
            val roadCaptains = Room(
                id = "room_captains",
                name = "Road Captain Board",
                description = "Strictly restricted board meeting channel for Road Captain Officers.",
                category = "Officer Channels",
                isPrivate = true,
                pinned = true,
                memberCount = 4
            )
            val mechanicShop = Room(
                id = "room_mechanic",
                name = "The Garage Hub",
                description = "Discuss bike modifications, grease monkey logs, and custom dyno tunes.",
                category = "Casual Lounges",
                memberCount = 6
            )

            roomRepository.saveRoom(mainClubhouse)
            roomRepository.saveRoom(ridePlanning)
            roomRepository.saveRoom(roadCaptains)
            roomRepository.saveRoom(mechanicShop)
        }
    }

    fun loginGuest(username: String, nickname: String, rank: ClubRank) {
        if (username.isBlank() || nickname.isBlank()) {
            _authError.value = "Username and Nickname cannot be blank"
            return
        }

        viewModelScope.launch {
            val uuid = "user_" + UUID.randomUUID().toString().take(6)
            val guestUser = User(
                id = uuid,
                username = username.trim(),
                nickname = nickname.trim(),
                rank = rank,
                status = UserStatus.ONLINE,
                customStatus = "Ready to Ride 🏍️"
            )
            userRepository.saveUser(guestUser)
            _currentUser.value = guestUser
            _authError.value = null
            logRepository.saveLog("INFO", "Guest logged in: ${guestUser.nickname} (${guestUser.rank.label})")

            // Start Location telemetry for Maps overlay
            locationTracker.startTracking()
        }
    }

    fun loginEmail(email: String, passcode: String) {
        if (email.isBlank() || passcode.isBlank()) {
            _authError.value = "Credentials cannot be blank"
            return
        }

        viewModelScope.launch {
            val result = authRepository.loginWithEmail(email, passcode)
            result.onSuccess { user ->
                userRepository.saveUser(user)
                _currentUser.value = user
                _authError.value = null
                logRepository.saveLog("INFO", "Logged in user: ${user.nickname}")
                locationTracker.startTracking()
            }.onFailure { exception ->
                _authError.value = exception.message ?: "Authentication failed"
                logRepository.saveLog("ERROR", "Login failed for $email: ${exception.message}")
            }
        }
    }

    fun loginWithGoogle(email: String, displayName: String) {
        viewModelScope.launch {
            val result = authRepository.loginWithGoogle(email, displayName)
            result.onSuccess { user ->
                userRepository.saveUser(user)
                _currentUser.value = user
                _authError.value = null
                _linkedGoogleEmail.value = email
                logRepository.saveLog("INFO", "Google login successful: ${user.nickname}")
                locationTracker.startTracking()
            }.onFailure { exception ->
                _authError.value = exception.message ?: "Google login failed"
                logRepository.saveLog("ERROR", "Google login failed: ${exception.message}")
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            val user = _currentUser.value
            if (user != null) {
                userRepository.deleteUser(user)
                logRepository.saveLog("INFO", "User logged out: ${user.nickname}")
            }
            authRepository.logout()
            leaveActiveRoom()
            locationTracker.stopTracking()
            _currentUser.value = null
        }
    }

    fun joinRoom(room: Room, password: String = "") {
        viewModelScope.launch {
            if (room.isPrivate && room.passwordHash.isNotEmpty() && room.passwordHash != password) {
                logRepository.saveLog("WARN", "Unauthorized entry attempt to Private Channel: ${room.name}")
                return@launch
            }

            leaveActiveRoom()

            // Connect using LiveKit simulation / signaling engine
            connectionManager.connect(
                serverUrl = "wss://livekit.aymc.voice:7880",
                room = room,
                token = "jwt_livekit_" + UUID.randomUUID().toString().take(8)
            )

            _currentRoomId.value = room.id
            logRepository.saveLog("INFO", "${_currentUser.value?.nickname ?: "Guest"} entered room: ${room.name}")

            // Trigger Foreground Service to maintain microphone streaming in background
            val context = getApplication<Application>()
            val serviceIntent = Intent(context, BackgroundVoiceService::class.java).apply {
                putExtra("ROOM_NAME", room.name)
            }
            context.startService(serviceIntent)
        }
    }

    fun leaveActiveRoom() {
        val room = activeRoom.value
        if (room != null) {
            connectionManager.disconnect()
            _currentRoomId.value = ""
            viewModelScope.launch {
                logRepository.saveLog("INFO", "${_currentUser.value?.nickname ?: "Guest"} left voice room: ${room.name}")
            }

            // Terminate background service
            val context = getApplication<Application>()
            val serviceIntent = Intent(context, BackgroundVoiceService::class.java).apply {
                action = "STOP_SERVICE"
            }
            context.startService(serviceIntent)
        }
    }

    fun createTemporaryRoom(name: String, category: String, description: String, isPrivate: Boolean, pass: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val newRoom = Room(
                id = "room_temp_" + UUID.randomUUID().toString().take(6),
                name = name.trim(),
                description = description.trim(),
                category = category,
                isPrivate = isPrivate,
                passwordHash = pass,
                isTemporary = true,
                memberCount = 1
            )
            roomRepository.saveRoom(newRoom)
            logRepository.saveLog("INFO", "Temporary Channel Created: ${newRoom.name} in $category")
            joinRoom(newRoom, pass)
        }
    }

    fun deleteRoom(room: Room) {
        viewModelScope.launch {
            if (activeRoom.value?.id == room.id) {
                leaveActiveRoom()
            }
            roomRepository.deleteRoomById(room.id)
            logRepository.saveLog("INFO", "Channel Deleted: ${room.name}")
        }
    }

    fun sendMessage(text: String) {
        val user = _currentUser.value ?: return
        val currentRoom = activeRoom.value ?: return
        if (text.isBlank()) return

        viewModelScope.launch {
            val newMessage = Message(
                id = "msg_" + UUID.randomUUID().toString().take(8),
                roomId = currentRoom.id,
                userId = user.id,
                username = user.nickname,
                userRank = user.rank,
                text = text.trim()
            )
            messageRepository.saveMessage(newMessage)

            // Simulate quick response from a clubmate in room chat
            delay(1500)
            val riders = activeRiders.value
            if (riders.isNotEmpty()) {
                val responder = riders.random()
                val responseMsg = Message(
                    id = "msg_" + UUID.randomUUID().toString().take(8),
                    roomId = currentRoom.id,
                    userId = responder.id,
                    username = responder.nickname,
                    userRank = responder.rank,
                    text = "Roger that, ${user.nickname}! Cruising steady. 🏍️💨"
                )
                messageRepository.saveMessage(responseMsg)
            }
        }
    }

    // Audio Calibrations
    fun setMicGain(gain: Float) {
        _micGain.value = gain
        audioEngine.micGain = gain
    }

    fun setSpeakerVolume(volume: Float) {
        _speakerVolume.value = volume
        audioEngine.speakerVolume = volume
    }

    fun toggleMute() {
        val state = !_isMuted.value
        _isMuted.value = state
        audioEngine.isMuted = state
    }

    fun togglePttMode(ptt: Boolean) {
        _isPttMode.value = ptt
        audioEngine.useVad = !ptt
    }

    fun togglePtt(pressed: Boolean) {
        if (_isPttMode.value) {
            audioEngine.isPttPressed = pressed
        }
    }

    fun setVadSensitivity(db: Float) {
        _vadSensitivityDb.value = db
        audioEngine.vadThresholdDb = db
    }

    // Administrative Powers
    fun kickUserFromVoice(riderId: String, riderNickname: String) {
        viewModelScope.launch {
            connectionManager.kickRider(riderId)
            logRepository.saveLog("ACTION", "KICK: $riderNickname was kicked from active voice room.")
        }
    }

    fun banUserFromVoice(riderNickname: String) {
        viewModelScope.launch {
            logRepository.saveLog("ACTION", "BAN: $riderNickname was banned from the server.")
        }
    }

    fun changeLanguage(lang: String) {
        _language.value = lang
    }

    fun changeTheme(theme: String) {
        _themeMode.value = theme
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.stopEngine()
        connectionManager.disconnect()
        locationTracker.stopTracking()
    }
}
