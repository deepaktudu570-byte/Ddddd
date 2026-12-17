const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_tudu_uid";
const OWNER_EMAIL = "tududeepak29@gmail.com";
const MEMBER_UID = "member_user_uid";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function ownerDb() {
  return testEnv
    .authenticatedContext(OWNER_UID, {
      email: OWNER_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function spoofedEmailDb() {
  return testEnv
    .authenticatedContext("spoof_uid", {
      email: OWNER_EMAIL,
      email_verified: false,
    })
    .firestore();
}

function memberDb() {
  return testEnv
    .authenticatedContext(MEMBER_UID, {
      email: "member@example.com",
      email_verified: true,
    })
    .firestore();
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

test("Public/Unauthenticated users can read club collections but cannot write", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("members").doc("m1").set({
      name: "Deepak Tudu",
      jerseyNumber: 10,
      position: "Forward",
      phone: "9876543210",
      active: true,
      createdAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("members").get());
  await assertSucceeds(unauthDb.collection("members").doc("m1").get());
  await assertSucceeds(unauthDb.collection("games").get());
  await assertSucceeds(unauthDb.collection("fixtures").get());
  await assertSucceeds(unauthDb.collection("money_records").get());
  await assertSucceeds(unauthDb.collection("gallery_photos").get());
  await assertSucceeds(unauthDb.collection("announcements").get());
  await assertSucceeds(unauthDb.collection("club_info").doc("profile").get());

  // Unauthenticated writes must fail
  await assertFails(
    unauthDb.collection("members").doc("m2").set({
      name: "Hacker",
      jerseyNumber: 9,
      position: "Forward",
      phone: "000",
      active: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(unauthDb.collection("members").doc("m1").delete());
});

test("Non-admin signed-in members and unverified email spoofers cannot write or read admin_config", async () => {
  const mDb = memberDb();
  const sDb = spoofedEmailDb();

  await assertFails(mDb.collection("admin_config").doc("security").get());
  await assertFails(sDb.collection("admin_config").doc("security").get());

  const validMemberPayload = {
    name: "Test Player",
    jerseyNumber: 7,
    position: "Midfielder",
    phone: "9000000001",
    active: true,
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  };

  await assertFails(mDb.collection("members").doc("m_test").set(validMemberPayload));
  await assertFails(sDb.collection("members").doc("m_test").set(validMemberPayload));
});

test("Verified Admin can create, update, and delete members, games, fixtures, money, gallery, announcements, and club_info", async () => {
  const aDb = ownerDb();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aDb.collection("members").doc("mem_1").set({
      name: "Rohan Baskey",
      jerseyNumber: 10,
      position: "Forward",
      phone: "+91 9876543210",
      roleNote: "Captain",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update preserving createdAt
  await assertSucceeds(
    aDb.collection("members").doc("mem_1").update({
      jerseyNumber: 11,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId 'id' inside data
  await assertFails(
    aDb.collection("members").doc("mem_2").set({
      id: "mem_2",
      name: "Bad Payload",
      jerseyNumber: 5,
      position: "Defender",
      phone: "12345",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aDb.collection("games").doc("game_1").set({
      opponent: "Rampur United",
      matchDate: "2026-12-20",
      matchTime: "16:00",
      venue: "Uparsholi Ground",
      tournament: "District Cup",
      status: "COMPLETED",
      homeScore: 3,
      awayScore: 1,
      resultLabel: "WIN",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aDb.collection("fixtures").doc("fix_1").set({
      opponent: "Jhargram FC",
      matchDate: "2026-12-28",
      matchTime: "15:30",
      venue: "Uparsholi Stadium",
      tournament: "Winter Trophy",
      status: "SCHEDULED",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aDb.collection("money_records").doc("pay_1").set({
      memberId: "mem_1",
      memberName: "Rohan Baskey",
      amount: 500,
      recordType: "CONTRIBUTION",
      status: "PAID",
      paymentDate: "2026-12-17",
      monthYear: "2026-12",
      purpose: "Monthly Club Fee",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aDb.collection("gallery_photos").doc("gal_1").set({
      title: "Championship Trophy Lift",
      album: "Tournaments",
      caption: "Team celebrating victory",
      takenDate: "2026-12-10",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aDb.collection("announcements").doc("ann_1").set({
      title: "Training Session Tomorrow",
      body: "Report at 6:00 AM sharp with full kit.",
      category: "NOTICE",
      pinned: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aDb.collection("club_info").doc("profile").set({
      clubName: "S.D.Y.C Uparsholi",
      welcomeMessage: "Welcome to the official home of S.D.Y.C Uparsholi.",
      contactPerson: "Deepak Tudu",
      mobileNumber: "+91 9876543210",
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aDb.collection("admin_config").doc("security").set({
      passwordHash: "88b65aff8b9e10ac1549e31e628a44f34c19f851d521ae1659e2d5a6e4f39103",
      salt: "sdyc_uparsholi_v1_9f4a2c8e",
      updatedAt: now,
    })
  );

  const validDesign = {
    primaryColorHex: "#16DB65",
    secondaryColorHex: "#058C42",
    accentColorHex: "#F59E0B",
    darkBackgroundHex: "#060D09",
    darkSurfaceHex: "#112218",
    lightBackgroundHex: "#F3F7F4",
    lightSurfaceHex: "#FFFFFF",
    cardCornerRadiusDp: 22,
    cardBorderWidthDp: 1,
    heroBannerHeightDp: 260,
    typographyStyle: "ATHLETIC",
    homeLayoutStyle: "GRID",
    heroBadgeText: "CHAMPIONS 2026",
    commandCenterTitle: "CLUB HUB",
    membersCardTitle: "SQUAD",
    gamesCardTitle: "MATCHES",
    moneyCardTitle: "FUNDS",
    fixturesCardTitle: "FIXTURES",
    showHeroBanner: true,
    showQuickCards: true,
    showUpcomingMatch: true,
    showRecentResults: true,
    showAnnouncements: true,
    showGalleryStrip: true,
    designNotes: "AI championship design",
    updatedAt: now,
  };

  // Verified Admin can save live app design config
  await assertSucceeds(aDb.collection("club_design").doc("config").set(validDesign));

  // Non-admin member cannot overwrite app design config
  await assertFails(memberDb().collection("club_design").doc("config").set(validDesign));

  // Invalid hex color must fail even for Admin
  await assertFails(
    aDb.collection("club_design").doc("config").set({
      ...validDesign,
      primaryColorHex: "not-a-hex",
    })
  );

  // Everyone can read club_design/config
  await assertSucceeds(testEnv.unauthenticatedContext().firestore().collection("club_design").doc("config").get());

  await assertSucceeds(aDb.collection("members").doc("mem_1").delete());
});
