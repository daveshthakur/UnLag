const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_unlag_001";
const BOB_UID = "bob_unlag_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    uid,
    displayName: "Alice Gamer",
    email: "alice@example.com",
    gpuSeries: "RTX 40 Series",
    gpuModel: "GeForce RTX 4070",
    vramGb: 12,
    cpuTier: "HIGH",
    ramGb: 32,
    resolution: "1440p",
    targetFps: 120,
    presetMode: "BALANCED",
    themeMode: "DARK",
    appLanguage: "ENGLISH",
    calibrationCompleted: true,
    disclaimerDismissed: true,
    shortcutPromptDismissed: false,
    unlockedBadgeIds: ["first_tune", "shared"],
    loadoutsCopiedCount: 3,
    createdAt: now,
    updatedAt: now,
    ...overrides,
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

test("Unauthenticated user cannot read or write profiles or wins", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("wins")
      .get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("wins")
      .doc("win_1")
      .set({
        userId: ALICE_UID,
        gameTitle: "Cyberpunk 2077",
        fpsBefore: 52,
        fpsAfter: 88,
        createdAt: new Date(Date.now() - 2000),
      })
  );
});

test("Owner can create, read, partial-update, and delete own profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set(validProfilePayload(ALICE_UID, { createdAt: created, updatedAt: created }))
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update preserves immutable uid & createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gpuModel: "GeForce RTX 4080 Super",
      vramGb: 16,
      targetFps: 144,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp tampering
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject invalid enum & unexpected extra fields
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      resolution: "8K",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner cannot enumerate /users root collection
  await assertFails(aliceDb.collection("users").get());

  // Owner can delete own profile
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("Owner can list empty wins subcollection, create valid wins, and reject invalid/extra keys", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const winsRef = aliceDb.collection("users").doc(ALICE_UID).collection("wins");

  // Empty list query must succeed (matching Kotlin orderBy createdAt DESC)
  await assertSucceeds(winsRef.orderBy("createdAt", "desc").limit(100).get());

  // Full win record with optional fpsBefore/fpsAfter
  await assertSucceeds(
    winsRef.doc("win_1").set({
      userId: ALICE_UID,
      gameTitle: "Avowed",
      fpsBefore: 48,
      fpsAfter: 74,
      createdAt: new Date(Date.now() - 2000),
    })
  );

  // Win record omitting optional null fields (Kotlin filterValues { it != null })
  await assertSucceeds(
    winsRef.doc("win_2").set({
      userId: ALICE_UID,
      gameTitle: "Black Myth: Wukong",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Reject @DocumentId 'id' stored in payload
  await assertFails(
    winsRef.doc("win_bad_id").set({
      id: "win_bad_id",
      userId: ALICE_UID,
      gameTitle: "Valorant",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Reject out-of-range FPS
  await assertFails(
    winsRef.doc("win_bad_fps").set({
      userId: ALICE_UID,
      gameTitle: "Valorant",
      fpsBefore: 0,
      fpsAfter: 1500,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(winsRef.doc("win_1").delete());
});

test("Cross-user isolation: Alice cannot read, list, update, or delete Bob's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID));
    await adminDb
      .collection("users")
      .doc(BOB_UID)
      .collection("wins")
      .doc("bob_win_1")
      .set({
        userId: BOB_UID,
        gameTitle: "Counter-Strike 2",
        fpsBefore: 140,
        fpsAfter: 230,
        createdAt: new Date(Date.now() - 5000),
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).delete());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("wins").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("wins")
      .doc("bob_win_1")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("wins")
      .doc("bob_win_1")
      .delete()
  );
});
