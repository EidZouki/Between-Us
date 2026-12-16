package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class GameMode(
    val id: String,
    val title: String,
    val subtitle: String
) {
    MIXED("MIXED", "All Modes Mixed", "A curated blend of every mode tailored to your mood"),
    MIND_READER("MIND_READER", "The Mind Reader", "Predict your partner's answers (+10 sparks)"),
    REAL_STUFF("REAL_STUFF", "The Real Stuff", "Meaningful emotional conversation across 3 depths"),
    PICK_YOUR_PERSON("PICK_YOUR_PERSON", "Pick Your Person", "Playful two-choice compatibility (+5 sparks each)"),
    LITTLE_ADVENTURES("LITTLE_ADVENTURES", "Little Adventures", "Live video-call dares & improv (+10 sparks)"),
    NEXT_CHAPTER("NEXT_CHAPTER", "Our Next Chapter", "Imagine and plan your shared future together");

    companion object {
        fun fromRaw(raw: String?): GameMode =
            entries.firstOrNull { it.name == raw || it.id == raw } ?: MIXED
    }
}

enum class GameMood(
    val id: String,
    val title: String,
    val description: String
) {
    PLAYFUL("PLAYFUL", "Playful", "Prioritize comedy, funny dares, and lighthearted choices"),
    BALANCED("BALANCED", "Balanced", "Blend laughter, romance, emotional depth, and future dreams"),
    HEART_TO_HEART("HEART_TO_HEART", "Heart-to-Heart", "Prioritize vulnerability, deep connection, and your future");

    companion object {
        fun fromRaw(raw: String?): GameMood =
            entries.firstOrNull { it.name == raw || it.id == raw } ?: BALANCED
    }
}

enum class GameLength(val rounds: Int, val title: String, val subtitle: String) {
    QUICK_DATE(10, "Quick Date", "10 rounds"),
    DATE_NIGHT(20, "Date Night", "20 rounds"),
    DEEP_CONNECTION(30, "Deep Connection", "30 rounds"),
    ENDLESS(0, "Endless Mode", "Unlimited rounds");

    companion object {
        fun fromRounds(rounds: Int): GameLength =
            entries.firstOrNull { it.rounds == rounds } ?: DATE_NIGHT
    }
}

enum class RoomStatus(val raw: String) {
    LOBBY("LOBBY"),
    READY("READY"),
    PLAYING("PLAYING"),
    PAUSED("PAUSED"),
    GAME_COMPLETED("GAME_COMPLETED");

    companion object {
        fun fromRaw(raw: String?): RoomStatus =
            entries.firstOrNull { it.raw == raw } ?: LOBBY
    }
}

enum class RoundState(val raw: String) {
    QUESTION_DISPLAYED("QUESTION_DISPLAYED"),
    REVEAL("REVEAL"),
    ROUND_COMPLETED("ROUND_COMPLETED");

    companion object {
        fun fromRaw(raw: String?): RoundState =
            entries.firstOrNull { it.raw == raw } ?: QUESTION_DISPLAYED
    }
}

enum class AvatarOption(val id: String, val label: String) {
    CELESTIAL_ROSE("celestial_rose", "Rose Star"),
    MOON_LAVENDER("moon_lavender", "Crescent Moon"),
    STAR_GOLD("star_gold", "Golden Spark"),
    AURORA_MINT("aurora_mint", "Northern Light"),
    SUNSET_AMBER("sunset_amber", "Warm Horizon"),
    MIDNIGHT_COMET("midnight_comet", "Night Comet"),
    CONSTELLATION("constellation", "Twin Stars"),
    VELVET_HEART("velvet_heart", "Velvet Pulse");

    companion object {
        fun fromId(id: String?): AvatarOption =
            entries.firstOrNull { it.id == id } ?: CELESTIAL_ROSE
    }
}

enum class MilestoneType(val raw: String, val label: String) {
    MET("MET", "Day We Met"),
    FIRST_DATE("FIRST_DATE", "First Date"),
    ANNIVERSARY("ANNIVERSARY", "Anniversary"),
    FIRST_TRIP("FIRST_TRIP", "First Trip Together"),
    MEMORY("MEMORY", "Favorite Memory"),
    REUNION("REUNION", "Planned Reunion"),
    CUSTOM("CUSTOM", "Custom Milestone");

