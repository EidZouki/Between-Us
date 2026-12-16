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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.auth.signOutUser
import com.example.model.AvatarOption
import com.example.model.UserProfile
import com.example.ui.components.AvatarBadge
import com.example.ui.components.BetweenUsBackdrop
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlassCard
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ElevatedPlumCard
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MutedLavenderGrey
import com.example.ui.theme.SoftCoral
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.WarmRose
import com.example.ui.theme.WarmWhite

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: UserProfile,
    isBusy: Boolean,
    errorMessage: String?,
    onDismissError: () -> Unit,
    onSaveProfile: (String, String, String) -> Unit,
    onBack: () -> Unit
) {
    var displayName by remember(profile.userId, profile.displayName) { mutableStateOf(profile.displayName) }
    var partnerNickname by remember(profile.userId, profile.partnerNickname) { mutableStateOf(profile.partnerNickname) }
    var selectedAvatar by remember(profile.userId, profile.avatarId) { mutableStateOf(profile.avatarId) }

    BetweenUsBackdrop(animationsEnabled = profile.animationsEnabled) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    title = { Text("Your Profile", color = WarmWhite) },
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
                        .widthIn(max = 600.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    ErrorBanner(message = errorMessage, onDismiss = onDismissError)

                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            AvatarBadge(avatarId = selectedAvatar, size = 68.dp)
                            Column {
                                Text(
                                    text = displayName.ifBlank { "Partner" },
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = WarmWhite
                                )
                                Text(
                                    text = "${profile.totalGamesPlayed} games · ${profile.totalSparks} Sparks",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChampagneGold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { if (it.length <= 40) displayName = it },
                            label = { Text("Your Nickname") },
                            singleLine = true,
                            colors = betweenUsTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_name_input")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = partnerNickname,
                            onValueChange = { if (it.length <= 40) partnerNickname = it },
                            label = { Text("Partner Nickname (Optional)") },
                            singleLine = true,
                            colors = betweenUsTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("partner_nickname_input")
                        )
                    }

                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Choose Your Celestial Avatar",
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmWhite
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AvatarOption.entries.forEach { option ->
                                val isSelected = selectedAvatar == option.id
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isSelected) WarmRose.copy(alpha = 0.2f) else MidnightNavy.copy(alpha = 0.55f),
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) WarmRose else SoftLavender.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier
                                        .clickable { selectedAvatar = option.id }
                                        .padding(2.dp)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        AvatarBadge(avatarId = option.id, size = 44.dp)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = option.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isSelected) WarmWhite else MutedLavenderGrey
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { onSaveProfile(displayName, selectedAvatar, partnerNickname) },
                        enabled = !isBusy && displayName.isNotBlank(),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WarmRose,
                            contentColor = MidnightNavy
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("save_profile_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Profile", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    profile: UserProfile,
    soundEnabled: Boolean,
    animationsEnabled: Boolean,
    silentMode: Boolean,
    notificationsOptIn: Boolean,
    exportText: String,
    onEditProfile: () -> Unit,
    onPreferencesChange: (Boolean, Boolean, Boolean, Boolean) -> Unit,
    onDeleteMemories: () -> Unit,
    onDeleteAccountData: (() -> Unit) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var confirmClearMemories by remember { mutableStateOf(false) }
    var confirmDeleteAccount by remember { mutableStateOf(false) }

    BetweenUsBackdrop(animationsEnabled = animationsEnabled) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    title = { Text("Settings & Privacy", color = WarmWhite) },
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
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AvatarBadge(avatarId = profile.avatarId, size = 46.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(profile.displayName, style = MaterialTheme.typography.titleMedium, color = WarmWhite)
                                    Text("Edit nickname & avatar", style = MaterialTheme.typography.bodyMedium, color = MutedLavenderGrey)
                                }
                            }
                            TextButton(onClick = onEditProfile) {
                                Text("Edit", color = WarmRose)
                            }
                        }
                    }

                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Experience & Video Call Compatibility", style = MaterialTheme.typography.titleMedium, color = WarmWhite)
                        Spacer(modifier = Modifier.height(10.dp))

                        SettingToggleRow(
                            title = "Sound Effects",
                            subtitle = "Gentle chime cues on answer reveal and sparks",
                            checked = soundEnabled,
                            onCheckedChange = { onPreferencesChange(it, animationsEnabled, silentMode, notificationsOptIn) }
                        )
                        SettingToggleRow(
                            title = "Silent Video-Call Mode",
                            subtitle = "Mute all game audio so WhatsApp / FaceTime calls stay crystal clear",
                            checked = silentMode,
                            onCheckedChange = { onPreferencesChange(soundEnabled, animationsEnabled, it, notificationsOptIn) }
                        )
                        SettingToggleRow(
                            title = "Animations",
                            subtitle = "Smooth reveals, floating starlight, and animated counters",
                            checked = animationsEnabled,
                            onCheckedChange = { onPreferencesChange(soundEnabled, it, silentMode, notificationsOptIn) }
                        )
                        SettingToggleRow(
                            title = "Opt-In Reminders",
                            subtitle = "Gentle reminder preference for daily connection prompts",
                            checked = notificationsOptIn,
                            onCheckedChange = { onPreferencesChange(soundEnabled, animationsEnabled, silentMode, it) }
                        )
                    }

                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = SoftLavender)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Privacy & Security", style = MaterialTheme.typography.titleMedium, color = WarmWhite)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Private answers are locked in Cloud Firestore until both partners submit, enforced by server-side security rules. Only the two members of your room or couple space can access your shared memories, milestones, and daily reflections.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedLavenderGrey
                        )
                    }

                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Shared Data & Account", style = MaterialTheme.typography.titleMedium, color = WarmWhite)
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Between Us — Our Little Universe")
                                    putExtra(Intent.EXTRA_TEXT, exportText)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Export Your Memories"))
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SoftLavender.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.IosShare, contentDescription = null, tint = SoftLavender)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Export Memories & Milestones", color = WarmWhite)
                        }

                        if (profile.coupleId.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { confirmClearMemories = true },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, SoftCoral.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = SoftCoral)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Delete Shared Memories", color = SoftCoral)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { confirmDeleteAccount = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SoftCoral.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Delete My Profile Data", color = SoftCoral)
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                signOutUser(credentialManager, scope)
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElevatedPlumCard,
                                contentColor = WarmWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sign Out")
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (confirmClearMemories) {
        AlertDialog(
            onDismissRequest = { confirmClearMemories = false },
            containerColor = ElevatedPlumCard,
            titleContentColor = WarmWhite,
            textContentColor = MutedLavenderGrey,
            title = { Text("Delete Shared Memories?") },
            text = { Text("This will permanently remove all saved memories in Our Little Universe for both partners.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearMemories = false
                    onDeleteMemories()
                }) {
                    Text("Delete All", color = SoftCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearMemories = false }) {
                    Text("Cancel", color = WarmWhite)
                }
            }
        )
    }

    if (confirmDeleteAccount) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAccount = false },
            containerColor = ElevatedPlumCard,
            titleContentColor = WarmWhite,
            textContentColor = MutedLavenderGrey,
            title = { Text("Delete Profile Data?") },
            text = { Text("Your profile document and local preferences will be deleted and you will be signed out.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteAccount = false
                    onDeleteAccountData {
                        signOutUser(credentialManager, scope)
                    }
                }) {
                    Text("Delete", color = SoftCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAccount = false }) {
                    Text("Cancel", color = WarmWhite)
                }
            }
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = WarmWhite)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedLavenderGrey)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MidnightNavy,
                checkedTrackColor = WarmRose,
                uncheckedThumbColor = MutedLavenderGrey,
                uncheckedTrackColor = MidnightNavy
            )
        )
    }
}

@Composable
fun betweenUsTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = WarmWhite,
    unfocusedTextColor = WarmWhite,
    focusedBorderColor = WarmRose,
    unfocusedBorderColor = SoftLavender.copy(alpha = 0.4f),
    focusedLabelColor = WarmRose,
    unfocusedLabelColor = MutedLavenderGrey,
    cursorColor = WarmRose
)
