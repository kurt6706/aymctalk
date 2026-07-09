package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ClubRank
import com.example.data.model.Room
import com.example.ui.viewmodel.VoiceViewModel
import com.example.voice.ConnectedRider
import com.example.voice.ConnectionState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboard(
    viewModel: VoiceViewModel,
    onLogout: () -> Unit
) {
    var activeTab by remember { mutableStateOf(0) } // 0=Rooms, 1=Map, 2=Chat, 3=Friends, 4=Admin, 5=Settings
    val currentUser by viewModel.currentUser.collectAsState()
    val activeRoom by viewModel.activeRoom.collectAsState()
    val connectionState by viewModel.connectionState.collectAsState()
    val activeRiders by viewModel.activeRiders.collectAsState()

    // Temporary room creation dialog state
    var showCreateDialog by remember { mutableStateOf(false) }
    var newRoomName by remember { mutableStateOf("") }
    var newRoomCategory by remember { mutableStateOf("General Channels") }
    var newRoomDesc by remember { mutableStateOf("") }
    var newRoomPrivate by remember { mutableStateOf(false) }
    var newRoomPass by remember { mutableStateOf("") }

    // Dynamic high-contrast slate gradient theme setup
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0A0C), Color(0xFF141418), Color(0xFF0A0A0C))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Glassmorphic Top Brand Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(Color.White.copy(alpha = 0.03f))
                    .border(0.dp, Color.Transparent)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.TwoWheeler,
                        contentDescription = "AYMC Logo",
                        tint = Color(0xFFFF9F1C),
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "AYMC Voice",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    // Connection Status Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when (connectionState) {
                                    ConnectionState.CONNECTED -> Color(0xFF2EC4B6).copy(alpha = 0.15f)
                                    ConnectionState.CONNECTING -> Color(0xFFFF9F1C).copy(alpha = 0.15f)
                                    else -> Color.White.copy(alpha = 0.08f)
                                }
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = when (connectionState) {
                                ConnectionState.CONNECTED -> "CONNECTED"
                                ConnectionState.CONNECTING -> "TUNING..."
                                ConnectionState.RECONNECTING -> "RETRYING..."
                                else -> "OFFLINE"
                            },
                            color = when (connectionState) {
                                ConnectionState.CONNECTED -> Color(0xFF2EC4B6)
                                ConnectionState.CONNECTING -> Color(0xFFFF9F1C)
                                else -> Color.White.copy(alpha = 0.5f)
                            },
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Profile card quick logout action
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { viewModel.logout(); onLogout() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = currentUser?.nickname ?: "Rider",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Default.ExitToApp,
                        contentDescription = "Exit Engine",
                        tint = Color(0xFFE63946),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Tab Page Contents
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (activeTab) {
                    0 -> RoomsTab(viewModel) { showCreateDialog = true }
                    1 -> MapTab(viewModel)
                    2 -> ChatTab(viewModel)
                    3 -> FriendsTab(viewModel)
                    4 -> AdminTab(viewModel)
                    5 -> SettingsTab(viewModel)
                }

                // Beautiful Active Floating Voice overlay panel
                if (activeRoom != null) {
                    ActiveVoiceWidget(
                        viewModel = viewModel,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(16.dp)
                    )
                }
            }

            // High Fidelity Bottom Navigation Bar
            NavigationBar(
                containerColor = Color(0xFF141418),
                tonalElevation = 8.dp,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                val tabs = listOf(
                    Triple("Rooms", Icons.Default.VolumeUp, 0),
                    Triple("Map", Icons.Default.Map, 1),
                    Triple("Chat", Icons.AutoMirrored.Filled.Chat, 2),
                    Triple("Friends", Icons.Default.Group, 3),
                    Triple("Admin", Icons.Default.Security, 4),
                    Triple("Settings", Icons.Default.Settings, 5)
                )

                tabs.forEach { (label, icon, index) ->
                    val selected = activeTab == index
                    NavigationBarItem(
                        selected = selected,
                        onClick = { activeTab = index },
                        icon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (selected) Color(0xFFFF9F1C) else Color.White.copy(alpha = 0.5f)
                            )
                        },
                        label = {
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color(0xFFFF9F1C) else Color.White.copy(alpha = 0.5f)
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = Color(0xFFFF9F1C).copy(alpha = 0.1f)
                        )
                    )
                }
            }
        }

        // Temporary Room Builder Overlay Dialog
        if (showCreateDialog) {
            AlertDialog(
                onDismissRequest = { showCreateDialog = false },
                containerColor = Color(0xFF1E1E24),
                shape = RoundedCornerShape(24.dp),
                title = {
                    Text(
                        "Forge Temporary Channel",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = newRoomName,
                            onValueChange = { newRoomName = it },
                            label = { Text("Channel Name") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFFFF9F1C),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = newRoomDesc,
                            onValueChange = { newRoomDesc = it },
                            label = { Text("Description") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFFFF9F1C),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Privacy settings
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = newRoomPrivate,
                                onCheckedChange = { newRoomPrivate = it },
                                colors = CheckboxDefaults.colors(checkedColor = Color(0xFFFF9F1C))
                            )
                            Text("Password Protected", color = Color.White, fontSize = 14.sp)
                        }

                        if (newRoomPrivate) {
                            OutlinedTextField(
                                value = newRoomPass,
                                onValueChange = { newRoomPass = it },
                                label = { Text("Passcode") },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFFFF9F1C),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.createTemporaryRoom(
                                name = newRoomName,
                                category = newRoomCategory,
                                description = newRoomDesc,
                                isPrivate = newRoomPrivate,
                                pass = newRoomPass
                            )
                            showCreateDialog = false
                            newRoomName = ""
                            newRoomDesc = ""
                            newRoomPrivate = false
                            newRoomPass = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9F1C))
                    ) {
                        Text("Forge Channel", color = Color(0xFF0F0F11), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateDialog = false }) {
                        Text("Cancel", color = Color.White.copy(alpha = 0.6f))
                    }
                }
            )
        }
    }
}

