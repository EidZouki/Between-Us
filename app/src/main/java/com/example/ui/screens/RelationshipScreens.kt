package com.example.ui.screens

import android.app.DatePickerDialog
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CoupleSpace
import com.example.model.DailyAnswer
import com.example.model.DailyQuestion
import com.example.model.MilestoneType
import com.example.model.RelationshipMilestone
import com.example.model.SharedMemory
import com.example.ui.components.BetweenUsBackdrop
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.ReunionCountdownRow
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ElevatedPlumCard
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MintGlow
import com.example.ui.theme.MutedLavenderGrey
import com.example.ui.theme.SoftCoral
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.WarmRose
import com.example.ui.theme.WarmWhite
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// ==================== OUR LITTLE UNIVERSE (SHARED MEMORY BOOK) ====================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MemoryBookScreen(
    memories: List<SharedMemory>,
    coupleConnected: Boolean,
    exportText: String,
    animationsEnabled: Boolean,
    onToggleFavorite: (SharedMemory) -> Unit,
    onUpdateNote: (SharedMemory, String, String) -> Unit,
    onRedactMyAnswer: (SharedMemory) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var favoritesOnly by remember { mutableStateOf(false) }
    var editingMemory by remember { mutableStateOf<SharedMemory?>(null) }

    val categories = remember(memories) {
        listOf("All") + memories.map { it.category }.filter { it.isNotBlank() }.distinct()
    }

    val filtered = remember(memories, searchQuery, selectedCategory, favoritesOnly) {
        memories.filter { m ->
            val matchesCat = selectedCategory == "All" || m.category == selectedCategory
            val matchesFav = !favoritesOnly || m.favorite
            val q = searchQuery.trim().lowercase()
            val matchesSearch = q.isBlank() ||
                m.questionText.lowercase().contains(q) ||
                m.playerOneAnswer.lowercase().contains(q) ||
                m.playerTwoAnswer.lowercase().contains(q) ||
                m.personalNote.lowercase().contains(q)
            matchesCat && matchesFav && matchesSearch
        }
    }

    BetweenUsBackdrop(animationsEnabled = animationsEnabled) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    title = { Text("Our Little Universe", color = WarmWhite) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = WarmWhite)
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Our Little Universe — Between Us")
                                putExtra(Intent.EXTRA_TEXT, exportText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Export Memories"))
                        }) {
                            Icon(Icons.Rounded.IosShare, contentDescription = "Export Memories", tint = ChampagneGold)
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
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxSize()
                        .padding(horizontal = 20.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(22.dp))
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_little_universe),
                                contentDescription = "Our Little Universe nebula header",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, MidnightNavy.copy(alpha = 0.85f))))
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(16.dp)
                            ) {
                                Text("SHARED MEMORY BOOK", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                Text("${memories.size} saved moments together", style = MaterialTheme.typography.titleMedium, color = WarmWhite)
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = SoftLavender) },
                            label = { Text("Search memories or answers") },
                            singleLine = true,
                            colors = betweenUsTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = favoritesOnly,
                                onClick = { favoritesOnly = !favoritesOnly },
                                label = { Text("Favorites") },
                                leadingIcon = { Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                            categories.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = SoftLavender, modifier = Modifier.size(40.dp))
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = if (!coupleConnected) "Connect in a room with your partner to unlock your shared universe." else "No saved memories match yet.",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MutedLavenderGrey
                                    )
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { mem ->
                            val dateStr = mem.createdAt?.toDate()?.let {
                                SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(it)
                            } ?: "Saved Moment"

                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${mem.emoji} ${mem.category.uppercase()} · $dateStr",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChampagneGold
                                    )
                                    Row {
                                        IconButton(onClick = { onToggleFavorite(mem) }) {
                                            Icon(
                                                imageVector = if (mem.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                contentDescription = "Favorite",
                                                tint = if (mem.favorite) WarmRose else MutedLavenderGrey
                                            )
                                        }
                                        IconButton(onClick = { editingMemory = mem }) {
                                            Icon(Icons.Rounded.EditNote, contentDescription = "Edit Note", tint = SoftLavender)
                                        }
                                    }
                                }
                                Text(mem.questionText, style = MaterialTheme.typography.titleLarge, color = WarmWhite)
                                Spacer(modifier = Modifier.height(10.dp))

                                if (mem.playerOneAnswer.isNotBlank()) {
                                    Text("${mem.playerOneName}: ${mem.playerOneAnswer}", style = MaterialTheme.typography.bodyMedium, color = WarmWhite)
                                }
                                if (mem.playerTwoAnswer.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("${mem.playerTwoName}: ${mem.playerTwoAnswer}", style = MaterialTheme.typography.bodyMedium, color = SoftLavender)
                                }
                                if (mem.personalNote.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MidnightNavy.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Note: ${mem.personalNote}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ChampagneGold,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                    TextButton(onClick = { onRedactMyAnswer(mem) }) {
                                        Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = MutedLavenderGrey, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Remove My Answer", color = MutedLavenderGrey)
                                    }
                                    TextButton(onClick = { onDeleteMemory(mem.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = SoftCoral, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Delete", color = SoftCoral)
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }
        }
    }

    editingMemory?.let { mem ->
        var note by remember(mem.id) { mutableStateOf(mem.personalNote) }
        var emoji by remember(mem.id) { mutableStateOf(mem.emoji.ifBlank { "✨" }) }
        val emojiOptions = listOf("✨", "💛", "🌙", "🌸", "😂", "✈️")

        AlertDialog(
            onDismissRequest = { editingMemory = null },
            containerColor = ElevatedPlumCard,
            titleContentColor = WarmWhite,
            textContentColor = MutedLavenderGrey,
            title = { Text("Edit Memory Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        emojiOptions.forEach { e ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (emoji == e) WarmRose.copy(alpha = 0.25f) else MidnightNavy,
                                modifier = Modifier.clickable { emoji = e }
                            ) {
                                Text(e, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { if (it.length <= 500) note = it },
                        label = { Text("Personal note") },
                        minLines = 2,
                        colors = betweenUsTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateNote(mem, note, emoji)
                    editingMemory = null
                }) { Text("Save", color = WarmRose) }
            },
            dismissButton = {
                TextButton(onClick = { editingMemory = null }) { Text("Cancel", color = WarmWhite) }
            }
        )
    }
}

