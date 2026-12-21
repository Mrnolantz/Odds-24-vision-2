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

test("Directory, creator add-member with inviteCode, and newsPosts rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  // Directory: owner writes own entry, others list with PUBLIC filter
  await assertSucceeds(
    bobDb.collection("directory").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob Mchambuzi",
      handle: "@bob",
      favoriteTeam: "Arsenal",
      visibility: "PUBLIC",
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("directory").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Spoof",
      handle: "@spoof",
      favoriteTeam: "None",
      visibility: "PUBLIC",
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("directory").where("visibility", "==", "PUBLIC").get());

  // Group with inviteCode + creator adds Bob directly
  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_inv").set(
      sampleGroup(ALICE_UID, { inviteCode: "ODDS-9K2P" })
    )
  );
  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_inv").update({
      memberUids: [ALICE_UID, BOB_UID],
      membersCount: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // News post create, query, like own UID, delete own only
  await assertSucceeds(
    aliceDb.collection("newsPosts").doc("np_1").set({
      userId: ALICE_UID,
      authorName: "Alice",
      title: "Arsenal Washinda Ligi",
      league: "Premier League",
      summary: "Ushindi muhimu ugenini ukiimarisha nafasi yao kileleni.",
      eventType: "Matokeo & Tukio",
      imageBase64: "",
      aiGenerated: true,
      visibility: "PUBLIC",
      likedByUserIds: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("newsPosts").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("newsPosts").get());
  await assertSucceeds(
    bobDb.collection("newsPosts").doc("np_1").update({
      likedByUserIds: [BOB_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("newsPosts").doc("np_1").delete());
  await assertSucceeds(aliceDb.collection("newsPosts").doc("np_1").delete());
});

test("Group voice notes, pinnedNote, and polls rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_rich").set(
      sampleGroup(ALICE_UID, { inviteCode: "ODDS-77AA", pinnedNote: "Wekeni mikeka kabla ya saa 12 jioni!" })
    )
  );

  // Only creator can update pinnedNote
  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_rich").update({
      pinnedNote: "Changamoto ya wikiendi imeanza!",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("groups").doc("grp_rich").update({
      pinnedNote: "Hijack",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Voice note message allowed with audioBase64 & empty text
  await assertSucceeds(
    bobDb.collection("groups").doc("grp_rich").collection("messages").doc("vm_1").set({
      groupId: "grp_rich",
      userId: BOB_UID,
      authorName: "Bob",
      text: "",
      slipRefId: "",
      slipRefTitle: "",
      messageType: "VOICE",
      audioBase64: "AAAAFGZ0eXBNNEEg",
      audioDurationSec: 5,
      visibility: "PUBLIC",
      createdAt: ts,
    })
  );
  // Voice note without audioBase64 rejected
  await assertFails(
    bobDb.collection("groups").doc("grp_rich").collection("messages").doc("vm_bad").set({
      groupId: "grp_rich",
      userId: BOB_UID,
      authorName: "Bob",
      text: "",
      slipRefId: "",
      slipRefTitle: "",
      messageType: "VOICE",
      audioBase64: "",
      audioDurationSec: 5,
      visibility: "PUBLIC",
      createdAt: ts,
    })
  );

  // Group polls: create, vote own UID only, block spoofing another voter or out-of-range index
  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_rich").collection("polls").doc("poll_1").set({
      groupId: "grp_rich",
      userId: ALICE_UID,
      authorName: "Alice",
      question: "Simba vs Yanga — nani anashinda?",
      options: ["Simba", "Yanga", "Sare"],
      votesByUser: {},
      visibility: "PUBLIC",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("groups").doc("grp_rich").collection("polls").where("visibility", "==", "PUBLIC").get());
  await assertSucceeds(
    bobDb.collection("groups").doc("grp_rich").collection("polls").doc("poll_1").update({
      votesByUser: { [BOB_UID]: 0 },
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Cannot vote with out-of-range index
  await assertFails(
    aliceDb.collection("groups").doc("grp_rich").collection("polls").doc("poll_1").update({
      votesByUser: { [BOB_UID]: 0, [ALICE_UID]: 9 },
      updatedAt: new Date(Date.now() - 400),
    })
  );
  // Cannot spoof someone else's vote
  await assertFails(
    aliceDb.collection("groups").doc("grp_rich").collection("polls").doc("poll_1").update({
      votesByUser: { [BOB_UID]: 2 },
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(bobDb.collection("groups").doc("grp_rich").collection("polls").doc("poll_1").delete());
  await assertSucceeds(aliceDb.collection("groups").doc("grp_rich").collection("polls").doc("poll_1").delete());
});

test("WhatsApp-style group slip pinning, SLIP messages, replies, and reactions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_wa").set(
      sampleGroup(ALICE_UID, { inviteCode: "ODDS-WA24" })
    )
  );
  // Bob joins
  await assertSucceeds(
    bobDb.collection("groups").doc("grp_wa").update({
      memberUids: [ALICE_UID, BOB_UID],
      membersCount: 2,
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Member Bob can pin a mkeka to the group header
  await assertSucceeds(
    bobDb.collection("groups").doc("grp_wa").update({
      pinnedSlipId: "slip_99",
      pinnedSlipTitle: "Mkeka wa Over 2.5",
      pinnedSlipOdds: "9.40",
      pinnedSlipCode: "BP-9900",
      pinnedByName: "Bob",
      pinnedNote: "",
      updatedAt: new Date(Date.now() - 1200),
    })
  );

  // Bob shares a SLIP message with tipTag and reply quote
  await assertSucceeds(
    bobDb.collection("groups").doc("grp_wa").collection("messages").doc("sm_1").set({
      groupId: "grp_wa",
      userId: BOB_UID,
      authorName: "Bob",
      text: "Huu hapa mkeka wa moto leo!",
      slipRefId: "slip_99",
      slipRefTitle: "Mkeka wa Over 2.5",
      messageType: "SLIP",
      tipTag: "Moto",
      replyToMessageId: "sm_0",
      replyToAuthor: "Alice",
      replyToText: "Leta tips za leo",
      reactionsByUser: {},
      visibility: "PUBLIC",
      createdAt: ts,
    })
  );

  // Alice adds her own emoji reaction
  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_wa").collection("messages").doc("sm_1").update({
      reactionsByUser: { [ALICE_UID]: "🔥" },
    })
  );

  // Alice cannot overwrite Bob's reaction
  await assertFails(
    aliceDb.collection("groups").doc("grp_wa").collection("messages").doc("sm_1").update({
      reactionsByUser: { [ALICE_UID]: "🔥", [BOB_UID]: "😂" },
    })
  );

  // Alice cannot mutate message text via update
  await assertFails(
    aliceDb.collection("groups").doc("grp_wa").collection("messages").doc("sm_1").update({
      text: "Edited",
    })
  );

  // Invalid SLIP message without slipRefId rejected
  await assertFails(
    bobDb.collection("groups").doc("grp_wa").collection("messages").doc("sm_bad").set({
      groupId: "grp_wa",
      userId: BOB_UID,
      authorName: "Bob",
      text: "Bad slip",
      slipRefId: "",
      slipRefTitle: "",
      messageType: "SLIP",
      visibility: "PUBLIC",
      createdAt: ts,
    })
  );
});



