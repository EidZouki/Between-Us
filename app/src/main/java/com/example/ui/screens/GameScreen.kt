package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.questions.QuestionBank
import com.example.model.AnswerType
import com.example.model.GameMode
import com.example.model.GameQuestion
import com.example.model.GameRoom
import com.example.model.GameRound
import com.example.model.RoomPlayer
import com.example.model.RoundState
import com.example.model.RoundSubmission
import com.example.ui.components.AvatarBadge
import com.example.ui.components.BetweenUsBackdrop
import com.example.ui.components.ConnectionStatusPill
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.SparksPill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ElevatedPlumCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MintGlow
import com.example.ui.theme.MutedLavenderGrey
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.WarmRose
import com.example.ui.theme.WarmWhite

@Composable
fun GameScreen(
    room: GameRoom,
    round: GameRound?,
    hostPlayer: RoomPlayer?,
    guestPlayer: RoomPlayer?,
    submissions: Map<String, RoundSubmission>,
    currentUserId: String,
    isSubmitting: Boolean,
    timerRemaining: Int?,
    timerRunning: Boolean,
    savedRoundIds: Set<String>,
    errorMessage: String?,
    noticeMessage: String?,
    animationsEnabled: Boolean,
    onDismissFeedback: () -> Unit,
    onSubmitAnswer: (String) -> Unit,
    onConfirmMindReader: (Boolean) -> Unit,
    onStartTimer: (Int) -> Unit,
    onCompleteChallenge: () -> Unit,
    onAwardAdventureBonus: () -> Unit,
    onSkipRound: () -> Unit,
    onNextRound: () -> Unit,
    onSaveMemory: (String) -> Unit,
    onEndGameEarly: () -> Unit,
    onExitToHome: () -> Unit
) {
    var showPauseDialog by remember { mutableStateOf(false) }
    var showSaveMemoryDialog by remember { mutableStateOf(false) }
    var memoryNoteInput by remember { mutableStateOf("") }

    val question: GameQuestion? = remember(round?.questionId) {
        round?.questionId?.let { QuestionBank.getById(it) }
    }

    val isHost = room.hostId == currentUserId
    val partnerPlayer = if (isHost) guestPlayer else hostPlayer
    val partnerReconnecting = partnerPlayer?.connectionStatus == "RECONNECTING"

    BetweenUsBackdrop(animationsEnabled = animationsEnabled) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                // Top Bar: Progress & Pause
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        val progressText = if (room.totalRounds > 0L) {
                            "ROUND ${room.currentRoundNumber} OF ${room.totalRounds}"
                        } else {
                            "ROUND ${room.currentRoundNumber} · ENDLESS"
                        }
                        Text(
                            text = progressText,
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold,
                            modifier = Modifier.testTag("round_progress_text")
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        ConnectionStatusPill(
                            statusLabel = if (partnerReconnecting) "Partner Reconnecting" else "Synced Live",
                            isConnected = !partnerReconnecting,
                            isWarning = partnerReconnecting,
                            animationsEnabled = animationsEnabled
                        )
                    }

                    IconButton(
                        onClick = { showPauseDialog = true },
                        modifier = Modifier.testTag("pause_game_button")
                    ) {
                        Icon(Icons.Rounded.Pause, contentDescription = "Pause or End Session", tint = WarmWhite)
                    }
                }

                if (room.totalRounds > 0L) {
                    val progress = (room.currentRoundNumber.toFloat() / room.totalRounds.toFloat()).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { progress },
                        color = WarmRose,
                        trackColor = SoftLavender.copy(alpha = 0.2f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }

                // Players Score Strip (Playful, non-competitive)
                GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        PlayerScoreChip(player = hostPlayer, labelFallback = "Partner 1")
                        SparksPill(sparks = room.totalSparks.toInt(), label = "Together")
                        PlayerScoreChip(player = guestPlayer, labelFallback = "Partner 2")
                    }
                }

                ErrorBanner(message = errorMessage, onDismiss = onDismissFeedback)

                if (!noticeMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MintGlow.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, MintGlow.copy(alpha = 0.5f)),
                        onClick = onDismissFeedback,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = noticeMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmWhite,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (round == null || question == null) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(40.dp)) {
                        CircularProgressIndicator(color = WarmRose)
                    }
                } else {
                    val mode = GameMode.fromRaw(round.mode)
                    val roundState = RoundState.fromRaw(round.state)
                    val iHaveSubmitted = currentUserId in round.submittedUserIds
                    val isAlreadySaved = round.id in savedRoundIds

                    val hostName = hostPlayer?.displayName ?: "Partner 1"
                    val guestName = guestPlayer?.displayName ?: "Partner 2"
                    val assignedName = if (round.assignedPlayerId == room.hostId) hostName else guestName
                    val predictorName = if (round.assignedPlayerId == room.hostId) guestName else hostName

                    // Question Card
                    GlassCard(
                        borderColor = WarmRose.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = WarmRose.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = mode.title.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmRose,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }

                            val depthLabel = when {
                                mode == GameMode.REAL_STUFF && question.emotionalDepth == 1 -> "Level 1 · Light"
                                mode == GameMode.REAL_STUFF && question.emotionalDepth == 2 -> "Level 2 · Meaningful"
                                mode == GameMode.REAL_STUFF && question.emotionalDepth >= 3 -> "Level 3 · Deep"
                                else -> question.category
                            }
                            Text(
                                text = depthLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = SoftLavender
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (mode == GameMode.LITTLE_ADVENTURES && question.title.isNotBlank()) {
                            Text(
                                text = question.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = ChampagneGold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        if (mode == GameMode.MIND_READER) {
                            val roleHint = if (currentUserId == round.assignedPlayerId) {
                                "Answer honestly about yourself"
                            } else {
                                "Predict $assignedName's answer"
                            }
                            Text(
                                text = roleHint,
                                style = MaterialTheme.typography.labelMedium,
                                color = ChampagneGold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        Text(
                            text = question.text,
                            style = MaterialTheme.typography.headlineLarge,
                            color = WarmWhite,
                            modifier = Modifier.testTag("question_text")
                        )
                    }

                    // Body by Round State & Mode
                    if (round.skipped) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Round skipped — zero pressure, zero penalty.",
                                style = MaterialTheme.typography.titleMedium,
                                color = MutedLavenderGrey,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            NextRoundButton(isSubmitting = isSubmitting, onClick = onNextRound)
                        }
                    } else if (question.answerType == AnswerType.CHALLENGE) {
                        // MODE 4: LITTLE ADVENTURES
                        LittleAdventureBody(
                            round = round,
                            question = question,
                            assignedName = assignedName,
                            currentUserId = currentUserId,
                            timerRemaining = timerRemaining,
                            timerRunning = timerRunning,
                            isSubmitting = isSubmitting,
                            isSaved = isAlreadySaved,
                            onStartTimer = onStartTimer,
                            onCompleteChallenge = onCompleteChallenge,
                            onAwardBonus = onAwardAdventureBonus,
                            onSkip = onSkipRound,
                            onSaveMemory = { showSaveMemoryDialog = true },
                            onNextRound = onNextRound
                        )
                    } else if (roundState == RoundState.QUESTION_DISPLAYED) {
                        if (iHaveSubmitted) {
                            val mySavedText = submissions[currentUserId]?.answer.orEmpty()
                            GlassCard(
                                borderColor = MintGlow.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MintGlow, modifier = Modifier.size(32.dp))
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "Your answer is locked in.",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = WarmWhite
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Waiting for your partner...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedLavenderGrey
                                    )
                                    if (mySavedText.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MidnightNavy.copy(alpha = 0.55f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Your private answer: \"$mySavedText\"",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = SoftLavender,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (question.answerType == AnswerType.MULTIPLE_CHOICE && question.options.size >= 2) {
                            // MODE 3: PICK YOUR PERSON
                            var selectedChoice by remember(round.id) { mutableStateOf<String?>(null) }
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                question.options.forEachIndexed { idx, opt ->
                                    val isChosen = selectedChoice == opt
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = if (isChosen) WarmRose.copy(alpha = 0.22f) else ElevatedPlumCard,
                                        border = BorderStroke(
                                            width = if (isChosen) 2.dp else 1.dp,
                                            color = if (isChosen) WarmRose else SoftLavender.copy(alpha = 0.35f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedChoice = opt }
                                            .testTag("choice_option_$idx")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.padding(20.dp)
                                        ) {
                                            Text(
                                                text = opt,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = WarmWhite,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isChosen) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = WarmRose)
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = { selectedChoice?.let(onSubmitAnswer) },
                                    enabled = !isSubmitting && selectedChoice != null,
                                    shape = RoundedCornerShape(18.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = WarmRose, contentColor = MidnightNavy),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("lock_in_choice_button")
                                ) {
                                    Text("Lock In Choice", fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            // TEXT INPUT MODES (Mind Reader, The Real Stuff, Our Next Chapter)
                            var draftAnswer by remember(round.id) { mutableStateOf("") }
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = draftAnswer,
                                    onValueChange = { if (it.length <= 1000) draftAnswer = it },
                                    label = {
                                        Text(
                                            if (mode == GameMode.MIND_READER && currentUserId != round.assignedPlayerId) {
                                                "Your prediction..."
                                            } else {
                                                "Share your honest thought..."
                                            }
                                        )
                                    },
                                    minLines = 3,
                                    maxLines = 6,
                                    colors = betweenUsTextFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("answer_text_input")
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = { onSubmitAnswer(draftAnswer) },
                                    enabled = !isSubmitting && draftAnswer.isNotBlank(),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = WarmRose, contentColor = MidnightNavy),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("submit_answer_button")
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Lock In Privately", fontWeight = FontWeight.Bold)
                                }

                                if (mode == GameMode.REAL_STUFF) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TextButton(
                                        onClick = onSkipRound,
                                        enabled = !isSubmitting,
                                        modifier = Modifier.align(Alignment.CenterHorizontally)
                                    ) {
                                        Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = MutedLavenderGrey)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Skip Question (No Penalty)", color = MutedLavenderGrey)
                                    }
                                }
                            }
                        }
                    } else {
                        // REVEAL or ROUND_COMPLETED
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn() + scaleIn(initialScale = 0.96f)
                        ) {
                            RevealBody(
                                room = room,
                                round = round,
                                mode = mode,
                                hostName = hostName,
                                guestName = guestName,
                                assignedName = assignedName,
                                predictorName = predictorName,
                                submissions = submissions,
                                currentUserId = currentUserId,
                                isSubmitting = isSubmitting,
                                isSaved = isAlreadySaved,
                                onConfirmMindReader = onConfirmMindReader,
                                onSaveMemory = { showSaveMemoryDialog = true },
                                onNextRound = onNextRound
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    if (showPauseDialog) {
        AlertDialog(
            onDismissRequest = { showPauseDialog = false },
            containerColor = ElevatedPlumCard,
            titleContentColor = WarmWhite,
            textContentColor = MutedLavenderGrey,
            title = { Text("Pause Session") },
            text = { Text("You can switch to WhatsApp or FaceTime anytime—your room and round progress stay synced. Would you like to return home or finish this session now?") },
            confirmButton = {
                TextButton(onClick = {
                    showPauseDialog = false
                    onEndGameEarly()
                }) {
                    Text("Finish & View Results", color = ChampagneGold)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showPauseDialog = false
                        onExitToHome()
                    }) {
                        Text("Home (Resume Later)", color = SoftLavender)
                    }
                    TextButton(onClick = { showPauseDialog = false }) {
                        Text("Keep Playing", color = WarmRose)
                    }
                }
            }
        )
    }

    if (showSaveMemoryDialog) {
        AlertDialog(
            onDismissRequest = { showSaveMemoryDialog = false },
            containerColor = ElevatedPlumCard,
            titleContentColor = WarmWhite,
            textContentColor = MutedLavenderGrey,
            title = { Text("Save to Our Little Universe") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Add an optional personal note about this moment:")
                    OutlinedTextField(
                        value = memoryNoteInput,
                        onValueChange = { if (it.length <= 500) memoryNoteInput = it },
                        label = { Text("Personal note (optional)") },
                        minLines = 2,
                        colors = betweenUsTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val note = memoryNoteInput
                    memoryNoteInput = ""
                    showSaveMemoryDialog = false
                    onSaveMemory(note)
                }) {
                    Text("Save Memory", color = WarmRose)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveMemoryDialog = false }) {
                    Text("Cancel", color = WarmWhite)
                }
            }
        )
    }
}

