package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CoupleSpace
import com.example.model.DailyQuestion
import com.example.model.GameRoom
import com.example.model.RoomStatus
import com.example.model.UserProfile
import com.example.ui.components.AvatarBadge
import com.example.ui.components.BetweenUsBackdrop
import com.example.ui.components.GlassCard
import com.example.ui.components.ReunionCountdownRow
import com.example.ui.components.SparksPill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ElevatedPlumCard
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MintGlow
import com.example.ui.theme.MutedLavenderGrey
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.WarmRose
import com.example.ui.theme.WarmWhite

@Composable
fun WelcomeHomeScreen(
    profile: UserProfile,
    coupleSpace: CoupleSpace?,
    dailyQuestion: DailyQuestion?,
    dailyPrompt: String,
    activeRooms: List<GameRoom>,
    animationsEnabled: Boolean,
    onCreateRoomClick: () -> Unit,
    onJoinRoomClick: () -> Unit,
    onContinueRoomClick: (String) -> Unit,
    onProfileClick: () -> Unit,
    onMemoryBookClick: () -> Unit,
    onOurStoryClick: () -> Unit,
    onDailyQuestionClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    var showHowToPlay by remember { mutableStateOf(false) }

    val resumableRoom = remember(activeRooms, profile.lastRoomId) {
        activeRooms.firstOrNull {
            it.status != RoomStatus.GAME_COMPLETED.raw &&
                (it.expiresAtEpochMs == 0L || it.expiresAtEpochMs > System.currentTimeMillis())
        } ?: activeRooms.firstOrNull { it.code == profile.lastRoomId }
    }

    BetweenUsBackdrop(animationsEnabled = animationsEnabled) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Top Profile & Settings Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ElevatedPlumCard,
                        border = BorderStroke(1.dp, SoftLavender.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .clickable(onClick = onProfileClick)
                            .minimumInteractiveComponentSize()
                            .testTag("profile_chip")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp)
                        ) {
                            AvatarBadge(avatarId = profile.avatarId, size = 36.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = profile.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WarmWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (profile.partnerNickname.isNotBlank()) "with ${profile.partnerNickname}" else "Tap to edit profile",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MutedLavenderGrey,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SparksPill(sparks = profile.totalSparks.toInt())
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = { showHowToPlay = true },
                            modifier = Modifier.testTag("how_to_play_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                contentDescription = "How to Play",
                                tint = SoftLavender
                            )
                        }
                        IconButton(
                            onClick = onSettingsClick,
                            modifier = Modifier.testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                tint = WarmWhite
                            )
                        }
                    }
                }

                // Romantic Tagline Header
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    Text(
                        text = "BETWEEN US",
                        style = MaterialTheme.typography.labelMedium,
                        color = WarmRose
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "“Distance separates our hands, not our hearts.”",
                        style = MaterialTheme.typography.headlineLarge,
                        fontStyle = FontStyle.Italic,
                        color = WarmWhite
                    )
                }

                // Primary Multiplayer Actions
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Start a Date Night Session",
                        style = MaterialTheme.typography.titleLarge,
                        color = WarmWhite
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Hop on WhatsApp, FaceTime, or Meet together—then sync your phones in real time.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedLavenderGrey
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = onCreateRoomClick,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WarmRose,
                            contentColor = MidnightNavy
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("create_room_button")
                    ) {
                        Icon(Icons.Rounded.AddCircleOutline, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "CREATE A ROOM",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = onJoinRoomClick,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.5.dp, SoftLavender.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = WarmWhite),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("join_room_button")
                    ) {
                        Icon(Icons.Rounded.GroupAdd, contentDescription = null, tint = SoftLavender)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "JOIN YOUR PARTNER",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (resumableRoom != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MintGlow.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, MintGlow.copy(alpha = 0.45f)),
                            onClick = { onContinueRoomClick(resumableRoom.code) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("continue_session_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MintGlow)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Continue Previous Session",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = WarmWhite
                                    )
                                    Text(
                                        text = "Room ${resumableRoom.code} · Round ${resumableRoom.currentRoundNumber}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedLavenderGrey
                                    )
                                }
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Resume",
                                    tint = MintGlow
                                )
                            }
                        }
                    }
                }

                // Until We Meet Again — Live Reunion Countdown
                GlassCard(
                    borderColor = ChampagneGold.copy(alpha = 0.35f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOurStoryClick)
                        .testTag("reunion_countdown_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.FlightTakeoff, contentDescription = null, tint = ChampagneGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "UNTIL WE MEET AGAIN",
                                style = MaterialTheme.typography.labelMedium,
                                color = ChampagneGold
                            )
                        }
                        Text(
                            text = if ((coupleSpace?.reunionDateEpochMs ?: 0L) > 0L) "Edit" else "Set date",
                            style = MaterialTheme.typography.labelMedium,
                            color = SoftLavender
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val reunionMs = coupleSpace?.reunionDateEpochMs ?: 0L
                    if (reunionMs > System.currentTimeMillis()) {
                        ReunionCountdownRow(targetEpochMs = reunionMs)
                    } else {
                        Text(
                            text = if (profile.coupleId.isBlank())
                                "Play a room together to unlock your shared reunion countdown."
                            else
                                "Tap to set your next reunion date and watch every second tick closer.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedLavenderGrey
                        )
                    }
                }

                // One Question A Day Card
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onDailyQuestionClick)
                        .testTag("daily_question_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = WarmRose)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ONE QUESTION A DAY",
                                style = MaterialTheme.typography.labelMedium,
                                color = WarmRose
                            )
                        }
                        val subCount = dailyQuestion?.submittedUserIds?.size ?: 0
                        Text(
                            text = when {
                                subCount >= 2 -> "Revealed"
                                profile.userId in (dailyQuestion?.submittedUserIds ?: emptyList()) -> "Waiting for partner"
                                else -> "Answer privately"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = SoftLavender
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = dailyPrompt,
                        style = MaterialTheme.typography.titleMedium,
                        color = WarmWhite
                    )
                }

                // Shared Universe & Our Story Tiles
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onMemoryBookClick)
                            .testTag("memory_book_card")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = null,
                            tint = SoftLavender,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Our Little Universe",
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmWhite
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Shared memory book",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedLavenderGrey
                        )
                    }

                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOurStoryClick)
                            .testTag("our_story_card")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = WarmRose,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Our Story",
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmWhite
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Milestones & reunion",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedLavenderGrey
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showHowToPlay) {
        AlertDialog(
            onDismissRequest = { showHowToPlay = false },
            containerColor = ElevatedPlumCard,
            titleContentColor = WarmWhite,
            textContentColor = MutedLavenderGrey,
            title = { Text("How to Play Between Us") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("1. Call your partner on WhatsApp, FaceTime, or Google Meet so you can hear each other laugh.")
                    Text("2. One partner taps CREATE A ROOM to get a 6-character code and shares it with the other.")
                    Text("3. Choose your mode, mood (Playful, Balanced, Heart-to-Heart), and length.")
                    Text("4. Both players answer privately—neither partner can peek until both lock in!")
                    Text("5. Discuss reveals over your call, earn playful Sparks, and save favorite answers to Our Little Universe.")
                }
            },
            confirmButton = {
                TextButton(onClick = { showHowToPlay = false }) {
                    Text("Got It", color = WarmRose)
                }
            }
        )
    }
}
