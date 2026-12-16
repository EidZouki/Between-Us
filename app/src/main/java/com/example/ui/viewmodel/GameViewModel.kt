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
import com.example.model.GameMode
import com.example.model.GameMood
import com.example.model.GameRoom
import com.example.model.GameRound
import com.example.model.RoomPlayer
import com.example.model.RoomStatus
import com.example.model.RoundState
import com.example.model.RoundSubmission
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
class GameViewModel(
    private val repository: BetweenUsRepository,
    private val prefsManager: PreferencesManager,
    private val soundAndHaptics: SoundAndHaptics,
    val currentUserId: String,
    val roomCode: String
) : ViewModel() {

    private val _submissions = MutableStateFlow<Map<String, RoundSubmission>>(emptyMap())
    val submissions: StateFlow<Map<String, RoundSubmission>> = _submissions.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _actionNotice = MutableStateFlow<String?>(null)
    val actionNotice: StateFlow<String?> = _actionNotice.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _timerRemaining = MutableStateFlow<Int?>(null)
    val timerRemaining: StateFlow<Int?> = _timerRemaining.asStateFlow()

    private val _timerRunning = MutableStateFlow(false)
    val timerRunning: StateFlow<Boolean> = _timerRunning.asStateFlow()

    private val _savedRoundIds = MutableStateFlow<Set<String>>(emptySet())
    val savedRoundIds: StateFlow<Set<String>> = _savedRoundIds.asStateFlow()

    private var timerJob: Job? = null
    private var lastLoadedRoundKey: String? = null
    private var recordedCompletionForRoom = false

    val localPrefs: StateFlow<LocalAppPreferences> = prefsManager.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = LocalAppPreferences()
        )

    val roomState: StateFlow<UiState<GameRoom?>> = repository.observeRoom(roomCode)
        .map<GameRoom?, UiState<GameRoom?>> { UiState.Success(it) }
        .onEach { state ->
            val room = (state as? UiState.Success)?.data
            if (room != null && room.status == RoomStatus.GAME_COMPLETED.raw && !recordedCompletionForRoom) {
                recordedCompletionForRoom = true
                val mySparks = if (room.hostId == currentUserId) {
                    (hostPlayer.value?.sparks ?: 0L)
                } else {
                    (guestPlayer.value?.sparks ?: 0L)
                }
                repository.recordGameCompletionStats(mySparks)
                prefsManager.addPlayedQuestions(room.questionIds)
            }
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing room $roomCode", root)
            emit(UiState.Error(friendlyFirestoreMessage(root, "Connection to room interrupted.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val hostPlayer: StateFlow<RoomPlayer?> = roomState
        .map { (it as? UiState.Success)?.data?.hostId.orEmpty() }
        .distinctUntilChanged()
        .flatMapLatest { hostId ->
            if (hostId.isBlank()) flowOf(null)
            else repository.observeRoomPlayer(roomCode, hostId)
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val guestPlayer: StateFlow<RoomPlayer?> = roomState
        .map { state ->
            val room = (state as? UiState.Success)?.data
            room?.playerIds?.firstOrNull { it != room.hostId }.orEmpty()
        }
        .distinctUntilChanged()
        .flatMapLatest { guestId ->
            if (guestId.isBlank()) flowOf(null)
            else repository.observeRoomPlayer(roomCode, guestId)
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val currentRound: StateFlow<GameRound?> = roomState
        .map { (it as? UiState.Success)?.data?.currentRoundId.orEmpty() }
        .distinctUntilChanged()
        .flatMapLatest { roundId ->
            if (roundId.isBlank()) flowOf(null)
            else repository.observeRound(roomCode, roundId)
        }
        .onEach { round ->
            handleRoundSnapshotSideEffects(round)
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing round", firestoreError ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    private fun handleRoundSnapshotSideEffects(round: GameRound?) {
        if (round == null) {
            _submissions.value = emptyMap()
            return
        }
        val stateKey = "${round.id}_${round.state}_${round.submittedUserIds.size}"
        if (stateKey == lastLoadedRoundKey) return
        lastLoadedRoundKey = stateKey

        // Reset challenge timer when moving to a fresh round
        if (round.state == RoundState.QUESTION_DISPLAYED.raw && round.submittedUserIds.isEmpty()) {
            timerJob?.cancel()
            _timerRunning.value = false
            val q = QuestionBank.getById(round.questionId)
            _timerRemaining.value = q?.timerSeconds
            _submissions.value = emptyMap()
        }

        val isRevealed = round.state == RoundState.REVEAL.raw || round.state == RoundState.ROUND_COMPLETED.raw
        val iHaveSubmitted = currentUserId in round.submittedUserIds

        if (isRevealed && !round.skipped) {
            viewModelScope.launch {
                repository.fetchRevealedSubmissions(roomCode, round.id, round.memberUids)
                    .onSuccess { map ->
                        _submissions.value = map
                        val prefs = localPrefs.value
                        soundAndHaptics.playRevealFeedback(prefs.soundEnabled, prefs.silentMode)

                        val room = (roomState.value as? UiState.Success)?.data
                        if (
                            round.mode == GameMode.PICK_YOUR_PERSON.id &&
                            round.state == RoundState.REVEAL.raw &&
                            round.sparksAwarded == 0L &&
                            !round.match &&
                            room != null &&
                            currentUserId == room.hostId &&
                            map.size >= 2
                        ) {
                            val distinctAnswers = map.values.map { it.answer.trim() }.distinct()
                            val isMatch = distinctAnswers.size == 1
                            repository.evaluatePickYourPersonMatch(
                                roomCode = roomCode,
                                roundId = round.id,
                                memberUids = round.memberUids,
                                isMatch = isMatch
                            )
                        }
                    }
            }
        } else if (iHaveSubmitted) {
            // Only fetch our OWN private submission while waiting for partner!
            viewModelScope.launch {
                repository.fetchRevealedSubmissions(roomCode, round.id, listOf(currentUserId))
                    .onSuccess { map -> _submissions.value = map }
            }
        }
    }

    fun clearFeedback() {
        _actionError.value = null
        _actionNotice.value = null
    }

    fun updateConnectionStatus(status: String) {
        viewModelScope.launch {
            repository.setConnectionStatus(roomCode, status)
        }
    }

    fun updateLobbyConfig(mode: GameMode, mood: GameMood, totalRounds: Int) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.updateLobbyConfig(
                roomCode = roomCode,
                mode = mode,
                mood = mood,
                totalRounds = totalRounds,
                recentlyPlayedIds = localPrefs.value.recentlyPlayedIds
            ).onFailure { err ->
                _actionError.value = friendlyFirestoreMessage(err, "Could not update lobby settings.")
            }
            _isSubmitting.value = false
        }
    }

    fun toggleReady(currentReady: Boolean) {
        viewModelScope.launch {
            repository.setPlayerReady(roomCode, !currentReady)
                .onFailure { err ->
                    _actionError.value = friendlyFirestoreMessage(err, "Could not update readiness.")
                }
        }
    }

    fun startGame() {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.startGame(room)
                .onSuccess {
                    val prefs = localPrefs.value
                    soundAndHaptics.playSparkFeedback(prefs.soundEnabled, prefs.silentMode)
                }
                .onFailure { err ->
                    _actionError.value = friendlyFirestoreMessage(err, "Could not start the game.")
                }
            _isSubmitting.value = false
        }
    }

    fun submitAnswer(answer: String) {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        val round = currentRound.value ?: return
        val myPlayer = if (currentUserId == room.hostId) hostPlayer.value else guestPlayer.value
        val displayName = myPlayer?.displayName ?: "Partner"
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.submitPrivateAnswer(
                roomCode = roomCode,
                roundId = round.id,
                displayName = displayName,
                answer = answer,
                memberUids = round.memberUids
            ).onSuccess {
                val prefs = localPrefs.value
                soundAndHaptics.playSparkFeedback(prefs.soundEnabled, prefs.silentMode)
            }.onFailure { err ->
                _actionError.value = friendlyFirestoreMessage(err, "Failed to lock in your answer.")
            }
            _isSubmitting.value = false
        }
    }

    fun confirmMindReader(accurate: Boolean) {
        val round = currentRound.value ?: return
        val predictorUid = round.memberUids.firstOrNull { it != round.assignedPlayerId } ?: return
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.confirmMindReaderPrediction(roomCode, round.id, predictorUid, accurate)
                .onSuccess {
                    if (accurate) {
                        val prefs = localPrefs.value
                        soundAndHaptics.playSparkFeedback(prefs.soundEnabled, prefs.silentMode)
                    }
                }
                .onFailure { err ->
                    _actionError.value = friendlyFirestoreMessage(err, "Could not confirm prediction.")
                }
            _isSubmitting.value = false
        }
    }

    fun startChallengeTimer(seconds: Int) {
        timerJob?.cancel()
        _timerRemaining.value = seconds
        _timerRunning.value = true
        timerJob = viewModelScope.launch {
            var left = seconds
            while (left > 0) {
                delay(1000L)
                left -= 1
                _timerRemaining.value = left
            }
            _timerRunning.value = false
            val prefs = localPrefs.value
            soundAndHaptics.playRevealFeedback(prefs.soundEnabled, prefs.silentMode)
        }
    }

    fun completeChallenge() {
        val round = currentRound.value ?: return
        timerJob?.cancel()
        _timerRunning.value = false
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.completeLittleAdventure(roomCode, round.id, round.assignedPlayerId)
                .onSuccess {
                    val prefs = localPrefs.value
                    soundAndHaptics.playSparkFeedback(prefs.soundEnabled, prefs.silentMode)
                }
                .onFailure { err ->
                    _actionError.value = friendlyFirestoreMessage(err, "Could not record challenge completion.")
                }
            _isSubmitting.value = false
        }
    }

    fun awardAdventureBonus() {
        val round = currentRound.value ?: return
        viewModelScope.launch {
            repository.awardAdventureBonus(roomCode, round.id, round.assignedPlayerId)
                .onSuccess {
                    _actionNotice.value = "+5 Bonus Sparks awarded!"
                    val prefs = localPrefs.value
                    soundAndHaptics.playSparkFeedback(prefs.soundEnabled, prefs.silentMode)
                }
                .onFailure { err ->
                    _actionError.value = friendlyFirestoreMessage(err, "Could not award bonus.")
                }
        }
    }

    fun skipCurrentRound() {
        val round = currentRound.value ?: return
        timerJob?.cancel()
        _timerRunning.value = false
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.skipRound(roomCode, round.id)
                .onFailure { err ->
                    _actionError.value = friendlyFirestoreMessage(err, "Could not skip round.")
                }
            _isSubmitting.value = false
        }
    }

    fun advanceToNextRound() {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        val round = currentRound.value ?: return
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.advanceToNextRound(room, round.id, localPrefs.value.recentlyPlayedIds)
                .onFailure { err ->
                    _actionError.value = friendlyFirestoreMessage(err, "Could not advance to next round.")
                }
            _isSubmitting.value = false
        }
    }

    fun endGameNow() {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.endGameEarly(roomCode)
                .onFailure { err ->
                    _actionError.value = friendlyFirestoreMessage(err, "Could not finish session.")
                }
            _isSubmitting.value = false
        }
    }

    fun saveRoundToMemoryBook(personalNote: String = "", emoji: String = "✨") {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        val round = currentRound.value ?: return
        val coupleId = room.coupleId
        if (coupleId.isBlank() || room.playerIds.size < 2) {
            _actionError.value = "Both partners must be connected to save a shared memory."
            return
        }
        val question = QuestionBank.getById(round.questionId) ?: return
        val host = hostPlayer.value
        val guest = guestPlayer.value
        val subs = _submissions.value
        val hostSub = subs[room.hostId]?.answer.orEmpty()
        val guestId = room.playerIds.firstOrNull { it != room.hostId }.orEmpty()
        val guestSub = subs[guestId]?.answer.orEmpty()

        viewModelScope.launch {
            _isSubmitting.value = true
            repository.saveMemory(
                coupleId = coupleId,
                partnerIds = room.playerIds,
                questionText = question.text,
                mode = question.mode.id,
                category = question.category,
                playerOneUid = room.hostId,
                playerOneName = host?.displayName ?: "Partner 1",
                playerOneAnswer = hostSub,
                playerTwoUid = guestId,
                playerTwoName = guest?.displayName ?: "Partner 2",
                playerTwoAnswer = guestSub,
                personalNote = personalNote,
                emoji = emoji,
                roomCodeForCount = room.code
            ).onSuccess {
                _savedRoundIds.value = _savedRoundIds.value + round.id
                _actionNotice.value = "Saved to Our Little Universe!"
            }.onFailure { err ->
                _actionError.value = friendlyFirestoreMessage(err, "Could not save memory.")
            }
            _isSubmitting.value = false
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "GameVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
