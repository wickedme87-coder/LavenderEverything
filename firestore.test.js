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
const EVE_UID = "eve_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated user: denied access to all collections including match_rooms", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("pets").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("meetups").get());
  await assertFails(
    unauthDb.collection("discovery_pets").where("discoverable", "==", true).get()
  );
  await assertFails(
    unauthDb.collection("match_rooms").where("participantUids", "array-contains", ALICE_UID).get()
  );
});

test("Owner pet profile: valid Kotlin payload create & partial update succeed; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pets").doc("pet_1").set({
      userId: ALICE_UID,
      name: "Biscuit",
      breed: "Golden Retriever",
      age: 3,
      ageYears: 3,
      size: "LARGE",
      energyLevel: "MODERATE",
      activities: ["Fetch", "Trail Walk"],
      bio: "Loves tennis balls and sunny grass.",
      vaccineVerified: true,
      spayedNeutered: true,
      leashFriendly: true,
      latitude: 37.7749,
      longitude: -122.4194,
      neighborhood: "Mission Dolores",
      avatarKey: "img_pet_golden",
      discoverable: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pets").doc("pet_1").update({
      bio: "Always ready for a park playdate!",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("pets").get());
});

test("MatchRoom & Chat: chat is blocked until mutual confirmation, then works for participants only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const roomId = "room_alice_bob";

  // Alice creates a pending match room with Bob
  await assertSucceeds(
    aliceDb.collection("match_rooms").doc(roomId).set({
      participantUids: [ALICE_UID, BOB_UID],
      confirmedByUids: [ALICE_UID],
      mutualConfirmed: false,
      status: "pending",
      petAId: "pet_alice",
      petAName: "Biscuit",
      petAOwnerId: ALICE_UID,
      petAOwnerName: "Alice",
      petAAvatarKey: "img_pet_golden",
      petBId: "pet_bob",
      petBName: "Waffles",
      petBOwnerId: BOB_UID,
      petBOwnerName: "Bob",
      petBAvatarKey: "img_pet_corgi",
      breed: "Pembroke Welsh Corgi",
      neighborhood: "Dolores Heights",
      activities: ["Fetch"],
      compatibilityScore: 95,
      lastMessage: "Playdate request sent!",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice CANNOT forge mutual confirmation on her own
  await assertFails(
    aliceDb.collection("match_rooms").doc(roomId).update({
      confirmedByUids: [ALICE_UID, BOB_UID],
      mutualConfirmed: true,
      status: "confirmed",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Chat messages MUST FAIL while mutualConfirmed == false
  await assertFails(
    aliceDb.collection("match_rooms").doc(roomId).collection("messages").doc("msg_1").set({
      roomId,
      senderId: ALICE_UID,
      senderName: "Alice",
      participantUids: [ALICE_UID, BOB_UID],
      text: "Hello before mutual confirm",
      messageType: "text",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Bob mutually confirms the match
  await assertSucceeds(
    bobDb.collection("match_rooms").doc(roomId).update({
      confirmedByUids: [ALICE_UID, BOB_UID],
      mutualConfirmed: true,
      status: "confirmed",
      lastMessage: "Match mutually confirmed!",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Now Alice and Bob can send and query messages
  await assertSucceeds(
    aliceDb.collection("match_rooms").doc(roomId).collection("messages").doc("msg_1").set({
      roomId,
      senderId: ALICE_UID,
      senderName: "Alice",
      participantUids: [ALICE_UID, BOB_UID],
      text: "Hi Bob! Ready for Sunlit Meadow Park?",
      messageType: "text",
      createdAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    bobDb
      .collection("match_rooms")
      .doc(roomId)
      .collection("messages")
      .where("participantUids", "array-contains", BOB_UID)
      .get()
  );

  // Eve (non-participant) cannot read room or messages or send messages
  await assertFails(eveDb.collection("match_rooms").doc(roomId).get());
  await assertFails(
    eveDb
      .collection("match_rooms")
      .doc(roomId)
      .collection("messages")
      .where("participantUids", "array-contains", EVE_UID)
      .get()
  );
  await assertFails(
    eveDb.collection("match_rooms").doc(roomId).collection("messages").doc("msg_eve").set({
      roomId,
      senderId: EVE_UID,
      senderName: "Eve",
      participantUids: [ALICE_UID, BOB_UID],
      text: "Intruder message",
      messageType: "text",
      createdAt: new Date(Date.now() - 200),
    })
  );

  // Messages are immutable (update forbidden)
  await assertFails(
    aliceDb.collection("match_rooms").doc(roomId).collection("messages").doc("msg_1").update({
      text: "Edited",
    })
  );
});

test("Favorites bookmarks: owner can create, list, and delete; cross-user and tampered writes denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  const validFavorite = {
    userId: ALICE_UID,
    petId: "community_waffles",
    ownerId: "community_waffles",
    ownerName: "Maya R.",
    name: "Waffles",
    breed: "Pembroke Welsh Corgi",
    ageYears: 2,
    size: "SMALL",
    energyLevel: "MODERATE",
    activities: ["Puppuccino", "Gentle Social"],
    bio: "Polite short-legged greeter.",
    vaccineVerified: true,
    spayedNeutered: true,
    leashFriendly: true,
    latitude: 37.7723,
    longitude: -122.4262,
    neighborhood: "Dolores Heights",
    avatarKey: "img_pet_corgi",
    compatibilityScore: 96,
    localStarter: true,
    preLikedUser: true,
    createdAt: now,
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("community_waffles").set(validFavorite)
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").get()
  );

  // Unauthenticated and cross-user reads/writes must fail
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("favorites").doc("community_waffles").delete()
  );

  // Mismatched petId / document ID must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("wrong_id").set(validFavorite)
  );

  // Owner can delete their own bookmark
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("community_waffles").delete()
  );
});

test("Activity logs: owner can log, query, and delete; invalid durations and cross-user access denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  const validLog = {
    userId: ALICE_UID,
    petId: "pet_alice_123",
    petName: "Sunny",
    dateKey: "2026-11-27",
    durationMinutes: 45,
    energyLevel: "HIGH_ENERGY",
    activityType: "Off-Leash Play",
    notes: "Played fetch with Waffles at the park!",
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("activity_logs").doc("log_1").set(validLog)
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("activity_logs").get()
  );

  // Invalid duration and malformed dateKey must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("activity_logs").doc("log_bad_dur").set({
      ...validLog,
      durationMinutes: 0,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("activity_logs").doc("log_bad_date").set({
      ...validLog,
      dateKey: "27-11-2026",
    })
  );

  // Unauthenticated and cross-user access denied
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("activity_logs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("activity_logs").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("activity_logs").doc("log_1").delete()
  );

  // Owner can delete their own log
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("activity_logs").doc("log_1").delete()
  );
});

test("Verified Pet vaccination documentation: valid doc fields succeed across collections and oversized doc name fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const validPet = {
    userId: ALICE_UID,
    name: "Sunny",
    breed: "Golden Retriever",
    age: 3,
    ageYears: 3,
    size: "LARGE",
    energyLevel: "MODERATE",
    activities: ["Fetch"],
    bio: "Friendly golden.",
    vaccineVerified: true,
    spayedNeutered: true,
    leashFriendly: true,
    latitude: 37.7685,
    longitude: -122.4216,
    neighborhood: "Mission Dolores",
    avatarKey: "img_pet_golden",
    vaccinationDocProvided: true,
    vaccinationDocName: "Sunny_Rabies_DHPP_2026.pdf",
    vaccinationDocUri: "content://com.example.docs/101",
    discoverable: true,
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pets").doc("pet_verified").set(validPet)
  );

  // Partial update to vaccinationDocName works
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pets").doc("pet_verified").update({
      vaccinationDocName: "Updated_Rabies_Cert_2026.pdf",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Oversized vaccinationDocName (>120 chars) must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("pets").doc("pet_bad_doc").set({
      ...validPet,
      vaccinationDocName: "x".repeat(121),
    })
  );

  // Verified pet flags in MatchRoom & Favorites succeed
  await assertSucceeds(
    aliceDb.collection("match_rooms").doc("room_verified_test").set({
      participantUids: [ALICE_UID],
      confirmedByUids: [ALICE_UID],
      mutualConfirmed: true,
      status: "confirmed",
      petAId: "pet_verified",
      petAName: "Sunny",
      petAOwnerId: ALICE_UID,
      petAOwnerName: "Alice",
      petAAvatarKey: "img_pet_golden",
      petAVerified: true,
      petBId: "community_waffles",
      petBName: "Waffles",
      petBOwnerId: "community_waffles",
      petBOwnerName: "Maya R.",
      petBAvatarKey: "img_pet_corgi",
      petBVerified: true,
      compatibilityScore: 96,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("community_waffles").set({
      userId: ALICE_UID,
      petId: "community_waffles",
      ownerId: "community_waffles",
      ownerName: "Maya R.",
      name: "Waffles",
      breed: "Pembroke Welsh Corgi",
      ageYears: 2,
      size: "SMALL",
      energyLevel: "MODERATE",
      activities: ["Puppuccino"],
      bio: "Polite short-legged greeter.",
      vaccineVerified: true,
      spayedNeutered: true,
      leashFriendly: true,
      latitude: 37.7723,
      longitude: -122.4262,
      neighborhood: "Dolores Heights",
      avatarKey: "img_pet_corgi",
      vaccinationDocProvided: true,
      vaccinationDocName: "Rabies & DHPP Certificate (2026)",
      compatibilityScore: 96,
      localStarter: true,
      preLikedUser: true,
      createdAt: now,
    })
  );
});

test("Favored play styles, pet birthdays, and in-chat meetup proposals (Pending -> Confirmed)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Pet profile with favoredPlayStyles and birthDate succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pets").doc("pet_bday").set({
      userId: ALICE_UID,
      name: "Sunny",
      breed: "Golden Retriever",
      age: 3,
      ageYears: 3,
      size: "LARGE",
      energyLevel: "MODERATE",
      activities: ["Fetch"],
      favoredPlayStyles: ["Fetch", "Chase", "Wrestling"],
      birthDate: "2023-11-27",
      bio: "Birthday pup who loves chase!",
      vaccineVerified: true,
      spayedNeutered: true,
      leashFriendly: true,
      latitude: 37.7685,
      longitude: -122.4216,
      neighborhood: "Mission Dolores",
      avatarKey: "img_pet_golden",
      discoverable: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Favorite pet with favoredPlayStyles and birthDate succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("fav_bday").set({
      userId: ALICE_UID,
      petId: "fav_bday",
      ownerId: BOB_UID,
      ownerName: "Bob",
      name: "Waffles",
      breed: "Pembroke Welsh Corgi",
      ageYears: 2,
      size: "SMALL",
      energyLevel: "MODERATE",
      activities: ["Fetch"],
      favoredPlayStyles: ["Fetch", "Chase"],
      birthDate: "2024-11-27",
      bio: "Loves birthday playdates!",
      vaccineVerified: true,
      spayedNeutered: true,
      leashFriendly: true,
      latitude: 37.77,
      longitude: -122.42,
      compatibilityScore: 95,
      localStarter: true,
      preLikedUser: true,
      createdAt: now,
    })
  );

  // Malformed birthDate fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("pets").doc("pet_bad_bday").set({
      userId: ALICE_UID,
      name: "Sunny",
      breed: "Golden Retriever",
      age: 3,
      ageYears: 3,
      size: "LARGE",
      energyLevel: "MODERATE",
      activities: ["Fetch"],
      favoredPlayStyles: ["Fetch"],
      birthDate: "11/27/2023",
      bio: "Bad date format",
      vaccineVerified: true,
      spayedNeutered: true,
      leashFriendly: true,
      latitude: 37.7685,
      longitude: -122.4216,
      discoverable: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Mutually confirmed match room for meetup proposal tests
  const roomId = "room_proposal_test";
  await assertSucceeds(
    aliceDb.collection("match_rooms").doc(roomId).set({
      participantUids: [ALICE_UID, BOB_UID],
      confirmedByUids: [ALICE_UID],
      mutualConfirmed: false,
      status: "pending",
      petAId: "pet_alice",
      petAName: "Sunny",
      petAOwnerId: ALICE_UID,
      petAOwnerName: "Alice",
      petAAvatarKey: "img_pet_golden",
      petBId: "pet_bob",
      petBName: "Waffles",
      petBOwnerId: BOB_UID,
      petBOwnerName: "Bob",
      petBAvatarKey: "img_pet_corgi",
      compatibilityScore: 95,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("match_rooms").doc(roomId).update({
      confirmedByUids: [ALICE_UID, BOB_UID],
      mutualConfirmed: true,
      status: "confirmed",
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  const proposalPayload = {
    roomId,
    participantUids: [ALICE_UID, BOB_UID],
    proposerId: ALICE_UID,
    proposerName: "Alice",
    parkId: "park_dolores_meadow",
    parkName: "Sunlit Meadow Dog Park",
    parkAddress: "South Lawn",
    parkLat: 37.7727,
    parkLng: -122.427,
    scheduledAtMillis: Date.now() + 86400000,
    activity: "Fetch",
    status: "pending",
    notes: "Bring a tennis ball!",
    createdAt: now,
    updatedAt: now,
  };

  // Alice creates a pending proposal
  await assertSucceeds(
    aliceDb.collection("match_rooms").doc(roomId).collection("meetup_proposals").doc("prop_1").set(proposalPayload)
  );

  // Alice cannot self-confirm her own proposal in a 2-user room
  await assertFails(
    aliceDb.collection("match_rooms").doc(roomId).collection("meetup_proposals").doc("prop_1").update({
      status: "confirmed",
      confirmedByUid: ALICE_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob can confirm Alice's pending proposal
  await assertSucceeds(
    bobDb.collection("match_rooms").doc(roomId).collection("meetup_proposals").doc("prop_1").update({
      status: "confirmed",
      confirmedByUid: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Non-participant Eve cannot read proposals
  await assertFails(
    eveDb
      .collection("match_rooms")
      .doc(roomId)
      .collection("meetup_proposals")
      .where("participantUids", "array-contains", EVE_UID)
      .get()
  );
});

test("Walk logs: owner create/list/update-notes/delete succeed; cross-user & empty routes denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 5000);
  const startedAt = Date.now() - 900000;
  const endedAt = Date.now() - 10000;

  const validWalkPayload = {
    userId: ALICE_UID,
    petId: "pet_alice",
    petName: "Sunny",
    dateKey: "2026-11-28",
    startedAtMillis: startedAt,
    endedAtMillis: endedAt,
    durationSeconds: 890,
    distanceMeters: 1245.5,
    routePoints: [
      { lat: 37.7685, lng: -122.4216, timestampMillis: startedAt },
      { lat: 37.7701, lng: -122.4232, timestampMillis: endedAt },
    ],
    notes: "Morning loop around Dolores Park",
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("walk_logs").doc("walk_1").set(validWalkPayload)
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("walk_logs").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("walk_logs").doc("walk_1").update({
      notes: "Great loose-leash heel today!",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Unauthenticated & cross-user access denied
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("walk_logs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("walk_logs").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("walk_logs").doc("walk_1").delete()
  );

  // Empty routePoints denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("walk_logs").doc("walk_empty").set({
      ...validWalkPayload,
      routePoints: [],
    })
  );

  // Owner delete succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("walk_logs").doc("walk_1").delete()
  );
});

test("Pay link: valid HTTPS links allowed across profile/pet/chat; non-HTTPS, javascript:, and cross-user writes denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // UserProfile with valid HTTPS payLink succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      neighborhood: "Mission Dolores",
      payLink: "https://buy.stripe.com/test_123abc",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Updating user payLink to another valid HTTPS URL succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      payLink: "https://paypal.me/alicepups",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Non-HTTPS or javascript: scheme must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      payLink: "http://paypal.me/alicepups",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      payLink: "javascript:alert(1)",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user update to Alice's payLink must fail
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      payLink: "https://paypal.me/bobhijack",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Confirmed MatchRoom with pay_link ChatMessage succeeds; pay_link without valid HTTPS link fails
  const roomId = "room_pay_link_test";
  await assertSucceeds(
    aliceDb.collection("match_rooms").doc(roomId).set({
      participantUids: [ALICE_UID, BOB_UID],
      confirmedByUids: [ALICE_UID],
      mutualConfirmed: false,
      status: "pending",
      petAId: "pet_alice",
      petAName: "Sunny",
      petAOwnerId: ALICE_UID,
      petAOwnerName: "Alice",
      petAAvatarKey: "img_pet_golden",
      petAPayLink: "https://paypal.me/alicepups",
      petBId: "pet_bob",
      petBName: "Waffles",
      petBOwnerId: BOB_UID,
      petBOwnerName: "Bob",
      petBAvatarKey: "img_pet_corgi",
      compatibilityScore: 94,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("match_rooms").doc(roomId).update({
      confirmedByUids: [ALICE_UID, BOB_UID],
      mutualConfirmed: true,
      status: "confirmed",
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("match_rooms").doc(roomId).collection("messages").doc("msg_pay_ok").set({
      roomId,
      senderId: ALICE_UID,
      senderName: "Alice",
      participantUids: [ALICE_UID, BOB_UID],
      text: "Here is my pay link for today's park coffee split!",
      messageType: "pay_link",
      payLink: "https://paypal.me/alicepups",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("match_rooms").doc(roomId).collection("messages").doc("msg_pay_missing").set({
      roomId,
      senderId: ALICE_UID,
      senderName: "Alice",
      participantUids: [ALICE_UID, BOB_UID],
      text: "Missing pay link",
      messageType: "pay_link",
      createdAt: new Date(Date.now() - 900),
    })
  );

  await assertFails(
    aliceDb.collection("match_rooms").doc(roomId).collection("messages").doc("msg_pay_http").set({
      roomId,
      senderId: ALICE_UID,
      senderName: "Alice",
      participantUids: [ALICE_UID, BOB_UID],
      text: "Insecure link",
      messageType: "pay_link",
      payLink: "http://evil.example.com/pay",
      createdAt: new Date(Date.now() - 800),
    })
  );
});