@Composable
private fun PlayerScoreChip(player: RoomPlayer?, labelFallback: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        AvatarBadge(avatarId = player?.avatarId ?: "", size = 34.dp)
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = player?.displayName ?: labelFallback,
                style = MaterialTheme.typography.labelLarge,
                color = WarmWhite
            )
            Text(
                text = "${player?.sparks ?: 0L} Sparks",
                style = MaterialTheme.typography.labelMedium,
                color = ChampagneGold
            )
        }
    }
}

@Composable
private fun LittleAdventureBody(
    round: GameRound,
    question: GameQuestion,
    assignedName: String,
    currentUserId: String,
    timerRemaining: Int?,
    timerRunning: Boolean,
    isSubmitting: Boolean,
    isSaved: Boolean,
    onStartTimer: (Int) -> Unit,
    onCompleteChallenge: () -> Unit,
    onAwardBonus: () -> Unit,
    onSkip: () -> Unit,
    onSaveMemory: () -> Unit,
    onNextRound: () -> Unit
) {
    val isAssigned = currentUserId == round.assignedPlayerId
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = if (isAssigned) "Your Spotlight!" else "$assignedName's Spotlight",
            style = MaterialTheme.typography.titleMedium,
            color = ChampagneGold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Perform this live on your video call!",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedLavenderGrey
        )

        val totalSecs = question.timerSeconds
        if (totalSecs != null && !round.challengeCompleted) {
            Spacer(modifier = Modifier.height(14.dp))
            val secs = timerRemaining ?: totalSecs
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MidnightNavy.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = ChampagneGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${secs}s",
                            style = MaterialTheme.typography.headlineMedium,
                            fontFamily = JetBrainsMonoFamily,
                            color = ChampagneGold
                        )
                    }
                    OutlinedButton(
                        onClick = { onStartTimer(totalSecs) },
                        enabled = !timerRunning
                    ) {
                        Text(if (timerRunning) "Running..." else "START CHALLENGE", color = WarmWhite)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (!round.challengeCompleted) {
            Button(
                onClick = onCompleteChallenge,
                enabled = !isSubmitting,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WarmRose, contentColor = MidnightNavy),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("challenge_completed_button")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("CHALLENGE COMPLETED (+10 Sparks)", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = onSkip,
                enabled = !isSubmitting,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Skip Challenge", color = MutedLavenderGrey)
            }
        } else {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MintGlow.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, MintGlow.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Challenge Complete! +${round.sparksAwarded} Sparks earned",
                    style = MaterialTheme.typography.titleMedium,
                    color = MintGlow,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(14.dp)
                )
            }

            if (!isAssigned && !round.bonusAwarded) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onAwardBonus,
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ChampagneGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Award +5 Bonus Sparks!", color = ChampagneGold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            SaveMemoryButton(isSaved = isSaved, onClick = onSaveMemory)
            Spacer(modifier = Modifier.height(10.dp))
            NextRoundButton(isSubmitting = isSubmitting, onClick = onNextRound)
        }
    }
}

