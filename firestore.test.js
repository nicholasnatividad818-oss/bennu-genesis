const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validScenarioPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    name: "Kona Phase-1 Baseline",
    siteName: "Kailua-Kona, Hawaii",
    notes: "High delta-T site with steep shelf.",
    windSpeedMs: 9.5,
    solarIrradianceWm2: 720,
    waveHeightM: 2.1,
    surfaceTempC: 26.5,
    deepTempC: 5.0,
    reservoirHeadM: 300,
    windInstalledMw: 300,
    solarInstalledMw: 200,
    waveInstalledMw: 30,
    otecInstalledMw: 100,
    storageCapacityMwh: 2000,
    gridDemandMw: 180,
    targetDesalMgd: 100,
    targetHydrogenKgDay: 25000,
    cloudResearchEnabled: true,
    totalRenewableMw: 382.5,
    actualDesalMgd: 100,
    actualHydrogenKgDay: 25000,
    estimatedCapexBillions: 4.18,
    lcoeUsdPerMwh: 82.4,
    lcowUsdPerM3: 1.05,
    lcohUsdPerKg: 4.12,
    annualReliabilityPct: 96.4,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot list, get, create, or delete scenarios", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/scenarios`).get());
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/scenarios/sc_1`).get());
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/scenarios/sc_1`).set(validScenarioPayload(ALICE_UID)));
});

test("Owner can create, list, update notes/name, and delete scenario", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docRef = aliceDb.doc(`users/${ALICE_UID}/scenarios/sc_kona_1`);

  await assertSucceeds(docRef.set(validScenarioPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/scenarios`).get());

  await assertSucceeds(docRef.update({
    name: "Kona Phase-1 Revised",
    notes: "Updated after buoyancy check.",
    updatedAt: new Date(Date.now() - 500),
  }));

  await assertSucceeds(docRef.delete());
});

test("Rejects cross-user reads/writes, ghost fields, @DocumentId id field, and immutable createdAt tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/scenarios/sc_1`).set(validScenarioPayload(ALICE_UID))
  );

  // Cross-user access denied
  await assertFails(bobDb.collection(`users/${ALICE_UID}/scenarios`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/scenarios/sc_1`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/scenarios/sc_1`).delete());

  // Extra @DocumentId `id` or ghost field denied
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/scenarios/sc_2`).set(validScenarioPayload(ALICE_UID, { id: "sc_2" }))
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/scenarios/sc_3`).set(validScenarioPayload(ALICE_UID, { isVerified: true }))
  );

  // Immutable createdAt tampering or unallowed field mutation denied
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/scenarios/sc_1`).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/scenarios/sc_1`).update({
      totalRenewableMw: 9999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("anyone can send a valid AI report, and nobody can read reports", async () => {
  const { serverTimestamp } = require("firebase/firestore");
  const report = { reason: "offensive", answer: "text", appVersion: "4.1", createdAt: serverTimestamp() };
  const guest = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(addReport(guest, report));
  await assertSucceeds(addReport(alice, report));
  await assertFails(addReport(guest, { ...report, reason: "spam" }));
  await assertFails(addReport(guest, { ...report, answer: "x".repeat(12001) }));
  await assertFails(addReport(guest, { ...report, extra: true }));
  await assertFails(alice.collection("aiReports").get());
});

function addReport(db, data) {
  return db.collection("aiReports").add(data);
}
