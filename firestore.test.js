const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_chhaon_123";
const BOB_UID = "bob_chhaon_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validReportPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    reporterName: "Aarav Sharma",
    title: "Central Park Bus Stop Shade Gap",
    description: "Elderly commuters and schoolchildren wait in direct afternoon sun with no canopy.",
    category: "SHADE_GAP",
    locationName: "Central Park East Gate",
    city: "Pune",
    countryCode: "IN",
    latitude: 18.5204,
    longitude: 73.8567,
    exposureLevel: "VULNERABLE_HIGH",
    sunLevel: "MOST_DAY",
    shadeLevel: "NONE",
    priorityScore: 100,
    priorityBand: "HIGH",
    scoringVersion: "IN-v1.0",
    waterAvailable: true,
    status: "SUBMITTED",
    visibility: "PUBLIC",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validTreePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    treeCode: "CH-2026-0001",
    speciesId: "neem",
    commonName: "Neem",
    scientificName: "Azadirachta indica",
    locationName: "Model Colony Corner",
    city: "Pune",
    countryCode: "IN",
    latitude: 18.529,
    longitude: 73.841,
    plantedDate: "2026-07-15",
    heightMeters: 2.4,
    canopyWidthMeters: 1.5,
    healthState: "HEALTHY",
    notes: "Young sapling staked and mulched.",
    visibility: "PUBLIC",
    careLogCount: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validProjectPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    name: "Green Avenue Pune",
    organizingEntity: "Ward 14 Residents Collective",
    city: "Pune",
    countryCode: "IN",
    description: "Native shade canopy planting along sunlit school walking corridors.",
    maintenancePlan: "Weekly watering rotation coordinated by local caretakers.",
    latitude: 18.524,
    longitude: 73.852,
    targetTreeCount: 50,
    verifiedPlantedCount: 0,
    eventDateLabel: "28 Dec 2026",
    status: "ACCEPTING_VOLUNTEERS",
    visibility: "PUBLIC",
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

test("Unauthenticated users are denied all reads and writes", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("reports").where("visibility", "==", "PUBLIC").get());
  await assertFails(db.collection("reports").doc("rep_1").set(validReportPayload(ALICE_UID)));
  await assertFails(db.collection("trees").where("visibility", "==", "PUBLIC").get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
});

test("User profile isolation and strict schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Aarav",
      countryCode: "IN",
      city: "Pune",
      languageCode: "en",
      themeMode: "LIGHT",
      unitSystem: "METRIC",
      interests: ["REPORTING", "TREE_CARE"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user read & write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ city: "Mumbai", updatedAt: new Date(Date.now() - 1000) }));

  // Role escalation ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      city: "Delhi",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Reports: create, status lock, cross-user protection, and query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Client cannot self-verify on create
  await assertFails(
    aliceDb.collection("reports").doc("rep_spoof").set(validReportPayload(ALICE_UID, { status: "VERIFIED" }))
  );

  // Extra @DocumentId `id` field rejected
  await assertFails(
    aliceDb.collection("reports").doc("rep_id").set({
      id: "rep_id",
      ...validReportPayload(ALICE_UID),
    })
  );

  // Valid create
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set(validReportPayload(ALICE_UID))
  );

  // Bob can read PUBLIC report, cannot modify or delete
  await assertSucceeds(bobDb.collection("reports").doc("rep_1").get());
  await assertSucceeds(bobDb.collection("reports").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("reports").doc("rep_1").update({ title: "Hijack", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobDb.collection("reports").doc("rep_1").delete());

  // Unfiltered list query denied
  await assertFails(bobDb.collection("reports").get());

  // Owner cannot self-promote status
  await assertFails(
    aliceDb.collection("reports").doc("rep_1").update({
      status: "VERIFIED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner partial update allowed
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").update({
      title: "Central Park Bus Stop Shade Gap Updated",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Trees and CareLogs: ownership and parent gate enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("trees").doc("tree_1").set(validTreePayload(ALICE_UID))
  );

  // Owner can log care under own tree
  await assertSucceeds(
    aliceDb.collection("trees").doc("tree_1").collection("careLogs").doc("log_1").set({
      ownerId: ALICE_UID,
      treeId: "tree_1",
      actionType: "WATERED",
      healthState: "HEALTHY",
      note: "Watered 10L around mulch ring.",
      visibility: "PUBLIC",
      createdAt: now,
    })
  );

  // Bob cannot log care on Alice's tree
  await assertFails(
    bobDb.collection("trees").doc("tree_1").collection("careLogs").doc("log_bob").set({
      ownerId: BOB_UID,
      treeId: "tree_1",
      actionType: "PRUNED",
      healthState: "CRITICAL",
      note: "Unauthorized edit",
      visibility: "PUBLIC",
      createdAt: now,
    })
  );

  // CareLog updates are forbidden (append-only audit trail)
  await assertFails(
    aliceDb.collection("trees").doc("tree_1").collection("careLogs").doc("log_1").update({ note: "Edited" })
  );

  // Filtered queries work
  await assertSucceeds(aliceDb.collection("trees").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(bobDb.collection("trees").doc("tree_1").collection("careLogs").where("visibility", "==", "PUBLIC").get());
});

test("Projects: verified count locked on create and update", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Fabricated verified count denied on create
  await assertFails(
    aliceDb.collection("projects").doc("proj_bad").set(validProjectPayload(ALICE_UID, { verifiedPlantedCount: 25 }))
  );

  await assertSucceeds(
    aliceDb.collection("projects").doc("proj_1").set(validProjectPayload(ALICE_UID))
  );

  // Fabricated verified count denied on update
  await assertFails(
    aliceDb.collection("projects").doc("proj_1").update({
      verifiedPlantedCount: 10,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Membership under user subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projectMemberships").doc("proj_1").set({
      userId: ALICE_UID,
      projectId: "proj_1",
      projectName: "Green Avenue Pune",
      role: "VOLUNTEER",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projectMemberships").get()
  );
});
