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

function validInvitationPayload(uid, now) {
  return {
    userId: uid,
    title: "Tahlil 100 Hari Alm. Bpk. H. Ahmad",
    categoryId: "TAHLIL",
    subCategory: "Tahlil 100 Hari",
    templateId: "islamic_gold_luxury",
    layoutMode: "TWO_PAGE",
    language: "ID",
    paperSize: "A5",
    customWidthMm: 148,
    customHeightMm: 210,
    recipientMode: "SINGLE",
    recipientName: "Bapak Ahmad dan Keluarga",
    recipientPrefix: "Kepada Yth. Bapak/Ibu/Saudara/i:",
    recipientSuffix: "Di Tempat",
    hostFamilyName: "Keluarga Besar Alm. Bpk. H. Ahmad",
    honoredPersonName: "H. Ahmad Suryadi",
    binBinti: "Bin H. Abdul Karim",
    tahlilDayLabel: "100 Hari",
    eventDateText: "Jumat, 20 Agustus 2027",
    eventTimeText: "19.00 WIB - Selesai",
    eventAgendaText: "",
    venueName: "Kediaman Keluarga",
    venueAddress: "Jl. Melati Indah No. 12, Yogyakarta",
    arabicOpening: "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ",
    arabicQuote: "إِنَّا لِلّٰهِ وَإِنَّا إِلَيْهِ رَاجِعُوْنَ",
    openingGreeting: "Assalamu'alaikum Wr. Wb.",
    bodyText: "Dengan memohon rahmat dan ridho Allah SWT, kami mengharap kehadiran Bapak/Ibu/Saudara/i dalam acara Tahlil 100 Hari.",
    prayerText: "Semoga Allah SWT mengampuni segala dosa dan melapangkan kuburnya.",
    closingText: "Wassalamu'alaikum Wr. Wb.",
    additionalNotes: "",
    bgColorHex: "#FAF8F3",
    accentColorHex: "#B8860B",
    fontStyle: "SERIF_ELEGAN",
    fontScale: 1.0,
    ornamentStyle: "ISLAMIC_ARCH",
    frameStyle: "DOUBLE_GOLD",
    textAlign: "CENTER",
    photoUri: "",
    photoPlacement: "TOP_BADGE",
    photoScale: 1.0,
    photoShape: "CIRCLE",
    batchRecipients: ["Bapak Ahmad", "Bapak Budi"],
    exportCount: 0,
    lastExportFormat: "",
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write invitations, recipientLists, or favorites", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("invitations").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("invitations").doc("inv_1").set(validInvitationPayload(ALICE_UID, now))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("recipientLists").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("favorites").get());
});

test("Owner can create, list, partial update, and delete invitations matching Kotlin schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const invRef = aliceDb.collection("users").doc(ALICE_UID).collection("invitations").doc("inv_1");

  await assertSucceeds(invRef.set(validInvitationPayload(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("invitations").get());

  // Partial update preserving createdAt and userId
  await assertSucceeds(
    invRef.update({
      recipientName: "Ibu Siti dan Keluarga",
      exportCount: 1,
      lastExportFormat: "PDF",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject modifying createdAt
  await assertFails(
    invRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject injecting @DocumentId 'id' field or shadow ghost field
  const withId = validInvitationPayload(ALICE_UID, created);
  withId.id = "inv_2";
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("invitations").doc("inv_2").set(withId)
  );

  const withGhost = validInvitationPayload(ALICE_UID, created);
  withGhost.isAdmin = true;
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("invitations").doc("inv_3").set(withGhost)
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("invitations").doc("inv_4").set(
      validInvitationPayload(ALICE_UID, new Date(Date.now() + 60000))
    )
  );

  await assertSucceeds(invRef.delete());
});

test("Cross-user access is strictly denied across all user subcollections", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).collection("invitations").doc("bob_inv").set(
      validInvitationPayload(BOB_UID, created)
    );
    await ctx.firestore().collection("users").doc(BOB_UID).collection("recipientLists").doc("bob_list").set({
      userId: BOB_UID,
      name: "Warga RT 02",
      description: "Daftar tamu RT 02",
      recipients: ["Bapak Joko", "Ibu Ani"],
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("invitations").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("invitations").doc("bob_inv").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("invitations").doc("bob_inv").update({ title: "Hijack", updatedAt: created }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("recipientLists").get());
});

test("Owner can manage recipientLists and favorites within bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const listRef = aliceDb.collection("users").doc(ALICE_UID).collection("recipientLists").doc("list_1");
  await assertSucceeds(
    listRef.set({
      userId: ALICE_UID,
      name: "Tamu Pengajian",
      description: "Jamaah masjid sekitar",
      recipients: ["Bapak Ahmad", "Bapak Budi", "Saudara Andi"],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    listRef.update({
      recipients: ["Bapak Ahmad", "Bapak Budi", "Saudara Andi", "Ibu Siti"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  const favRef = aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("islamic_gold_luxury");
  await assertSucceeds(
    favRef.set({
      userId: ALICE_UID,
      templateId: "islamic_gold_luxury",
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("islamic_gold_luxury").set({
      userId: ALICE_UID,
      templateId: "mismatched_id",
      createdAt: now,
    })
  );
  await assertSucceeds(favRef.delete());
});
