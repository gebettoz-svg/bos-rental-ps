const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_rental_1";
const BOB_UID = "bob_rental_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validShopPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    shopName: "Rental PS Garuda",
    cash: 250000,
    totalRevenue: 250000,
    day: 1,
    reputation: 120,
    totalCustomersServed: 0,
    highScoreRevenue: 0,
    activeBoothCount: 2,
    boothsData: "1|PS2|LESEHAN|1|2|100",
    inventoryData: "MIE:6,ESTEH:8,KOPI:6",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validLogPayload(uid, overrides = {}) {
  return {
    userId: uid,
    dayNumber: 1,
    revenue: 65000,
    expense: 15000,
    netProfit: 50000,
    customersServed: 6,
    highlight: "Hari pertama ramai anak sekolah main bola!",
    createdAt: new Date(Date.now() - 1000),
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

test("Unauthenticated user cannot read or write shop save or logs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validShopPayload(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("logs").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("logs").doc("day_1").set(validLogPayload(ALICE_UID))
  );
});

test("Owner can create, read, partially update, and delete ShopSave", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(docRef.set(validShopPayload(ALICE_UID)));
  await assertSucceeds(docRef.get());
  await assertSucceeds(
    docRef.update({
      cash: 320000,
      totalRevenue: 320000,
      day: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject mutating createdAt or userId
  await assertFails(
    docRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    docRef.update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject ghost field
  await assertFails(
    docRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject future timestamp
  await assertFails(
    docRef.update({
      cash: 350000,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(docRef.delete());
});

test("Cross-user isolation blocks reading or mutating another player's shop or logs", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validShopPayload(BOB_UID));
    await db.collection("users").doc(BOB_UID).collection("logs").doc("day_1").set(validLogPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ cash: 0, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("logs").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("logs").doc("day_1").delete());
});

test("Rejects malformed ShopSave payloads (negative cash, extra @DocumentId id, oversized strings)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).set(validShopPayload(ALICE_UID, { cash: -100 })));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).set(validShopPayload(ALICE_UID, { id: ALICE_UID })));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).set(validShopPayload(ALICE_UID, { activeBoothCount: 99 })));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).set(validShopPayload(ALICE_UID, { shopName: "A" })));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).set(validShopPayload(ALICE_UID, { reputation: 999 })));
});

test("Owner can create, list (including empty), get, and delete DailyLogs; update is blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const logsRef = aliceDb.collection("users").doc(ALICE_UID).collection("logs");

  // Empty collection list must succeed
  await assertSucceeds(logsRef.get());

  // Create & read
  await assertSucceeds(logsRef.doc("day_1").set(validLogPayload(ALICE_UID)));
  await assertSucceeds(logsRef.doc("day_1").get());
  await assertSucceeds(logsRef.orderBy("dayNumber", "desc").get());

  // Immutable log cannot be updated
  await assertFails(logsRef.doc("day_1").update({ revenue: 999999 }));

  // Delete allowed
  await assertSucceeds(logsRef.doc("day_1").delete());

  // Reject invalid log payloads
  await assertFails(logsRef.doc("day_2").set(validLogPayload(ALICE_UID, { id: "day_2" })));
  await assertFails(logsRef.doc("day_2").set(validLogPayload(ALICE_UID, { userId: BOB_UID })));
});
