const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const ADMIN_EMAIL = "brijlalkushwaha629@gmail.com";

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

function baseUser(uid, username) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    username,
    displayName: "Creator " + username,
    bio: "Chasing prism light",
    privateAccount: false,
    verified: false,
    suspended: false,
    followersCount: 0,
    followingCount: 0,
    postsCount: 0,
    online: true,
    createdAt: now,
    updatedAt: now,
  };
}

function basePost(authorId, username) {
  const now = new Date(Date.now() - 2000);
  return {
    authorId,
    authorUsername: username,
    authorDisplayName: "Creator " + username,
    mediaKind: "POST",
    mediaType: "IMAGE",
    mediaItems: ["asset:img_feed_neon_city"],
    filterName: "Aurora",
    aspectRatio: "4:5",
    caption: "Tokyo skyline at blue hour #neon #tokyo",
    hashtags: ["neon", "tokyo"],
    taggedUsers: [],
    location: "Tokyo, Japan",
    likesCount: 0,
    commentsCount: 0,
    sharesCount: 0,
    visibility: "PUBLIC",
    removed: false,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").where("suspended", "==", false).get());
  await assertFails(unauthDb.collection("posts").where("removed", "==", false).where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(baseUser(ALICE_UID, "alice")));
});

test("User profile create, privilege escalation block, and PII isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(baseUser(ALICE_UID, "alice_luma")));

  // Cannot self-verify or create for another UID
  await assertFails(
    aliceDb.collection("users").doc("spoof_uid").set({ ...baseUser("spoof_uid", "spoof"), verified: true })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({ verified: true, updatedAt: new Date(Date.now() - 500) })
  );

  // Private PII strictly owner-only
  const now = new Date(Date.now() - 1000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("info").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      darkMode: true,
      notifyLikes: true,
      notifyComments: true,
      notifyFollows: true,
      notifyMessages: true,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("info").get()
  );

  // Bob can increment Alice's follower count by +1 when following
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).update({
      followersCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Bob cannot jump follower count by +5
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      followersCount: 6,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Posts & Reels aligned queries, ownership, and interaction rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("posts").doc("post_1").set(basePost(ALICE_UID, "alice_luma")));

  // Reject extra @DocumentId id field inside payload
  await assertFails(
    aliceDb.collection("posts").doc("post_bad").set({ ...basePost(ALICE_UID, "alice_luma"), id: "post_bad" })
  );

  // Aligned public query succeeds; unfiltered query fails
  await assertSucceeds(
    bobDb.collection("posts").where("removed", "==", false).where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(bobDb.collection("posts").get());

  // Bob can like/increment likesCount by +1, cannot edit Alice's caption
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({ likesCount: 1, updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({ caption: "Hacked", updatedAt: new Date(Date.now() - 500) })
  );

  // Author can edit caption
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").update({ caption: "Updated caption", updatedAt: new Date(Date.now() - 400) })
  );
});

test("Direct messages isolate members strictly and support read receipts", async () => {
  const convId = `${ALICE_UID}_${BOB_UID}`;
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext("eve_uid_999").firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).set({
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: { [ALICE_UID]: "alice", [BOB_UID]: "bob" },
      lastMessageText: "Hey!",
      lastMessageSenderId: ALICE_UID,
      lastMessageAt: now,
      unreadCounts: { [ALICE_UID]: 0, [BOB_UID]: 1 },
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").set({
      conversationId: convId,
      memberUids: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      text: "Hey!",
      mediaType: "TEXT",
      readBy: [ALICE_UID],
      createdAt: now,
    })
  );

  // Eve cannot read doc, list unfiltered, or query Alice's messages
  await assertFails(eveDb.collection("conversations").doc(convId).get());
  await assertFails(eveDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").get());
  await assertFails(eveDb.collection("conversations").doc(convId).collection("messages").get());
  await assertFails(
    eveDb.collection("conversations").doc(convId).collection("messages").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Bob can query and mark message read
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).collection("messages").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").update({ readBy: [ALICE_UID, BOB_UID] })
  );
});

test("Reports and Admin moderation enforce verified email admin access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const fakeAdminDb = testEnv.authenticatedContext("fake_admin", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const realAdminDb = testEnv.authenticatedContext("real_admin", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      reporterUsername: "alice",
      targetType: "POST",
      targetId: "post_1",
      targetSummary: "Spam post",
      reason: "Spam",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-admin and unverified-email spoof cannot list reports
  await assertFails(aliceDb.collection("reports").get());
  await assertFails(fakeAdminDb.collection("reports").get());

  // Verified admin can list and resolve reports
  await assertSucceeds(realAdminDb.collection("reports").get());
  await assertSucceeds(
    realAdminDb.collection("reports").doc("rep_1").update({ status: "RESOLVED", updatedAt: new Date(Date.now() - 400) })
  );
});
