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
const ALICE_EMAIL = "alice@example.com";
const BOB_UID = "bob_uid_456";
const BOB_EMAIL = "bob@example.com";
const OWNER_UID = "owner_uid_999";
const OWNER_EMAIL = "abdullahashraf1458@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserPayload(uid, email, overrides = {}) {
  const past = new Date(Date.now() - 2000);
  return {
    uid,
    displayName: "Asha Sharma",
    email,
    emailVerified: true,
    preferredLanguage: "hi",
    themeMode: "LIGHT",
    easyMode: false,
    termsAccepted: true,
    termsVersion: "1.0",
    termsAcceptedAt: past,
    planType: "FREE",
    trialUsed: false,
    blocked: false,
    createdAt: past,
    updatedAt: past,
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, ALICE_EMAIL)));
  await assertFails(unauthDb.collection("app_config").doc("public").get());
  await assertFails(unauthDb.collection("audit_logs").doc("log_1").get());
});

test("User can create own profile (Kotlin payload without id) and update safe preferences only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, ALICE_EMAIL))
  );

  // Safe partial updates allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Asha Verma",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "en",
      themeMode: "DARK",
      easyMode: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject self-upgrade of planType, trialUsed, blocked, or immutable createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      planType: "PREMIUM_LIFETIME",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      trialUsed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Reject ghost/extra @DocumentId 'id' field on create
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, BOB_EMAIL, { id: BOB_UID }))
  );
  // Reject future timestamps
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future Time",
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});

test("User cannot create profile with PREMIUM plan, blocked=true, or without accepting Terms", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: BOB_EMAIL,
    email_verified: true,
  }).firestore();

  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, BOB_EMAIL, { planType: "PREMIUM_YEARLY" }))
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, BOB_EMAIL, { termsAccepted: false }))
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, BOB_EMAIL, { blocked: true }))
  );
});

test("Cross-user isolation: Alice cannot read, list, update, or delete Bob's profile", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, BOB_EMAIL));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();

  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ displayName: "Hacked" }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).delete());
});

test("Email spoofing defense: unverified owner email is denied owner privileges", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, ALICE_EMAIL));
  });

  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(spoofDb.collection("users").get());
  await assertFails(
    spoofDb.collection("app_config").doc("public").set({
      maintenanceEnabled: true,
      latestVersion: "1.0.0",
      minSupportedVersion: "1.0.0",
      currentTermsVersion: "1.0",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Verified owner manages app_config and plan/block metadata, never user financial subcollections", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, ALICE_EMAIL));
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("entries").doc("e1").set({
      amountPaise: 50000,
    });
  });

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();

  // Owner can manage app_config
  await assertSucceeds(
    ownerDb.collection("app_config").doc("public").set({
      maintenanceEnabled: false,
      maintenanceMessageEn: "",
      maintenanceMessageHi: "",
      latestVersion: "1.0.0",
      minSupportedVersion: "1.0.0",
      currentTermsVersion: "1.0",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner can list user metadata and update plan/block status
  await assertSucceeds(ownerDb.collection("users").get());
  await assertSucceeds(
    ownerDb.collection("users").doc(ALICE_UID).update({
      planType: "PREMIUM_MONTHLY",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner CANNOT alter user personal display name or read financial subcollections
  await assertFails(
    ownerDb.collection("users").doc(ALICE_UID).update({
      displayName: "Renamed by Owner",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    ownerDb.collection("users").doc(ALICE_UID).collection("entries").doc("e1").get()
  );
});

test("Audit logs are append-only and scoped to owner or creator", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: BOB_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    aliceDb.collection("audit_logs").doc("log_a1").set({
      userId: ALICE_UID,
      action: "TERMS_ACCEPTED",
      details: "v1.0",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Query aligned with rule
  await assertSucceeds(
    aliceDb.collection("audit_logs").where("userId", "==", ALICE_UID).get()
  );
  // Cannot tamper or delete
  await assertFails(aliceDb.collection("audit_logs").doc("log_a1").update({ action: "LOGOUT" }));
  await assertFails(aliceDb.collection("audit_logs").doc("log_a1").delete());
  // Bob cannot read Alice's audit log
  await assertFails(bobDb.collection("audit_logs").doc("log_a1").get());
  await assertFails(bobDb.collection("audit_logs").get());
});

test("Blocked user cannot modify profile or create logs; owner self-deletion succeeds", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, ALICE_EMAIL, { blocked: true }));
    await ctx.firestore().collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, BOB_EMAIL));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: BOB_EMAIL,
    email_verified: true,
  }).firestore();

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Blocked Edit",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("audit_logs").doc("log_blocked").set({
      userId: ALICE_UID,
      action: "SIGN_IN",
      createdAt: new Date(Date.now() - 500),
    })
  );
  // Bob can delete his own account document
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).delete());
});

