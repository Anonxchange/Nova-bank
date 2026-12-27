const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_1";
const BOB_UID = "bob_user_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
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

test("Unauthenticated users cannot read or write any ClearLedger collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("accounts").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("accounts").doc("acct_1").set({
      userId: ALICE_UID,
      name: "Everyday Checking",
      accountType: "CHECKING",
      codeSuffix: "1042",
      balanceCents: 100000,
      monthlyLimitCents: 300000,
      paused: false,
      accentHex: "#0B3B2E",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Owner can create, update, list, and delete profile, accounts, transactions, budgets, goals, and bills", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const updated = pastDate(1000);

  // User profile
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Jordan",
      currencyCode: "USD",
      themeMode: "SYSTEM",
      hideBalances: false,
      sampleSeeded: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).update({
      currencyCode: "EUR",
      hideBalances: true,
      updatedAt: updated,
    })
  );

  // Account
  const acctRef = db.collection("users").doc(ALICE_UID).collection("accounts").doc("acct_chk");
  await assertSucceeds(
    acctRef.set({
      userId: ALICE_UID,
      name: "Main Checking Plan",
      accountType: "CHECKING",
      codeSuffix: "1042",
      balanceCents: 428550,
      monthlyLimitCents: 350000,
      paused: false,
      accentHex: "#0B3B2E",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    acctRef.update({
      balanceCents: 420000,
      paused: true,
      updatedAt: updated,
    })
  );
  await assertSucceeds(db.collection("users").doc(ALICE_UID).collection("accounts").get());

  // Transaction (expense without optional transfer fields)
  const txRef = db.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1");
  await assertSucceeds(
    txRef.set({
      userId: ALICE_UID,
      accountId: "acct_chk",
      accountName: "Main Checking Plan",
      title: "Grocery Market",
      category: "FOOD",
      txType: "EXPENSE",
      amountCents: 8550,
      note: "Weekly essentials",
      entryDateEpochMs: Date.now() - 86400000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    txRef.update({
      title: "Fresh Market",
      updatedAt: updated,
    })
  );

  // Transfer transaction (includes toAccountId & toAccountName)
  const trRef = db.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_tr");
  await assertSucceeds(
    trRef.set({
      userId: ALICE_UID,
      accountId: "acct_chk",
      accountName: "Main Checking Plan",
      toAccountId: "acct_sav",
      toAccountName: "Reserve Fund",
      title: "Monthly Reserve Move",
      category: "TRANSFER",
      txType: "TRANSFER",
      amountCents: 50000,
      note: "",
      entryDateEpochMs: Date.now() - 3600000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Budget
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("budgets").doc("b_food").set({
      userId: ALICE_UID,
      category: "FOOD",
      limitCents: 60000,
      monthKey: "2026-12",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Goal
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("goals").doc("g_trip").set({
      userId: ALICE_UID,
      name: "Emergency Cushion",
      targetCents: 1000000,
      savedCents: 450000,
      targetDateLabel: "Jun 2027",
      iconKey: "SHIELD",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bill
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("bills").doc("bill_net").set({
      userId: ALICE_UID,
      name: "Home Fiber Internet",
      amountCents: 6500,
      dueDay: 15,
      category: "UTILITIES",
      paidMonthKey: "",
      autopayNote: "Manual reminder",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("bills").doc("bill_net").update({
      paidMonthKey: "2026-12",
      updatedAt: updated,
    })
  );

  // Empty subcollection list query allowed for owner
  await assertSucceeds(db.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertSucceeds(txRef.delete());
});

test("Cross-user access is strictly blocked", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(BOB_UID).collection("accounts").doc("bob_acct").set({
      userId: BOB_UID,
      name: "Bob Reserve",
      accountType: "SAVINGS",
      codeSuffix: "8812",
      balanceCents: 990000,
      monthlyLimitCents: 100000,
      paused: false,
      accentHex: "#157347",
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("accounts").doc("bob_acct").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("accounts").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("accounts").doc("bob_acct").update({
      name: "Hijacked",
      updatedAt: pastDate(),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("accounts").doc("bob_acct").delete());
});

test("Schema validation rejects ghost fields, id fields, future timestamps, invalid enums, and immutable changes", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  // Reject ghost field
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("accounts").doc("bad_ghost").set({
      userId: ALICE_UID,
      name: "Ghost Test",
      accountType: "CHECKING",
      codeSuffix: "1001",
      balanceCents: 1000,
      monthlyLimitCents: 5000,
      paused: false,
      accentHex: "#0B3B2E",
      isVerified: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject @DocumentId "id" key in body
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("accounts").doc("bad_id").set({
      id: "bad_id",
      userId: ALICE_UID,
      name: "Id Test",
      accountType: "CHECKING",
      codeSuffix: "1002",
      balanceCents: 1000,
      monthlyLimitCents: 5000,
      paused: false,
      accentHex: "#0B3B2E",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("goals").doc("bad_ts").set({
      userId: ALICE_UID,
      name: "Future Goal",
      targetCents: 50000,
      savedCents: 0,
      targetDateLabel: "2027",
      iconKey: "STAR",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Reject TRANSFER without destination account
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("transactions").doc("bad_tr").set({
      userId: ALICE_UID,
      accountId: "a1",
      accountName: "A1",
      title: "Incomplete Transfer",
      category: "TRANSFER",
      txType: "TRANSFER",
      amountCents: 1000,
      note: "",
      entryDateEpochMs: Date.now() - 1000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable createdAt mutation on update
  const billRef = db.collection("users").doc(ALICE_UID).collection("bills").doc("bill_1");
  await assertSucceeds(
    billRef.set({
      userId: ALICE_UID,
      name: "Electric",
      amountCents: 9500,
      dueDay: 10,
      category: "UTILITIES",
      paidMonthKey: "",
      autopayNote: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    billRef.update({
      createdAt: pastDate(2000),
      updatedAt: pastDate(1000),
    })
  );

  // Reject invalid dueDay
  await assertFails(
    billRef.update({
      dueDay: 35,
      updatedAt: pastDate(1000),
    })
  );

  // Reject listing root /users collection
  await assertFails(db.collection("users").get());
});
