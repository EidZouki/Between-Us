package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalAppPreferences
import com.example.data.local.PreferencesManager
import com.example.data.local.SoundAndHaptics
import com.example.data.questions.QuestionBank
import com.example.data.remote.BetweenUsRepository
import com.example.data.remote.friendlyFirestoreMessage
import com.example.model.CoupleSpace
import com.example.model.DailyAnswer
import com.example.model.DailyQuestion
import com.example.model.GameMode
import com.example.model.GameMood
import com.example.model.GameRoom
import com.example.model.MilestoneType
import com.example.model.RelationshipMilestone
import com.example.model.SharedMemory
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: BetweenUsRepository,
    private val prefsManager: PreferencesManager,
    private val soundAndHaptics: SoundAndHaptics,
    val currentUserId: String,
    defaultDisplayName: String
) : ViewModel() {

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _dailyAnswers = MutableStateFlow<Map<String, DailyAnswer>>(emptyMap())
    val dailyAnswers: StateFlow<Map<String, DailyAnswer>> = _dailyAnswers.asStateFlow()

    val localPrefs: StateFlow<LocalAppPreferences> = prefsManager.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = LocalAppPreferences()
        )

    val userProfile: StateFlow<UiState<UserProfile>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            if (profile != null) {
                UiState.Success(profile)
            } else {
                UiState.Loading
            }
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing user profile", root)
            emit(UiState.Error(friendlyFirestoreMessage(root, "Could not load your profile.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val myRooms: StateFlow<List<GameRoom>> = repository.observeMyRooms(currentUserId)
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing rooms", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    private val coupleIdFlow = userProfile
        .map { state -> (state as? UiState.Success)?.data?.coupleId.orEmpty() }
        .distinctUntilChanged()

    val coupleSpace: StateFlow<CoupleSpace?> = coupleIdFlow
        .flatMapLatest { coupleId ->
            if (coupleId.isBlank()) flowOf(null) else repository.observeCoupleSpace(coupleId)
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing couple space", firestoreError ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val memories: StateFlow<List<SharedMemory>> = coupleIdFlow
        .flatMapLatest { coupleId ->
            if (coupleId.isBlank()) flowOf(emptyList())
            else repository.observeMemories(coupleId, currentUserId)
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing memories", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val milestones: StateFlow<List<RelationshipMilestone>> = coupleIdFlow
        .flatMapLatest { coupleId ->
            if (coupleId.isBlank()) flowOf(emptyList())
            else repository.observeMilestones(coupleId, currentUserId)
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing milestones", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val todayDateId: String = QuestionBank.todayDateId()
    val todayQuestionPrompt: String = QuestionBank.dailyQuestionForDate(todayDateId)

    val dailyQuestion: StateFlow<DailyQuestion?> = coupleIdFlow
        .flatMapLatest { coupleId ->
            if (coupleId.isBlank()) flowOf(null)
            else repository.observeDailyQuestion(coupleId, todayDateId)
        }
        .onEach { dq ->
            val coupleId = (userProfile.value as? UiState.Success)?.data?.coupleId.orEmpty()
            val space = coupleSpace.value
            if (dq != null && coupleId.isNotBlank() && space != null) {
                val allowPartner = dq.submittedUserIds.size >= 2
                if (currentUserId in dq.submittedUserIds || allowPartner) {
                    repository.fetchDailyAnswers(coupleId, todayDateId, space.partnerIds, allowPartner)
                        .onSuccess { _dailyAnswers.value = it }
                }
            }
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing daily question", firestoreError ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    init {
        viewModelScope.launch {
            repository.ensureOrCreateUserProfile(defaultDisplayName)
                .onFailure { err ->
                    _actionError.value = friendlyFirestoreMessage(err, "Unable to initialize profile.")
                }
        }
    }

    fun clearFeedback() {
        _actionMessage.value = null
        _actionError.value = null
    }

    fun updateProfile(displayName: String, avatarId: String, partnerNickname: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateUserProfile(displayName, avatarId, partnerNickname)
                .onSuccess {
                    _actionMessage.value = "Profile saved"
                    onDone()
                }
                .onFailure { err ->
                    _actionError.value = friendlyFirestoreMessage(err, "Could not update profile.")
                }
            _isBusy.value = false
        }
    }

    fun updatePreferences(
        soundEnabled: Boolean,
        animationsEnabled: Boolean,
        silentMode: Boolean,
        notificationsOptIn: Boolean
    ) {
        viewModelScope.launch {
            prefsManager.setSoundEnabled(soundEnabled)
            prefsManager.setAnimationsEnabled(animationsEnabled)
            prefsManager.setSilentMode(silentMode)
            repository.updateUserPreferences(soundEnabled, animationsEnabled, silentMode, notificationsOptIn)
        }
    }

    fun createRoom(
        mode: GameMode,
        mood: GameMood,
        totalRounds: Int,
        onRoomCreated: (String) -> Unit
    ) {
        val profile = (userProfile.value as? UiState.Success)?.data ?: UserProfile(userId = currentUserId)
        viewModelScope.launch {
            _isBusy.value = true
            repository.createRoom(
                profile = profile,
                mode = mode,
                mood = mood,
                totalRounds = totalRounds,
                recentlyPlayedIds = localPrefs.value.recentlyPlayedIds
            ).onSuccess { code ->
                prefsManager.setActiveRoomCode(code)
                val prefs = localPrefs.value
                soundAndHaptics.playSparkFeedback(prefs.soundEnabled, prefs.silentMode)
                onRoomCreated(code)
            }.onFailure { err ->
                _actionError.value = friendlyFirestoreMessage(err, "Could not create room.")
            }
            _isBusy.value = false
        }
    }

    fun joinRoom(code: String, onJoined: (String) -> Unit) {
        val profile = (userProfile.value as? UiState.Success)?.data ?: UserProfile(userId = currentUserId)
        viewModelScope.launch {
            _isBusy.value = true
            repository.joinRoom(code, profile)
                .onSuccess { room ->
                    prefsManager.setActiveRoomCode(room.code)
                    val prefs = localPrefs.value
                    soundAndHaptics.playRevealFeedback(prefs.soundEnabled, prefs.silentMode)
                    onJoined(room.code)
                }
                .onFailure { err ->
                    _actionError.value = friendlyFirestoreMessage(err, "Unable to join room.")
                }
            _isBusy.value = false
        }
    }

    fun proposeReunion(epochMs: Long, title: String) {
        val coupleId = (userProfile.value as? UiState.Success)?.data?.coupleId.orEmpty()
        if (coupleId.isBlank()) {
            _actionError.value = "Join a room with your partner first to link your shared countdown."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.proposeReunionDate(coupleId, epochMs, title)
                .onSuccess { _actionMessage.value = "Reunion proposal sent to your partner!" }
                .onFailure { err -> _actionError.value = friendlyFirestoreMessage(err, "Could not save reunion date.") }
            _isBusy.value = false
        }
    }

    fun confirmReunionProposal(epochMs: Long) {
        val coupleId = (userProfile.value as? UiState.Success)?.data?.coupleId.orEmpty()
        if (coupleId.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.confirmReunionProposal(coupleId, epochMs)
                .onSuccess { _actionMessage.value = "Reunion countdown confirmed!" }
                .onFailure { err -> _actionError.value = friendlyFirestoreMessage(err, "Could not confirm reunion.") }
            _isBusy.value = false
        }
    }

    fun toggleMemoryFavorite(memory: SharedMemory) {
        val coupleId = (userProfile.value as? UiState.Success)?.data?.coupleId.orEmpty()
        if (coupleId.isBlank()) return
        viewModelScope.launch {
            repository.toggleMemoryFavorite(coupleId, memory.id, !memory.favorite)
                .onFailure { err -> _actionError.value = friendlyFirestoreMessage(err, "Failed to update favorite.") }
        }
    }

    fun updateMemoryNote(memory: SharedMemory, note: String, emoji: String) {
        val coupleId = (userProfile.value as? UiState.Success)?.data?.coupleId.orEmpty()
        if (coupleId.isBlank()) return
        viewModelScope.launch {
            repository.updateMemoryNoteAndEmoji(coupleId, memory.id, note, emoji)
                .onSuccess { _actionMessage.value = "Memory note updated" }
                .onFailure { err -> _actionError.value = friendlyFirestoreMessage(err, "Could not update memory.") }
        }
    }

    fun redactMyAnswerFromMemory(memory: SharedMemory) {
        val coupleId = (userProfile.value as? UiState.Success)?.data?.coupleId.orEmpty()
        if (coupleId.isBlank()) return
        viewModelScope.launch {
            repository.redactMyAnswerFromMemory(coupleId, memory)
                .onSuccess { _actionMessage.value = "Your answer was removed from shared storage." }
                .onFailure { err -> _actionError.value = friendlyFirestoreMessage(err, "Could not remove answer.") }
        }
    }

    fun deleteMemory(memoryId: String) {
        val coupleId = (userProfile.value as? UiState.Success)?.data?.coupleId.orEmpty()
        if (coupleId.isBlank()) return
        viewModelScope.launch {
            repository.deleteMemory(coupleId, memoryId)
                .onSuccess { _actionMessage.value = "Memory deleted" }
                .onFailure { err -> _actionError.value = friendlyFirestoreMessage(err, "Could not delete memory.") }
        }
    }

    fun deleteAllMemories() {
        val coupleId = (userProfile.value as? UiState.Success)?.data?.coupleId.orEmpty()
        if (coupleId.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteAllCoupleMemories(coupleId, currentUserId)
                .onSuccess { _actionMessage.value = "Shared memories cleared." }
                .onFailure { err -> _actionError.value = friendlyFirestoreMessage(err, "Could not clear memories.") }
            _isBusy.value = false
        }
    }

    fun addMilestone(title: String, dateLabel: String, note: String, type: MilestoneType) {
        val coupleId = (userProfile.value as? UiState.Success)?.data?.coupleId.orEmpty()
        val partnerIds = coupleSpace.value?.partnerIds.orEmpty()
        if (coupleId.isBlank() || partnerIds.size != 2) {
            _actionError.value = "Connect with your partner in a room first to share milestones."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.addMilestone(coupleId, partnerIds, title, dateLabel, note, type)
                .onSuccess { _actionMessage.value = "Milestone added to Our Story" }
                .onFailure { err -> _actionError.value = friendlyFirestoreMessage(err, "Could not add milestone.") }
            _isBusy.value = false
        }
    }

    fun deleteMilestone(milestoneId: String) {
        val coupleId = (userProfile.value as? UiState.Success)?.data?.coupleId.orEmpty()
        if (coupleId.isBlank()) return
        viewModelScope.launch {
            repository.deleteMilestone(coupleId, milestoneId)
                .onFailure { err -> _actionError.value = friendlyFirestoreMessage(err, "Could not remove milestone.") }
        }
    }

    fun submitDailyAnswer(answer: String) {
        val profile = (userProfile.value as? UiState.Success)?.data
        val coupleId = profile?.coupleId.orEmpty()
        val partnerIds = coupleSpace.value?.partnerIds.orEmpty()
        if (coupleId.isBlank() || partnerIds.size != 2) {
            _actionError.value = "Connect with your partner in a room first to unlock One Question A Day."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.submitDailyAnswer(
                coupleId = coupleId,
                partnerIds = partnerIds,
                dateId = todayDateId,
                questionText = todayQuestionPrompt,
                displayName = profile?.displayName ?: "Partner",
                answer = answer
            ).onSuccess {
                _actionMessage.value = "Today's answer saved!"
                val allowPartner = (dailyQuestion.value?.submittedUserIds?.size ?: 0) >= 2
                repository.fetchDailyAnswers(coupleId, todayDateId, partnerIds, allowPartner)
                    .onSuccess { _dailyAnswers.value = it }
            }.onFailure { err ->
                _actionError.value = friendlyFirestoreMessage(err, "Could not save your answer.")
            }
            _isBusy.value = false
        }
    }

    fun buildExportText(): String {
        val profile = (userProfile.value as? UiState.Success)?.data
        val mems = memories.value
        val miles = milestones.value
        return buildString {
            appendLine("BETWEEN US — Our Little Universe Export")
            appendLine("Player: ${profile?.displayName ?: "Partner"}")
            appendLine("Total Sparks: ${profile?.totalSparks ?: 0L} | Games: ${profile?.totalGamesPlayed ?: 0L}")
            appendLine()
            appendLine("=== SAVED MEMORIES (${mems.size}) ===")
            mems.forEach { m ->
                appendLine("${m.emoji} [${m.category}] ${m.questionText}")
                if (m.playerOneAnswer.isNotBlank()) appendLine("  - ${m.playerOneName}: ${m.playerOneAnswer}")
                if (m.playerTwoAnswer.isNotBlank()) appendLine("  - ${m.playerTwoName}: ${m.playerTwoAnswer}")
                if (m.personalNote.isNotBlank()) appendLine("  Note: ${m.personalNote}")
                appendLine()
            }
            appendLine("=== OUR STORY MILESTONES (${miles.size}) ===")
            miles.forEach { ms ->
                appendLine("- ${ms.dateLabel}: ${ms.title} (${ms.note})")
            }
        }
    }

    fun deleteMyAccountData(onComplete: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteUserProfileDoc()
            prefsManager.clearAll()
            _isBusy.value = false
            onComplete()
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "MainVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
