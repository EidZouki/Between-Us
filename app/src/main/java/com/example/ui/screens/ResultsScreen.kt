package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.GameRoom
import com.example.model.RoomPlayer
import com.example.ui.components.AvatarBadge
import com.example.ui.components.BetweenUsBackdrop
import com.example.ui.components.GlassCard
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MutedLavenderGrey
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.WarmRose
import com.example.ui.theme.WarmWhite

@Composable
fun ResultsScreen(
    room: GameRoom,
    hostPlayer: RoomPlayer?,
    guestPlayer: RoomPlayer?,
    animationsEnabled: Boolean,
    onPlayAgain: () -> Unit,
    onViewMemories: () -> Unit,
    onViewOurStory: () -> Unit,
    onReturnHome: () -> Unit
) {
    val hostName = hostPlayer?.displayName ?: "Partner 1"
    val guestName = guestPlayer?.displayName ?: "Partner 2"
    val roundsCompleted = room.currentRoundNumber

    val personalizedSummary = buildString {
        append("Tonight $hostName and $guestName completed $roundsCompleted ")
        append(if (roundsCompleted == 1L) "round" else "rounds")
        if (room.matchesCount > 0L) {
            append(", agreed on ${room.matchesCount} ")
            append(if (room.matchesCount == 1L) "choice" else "choices")
        }
        if (room.challengesCompleted > 0L) {
            append(", completed ${room.challengesCompleted} ")
            append(if (room.challengesCompleted == 1L) "adventure" else "adventures")
        }
        if (room.memoriesSavedCount > 0L) {
            append(", and saved ${room.memoriesSavedCount} new ")
            append(if (room.memoriesSavedCount == 1L) "memory" else "memories")
        }
        append(".")
    }

    BetweenUsBackdrop(animationsEnabled = animationsEnabled) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = ChampagneGold,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = "ANOTHER NIGHT,\nA LITTLE CLOSER.",
                    style = MaterialTheme.typography.displayMedium,
                    color = WarmWhite,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = personalizedSummary,
                    style = MaterialTheme.typography.bodyLarge,
                    fontStyle = FontStyle.Italic,
                    color = MutedLavenderGrey,
                    textAlign = TextAlign.Center
                )

                // Both Partners Together
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AvatarBadge(avatarId = hostPlayer?.avatarId ?: "", size = 56.dp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(hostName, style = MaterialTheme.typography.titleMedium, color = WarmWhite)
                        }
                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = WarmRose, modifier = Modifier.size(28.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AvatarBadge(avatarId = guestPlayer?.avatarId ?: "", size = 56.dp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(guestName, style = MaterialTheme.typography.titleMedium, color = WarmWhite)
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StatTile("TOTAL SPARKS", room.totalSparks.toString(), ChampagneGold, Modifier.weight(1f))
                        StatTile("ROUNDS", roundsCompleted.toString(), WarmRose, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StatTile("MATCHES", room.matchesCount.toString(), SoftLavender, Modifier.weight(1f))
                        StatTile("ADVENTURES", room.challengesCompleted.toString(), WarmRose, Modifier.weight(1f))
                        StatTile("MEMORIES", room.memoriesSavedCount.toString(), ChampagneGold, Modifier.weight(1f))
                    }
                }

                Button(
                    onClick = onPlayAgain,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = WarmRose, contentColor = MidnightNavy),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("play_again_button")
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("PLAY AGAIN", fontWeight = FontWeight.Bold)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onViewMemories,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, SoftLavender.copy(alpha = 0.55f)),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = SoftLavender, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Memories", color = WarmWhite)
                    }
                    OutlinedButton(
                        onClick = onViewOurStory,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Our Story", color = WarmWhite)
                    }
                }

                OutlinedButton(
                    onClick = onReturnHome,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, WarmWhite.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("return_home_button")
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, tint = WarmWhite)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("RETURN HOME", color = WarmWhite)
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MidnightNavy.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
        ) {
            Text(text = value, style = MaterialTheme.typography.headlineMedium, color = accent)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MutedLavenderGrey)
        }
    }
}
