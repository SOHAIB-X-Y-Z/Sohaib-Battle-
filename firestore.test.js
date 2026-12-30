const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_sohaib";
const ADMIN_EMAIL = "sohaib587453@gmail.com";
const SECOND_ADMIN_UID = "admin_imran";
const SECOND_ADMIN_EMAIL = "imransaim609@gmail.com";
const OLD_EMAIL = "sohaib587453@cash.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(msAgo = 5000) {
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function adminCtx() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function secondAdminCtx() {
  return testEnv.authenticatedContext(SECOND_ADMIN_UID, {
    email: SECOND_ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminCtx() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

test("Unauthenticated users are denied everywhere", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauth.collection("tournaments").where("status", "in", ["UPCOMING", "LIVE", "COMPLETED", "CANCELLED"]).get()
  );
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("registrations").where("userId", "==", ALICE_UID).get());
  await assertFails(unauth.collection("walletTransactions").where("userId", "==", ALICE_UID).get());
});

test("User profile lifecycle: zero initial balance, PII isolation, and no self-crediting", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const now = pastTime();

  // Valid create with zero balance and stats
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Gamer",
      email: "alice@example.com",
      ffIgn: "AliceFF",
      ffUid: "123456789",
      pkrBalance: 0,
      matchesPlayed: 0,
      totalKills: 0,
      totalWonPkr: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-crediting PKR on create
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      pkrBalance: 5000,
      matchesPlayed: 0,
      totalKills: 0,
      totalWonPkr: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read Alice's profile (PII)
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(alice.collection("users").get());

  // Alice can update her own FF IGN/UID without touching balance
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      ffIgn: "AlicePro",
      ffUid: "987654321",
      updatedAt: pastTime(1000),
    })
  );

  // Alice cannot inflate her own pkrBalance directly
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      pkrBalance: 99999,
      updatedAt: pastTime(1000),
    })
  );

  // Shadow update with unexpected field rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      ffIgn: "Hacker",
      isAdmin: true,
      updatedAt: pastTime(1000),
    })
  );
});

test("Admin email allowlist permits only verified imransaim609@gmail.com and sohaib587453@gmail.com", async () => {
  const spoof = spoofedAdminCtx().firestore();
  const oldAdmin = testEnv.authenticatedContext("old_uid", {
    email: OLD_EMAIL,
    email_verified: true,
  }).firestore();
  const secondAdmin = secondAdminCtx().firestore();
  const now = pastTime();
  const payload = (creator) => ({
    title: "Admin Check Cup",
    mode: "SOLO",
    mapName: "Bermuda",
    entryFeePkr: 100,
    prizePoolPkr: 2000,
    perKillPkr: 20,
    maxSlots: 48,
    filledSlots: 0,
    status: "UPCOMING",
    scheduledAtText: "Tonight 9 PM PKT",
    roomReady: false,
    createdBy: creator,
    createdAt: now,
    updatedAt: now,
  });

  await assertFails(spoof.collection("tournaments").doc("tourn_spoof").set(payload("spoof_uid")));
  await assertFails(oldAdmin.collection("tournaments").doc("tourn_old").set(payload("old_uid")));
  await assertSucceeds(secondAdmin.collection("tournaments").doc("tourn_imran").set(payload(SECOND_ADMIN_UID)));
  const mainAdmin = adminCtx().firestore();
  await assertSucceeds(mainAdmin.collection("tournaments").doc("tourn_sohaib").set(payload(ADMIN_UID)));
});

