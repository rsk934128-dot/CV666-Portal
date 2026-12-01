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

test("Unauthenticated user: cannot read or write user profiles or lobby entries", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      walletBalance: 100,
      totalScore: 0,
      gamesPlayed: 0,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("lobbyEntries").get()
  );
});

test("Authenticated owner: valid UserProfile create, read, and wallet/score update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Player",
      email: "alice@example.com",
      walletBalance: 100,
      totalScore: 0,
      gamesPlayed: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Top-level users collection listing must be rejected (PII isolation)
  await assertFails(aliceDb.collection("users").get());

  // Partial update mirroring PortalFirestoreRepository.recordPortalLaunch & claimDailyBonus
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      walletBalance: 150,
      totalScore: 50,
      gamesPlayed: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt or userId tampering, negative balance, or future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      walletBalance: -10,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Authenticated owner: LobbyEntry CRUD and ordered query mirror Kotlin repository", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const lobbyCollection = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("lobbyEntries");

  // Exact Kotlin LobbyEntry keys (NO @DocumentId `id` field inside body)
  await assertSucceeds(
    lobbyCollection.doc("entry_1").set({
      title: "CV666 Main Lobby",
      subtitle: "Direct mobile login & primary portal arena",
      targetUrl: "https://www.cv666.net/m/login",
      category: "Portal",
      playCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Mirror PortalFirestoreRepository.observeLobbyEntries orderBy query
  await assertSucceeds(lobbyCollection.orderBy("createdAt", "desc").get());

  // Mirror partial update of playCount & updatedAt
  await assertSucceeds(
    lobbyCollection.doc("entry_1").update({
      playCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject non-HTTPS targetUrl, redundant `id` key, oversized title, and future timestamps
  await assertFails(
    lobbyCollection.doc("entry_bad_url").set({
      title: "Insecure HTTP",
      subtitle: "Should be blocked",
      targetUrl: "http://www.cv666.net/m/login",
      category: "Portal",
      playCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    lobbyCollection.doc("entry_with_id").set({
      id: "entry_with_id",
      title: "Has Extra ID",
      subtitle: "Must reject @DocumentId field inside body",
      targetUrl: "https://www.cv666.net/m/login",
      category: "Portal",
      playCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    lobbyCollection.doc("entry_bad_title").set({
      title: "A".repeat(61),
      subtitle: "Too long title",
      targetUrl: "https://www.cv666.net/m/login",
      category: "Portal",
      playCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    lobbyCollection.doc("entry_future_ts").set({
      title: "Future TS",
      subtitle: "Tampered clock",
      targetUrl: "https://www.cv666.net/m/login",
      category: "Portal",
      playCount: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(lobbyCollection.doc("entry_1").delete());
});

test("Cross-user isolation & default-deny catch-all", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      walletBalance: 200,
      totalScore: 50,
      gamesPlayed: 2,
      createdAt: past,
      updatedAt: past,
    });
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("lobbyEntries")
      .doc("bob_entry")
      .set({
        title: "Bob Private Lobby",
        subtitle: "Private",
        targetUrl: "https://www.cv666.net/m/login",
        category: "VIP",
        playCount: 3,
        createdAt: past,
        updatedAt: past,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({ walletBalance: 999 })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("lobbyEntries").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("lobbyEntries")
      .doc("bob_entry")
      .delete()
  );
  await assertFails(aliceDb.collection("unknown_collection").doc("doc1").get());
  await assertFails(
    aliceDb.collection("unknown_collection").doc("doc1").set({ test: true })
  );
});
