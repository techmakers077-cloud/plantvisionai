const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_botanist_123";
const BOB_UID = "bob_intruder_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function validUserProfile(uid, ts = pastDate()) {
  return {
    userId: uid,
    displayName: "Maya Lin",
    email: "maya@example.com",
    xpBalance: 0,
    tokenBalance: 50,
    totalScans: 0,
    totalCareActions: 0,
    totalPhotoCreations: 0,
    mascotMood: "encouraging",
    mascotMessage: "Welcome to your botanical sanctuary!",
    remindersEnabled: true,
    weeklyReviewEnabled: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPlant(uid, ts = pastDate()) {
  return {
    userId: uid,
    name: "Monstera Mae",
    species: "Monstera Deliciosa",
    scientificName: "Monstera deliciosa",
    location: "Living Room Window",
    healthStatus: "healthy",
    wateringIntervalDays: 7,
    fertilizingIntervalDays: 30,
    soilCheckGuidance: "Check the top 2 inches of soil for dryness before watering.",
    notes: "Loves bright indirect light.",
    mainPhotoPath: "",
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

test("Unauthenticated users are denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("plants").get());
});

test("Owner can create, read, and perform action-scoped updates on UserProfile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(15000);
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(validUserProfile(ALICE_UID, created)));
  await assertSucceeds(profileRef.get());

  // Action 1: Preferences update
  await assertSucceeds(
    profileRef.update({
      displayName: "Maya Botanicals",
      remindersEnabled: false,
      updatedAt: pastDate(2000),
    })
  );

  // Action 2: Mascot mood update
  await assertSucceeds(
    profileRef.update({
      mascotMood: "happy",
      mascotMessage: "Your Monstera looks happy today!",
      updatedAt: pastDate(1500),
    })
  );

  // Action 3: Reward & economy delta update
  await assertSucceeds(
    profileRef.update({
      xpBalance: 50,
      tokenBalance: 120,
      totalScans: 1,
      mascotMood: "celebrating",
      mascotMessage: "First scan complete!",
      updatedAt: pastDate(1000),
    })
  );

  // Reject excessive client-side currency inflation (> 500 jump)
  await assertFails(
    profileRef.update({
      tokenBalance: 9999,
      updatedAt: pastDate(500),
    })
  );

  // Reject negative token balance
  await assertFails(
    profileRef.update({
      tokenBalance: -10,
      updatedAt: pastDate(500),
    })
  );

  // Reject ghost field shadow update
  await assertFails(
    profileRef.update({
      displayName: "Maya",
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Reject createdAt mutation
  await assertFails(
    profileRef.update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject future timestamp
  await assertFails(
    profileRef.update({
      mascotMood: "idle",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user access is strictly blocked across profile and subcollections", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID));
    await db.collection("users").doc(ALICE_UID).collection("plants").doc("plant_1").set(validPlant(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("plants").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("plants").doc("plant_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("plants").doc("plant_1").update({
      name: "Hijacked",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("plants").doc("plant_1").delete());
});

test("Owner can CRUD plants, create immutable scans/logs/transactions/achievements, and manage photo memories", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userRef = aliceDb.collection("users").doc(ALICE_UID);
  const ts = pastDate(10000);

  // Plants CRUD
  const plantRef = userRef.collection("plants").doc("plant_1");
  await assertSucceeds(plantRef.set(validPlant(ALICE_UID, ts)));
  await assertSucceeds(userRef.collection("plants").get());
  await assertSucceeds(
    plantRef.update({
      name: "Monstera Mae II",
      notes: "Sprouted a new fenestrated leaf!",
      updatedAt: pastDate(2000),
    })
  );
  // Reject redundant @DocumentId `id` field
  await assertFails(
    userRef.collection("plants").doc("plant_2").set({
      ...validPlant(ALICE_UID, ts),
      id: "plant_2",
    })
  );

  // Plant Scan (immutable)
  const scanRef = userRef.collection("scans").doc("scan_1");
  await assertSucceeds(
    scanRef.set({
      userId: ALICE_UID,
      plantId: "plant_1",
      plantName: "Monstera Mae II",
      identifiedSpecies: "Monstera Deliciosa",
      confidencePercent: 92,
      lowConfidence: false,
      overallStatus: "healthy",
      leafCondition: "Firm glossy leaves with vibrant green color.",
      yellowingObservation: "No visible yellowing detected.",
      visibleDamage: "Minor natural edge tear on one lower leaf.",
      soilAppearance: "Top surface appears slightly dry and crumbly.",
      detectedCategories: ["Healthy leaves", "Dry-looking soil"],
      possibleSymptoms: [],
      suggestedNextSteps: ["Check soil moisture 2 inches deep before watering."],
      cautionNote: "Visual observations only; camera cannot measure soil moisture or pH.",
      topLeafPhotoPath: "/files/top.jpg",
      undersidePhotoPath: "/files/under.jpg",
      soilPhotoPath: "/files/soil.jpg",
      wholePlantPhotoPath: "/files/whole.jpg",
      createdAt: ts,
    })
  );
  await assertFails(scanRef.update({ confidencePercent: 99 }));
  await assertSucceeds(userRef.collection("scans").get());

  // Care Log (immutable)
  const careRef = userRef.collection("care_logs").doc("care_1");
  await assertSucceeds(
    careRef.set({
      userId: ALICE_UID,
      plantId: "plant_1",
      plantName: "Monstera Mae II",
      careType: "water",
      soilObservation: "Top 2 inches felt dry to the touch.",
      notes: "Watered evenly until slight drainage.",
      xpAwarded: 15,
      tokensAwarded: 15,
      createdAt: ts,
    })
  );
  await assertFails(careRef.update({ xpAwarded: 500 }));

  // XP & Token Transactions & Achievements (immutable, non-deletable)
  const xpRef = userRef.collection("xp_transactions").doc("first_plant");
  await assertSucceeds(
    xpRef.set({
      userId: ALICE_UID,
      actionType: "first_plant",
      description: "Registered your first plant in My Garden",
      amount: 30,
      dedupKey: "first_plant",
      createdAt: ts,
    })
  );
  await assertFails(xpRef.delete());

  const tokenRef = userRef.collection("token_transactions").doc("tok_1");
  await assertSucceeds(
    tokenRef.set({
      userId: ALICE_UID,
      direction: "spend",
      reason: "Cinematic Photo Booth: Botanical Editorial",
      amount: 100,
      balanceAfter: 20,
      referenceId: "mem_1",
      createdAt: ts,
    })
  );
  await assertFails(tokenRef.delete());

  const achRef = userRef.collection("achievements").doc("first_leaf");
  await assertSucceeds(
    achRef.set({
      userId: ALICE_UID,
      code: "first_leaf",
      title: "First Sprout",
      description: "Added your first plant to My Garden",
      xpBonus: 20,
      tokenBonus: 25,
      unlockedAt: ts,
    })
  );
  await assertFails(achRef.delete());

  // Photo Memory (caption editable, deletable)
  const memRef = userRef.collection("photo_memories").doc("mem_1");
  await assertSucceeds(
    memRef.set({
      userId: ALICE_UID,
      plantId: "plant_1",
      plantName: "Monstera Mae II",
      caption: "Morning conservatory light",
      styleCode: "botanical_editorial",
      originalPhotoPath: "/files/orig.jpg",
      editedPhotoPath: "/files/edit.jpg",
      photoBoothCreation: true,
      tokenCost: 100,
      dateLabel: "Dec 13, 2026",
      createdAt: ts,
    })
  );
  await assertSucceeds(memRef.update({ caption: "Golden morning light" }));
  await assertFails(memRef.update({ tokenCost: 0 }));
  await assertSucceeds(memRef.delete());
  await assertSucceeds(plantRef.delete());
});
