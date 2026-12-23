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

test("Unauthenticated user cannot read or write cloud projects", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set({
      userId: ALICE_UID,
      title: "Unauthorized",
      prompt: "Hack",
      mediaKind: "IMAGE",
      aspectRatio: "1:1",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Owner can create, list, update, and delete valid Kotlin-aligned CloudProject", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const projRef = aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1");

  // Matches Kotlin CloudProjectRepository.saveProject() map payload (NO @DocumentId `id`)
  await assertSucceeds(
    projRef.set({
      userId: ALICE_UID,
      title: "إعلان عطر فاخر",
      prompt: "زجاجة عطر عود عربي فاخرة على حجر أسود",
      mediaKind: "IMAGE",
      aspectRatio: "4:3",
      styleLabel: "إعلان تجاري",
      durationMs: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("projects").get());

  // Partial update preserves immutable userId & createdAt
  await assertSucceeds(
    projRef.update({
      title: "إعلان عطر عود ملكي",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(projRef.delete());
});

test("Rejects cross-user read, list, create, update, and delete", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const past = new Date(Date.now() - 5000);
    await context.firestore().collection("users").doc(BOB_UID).collection("projects").doc("bob_proj").set({
      userId: BOB_UID,
      title: "Bob Video",
      prompt: "Desert sunset",
      mediaKind: "VIDEO",
      aspectRatio: "9:16",
      durationMs: 12000,
      createdAt: past,
      updatedAt: past,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobProj = aliceDb.collection("users").doc(BOB_UID).collection("projects").doc("bob_proj");

  await assertFails(bobProj.get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("projects").get());
  await assertFails(bobProj.update({ title: "Hijacked", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobProj.delete());
});

test("Rejects shadow fields, @DocumentId id key, invalid mediaKind, future timestamp, and immutable mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Rejects explicit id key
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_id").set({
      id: "proj_id",
      userId: ALICE_UID,
      title: "Has id",
      prompt: "test",
      mediaKind: "IMAGE",
      aspectRatio: "1:1",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Rejects ghost/shadow field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_ghost").set({
      userId: ALICE_UID,
      title: "Ghost",
      prompt: "test",
      mediaKind: "IMAGE",
      aspectRatio: "1:1",
      isAdmin: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Rejects invalid enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_bad_enum").set({
      userId: ALICE_UID,
      title: "Bad enum",
      prompt: "test",
      mediaKind: "AUDIO",
      aspectRatio: "1:1",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Rejects future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_future").set({
      userId: ALICE_UID,
      title: "Future",
      prompt: "test",
      mediaKind: "IMAGE",
      aspectRatio: "1:1",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: past,
    })
  );

  // Rejects mutating createdAt on update
  const validRef = aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_valid");
  await assertSucceeds(
    validRef.set({
      userId: ALICE_UID,
      title: "Original",
      prompt: "test",
      mediaKind: "VIDEO",
      aspectRatio: "9:16",
      durationMs: 8000,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    validRef.update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