// ==========================================
// ACTIVE VOICE FLOATING COMPOSE OVERLAY
// ==========================================
@Composable
fun ActiveVoiceWidget(
    viewModel: VoiceViewModel,
    modifier: Modifier = Modifier
) {
    val activeRoom by viewModel.activeRoom.collectAsState()
    val isSpeaking by viewModel.audioEngine.isSpeaking.collectAsState()
    val isMuted by viewModel.isMuted.collectAsState()
    val isPttMode by viewModel.isPttMode.collectAsState()
    val riders by viewModel.activeRiders.collectAsState()

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radarFade"
    )

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E24).copy(alpha = 0.95f)),
        modifier = modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isSpeaking) Color(0xFFFF9F1C) else Color.White.copy(alpha = 0.1f),
                RoundedCornerShape(24.dp)
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Room Title & Participants Indicators
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (isSpeaking) Color(0xFFFF9F1C) else Color(0xFF2EC4B6))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = activeRoom?.name ?: "Club Room",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${riders.size + 1} Riders Tuned In",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 11.sp
                        )
                    }
                }

                // Disconnect/Leave Action
                IconButton(
                    onClick = { viewModel.leaveActiveRoom() },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE63946).copy(alpha = 0.15f))
                ) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = "Leave",
                        tint = Color(0xFFE63946),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Row: Mute + Speaking Indicator list + PTT button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Quick Mute button
                IconButton(
                    onClick = { viewModel.toggleMute() },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (isMuted) Color(0xFFE63946) else Color.White.copy(alpha = 0.08f))
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = "Mute",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Direct Speaking Indicator listing (scrollable avatars or text dots)
                Row(
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Always show the user's speaking circle
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isSpeaking) Color(0xFFFF9F1C).copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f))
                            .border(1.dp, if (isSpeaking) Color(0xFFFF9F1C) else Color.Transparent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Me",
                            color = if (isSpeaking) Color(0xFFFF9F1C) else Color.White.copy(alpha = 0.6f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Remote active speaking list
                    riders.take(3).forEach { rider ->
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (rider.isSpeaking) Color(0xFF2EC4B6).copy(alpha = 0.15f) else Color.White.copy(alpha = 0.03f))
                                .border(1.dp, if (rider.isSpeaking) Color(0xFF2EC4B6) else Color.Transparent, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = rider.nickname.take(2).uppercase(),
                                color = if (rider.isSpeaking) Color(0xFF2EC4B6) else Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Tactile and Gorgeous Push-to-Talk / VAD indicator trigger
                if (isPttMode) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(64.dp)
                    ) {
                        if (isSpeaking) {
                            // Pulsing circular wave
                            Box(
                                modifier = Modifier
                                    .size((54 * pulseScale).dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFF9F1C).copy(alpha = pulseAlpha))
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(if (isSpeaking) Color(0xFFFF9F1C) else Color(0xFFFF9F1C).copy(alpha = 0.2f))
                                .border(2.dp, Color(0xFFFF9F1C), CircleShape)
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onPress = {
                                            viewModel.togglePtt(true)
                                            tryAwaitRelease()
                                            viewModel.togglePtt(false)
                                        }
                                    )
                                }
                                .testTag("ptt_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "PTT",
                                color = if (isSpeaking) Color(0xFF0F0F11) else Color(0xFFFF9F1C),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                } else {
                    // Voice Activity Mode indicator
                    Box(
                        modifier = Modifier
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF2EC4B6).copy(alpha = 0.1f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "AUTO VAD ACTIVE",
                            color = Color(0xFF2EC4B6),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// TAB 0: THE CHANNELS / ROOMS SCREEN
// ==========================================
@Composable
fun RoomsTab(
    viewModel: VoiceViewModel,
    onCreateChannelClick: () -> Unit
) {
    val rooms by viewModel.rooms.collectAsState()
    val activeRoom by viewModel.activeRoom.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Search header block
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Club Channels",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            // FAB-like Action
            IconButton(
                onClick = onCreateChannelClick,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFF9F1C).copy(alpha = 0.15f))
            ) {
                Icon(Icons.Default.Add, "Create Room", tint = Color(0xFFFF9F1C))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Categories List
        val categories = rooms.groupBy { it.category }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            categories.forEach { (category, categoryRooms) ->
                item {
                    Text(
                        text = category.uppercase(),
                        color = Color(0xFFFF9F1C),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                items(categoryRooms) { room ->
                    val isActive = activeRoom?.id == room.id
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.joinRoom(room) }
                            .border(
                                1.dp,
                                if (isActive) Color(0xFFFF9F1C).copy(alpha = 0.4f) else Color.White.copy(alpha = 0.05f),
                                RoundedCornerShape(16.dp)
                            ),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isActive) Color(0xFFFF9F1C).copy(alpha = 0.05f) else Color.White.copy(alpha = 0.02f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (room.isPrivate) Icons.Default.Lock else Icons.Default.TwoWheeler,
                                    contentDescription = null,
                                    tint = if (isActive) Color(0xFFFF9F1C) else Color.White.copy(alpha = 0.5f),
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = room.name,
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (room.pinned) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(Icons.Default.PushPin, "Pinned", tint = Color(0xFFFF9F1C), modifier = Modifier.size(12.dp))
                                        }
                                    }
                                    Text(
                                        text = room.description,
                                        color = Color.White.copy(alpha = 0.5f),
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // User Badge member count
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Headset, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(10.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = room.memberCount.toString(),
                                        color = Color.White.copy(alpha = 0.8f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// TAB 1: GPS CYBER RADER TRACKER MAP
// ==========================================
@Composable
fun MapTab(viewModel: VoiceViewModel) {
    val speed by viewModel.speedKmh.collectAsState()
    val distance by viewModel.distanceToRun.collectAsState()
    val eta by viewModel.etaMinutes.collectAsState()
    val riders by viewModel.activeRiders.collectAsState()

    var sweepAngle by remember { mutableStateOf(0f) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(16)
            sweepAngle = (sweepAngle + 2) % 360f
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Tactical Run Overlay",
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "GPS INTERACTION RADAR & TELEMETRY",
            color = Color(0xFFFF9F1C),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Cybernetic Tactical radar map draw canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF0F0F11))
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(24.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2, size.height / 2)
                val radius = size.width.coerceAtMost(size.height) * 0.45f

                // Draw radar rings
                drawCircle(Color(0xFFFF9F1C).copy(alpha = 0.05f), radius, center)
                drawCircle(Color(0xFFFF9F1C).copy(alpha = 0.1f), radius * 0.66f, center, style = Stroke(width = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))))
                drawCircle(Color(0xFFFF9F1C).copy(alpha = 0.15f), radius * 0.33f, center)

                // Crosshairs
                drawLine(Color(0xFFFF9F1C).copy(alpha = 0.15f), Offset(center.x - radius, center.y), Offset(center.x + radius, center.y))
                drawLine(Color(0xFFFF9F1C).copy(alpha = 0.15f), Offset(center.x, center.y - radius), Offset(center.x, center.y + radius))

                // Radar Sweeping indicator
                val sweepX = center.x + radius * Math.cos(Math.toRadians(sweepAngle.toDouble())).toFloat()
                val sweepY = center.y + radius * Math.sin(Math.toRadians(sweepAngle.toDouble())).toFloat()
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFF9F1C), Color.Transparent),
                        start = center,
                        end = Offset(sweepX, sweepY)
                    ),
                    start = center,
                    end = Offset(sweepX, sweepY),
                    strokeWidth = 3f
                )

                // User central marker
                drawCircle(Color(0xFFFF9F1C), 8f, center)
                drawCircle(Color(0xFFFF9F1C).copy(alpha = 0.3f), 20f, center, style = Stroke(width = 2f))

                // Draw virtual motorcycle club participants blips around center
                val offsets = listOf(
                    Offset(-150f, -120f) to "Iron_Rider",
                    Offset(180f, -80f) to "Leather_Jack",
                    Offset(-90f, 160f) to "Road_Queen",
                    Offset(220f, 120f) to "Night_Hawk"
                )

                offsets.forEach { (offset, name) ->
                    val point = Offset(center.x + offset.x, center.y + offset.y)
                    drawCircle(Color(0xFF2EC4B6), 6f, point)
                    drawCircle(Color(0xFF2EC4B6).copy(alpha = 0.2f), 15f, point, style = Stroke(width = 1f))
                }
            }

            // High Fidelity Speedometer & Telemetries overlays
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("CRUISE SPEED", color = Color.White.copy(alpha = 0.6f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text("${speed.toInt()} KM/H", color = Color(0xFFFF9F1C), fontSize = 24.sp, fontWeight = FontWeight.Black)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("DISTANCE", color = Color.White.copy(alpha = 0.6f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(String.format("%.1f KM", distance), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("EST. ARRIVAL", color = Color.White.copy(alpha = 0.6f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text("$eta MIN", color = Color(0xFF2EC4B6), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ==========================================
// TAB 2: CO-RIDER CHAT FOR ROOM
// ==========================================
@Composable
fun ChatTab(viewModel: VoiceViewModel) {
    val activeRoom by viewModel.activeRoom.collectAsState()
    val messages by viewModel.messages.collectAsState()
    var messageText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = activeRoom?.let { "Chat: ${it.name}" } ?: "Channel Chat",
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (activeRoom == null) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Forum, null, tint = Color.White.copy(alpha = 0.2f), modifier = Modifier.size(64.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "Join a voice room to access chat stream.",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            // LazyList message feed
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages) { msg ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.02f))
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = msg.username,
                                    color = Color(0xFFFF9F1C),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                // Rank tag badge
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        msg.userRank.label,
                                        color = Color.White.copy(alpha = 0.7f),
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(msg.timestamp)),
                                color = Color.White.copy(alpha = 0.4f),
                                fontSize = 10.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = msg.text,
                            color = Color.White,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Text message input row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = messageText,
                    onValueChange = { messageText = it },
                    placeholder = { Text("Write message...", color = Color.White.copy(alpha = 0.3f)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFFF9F1C),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = {
                        viewModel.sendMessage(messageText)
                        messageText = ""
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF9F1C))
                ) {
                    Icon(Icons.Default.Send, "Send", tint = Color(0xFF0F0F11))
                }
            }
        }
    }
}

// ==========================================
// TAB 3: ONLINE FRIENDS / DIRECT PRIVATE CALL
// ==========================================
@Composable
fun FriendsTab(viewModel: VoiceViewModel) {
    var callDialedUser by remember { mutableStateOf<ConnectedRider?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Motorcycle Allies",
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "FRIEND LIST & DIRECT P2P LINK",
            color = Color(0xFFFF9F1C),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        val riders = listOf(
            ConnectedRider("rider_1", "Iron_Rider", ClubRank.ROAD_CAPTAIN, latitude = 39.9250),
            ConnectedRider("rider_2", "Leather_Jacket", ClubRank.ADMIN, latitude = 39.9320),
            ConnectedRider("rider_3", "Road_Queen", ClubRank.MEMBER, latitude = 39.9180),
            ConnectedRider("rider_4", "Night_Hawk", ClubRank.MODERATOR, latitude = 39.9400)
        )

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(riders) { rider ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.02f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFF9F1C).copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = rider.nickname.take(2).uppercase(),
                                    color = Color(0xFFFF9F1C),
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(rider.nickname, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(rider.rank.label, color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                            }
                        }

                        // Direct call button trigger
                        Button(
                            onClick = { callDialedUser = rider },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2EC4B6).copy(alpha = 0.15f)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Phone, null, tint = Color(0xFF2EC4B6), modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Link Direct", color = Color(0xFF2EC4B6), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        if (callDialedUser != null) {
            AlertDialog(
                onDismissRequest = { callDialedUser = null },
                containerColor = Color(0xFF1E1E24),
                shape = RoundedCornerShape(24.dp),
                title = { Text("Secure Intercom Call", color = Color.White, fontWeight = FontWeight.Bold) },
                text = { Text("Initializing secure peer-to-peer audio link to ${callDialedUser?.nickname} via WebRTC. Securely encrypting channel...", color = Color.White.copy(alpha = 0.7f)) },
                confirmButton = {
                    Button(
                        onClick = { callDialedUser = null },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9F1C))
                    ) {
                        Text("Connect", color = Color(0xFF0F0F11), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { callDialedUser = null }) {
                        Text("Cancel", color = Color.White.copy(alpha = 0.6f))
                    }
                }
            )
        }
    }
}

// ==========================================
// TAB 4: ADMIN CONTROLS CONSOLE & AUDITS
// ==========================================
@Composable
fun AdminTab(viewModel: VoiceViewModel) {
    val logs by viewModel.systemLogs.collectAsState()
    val riders by viewModel.activeRiders.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    val isAdmin = (currentUser?.rank?.level ?: 0) >= ClubRank.MODERATOR.level

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Club Administration",
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "KICK/BAN GATEWAY & RECTIFIER SYSTEM",
            color = Color(0xFFFF9F1C),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (!isAdmin) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Requires Moderator, Road Captain, or Admin Rank.",
                    color = Color(0xFFE63946),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            // Show Active Users in channel + action buttons, and Logs
            Column(modifier = Modifier.fillMaxSize()) {
                Text(
                    text = "ACTIVE CHANNEL RIDERS",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                if (riders.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .background(Color.White.copy(alpha = 0.02f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No other riders in current room.", color = Color.White.copy(alpha = 0.4f), fontSize = 12.sp)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.height(160.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(riders) { rider ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.03f))
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Person, null, tint = Color.White.copy(alpha = 0.4f), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(rider.nickname, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(
                                        onClick = { viewModel.kickUserFromVoice(rider.id, rider.nickname) },
                                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFF9F1C))
                                    ) {
                                        Text("KICK", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }

                                    TextButton(
                                        onClick = { viewModel.banUserFromVoice(rider.nickname) },
                                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFE63946))
                                    ) {
                                        Text("BAN", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "AUDIT LOGGER LOGS",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Console logging UI container
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF070708))
                        .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(logs) { log ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                            ) {
                                Text(
                                    text = "[${SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(log.timestamp))}] ",
                                    color = Color.White.copy(alpha = 0.3f),
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )

                                Text(
                                    text = "${log.level}: ",
                                    color = when (log.level) {
                                        "ACTION" -> Color(0xFFFF9F1C)
                                        "WARN" -> Color(0xFFE63946)
                                        else -> Color(0xFF2EC4B6)
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )

                                Text(
                                    text = log.message,
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// TAB 5: AUDIO SETTINGS & PREFERENCES
// ==========================================
@Composable
fun SettingsTab(viewModel: VoiceViewModel) {
    val themeMode by viewModel.themeMode.collectAsState()
    val language by viewModel.language.collectAsState()
    val micGain by viewModel.micGain.collectAsState()
    val speakerVolume by viewModel.speakerVolume.collectAsState()
    val isPttMode by viewModel.isPttMode.collectAsState()
    val vadSensitivity by viewModel.vadSensitivityDb.collectAsState()

    val isBluetoothScoActive by viewModel.audioEngine.bluetoothManager.isBluetoothScoActive.collectAsState()
    val isHeadsetConnected by viewModel.audioEngine.bluetoothManager.isHeadsetConnected.collectAsState()
    val isSimulationMode by viewModel.connectionManager.isSimulationMode.collectAsState()
    val connectionState by viewModel.connectionManager.connectionState.collectAsState()

    var dockerBackendUrl by remember { mutableStateOf(viewModel.connectionManager.dockerBackendUrl) }
    var livekitServerUrl by remember { mutableStateOf(viewModel.connectionManager.livekitServerUrl) }

    val isTr = language == "tr"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState() as androidx.compose.foundation.ScrollState)
    ) {
        Text(
            text = "AYMC Settings",
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "AUDIO GAIN, BLUETOOTH & CALIBRATIONS",
            color = Color(0xFFFF9F1C),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Card section: Audio Calibration
        Text("VOICE ACQUISITION", color = Color(0xFFFF9F1C), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.02f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Mic Gain
                Text("Microphone Boost (${(micGain * 100).toInt()}%)", color = Color.White, fontSize = 13.sp)
                Slider(
                    value = micGain,
                    onValueChange = { viewModel.setMicGain(it) },
                    valueRange = 0.5f..2.5f,
                    colors = SliderDefaults.colors(thumbColor = Color(0xFFFF9F1C), activeTrackColor = Color(0xFFFF9F1C))
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Speaker Volume
                Text("Helmet Volume (${(speakerVolume * 100).toInt()}%)", color = Color.White, fontSize = 13.sp)
                Slider(
                    value = speakerVolume,
                    onValueChange = { viewModel.setSpeakerVolume(it) },
                    valueRange = 0.2f..2.0f,
                    colors = SliderDefaults.colors(thumbColor = Color(0xFFFF9F1C), activeTrackColor = Color(0xFFFF9F1C))
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Toggle PTT vs VAD Mode
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Push-To-Talk Mode", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("PTT limits noise during highway runs.", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                    }
                    Switch(
                        checked = isPttMode,
                        onCheckedChange = { viewModel.togglePttMode(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFFFF9F1C), checkedTrackColor = Color(0xFFFF9F1C).copy(alpha = 0.4f))
                    )
                }

                if (!isPttMode) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("VAD Trigger Threshold (${vadSensitivity.toInt()} dB)", color = Color.White, fontSize = 13.sp)
                    Slider(
                        value = vadSensitivity,
                        onValueChange = { viewModel.setVadSensitivity(it) },
                        valueRange = -65f..-25f,
                        colors = SliderDefaults.colors(thumbColor = Color(0xFF2EC4B6), activeTrackColor = Color(0xFF2EC4B6))
                    )
                }
            }
        }

        // Bluetooth & Helmet Helmet integration
        Text(if (isTr) "KASK ENTEGRASYONU VE CANLI BAĞLANTI" else "HELMET INTEGRATION & LIVEKIT NETWORK", color = Color(0xFFFF9F1C), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.02f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Bluetooth, 
                        null, 
                        tint = if (isBluetoothScoActive) Color(0xFF2EC4B6) else Color(0xFFFF9F1C), 
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            if (isTr) "Motosiklet Kask Kulaklığı / Intercom" else "Helmet Intercom Connection", 
                            color = Color.White, 
                            fontSize = 13.sp, 
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (isBluetoothScoActive) {
                                if (isTr) "Aktif (Sena / Cardo SCO Ses Yolu Bağlı)" else "Active (Sena / Cardo SCO Audio Routed)"
                            } else {
                                if (isTr) "Standart Ses Yolu (Kask kulaklığı hazır)" else "Standard audio route (Helmet headset ready)"
                            }, 
                            color = if (isBluetoothScoActive) Color(0xFF2EC4B6) else Color.White.copy(alpha = 0.5f), 
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.02f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isTr) "Güvenli Simülasyon Modu" else "Safety Simulation Mode", 
                            color = Color.White, 
                            fontSize = 13.sp, 
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (isTr) "Sürüşte veya emülatörde güvenli test için sanal sürücüler üretir." else "Generates virtual riders for safe offline test runs.", 
                            color = Color.White.copy(alpha = 0.5f), 
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = isSimulationMode,
                        onCheckedChange = { viewModel.connectionManager.setSimulationMode(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF2EC4B6), 
                            checkedTrackColor = Color(0xFF2EC4B6).copy(alpha = 0.4f)
                        )
                    )
                }

                if (!isSimulationMode) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        if (isTr) "Docker LiveKit Sunucu Adresi" else "Docker LiveKit Server URL", 
                        color = Color.White.copy(alpha = 0.7f), 
                        fontSize = 11.sp, 
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = livekitServerUrl,
                        onValueChange = {
                            livekitServerUrl = it
                            viewModel.connectionManager.livekitServerUrl = it
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFFF9F1C),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        if (isTr) "Güvenli JWT Token Üretici Adresi" else "Secure JWT Token Backend URL", 
                        color = Color.White.copy(alpha = 0.7f), 
                        fontSize = 11.sp, 
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = dockerBackendUrl,
                        onValueChange = {
                            dockerBackendUrl = it
                            viewModel.connectionManager.dockerBackendUrl = it
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFFF9F1C),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isTr) "Durum: $connectionState" else "Status: $connectionState",
                        color = when (connectionState) {
                            ConnectionState.CONNECTED -> Color(0xFF2EC4B6)
                            ConnectionState.CONNECTING -> Color(0xFFFF9F1C)
                            ConnectionState.RECONNECTING -> Color(0xFFE63946)
                            else -> Color.White.copy(alpha = 0.5f)
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Google Account Binding Section
        Text(if (language == "tr") "BAĞLI HESAPLAR" else "LINKED ACCOUNTS", color = Color(0xFFFF9F1C), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        val linkedGoogleEmail by viewModel.linkedGoogleEmail.collectAsState()
        var showLinkDialog by remember { mutableStateOf(false) }
        var linkEmailInput by remember { mutableStateOf("kduzlu@gmail.com") }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.02f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "G",
                            color = Color(0xFF4285F4),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                        Column {
                            Text(
                                text = if (language == "tr") "Google Hesabı" else "Google Account",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = linkedGoogleEmail ?: (if (language == "tr") "Bağlı hesap yok" else "No connected account"),
                                color = if (linkedGoogleEmail != null) Color(0xFF2EC4B6) else Color.White.copy(alpha = 0.5f),
                                fontSize = 11.sp
                            )
                        }
                    }

                    if (linkedGoogleEmail == null) {
                        Button(
                            onClick = { showLinkDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9F1C)),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text(
                                text = if (language == "tr") "Bağla" else "Link",
                                color = Color(0xFF0F0F11),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        TextButton(
                            onClick = { viewModel.unlinkGoogleAccount() }
                        ) {
                            Text(
                                text = if (language == "tr") "Bağı Kaldır" else "Disconnect",
                                color = Color(0xFFE63946),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        if (showLinkDialog) {
            AlertDialog(
                onDismissRequest = { showLinkDialog = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("G ", color = Color(0xFF4285F4), fontSize = 24.sp, fontWeight = FontWeight.Black)
                        Text(if (language == "tr") "Google Hesabı Bağla" else "Link Google Account", color = Color.White, fontSize = 18.sp)
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = if (language == "tr") "AYMC profilinizi Google hesabınızla eşleştirin:" else "Bind your AYMC profile with your Google account:",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 13.sp
                        )
                        OutlinedTextField(
                            value = linkEmailInput,
                            onValueChange = { linkEmailInput = it },
                            label = { Text("Google Email") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFFFF9F1C),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (linkEmailInput.isNotBlank()) {
                                viewModel.linkGoogleAccount(linkEmailInput)
                                showLinkDialog = false
                            }
                        }
                    ) {
                        Text(if (language == "tr") "Bağla" else "Link", color = Color(0xFFFF9F1C))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLinkDialog = false }) {
                        Text(if (language == "tr") "İptal" else "Cancel", color = Color.White.copy(alpha = 0.6f))
                    }
                },
                containerColor = Color(0xFF1E1E24),
                shape = RoundedCornerShape(16.dp)
            )
        }

        // Language & Theme Setup
        Text("SYSTEM INTERFACES", color = Color(0xFFFF9F1C), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.02f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Language
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("App Language", color = Color.White, fontSize = 13.sp)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "English",
                            color = if (language == "en") Color(0xFFFF9F1C) else Color.White.copy(alpha = 0.5f),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { viewModel.changeLanguage("en") }
                                .padding(4.dp)
                        )

                        Text(
                            text = "Türkçe",
                            color = if (language == "tr") Color(0xFFFF9F1C) else Color.White.copy(alpha = 0.5f),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { viewModel.changeLanguage("tr") }
                                .padding(4.dp)
                        )
                    }
                }

                // Theme
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("UI Theme Style", color = Color.White, fontSize = 13.sp)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Dark",
                            color = if (themeMode == "dark") Color(0xFFFF9F1C) else Color.White.copy(alpha = 0.5f),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { viewModel.changeTheme("dark") }
                                .padding(4.dp)
                        )

                        Text(
                            text = "Light",
                            color = if (themeMode == "light") Color(0xFFFF9F1C) else Color.White.copy(alpha = 0.5f),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { viewModel.changeTheme("light") }
                                .padding(4.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(48.dp))
    }
}
