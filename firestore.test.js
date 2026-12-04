const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_player_1";
const BOB_UID = "bob_player_2";
const ADMIN_UID = "admin_user_1";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserPayload(uid, now) {
  return {
    userId: uid,
    displayName: "Alex Rivera",
    email: "alex@example.com",
    preferredSport: "PADEL",
    location: "Austin, TX",
    playStyle: "COMPETITIVE",
    skillLevel: 3.4,
    skillTier: "Intermediate+",
    skillInsight: "Strong lob defense and consistent net volleys.",
    wins: 8,
    losses: 4,
    onboardingCompleted: true,
    clubManagerMode: false,
    createdAt: now,
    updatedAt: now,
  };
}

function validClubPayload(ownerUid, now) {
  return {
    ownerUid,
    name: "Verve Padel Club",
    city: "Austin, TX",
    address: "420 Congress Ave",
    sports: ["PADEL", "PICKLEBALL"],
    rating: 4.8,
    distanceKm: 1.9,
    imageKey: "padel",
    amenities: ["Panoramic Glass", "Pro Shop", "Showers"],
    courts: [
      {
        courtId: "court_1",
        name: "Center Panoramic 1",
        sport: "PADEL",
        surface: "WPT Blue Turf",
        indoor: true,
        hourlyRate: 64.0,
        blockedSlots: [],
      },
    ],
    visibility: "PUBLIC",
    status: "ACTIVE",
    createdAt: now,
    updatedAt: now,
  };
}

function validMatchPayload(hostUid, clubId, matchType, now) {
  return {
    clubId,
    clubName: "Verve Padel Club",
    courtId: "court_1",
    courtName: "Center Panoramic 1",
    sport: "PADEL",
    dateKey: "2026-12-01",
    startHour: 19,
    durationMinutes: 90,
    matchType,
    status: "UPCOMING",
    minSkill: 2.5,
    maxSkill: 3.5,
    maxPlayers: 4,
    totalPrice: 64.0,
    pricePerPlayer: 16.0,
    hostUid,
    participantUids: [hostUid],
    players: [
      {
        uid: hostUid,
        name: "Alex Rivera",
        skillLevel: 3.4,
        paymentStatus: "PAID",
      },
    ],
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

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("clubs")
      .where("visibility", "==", "PUBLIC")
      .where("status", "==", "ACTIVE")
      .get()
  );
  await assertFails(
    unauthDb.collection("matches").where("matchType", "==", "OPEN").get()
  );
  await assertFails(
    unauthDb.collection("clubs").doc("club_1").set(validClubPayload(ALICE_UID, now))
  );
});

test("User profiles enforce owner-only PII isolation, schema, and immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Alice creates her own profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, created))
  );

  // Alice reads & partially updates her own profile
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      skillLevel: 3.55,
      wins: 9,
      clubManagerMode: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot read or update Alice's profile (PII isolation)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      skillLevel: 7.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shadow update with ghost field fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Tampering with immutable createdAt or future timestamp fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      skillLevel: 3.6,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("User matchHistory subcollection enforces owner-only reads and writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("matchHistory")
      .doc("hist_1")
      .set({
        matchId: "match_1",
        clubName: "Verve Padel Club",
        sport: "PADEL",
        dateLabel: "Dec 1, 2026",
        scoreSummary: "6-4, 6-3",
        outcome: "WIN",
        ratingBefore: 3.4,
        ratingAfter: 3.52,
        aiFeedback: "Consistent net pressure against equal-tier opponents.",
        createdAt: now,
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matchHistory").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("matchHistory").get()
  );
});

