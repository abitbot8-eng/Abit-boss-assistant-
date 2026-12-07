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

test("Unauthenticated access is denied across all user collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("memories").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("emergencyContacts").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("chats").get());
});

test("Owner can create, update, list, and delete Memory Vault items", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const memRef = alice.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1");

  await assertSucceeds(
    memRef.set({
      userId: ALICE_UID,
      title: "Creator",
      content: "LUMI AI was created by AABIT BOSS.",
      category: "Profile",
      pinned: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("memories").get()
  );

  await assertSucceeds(
    memRef.update({
      title: "App Creator",
      pinned: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt tamper and shadow fields
  await assertFails(
    memRef.update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("memories").doc("mem_2").set({
      id: "mem_2",
      userId: ALICE_UID,
      title: "Invalid",
      content: "Should fail because id field is present",
      category: "General",
      pinned: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(memRef.delete());
});

test("Cross-user access to profile, memories, contacts, and chats is denied", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).collection("memories").doc("bob_mem").set({
      userId: BOB_UID,
      title: "Bob Secret",
      content: "Private note",
      category: "Personal",
      pinned: false,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(BOB_UID).collection("emergencyContacts").doc("ec_1").set({
      userId: BOB_UID,
      name: "Papa",
      phoneNumber: "+9779800000000",
      relationship: "Father",
      createdAt: created,
      updatedAt: created,
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(alice.collection("users").doc(BOB_UID).collection("memories").get());
  await assertFails(alice.collection("users").doc(BOB_UID).collection("memories").doc("bob_mem").get());
  await assertFails(alice.collection("users").doc(BOB_UID).collection("emergencyContacts").get());
  await assertFails(
    alice.collection("users").doc(BOB_UID).collection("chats").doc("msg_1").set({
      userId: ALICE_UID,
      role: "user",
      text: "Spoof",
      language: "ENGLISH",
      emotion: "CALM",
      createdAt: created,
    })
  );
});

test("UserProfile and EmergencyContact enforce schema bounds and future timestamp rejection", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      ownerName: "Aabit",
      preferredLanguage: "HINGLISH",
      preferredVoice: "Cute Female",
      characterStyle: "Cute Anime Girl",
      wakePhrase: "LUMI TURN ON",
      avatarMode: "ANIME_3D",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("emergencyContacts").doc("ec_bad").set({
      userId: ALICE_UID,
      name: "Mom",
      phoneNumber: "+919876543210",
      relationship: "Mother",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