test("Automation subcollections are strictly private to user (even app owner denied)", async () => {
  const past = new Date(Date.now() - 1500);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: BOB_EMAIL,
    email_verified: true,
  }).firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();

  // Alice creates a recurring rule, reminder, trash item, ledger entry, and automation log
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recurring_entries").doc("rec_1").set({
      title: "Electricity Bill",
      entryType: "BILL",
      category: "Bills",
      paymentMode: "UPI",
      amountPaise: 125000,
      frequency: "MONTHLY",
      nextDueMillis: Date.now() + 86400000,
      enabled: true,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ledger_entries").doc("led_1").set({
      title: "Electricity Bill",
      entryType: "BILL",
      category: "Bills",
      paymentMode: "UPI",
      amountPaise: 125000,
      sourceRuleId: "rec_1",
      autoGenerated: true,
      recordedAtMillis: Date.now() - 500,
      createdAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").set({
      title: "Pay Milk Bill",
      kind: "BILL",
      note: "Morning reminder",
      triggerAtMillis: Date.now() + 3600000,
      repeat: "MONTHLY",
      enabled: true,
      done: false,
      alarmCode: 42,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("trash_items").doc("tr_1").set({
      itemType: "REMINDER",
      originalId: "rem_old",
      title: "Old task",
      summary: "TASK · ONCE",
      payload: { title: "Old task" },
      deletedAtMillis: Date.now() - 1000,
      expiresAtMillis: Date.now() + 86400000 * 30,
      createdAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("automation_logs").doc("alog_1").set({
      kind: "SYNC",
      title: "Cloud sync verified",
      details: "OK",
      createdAtMillis: Date.now() - 500,
      createdAt: past,
    })
  );

  // List queries succeed for owner of data
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("recurring_entries").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("reminders").get());

  // Cross-user AND app owner are DENIED access to private automation/financial records
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("recurring_entries").doc("rec_1").get());
  await assertFails(ownerDb.collection("users").doc(ALICE_UID).collection("recurring_entries").doc("rec_1").get());
  await assertFails(ownerDb.collection("users").doc(ALICE_UID).collection("ledger_entries").doc("led_1").get());
  await assertFails(ownerDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").get());
  await assertFails(ownerDb.collection("users").doc(ALICE_UID).collection("trash_items").doc("tr_1").get());
  await assertFails(ownerDb.collection("users").doc(ALICE_UID).collection("automation_logs").doc("alog_1").get());

  // Receipts: user CANNOT forge own receipt, verified owner creates, user reads own
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("receipts").doc("rcpt_1").set({
      receiptNumber: "RH-001",
      itemLabel: "Monthly Plan",
      amountPaise: 4900,
      utrReference: "123456789012",
      issuedAtMillis: Date.now() - 500,
      createdAt: past,
    })
  );
  await assertSucceeds(
    ownerDb.collection("users").doc(ALICE_UID).collection("receipts").doc("rcpt_1").set({
      receiptNumber: "RH-001",
      itemLabel: "Monthly Plan",
      amountPaise: 4900,
      utrReference: "123456789012",
      issuedAtMillis: Date.now() - 500,
      createdAt: past,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("receipts").doc("rcpt_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("receipts").doc("rcpt_1").get());
});
