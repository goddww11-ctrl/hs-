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

test("Unauthenticated user: cannot read or write profile, decks, or match history", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("decks").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("match_history").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Rogue",
      gold: 100,
      wins: 0,
      losses: 0,
      winStreak: 0,
      selectedHeroId: "WARRIOR",
      selectedDeckId: "starter_warrior",
      unlockedCardIds: ["w_shieldbearer"],
      defeatedBossIds: [],
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("PlayerProfile: owner create, partial update, and security bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Valid create matching PlayerRepository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Герой Таверны",
      gold: 150,
      wins: 0,
      losses: 0,
      winStreak: 0,
      selectedHeroId: "WARRIOR",
      selectedDeckId: "starter_warrior",
      unlockedCardIds: ["w_shieldbearer", "n_squire"],
      defeatedBossIds: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Read own profile succeeds; cross-user read fails; collection list fails
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gold: 200,
      wins: 1,
      winStreak: 1,
      defeatedBossIds: ["boss_1"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid hero enum and shadow field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedHeroId: "PALADIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("CustomDeck: owner CRUD, list query, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Empty subcollection list succeeds for owner, fails for Bob
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("decks").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("decks").get());

  // Create deck (no "id" field inside body)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("decks").doc("deck_1").set({
      userId: ALICE_UID,
      name: "Железный напор",
      heroClass: "WARRIOR",
      cardIds: ["w_shieldbearer", "w_berserker", "n_squire"],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Update deck name & cards
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("decks").doc("deck_1").update({
      name: "Стальной бастион",
      cardIds: ["w_shieldbearer", "w_colossus"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject @DocumentId "id" field poisoning
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("decks").doc("deck_2").set({
      id: "deck_2",
      userId: ALICE_UID,
      name: "Bad Deck",
      heroClass: "MAGE",
      cardIds: ["m_apprentice"],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject cross-user write/delete
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("decks").doc("deck_1").delete()
  );

  // Owner delete succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("decks").doc("deck_1").delete()
  );
});

test("MatchRecord: append-only creation, immutability, and future timestamp rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("match_history").doc("match_1").set({
      userId: ALICE_UID,
      heroClass: "MAGE",
      opponentName: "Барон Бронелом",
      opponentClass: "WARRIOR",
      mode: "CAMPAIGN",
      won: true,
      turns: 9,
      damageDealt: 34,
      goldEarned: 50,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Tampered future timestamp fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("match_history").doc("match_2").set({
      userId: ALICE_UID,
      heroClass: "MAGE",
      opponentName: "Барон Бронелом",
      opponentClass: "WARRIOR",
      mode: "CAMPAIGN",
      won: true,
      turns: 9,
      damageDealt: 34,
      goldEarned: 50,
      createdAt: new Date(Date.now() + 60000),
    })
  );

  // Updates forbidden on match history
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("match_history").doc("match_1").update({
      goldEarned: 999,
    })
  );

  // Cross-user read forbidden
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("match_history").get()
  );
});
