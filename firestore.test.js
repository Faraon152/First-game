const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_warden_123";
const BOB_UID = "bob_warden_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, nowMs = Date.now() - 5000) {
  const ts = new Date(nowMs);
  return {
    userId: uid,
    displayName: "Страж Ворон",
    ashShards: 120,
    bestWave: 3,
    bestScore: 4200,
    totalKills: 68,
    totalRuns: 2,
    bladeLevel: 2,
    chronoLevel: 1,
    wardLevel: 1,
    vitalityLevel: 1,
    activeAspect: "REAPER",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validRunPayload(uid, nowMs = Date.now() - 2000) {
  const ts = new Date(nowMs);
  return {
    userId: uid,
    sectorName: "Бастион Пепла",
    aspectUsed: "CHRONO",
    outcome: "VICTORY",
    waveReached: 5,
    score: 8950,
    kills: 94,
    chronoKills: 31,
    sentriesBuilt: 7,
    shardsEarned: 185,
    durationSec: 214,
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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("runs").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("runs")
      .doc("run_1")
      .set(validRunPayload(ALICE_UID))
  );
});

test("Authenticated owner: valid profile create and partial update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(validProfilePayload(ALICE_UID)));

  // Partial update: upgrade bladeLevel & spend ashShards
  await assertSucceeds(
    profileRef.update({
      ashShards: 40,
      bladeLevel: 3,
      activeAspect: "CHRONO",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(profileRef.get());
});

test("Profile security bounds: reject ghost fields, immutable createdAt change, out-of-range stats", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  // Reject @DocumentId `id` leakage
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set({ ...validProfilePayload(ALICE_UID), id: ALICE_UID })
  );

  // Reject invalid aspect
  await assertFails(
    profileRef.set({ ...validProfilePayload(ALICE_UID), activeAspect: "ADMIN_GOD" })
  );

  // Reject future timestamp
  await assertFails(
    profileRef.set({
      ...validProfilePayload(ALICE_UID),
      createdAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(profileRef.set(validProfilePayload(ALICE_UID)));

  // Reject immutable createdAt mutation
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field on update
  await assertFails(
    profileRef.update({
      ashShards: 9999,
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject bladeLevel > 10
  await assertFails(
    profileRef.update({
      bladeLevel: 11,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Bob cannot read or modify Alice's profile or runs", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("runs")
      .doc("run_alice_1")
      .set(validRunPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      ashShards: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("runs").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("runs")
      .doc("run_alice_1")
      .delete()
  );
  // Cannot list root /users collection
  await assertFails(bobDb.collection("users").get());
});

test("Expedition runs subcollection: owner create, list, get, delete succeed; updates rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const runsCol = aliceDb.collection("users").doc(ALICE_UID).collection("runs");

  await assertSucceeds(runsCol.doc("run_01").set(validRunPayload(ALICE_UID)));

  // Matches Kotlin query: .orderBy("createdAt", Query.Direction.DESCENDING)
  await assertSucceeds(runsCol.orderBy("createdAt", "desc").get());
  await assertSucceeds(runsCol.doc("run_01").get());

  // Runs are immutable after recording
  await assertFails(
    runsCol.doc("run_01").update({
      score: 999999,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid outcome
  await assertFails(
    runsCol.doc("run_02").set({
      ...validRunPayload(ALICE_UID),
      outcome: "CHEATED",
    })
  );

  await assertSucceeds(runsCol.doc("run_01").delete());
});
