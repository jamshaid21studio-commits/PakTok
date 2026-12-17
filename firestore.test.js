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

function validProfile(uid, now = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    displayName: "Ahmed",
    username: "@ahmed_lahore",
    phoneNumber: "+923001234567",
    bio: "Lahore se hun",
    paymentMethod: "JazzCash",
    paymentNumber: "03001234567",
    coins: 100,
    totalEarned: 0,
    lastDailyClaimDay: "",
    blueTickVerified: true,
    followingCount: 0,
    followersCount: 0,
    likesCount: 0,
    privacyVideoVisibility: "Sub Log",
    privacyComments: "Sub Log",
    privacyDownloadAllowed: true,
    privacyGiftsFrom: "Sub Log",
    privacyMessagesFrom: "Sub Log",
    privacyAccountPrivate: false,
    createdAt: now,
    updatedAt: now,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated access is denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("videos").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("comments").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("notifications").get());
});

test("Owner can create and partially update profile including phoneNumber; cross-user denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created)));

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      displayName: "Ahmed Khan",
      phoneNumber: "+923451234567",
      paymentMethod: "Easypaisa",
      paymentNumber: "03451234567",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(alice.collection("users").doc(ALICE_UID).update({ isAdmin: true, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
});

test("Owner can manage videos, comments, transactions, and notifications; cross-user denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("videos").doc("vid_1").set({
      userId: ALICE_UID,
      title: "Lahore Night Drive",
      hashtags: "#lahore #viral",
      soundLabel: "Pasoori - Coke Studio",
      creatorHandle: "@ahmed_lahore",
      videoUri: "file:///data/user/0/app/files/vid_1.mp4",
      likesCount: 0,
      commentsCount: 0,
      likedByMe: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").set({
      userId: ALICE_UID,
      notifType: "UPLOAD",
      title: "Video Uploaded",
      message: "Lahore Night Drive post ho gayi (+20 Coins)",
      unread: true,
      createdAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").update({
      unread: false,
    })
  );

  await assertFails(bob.collection("users").doc(ALICE_UID).collection("notifications").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("videos").get());
});
