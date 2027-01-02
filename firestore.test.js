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

function validSettingsPayload(userId, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId,
    themeId: "minimal_chrome",
    soundPack: "classic",
    volume: 0.8,
    hapticStrength: "medium",
    showMechanicalLevers: true,
    keyboardHeightDp: 244.0,
    oneHandedSide: "off",
    floatingMode: false,
    languageLayout: "en_qwerty",
    pinnedShortcuts: ["clipboard", "floating", "translate", "undo", "settings"],
    autofillStripEnabled: true,
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user cannot read, list, or write settings", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ref = unauthDb.collection("users").doc(ALICE_UID).collection("settings").doc("default");
  await assertFails(ref.get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("settings").get());
  await assertFails(ref.set(validSettingsPayload(ALICE_UID)));
});

test("Authenticated owner can create, read, list, partially update, and delete settings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("settings");
  const ref = col.doc("default");

  // Empty list query succeeds without undefined property error
  await assertSucceeds(col.get());

  // Valid create mirroring Kotlin payload (no @DocumentId `id` field)
  await assertSucceeds(ref.set(validSettingsPayload(ALICE_UID)));
  await assertSucceeds(ref.get());
  await assertSucceeds(col.get());

  // Valid partial update (preserves createdAt and userId)
  await assertSucceeds(
    ref.update({
      themeId: "vintage_brass",
      soundPack: "heavy_brass",
      volume: 0.65,
      hapticStrength: "heavy",
      showMechanicalLevers: false,
      keyboardHeightDp: 268.0,
      oneHandedSide: "right",
      floatingMode: false,
      languageLayout: "en_azerty",
      pinnedShortcuts: ["clipboard", "emoji", "theme"],
      autofillStripEnabled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(ref.delete());
});

test("Cross-user isolation blocks reading, listing, writing, and deleting", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("settings")
      .doc("default")
      .set(validSettingsPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobCol = aliceDb.collection("users").doc(BOB_UID).collection("settings");
  const bobRef = bobCol.doc("default");

  await assertFails(bobRef.get());
  await assertFails(bobCol.get());
  await assertFails(bobRef.update({ themeId: "classic_noir", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bobRef.delete());
  await assertFails(bobCol.doc("hijack").set(validSettingsPayload(BOB_UID)));
});

test("Rejects spoofing, ghost fields, @DocumentId id injection, and immutable field mutation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("settings");
  const ref = col.doc("default");

  // Spoofed userId on create
  await assertFails(col.doc("spoof").set(validSettingsPayload(BOB_UID)));

  // Ghost field on create
  await assertFails(col.doc("ghost").set(validSettingsPayload(ALICE_UID, { isAdmin: true })));

  // Forbidden @DocumentId `id` field in document body
  await assertFails(col.doc("with_id").set(validSettingsPayload(ALICE_UID, { id: "with_id" })));

  // Valid seed, then attempt immutable createdAt change & ghost field update
  await assertSucceeds(ref.set(validSettingsPayload(ALICE_UID)));
  await assertFails(
    ref.update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    ref.update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Rejects invalid enums, out-of-range numbers, oversized shortcut lists, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("settings");

  // Invalid theme enum
  await assertFails(col.doc("bad_theme").set(validSettingsPayload(ALICE_UID, { themeId: "neon" })));

  // Removed Odia layout must be rejected
  await assertFails(col.doc("bad_lang").set(validSettingsPayload(ALICE_UID, { languageLayout: "or_translit" })));

  // Out-of-range volume
  await assertFails(col.doc("bad_vol").set(validSettingsPayload(ALICE_UID, { volume: 1.5 })));

  // Out-of-range keyboard height
  await assertFails(col.doc("bad_height").set(validSettingsPayload(ALICE_UID, { keyboardHeightDp: 500 })));

  // Too many pinned shortcuts
  await assertFails(
    col.doc("too_many").set(
      validSettingsPayload(ALICE_UID, {
        pinnedShortcuts: ["clipboard", "floating", "translate", "undo", "settings", "theme"],
      })
    )
  );

  // Unknown shortcut value
  await assertFails(
    col.doc("bad_shortcut").set(validSettingsPayload(ALICE_UID, { pinnedShortcuts: ["hack"] }))
  );

  // Future timestamp
  await assertFails(
    col.doc("future_ts").set(
      validSettingsPayload(ALICE_UID, {
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
    )
  );

  // Invalid document ID characters
  await assertFails(col.doc("bad id!").set(validSettingsPayload(ALICE_UID)));
});
