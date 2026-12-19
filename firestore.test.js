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

function sampleSlip(uid, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId: uid,
    authorName: "Alice Tipster",
    authorHandle: "@alicetipster",
    groupId: "",
    groupName: "",
    title: "Mkeka wa Jumamosi",
    bookieCode: "BP-78291",
    bookieName: "BetPawa",
    totalOdds: "14.50",
    note: "Over 2.5 zote tatu, uhakika mzuri.",
    picks: ["Arsenal vs Chelsea • GG", "Liverpool vs Everton • 1"],
    status: "PENDING",
    visibility: "PUBLIC",
    likedByUserIds: [],
    commentsCount: 0,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function sampleGroup(uid, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    creatorId: uid,
    name: "Wachambuzi wa EPL",
    description: "Group ya kupost mikeka na kujadili mechi za weekend.",
    category: "Premier League",
    memberUids: [uid],
    membersCount: 1,
    visibility: "PUBLIC",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write slips, groups, or lounge messages", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("slips").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("groups").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("loungeMessages").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("slips").doc("slip_1").set(sampleSlip(ALICE_UID)));
});

test("Slips: create, update status by owner, like & comment by others, block hijacking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("slips").doc("slip_1").set(sampleSlip(ALICE_UID)));

  // Query alignment: filtered succeeds, unfiltered fails
  await assertSucceeds(bobDb.collection("slips").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("slips").get());

  // Author can update status PENDING -> WON
  await assertSucceeds(
    aliceDb.collection("slips").doc("slip_1").update({
      status: "WON",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Non-author cannot edit slip title or status
  await assertFails(
    bobDb.collection("slips").doc("slip_1").update({
      status: "LOST",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Non-author can toggle like
  await assertSucceeds(
    bobDb.collection("slips").doc("slip_1").update({
      likedByUserIds: [BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Comment create & counter increment
  await assertSucceeds(
    bobDb.collection("slips").doc("slip_1").collection("comments").doc("c_1").set({
      userId: BOB_UID,
      authorName: "Bob",
      content: "Mkeka umetulia sana!",
      visibility: "PUBLIC",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("slips").doc("slip_1").update({
      commentsCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot write extra `id` field when @DocumentId is used
  await assertFails(
    aliceDb.collection("slips").doc("slip_extra").set(sampleSlip(ALICE_UID, { id: "slip_extra" }))
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("slips").doc("slip_future").set(
      sampleSlip(ALICE_UID, { createdAt: new Date(Date.now() + 60000), updatedAt: new Date(Date.now() + 60000) })
    )
  );
});

test("Groups: create, join/leave, group messages, and group slips", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("groups").doc("grp_1").set(sampleGroup(ALICE_UID)));

  // Bob joins group
  await assertSucceeds(
    bobDb.collection("groups").doc("grp_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      membersCount: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot kick Alice (must change by 1 and remove own UID)
  await assertFails(
    bobDb.collection("groups").doc("grp_1").update({
      memberUids: [BOB_UID],
      membersCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Post a slip inside the group
  await assertSucceeds(
    bobDb.collection("slips").doc("grp_slip_1").set(
      sampleSlip(BOB_UID, {
        groupId: "grp_1",
        groupName: "Wachambuzi wa EPL",
      })
    )
  );

  // Post a slip referencing nonexistent group must fail
  await assertFails(
    bobDb.collection("slips").doc("grp_slip_bad").set(
      sampleSlip(BOB_UID, {
        groupId: "missing_grp",
        groupName: "Ghost",
      })
    )
  );

  // Group chat message
  await assertSucceeds(
    bobDb.collection("groups").doc("grp_1").collection("messages").doc("msg_1").set({
      groupId: "grp_1",
      userId: BOB_UID,
      authorName: "Bob",
      text: "Nimetuma mkeka mpya hapo, maoni yenu?",
      slipRefId: "grp_slip_1",
      slipRefTitle: "Mkeka wa Jumamosi",
      visibility: "PUBLIC",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_1").collection("messages").where("visibility", "==", "PUBLIC").get()
  );
});

test("Lounge messages: create, list with visibility filter, delete own only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("loungeMessages").doc("lm_1").set({
      userId: ALICE_UID,
      authorName: "Alice",
      text: "Habari za leo wadau wa mikeka!",
      visibility: "PUBLIC",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(bobDb.collection("loungeMessages").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("loungeMessages").get());
  await assertFails(bobDb.collection("loungeMessages").doc("lm_1").delete());
  await assertSucceeds(aliceDb.collection("loungeMessages").doc("lm_1").delete());
});
