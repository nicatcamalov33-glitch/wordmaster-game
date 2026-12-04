const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const CAROL_UID = "carol_uid_003";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

function validUserProfile(uid, ts = pastDate(5000)) {
  return {
    userId: uid,
    displayName: "WordAce",
    avatarId: "avatar_cyber",
    totalPoints: 0,
    xp: 0,
    level: 1,
    rankRating: 1000,
    gamesPlayed: 0,
    wins: 0,
    losses: 0,
    draws: 0,
    dailyStreak: 0,
    longestStreak: 0,
    bestWordChallenge: 0,
    bestWordDetective: 0,
    bestWordMaster: 0,
    bestSpeedBattle: 0,
    bestDailyChallenge: 0,
    totalWordsFound: 0,
    rareWordsFound: 0,
    bestWord: "",
    words3Count: 0,
    words4Count: 0,
    words5Count: 0,
    words6Count: 0,
    words7PlusCount: 0,
    unlockedAchievements: [],
    unlockedEntitlements: [],
    activeThemeId: "cyber_neon",
    detectiveLevel: 1,
    crosswordSolvedIds: [],
    createdAt: ts,
    updatedAt: ts,
  };
}

function validRoom(code, hostUid, visibility = "PUBLIC", ts = pastDate(5000)) {
  return {
    roomCode: code,
    visibility,
    status: "WAITING",
    hostUid,
    hostName: "Alice",
    hostAvatarId: "avatar_cyber",
    hostScore: 0,
    hostWords: [],
    guestScore: 0,
    guestWords: [],
    memberUids: [hostUid],
    letters: "STARLING",
    durationSec: 60,
    createdAt: ts,
    updatedAt: ts,
  };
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

// 1. Unauthenticated denial across all collections
test("Unauthenticated users are blocked from all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID)));
  await assertFails(db.collection("playerRankings").where("visibility", "==", "PUBLIC").get());
  await assertFails(db.collection("battleRooms").where("visibility", "==", "PUBLIC").where("status", "==", "WAITING").get());
  await assertFails(db.collection("dailyEntries").where("visibility", "==", "PUBLIC").get());
  await assertFails(db.collection("tournaments").where("visibility", "==", "PUBLIC").get());
});

// 2. User profiles & owner isolation + shadow update / ghost field protection
test("Users can create/update own profile; cross-user and ghost fields denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update of mutable fields succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "GrandLex",
      totalPoints: 250,
      xp: 250,
      level: 2,
      unlockedAchievements: ["first_word"],
      updatedAt: pastDate(500),
    })
  );

  // Reject ghost field ("Shadow Update")
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(400),
    })
  );

  // Reject future timestamp tampering
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "FutureGuy",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Reject @DocumentId 'id' leakage on create
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validUserProfile(BOB_UID),
      id: BOB_UID,
    })
  );

  // Cross-user get/update/list denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: pastDate(300) }));
  await assertFails(bobDb.collection("users").get());
});

// 3. Match history subcollection (empty list + create + cross-user denial)
test("User match history subcollection allows owner empty list and create; denies updates and cross-user", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Empty subcollection list must succeed
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("matches").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m_1").set({
      userId: ALICE_UID,
      mode: "SPEED_BATTLE",
      score: 320,
      opponentName: "Practice Bot (Sharp)",
      opponentScore: 245,
      outcome: "WIN",
      botMatch: true,
      wordsFoundCount: 11,
      bestWord: "STARLING",
      durationSec: 60,
      createdAt: pastDate(1000),
    })
  );

  // Immutable once written
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m_1").update({ score: 9999 })
  );

  // Cross-user denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("matches").doc("m_1").get());
});

// 4. Public player rankings split collection
test("Player rankings require visibility filter on list and owner-only writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(3000);

  await assertSucceeds(
    aliceDb.collection("playerRankings").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "WordAce",
      avatarId: "avatar_cyber",
      rankRating: 1120,
      totalPoints: 1450,
      level: 4,
      wins: 6,
      dailyStreak: 3,
      visibility: "PUBLIC",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered query succeeds
  await assertSucceeds(bobDb.collection("playerRankings").where("visibility", "==", "PUBLIC").get());
  // Unfiltered query rejected
  await assertFails(bobDb.collection("playerRankings").get());
  // Cross-user write rejected
  await assertFails(
    bobDb.collection("playerRankings").doc(ALICE_UID).update({ rankRating: 500, updatedAt: pastDate(500) })
  );
});

