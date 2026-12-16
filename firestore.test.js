const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const CHARLIE_UID = "charlie_789";
const COUPLE_ID = "alice_123_bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("User profiles: unauthenticated denied, owner CRUD allowed, cross-user denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      avatarId: "celestial_rose",
      partnerNickname: "Bobby",
      totalGamesPlayed: 0,
      totalSparks: 0,
      soundEnabled: true,
      animationsEnabled: true,
      silentMode: false,
      notificationsOptIn: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Ally",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read & write fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Multiplayer room lifecycle: create, join, private submissions before reveal, reveal unlock, stranger isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const roomCode = "K7M2PX";

  // 1. Alice checks non-existent room code (as in createRoom transaction) and creates room
  await assertSucceeds(aliceDb.collection("rooms").doc(roomCode).get());
  await assertSucceeds(
    aliceDb.collection("rooms").doc(roomCode).set({
      code: roomCode,
      hostId: ALICE_UID,
      playerIds: [ALICE_UID],
      status: "LOBBY",
      selectedMode: "MIXED",
      mood: "BALANCED",
      totalRounds: 20,
      currentRoundNumber: 0,
      currentRoundId: "",
      questionIds: ["mr_01", "rs_01"],
      coupleId: "",
      totalSparks: 0,
      matchesCount: 0,
      challengesCompleted: 0,
      memoriesSavedCount: 0,
      expiresAtEpochMs: Date.now() + 86400000,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("rooms").doc(roomCode).collection("players").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      avatarId: "celestial_rose",
      ready: false,
      connectionStatus: "CONNECTED",
      sparks: 0,
      memberUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // 2. Bob looks up open LOBBY room by code and joins
  await assertSucceeds(bobDb.collection("rooms").doc(roomCode).get());
  await assertSucceeds(
    bobDb.collection("rooms").doc(roomCode).update({
      playerIds: [ALICE_UID, BOB_UID],
      coupleId: COUPLE_ID,
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  await assertSucceeds(
    bobDb.collection("rooms").doc(roomCode).collection("players").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      avatarId: "moon_lavender",
      ready: true,
      connectionStatus: "CONNECTED",
      sparks: 0,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Charlie cannot read room after full or join
  await assertFails(
    charlieDb.collection("rooms").doc(roomCode).update({
      playerIds: [ALICE_UID, BOB_UID, CHARLIE_UID],
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertFails(charlieDb.collection("rooms").where("playerIds", "array-contains", ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("rooms").where("playerIds", "array-contains", ALICE_UID).get());

  // 3. Round 1 starts; Alice submits private answer
  const roundRef = aliceDb.collection("rooms").doc(roomCode).collection("rounds").doc("round_1");
  await assertSucceeds(
    roundRef.set({
      roundNumber: 1,
      questionId: "mr_01",
      mode: "MIND_READER",
      assignedPlayerId: ALICE_UID,
      state: "QUESTION_DISPLAYED",
      submittedUserIds: [],
      memberUids: [ALICE_UID, BOB_UID],
      hostId: ALICE_UID,
      sparksAwarded: 0,
      match: false,
      mindReaderConfirmed: false,
      challengeCompleted: false,
      bonusAwarded: false,
      skipped: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice locks in private submission
  await assertSucceeds(
    roundRef.collection("submissions").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      answer: "Deep ocean darkness",
      memberUids: [ALICE_UID, BOB_UID],
      submittedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    roundRef.update({
      submittedUserIds: [ALICE_UID],
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // CRITICAL: Bob MUST NOT be able to read Alice's submission before REVEAL, nor list submissions!
  await assertFails(
    bobDb.collection("rooms").doc(roomCode).collection("rounds").doc("round_1").collection("submissions").doc(ALICE_UID).get()
  );
  await assertFails(
    bobDb.collection("rooms").doc(roomCode).collection("rounds").doc("round_1").collection("submissions").get()
  );
  // Alice CAN read her own submission
  await assertSucceeds(roundRef.collection("submissions").doc(ALICE_UID).get());

  // 4. Bob submits and transitions round to REVEAL
  const bobRoundRef = bobDb.collection("rooms").doc(roomCode).collection("rounds").doc("round_1");
  await assertSucceeds(
    bobRoundRef.collection("submissions").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      answer: "Deep water",
      memberUids: [ALICE_UID, BOB_UID],
      submittedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobRoundRef.update({
      submittedUserIds: [ALICE_UID, BOB_UID],
      state: "REVEAL",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Now BOTH Alice and Bob can read both submissions, while Charlie still fails!
  await assertSucceeds(bobRoundRef.collection("submissions").doc(ALICE_UID).get());
  await assertSucceeds(roundRef.collection("submissions").doc(BOB_UID).get());
  await assertFails(
    charlieDb.collection("rooms").doc(roomCode).collection("rounds").doc("round_1").collection("submissions").doc(ALICE_UID).get()
  );

  // 5. Terminal round lock: once ROUND_COMPLETED, further edits fail
  await assertSucceeds(
    roundRef.update({
      state: "ROUND_COMPLETED",
      mindReaderConfirmed: true,
      sparksAwarded: 10,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    roundRef.update({
      sparksAwarded: 50,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Couples space: memories, milestones, reunion countdown, and daily question privacy", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 4000);

  // Check non-existent couple doc before creation (member succeeds, outsider denied)
  await assertSucceeds(aliceDb.collection("couples").doc(COUPLE_ID).get());
  await assertFails(charlieDb.collection("couples").doc(COUPLE_ID).get());
  await assertSucceeds(
    aliceDb.collection("couples").doc(COUPLE_ID).set({
      partnerIds: [ALICE_UID, BOB_UID],
      reunionDateEpochMs: 0,
      proposedReunionDateEpochMs: 0,
      proposedByUserId: "",
      reunionTitle: "Until We Meet Again",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Memory creation & partner access; Charlie denied
  await assertSucceeds(
    aliceDb.collection("couples").doc(COUPLE_ID).collection("memories").doc("mem_1").set({
      partnerIds: [ALICE_UID, BOB_UID],
      authorId: ALICE_UID,
      questionText: "What would our perfect Sunday look like?",
      mode: "NEXT_CHAPTER",
      category: "Future",
      playerOneUid: ALICE_UID,
      playerOneName: "Alice",
      playerOneAnswer: "Coffee on the balcony and slow jazz.",
      playerTwoUid: BOB_UID,
      playerTwoName: "Bob",
      playerTwoAnswer: "Making pancakes together.",
      personalNote: "Save this for our first apartment!",
      emoji: "✨",
      favorite: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("couples").doc(COUPLE_ID).collection("memories").where("partnerIds", "array-contains", BOB_UID).get()
  );
  await assertFails(
    charlieDb.collection("couples").doc(COUPLE_ID).collection("memories").doc("mem_1").get()
  );
  await assertFails(
    charlieDb.collection("couples").doc(COUPLE_ID).collection("memories").get()
  );
  await assertFails(
    charlieDb.collection("couples").doc(COUPLE_ID).collection("memories").where("partnerIds", "array-contains", ALICE_UID).get()
  );

  // Daily question privacy before both answer (also allow get when doc doesn't exist yet)
  const dailyRef = aliceDb.collection("couples").doc(COUPLE_ID).collection("dailyQuestions").doc("2026-11-20");
  await assertSucceeds(dailyRef.get());
  await assertSucceeds(
    dailyRef.set({
      partnerIds: [ALICE_UID, BOB_UID],
      dateId: "2026-11-20",
      questionText: "What made you smile today?",
      submittedUserIds: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    dailyRef.collection("answers").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      answer: "Hearing your laugh on our morning call.",
      partnerIds: [ALICE_UID, BOB_UID],
      submittedAt: now,
    })
  );

  // Bob cannot read Alice's daily answer until Bob also submits
  await assertFails(
    bobDb.collection("couples").doc(COUPLE_ID).collection("dailyQuestions").doc("2026-11-20").collection("answers").doc(ALICE_UID).get()
  );

  await assertSucceeds(
    bobDb.collection("couples").doc(COUPLE_ID).collection("dailyQuestions").doc("2026-11-20").collection("answers").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      answer: "Your goodnight message.",
      partnerIds: [ALICE_UID, BOB_UID],
      submittedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("couples").doc(COUPLE_ID).collection("dailyQuestions").doc("2026-11-20").update({
      submittedUserIds: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Now Bob can read Alice's daily answer
  await assertSucceeds(
    bobDb.collection("couples").doc(COUPLE_ID).collection("dailyQuestions").doc("2026-11-20").collection("answers").doc(ALICE_UID).get()
  );
});