@Composable
private fun RevealBody(
    room: GameRoom,
    round: GameRound,
    mode: GameMode,
    hostName: String,
    guestName: String,
    assignedName: String,
    predictorName: String,
    submissions: Map<String, RoundSubmission>,
    currentUserId: String,
    isSubmitting: Boolean,
    isSaved: Boolean,
    onConfirmMindReader: (Boolean) -> Unit,
    onSaveMemory: () -> Unit,
    onNextRound: () -> Unit
) {
    val hostId = room.hostId
    val guestId = room.playerIds.firstOrNull { it != hostId }.orEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (mode == GameMode.PICK_YOUR_PERSON) {
            val isMatch = round.match
            GlassCard(
                borderColor = if (isMatch) ChampagneGold.copy(alpha = 0.65f) else SoftLavender.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isMatch) "MATCH!" else "OPPOSITES ATTRACT!",
                    style = MaterialTheme.typography.displayMedium,
                    color = if (isMatch) ChampagneGold else SoftLavender,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isMatch) "+5 Sparks each! You two think alike." else "Different picks—plenty to tease each other about!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedLavenderGrey,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (mode == GameMode.MIND_READER) {
            val predictorId = round.memberUids.firstOrNull { it != round.assignedPlayerId }.orEmpty()
            val actualAns = submissions[round.assignedPlayerId]?.answer ?: "..."
            val predictedAns = submissions[predictorId]?.answer ?: "..."

            AnswerRevealCard(label = "ACTUAL ANSWER · $assignedName", answer = actualAns, accent = WarmRose)
            AnswerRevealCard(label = "PREDICTED ANSWER · $predictorName", answer = predictedAns, accent = SoftLavender)

            if (round.state == RoundState.REVEAL.raw) {
                if (currentUserId == round.assignedPlayerId) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Did $predictorName nail your answer?",
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmWhite
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onConfirmMindReader(true) },
                                enabled = !isSubmitting,
                                colors = ButtonDefaults.buttonColors(containerColor = MintGlow, contentColor = MidnightNavy),
                                modifier = Modifier.weight(1f).height(50.dp).testTag("mind_reader_accurate_button")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Yes! (+10)", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onConfirmMindReader(false) },
                                enabled = !isSubmitting,
                                modifier = Modifier.weight(1f).height(50.dp).testTag("mind_reader_miss_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = MutedLavenderGrey, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Not Quite", color = WarmWhite)
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Waiting for $assignedName to confirm your prediction...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChampagneGold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ChampagneGold.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (round.mindReaderConfirmed) "Confirmed Accurate! +10 Sparks awarded" else "Good guess! Talk it out on your call.",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                SaveMemoryButton(isSaved = isSaved, onClick = onSaveMemory)
                NextRoundButton(isSubmitting = isSubmitting, onClick = onNextRound)
            }
        } else {
            val hostAns = submissions[hostId]?.answer ?: "..."
            val guestAns = submissions[guestId]?.answer ?: "..."
            AnswerRevealCard(label = hostName, answer = hostAns, accent = WarmRose)
            AnswerRevealCard(label = guestName, answer = guestAns, accent = SoftLavender)

            SaveMemoryButton(isSaved = isSaved, onClick = onSaveMemory)
            NextRoundButton(isSubmitting = isSubmitting, onClick = onNextRound)
        }
    }
}

@Composable
private fun AnswerRevealCard(
    label: String,
    answer: String,
    accent: androidx.compose.ui.graphics.Color
) {
    GlassCard(
        borderColor = accent.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = accent
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = answer,
            style = MaterialTheme.typography.titleLarge,
            color = WarmWhite
        )
    }
}

@Composable
private fun SaveMemoryButton(
    isSaved: Boolean,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = !isSaved,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("save_memory_button")
    ) {
        Icon(
            imageVector = if (isSaved) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
            contentDescription = null,
            tint = ChampagneGold
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (isSaved) "Saved to Our Little Universe" else "Save to Our Little Universe",
            color = ChampagneGold
        )
    }
}

@Composable
private fun NextRoundButton(
    isSubmitting: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = !isSubmitting,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = WarmRose, contentColor = MidnightNavy),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("next_round_button")
    ) {
        Text("Next Round", fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.width(8.dp))
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
    }
}