test("Tournament CRUD, filtered list query, and protected roomCredentials", async () => {
  const admin = adminCtx().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastTime();

  // Admin creates tournament
  await assertSucceeds(
    admin.collection("tournaments").doc("tourn_bermuda").set({
      title: "Bermuda Night Cup",
      mode: "SOLO",
      mapName: "Bermuda",
      entryFeePkr: 100,
      prizePoolPkr: 4000,
      perKillPkr: 40,
      maxSlots: 48,
      filledSlots: 0,
      status: "UPCOMING",
      scheduledAtText: "Tonight 9:00 PM PKT",
      rulesNote: "No emulators. No teaming.",
      roomReady: false,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin publishes protected room credentials
  await assertSucceeds(
    admin.collection("tournaments").doc("tourn_bermuda")
      .collection("roomCredentials").doc("info").set({
        roomId: "99442211",
        roomPassword: "SB99",
        serverRegion: "Pakistan",
        note: "Join 10 min early",
        updatedAt: now,
      })
  );

  // Non-admin cannot create tournament
  await assertFails(
    alice.collection("tournaments").doc("tourn_fake").set({
      title: "Fake Cup",
      mode: "SOLO",
      mapName: "Bermuda",
      entryFeePkr: 0,
      prizePoolPkr: 100,
      perKillPkr: 0,
      maxSlots: 12,
      filledSlots: 0,
      status: "UPCOMING",
      scheduledAtText: "Now",
      roomReady: false,
      createdBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Aligned client query succeeds; unfiltered query fails
  await assertSucceeds(
    alice.collection("tournaments").where("status", "in", ["UPCOMING", "LIVE", "COMPLETED", "CANCELLED"]).get()
  );
  await assertFails(alice.collection("tournaments").get());

  // Unregistered player CANNOT read roomCredentials
  await assertFails(
    alice.collection("tournaments").doc("tourn_bermuda")
      .collection("roomCredentials").doc("info").get()
  );

  // Admin CAN read roomCredentials
  await assertSucceeds(
    admin.collection("tournaments").doc("tourn_bermuda")
      .collection("roomCredentials").doc("info").get()
  );
});

test("Atomic join tournament batch verifies PKR deduction, slot increment, registration, ledger, and unlocks roomCredentials", async () => {
  const now = pastTime(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      ffIgn: "AliceOP",
      ffUid: "11223344",
      pkrBalance: 500,
      matchesPlayed: 0,
      totalKills: 0,
      totalWonPkr: 0,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("tournaments").doc("tourn_1").set({
      title: "Squad Clash PKR",
      mode: "SQUAD",
      mapName: "Bermuda",
      entryFeePkr: 200,
      prizePoolPkr: 5000,
      perKillPkr: 50,
      maxSlots: 12,
      filledSlots: 0,
      status: "UPCOMING",
      scheduledAtText: "10:00 PM PKT",
      roomReady: true,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("tournaments").doc("tourn_1")
      .collection("roomCredentials").doc("info").set({
        roomId: "778899",
        roomPassword: "FIRE",
        serverRegion: "Pakistan",
        updatedAt: now,
      });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const updateTs = pastTime(1000);

  // Standalone registration without updating user/tournament MUST fail
  await assertFails(
    alice.collection("registrations").doc(`tourn_1_${ALICE_UID}`).set({
      userId: ALICE_UID,
      tournamentId: "tourn_1",
      tournamentTitle: "Squad Clash PKR",
      mode: "SQUAD",
      mapName: "Bermuda",
      entryFeePkr: 200,
      slotNumber: 1,
      ffIgn: "AliceOP",
      ffUid: "11223344",
      status: "REGISTERED",
      kills: 0,
      prizeWonPkr: 0,
      createdAt: updateTs,
      updatedAt: updateTs,
    })
  );

  // Atomic 4-write batch succeeds
  const batch = alice.batch();
  batch.update(alice.collection("users").doc(ALICE_UID), {
    pkrBalance: 300,
    matchesPlayed: 1,
    lastJoinTournamentId: "tourn_1",
    updatedAt: updateTs,
  });
  batch.update(alice.collection("tournaments").doc("tourn_1"), {
    filledSlots: 1,
    updatedAt: updateTs,
  });
  batch.set(alice.collection("registrations").doc(`tourn_1_${ALICE_UID}`), {
    userId: ALICE_UID,
    tournamentId: "tourn_1",
    tournamentTitle: "Squad Clash PKR",
    mode: "SQUAD",
    mapName: "Bermuda",
    entryFeePkr: 200,
    slotNumber: 1,
    ffIgn: "AliceOP",
    ffUid: "11223344",
    status: "REGISTERED",
    kills: 0,
    prizeWonPkr: 0,
    createdAt: updateTs,
    updatedAt: updateTs,
  });
  batch.set(alice.collection("walletTransactions").doc("tx_entry_1"), {
    userId: ALICE_UID,
    type: "ENTRY_FEE",
    amountPkr: 200,
    method: "WALLET",
    tournamentId: "tourn_1",
    note: "Joined Squad Clash PKR",
    status: "COMPLETED",
    createdAt: updateTs,
    updatedAt: updateTs,
  });
  await assertSucceeds(batch.commit());

  // Now Alice IS registered and CAN read roomCredentials!
  await assertSucceeds(
    alice.collection("tournaments").doc("tourn_1")
      .collection("roomCredentials").doc("info").get()
  );

  // Bob STILL cannot read Alice's registration or walletTransactions
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bob.collection("registrations").doc(`tourn_1_${ALICE_UID}`).get());
  await assertFails(bob.collection("walletTransactions").doc("tx_entry_1").get());
  await assertFails(
    bob.collection("registrations").where("userId", "==", ALICE_UID).get()
  );
});

test("Deposit & Withdraw requests require PENDING status for players and only admin can approve", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const admin = adminCtx().firestore();
  const now = pastTime();

  // Player cannot create pre-completed deposit
  await assertFails(
    alice.collection("walletTransactions").doc("tx_dep_cheat").set({
      userId: ALICE_UID,
      type: "DEPOSIT",
      amountPkr: 1000,
      method: "JAZZCASH",
      referenceId: "JC123456",
      status: "COMPLETED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Player creates valid PENDING deposit request
  await assertSucceeds(
    alice.collection("walletTransactions").doc("tx_dep_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      type: "DEPOSIT",
      amountPkr: 1000,
      method: "EASYPAISA",
      accountNumber: "03001234567",
      referenceId: "EP998877",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Player cannot approve own deposit
  await assertFails(
    alice.collection("walletTransactions").doc("tx_dep_1").update({
      status: "COMPLETED",
      updatedAt: pastTime(500),
    })
  );

  // Admin approves deposit
  await assertSucceeds(
    admin.collection("walletTransactions").doc("tx_dep_1").update({
      status: "COMPLETED",
      note: "Verified EasyPaisa",
      updatedAt: pastTime(500),
    })
  );

  // No one can delete financial ledger entries
  await assertFails(admin.collection("walletTransactions").doc("tx_dep_1").delete());
});

test("Leaderboard public read and owner/admin write protections", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const admin = adminCtx().firestore();
  const now = pastTime();

  // Owner can create zero-stat entry
  await assertSucceeds(
    alice.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice OP",
      totalWonPkr: 0,
      totalKills: 0,
      matchesPlayed: 0,
      updatedAt: now,
    })
  );

  // Owner cannot inflate totalWonPkr
  await assertFails(
    alice.collection("leaderboard").doc(ALICE_UID).update({
      totalWonPkr: 9999,
      updatedAt: pastTime(500),
    })
  );

  // Owner can update displayName & matchesPlayed
  await assertSucceeds(
    alice.collection("leaderboard").doc(ALICE_UID).update({
      displayName: "Alice Pro",
      matchesPlayed: 1,
      updatedAt: pastTime(500),
    })
  );

  // Signed-in Bob can list leaderboard with aligned query
  await assertSucceeds(
    bob.collection("leaderboard").where("totalWonPkr", ">=", 0).get()
  );

  // Admin can award prize winnings and kills
  await assertSucceeds(
    admin.collection("leaderboard").doc(ALICE_UID).update({
      totalWonPkr: 1500,
      totalKills: 8,
      updatedAt: pastTime(200),
    })
  );
});

test("Notifications are readable by signed-in users and writable only by admin", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const admin = adminCtx().firestore();
  const now = pastTime();

  await assertFails(
    alice.collection("notifications").doc("n_bad").set({
      title: "Fake Alert",
      body: "Should fail",
      category: "ADMIN",
      createdBy: ALICE_UID,
      createdAt: now,
    })
  );

  await assertSucceeds(
    admin.collection("notifications").doc("n_1").set({
      title: "New Lone Wolf Cup",
      body: "Prize pool Rs. 500 live now!",
      category: "MATCH",
      createdBy: ADMIN_UID,
      createdAt: now,
    })
  );

  await assertSucceeds(
    alice.collection("notifications").where("category", "in", ["MATCH", "WALLET", "ADMIN"]).get()
  );
});

test("Redeem codes support atomic single-use credit and block replay", async () => {
  const admin = adminCtx().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastTime(10000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      pkrBalance: 50,
      winningPkrBalance: 0,
      totalWithdrawnPkr: 0,
      matchesPlayed: 0,
      totalKills: 0,
      totalWonPkr: 0,
      createdAt: now,
      updatedAt: now,
    });
  });

  await assertSucceeds(
    admin.collection("redeemCodes").doc("SOHAIB500").set({
      code: "SOHAIB500",
      amountPkr: 500,
      redeemed: false,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Players cannot list all redeem codes
  await assertFails(alice.collection("redeemCodes").get());

  // Atomic redeem succeeds
  const ts = pastTime(1000);
  const batch = alice.batch();
  batch.update(alice.collection("redeemCodes").doc("SOHAIB500"), {
    redeemed: true,
    redeemedBy: ALICE_UID,
    updatedAt: ts,
  });
  batch.update(alice.collection("users").doc(ALICE_UID), {
    pkrBalance: 550,
    lastRedeemCode: "SOHAIB500",
    updatedAt: ts,
  });
  batch.set(alice.collection("walletTransactions").doc("tx_redeem_1"), {
    userId: ALICE_UID,
    type: "REDEEM",
    amountPkr: 500,
    method: "REDEEM",
    referenceId: "SOHAIB500",
    note: "Redeemed SOHAIB500",
    status: "COMPLETED",
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(batch.commit());

  // Second redeem attempt MUST fail
  const replay = alice.batch();
  replay.update(alice.collection("redeemCodes").doc("SOHAIB500"), {
    redeemed: true,
    redeemedBy: ALICE_UID,
    updatedAt: pastTime(200),
  });
  replay.update(alice.collection("users").doc(ALICE_UID), {
    pkrBalance: 1050,
    lastRedeemCode: "SOHAIB500",
    updatedAt: pastTime(200),
  });
  await assertFails(replay.commit());
});

test("Convert winnings, rejected SHARE request, and LONE_WOLF tournament category", async () => {
  const admin = adminCtx().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastTime(10000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      pkrBalance: 300,
      winningPkrBalance: 200,
      totalWithdrawnPkr: 0,
      matchesPlayed: 1,
      totalKills: 4,
      totalWonPkr: 200,
      createdAt: now,
      updatedAt: now,
    });
  });

  const ts = pastTime(1000);
  const conv = alice.batch();
  conv.update(alice.collection("users").doc(ALICE_UID), {
    winningPkrBalance: 100,
    updatedAt: ts,
  });
  conv.set(alice.collection("walletTransactions").doc("tx_conv_1"), {
    userId: ALICE_UID,
    type: "CONVERT",
    amountPkr: 100,
    method: "WALLET",
    status: "COMPLETED",
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(conv.commit());

  // SHARE option has been removed and must be denied by rules
  await assertFails(
    alice.collection("walletTransactions").doc("tx_share_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      type: "SHARE",
      amountPkr: 50,
      method: "WALLET",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    admin.collection("tournaments").doc("tourn_lw").set({
      title: "Lone Wolf 1v1 Headshot",
      mode: "LONE_WOLF",
      category: "LONE_WOLF",
      mapName: "Bermuda",
      entryFeePkr: 80,
      prizePoolPkr: 140,
      perKillPkr: 0,
      maxSlots: 2,
      filledSlots: 0,
      status: "UPCOMING",
      scheduledAtText: "Tonight 11 PM PKT",
      roomReady: false,
      createdBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Direct admin support chats: auto-create box, private isolation, messages/media/chunks, and admin Read Successfully flow", async () => {
  const admin = adminCtx().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const ts = pastTime(2000);

  // Alice auto-creates her support chat box on account creation (marked unread for admin)
  await assertSucceeds(
    alice.collection("supportChats").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Gamer",
      email: "alice@example.com",
      lastMessageText: "New player joined — ready to chat",
      lastMessageType: "TEXT",
      lastSenderRole: "SYSTEM",
      unreadByAdmin: true,
      unreadCountAdmin: 1,
      unreadByUser: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read or list Alice's chat box
  await assertFails(bob.collection("supportChats").doc(ALICE_UID).get());
  await assertFails(bob.collection("supportChats").get());

  // Alice sends a photo message
  await assertSucceeds(
    alice.collection("supportChats").doc(ALICE_UID).collection("messages").doc("msg_1").set({
      chatUserId: ALICE_UID,
      senderId: ALICE_UID,
      senderRole: "USER",
      senderName: "Alice Gamer",
      type: "PHOTO",
      text: "Payment screenshot",
      fileName: "proof.jpg",
      mimeType: "image/jpeg",
      fileSizeBytes: 1200,
      mediaData: "aGVsbG8=",
      createdAt: pastTime(1500),
    })
  );

  // Alice uploads a video chunk
  await assertSucceeds(
    alice.collection("supportChats").doc(ALICE_UID)
      .collection("messages").doc("msg_vid")
      .collection("chunks").doc("0").set({
        chatUserId: ALICE_UID,
        chunkIndex: 0,
        data: "dmlkZW9jaHVuaw==",
      })
  );

  // Alice cannot spoof senderRole as ADMIN
  await assertFails(
    alice.collection("supportChats").doc(ALICE_UID).collection("messages").doc("msg_spoof").set({
      chatUserId: ALICE_UID,
      senderId: ALICE_UID,
      senderRole: "ADMIN",
      senderName: "Fake Admin",
      type: "TEXT",
      text: "Free coins",
      createdAt: pastTime(1200),
    })
  );

  // Alice cannot mark her own chat as read by admin
  await assertFails(
    alice.collection("supportChats").doc(ALICE_UID).update({
      unreadByAdmin: false,
      unreadCountAdmin: 0,
      updatedAt: pastTime(1000),
    })
  );

  // Admin can list all chats and read Alice's messages + chunks
  await assertSucceeds(admin.collection("supportChats").get());
  await assertSucceeds(admin.collection("supportChats").doc(ALICE_UID).collection("messages").get());
  await assertSucceeds(
    admin.collection("supportChats").doc(ALICE_UID)
      .collection("messages").doc("msg_vid")
      .collection("chunks").get()
  );

  // Admin sends reply and confirms Read Successfully (moves chat from Unread -> All)
  await assertSucceeds(
    admin.collection("supportChats").doc(ALICE_UID).collection("messages").doc("msg_reply").set({
      chatUserId: ALICE_UID,
      senderId: ADMIN_UID,
      senderRole: "ADMIN",
      senderName: "Sohaib Admin",
      type: "FILE",
      text: "Here are the rules",
      fileName: "rules.txt",
      mimeType: "text/plain",
      fileSizeBytes: 256,
      mediaData: "cnVsZXM=",
      createdAt: pastTime(800),
    })
  );

  await assertSucceeds(
    admin.collection("supportChats").doc(ALICE_UID).update({
      unreadByAdmin: false,
      unreadCountAdmin: 0,
      unreadByUser: true,
      lastMessageText: "Here are the rules",
      lastMessageType: "FILE",
      lastSenderRole: "ADMIN",
      updatedAt: pastTime(500),
    })
  );

  // Bob cannot read Alice's messages
  await assertFails(
    bob.collection("supportChats").doc(ALICE_UID).collection("messages").get()
  );
});

test("Admin registrationOpen toggle blocks joins when false and participants subcollection stays non-PII", async () => {
  const admin = adminCtx().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastTime(10000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      pkrBalance: 500,
      matchesPlayed: 0,
      totalKills: 0,
      totalWonPkr: 0,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("tournaments").doc("tourn_reg").set({
      title: "Per Kill Showdown",
      mode: "SOLO",
      category: "PER_KILL",
      mapName: "Bermuda",
      entryFeePkr: 100,
      prizePoolPkr: 2000,
      perKillPkr: 40,
      maxSlots: 24,
      filledSlots: 0,
      status: "UPCOMING",
      scheduledAtText: "Tonight 9 PM PKT",
      roomReady: false,
      registrationOpen: true,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Non-admin cannot toggle registrationOpen
  await assertFails(
    alice.collection("tournaments").doc("tourn_reg").update({
      registrationOpen: false,
      updatedAt: pastTime(2000),
    })
  );

  // Admin closes registration
  await assertSucceeds(
    admin.collection("tournaments").doc("tourn_reg").update({
      registrationOpen: false,
      updatedAt: pastTime(2000),
    })
  );

  // Alice cannot join while registrationOpen == false
  const closedTs = pastTime(1500);
  const blocked = alice.batch();
  blocked.update(alice.collection("users").doc(ALICE_UID), {
    pkrBalance: 400,
    matchesPlayed: 1,
    lastJoinTournamentId: "tourn_reg",
    updatedAt: closedTs,
  });
  blocked.update(alice.collection("tournaments").doc("tourn_reg"), {
    filledSlots: 1,
    updatedAt: closedTs,
  });
  blocked.set(alice.collection("registrations").doc(`tourn_reg_${ALICE_UID}`), {
    userId: ALICE_UID,
    tournamentId: "tourn_reg",
    tournamentTitle: "Per Kill Showdown",
    mode: "SOLO",
    mapName: "Bermuda",
    entryFeePkr: 100,
    slotNumber: 1,
    ffIgn: "AliceOP",
    ffUid: "11223344",
    status: "REGISTERED",
    kills: 0,
    prizeWonPkr: 0,
    createdAt: closedTs,
    updatedAt: closedTs,
  });
  await assertFails(blocked.commit());

  // Admin re-opens registration
  await assertSucceeds(
    admin.collection("tournaments").doc("tourn_reg").update({
      registrationOpen: true,
      updatedAt: pastTime(1200),
    })
  );

  // Atomic join with non-PII participants doc succeeds
  const openTs = pastTime(800);
  const join = alice.batch();
  join.update(alice.collection("users").doc(ALICE_UID), {
    pkrBalance: 400,
    matchesPlayed: 1,
    lastJoinTournamentId: "tourn_reg",
    updatedAt: openTs,
  });
  join.update(alice.collection("tournaments").doc("tourn_reg"), {
    filledSlots: 1,
    updatedAt: openTs,
  });
  join.set(alice.collection("registrations").doc(`tourn_reg_${ALICE_UID}`), {
    userId: ALICE_UID,
    tournamentId: "tourn_reg",
    tournamentTitle: "Per Kill Showdown",
    mode: "SOLO",
    mapName: "Bermuda",
    entryFeePkr: 100,
    slotNumber: 1,
    ffIgn: "AliceOP",
    ffUid: "11223344",
    status: "REGISTERED",
    kills: 0,
    prizeWonPkr: 0,
    createdAt: openTs,
    updatedAt: openTs,
  });
  join.set(alice.collection("tournaments").doc("tourn_reg").collection("participants").doc(ALICE_UID), {
    userId: ALICE_UID,
    tournamentId: "tourn_reg",
    slotNumber: 1,
    ffIgn: "AliceOP",
    createdAt: openTs,
  });
  join.set(alice.collection("walletTransactions").doc("tx_reg_entry"), {
    userId: ALICE_UID,
    type: "ENTRY_FEE",
    amountPkr: 100,
    method: "WALLET",
    tournamentId: "tourn_reg",
    note: "Joined Per Kill Showdown",
    status: "COMPLETED",
    createdAt: openTs,
    updatedAt: openTs,
  });
  await assertSucceeds(join.commit());

  // Bob (signed in) CAN list participants subcollection; unauth CANNOT
  await assertSucceeds(
    bob.collection("tournaments").doc("tourn_reg").collection("participants").get()
  );
  await assertFails(
    testEnv.unauthenticatedContext().firestore()
      .collection("tournaments").doc("tourn_reg").collection("participants").get()
  );

  // Bob cannot spoof a participant entry under Alice's UID or extra fields
  await assertFails(
    bob.collection("tournaments").doc("tourn_reg").collection("participants").doc(ALICE_UID).set({
      userId: ALICE_UID,
      tournamentId: "tourn_reg",
      slotNumber: 2,
      ffIgn: "Spoofer",
      createdAt: openTs,
    })
  );
});

test("Multi-line prizeBreakdownNote/rulesNote edit and permanent admin-only tournament deletion", async () => {
  const admin = adminCtx().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastTime(5000);

  await assertSucceeds(
    admin.collection("tournaments").doc("tourn_del").set({
      title: "Delete Test Cup",
      mode: "SQUAD",
      category: "SURVIVAL",
      mapName: "Bermuda",
      entryFeePkr: 100,
      prizePoolPkr: 5000,
      perKillPkr: 25,
      maxSlots: 24,
      filledSlots: 0,
      status: "UPCOMING",
      scheduledAtText: "Tonight 9 PM PKT",
      prizeBreakdownNote: "1st Position: Rs. 2,500\n2nd Position: Rs. 1,500\n3rd Position: Rs. 1,000",
      rulesNote: "Mobile only\nNo emulators\nJoin 10 mins early",
      roomReady: false,
      registrationOpen: true,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin can update multi-line fields
  await assertSucceeds(
    admin.collection("tournaments").doc("tourn_del").update({
      prizeBreakdownNote: "1st Position: Rs. 3,000\n2nd Position: Rs. 1,200\nPer Kill: Rs. 30",
      rulesNote: "Mobile only\nNo teaming\nFair play required",
      updatedAt: pastTime(2000),
    })
  );

  // Non-admin cannot delete tournament
  await assertFails(alice.collection("tournaments").doc("tourn_del").delete());

  // Admin can permanently delete tournament
  await assertSucceeds(admin.collection("tournaments").doc("tourn_del").delete());

  // Verify deleted doc no longer exists
  const snap = await admin.collection("tournaments").doc("tourn_del").get();
  if (snap.exists) {
    throw new Error("Expected tournament to be permanently deleted.");
  }
});




