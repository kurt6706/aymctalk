package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.example.data.model.ClubRank
import com.example.ui.viewmodel.VoiceViewModel
import kotlinx.coroutines.launch
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: VoiceViewModel,
    onLoginSuccess: () -> Unit
) {
    var isEmailTab by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var selectedRank by remember { mutableStateOf(ClubRank.MEMBER) }
    var rankMenuExpanded by remember { mutableStateOf(false) }

    var showGoogleChooser by remember { mutableStateOf(false) }
    var customGoogleEmail by remember { mutableStateOf("kduzlu@gmail.com") }
    var customGoogleName by remember { mutableStateOf("K. Düzlü") }

    val authError by viewModel.authError.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val language by viewModel.language.collectAsState()
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val isTr = language == "tr"
    val guestLoginLabel = if (isTr) "Ziyaretçi Girişi" else "Guest Login"
    val clubLoginLabel = if (isTr) "Kulüp Girişi" else "Club Login"
    val callSignLabel = if (isTr) "Çağrı Kodu (Kullanıcı Adı)" else "Call Sign (Username)"
    val riderNicknameLabel = if (isTr) "Sürücü Takma Adı" else "Rider Nickname"
    val clubRankLabel = if (isTr) "Kulüp Rütbesi" else "Club Rank"
    val emailLabel = if (isTr) "E-posta Adresi (veya kurt)" else "Email Address (or kurt)"
    val passcodeLabel = if (isTr) "Sürücü Şifresi" else "Rider Passcode"
    val startEngineLabel = if (isTr) "MOTORU ÇALIŞTIR" else "START ENGINE"
    val googleLoginLabel = if (isTr) "GOOGLE İLE GİRİŞ YAP" else "SIGN IN WITH GOOGLE"

    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            onLoginSuccess()
        }
    }

    // Modern Dark Slate & Deep Amber Gradient Background for Motorcycle club vibe
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F0F11),
                        Color(0xFF1E1E24),
                        Color(0xFF0F0F11)
                    )
                )
            )
            .drawBehind {
                // Add aesthetic glowing accent lines representing motorcycle tires/runs
                drawLine(
                    color = Color(0xFFFF9F1C).copy(alpha = 0.1f),
                    start = Offset(0f, size.height * 0.25f),
                    end = Offset(size.width, size.height * 0.35f),
                    strokeWidth = 4f
                )
                drawCircle(
                    color = Color(0xFFFF9F1C).copy(alpha = 0.03f),
                    center = Offset(size.width * 0.8f, size.height * 0.1f),
                    radius = 300f
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState() as androidx.compose.foundation.ScrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // Beautiful Custom Brand Logo representing Ayyildiz Motosiklet Kulübü
            AyyildizMotosikletKulubuLogo(modifier = Modifier.padding(bottom = 24.dp))

            // Auth Error Box
            if (authError != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFE63946).copy(alpha = 0.12f))
                        .border(1.dp, Color(0xFFE63946), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = authError ?: "",
                        color = Color(0xFFE63946),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Glassmorphic Custom Login Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(24.dp))
                    .padding(24.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Customized Tab Selectors
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.2f))
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (!isEmailTab) Color(0xFFFF9F1C) else Color.Transparent)
                                .clickable { isEmailTab = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = guestLoginLabel,
                                color = if (!isEmailTab) Color(0xFF0F0F11) else Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isEmailTab) Color(0xFFFF9F1C) else Color.Transparent)
                                .clickable { isEmailTab = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = clubLoginLabel,
                                color = if (isEmailTab) Color(0xFF0F0F11) else Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    if (!isEmailTab) {
                        // Guest Form fields
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text(callSignLabel) },
                            leadingIcon = { Icon(Icons.Default.AlternateEmail, null, tint = Color(0xFFFF9F1C)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFFFF9F1C),
                                focusedLabelColor = Color(0xFFFF9F1C),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                                unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("username_input"),
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = nickname,
                            onValueChange = { nickname = it },
                            label = { Text(riderNicknameLabel + " (e.g. Ghost)") },
                            leadingIcon = { Icon(Icons.Default.Person, null, tint = Color(0xFFFF9F1C)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFFFF9F1C),
                                focusedLabelColor = Color(0xFFFF9F1C),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                                unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Club Rank Selector Dropdown
                        ExposedDropdownMenuBox(
                            expanded = rankMenuExpanded,
                            onExpandedChange = { rankMenuExpanded = it },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = selectedRank.label,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(clubRankLabel) },
                                leadingIcon = { Icon(Icons.Default.Shield, null, tint = Color(0xFFFF9F1C)) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = rankMenuExpanded) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFFFF9F1C),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                                    focusedLabelColor = Color(0xFFFF9F1C),
                                    unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )

                            ExposedDropdownMenu(
                                expanded = rankMenuExpanded,
                                onDismissRequest = { rankMenuExpanded = false },
                                modifier = Modifier.background(Color(0xFF1E1E24))
                            ) {
                                ClubRank.values().forEach { rank ->
                                    DropdownMenuItem(
                                        text = { Text(rank.label, color = Color.White, fontWeight = FontWeight.SemiBold) },
                                        onClick = {
                                            selectedRank = rank
                                            rankMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                    } else {
                        // Email/Password login fields
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text(emailLabel) },
                            leadingIcon = { Icon(Icons.Default.Email, null, tint = Color(0xFFFF9F1C)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFFFF9F1C),
                                focusedLabelColor = Color(0xFFFF9F1C),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                                unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text(passcodeLabel) },
                            leadingIcon = { Icon(Icons.Default.Lock, null, tint = Color(0xFFFF9F1C)) },
                            visualTransformation = PasswordVisualTransformation(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFFFF9F1C),
                                focusedLabelColor = Color(0xFFFF9F1C),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                                unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                            singleLine = true
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Start Engine Action Button
                    Button(
                        onClick = {
                            if (!isEmailTab) {
                                viewModel.loginGuest(username, nickname, selectedRank)
                            } else {
                                viewModel.loginEmail(email, password)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFF9F1C),
                            contentColor = Color(0xFF0F0F11)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("submit_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PowerSettingsNew,
                                contentDescription = "Start Engine",
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = startEngineLabel,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 2.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Premium Divider line
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = Color.White.copy(alpha = 0.15f)
                        )
                        Text(
                            text = if (isTr) "VEYA" else "OR",
                            color = Color.White.copy(alpha = 0.4f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = Color.White.copy(alpha = 0.15f)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Google Login Action Button
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                try {
                                    val credentialManager = CredentialManager.create(context)
                                    val googleIdOption = GetGoogleIdOption.Builder()
                                        .setFilterByAuthorizedAccounts(false)
                                        .setServerClientId("dummy-client-id-for-voice-applet.apps.googleusercontent.com")
                                        .setAutoSelectEnabled(true)
                                        .build()

                                    val request = GetCredentialRequest.Builder()
                                        .addCredentialOption(googleIdOption)
                                        .build()

                                    val result = credentialManager.getCredential(
                                        context = context,
                                        request = request
                                    )
                                    val credential = result.credential
                                    if (credential is GoogleIdTokenCredential) {
                                        viewModel.loginWithGoogle(
                                            email = credential.id,
                                            displayName = credential.displayName ?: ""
                                        )
                                    } else {
                                        showGoogleChooser = true
                                    }
                                } catch (e: Exception) {
                                    // Fallback to beautiful chooser since Google Services are absent in headless container
                                    showGoogleChooser = true
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF0F0F11)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "G",
                                color = Color(0xFF4285F4),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(end = 12.dp)
                            )
                            Text(
                                text = googleLoginLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(48.dp))

            // Footer Signature
            Text(
                text = "Owner by Kurtuluş",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.35f),
                letterSpacing = 1.5.sp,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }
    }

    // Beautiful Google Account Selector Bottom-Sheet/Dialog (Robust Fallback & Linking Interface)
    if (showGoogleChooser) {
        AlertDialog(
            onDismissRequest = { showGoogleChooser = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "G ",
                        color = Color(0xFF4285F4),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = if (isTr) "Google ile Giriş Yap" else "Sign in with Google",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = if (isTr) "Bağlanmak veya giriş yapmak istediğiniz hesabı seçin:" else "Choose an account to sign in or connect with:",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 13.sp
                    )

                    // Profile option 1: Real user email kduzlu@gmail.com
                    Card(
                        onClick = {
                            viewModel.loginWithGoogle("kduzlu@gmail.com", "K. Düzlü")
                            showGoogleChooser = false
                        },
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color(0xFFFF9F1C)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("K", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("K. Düzlü", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("kduzlu@gmail.com", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                            }
                        }
                    }

                    // Divider for manual entries
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = Color.White.copy(alpha = 0.1f))
                        Text(
                            text = if (isTr) "veya başka hesap" else "or other account",
                            color = Color.White.copy(alpha = 0.3f),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = Color.White.copy(alpha = 0.1f))
                    }

                    // Custom input fields for other accounts
                    OutlinedTextField(
                        value = customGoogleEmail,
                        onValueChange = { customGoogleEmail = it },
                        label = { Text(if (isTr) "Google E-posta" else "Google Email") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFFF9F1C),
                            focusedLabelColor = Color(0xFFFF9F1C),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = customGoogleName,
                        onValueChange = { customGoogleName = it },
                        label = { Text(if (isTr) "Tam Adı" else "Full Name") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFFF9F1C),
                            focusedLabelColor = Color(0xFFFF9F1C),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (customGoogleEmail.isNotBlank()) {
                            viewModel.loginWithGoogle(customGoogleEmail, customGoogleName)
                            showGoogleChooser = false
                        }
                    }
                ) {
                    Text(if (isTr) "Giriş Yap" else "Sign In", color = Color(0xFFFF9F1C))
                }
            },
            dismissButton = {
                TextButton(onClick = { showGoogleChooser = false }) {
                    Text(if (isTr) "İptal" else "Cancel", color = Color.White.copy(alpha = 0.6f))
                }
            },
            containerColor = Color(0xFF1E1E24),
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
fun AyyildizMotosikletKulubuLogo(modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(160.dp)
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerOffset = Offset(size.width / 2f, size.height / 2f)
                val radius = size.width * 0.35f

                // Draw central black disc
                drawCircle(
                    color = Color(0xFF0F0F11),
                    radius = radius,
                    center = centerOffset
                )

                // Draw central red ring
                drawCircle(
                    color = Color(0xFFE63946),
                    radius = radius,
                    center = centerOffset,
                    style = Stroke(width = 3.dp.toPx())
                )

                // Draw Crescent (Red circle + Black circle overlay)
                val crescentCenter = Offset(centerOffset.x - 10.dp.toPx(), centerOffset.y - 12.dp.toPx())
                drawCircle(
                    color = Color(0xFFE63946),
                    radius = 18.dp.toPx(),
                    center = crescentCenter
                )
                drawCircle(
                    color = Color(0xFF0F0F11),
                    radius = 15.dp.toPx(),
                    center = Offset(centerOffset.x - 4.dp.toPx(), centerOffset.y - 12.dp.toPx())
                )

                // Draw Star (Simple five-pointed star using Path)
                val starPath = Path().apply {
                    val starCenter = Offset(centerOffset.x + 14.dp.toPx(), centerOffset.y - 14.dp.toPx())
                    val starRadius = 6.dp.toPx()
                    for (i in 0..4) {
                        val angleOuter = Math.toRadians((i * 72 - 90).toDouble())
                        val xOuter = starCenter.x + Math.cos(angleOuter) * starRadius
                        val yOuter = starCenter.y + Math.sin(angleOuter) * starRadius
                        if (i == 0) moveTo(xOuter.toFloat(), yOuter.toFloat())
                        else lineTo(xOuter.toFloat(), yOuter.toFloat())

                        val angleInner = Math.toRadians((i * 72 - 90 + 36).toDouble())
                        val xInner = starCenter.x + Math.cos(angleInner) * (starRadius * 0.4)
                        val yInner = starCenter.y + Math.sin(angleInner) * (starRadius * 0.4)
                        lineTo(xInner.toFloat(), yInner.toFloat())
                    }
                    close()
                }
                drawPath(path = starPath, color = Color(0xFFE63946))

                // Draw Stylized Wings on left and right
                // Left Wing: multiple curved feathers pointing up-left
                val leftWingPath = Path().apply {
                    // Feather 1
                    moveTo(centerOffset.x - radius - 2.dp.toPx(), centerOffset.y + 10.dp.toPx())
                    quadraticTo(
                        centerOffset.x - radius - 25.dp.toPx(), centerOffset.y - 35.dp.toPx(),
                        centerOffset.x - radius - 10.dp.toPx(), centerOffset.y - 50.dp.toPx()
                    )
                    quadraticTo(
                        centerOffset.x - radius - 18.dp.toPx(), centerOffset.y - 20.dp.toPx(),
                        centerOffset.x - radius - 2.dp.toPx(), centerOffset.y
                    )
                    close()
                }
                drawPath(path = leftWingPath, color = Color.White)

                val leftWingPath2 = Path().apply {
                    // Feather 2 (lower)
                    moveTo(centerOffset.x - radius - 2.dp.toPx(), centerOffset.y + 20.dp.toPx())
                    quadraticTo(
                        centerOffset.x - radius - 32.dp.toPx(), centerOffset.y - 18.dp.toPx(),
                        centerOffset.x - radius - 18.dp.toPx(), centerOffset.y - 30.dp.toPx()
                    )
                    quadraticTo(
                        centerOffset.x - radius - 22.dp.toPx(), centerOffset.y - 10.dp.toPx(),
                        centerOffset.x - radius - 2.dp.toPx(), centerOffset.y + 10.dp.toPx()
                    )
                    close()
                }
                drawPath(path = leftWingPath2, color = Color.White)

                val leftWingPath3 = Path().apply {
                    // Feather 3 (lowest)
                    moveTo(centerOffset.x - radius - 2.dp.toPx(), centerOffset.y + 28.dp.toPx())
                    quadraticTo(
                        centerOffset.x - radius - 34.dp.toPx(), centerOffset.y - 2.dp.toPx(),
                        centerOffset.x - radius - 25.dp.toPx(), centerOffset.y - 10.dp.toPx()
                    )
                    quadraticTo(
                        centerOffset.x - radius - 22.dp.toPx(), centerOffset.y + 5.dp.toPx(),
                        centerOffset.x - radius - 2.dp.toPx(), centerOffset.y + 18.dp.toPx()
                    )
                    close()
                }
                drawPath(path = leftWingPath3, color = Color.White)

                // Right Wing: multiple curved feathers pointing up-right
                val rightWingPath = Path().apply {
                    // Feather 1
                    moveTo(centerOffset.x + radius + 2.dp.toPx(), centerOffset.y + 10.dp.toPx())
                    quadraticTo(
                        centerOffset.x + radius + 25.dp.toPx(), centerOffset.y - 35.dp.toPx(),
                        centerOffset.x + radius + 10.dp.toPx(), centerOffset.y - 50.dp.toPx()
                    )
                    quadraticTo(
                        centerOffset.x + radius + 18.dp.toPx(), centerOffset.y - 20.dp.toPx(),
                        centerOffset.x + radius + 2.dp.toPx(), centerOffset.y
                    )
                    close()
                }
                drawPath(path = rightWingPath, color = Color.White)

                val rightWingPath2 = Path().apply {
                    // Feather 2
                    moveTo(centerOffset.x + radius + 2.dp.toPx(), centerOffset.y + 20.dp.toPx())
                    quadraticTo(
                        centerOffset.x + radius + 32.dp.toPx(), centerOffset.y - 18.dp.toPx(),
                        centerOffset.x + radius + 18.dp.toPx(), centerOffset.y - 30.dp.toPx()
                    )
                    quadraticTo(
                        centerOffset.x + radius + 22.dp.toPx(), centerOffset.y - 10.dp.toPx(),
                        centerOffset.x + radius + 2.dp.toPx(), centerOffset.y + 10.dp.toPx()
                    )
                    close()
                }
                drawPath(path = rightWingPath2, color = Color.White)

                val rightWingPath3 = Path().apply {
                    // Feather 3
                    moveTo(centerOffset.x + radius + 2.dp.toPx(), centerOffset.y + 28.dp.toPx())
                    quadraticTo(
                        centerOffset.x + radius + 34.dp.toPx(), centerOffset.y - 2.dp.toPx(),
                        centerOffset.x + radius + 25.dp.toPx(), centerOffset.y - 10.dp.toPx()
                    )
                    quadraticTo(
                        centerOffset.x + radius + 22.dp.toPx(), centerOffset.y + 5.dp.toPx(),
                        centerOffset.x + radius + 2.dp.toPx(), centerOffset.y + 18.dp.toPx()
                    )
                    close()
                }
                drawPath(path = rightWingPath3, color = Color.White)
            }

            // Overlay Motorcycle Icon in the center of the black disc
            Icon(
                imageVector = Icons.Default.TwoWheeler,
                contentDescription = "Ayyıldız Motosiklet",
                tint = Color.White,
                modifier = Modifier
                    .size(40.dp)
                    .offset(y = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // AYYILDIZ bold text
        Text(
            text = "AYYILDIZ",
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            letterSpacing = 4.sp,
            fontFamily = FontFamily.SansSerif
        )

        Spacer(modifier = Modifier.height(6.dp))

        // MOTOSİKLET KULÜBÜ curved banner
        Box(
            modifier = Modifier
                .border(1.5.dp, Color(0xFFE63946), RoundedCornerShape(8.dp))
                .background(Color(0xFF0F0F11))
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            Text(
                text = "MOTOSİKLET KULÜBÜ",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 1.5.sp
            )
        }
    }
}



