const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const crypto = require("node:crypto");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_donor_123";
const BOB_UID = "bob_donor_456";

function emailKey(email) {
  return crypto.createHash("sha256").update(email.trim().toLowerCase()).digest("hex");
}

const ALICE_EMAIL = "alice@example.com";
const ALICE_KEY = emailKey(ALICE_EMAIL);
const ALICE_NEW_EMAIL = "alice.new@example.com";
const ALICE_NEW_KEY = emailKey(ALICE_NEW_EMAIL);
const BOB_EMAIL = "bob@example.com";
const BOB_KEY = emailKey(BOB_EMAIL);

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validDonorPayload(uid, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId: uid,
    name: "Alice Carter",
    bloodGroup: "O+",
    city: "Austin",
    cityNormalized: "austin",
    available: true,
    allowPhoneVisible: true,
    contactPhone: "5551234567",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validPrivatePayload(uid, email, phone, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId: uid,
    email,
    emailKey: emailKey(email),
    phone,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

async function seedAlice(db, allowPhoneVisible = true) {
  const ts = new Date(Date.now() - 10000);
  const batch = db.batch();
  batch.set(db.collection("donorEmails").doc(ALICE_KEY), { userId: ALICE_UID, createdAt: ts });
  batch.set(
    db.collection("users").doc(ALICE_UID),
    validPrivatePayload(ALICE_UID, ALICE_EMAIL, "5551234567", { createdAt: ts, updatedAt: ts })
  );
  batch.set(
    db.collection("donors").doc(ALICE_UID),
    validDonorPayload(ALICE_UID, {
      allowPhoneVisible,
      contactPhone: allowPhoneVisible ? "5551234567" : "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await batch.commit();
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("donors").where("bloodGroup", "==", "O+").get());
  await assertFails(unauthDb.collection("donors").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("donorEmails").doc(ALICE_KEY).get());
  await assertFails(unauthDb.collection("donors").doc(ALICE_UID).set(validDonorPayload(ALICE_UID)));
});

test("Authenticated user can atomically register donor with email reservation and private PII", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(seedAlice(aliceDb, true));
  await assertSucceeds(aliceDb.collection("donors").doc(ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("donorEmails").doc(ALICE_KEY).get());
});

test("Hidden phone visibility requires empty contactPhone string on public donor card", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const badBatch = aliceDb.batch();
  badBatch.set(aliceDb.collection("donorEmails").doc(ALICE_KEY), { userId: ALICE_UID, createdAt: ts });
  badBatch.set(aliceDb.collection("users").doc(ALICE_UID), validPrivatePayload(ALICE_UID, ALICE_EMAIL, "5551234567", { createdAt: ts, updatedAt: ts }));
  badBatch.set(aliceDb.collection("donors").doc(ALICE_UID), validDonorPayload(ALICE_UID, { allowPhoneVisible: false, contactPhone: "5551234567", createdAt: ts, updatedAt: ts }));
  await assertFails(badBatch.commit());
  await assertSucceeds(seedAlice(aliceDb, false));
});

test("Duplicate donor email reservation by another user is rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(seedAlice(aliceDb));
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 4000);
  const dupBatch = bobDb.batch();
  dupBatch.set(bobDb.collection("donorEmails").doc(ALICE_KEY), { userId: BOB_UID, createdAt: ts });
  dupBatch.set(bobDb.collection("users").doc(BOB_UID), validPrivatePayload(BOB_UID, ALICE_EMAIL, "5559876543", { createdAt: ts, updatedAt: ts }));
  dupBatch.set(bobDb.collection("donors").doc(BOB_UID), validDonorPayload(BOB_UID, { name: "Bob Stone", contactPhone: "5559876543", createdAt: ts, updatedAt: ts }));
  await assertFails(dupBatch.commit());
});

test("Cross-user isolation blocks reading or modifying another user's docs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(seedAlice(aliceDb));
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(bobDb.collection("donorEmails").doc(ALICE_KEY).get());
  await assertFails(bobDb.collection("donorEmails").get());
  await assertFails(bobDb.collection("donors").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("donors").doc(ALICE_UID).update({ available: false, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobDb.collection("donors").doc(ALICE_UID).delete());
});

test("Client query alignment: bloodGroup-filtered search succeeds; unfiltered donors list fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(seedAlice(aliceDb));
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(bobDb.collection("donors").where("bloodGroup", "==", "O+").get());
  await assertSucceeds(aliceDb.collection("donors").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("donors").get());
  await assertFails(bobDb.collection("donors").where("bloodGroup", "==", "INVALID").get());
});

test("Owner can toggle availability, edit profile with email swap, and delete account atomically", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(seedAlice(aliceDb));
  await assertSucceeds(aliceDb.collection("donors").doc(ALICE_UID).update({ available: false, updatedAt: new Date(Date.now() - 3000) }));

  const editTs = new Date(Date.now() - 2000);
  const editBatch = aliceDb.batch();
  editBatch.delete(aliceDb.collection("donorEmails").doc(ALICE_KEY));
  editBatch.set(aliceDb.collection("donorEmails").doc(ALICE_NEW_KEY), { userId: ALICE_UID, createdAt: editTs });
  editBatch.update(aliceDb.collection("users").doc(ALICE_UID), { email: ALICE_NEW_EMAIL, emailKey: ALICE_NEW_KEY, phone: "5552223333", updatedAt: editTs });
  editBatch.update(aliceDb.collection("donors").doc(ALICE_UID), { name: "Alice M. Carter", bloodGroup: "A-", city: "Dallas", cityNormalized: "dallas", allowPhoneVisible: false, contactPhone: "", updatedAt: editTs });
  await assertSucceeds(editBatch.commit());

  await assertFails(aliceDb.collection("donors").doc(ALICE_UID).update({ isVerified: true, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(aliceDb.collection("donors").doc(ALICE_UID).update({ createdAt: new Date(Date.now() - 1000), updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(aliceDb.collection("donors").doc(ALICE_UID).update({ available: true, updatedAt: new Date(Date.now() + 60000) }));

  const delBatch = aliceDb.batch();
  delBatch.delete(aliceDb.collection("donors").doc(ALICE_UID));
  delBatch.delete(aliceDb.collection("users").doc(ALICE_UID));
  delBatch.delete(aliceDb.collection("donorEmails").doc(ALICE_NEW_KEY));
  await assertSucceeds(delBatch.commit());

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 1000);
  const ghostBatch = bobDb.batch();
  ghostBatch.set(bobDb.collection("donorEmails").doc(BOB_KEY), { userId: BOB_UID, createdAt: ts });
  ghostBatch.set(bobDb.collection("users").doc(BOB_UID), validPrivatePayload(BOB_UID, BOB_EMAIL, "5559876543", { createdAt: ts, updatedAt: ts }));
  ghostBatch.set(bobDb.collection("donors").doc(BOB_UID), validDonorPayload(BOB_UID, { id: BOB_UID, createdAt: ts, updatedAt: ts }));
  await assertFails(ghostBatch.commit());
});
