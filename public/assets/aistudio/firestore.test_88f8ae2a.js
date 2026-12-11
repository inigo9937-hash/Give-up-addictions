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

function validUserProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "FenixVerde",
    email: "alice@example.com",
    addictionType: "TABACO",
    dailyUnits: 12,
    dailyCostEur: 5.5,
    startDateMillis: Date.now() - 86400000 * 14,
    cleanDays: 14,
    currentStreak: 14,
    bestStreak: 14,
    treeStage: "BROTE",
    unlockedBadges: ["24H", "7D"],
    notificationsEnabled: true,
    reminderHour: 9,
    onboardingCompleted: true,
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, ts)));
  await assertFails(unauthDb.collection("leaderboard").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("community_posts").where("visibility", "==", "public").get());
});

test("UserProfile: owner create, partial update, cross-user isolation, and ghost-field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, ts)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ cleanDays: 99, updatedAt: new Date(Date.now() - 1000) }));

  // Partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cleanDays: 15,
      currentStreak: 15,
      bestStreak: 15,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation and ghost fields
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set(validUserProfile(BOB_UID, new Date(Date.now() + 60000)))
  );
});

test("EncryptedBackups & TelemedAppointments: owner isolation and terminal state locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Encrypted backup create & list
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("backups").doc("bkp_1").set({
      userId: ALICE_UID,
      encryptedPayload: "base64ciphertext==",
      ivBase64: "iv1234==",
      entryCount: 5,
      deviceLabel: "Pixel 9",
      createdAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("backups").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("backups").get());

  // Appointment create, transition to completed, then terminal lock
  const apptRef = aliceDb.collection("users").doc(ALICE_UID).collection("appointments").doc("appt_1");
  await assertSucceeds(
    apptRef.set({
      userId: ALICE_UID,
      specialistName: "Dra. Elena Martín",
      specialty: "Psicología Clínica",
      scheduledAtMillis: Date.now() + 3600000,
      durationMinutes: 30,
      channelName: "reborn-e2ee-101",
      e2eeEnabled: true,
      status: "scheduled",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    apptRef.update({
      status: "completed",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Terminal state lock: cannot update once completed
  await assertFails(
    apptRef.update({
      status: "cancelled",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Leaderboard, CommunityPosts & Comments: query alignment and action-based updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Leaderboard entry
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      alias: "FenixVerde",
      addictionType: "TABACO",
      cleanDays: 14,
      currentStreak: 14,
      treeStage: "BROTE",
      badgesCount: 2,
      visibility: "public",
      updatedAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("leaderboard").where("visibility", "==", "public").get());
  // Unfiltered list must fail
  await assertFails(bobDb.collection("leaderboard").get());

  // Community post create (with zero counts)
  const postRef = aliceDb.collection("community_posts").doc("post_1");
  await assertSucceeds(
    postRef.set({
      authorId: ALICE_UID,
      authorAlias: "FenixVerde",
      category: "LOGROS",
      title: "14 días sin tabaco",
      content: "El modo escudo me ayudó hoy al pasar por mi bar habitual.",
      visibility: "public",
      supportCount: 0,
      commentsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered list succeeds; unfiltered list fails
  await assertSucceeds(bobDb.collection("community_posts").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("community_posts").get());

  // Bob can increment supportCount by 1
  await assertSucceeds(
    bobDb.collection("community_posts").doc("post_1").update({
      supportCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Bob cannot edit Alice's title
  await assertFails(
    bobDb.collection("community_posts").doc("post_1").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob can post a comment and increment commentsCount
  await assertSucceeds(
    bobDb.collection("community_posts").doc("post_1").collection("comments").doc("c_1").set({
      postId: "post_1",
      authorId: BOB_UID,
      authorAlias: "RobleSereno",
      content: "¡Mucho ánimo, sigue así!",
      visibility: "public",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("community_posts").doc("post_1").collection("comments").where("visibility", "==", "public").get()
  );
  // Orphan comment on nonexistent post fails
  await assertFails(
    bobDb.collection("community_posts").doc("nonexistent").collection("comments").doc("c_2").set({
      postId: "nonexistent",
      authorId: BOB_UID,
      authorAlias: "RobleSereno",
      content: "Orphan",
      visibility: "public",
      createdAt: new Date(Date.now() - 1000),
    })
  );
});
