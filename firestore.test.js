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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validScanPayload(userId, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId,
    sourceType: "URL",
    originalInput: "https://paypal-security-verify.example.com/login",
    normalizedUrl: "https://paypal-security-verify.example.com/login",
    host: "paypal-security-verify.example.com",
    riskScore: 78,
    riskLevel: "HIGH",
    mlConfidencePercent: 86,
    indicatorCount: 4,
    summaryLine: "Possible PayPal lookalike",
    brandSummary: "PayPal: Suspicious resemblance",
    reputationStatus: "Offline mode — no external lookup",
    scannedAtMillis: Date.now() - 5000,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read, list, or write scans", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ref = unauthDb.collection("users").doc(ALICE_UID).collection("scans");
  await assertFails(ref.get());
  await assertFails(ref.doc("scan_1").get());
  await assertFails(ref.doc("scan_1").set(validScanPayload(ALICE_UID)));
});

test("Owner can create, list, get, partially update, and delete scan records", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("scans");
  const docRef = col.doc("scan_1");

  // Create with optional brandSummary present
  await assertSucceeds(docRef.set(validScanPayload(ALICE_UID)));

  // Create with optional brandSummary omitted (matches Kotlin .filterValues { it != null })
  const noBrand = validScanPayload(ALICE_UID);
  delete noBrand.brandSummary;
  await assertSucceeds(col.doc("scan_2").set(noBrand));

  // Exact Kotlin query: users/{uid}/scans ordered by scannedAtMillis desc
  await assertSucceeds(col.orderBy("scannedAtMillis", "desc").get());
  await assertSucceeds(docRef.get());

  // Partial update on allowlisted mutable fields
  await assertSucceeds(
    docRef.update({
      summaryLine: "Confirmed high-risk lookalike",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Delete
  await assertSucceeds(docRef.delete());
});

test("Cross-user isolation blocks reading, listing, writing, updating, and deleting", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("scans")
      .doc("bob_scan_1")
      .set(validScanPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobCol = aliceDb.collection("users").doc(BOB_UID).collection("scans");
  await assertFails(bobCol.get());
  await assertFails(bobCol.doc("bob_scan_1").get());
  await assertFails(bobCol.doc("bob_scan_2").set(validScanPayload(BOB_UID)));
  await assertFails(
    bobCol.doc("bob_scan_1").update({
      summaryLine: "Tampered",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobCol.doc("bob_scan_1").delete());
});

test("Rejects @DocumentId 'id' field, extra ghost fields, spoiled userId, and invalid bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("scans");

  // Extra 'id' field rejected
  await assertFails(
    col.doc("scan_with_id").set(validScanPayload(ALICE_UID, { id: "scan_with_id" }))
  );

  // Ghost field rejected
  await assertFails(
    col.doc("scan_ghost").set(validScanPayload(ALICE_UID, { isAdmin: true }))
  );

  // Spoofed userId rejected
  await assertFails(
    col.doc("scan_spoof").set(validScanPayload(BOB_UID))
  );

  // Invalid riskScore (>100) rejected
  await assertFails(
    col.doc("scan_bad_score").set(validScanPayload(ALICE_UID, { riskScore: 150 }))
  );

  // Invalid enum rejected
  await assertFails(
    col.doc("scan_bad_enum").set(validScanPayload(ALICE_UID, { riskLevel: "CRITICAL" }))
  );

  // Future timestamp rejected
  await assertFails(
    col
      .doc("scan_future")
      .set(validScanPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Null optional brandSummary rejected (must be omitted if null)
  await assertFails(
    col.doc("scan_null_brand").set(validScanPayload(ALICE_UID, { brandSummary: null }))
  );
});

test("Rejects immutable field mutation and value poisoning on update", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("scans")
    .doc("scan_imm");

  await assertSucceeds(docRef.set(validScanPayload(ALICE_UID)));

  // Cannot mutate createdAt
  await assertFails(
    docRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Cannot mutate riskScore
  await assertFails(
    docRef.update({
      riskScore: 10,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Cannot poison summaryLine with oversized string
  await assertFails(
    docRef.update({
      summaryLine: "x".repeat(501),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