// ==================== OUR STORY (MILESTONES & REUNION COUNTDOWN) ====================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OurStoryScreen(
    coupleSpace: CoupleSpace?,
    milestones: List<RelationshipMilestone>,
    currentUserId: String,
    coupleConnected: Boolean,
    animationsEnabled: Boolean,
    errorMessage: String?,
    onDismissError: () -> Unit,
    onProposeReunion: (Long, String) -> Unit,
    onConfirmReunion: (Long) -> Unit,
    onAddMilestone: (String, String, String, MilestoneType) -> Unit,
    onDeleteMilestone: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showAddMilestone by remember { mutableStateOf(false) }

    BetweenUsBackdrop(animationsEnabled = animationsEnabled) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    title = { Text("Our Story", color = WarmWhite) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = WarmWhite)
                        }
                    }
                )
            },
            floatingActionButton = {
                if (coupleConnected) {
                    FloatingActionButton(
                        onClick = { showAddMilestone = true },
                        containerColor = WarmRose,
                        contentColor = MidnightNavy
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add Milestone")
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
                    ErrorBanner(message = errorMessage, onDismiss = onDismissError)

                    // UNTIL WE MEET AGAIN — REUNION COUNTDOWN
                    GlassCard(
                        borderColor = ChampagneGold.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.FlightTakeoff, contentDescription = null, tint = ChampagneGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("UNTIL WE MEET AGAIN", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        val reunionMs = coupleSpace?.reunionDateEpochMs ?: 0L
                        if (reunionMs > System.currentTimeMillis()) {
                            ReunionCountdownRow(targetEpochMs = reunionMs)
                            val formattedDate = SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault()).format(Date(reunionMs))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Target Date: $formattedDate", style = MaterialTheme.typography.bodyMedium, color = SoftLavender)
                        } else {
                            Text(
                                text = "Set your next reunion date—either partner can propose a date and confirm together.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedLavenderGrey
                            )
                        }

                        val proposedMs = coupleSpace?.proposedReunionDateEpochMs ?: 0L
                        val proposedBy = coupleSpace?.proposedByUserId.orEmpty()
                        if (proposedMs > 0L) {
                            Spacer(modifier = Modifier.height(12.dp))
                            val propStr = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(proposedMs))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = WarmRose.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, WarmRose.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    if (proposedBy == currentUserId) {
                                        Text("Proposed reunion: $propStr (waiting for partner confirmation)", style = MaterialTheme.typography.bodyMedium, color = WarmWhite)
                                    } else {
                                        Text("Your partner proposed $propStr for your reunion!", style = MaterialTheme.typography.bodyMedium, color = WarmWhite)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Button(
                                            onClick = { onConfirmReunion(proposedMs) },
                                            colors = ButtonDefaults.buttonColors(containerColor = MintGlow, contentColor = MidnightNavy)
                                        ) {
                                            Text("Confirm Reunion Date", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                val cal = Calendar.getInstance()
                                cal.add(Calendar.DAY_OF_MONTH, 14)
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        val picked = Calendar.getInstance().apply {
                                            set(y, m, d, 12, 0, 0)
                                        }
                                        onProposeReunion(picked.timeInMillis, "Until We Meet Again")
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).apply {
                                    datePicker.minDate = System.currentTimeMillis()
                                }.show()
                            },
                            enabled = coupleConnected,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = ChampagneGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (coupleConnected) "Propose Reunion Date" else "Play Together First to Link", color = ChampagneGold)
                        }
                    }

                    // RELATIONSHIP TIMELINE
                    Text("Relationship Timeline", style = MaterialTheme.typography.headlineMedium, color = WarmWhite)

                    if (milestones.isEmpty()) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Add optional milestones—the day you met, first date, anniversary, first trip, or custom memories.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedLavenderGrey
                            )
                        }
                    } else {
                        milestones.forEach { ms ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${MilestoneType.fromRaw(ms.milestoneType).label.uppercase()} · ${ms.dateLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WarmRose
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(ms.title, style = MaterialTheme.typography.titleLarge, color = WarmWhite)
                                        if (ms.note.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(ms.note, style = MaterialTheme.typography.bodyMedium, color = MutedLavenderGrey)
                                        }
                                    }
                                    IconButton(onClick = { onDeleteMilestone(ms.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Milestone", tint = MutedLavenderGrey)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(72.dp))
                }
            }
        }
    }

    if (showAddMilestone) {
        var title by remember { mutableStateOf("") }
        var dateLabel by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())) }
        var note by remember { mutableStateOf("") }
        var selectedType by remember { mutableStateOf(MilestoneType.ANNIVERSARY) }

        AlertDialog(
            onDismissRequest = { showAddMilestone = false },
            containerColor = ElevatedPlumCard,
            titleContentColor = WarmWhite,
            textContentColor = MutedLavenderGrey,
            title = { Text("Add Relationship Milestone") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MilestoneType.entries.forEach { type ->
                            FilterChip(
                                selected = selectedType == type,
                                onClick = {
                                    selectedType = type
                                    if (title.isBlank()) title = type.label
                                },
                                label = { Text(type.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 100) title = it },
                        label = { Text("Title") },
                        singleLine = true,
                        colors = betweenUsTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = dateLabel,
                        onValueChange = { if (it.length <= 40) dateLabel = it },
                        label = { Text("Date (e.g. 2025-06-14)") },
                        singleLine = true,
                        colors = betweenUsTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { if (it.length <= 500) note = it },
                        label = { Text("Memory note (optional)") },
                        minLines = 2,
                        colors = betweenUsTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = title.isNotBlank() && dateLabel.isNotBlank(),
                    onClick = {
                        onAddMilestone(title, dateLabel, note, selectedType)
                        showAddMilestone = false
                    }
                ) { Text("Add", color = WarmRose) }
            },
            dismissButton = {
                TextButton(onClick = { showAddMilestone = false }) { Text("Cancel", color = WarmWhite) }
            }
        )
    }
}

