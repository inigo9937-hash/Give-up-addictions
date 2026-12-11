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
  await assertFails(unauthDb.collection("chats").doc("general").collection("messages").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("crisis_events").where("userId", "==", ALICE_UID).get());
});

test("UserProfile: owner create, partial update, cross-user isolation, and ghost-field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, ts)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ cleanDays: 99, updatedAt: new Date(Date.now() - 1000) }));

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cleanDays: 15,
      currentStreak: 15,
      bestStreak: 15,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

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
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set(validUserProfile(BOB_UID, new Date(Date.now() + 60000)))
  );
});

test("EncryptedBackups & TelemedAppointments: owner isolation and terminal state locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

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
  await assertFails(
    apptRef.update({
      status: "cancelled",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("CommunityPosts & Deduped Support (#14 fix): one support per user via atomic batch", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  const postRef = aliceDb.collection("community_posts").doc("post_1");
  await assertSucceeds(
    postRef.set({
      authorId: ALICE_UID,
      authorAlias: "FenixVerde",
      category: "LOGROS",
      title: "14 días sin tabaco",
      content: "El modo escudo me ayudó hoy.",
      visibility: "public",
      supportCount: 0,
      commentsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Direct naked increment without supports/{uid} doc MUST FAIL (#14 fix)
  await assertFails(
    bobDb.collection("community_posts").doc("post_1").update({
      supportCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Atomic batch creating supports/bob + incrementing supportCount succeeds ONCE
  const batch = bobDb.batch();
  const now = new Date(Date.now() - 1000);
  batch.set(bobDb.collection("community_posts").doc("post_1").collection("supports").doc(BOB_UID), {
    userId: BOB_UID,
    createdAt: now,
  });
  batch.update(bobDb.collection("community_posts").doc("post_1"), {
    supportCount: 1,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Duplicate second support from Bob MUST FAIL
  const dupBatch = bobDb.batch();
  dupBatch.set(bobDb.collection("community_posts").doc("post_1").collection("supports").doc(BOB_UID), {
    userId: BOB_UID,
    createdAt: new Date(Date.now() - 500),
  });
  dupBatch.update(bobDb.collection("community_posts").doc("post_1"), {
    supportCount: 2,
    updatedAt: new Date(Date.now() - 500),
  });
  await assertFails(dupBatch.commit());
});

test("Global Chat: channels, atomic rate-limit, mute enforcement, deduped reaction, and bot transparency", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Channel meta create & poll vote
  const chatRef = aliceDb.collection("chats").doc("tabaco");
  await assertSucceeds(
    chatRef.set({
      channelId: "tabaco",
      weeklyChallengeEs: "Cuenta tu pequeño éxito de esta semana sin fumar.",
      weeklyChallengeEn: "Share your small smoke-free win this week.",
      welcomeRuleEs: "Bot Moderador automático. No sustituye consejo médico ni emergencias (112/024).",
      welcomeRuleEn: "Automated Moderator Bot. Not medical advice or emergency care.",
      pollQuestionEs: "¿Hoy te sentiste acompañado en la tribu?",
      pollQuestionEn: "Did you feel supported by the tribe today?",
      pollHappyCount: 0,
      pollNeutralCount: 0,
      pollLowCount: 0,
      visibility: "public",
      updatedAt: ts,
    })
  );

  // Poll vote requires atomic batch + vote doc
  const pollBatch = bobDb.batch();
  pollBatch.set(bobDb.collection("chats").doc("tabaco").collection("poll_votes").doc(BOB_UID), {
    userId: BOB_UID,
    choice: "happy",
    createdAt: new Date(Date.now() - 1000),
  });
  pollBatch.update(bobDb.collection("chats").doc("tabaco"), {
    pollHappyCount: 1,
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(pollBatch.commit());

  // Direct human message WITHOUT chat_ratios update MUST FAIL
  const msg1Ref = aliceDb.collection("chats").doc("tabaco").collection("messages").doc("msg_1");
  await assertFails(
    msg1Ref.set({
      channelId: "tabaco",
      authorId: ALICE_UID,
      authorAlias: "FenixVerde",
      senderRole: "user",
      botMessage: false,
      content: "Hola a todos",
      relapseSensitive: false,
      crisisFlag: false,
      moderationStatus: "OK",
      supportCount: 0,
      visibility: "public",
      expiresAtMillis: Date.now() + 86400000 * 30,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Human message WITH atomic chat_ratios/{uid} create succeeds
  const sendBatch = aliceDb.batch();
  sendBatch.set(aliceDb.collection("chat_ratios").doc(ALICE_UID), {
    userId: ALICE_UID,
    dayBucket: "2026-12-11",
    messagesTodayCount: 1,
    mutedUntilMillis: 0,
    lastSentAt: ts,
    updatedAt: ts,
  });
  sendBatch.set(msg1Ref, {
    channelId: "tabaco",
    authorId: ALICE_UID,
    authorAlias: "FenixVerde",
    senderRole: "user",
    botMessage: false,
    content: "Hoy superé el café de la tarde sin fumar",
    relapseSensitive: false,
    crisisFlag: false,
    moderationStatus: "OK",
    supportCount: 0,
    visibility: "public",
    expiresAtMillis: Date.now() + 86400000 * 30,
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(sendBatch.commit());

  // Filtered chat query succeeds; unfiltered or invalid channel fails
  await assertSucceeds(
    bobDb.collection("chats").doc("tabaco").collection("messages").where("visibility", "==", "public").get()
  );
  await assertFails(
    bobDb.collection("chats").doc("tabaco").collection("messages").get()
  );
  await assertFails(
    bobDb.collection("chats").doc("hacked_room").collection("messages").where("visibility", "==", "public").get()
  );

  // Bot cannot impersonate a human alias
  await assertFails(
    aliceDb.collection("chats").doc("tabaco").collection("messages").doc("bot_fake").set({
      channelId: "tabaco",
      authorId: ALICE_UID,
      authorAlias: "DraReal",
      senderRole: "bot",
      botMessage: true,
      content: "Fake bot",
      relapseSensitive: false,
      crisisFlag: false,
      moderationStatus: "BOT_INFO",
      supportCount: 0,
      visibility: "public",
      expiresAtMillis: Date.now() + 86400000 * 30,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid labeled Bot message succeeds
  await assertSucceeds(
    aliceDb.collection("chats").doc("tabaco").collection("messages").doc("bot_1").set({
      channelId: "tabaco",
      authorId: ALICE_UID,
      authorAlias: "Bot Moderador",
      senderRole: "bot",
      botMessage: true,
      content: "Gran paso FenixVerde. Este bot no sustituye atención médica.",
      relapseSensitive: false,
      crisisFlag: false,
      moderationStatus: "BOT_INFO",
      supportCount: 0,
      visibility: "public",
      expiresAtMillis: Date.now() + 86400000 * 30,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob can send "Esto me ayudó" once on msg_1
  const reactBatch = bobDb.batch();
  const rTime = new Date(Date.now() - 800);
  reactBatch.set(bobDb.collection("chats").doc("tabaco").collection("messages").doc("msg_1").collection("supports").doc(BOB_UID), {
    userId: BOB_UID,
    createdAt: rTime,
  });
  reactBatch.update(bobDb.collection("chats").doc("tabaco").collection("messages").doc("msg_1"), {
    supportCount: 1,
    updatedAt: rTime,
  });
  await assertSucceeds(reactBatch.commit());

  // Muted user cannot send human message and cannot clear mute prematurely
  const futureMute = Date.now() + 600000;
  await assertSucceeds(
    aliceDb.collection("chat_ratios").doc(ALICE_UID).update({
      mutedUntilMillis: futureMute,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("chat_ratios").doc(ALICE_UID).update({
      mutedUntilMillis: 0,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  const mutedBatch = aliceDb.batch();
  mutedBatch.update(aliceDb.collection("chat_ratios").doc(ALICE_UID), {
    messagesTodayCount: 2,
    lastSentAt: new Date(Date.now() - 300),
    updatedAt: new Date(Date.now() - 300),
  });
  mutedBatch.set(aliceDb.collection("chats").doc("tabaco").collection("messages").doc("msg_muted"), {
    channelId: "tabaco",
    authorId: ALICE_UID,
    authorAlias: "FenixVerde",
    senderRole: "user",
    botMessage: false,
    content: "Should be blocked",
    relapseSensitive: false,
    crisisFlag: false,
    moderationStatus: "OK",
    supportCount: 0,
    visibility: "public",
    expiresAtMillis: Date.now() + 86400000 * 30,
    createdAt: new Date(Date.now() - 300),
    updatedAt: new Date(Date.now() - 300),
  });
  await assertFails(mutedBatch.commit());
});

test("Private Bot DMs, Moderation Queue, and Crisis Events isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 3000);

  // Private Bot DM owner-only
  const dmRef = aliceDb.collection("users").doc(ALICE_UID).collection("bot_dms").doc("dm_1");
  await assertSucceeds(
    dmRef.set({
      userId: ALICE_UID,
      channelId: "general",
      originalExcerpt: "Todo es una mierda",
      classification: "ADVERTENCIA",
      feedbackMessage: "Entiendo tu frustración. En el grupo ayuda expresar qué necesitas ahora.",
      suggestedRewrite: "Estoy pasando un momento difícil y me ayudaría leer estrategias.",
      acknowledged: false,
      createdAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bot_dms").get());

  // Moderation queue owner/reporter scoped
  await assertSucceeds(
    aliceDb.collection("moderation_queue").doc("flag_1").set({
      reporterId: ALICE_UID,
      authorId: BOB_UID,
      channelId: "general",
      messageId: "msg_1",
      reason: "AMBIGUO",
      excerpt: "Mensaje dudoso",
      status: "pending",
      createdAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("moderation_queue").where("reporterId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("moderation_queue").get());

  // Crisis event owner-scoped
  const crisisRef = aliceDb.collection("crisis_events").doc("crisis_1");
  await assertSucceeds(
    crisisRef.set({
      userId: ALICE_UID,
      channelId: "general",
      alias: "FenixVerde",
      severity: "critical",
      botActionTaken: "Mostrados teléfonos 024 / 112 / 900101010 y sugerido Modo Escudo.",
      helplineShown: true,
      shieldSuggested: true,
      status: "open",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("crisis_events").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(
    crisisRef.update({
      status: "resolved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