    companion object {
        fun fromRaw(raw: String?): MilestoneType =
            entries.firstOrNull { it.raw == raw } ?: CUSTOM
    }
}

enum class AnswerType {
    TEXT,
    MULTIPLE_CHOICE,
    CHALLENGE
}

data class GameQuestion(
    val id: String,
    val mode: GameMode,
    val category: String,
    val difficulty: Int,       // 1..3
    val emotionalDepth: Int,   // 1 = Light, 2 = Meaningful, 3 = Deep
    val title: String = "",    // Used mainly for Little Adventures
    val text: String,
    val answerType: AnswerType,
    val options: List<String> = emptyList(),
    val timerSeconds: Int? = null,
    val points: Int = 0
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Partner",
    val avatarId: String = AvatarOption.CELESTIAL_ROSE.id,
    val partnerNickname: String = "",
    val coupleId: String = "",
    val lastRoomId: String = "",
    val totalGamesPlayed: Long = 0L,
    val totalSparks: Long = 0L,
    val soundEnabled: Boolean = true,
    val animationsEnabled: Boolean = true,
    val silentMode: Boolean = false,
    val notificationsOptIn: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameRoom(
    @DocumentId val id: String = "",
    val code: String = "",
    val hostId: String = "",
    val playerIds: List<String> = emptyList(),
    val status: String = RoomStatus.LOBBY.raw,
    val selectedMode: String = GameMode.MIXED.id,
    val mood: String = GameMood.BALANCED.id,
    val totalRounds: Long = 20L,
    val currentRoundNumber: Long = 0L,
    val currentRoundId: String = "",
    val questionIds: List<String> = emptyList(),
    val coupleId: String = "",
    val totalSparks: Long = 0L,
    val matchesCount: Long = 0L,
    val challengesCompleted: Long = 0L,
    val memoriesSavedCount: Long = 0L,
    val expiresAtEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomPlayer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Partner",
    val avatarId: String = AvatarOption.CELESTIAL_ROSE.id,
    val ready: Boolean = false,
    val connectionStatus: String = "CONNECTED",
    val sparks: Long = 0L,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameRound(
    @DocumentId val id: String = "",
    val roundNumber: Long = 1L,
    val questionId: String = "",
    val mode: String = GameMode.MIND_READER.id,
    val assignedPlayerId: String = "",
    val state: String = RoundState.QUESTION_DISPLAYED.raw,
    val submittedUserIds: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    val hostId: String = "",
    val sparksAwarded: Long = 0L,
    val match: Boolean = false,
    val mindReaderConfirmed: Boolean = false,
    val challengeCompleted: Boolean = false,
    val bonusAwarded: Boolean = false,
    val skipped: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoundSubmission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val answer: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val submittedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoupleSpace(
    @DocumentId val id: String = "",
    val partnerIds: List<String> = emptyList(),
    val reunionDateEpochMs: Long = 0L,
    val proposedReunionDateEpochMs: Long = 0L,
    val proposedByUserId: String = "",
    val reunionTitle: String = "Until We Meet Again",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SharedMemory(
    @DocumentId val id: String = "",
    val partnerIds: List<String> = emptyList(),
    val authorId: String = "",
    val questionText: String = "",
    val mode: String = "",
    val category: String = "",
    val playerOneUid: String = "",
    val playerOneName: String = "",
    val playerOneAnswer: String = "",
    val playerTwoUid: String = "",
    val playerTwoName: String = "",
    val playerTwoAnswer: String = "",
    val personalNote: String = "",
    val emoji: String = "✨",
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RelationshipMilestone(
    @DocumentId val id: String = "",
    val partnerIds: List<String> = emptyList(),
    val authorId: String = "",
    val title: String = "",
    val dateLabel: String = "",
    val note: String = "",
    val milestoneType: String = MilestoneType.CUSTOM.raw,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyQuestion(
    @DocumentId val id: String = "",
    val partnerIds: List<String> = emptyList(),
    val dateId: String = "",
    val questionText: String = "",
    val submittedUserIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyAnswer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val answer: String = "",
    val partnerIds: List<String> = emptyList(),
    @ServerTimestamp val submittedAt: Timestamp? = null
)