test("Clubs allow filtered public discovery, owner mutations, and block non-owner edits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "saidumuhammedph@gmail.com",
      email_verified: true,
    })
    .firestore();
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_1", {
      email: "saidumuhammedph@gmail.com",
      email_verified: false,
    })
    .firestore();

  const created = new Date(Date.now() - 10000);

  // Alice creates a club
  await assertSucceeds(
    aliceDb.collection("clubs").doc("club_verve").set(validClubPayload(ALICE_UID, created))
  );

  // Filtered Kotlin query succeeds for Bob; unfiltered query fails
  await assertSucceeds(
    bobDb
      .collection("clubs")
      .where("visibility", "==", "PUBLIC")
      .where("status", "==", "ACTIVE")
      .get()
  );
  await assertFails(bobDb.collection("clubs").get());

  // Owner updates courts (add court / block slot / price change)
  await assertSucceeds(
    aliceDb.collection("clubs").doc("club_verve").update({
      courts: [
        {
          courtId: "court_1",
          name: "Center Panoramic 1",
          sport: "PADEL",
          surface: "WPT Blue Turf",
          indoor: true,
          hourlyRate: 72.0,
          blockedSlots: ["2026-12-01_14"],
        },
      ],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Non-owner Bob and unverified spoofed admin cannot modify club
  await assertFails(
    bobDb.collection("clubs").doc("club_verve").update({
      name: "Hijacked Club",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    spoofedAdminDb.collection("clubs").doc("club_verve").update({
      name: "Spoofed Admin Edit",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Verified bootstrapped admin can update club
  await assertSucceeds(
    adminDb.collection("clubs").doc("club_verve").update({
      name: "Verve Padel Club Premier",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Matches enforce open-match join, private isolation, split payment updates, and terminal locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Seed parent club first (required by Global Consistency Invariant)
  await assertSucceeds(
    aliceDb.collection("clubs").doc("club_verve").set(validClubPayload(ALICE_UID, created))
  );

  // Creating match for non-existent club fails
  await assertFails(
    aliceDb
      .collection("matches")
      .doc("match_orphan")
      .set(validMatchPayload(ALICE_UID, "missing_club", "OPEN", created))
  );

  // Alice creates an OPEN match and a PRIVATE match
  await assertSucceeds(
    aliceDb
      .collection("matches")
      .doc("match_open_1")
      .set(validMatchPayload(ALICE_UID, "club_verve", "OPEN", created))
  );
  await assertSucceeds(
    aliceDb
      .collection("matches")
      .doc("match_priv_1")
      .set(validMatchPayload(ALICE_UID, "club_verve", "PRIVATE", created))
  );

  // Bob can list OPEN matches and his own participant matches, but NOT unfiltered matches or Alice's private match
  await assertSucceeds(
    bobDb.collection("matches").where("matchType", "==", "OPEN").get()
  );
  await assertSucceeds(
    bobDb.collection("matches").where("participantUids", "array-contains", BOB_UID).get()
  );
  await assertFails(bobDb.collection("matches").get());
  await assertFails(bobDb.collection("matches").doc("match_priv_1").get());

  // Bob joins Alice's OPEN match
  await assertSucceeds(
    bobDb.collection("matches").doc("match_open_1").update({
      participantUids: [ALICE_UID, BOB_UID],
      players: [
        { uid: ALICE_UID, name: "Alex Rivera", skillLevel: 3.4, paymentStatus: "PAID" },
        { uid: BOB_UID, name: "Bob Chen", skillLevel: 3.1, paymentStatus: "PENDING" },
      ],
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Bob pays his share (Action 3: Split Payment Status Update)
  await assertSucceeds(
    bobDb.collection("matches").doc("match_open_1").update({
      players: [
        { uid: ALICE_UID, name: "Alex Rivera", skillLevel: 3.4, paymentStatus: "PAID" },
        { uid: BOB_UID, name: "Bob Chen", skillLevel: 3.1, paymentStatus: "PAID" },
      ],
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Alice logs match completion (Action 4)
  await assertSucceeds(
    aliceDb.collection("matches").doc("match_open_1").update({
      status: "COMPLETED",
      scoreSummary: "6-4, 6-3",
      winnerSide: "Team A",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal State Locking: further non-admin edits after COMPLETED are rejected
  await assertFails(
    aliceDb.collection("matches").doc("match_open_1").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
