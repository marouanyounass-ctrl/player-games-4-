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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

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

test("Unauthenticated users cannot read or write any user collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate();

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      language: "ar",
      darkTheme: true,
      soundEnabled: true,
      tabletopMode: true,
      aiDifficulty: "medium",
      totalWins: 0,
      totalTournamentsWon: 0,
      totalMatchesPlayed: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("highScores").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("matchHistory").get()
  );
});

test("User profile: owner create, partial update, shadow field denial, immutable createdAt", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  // Valid create matching Kotlin CloudSyncRepository.ensureUserProfile()
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      language: "en",
      darkTheme: true,
      soundEnabled: true,
      tabletopMode: false,
      aiDifficulty: "medium",
      totalWins: 0,
      totalTournamentsWon: 0,
      totalMatchesPlayed: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update matching Kotlin updatePreferences()
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "ar",
      darkTheme: false,
      updatedAt: pastDate(1000),
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "en",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject shadow/ghost field on create
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      language: "en",
      darkTheme: true,
      soundEnabled: true,
      tabletopMode: true,
      aiDifficulty: "hard",
      totalWins: 0,
      totalTournamentsWon: 0,
      totalMatchesPlayed: 0,
      isAdmin: true,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Cross-user isolation: Alice cannot read or write Bob's profile, scores, or history", async () => {
  const ts = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      language: "en",
      darkTheme: true,
      soundEnabled: true,
      tabletopMode: true,
      aiDifficulty: "easy",
      totalWins: 2,
      totalTournamentsWon: 0,
      totalMatchesPlayed: 4,
      createdAt: ts,
      updatedAt: ts,
    });
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("highScores")
      .doc("snake")
      .set({
        userId: BOB_UID,
        gameKey: "snake",
        score: 42,
        difficulty: "medium",
        createdAt: ts,
        updatedAt: ts,
      });
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("matchHistory")
      .doc("m_1")
      .set({
        userId: BOB_UID,
        gameKey: "snake",
        playerCount: 1,
        tournamentMatch: false,
        totalRounds: 1,
        winnerLabel: "Bob",
        topScore: 42,
        aiDifficulty: "medium",
        createdAt: ts,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({ displayName: "Hijack" })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("highScores")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("matchHistory")
      .get()
  );
});

test("High scores: monotonic improvement succeeds, score downgrade and invalid gameKey fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(10000);
  const scoresRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("highScores");

  // Empty subcollection list query succeeds
  await assertSucceeds(scoresRef.get());

  // Create valid high score (NO @DocumentId `id` field)
  await assertSucceeds(
    scoresRef.doc("snake").set({
      userId: ALICE_UID,
      gameKey: "snake",
      score: 25,
      difficulty: "medium",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Higher score update succeeds
  await assertSucceeds(
    scoresRef.doc("snake").update({
      score: 40,
      difficulty: "hard",
      updatedAt: pastDate(1000),
    })
  );

  // Lower score update is rejected
  await assertFails(
    scoresRef.doc("snake").update({
      score: 10,
      difficulty: "easy",
      updatedAt: pastDate(500),
    })
  );

  // Unknown gameKey rejected
  await assertFails(
    scoresRef.doc("invalid_game").set({
      userId: ALICE_UID,
      gameKey: "invalid_game",
      score: 10,
      difficulty: "easy",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Extra @DocumentId `id` field rejected
  await assertFails(
    scoresRef.doc("sumo").set({
      id: "sumo",
      userId: ALICE_UID,
      gameKey: "sumo",
      score: 5,
      difficulty: "easy",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Match history: owner create & query succeed; updates are forbidden", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const historyRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("matchHistory");

  await assertSucceeds(
    historyRef.doc("match_01").set({
      userId: ALICE_UID,
      gameKey: "tournament",
      playerCount: 2,
      tournamentMatch: true,
      totalRounds: 3,
      winnerLabel: "Alice",
      topScore: 9,
      aiDifficulty: "medium",
      createdAt: pastDate(2000),
    })
  );

  // Matches Kotlin repository query: orderBy("createdAt", DESCENDING).limit(25)
  await assertSucceeds(
    historyRef.orderBy("createdAt", "desc").limit(25).get()
  );

  // Immutable ledger: update must fail
  await assertFails(
    historyRef.doc("match_01").update({ winnerLabel: "Tampered" })
  );

  // Invalid totalRounds must fail
  await assertFails(
    historyRef.doc("match_02").set({
      userId: ALICE_UID,
      gameKey: "snake",
      playerCount: 1,
      tournamentMatch: false,
      totalRounds: 7,
      winnerLabel: "Alice",
      topScore: 10,
      aiDifficulty: "easy",
      createdAt: pastDate(1000),
    })
  );

  // Owner can delete own match history entry
  await assertSucceeds(historyRef.doc("match_01").delete());
});
