const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const CHARLIE_UID = "charlie_uid_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

function makeParticipant(uid, name, genderRole, overrides = {}) {
  const past = new Date(Date.now() - 2000);
  return {
    uid,
    displayName: name,
    genderRole,
    agreedToRules: true,
    agreedAt: past,
    currentPage: 0,
    autoSyncFromPlan: false,
    paused: false,
    accumulatedPausedMillis: 0,
    lastDeltaPages: 0,
    lastUpdateMethod: "MANUAL",
    lastUpdatedAt: past,
    ...overrides,
  };
}

test("Unauthenticated users cannot read, list, create, or update circles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(
    unauthDb.collection("group_circles").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    unauthDb.collection("group_circles").doc("KF84M2P9").set({
      circleName: "Family Khatm",
      inviteCode: "KF84M2P9",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      claims: {},
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Shared circle create, list, join, and claim rules continue working cleanly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("group_circles").doc("KF84M2P9").set({
      circleName: "Family Ramadan Khatm",
      inviteCode: "KF84M2P9",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      claims: {
        "1": { readerName: "Alice", completed: false, claimedByUid: ALICE_UID },
      },
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("group_circles").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("group_circles").get());

  await assertSucceeds(
    bobDb.collection("group_circles").doc("KF84M2P9").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    bobDb.collection("group_circles").doc("KF84M2P9").update({
      "claims.4": { readerName: "Bob", completed: false, claimedByUid: BOB_UID },
      updatedAt: new Date(Date.now() - 300),
    })
  );

  await assertFails(
    charlieDb.collection("group_circles").doc("KF84M2P9").update({
      "claims.5": { readerName: "Charlie", completed: false, claimedByUid: CHARLIE_UID },
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Family 30-Juz Challenge enforces rules agreement, per-phone ownership, sisters-only pause, and deadline lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Alice (Sister) creates Challenge in LOBBY
  await assertSucceeds(
    aliceDb.collection("group_circles").doc("KFCHAL01").set({
      circleName: "Family 30-Juz Race",
      inviteCode: "KFCHAL01",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      claims: {},
      circleType: "CHALLENGE_30_JUZ",
      challengeStatus: "LOBBY",
      challengeDurationDays: 30,
      challengeMushafPages: 604,
      antiCheatMode: "MUSHAF_SPOT_CHECK",
      allowLateJoin: false,
      fairPaceMode: "COMPETE_ON_RANK",
      participants: {
        [ALICE_UID]: makeParticipant(ALICE_UID, "Alice", "SISTER"),
      },
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob can preview the challenge by exact invite code to read the rules
  await assertSucceeds(bobDb.collection("group_circles").doc("KFCHAL01").get());

  // Bob CANNOT join without agreeing to rules
  await assertFails(
    bobDb.collection("group_circles").doc("KFCHAL01").update({
      memberUids: [ALICE_UID, BOB_UID],
      [`participants.${BOB_UID}`]: makeParticipant(BOB_UID, "Bob", "BROTHER", { agreedToRules: false }),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob joins in LOBBY after agreeing to rules
  await assertSucceeds(
    bobDb.collection("group_circles").doc("KFCHAL01").update({
      memberUids: [ALICE_UID, BOB_UID],
      [`participants.${BOB_UID}`]: makeParticipant(BOB_UID, "Bob", "BROTHER"),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Non-owner Bob cannot start the challenge
  await assertFails(
    bobDb.collection("group_circles").doc("KFCHAL01").update({
      challengeStatus: "ACTIVE",
      startedAt: new Date(Date.now() - 500),
      endsAt: new Date(Date.now() + 86400000),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner Alice starts the challenge
  await assertSucceeds(
    aliceDb.collection("group_circles").doc("KFCHAL01").update({
      challengeStatus: "ACTIVE",
      startedAt: new Date(Date.now() - 500),
      endsAt: new Date(Date.now() + 86400000 * 30),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Charlie cannot join once ACTIVE when allowLateJoin == false
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  await assertFails(
    charlieDb.collection("group_circles").doc("KFCHAL01").update({
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      [`participants.${CHARLIE_UID}`]: makeParticipant(CHARLIE_UID, "Charlie", "BROTHER"),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Bob updates his own progress while ACTIVE
  await assertSucceeds(
    bobDb.collection("group_circles").doc("KFCHAL01").update({
      [`participants.${BOB_UID}`]: makeParticipant(BOB_UID, "Bob", "BROTHER", {
        currentPage: 25,
        lastDeltaPages: 25,
        lastUpdateMethod: "MUSHAF_SPOT_CHECK",
      }),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Bob CANNOT edit Alice's participant card
  await assertFails(
    bobDb.collection("group_circles").doc("KFCHAL01").update({
      [`participants.${ALICE_UID}`]: makeParticipant(ALICE_UID, "Alice", "SISTER", { currentPage: 100 }),
      updatedAt: new Date(Date.now() - 150),
    })
  );

  // Brother Bob CANNOT enable Excused Pause
  await assertFails(
    bobDb.collection("group_circles").doc("KFCHAL01").update({
      [`participants.${BOB_UID}`]: makeParticipant(BOB_UID, "Bob", "BROTHER", {
        paused: true,
        pausedAt: new Date(Date.now() - 100),
      }),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Sister Alice CAN enable Excused Pause
  await assertSucceeds(
    aliceDb.collection("group_circles").doc("KFCHAL01").update({
      [`participants.${ALICE_UID}`]: makeParticipant(ALICE_UID, "Alice", "SISTER", {
        paused: true,
        pausedAt: new Date(Date.now() - 100),
      }),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Owner Alice ends challenge early -> progress edits are locked
  await assertSucceeds(
    aliceDb.collection("group_circles").doc("KFCHAL01").update({
      challengeStatus: "ENDED",
      endsAt: new Date(Date.now() - 50),
      updatedAt: new Date(Date.now() - 50),
    })
  );

  // Bob CANNOT edit progress after challenge ends
  await assertFails(
    bobDb.collection("group_circles").doc("KFCHAL01").update({
      [`participants.${BOB_UID}`]: makeParticipant(BOB_UID, "Bob", "BROTHER", {
        currentPage: 50,
        lastDeltaPages: 25,
      }),
      updatedAt: new Date(Date.now() - 10),
    })
  );
});