// 5. Real-time Speed Battle room lifecycle + anti-cheat validation
test("BattleRoom lifecycle: create, join, start, anti-cheat word submit, finish, terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  const code = "K7M9XP";
  await assertSucceeds(aliceDb.collection("battleRooms").doc(code).set(validRoom(code, ALICE_UID, "PUBLIC")));

  // Public matchmaking query succeeds; unfiltered query fails
  await assertSucceeds(
    bobDb.collection("battleRooms").where("visibility", "==", "PUBLIC").where("status", "==", "WAITING").get()
  );
  await assertFails(bobDb.collection("battleRooms").get());

  // Host cannot join own room as guest
  await assertFails(
    aliceDb.collection("battleRooms").doc(code).update({
      guestUid: ALICE_UID,
      guestName: "Alice2",
      guestAvatarId: "avatar_cyber",
      memberUids: [ALICE_UID, ALICE_UID],
      status: "COUNTDOWN",
      startedAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Bob joins room -> COUNTDOWN
  await assertSucceeds(
    bobDb.collection("battleRooms").doc(code).update({
      guestUid: BOB_UID,
      guestName: "Bob",
      guestAvatarId: "avatar_violet",
      memberUids: [ALICE_UID, BOB_UID],
      status: "COUNTDOWN",
      startedAt: pastDate(1800),
      updatedAt: pastDate(1800),
    })
  );

  // Carol cannot hijack occupied room
  await assertFails(
    carolDb.collection("battleRooms").doc(code).update({
      guestUid: CAROL_UID,
      guestName: "Carol",
      guestAvatarId: "avatar_cyber",
      memberUids: [ALICE_UID, CAROL_UID],
      status: "COUNTDOWN",
      startedAt: pastDate(1500),
      updatedAt: pastDate(1500),
    })
  );

  // Host transitions COUNTDOWN -> ACTIVE
  await assertSucceeds(
    aliceDb.collection("battleRooms").doc(code).update({
      status: "ACTIVE",
      startedAt: pastDate(1400),
      updatedAt: pastDate(1400),
    })
  );

  // Alice submits valid word (+100 pts)
  await assertSucceeds(
    aliceDb.collection("battleRooms").doc(code).update({
      hostScore: 100,
      hostWords: ["STARLING"],
      updatedAt: pastDate(1200),
    })
  );

  // Anti-cheat: Alice cannot jump +900 pts in one submission
  await assertFails(
    aliceDb.collection("battleRooms").doc(code).update({
      hostScore: 1000,
      hostWords: ["STARLING", "STAR"],
      updatedAt: pastDate(1100),
    })
  );

  // Anti-cheat: Alice cannot modify Bob's score or rack letters
  await assertFails(
    aliceDb.collection("battleRooms").doc(code).update({
      guestScore: 0,
      letters: "AAAAAAAA",
      updatedAt: pastDate(1000),
    })
  );

  // Bob submits valid word (+35 pts)
  await assertSucceeds(
    bobDb.collection("battleRooms").doc(code).update({
      guestScore: 35,
      guestWords: ["TRAIL"],
      updatedAt: pastDate(900),
    })
  );

  // Finish match
  await assertSucceeds(
    aliceDb.collection("battleRooms").doc(code).update({
      status: "FINISHED",
      winnerUid: ALICE_UID,
      updatedAt: pastDate(600),
    })
  );

  // Terminal state locking: no updates allowed after FINISHED
  await assertFails(
    bobDb.collection("battleRooms").doc(code).update({
      guestScore: 500,
      guestWords: ["TRAIL", "RING"],
      updatedAt: pastDate(200),
    })
  );
});

// 6. Private room visibility
test("Private battle room is hidden from public list query but accessible by exact code while WAITING", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  const code = "PRV82Q";
  await assertSucceeds(aliceDb.collection("battleRooms").doc(code).set(validRoom(code, ALICE_UID, "PRIVATE")));

  // Bob looks up directly by invite code
  await assertSucceeds(bobDb.collection("battleRooms").doc(code).get());
  await assertSucceeds(
    bobDb.collection("battleRooms").doc(code).update({
      guestUid: BOB_UID,
      guestName: "Bob",
      guestAvatarId: "avatar_violet",
      memberUids: [ALICE_UID, BOB_UID],
      status: "COUNTDOWN",
      startedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Once joined (no longer WAITING), Carol cannot read private room
  await assertFails(carolDb.collection("battleRooms").doc(code).get());
});

// 7. Daily challenge leaderboard entries (one per user per UTC day)
test("Daily challenge allows one immutable ranked entry per user per dateKey", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const dateKey = "2026-12-04";
  const docId = `${dateKey}_${ALICE_UID}`;

  await assertSucceeds(
    aliceDb.collection("dailyEntries").doc(docId).set({
      userId: ALICE_UID,
      dateKey,
      displayName: "WordAce",
      avatarId: "avatar_cyber",
      score: 485,
      wordsFound: 14,
      bestWord: "GALAXIES",
      elapsedSec: 78,
      visibility: "PUBLIC",
      createdAt: pastDate(1000),
    })
  );

  // Wrong doc ID rejected (prevents duplicate submissions on same day)
  await assertFails(
    aliceDb.collection("dailyEntries").doc(`${dateKey}_fake`).set({
      userId: ALICE_UID,
      dateKey,
      displayName: "WordAce",
      avatarId: "avatar_cyber",
      score: 999,
      wordsFound: 20,
      bestWord: "GALAXIES",
      elapsedSec: 40,
      visibility: "PUBLIC",
      createdAt: pastDate(900),
    })
  );

  // Cannot mutate after submit
  await assertFails(aliceDb.collection("dailyEntries").doc(docId).update({ score: 9000 }));

  // Filtered leaderboard query succeeds
  await assertSucceeds(
    bobDb.collection("dailyEntries").where("dateKey", "==", dateKey).where("visibility", "==", "PUBLIC").get()
  );
  // Unfiltered query fails
  await assertFails(bobDb.collection("dailyEntries").get());
});

// 8. Custom tournaments & entry subcollection
test("Custom tournaments allow join and member-only score submission", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const code = "TRN404";
  const ts = pastDate(3000);

  await assertSucceeds(
    aliceDb.collection("tournaments").doc(code).set({
      code,
      title: "Friday Lexicon Cup",
      hostUid: ALICE_UID,
      hostName: "Alice",
      letters: "PHANTOMS",
      durationSec: 90,
      visibility: "PUBLIC",
      status: "OPEN",
      memberUids: [ALICE_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Non-member Carol cannot submit entry
  await assertFails(
    carolDb.collection("tournaments").doc(code).collection("entries").doc(CAROL_UID).set({
      tournamentCode: code,
      userId: CAROL_UID,
      displayName: "Carol",
      avatarId: "avatar_cyber",
      score: 210,
      wordsFound: 8,
      bestWord: "PHANTOM",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Bob joins tournament
  await assertSucceeds(
    bobDb.collection("tournaments").doc(code).update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: pastDate(1500),
    })
  );

  // Bob submits score entry
  await assertSucceeds(
    bobDb.collection("tournaments").doc(code).collection("entries").doc(BOB_UID).set({
      tournamentCode: code,
      userId: BOB_UID,
      displayName: "Bob",
      avatarId: "avatar_violet",
      score: 210,
      wordsFound: 8,
      bestWord: "PHANTOM",
      createdAt: pastDate(1200),
      updatedAt: pastDate(1200),
    })
  );

  // Query tournament entries with filter succeeds
  await assertSucceeds(
    aliceDb.collection("tournaments").doc(code).collection("entries").where("tournamentCode", "==", code).get()
  );

  // Host closes tournament -> further joins blocked
  await assertSucceeds(
    aliceDb.collection("tournaments").doc(code).update({
      status: "CLOSED",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    carolDb.collection("tournaments").doc(code).update({
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      updatedAt: pastDate(200),
    })
  );
});
