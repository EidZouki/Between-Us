package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.questions.QuestionBank
import com.example.model.AvatarOption
import com.example.model.CoupleSpace
import com.example.model.DailyAnswer
import com.example.model.DailyQuestion
import com.example.model.GameMode
import com.example.model.GameMood
import com.example.model.GameRoom
import com.example.model.GameRound
import com.example.model.MilestoneType
import com.example.model.RelationshipMilestone
import com.example.model.RoomPlayer
import com.example.model.RoomStatus
import com.example.model.RoundState
import com.example.model.RoundSubmission
import com.example.model.SharedMemory
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

class BetweenUsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val random = SecureRandom()
    private val codeAlphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun generateRoomCode(): String {
        return buildString(6) {
            repeat(6) {
                append(codeAlphabet[random.nextInt(codeAlphabet.length)])
            }
        }
    }

    // ==================== USER PROFILE ====================

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        if (userId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun ensureOrCreateUserProfile(
        defaultName: String
    ): Result<UserProfile> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid)
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) return Result.success(existing)
            }
            val cleanName = defaultName.trim().ifBlank { "Partner" }.take(40)
            val payload = mapOf(
                "userId" to uid,
                "displayName" to cleanName,
                "avatarId" to AvatarOption.CELESTIAL_ROSE.id,
                "partnerNickname" to "",
                "coupleId" to "",
                "lastRoomId" to "",
                "totalGamesPlayed" to 0L,
                "totalSparks" to 0L,
                "soundEnabled" to true,
                "animationsEnabled" to true,
                "silentMode" to false,
                "notificationsOptIn" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            val created = docRef.get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(userId = uid, displayName = cleanName)
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        avatarId: String,
        partnerNickname: String
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().ifBlank { "Partner" }.take(40)
            val cleanPartner = partnerNickname.trim().take(40)
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "avatarId" to avatarId.take(40),
                    "partnerNickname" to cleanPartner,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserPreferences(
        soundEnabled: Boolean,
        animationsEnabled: Boolean,
        silentMode: Boolean,
        notificationsOptIn: Boolean
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "soundEnabled" to soundEnabled,
                    "animationsEnabled" to animationsEnabled,
                    "silentMode" to silentMode,
                    "notificationsOptIn" to notificationsOptIn,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLastRoomAndCouple(lastRoomId: String, coupleId: String? = null): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val updates = mutableMapOf<String, Any>(
                "lastRoomId" to lastRoomId.take(20),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!coupleId.isNullOrBlank()) {
                updates["coupleId"] = coupleId.take(260)
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordGameCompletionStats(sparksEarned: Long): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "totalGamesPlayed" to FieldValue.increment(1L),
                    "totalSparks" to FieldValue.increment(sparksEarned.coerceAtLeast(0L)),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserProfileDoc(): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ==================== MULTIPLAYER ROOMS ====================

    fun observeMyRooms(userId: String): Flow<List<GameRoom>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .whereArrayContains("playerIds", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeRoom(roomCode: String): Flow<GameRoom?> = flow {
        if (roomCode.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "rooms/$roomCode"
        emitAll(
            db.collection("rooms").document(roomCode)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, auth.currentUser?.uid)
                    throw error
                }
        )
    }

    fun observeRoomPlayer(roomCode: String, playerId: String): Flow<RoomPlayer?> = flow {
        if (roomCode.isBlank() || playerId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "rooms/$roomCode/players/$playerId"
        emitAll(
            db.collection("rooms").document(roomCode)
                .collection("players").document(playerId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(RoomPlayer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, auth.currentUser?.uid)
                    throw error
                }
        )
    }

    suspend fun createRoom(
        profile: UserProfile,
        mode: GameMode,
        mood: GameMood,
        totalRounds: Int,
        recentlyPlayedIds: Set<String>
    ): Result<String> {
        var attemptPath = "rooms"
        return try {
            val uid = requireUserId()
            val selectedQuestions = QuestionBank.selectQuestionsForSession(
                mode = mode,
                mood = mood,
                totalRounds = totalRounds,
                recentlyPlayedIds = recentlyPlayedIds
            ).map { it.id }

            var createdCode: String? = null
            repeat(6) {
                if (createdCode != null) return@repeat
                val candidate = generateRoomCode()
                val roomRef = db.collection("rooms").document(candidate)
                attemptPath = roomRef.path
                val succeeded = db.runTransaction { tx ->
                    val existing = tx.get(roomRef)
                    if (existing.exists()) {
                        false
                    } else {
                        val roomPayload = mapOf(
                            "code" to candidate,
                            "hostId" to uid,
                            "playerIds" to listOf(uid),
                            "status" to RoomStatus.LOBBY.raw,
                            "selectedMode" to mode.id,
                            "mood" to mood.id,
                            "totalRounds" to totalRounds.toLong(),
                            "currentRoundNumber" to 0L,
                            "currentRoundId" to "",
                            "questionIds" to selectedQuestions,
                            "coupleId" to "",
                            "totalSparks" to 0L,
                            "matchesCount" to 0L,
                            "challengesCompleted" to 0L,
                            "memoriesSavedCount" to 0L,
                            "expiresAtEpochMs" to (System.currentTimeMillis() + 24L * 60L * 60L * 1000L),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        tx.set(roomRef, roomPayload)
                        true
                    }
                }.await()
                if (succeeded) {
                    createdCode = candidate
                }
            }

            val finalCode = createdCode
                ?: return Result.failure(IllegalStateException("Could not allocate a unique room code. Please try again."))

            // Create host player document after room commit so isRoomMemberByGet(roomId) evaluates true
            val playerRef = db.collection("rooms").document(finalCode)
                .collection("players").document(uid)
            attemptPath = playerRef.path
            playerRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to profile.displayName.ifBlank { "Partner" }.take(40),
                    "avatarId" to profile.avatarId.ifBlank { AvatarOption.CELESTIAL_ROSE.id },
                    "ready" to false,
                    "connectionStatus" to "CONNECTED",
                    "sparks" to 0L,
                    "memberUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            runCatching { updateLastRoomAndCouple(finalCode, null) }
            Result.success(finalCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, attemptPath)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(rawCode: String, profile: UserProfile): Result<GameRoom> {
        val code = rawCode.trim().uppercase()
        if (!code.matches(Regex("^[A-Z0-9]{6}$"))) {
            return Result.failure(IllegalArgumentException("Please enter a valid 6-character room code."))
        }
        val roomRef = db.collection("rooms").document(code)
        return try {
            val uid = requireUserId()
            val snapshot = roomRef.get().await()
            if (!snapshot.exists()) {
                return Result.failure(IllegalArgumentException("No room found with code $code. Check the code with your partner."))
            }
            val room = snapshot.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Unable to read room details."))

            if (room.expiresAtEpochMs in 1 until System.currentTimeMillis() && uid !in room.playerIds) {
                return Result.failure(IllegalStateException("This room has expired. Ask your partner to create a new room."))
            }

            // Reconnection path if user is already in this room
            if (uid in room.playerIds) {
                val playerRef = roomRef.collection("players").document(uid)
                val playerSnap = playerRef.get().await()
                if (playerSnap.exists()) {
                    playerRef.update(
                        mapOf(
                            "connectionStatus" to "CONNECTED",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    playerRef.set(
                        mapOf(
                            "userId" to uid,
                            "displayName" to profile.displayName.ifBlank { "Partner" }.take(40),
                            "avatarId" to profile.avatarId.ifBlank { AvatarOption.MOON_LAVENDER.id },
                            "ready" to false,
                            "connectionStatus" to "CONNECTED",
                            "sparks" to 0L,
                            "memberUids" to room.playerIds,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                updateLastRoomAndCouple(code, room.coupleId.ifBlank { null })
                return Result.success(room)
            }

            if (room.playerIds.size >= 2) {
                return Result.failure(IllegalStateException("This room is already full with two partners."))
            }
            if (room.status != RoomStatus.LOBBY.raw) {
                return Result.failure(IllegalStateException("This session is no longer accepting new players."))
            }

            val hostId = room.hostId
            val updatedMembers = listOf(hostId, uid)
            val coupleId = updatedMembers.sorted().joinToString("_")

            db.runTransaction { tx ->
                val fresh = tx.get(roomRef)
                val currentPlayers = (fresh.get("playerIds") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                val status = fresh.getString("status") ?: RoomStatus.LOBBY.raw
                if (currentPlayers.size >= 2) {
                    throw IllegalStateException("This room is already full.")
                }
                if (status != RoomStatus.LOBBY.raw) {
                    throw IllegalStateException("Room is no longer in lobby.")
                }
                tx.update(
                    roomRef,
                    mapOf(
                        "playerIds" to updatedMembers,
                        "coupleId" to coupleId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            // Create guest player doc and sync memberUids on host player doc
            val guestPlayerRef = roomRef.collection("players").document(uid)
            guestPlayerRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to profile.displayName.ifBlank { "Partner" }.take(40),
                    "avatarId" to profile.avatarId.ifBlank { AvatarOption.MOON_LAVENDER.id },
                    "ready" to false,
                    "connectionStatus" to "CONNECTED",
                    "sparks" to 0L,
                    "memberUids" to updatedMembers,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val hostPlayerRef = roomRef.collection("players").document(hostId)
            runCatching {
                hostPlayerRef.update(
                    mapOf(
                        "memberUids" to updatedMembers,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Ensure shared couple space & update profile links
            ensureCoupleSpace(coupleId, updatedMembers)
            updateLastRoomAndCouple(code, coupleId)

            val refreshedRoom = roomRef.get().await()
                .toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: room.copy(playerIds = updatedMembers, coupleId = coupleId)

            Result.success(refreshedRoom)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateLobbyConfig(
        roomCode: String,
        mode: GameMode,
        mood: GameMood,
        totalRounds: Int,
        recentlyPlayedIds: Set<String>
    ): Result<Unit> {
        val roomRef = db.collection("rooms").document(roomCode)
        return try {
            requireUserId()
            val selectedQuestions = QuestionBank.selectQuestionsForSession(
                mode = mode,
                mood = mood,
                totalRounds = totalRounds,
                recentlyPlayedIds = recentlyPlayedIds
            ).map { it.id }

            roomRef.update(
                mapOf(
                    "selectedMode" to mode.id,
                    "mood" to mood.id,
                    "totalRounds" to totalRounds.toLong(),
                    "questionIds" to selectedQuestions,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun setPlayerReady(roomCode: String, ready: Boolean): Result<Unit> {
        var path = "rooms/$roomCode/players"
        return try {
            val uid = requireUserId()
            val playerRef = db.collection("rooms").document(roomCode).collection("players").document(uid)
            path = playerRef.path
            playerRef.update(
                mapOf(
                    "ready" to ready,
                    "connectionStatus" to "CONNECTED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setConnectionStatus(roomCode: String, status: String): Result<Unit> {
        var path = "rooms/$roomCode/players"
        return try {
            val uid = requireUserId()
            val playerRef = db.collection("rooms").document(roomCode).collection("players").document(uid)
            path = playerRef.path
            playerRef.update(
                mapOf(
                    "connectionStatus" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startGame(room: GameRoom): Result<Unit> {
        val roomRef = db.collection("rooms").document(room.code)
        return try {
            val uid = requireUserId()
            if (uid != room.hostId) {
                return Result.failure(IllegalStateException("Only the host can launch the game."))
            }
            if (room.playerIds.size < 2) {
                return Result.failure(IllegalStateException("Wait for your partner to join before starting."))
            }
            val firstQuestionId = room.questionIds.firstOrNull()
                ?: QuestionBank.selectQuestionsForSession(
                    GameMode.fromRaw(room.selectedMode),
                    GameMood.fromRaw(room.mood),
                    room.totalRounds.toInt(),
                    emptySet()
                ).first().id
            val question = QuestionBank.getById(firstQuestionId) ?: QuestionBank.allQuestions.first()
            val roundId = "round_1"

            val roundRef = roomRef.collection("rounds").document(roundId)
            val existingRound = roundRef.get().await()
            if (!existingRound.exists()) {
                roundRef.set(
                    mapOf(
                        "roundNumber" to 1L,
                        "questionId" to question.id,
                        "mode" to question.mode.id,
                        "assignedPlayerId" to room.playerIds.first(),
                        "state" to RoundState.QUESTION_DISPLAYED.raw,
                        "submittedUserIds" to emptyList<String>(),
                        "memberUids" to room.playerIds,
                        "hostId" to room.hostId,
                        "sparksAwarded" to 0L,
                        "match" to false,
                        "mindReaderConfirmed" to false,
                        "challengeCompleted" to false,
                        "bonusAwarded" to false,
                        "skipped" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            roomRef.update(
                mapOf(
                    "status" to RoomStatus.PLAYING.raw,
                    "currentRoundNumber" to 1L,
                    "currentRoundId" to roundId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, roomRef.path)
            Result.failure(e)
        }
    }

    // ==================== ROUNDS & PRIVATE SUBMISSIONS ====================

    fun observeRound(roomCode: String, roundId: String): Flow<GameRound?> = flow {
        if (roomCode.isBlank() || roundId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "rooms/$roomCode/rounds/$roundId"
        emitAll(
            db.collection("rooms").document(roomCode)
                .collection("rounds").document(roundId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(GameRound::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, auth.currentUser?.uid)
                    throw error
                }
        )
    }

    suspend fun submitPrivateAnswer(
        roomCode: String,
        roundId: String,
        displayName: String,
        answer: String,
        memberUids: List<String>
    ): Result<Unit> {
        val trimmed = answer.trim().take(1000)
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter an answer before locking it in."))
        }
        val roundRef = db.collection("rooms").document(roomCode).collection("rounds").document(roundId)
        return try {
            val uid = requireUserId()
            val subRef = roundRef.collection("submissions").document(uid)
            val existingSub = subRef.get().await()
            if (!existingSub.exists()) {
                subRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to displayName.ifBlank { "Partner" }.take(40),
                        "answer" to trimmed,
                        "memberUids" to memberUids,
                        "submittedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            db.runTransaction { tx ->
                val roundSnap = tx.get(roundRef)
                val currentState = roundSnap.getString("state") ?: RoundState.QUESTION_DISPLAYED.raw
                if (currentState == RoundState.ROUND_COMPLETED.raw) return@runTransaction
                val currentSubs = (roundSnap.get("submittedUserIds") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.toMutableList() ?: mutableListOf()
                if (uid !in currentSubs) {
                    currentSubs.add(uid)
                }
                val newState = if (currentSubs.size >= 2) RoundState.REVEAL.raw else RoundState.QUESTION_DISPLAYED.raw
                tx.update(
                    roundRef,
                    mapOf(
                        "submittedUserIds" to currentSubs.take(2),
                        "state" to newState,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, roundRef.path)
            Result.failure(e)
        }
    }

    suspend fun fetchRevealedSubmissions(
        roomCode: String,
        roundId: String,
        memberUids: List<String>
    ): Result<Map<String, RoundSubmission>> {
        val roundPath = "rooms/$roomCode/rounds/$roundId"
        return try {
            requireUserId()
            val results = mutableMapOf<String, RoundSubmission>()
            for (memberId in memberUids) {
                val snap = db.collection("rooms").document(roomCode)
                    .collection("rounds").document(roundId)
                    .collection("submissions").document(memberId)
                    .get()
                    .await()
                if (snap.exists()) {
                    val sub = snap.toObject(RoundSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (sub != null) {
                        results[memberId] = sub
                    }
                }
            }
            Result.success(results)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "$roundPath/submissions")
            Result.failure(e)
        }
    }

    suspend fun evaluatePickYourPersonMatch(
        roomCode: String,
        roundId: String,
        memberUids: List<String>,
        isMatch: Boolean
    ): Result<Unit> {
        val roomRef = db.collection("rooms").document(roomCode)
        val roundRef = roomRef.collection("rounds").document(roundId)
        return try {
            requireUserId()
            var awardedNow = false
            db.runTransaction { tx ->
                val snap = tx.get(roundRef)
                val alreadyAwarded = snap.getLong("sparksAwarded") ?: 0L
                val alreadyMatched = snap.getBoolean("match") ?: false
                val state = snap.getString("state") ?: RoundState.QUESTION_DISPLAYED.raw
                if (state == RoundState.REVEAL.raw && alreadyAwarded == 0L && !alreadyMatched) {
                    val sparks = if (isMatch) 10L else 0L
                    tx.update(
                        roundRef,
                        mapOf(
                            "match" to isMatch,
                            "sparksAwarded" to sparks,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (isMatch) {
                        awardedNow = true
                    }
                }
            }.await()

            if (awardedNow) {
                roomRef.update(
                    mapOf(
                        "totalSparks" to FieldValue.increment(10L),
                        "matchesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                for (pid in memberUids) {
                    roomRef.collection("players").document(pid).update(
                        mapOf(
                            "sparks" to FieldValue.increment(5L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roundRef.path)
            Result.failure(e)
        }
    }

    suspend fun confirmMindReaderPrediction(
        roomCode: String,
        roundId: String,
        predictorUid: String,
        accurate: Boolean
    ): Result<Unit> {
        val roomRef = db.collection("rooms").document(roomCode)
        val roundRef = roomRef.collection("rounds").document(roundId)
        return try {
            requireUserId()
            var awardedNow = false
            db.runTransaction { tx ->
                val snap = tx.get(roundRef)
                val state = snap.getString("state") ?: RoundState.QUESTION_DISPLAYED.raw
                val alreadyConfirmed = snap.getBoolean("mindReaderConfirmed") ?: false
                if (state != RoundState.ROUND_COMPLETED.raw && !alreadyConfirmed) {
                    val pts = if (accurate) 10L else 0L
                    tx.update(
                        roundRef,
                        mapOf(
                            "mindReaderConfirmed" to accurate,
                            "sparksAwarded" to pts,
                            "state" to RoundState.ROUND_COMPLETED.raw,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (accurate) awardedNow = true
                }
            }.await()

            if (awardedNow) {
                roomRef.update(
                    mapOf(
                        "totalSparks" to FieldValue.increment(10L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                roomRef.collection("players").document(predictorUid).update(
                    mapOf(
                        "sparks" to FieldValue.increment(10L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roundRef.path)
            Result.failure(e)
        }
    }

    suspend fun completeLittleAdventure(
        roomCode: String,
        roundId: String,
        performerUid: String
    ): Result<Unit> {
        val roomRef = db.collection("rooms").document(roomCode)
        val roundRef = roomRef.collection("rounds").document(roundId)
        return try {
            requireUserId()
            var awardedNow = false
            db.runTransaction { tx ->
                val snap = tx.get(roundRef)
                val completed = snap.getBoolean("challengeCompleted") ?: false
                val state = snap.getString("state") ?: RoundState.QUESTION_DISPLAYED.raw
                if (!completed && state != RoundState.ROUND_COMPLETED.raw) {
                    tx.update(
                        roundRef,
                        mapOf(
                            "challengeCompleted" to true,
                            "sparksAwarded" to 10L,
                            "state" to RoundState.REVEAL.raw,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    awardedNow = true
                }
            }.await()

            if (awardedNow) {
                roomRef.update(
                    mapOf(
                        "totalSparks" to FieldValue.increment(10L),
                        "challengesCompleted" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                roomRef.collection("players").document(performerUid).update(
                    mapOf(
                        "sparks" to FieldValue.increment(10L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roundRef.path)
            Result.failure(e)
        }
    }

    suspend fun awardAdventureBonus(
        roomCode: String,
        roundId: String,
        performerUid: String
    ): Result<Unit> {
        val roomRef = db.collection("rooms").document(roomCode)
        val roundRef = roomRef.collection("rounds").document(roundId)
        return try {
            requireUserId()
            var bonusNow = false
            db.runTransaction { tx ->
                val snap = tx.get(roundRef)
                val bonusAlready = snap.getBoolean("bonusAwarded") ?: false
                val state = snap.getString("state") ?: RoundState.QUESTION_DISPLAYED.raw
                if (!bonusAlready && state != RoundState.ROUND_COMPLETED.raw) {
                    val currentSparks = snap.getLong("sparksAwarded") ?: 0L
                    tx.update(
                        roundRef,
                        mapOf(
                            "bonusAwarded" to true,
                            "sparksAwarded" to (currentSparks + 5L).coerceAtMost(50L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    bonusNow = true
                }
            }.await()

            if (bonusNow) {
                roomRef.update(
                    mapOf(
                        "totalSparks" to FieldValue.increment(5L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                roomRef.collection("players").document(performerUid).update(
                    mapOf(
                        "sparks" to FieldValue.increment(5L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roundRef.path)
            Result.failure(e)
        }
    }

    suspend fun skipRound(roomCode: String, roundId: String): Result<Unit> {
        val roundRef = db.collection("rooms").document(roomCode).collection("rounds").document(roundId)
        return try {
            requireUserId()
            db.runTransaction { tx ->
                val snap = tx.get(roundRef)
                val state = snap.getString("state") ?: RoundState.QUESTION_DISPLAYED.raw
                if (state != RoundState.ROUND_COMPLETED.raw) {
                    tx.update(
                        roundRef,
                        mapOf(
                            "skipped" to true,
                            "state" to RoundState.ROUND_COMPLETED.raw,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roundRef.path)
            Result.failure(e)
        }
    }

    suspend fun advanceToNextRound(
        room: GameRoom,
        currentRoundId: String,
        recentlyPlayedIds: Set<String>
    ): Result<Unit> {
        val roomRef = db.collection("rooms").document(room.code)
        val currentRoundRef = roomRef.collection("rounds").document(currentRoundId)
        return try {
            requireUserId()

            // Close current round atomically if not yet ROUND_COMPLETED
            runCatching {
                db.runTransaction { tx ->
                    val snap = tx.get(currentRoundRef)
                    val st = snap.getString("state") ?: RoundState.QUESTION_DISPLAYED.raw
                    if (st != RoundState.ROUND_COMPLETED.raw) {
                        tx.update(
                            currentRoundRef,
                            mapOf(
                                "state" to RoundState.ROUND_COMPLETED.raw,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }.await()
            }

            val nextNumber = room.currentRoundNumber + 1L
            val isFiniteEnded = room.totalRounds > 0L && nextNumber > room.totalRounds
            if (isFiniteEnded) {
                roomRef.update(
                    mapOf(
                        "status" to RoomStatus.GAME_COMPLETED.raw,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(Unit)
            }

            val idx = (nextNumber - 1L).toInt()
            var updatedQuestionIds = room.questionIds
            val nextQuestionId = if (idx < updatedQuestionIds.size) {
                updatedQuestionIds[idx]
            } else {
                // Endless mode refresh batch
                val fresh = QuestionBank.selectQuestionsForSession(
                    mode = GameMode.fromRaw(room.selectedMode),
                    mood = GameMood.fromRaw(room.mood),
                    totalRounds = 30,
                    recentlyPlayedIds = recentlyPlayedIds + updatedQuestionIds
                ).map { it.id }
                updatedQuestionIds = fresh
                fresh.first()
            }

            val question = QuestionBank.getById(nextQuestionId) ?: QuestionBank.allQuestions.random()
            val nextRoundId = "round_$nextNumber"
            val nextRoundRef = roomRef.collection("rounds").document(nextRoundId)

            val assignedPlayer = if (room.playerIds.isNotEmpty()) {
                room.playerIds[((nextNumber - 1L) % room.playerIds.size).toInt()]
            } else room.hostId

            // Prevent duplicate creation if both players tap Next Round simultaneously
            val existingNext = nextRoundRef.get().await()
            if (!existingNext.exists()) {
                nextRoundRef.set(
                    mapOf(
                        "roundNumber" to nextNumber,
                        "questionId" to question.id,
                        "mode" to question.mode.id,
                        "assignedPlayerId" to assignedPlayer,
                        "state" to RoundState.QUESTION_DISPLAYED.raw,
                        "submittedUserIds" to emptyList<String>(),
                        "memberUids" to room.playerIds,
                        "hostId" to room.hostId,
                        "sparksAwarded" to 0L,
                        "match" to false,
                        "mindReaderConfirmed" to false,
                        "challengeCompleted" to false,
                        "bonusAwarded" to false,
                        "skipped" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            db.runTransaction { tx ->
                val freshRoom = tx.get(roomRef)
                val currentNum = freshRoom.getLong("currentRoundNumber") ?: 0L
                val status = freshRoom.getString("status") ?: RoomStatus.PLAYING.raw
                if (status != RoomStatus.GAME_COMPLETED.raw && currentNum < nextNumber) {
                    tx.update(
                        roomRef,
                        mapOf(
                            "currentRoundNumber" to nextNumber,
                            "currentRoundId" to nextRoundId,
                            "questionIds" to updatedQuestionIds.take(50),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun endGameEarly(roomCode: String): Result<Unit> {
        val roomRef = db.collection("rooms").document(roomCode)
        return try {
            requireUserId()
            roomRef.update(
                mapOf(
                    "status" to RoomStatus.GAME_COMPLETED.raw,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    // ==================== COUPLES SHARED UNIVERSE ====================

    suspend fun ensureCoupleSpace(coupleId: String, partnerIds: List<String>): Result<Unit> {
        if (coupleId.isBlank() || partnerIds.size != 2) return Result.success(Unit)
        val docRef = db.collection("couples").document(coupleId)
        return try {
            requireUserId()
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "partnerIds" to partnerIds,
                        "reunionDateEpochMs" to 0L,
                        "proposedReunionDateEpochMs" to 0L,
                        "proposedByUserId" to "",
                        "reunionTitle" to "Until We Meet Again",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeCoupleSpace(coupleId: String): Flow<CoupleSpace?> = flow {
        if (coupleId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "couples/$coupleId"
        emitAll(
            db.collection("couples").document(coupleId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(CoupleSpace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, auth.currentUser?.uid)
                    throw error
                }
        )
    }

    suspend fun proposeReunionDate(
        coupleId: String,
        epochMs: Long,
        title: String
    ): Result<Unit> {
        val docRef = db.collection("couples").document(coupleId)
        return try {
            val uid = requireUserId()
            docRef.update(
                mapOf(
                    "proposedReunionDateEpochMs" to epochMs,
                    "proposedByUserId" to uid,
                    "reunionTitle" to title.trim().ifBlank { "Until We Meet Again" }.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun confirmReunionProposal(
        coupleId: String,
        proposedEpochMs: Long
    ): Result<Unit> {
        val docRef = db.collection("couples").document(coupleId)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "reunionDateEpochMs" to proposedEpochMs,
                    "proposedReunionDateEpochMs" to 0L,
                    "proposedByUserId" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // ==================== SHARED MEMORY BOOK (OUR LITTLE UNIVERSE) ====================

    fun observeMemories(coupleId: String, userId: String): Flow<List<SharedMemory>> = flow {
        if (coupleId.isBlank() || userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "couples/$coupleId/memories"
        emitAll(
            db.collection("couples").document(coupleId).collection("memories")
                .whereArrayContains("partnerIds", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SharedMemory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun saveMemory(
        coupleId: String,
        partnerIds: List<String>,
        questionText: String,
        mode: String,
        category: String,
        playerOneUid: String,
        playerOneName: String,
        playerOneAnswer: String,
        playerTwoUid: String,
        playerTwoName: String,
        playerTwoAnswer: String,
        personalNote: String = "",
        emoji: String = "✨",
        roomCodeForCount: String? = null
    ): Result<Unit> {
        val colRef = db.collection("couples").document(coupleId).collection("memories")
        val docRef = colRef.document()
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "partnerIds" to partnerIds,
                "authorId" to uid,
                "questionText" to questionText.trim().take(500),
                "mode" to mode.take(40),
                "category" to category.take(60),
                "playerOneUid" to playerOneUid.take(128),
                "playerOneName" to playerOneName.take(40),
                "playerOneAnswer" to playerOneAnswer.take(1000),
                "playerTwoUid" to playerTwoUid.take(128),
                "playerTwoName" to playerTwoName.take(40),
                "playerTwoAnswer" to playerTwoAnswer.take(1000),
                "personalNote" to personalNote.trim().take(500),
                "emoji" to emoji.take(16),
                "favorite" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()

            if (!roomCodeForCount.isNullOrBlank()) {
                runCatching {
                    db.collection("rooms").document(roomCodeForCount).update(
                        mapOf(
                            "memoriesSavedCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleMemoryFavorite(coupleId: String, memoryId: String, favorite: Boolean): Result<Unit> {
        val docRef = db.collection("couples").document(coupleId).collection("memories").document(memoryId)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "favorite" to favorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateMemoryNoteAndEmoji(
        coupleId: String,
        memoryId: String,
        note: String,
        emoji: String
    ): Result<Unit> {
        val docRef = db.collection("couples").document(coupleId).collection("memories").document(memoryId)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "personalNote" to note.trim().take(500),
                    "emoji" to emoji.take(16),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun redactMyAnswerFromMemory(coupleId: String, memory: SharedMemory): Result<Unit> {
        val docRef = db.collection("couples").document(coupleId).collection("memories").document(memory.id)
        return try {
            val uid = requireUserId()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (memory.playerOneUid == uid) {
                updates["playerOneAnswer"] = "[Removed by partner]"
            }
            if (memory.playerTwoUid == uid) {
                updates["playerTwoAnswer"] = "[Removed by partner]"
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(coupleId: String, memoryId: String): Result<Unit> {
        val docRef = db.collection("couples").document(coupleId).collection("memories").document(memoryId)
        return try {
            requireUserId()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllCoupleMemories(coupleId: String, userId: String): Result<Unit> {
        val colRef = db.collection("couples").document(coupleId).collection("memories")
        return try {
            requireUserId()
            val docs = colRef.whereArrayContains("partnerIds", userId).get().await()
            for (doc in docs.documents) {
                doc.reference.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, colRef.path)
            Result.failure(e)
        }
    }

    // ==================== RELATIONSHIP MILESTONES (OUR STORY) ====================

    fun observeMilestones(coupleId: String, userId: String): Flow<List<RelationshipMilestone>> = flow {
        if (coupleId.isBlank() || userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "couples/$coupleId/milestones"
        emitAll(
            db.collection("couples").document(coupleId).collection("milestones")
                .whereArrayContains("partnerIds", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RelationshipMilestone::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.dateLabel }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addMilestone(
        coupleId: String,
        partnerIds: List<String>,
        title: String,
        dateLabel: String,
        note: String,
        type: MilestoneType
    ): Result<Unit> {
        val docRef = db.collection("couples").document(coupleId).collection("milestones").document()
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            val cleanDate = dateLabel.trim().take(40)
            if (cleanTitle.isBlank() || cleanDate.isBlank()) {
                return Result.failure(IllegalArgumentException("Please enter both a milestone title and date."))
            }
            docRef.set(
                mapOf(
                    "partnerIds" to partnerIds,
                    "authorId" to uid,
                    "title" to cleanTitle,
                    "dateLabel" to cleanDate,
                    "note" to note.trim().take(500),
                    "milestoneType" to type.raw,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteMilestone(coupleId: String, milestoneId: String): Result<Unit> {
        val docRef = db.collection("couples").document(coupleId).collection("milestones").document(milestoneId)
        return try {
            requireUserId()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // ==================== ONE QUESTION A DAY ====================

    fun observeDailyQuestion(coupleId: String, dateId: String): Flow<DailyQuestion?> = flow {
        if (coupleId.isBlank() || dateId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "couples/$coupleId/dailyQuestions/$dateId"
        emitAll(
            db.collection("couples").document(coupleId)
                .collection("dailyQuestions").document(dateId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(DailyQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, auth.currentUser?.uid)
                    throw error
                }
        )
    }

    suspend fun submitDailyAnswer(
        coupleId: String,
        partnerIds: List<String>,
        dateId: String,
        questionText: String,
        displayName: String,
        answer: String
    ): Result<Unit> {
        val trimmed = answer.trim().take(1000)
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("Please write your thought first."))
        }
        val dailyRef = db.collection("couples").document(coupleId)
            .collection("dailyQuestions").document(dateId)
        return try {
            val uid = requireUserId()
            val snap = dailyRef.get().await()
            if (!snap.exists()) {
                dailyRef.set(
                    mapOf(
                        "partnerIds" to partnerIds,
                        "dateId" to dateId,
                        "questionText" to questionText.take(500),
                        "submittedUserIds" to listOf(uid),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                db.runTransaction { tx ->
                    val fresh = tx.get(dailyRef)
                    val current = (fresh.get("submittedUserIds") as? List<*>)
                        ?.mapNotNull { it as? String }
                        ?.toMutableList() ?: mutableListOf()
                    if (uid !in current) current.add(uid)
                    tx.update(
                        dailyRef,
                        mapOf(
                            "submittedUserIds" to current.take(2),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }.await()
            }

            val answerRef = dailyRef.collection("answers").document(uid)
            val existingAns = answerRef.get().await()
            if (!existingAns.exists()) {
                answerRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to displayName.ifBlank { "Partner" }.take(40),
                        "answer" to trimmed,
                        "partnerIds" to partnerIds,
                        "submittedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, dailyRef.path)
            Result.failure(e)
        }
    }

    suspend fun fetchDailyAnswers(
        coupleId: String,
        dateId: String,
        partnerIds: List<String>,
        allowPartnerRead: Boolean
    ): Result<Map<String, DailyAnswer>> {
        val path = "couples/$coupleId/dailyQuestions/$dateId/answers"
        return try {
            val uid = requireUserId()
            val idsToRead = if (allowPartnerRead) partnerIds else listOf(uid)
            val map = mutableMapOf<String, DailyAnswer>()
            for (pid in idsToRead) {
                val snap = db.collection("couples").document(coupleId)
                    .collection("dailyQuestions").document(dateId)
                    .collection("answers").document(pid)
                    .get()
                    .await()
                if (snap.exists()) {
                    val item = snap.toObject(DailyAnswer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (item != null) map[pid] = item
                }
            }
            Result.success(map)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    private fun handleFlowError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String?
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
