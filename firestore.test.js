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
const ADMIN_UID = "admin_789";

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

test("Unauthenticated users are denied all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(db.collection("leaderboard").where("visibility", "==", "PUBLIC").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("predictions").get());
});

test("User profile isolation and valid partial updates", async () => {
  const now = new Date(Date.now() - 10000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Amina Juma",
      favoriteTeam: "Arsenal",
      favoriteTeams: ["Arsenal", "Simba SC"],
      bio: "Football fan from Dar",
      language: "SW",
      points: 0,
      predictionsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "EN",
      favoriteTeams: ["Arsenal", "Liverpool"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ favoriteTeam: "Chelsea" }));

  // Reject future timestamp & ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User predictions subcollection enforces owner isolation and bounds", async () => {
  const now = new Date(Date.now() - 10000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("predictions").doc("match_1").set({
      userId: ALICE_UID,
      matchId: 1,
      league: "Premier League",
      homeTeam: "Arsenal",
      awayTeam: "Manchester City",
      pick: "HOME",
      predictedHomeScore: 2,
      predictedAwayScore: 1,
      status: "PENDING",
      pointsAwarded: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("predictions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("predictions").get());

  // Valid update while pending
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("predictions").doc("match_1").update({
      pick: "DRAW",
      predictedHomeScore: 2,
      predictedAwayScore: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject self-awarding points
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("predictions").doc("match_1").update({
      pointsAwarded: 10,
      status: "WON",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Community posts enforce visibility filter, like actions, and comments", async () => {
  const now = new Date(Date.now() - 10000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      userId: ALICE_UID,
      authorName: "Amina Juma",
      authorHandle: "@aminajuma",
      authorRole: "USER",
      content: "Arsenal looking sharp today!",
      leagueTag: "Premier League",
      visibility: "PUBLIC",
      likedByUserIds: [],
      commentsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject role escalation on create
  await assertFails(
    bobDb.collection("posts").doc("post_spoof").set({
      userId: BOB_UID,
      authorName: "Bob",
      authorHandle: "@bob",
      authorRole: "ADMIN",
      content: "I am admin",
      leagueTag: "General",
      visibility: "PUBLIC",
      likedByUserIds: [],
      commentsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Aligned filtered query succeeds; unfiltered query fails
  await assertSucceeds(bobDb.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("posts").get());

  // Bob can like post_1
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      likedByUserIds: [BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot delete Alice's post
  await assertFails(bobDb.collection("posts").doc("post_1").delete());

  // Bob can comment and increment commentsCount
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1").set({
      userId: BOB_UID,
      authorName: "Bob",
      content: "Agreed! Big match ahead.",
      visibility: "PUBLIC",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      commentsCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Comment query must filter visibility
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").collection("comments").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(aliceDb.collection("posts").doc("post_1").collection("comments").get());
});

test("Leaderboard enforces visibility query and owner-only writes", async () => {
  const now = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Amina Juma",
      favoriteTeam: "Arsenal",
      points: 15,
      predictionsCount: 3,
      visibility: "PUBLIC",
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("leaderboard").doc(ALICE_UID).update({ points: 999 }));
  await assertSucceeds(bobDb.collection("leaderboard").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("leaderboard").get());
});

test("Verified admin email can delete posts; unverified spoof cannot", async () => {
  const now = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spoofDb = testEnv.authenticatedContext(BOB_UID, { email: "nolanamosi7@gmail.com", email_verified: false }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "nolanamosi7@gmail.com", email_verified: true }).firestore();

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_mod").set({
      userId: ALICE_UID,
      authorName: "Amina",
      authorHandle: "@amina",
      authorRole: "USER",
      content: "Moderation test post",
      leagueTag: "General",
      visibility: "PUBLIC",
      likedByUserIds: [],
      commentsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(spoofDb.collection("posts").doc("post_mod").delete());
  await assertSucceeds(adminDb.collection("posts").doc("post_mod").delete());
});