// ==================== ONE QUESTION A DAY ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyQuestionScreen(
    dateId: String,
    promptText: String,
    dailyQuestion: DailyQuestion?,
    dailyAnswers: Map<String, DailyAnswer>,
    currentUserId: String,
    coupleConnected: Boolean,
    isBusy: Boolean,
    errorMessage: String?,
    animationsEnabled: Boolean,
    onDismissError: () -> Unit,
    onSubmitDailyAnswer: (String) -> Unit,
    onBack: () -> Unit
) {
    var draft by remember { mutableStateOf("") }
    val submittedIds = dailyQuestion?.submittedUserIds ?: emptyList()
    val iSubmitted = currentUserId in submittedIds
    val bothSubmitted = submittedIds.size >= 2

    BetweenUsBackdrop(animationsEnabled = animationsEnabled) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    title = { Text("One Question A Day", color = WarmWhite) },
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
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    ErrorBanner(message = errorMessage, onDismiss = onDismissError)

                    GlassCard(
                        borderColor = WarmRose.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = ChampagneGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("TODAY · $dateId", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(promptText, style = MaterialTheme.typography.headlineLarge, color = WarmWhite)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Answer whenever your day slows down—no streaks, no pressure.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedLavenderGrey
                        )
                    }

                    if (!coupleConnected) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Join a game room with your partner at least once to link your daily reflection space.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MutedLavenderGrey
                            )
                        }
                    } else if (bothSubmitted) {
                        dailyAnswers.values.forEach { ans ->
                            GlassCard(borderColor = SoftLavender.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
                                Text(ans.displayName.uppercase(), style = MaterialTheme.typography.labelSmall, color = WarmRose)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(ans.answer, style = MaterialTheme.typography.titleLarge, color = WarmWhite)
                            }
                        }
                    } else if (iSubmitted) {
                        GlassCard(borderColor = MintGlow.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = MintGlow)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Your reflection is saved privately.", style = MaterialTheme.typography.titleLarge, color = WarmWhite)
                            Text("Once your partner answers today's question, both answers will reveal here.", style = MaterialTheme.typography.bodyMedium, color = MutedLavenderGrey)
                            dailyAnswers[currentUserId]?.let { mine ->
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Your answer: \"${mine.answer}\"", style = MaterialTheme.typography.bodyMedium, color = SoftLavender)
                            }
                        }
                    } else {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = draft,
                                onValueChange = { if (it.length <= 1000) draft = it },
                                label = { Text("Write your answer privately") },
                                minLines = 3,
                                colors = betweenUsTextFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("daily_answer_input")
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { onSubmitDailyAnswer(draft) },
                                enabled = !isBusy && draft.isNotBlank(),
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = WarmRose, contentColor = MidnightNavy),
                                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("daily_submit_button")
                            ) {
                                Text("Lock In Today's Answer", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
