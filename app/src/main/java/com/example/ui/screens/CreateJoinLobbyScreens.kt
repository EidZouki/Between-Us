package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameLength
import com.example.model.GameMode
import com.example.model.GameMood
import com.example.model.GameRoom
import com.example.model.RoomPlayer
import com.example.model.UiState
import com.example.ui.components.AvatarBadge
import com.example.ui.components.BetweenUsBackdrop
import com.example.ui.components.ConnectionStatusPill
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlassCard
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MintGlow
import com.example.ui.theme.MutedLavenderGrey
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.WarmRose
import com.example.ui.theme.WarmWhite

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateRoomScreen(
    isBusy: Boolean,
    errorMessage: String?,
    animationsEnabled: Boolean,
    onDismissError: () -> Unit,
    onCreateRoom: (GameMode, GameMood, Int) -> Unit,
    onBack: () -> Unit
) {
    var selectedMode by remember { mutableStateOf(GameMode.MIXED) }
    var selectedMood by remember { mutableStateOf(GameMood.BALANCED) }
    var selectedLength by remember { mutableStateOf(GameLength.DATE_NIGHT) }

    BetweenUsBackdrop(animationsEnabled = animationsEnabled) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    title = { Text("Create Private Room", color = WarmWhite) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = WarmWhite)
                        }
                    }
                )
            },
            bottomBar = {
                Surface(
                    color = MidnightNavy.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, SoftLavender.copy(alpha = 0.16f))
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                            .navigationBarsPadding()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.widthIn(max = 600.dp)
                        ) {
                            ErrorBanner(message = errorMessage, onDismiss = onDismissError)
                            Button(
                                onClick = { onCreateRoom(selectedMode, selectedMood, selectedLength.rounds) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WarmRose,
                                    contentColor = MidnightNavy
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("confirm_create_room_button")
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = MidnightNavy, strokeWidth = 2.5.dp)
                                } else {
                                    Text("Generate Room Code", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    ModeSelectorCard(
                        selectedMode = selectedMode,
                        onSelectMode = { selectedMode = it }
                    )

                    MoodAndLengthCard(
                        selectedMood = selectedMood,
                        selectedLength = selectedLength,
                        onSelectMood = { selectedMood = it },
                        onSelectLength = { selectedLength = it }
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JoinRoomScreen(
    isBusy: Boolean,
    errorMessage: String?,
    animationsEnabled: Boolean,
    onDismissError: () -> Unit,
    onJoinRoom: (String) -> Unit,
    onBack: () -> Unit
) {
    var codeInput by remember { mutableStateOf("") }

    BetweenUsBackdrop(animationsEnabled = animationsEnabled) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    title = { Text("Join Your Partner", color = WarmWhite) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = WarmWhite)
                        }
                    }
                )
            }
        ) { padding ->
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 20.dp)
                ) {
                    ErrorBanner(message = errorMessage, onDismiss = onDismissError)

                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Enter Your 6-Character Room Code",
                            style = MaterialTheme.typography.titleLarge,
                            color = WarmWhite
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Ask your partner for the private room code displayed on their screen.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedLavenderGrey
                        )
                        Spacer(modifier = Modifier.height(18.dp))

                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { raw ->
                                codeInput = raw.uppercase().filter { it.isLetterOrDigit() }.take(6)
                            },
                            label = { Text("Room Code (e.g. K7M2PX)") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                letterSpacing = 4.sp
                            ),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            colors = betweenUsTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("room_code_input")
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        Button(
                            onClick = { onJoinRoom(codeInput) },
                            enabled = !isBusy && codeInput.length == 6,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WarmRose,
                                contentColor = MidnightNavy
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("join_room_submit_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), color = MidnightNavy, strokeWidth = 2.5.dp)
                            } else {
                                Text("Join Room", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LobbyScreen(
    roomState: UiState<GameRoom?>,
    hostPlayer: RoomPlayer?,
    guestPlayer: RoomPlayer?,
    currentUserId: String,
    isBusy: Boolean,
    errorMessage: String?,
    animationsEnabled: Boolean,
    onDismissError: () -> Unit,
    onUpdateConfig: (GameMode, GameMood, Int) -> Unit,
    onToggleReady: (Boolean) -> Unit,
    onStartGame: () -> Unit,
    onLeaveLobby: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copiedFeedback by remember { mutableStateOf(false) }

    BetweenUsBackdrop(animationsEnabled = animationsEnabled) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    title = { Text("Private Lobby", color = WarmWhite) },
                    navigationIcon = {
                        IconButton(onClick = onLeaveLobby) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = WarmWhite)
                        }
                    }
                )
            }
        ) { padding ->
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                when (roomState) {
                    UiState.Loading -> {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            CircularProgressIndicator(color = WarmRose)
                        }
                    }
                    is UiState.Error -> {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 520.dp)
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ErrorBanner(message = roomState.message, onDismiss = {})
                            OutlinedButton(onClick = onLeaveLobby, modifier = Modifier.fillMaxWidth()) {
                                Text("Return Home", color = WarmWhite)
                            }
                        }
                    }
                    is UiState.Success -> {
                        val room = roomState.data
                        if (room == null) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 520.dp)
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("Room not found or expired.", style = MaterialTheme.typography.titleMedium, color = WarmWhite)
                                OutlinedButton(onClick = onLeaveLobby, modifier = Modifier.fillMaxWidth()) {
                                    Text("Return Home", color = WarmWhite)
                                }
                            }
                            return@Scaffold
                        }

                        val isHost = room.hostId == currentUserId
                        val bothConnected = room.playerIds.size >= 2 && guestPlayer != null
                        val myPlayer = if (isHost) hostPlayer else guestPlayer
                        val myReady = myPlayer?.ready ?: false
                        val bothReady = (hostPlayer?.ready == true) && (guestPlayer?.ready == true)

                        Column(
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            ErrorBanner(message = errorMessage, onDismiss = onDismissError)

                            if (!bothConnected) {
                                // Waiting Room Card
                                GlassCard(
                                    borderColor = ChampagneGold.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "YOUR PRIVATE ROOM",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ChampagneGold
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = room.code,
                                            style = MaterialTheme.typography.displayLarge.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                letterSpacing = 6.sp
                                            ),
                                            color = WarmWhite,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.testTag("lobby_room_code")
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        ConnectionStatusPill(
                                            statusLabel = "Waiting for your favorite person...",
                                            isConnected = false,
                                            isWarning = true,
                                            animationsEnabled = animationsEnabled
                                        )
                                        Spacer(modifier = Modifier.height(18.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    clipboard.setText(AnnotatedString(room.code))
                                                    copiedFeedback = true
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                                border = BorderStroke(1.dp, SoftLavender.copy(alpha = 0.5f)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("copy_code_button")
                                            ) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = SoftLavender, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(if (copiedFeedback) "Copied!" else "Copy Code", color = WarmWhite)
                                            }
                                            Button(
                                                onClick = {
                                                    val invite = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(
                                                            Intent.EXTRA_TEXT,
                                                            "Join me in Between Us! Open the app and enter our private room code: ${room.code}"
                                                        )
                                                    }
                                                    context.startActivity(Intent.createChooser(invite, "Share Invitation"))
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = WarmRose,
                                                    contentColor = MidnightNavy
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("share_invite_button")
                                            ) {
                                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Share Invite", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Both Players Connected Card
                                GlassCard(
                                    borderColor = MintGlow.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = WarmRose)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "You're Together!",
                                                style = MaterialTheme.typography.headlineMedium,
                                                color = WarmWhite
                                            )
                                        }
                                        val partnerStatus = if (isHost) guestPlayer.connectionStatus else hostPlayer?.connectionStatus
                                        ConnectionStatusPill(
                                            statusLabel = if (partnerStatus == "RECONNECTING") "Partner Reconnecting" else "Connected",
                                            isConnected = partnerStatus != "RECONNECTING",
                                            isWarning = partnerStatus == "RECONNECTING",
                                            animationsEnabled = animationsEnabled
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        LobbyPlayerTile(
                                            player = hostPlayer,
                                            roleLabel = "Host",
                                            modifier = Modifier.weight(1f)
                                        )
                                        LobbyPlayerTile(
                                            player = guestPlayer,
                                            roleLabel = "Partner",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            // Synchronized Configuration Card
                            if (isHost) {
                                val currentMode = GameMode.fromRaw(room.selectedMode)
                                val currentMood = GameMood.fromRaw(room.mood)
                                val currentLen = GameLength.fromRounds(room.totalRounds.toInt())

                                ModeSelectorCard(
                                    selectedMode = currentMode,
                                    onSelectMode = { newMode ->
                                        onUpdateConfig(newMode, currentMood, currentLen.rounds)
                                    }
                                )
                                MoodAndLengthCard(
                                    selectedMood = currentMood,
                                    selectedLength = currentLen,
                                    onSelectMood = { newMood ->
                                        onUpdateConfig(currentMode, newMood, currentLen.rounds)
                                    },
                                    onSelectLength = { newLen ->
                                        onUpdateConfig(currentMode, currentMood, newLen.rounds)
                                    }
                                )
                            } else {
                                val currentMode = GameMode.fromRaw(room.selectedMode)
                                val currentMood = GameMood.fromRaw(room.mood)
                                val currentLen = GameLength.fromRounds(room.totalRounds.toInt())
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("Session Configuration (Set by Host)", style = MaterialTheme.typography.titleMedium, color = WarmWhite)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("Mode: ${currentMode.title}", style = MaterialTheme.typography.bodyLarge, color = ChampagneGold)
                                    Text("Mood: ${currentMood.title}", style = MaterialTheme.typography.bodyMedium, color = SoftLavender)
                                    Text("Length: ${currentLen.title} (${currentLen.subtitle})", style = MaterialTheme.typography.bodyMedium, color = MutedLavenderGrey)
                                }
                            }

                            if (bothConnected) {
                                OutlinedButton(
                                    onClick = { onToggleReady(myReady) },
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(
                                        1.5.dp,
                                        if (myReady) MintGlow else SoftLavender.copy(alpha = 0.6f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("ready_toggle_button")
                                ) {
                                    Icon(
                                        imageVector = if (myReady) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (myReady) MintGlow else SoftLavender
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (myReady) "You Are Ready!" else "Tap When Ready",
                                        color = if (myReady) MintGlow else WarmWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (isHost) {
                                    Button(
                                        onClick = onStartGame,
                                        enabled = !isBusy && bothReady,
                                        shape = RoundedCornerShape(18.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = WarmRose,
                                            contentColor = MidnightNavy
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(56.dp)
                                            .testTag("start_game_button")
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (bothReady) "BEGIN OUR GAME" else "Waiting for both players to be Ready",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else {
                                    Text(
                                        text = if (bothReady) "Both ready! Waiting for host to start..." else "Tap Ready when you're settled in on your call.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedLavenderGrey,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LobbyPlayerTile(
    player: RoomPlayer?,
    roleLabel: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MidnightNavy.copy(alpha = 0.65f),
        border = BorderStroke(
            1.dp,
            if (player?.ready == true) MintGlow.copy(alpha = 0.6f) else SoftLavender.copy(alpha = 0.25f)
        ),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(14.dp)
        ) {
            AvatarBadge(avatarId = player?.avatarId ?: "", size = 50.dp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = player?.displayName ?: "Partner",
                style = MaterialTheme.typography.titleMedium,
                color = WarmWhite
            )
            Text(
                text = roleLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MutedLavenderGrey
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (player?.ready == true) "Ready" else "Choosing...",
                style = MaterialTheme.typography.labelMedium,
                color = if (player?.ready == true) MintGlow else ChampagneGold
            )
        }
    }
}

@Composable
private fun ModeSelectorCard(
    selectedMode: GameMode,
    onSelectMode: (GameMode) -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Text("Game Mode", style = MaterialTheme.typography.titleMedium, color = WarmWhite)
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GameMode.entries.forEach { mode ->
                val isSelected = selectedMode == mode
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) WarmRose.copy(alpha = 0.16f) else MidnightNavy.copy(alpha = 0.5f),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) WarmRose else SoftLavender.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectMode(mode) }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = mode.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isSelected) WarmRose else WarmWhite
                        )
                        Text(
                            text = mode.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedLavenderGrey
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoodAndLengthCard(
    selectedMood: GameMood,
    selectedLength: GameLength,
    onSelectMood: (GameMood) -> Unit,
    onSelectLength: (GameLength) -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Text("Tonight's Mood", style = MaterialTheme.typography.titleMedium, color = WarmWhite)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GameMood.entries.forEach { mood ->
                val isSelected = selectedMood == mood
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectMood(mood) },
                    label = { Text(mood.title) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SoftLavender.copy(alpha = 0.24f),
                        selectedLabelColor = WarmWhite,
                        labelColor = MutedLavenderGrey
                    )
                )
            }
        }
        Text(
            text = selectedMood.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MutedLavenderGrey,
            modifier = Modifier.padding(top = 4.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))
        Text("Game Length", style = MaterialTheme.typography.titleMedium, color = WarmWhite)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GameLength.entries.forEach { len ->
                val isSelected = selectedLength == len
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectLength(len) },
                    label = { Text("${len.title} (${len.subtitle})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ChampagneGold.copy(alpha = 0.22f),
                        selectedLabelColor = ChampagneGold,
                        labelColor = MutedLavenderGrey
                    )
                )
            }
        }
    }
}
