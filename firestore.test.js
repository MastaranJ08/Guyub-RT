const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_001";
const ADMIN_EMAIL = "oktafianjayawinatajesson@gmail.com";
const WARGA_ALICE = "warga_alice";
const WARGA_BOB = "warga_bob";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(offsetMs = 5000) {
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("residents").doc(WARGA_ALICE).get());
  await assertFails(unauthDb.collection("events").where("communityId", "==", "rt10").where("published", "==", true).get());
  await assertFails(unauthDb.collection("broadcasts").where("communityId", "==", "rt10").where("published", "==", true).get());
  await assertFails(unauthDb.collection("letter_requests").where("userId", "==", WARGA_ALICE).get());
});

test("Email spoofing attack without email_verified is denied admin privileges", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofDb.collection("broadcasts").doc("b1").set({
      communityId: "rt10",
      published: true,
      title: "Fake Broadcast",
      message: "Should be blocked",
      priority: "darurat",
      category: "umum",
      authorName: "Spoofer",
      createdByUid: "spoof_uid",
      createdAt: pastTime(),
    })
  );
});

test("Bootstrap admin can register admin doc, publish events/meetings/broadcasts/patrols", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    adminDb.collection("admins").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      email: ADMIN_EMAIL,
      displayName: "Ketua Karang Taruna",
      roleTitle: "Ketua Karang Taruna",
      createdAt: pastTime(),
    })
  );

  await assertSucceeds(
    adminDb.collection("events").doc("ev_1").set({
      communityId: "rt10",
      published: true,
      title: "Kerja Bakti Saluran Air",
      description: "Membersihkan selokan blok A dan B",
      category: "kerja_bakti",
      eventDateMillis: Date.now() + 86400000,
      timeLabel: "07:00 - 10:00 WIB",
      location: "Lapangan RT 10",
      picName: "Karang Taruna",
      createdByUid: ADMIN_UID,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  await assertSucceeds(
    adminDb.collection("meetings").doc("mtg_1").set({
      communityId: "rt10",
      published: true,
      title: "Rapat Bulanan RT 10",
      meetingType: "bulanan",
      meetingDateMillis: Date.now(),
      location: "Balai Warga RT 10",
      attendeesCount: 28,
      agendaSummary: "Koordinasi kerja bakti dan pos ronda",
      decisions: "Jadwal kerja bakti disepakati setiap Minggu kedua",
      actionItems: "Karang Taruna menyiapkan perlengkapan kebersihan",
      notulisName: "Sekretaris RT",
      createdByUid: ADMIN_UID,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  await assertSucceeds(
    adminDb.collection("broadcasts").doc("bc_1").set({
      communityId: "rt10",
      published: true,
      title: "Kerja Bakti Minggu Ini",
      message: "Mohon hadir membawa sapu dan cangkul pukul 07.00",
      priority: "penting",
      category: "kerja_bakti",
      authorName: "Pengurus RT 10",
      createdByUid: ADMIN_UID,
      createdAt: pastTime(),
    })
  );

  await assertSucceeds(
    adminDb.collection("patrols").doc("pat_1").set({
      communityId: "rt10",
      published: true,
      dayLabel: "Sabtu Malam",
      shiftTime: "22:00 - 04:00 WIB",
      leaderName: "Budi Santoso",
      membersSummary: "Regu 1: Blok A1 - A8",
      postLocation: "Poskamling Utama",
      createdByUid: ADMIN_UID,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
});

test("Resident identity verification: creates pending only, cannot self-verify or read PII of other residents", async () => {
  const aliceDb = testEnv.authenticatedContext(WARGA_ALICE, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(WARGA_BOB, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Reject self-verification on create
  await assertFails(
    aliceDb.collection("residents").doc(WARGA_ALICE).set({
      userId: WARGA_ALICE,
      fullName: "Alice Pratama",
      email: "alice@example.com",
      nik: "3171234567890001",
      kkNumber: "3171234567890099",
      houseBlock: "Blok A No. 3",
      phone: "081234567890",
      orgRole: "warga",
      verificationStatus: "verified",
      communityId: "rt10",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Reject ghost field / @DocumentId id field
  await assertFails(
    aliceDb.collection("residents").doc(WARGA_ALICE).set({
      id: WARGA_ALICE,
      userId: WARGA_ALICE,
      fullName: "Alice Pratama",
      email: "alice@example.com",
      nik: "3171234567890001",
      kkNumber: "3171234567890099",
      houseBlock: "Blok A No. 3",
      phone: "081234567890",
      orgRole: "warga",
      verificationStatus: "pending",
      communityId: "rt10",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Valid resident pending submission with detailed profile fields
  await assertSucceeds(
    aliceDb.collection("residents").doc(WARGA_ALICE).set({
      userId: WARGA_ALICE,
      fullName: "Alice Pratama",
      email: "alice@example.com",
      nik: "3171234567890001",
      kkNumber: "3171234567890099",
      houseBlock: "Blok A",
      streetAddress: "Jl. Melati Gang 2 RT 10",
      houseNumber: "No. 3",
      occupancyStatus: "Milik Sendiri",
      occupation: "Karyawan Swasta",
      familyCount: 4,
      phone: "081234567890",
      orgRole: "karang_taruna",
      verificationStatus: "pending",
      ktpPhotoBase64: "ZHVtbXlfa3RwX2Jhc2U2NA==",
      communityId: "rt10",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Bob cannot read Alice's PII or list all residents
  await assertFails(bobDb.collection("residents").doc(WARGA_ALICE).get());
  await assertFails(bobDb.collection("residents").get());

  // Alice cannot self-approve
  await assertFails(
    aliceDb.collection("residents").doc(WARGA_ALICE).update({
      verificationStatus: "verified",
      updatedAt: pastTime(1000),
    })
  );

  // Admin approves Alice
  await assertSucceeds(
    adminDb.collection("residents").doc(WARGA_ALICE).update({
      verificationStatus: "verified",
      verifiedBy: "Ketua RT 10",
      updatedAt: pastTime(1000),
    })
  );

  // Verified Alice can update her address, phone, occupation, and family count
  await assertSucceeds(
    aliceDb.collection("residents").doc(WARGA_ALICE).update({
      houseBlock: "Blok A",
      streetAddress: "Jl. Melati Gang 2 RT 10",
      houseNumber: "No. 3A",
      occupancyStatus: "Milik Sendiri",
      occupation: "Wiraswasta",
      familyCount: 4,
      phone: "081234567891",
      updatedAt: pastTime(500),
    })
  );
});

test("Letter requests require verified resident status and admin-only approval", async () => {
  const aliceDb = testEnv.authenticatedContext(WARGA_ALICE, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(WARGA_BOB, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Seed unverified Bob and verified Alice
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("residents").doc(WARGA_BOB).set({
      userId: WARGA_BOB,
      fullName: "Bob Wijaya",
      email: "bob@example.com",
      nik: "3171234567890002",
      kkNumber: "3171234567890088",
      houseBlock: "Blok B No. 7",
      phone: "081299998888",
      orgRole: "warga",
      verificationStatus: "pending",
      communityId: "rt10",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    });
    await db.collection("residents").doc(WARGA_ALICE).set({
      userId: WARGA_ALICE,
      fullName: "Alice Pratama",
      email: "alice@example.com",
      nik: "3171234567890001",
      kkNumber: "3171234567890099",
      houseBlock: "Blok A No. 3",
      phone: "081234567890",
      orgRole: "warga",
      verificationStatus: "verified",
      communityId: "rt10",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    });
  });

  // Unverified Bob cannot submit letter request
  await assertFails(
    bobDb.collection("letter_requests").doc("req_bob").set({
      userId: WARGA_BOB,
      residentName: "Bob Wijaya",
      houseBlock: "Blok B No. 7",
      letterType: "Domisili",
      purpose: "Pengurusan rekening bank baru",
      status: "pending",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Verified Alice can submit letter request
  await assertSucceeds(
    aliceDb.collection("letter_requests").doc("req_alice").set({
      userId: WARGA_ALICE,
      residentName: "Alice Pratama",
      houseBlock: "Blok A No. 3",
      letterType: "Domisili",
      purpose: "Persyaratan administrasi pekerjaan",
      status: "pending",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Alice cannot approve her own letter
  await assertFails(
    aliceDb.collection("letter_requests").doc("req_alice").update({
      status: "approved",
      letterNumber: "010/RT10/XII/2026",
      updatedAt: pastTime(1000),
    })
  );

  // Admin approves Alice's letter
  await assertSucceeds(
    adminDb.collection("letter_requests").doc("req_alice").update({
      status: "approved",
      letterNumber: "010/RT10/XII/2026",
      adminNote: "Disetujui pengurus RT 10",
      reviewedBy: "Ketua RT 10",
      updatedAt: pastTime(1000),
    })
  );

  // Filtered query succeeds, unfiltered query fails for resident
  await assertSucceeds(aliceDb.collection("letter_requests").where("userId", "==", WARGA_ALICE).get());
  await assertFails(aliceDb.collection("letter_requests").get());
});

test("Event RSVP and citizen reports enforce ownership and query filters", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("events").doc("ev_1").set({
      communityId: "rt10",
      published: true,
      title: "Kerja Bakti",
      description: "Gotong royong",
      category: "kerja_bakti",
      eventDateMillis: Date.now() + 3600000,
      timeLabel: "07:00",
      location: "Balai",
      picName: "Karang Taruna",
      createdByUid: ADMIN_UID,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(WARGA_ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(WARGA_BOB).firestore();

  // RSVP against existing event succeeds
  await assertSucceeds(
    aliceDb.collection("event_rsvps").doc(`ev_1_${WARGA_ALICE}`).set({
      eventId: "ev_1",
      userId: WARGA_ALICE,
      residentName: "Alice Pratama",
      communityId: "rt10",
      status: "hadir",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Bob cannot hijack Alice's RSVP
  await assertFails(
    bobDb.collection("event_rsvps").doc(`ev_1_${WARGA_ALICE}`).update({
      status: "izin",
      updatedAt: pastTime(1000),
    })
  );

  // Citizen report create + filtered list
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      communityId: "rt10",
      userId: WARGA_ALICE,
      authorName: "Alice Pratama",
      houseBlock: "Blok A No. 3",
      category: "Fasilitas",
      title: "Lampu gang mati",
      description: "Lampu penerangan gang 2 mati sejak kemarin malam",
      location: "Gang 2 Blok A",
      status: "baru",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  await assertSucceeds(aliceDb.collection("reports").where("communityId", "==", "rt10").get());
  await assertFails(aliceDb.collection("reports").get());

  // Reject future timestamp poisoning
  await assertFails(
    aliceDb.collection("reports").doc("rep_future").set({
      communityId: "rt10",
      userId: WARGA_ALICE,
      authorName: "Alice Pratama",
      houseBlock: "Blok A No. 3",
      category: "Fasilitas",
      title: "Future report",
      description: "Future timestamp should be rejected by rules",
      location: "Blok A",
      status: "baru",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Community settings, patrol check-ins, and Pemuda features enforce verified access and ownership", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(WARGA_ALICE, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(WARGA_BOB, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();

  // Seed verified Alice (Pemuda), unverified Bob, and patrol_1
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("residents").doc(WARGA_ALICE).set({
      userId: WARGA_ALICE,
      fullName: "Alice Pratama",
      email: "alice@example.com",
      nik: "3171234567890001",
      kkNumber: "3171234567890099",
      houseBlock: "Blok A",
      phone: "081234567890",
      orgRole: "karang_taruna",
      verificationStatus: "verified",
      communityId: "rt10",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    });
    await db.collection("residents").doc(WARGA_BOB).set({
      userId: WARGA_BOB,
      fullName: "Bob Wijaya",
      email: "bob@example.com",
      nik: "3171234567890002",
      kkNumber: "3171234567890088",
      houseBlock: "Blok B",
      phone: "081299998888",
      orgRole: "karang_taruna",
      verificationStatus: "pending",
      communityId: "rt10",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    });
    await db.collection("patrols").doc("pat_1").set({
      communityId: "rt10",
      published: true,
      dayLabel: "Sabtu Malam",
      shiftTime: "22:00 - 04:00 WIB",
      leaderName: "Budi",
      membersSummary: "Regu Pemuda",
      postLocation: "Poskamling RT 10",
      createdByUid: ADMIN_UID,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    });
  });

  // Only admin can create/update community_settings/rt10
  await assertFails(
    aliceDb.collection("community_settings").doc("rt10").set({
      communityId: "rt10",
      ketuaRtTitle: "Ketua RT 10",
      ketuaRtName: "Hacker",
      ketuaRtPhone: "0811111111",
      ketuaRtNote: "Note",
      karangTarunaTitle: "Karang Taruna",
      karangTarunaName: "Hacker",
      karangTarunaPhone: "0822222222",
      karangTarunaNote: "Note",
      updatedBy: "Alice",
      updatedAt: pastTime(),
    })
  );
  await assertSucceeds(
    adminDb.collection("community_settings").doc("rt10").set({
      communityId: "rt10",
      ketuaRtTitle: "Ketua RT 10",
      ketuaRtName: "Pak H. Ahmad",
      ketuaRtPhone: "0812-1010-0010",
      ketuaRtNote: "Koordinasi warga",
      karangTarunaTitle: "Karang Taruna (Pemuda) RT 10",
      karangTarunaName: "Raka Putra",
      karangTarunaPhone: "0813-1010-2026",
      karangTarunaNote: "Kerja bakti & pemuda",
      updatedBy: "Ketua Karang Taruna",
      updatedAt: pastTime(),
    })
  );
  await assertSucceeds(aliceDb.collection("community_settings").doc("rt10").get());

  // Patrol check-in succeeds for signed-in user referencing valid patrol
  await assertSucceeds(
    aliceDb.collection("patrol_checkins").doc("chk_1").set({
      communityId: "rt10",
      patrolId: "pat_1",
      dayLabel: "Sabtu Malam",
      userId: WARGA_ALICE,
      residentName: "Alice Pratama",
      note: "Hadir di poskamling",
      createdAt: pastTime(),
    })
  );

  // Youth task: verified Alice creates, unverified Bob fails; Alice claims and completes
  await assertFails(
    bobDb.collection("youth_tasks").doc("tsk_fail").set({
      communityId: "rt10",
      title: "Siapkan Sapu",
      eventTitle: "Kerja Bakti",
      division: "Perlengkapan",
      description: "Bawa 5 sapu lidi",
      status: "terbuka",
      createdByUid: WARGA_BOB,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("youth_tasks").doc("tsk_1").set({
      communityId: "rt10",
      title: "Siapkan Tenda & Sapu",
      eventTitle: "Kerja Bakti Minggu",
      division: "Perlengkapan",
      description: "Siapkan peralatan di balai warga",
      status: "terbuka",
      createdByUid: WARGA_ALICE,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("youth_tasks").doc("tsk_1").update({
      status: "dikerjakan",
      assigneeUid: WARGA_ALICE,
      assigneeName: "Alice Pratama",
      updatedAt: pastTime(1000),
    })
  );

  // Youth gallery: verified Alice uploads photo
  await assertSucceeds(
    aliceDb.collection("youth_galleries").doc("gal_1").set({
      communityId: "rt10",
      title: "Kerja Bakti Blok A",
      caption: "Pembersihan saluran air bersama pemuda",
      category: "Kerja Bakti",
      activityDateLabel: "05 Des 2026",
      photoBase64: "ZHVtbXlfcGhvdG9fYmFzZTY0",
      uploaderUid: WARGA_ALICE,
      uploaderName: "Alice Pratama",
      createdAt: pastTime(),
    })
  );

  // Youth inventory: admin creates item, Alice borrows and returns, Bob cannot steal/return Alice's item
  await assertSucceeds(
    adminDb.collection("youth_inventories").doc("inv_1").set({
      communityId: "rt10",
      name: "Tenda Dome Karang Taruna",
      quantity: 2,
      condition: "Baik",
      status: "tersedia",
      createdByUid: ADMIN_UID,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("youth_inventories").doc("inv_1").update({
      status: "dipinjam",
      borrowerUid: WARGA_ALICE,
      borrowerName: "Alice Pratama",
      borrowNote: "Untuk acara kerja bakti",
      updatedAt: pastTime(1000),
    })
  );
  await assertFails(
    bobDb.collection("youth_inventories").doc("inv_1").update({
      status: "tersedia",
      borrowerUid: "",
      borrowerName: "",
      borrowNote: "",
      updatedAt: pastTime(500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("youth_inventories").doc("inv_1").update({
      status: "tersedia",
      borrowerUid: "",
      borrowerName: "",
      borrowNote: "",
      updatedAt: pastTime(500),
    })
  );

  // Youth poll & per-user vote
  await assertSucceeds(
    adminDb.collection("youth_polls").doc("poll_1").set({
      communityId: "rt10",
      question: "Jadwal kerja bakti pemuda bulan ini?",
      optionA: "Minggu Pagi 07:00",
      optionB: "Sabtu Sore 16:00",
      optionC: "Minggu Sore 16:00",
      active: true,
      authorName: "Ketua Karang Taruna",
      createdByUid: ADMIN_UID,
      createdAt: pastTime(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("youth_poll_votes").doc(`poll_1_${WARGA_ALICE}`).set({
      communityId: "rt10",
      pollId: "poll_1",
      userId: WARGA_ALICE,
      voterName: "Alice Pratama",
      selectedOption: "A",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
  // Deterministic vote doc ID tampering rejected
  await assertFails(
    bobDb.collection("youth_poll_votes").doc(`poll_1_${WARGA_ALICE}`).set({
      communityId: "rt10",
      pollId: "poll_1",
      userId: WARGA_BOB,
      voterName: "Bob",
      selectedOption: "B",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
});

test("Admin leadership roles, activity logs, broadcast edit, and extended settings", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(WARGA_ALICE, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  // Normal resident cannot self-assign ketua_pemuda or ketua_rt
  await assertFails(
    aliceDb.collection("residents").doc(WARGA_ALICE).set({
      userId: WARGA_ALICE,
      fullName: "Alice Pratama",
      email: "alice@example.com",
      nik: "3171234567890001",
      kkNumber: "3171234567890099",
      houseBlock: "Blok A",
      phone: "081234567890",
      orgRole: "ketua_pemuda",
      verificationStatus: "pending",
      communityId: "rt10",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Seed verified Alice + admin record for bootstrap
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      email: ADMIN_EMAIL,
      displayName: "Admin Utama",
      roleTitle: "Admin Utama RT 10",
      createdAt: pastTime(),
    });
    await db.collection("residents").doc(WARGA_ALICE).set({
      userId: WARGA_ALICE,
      fullName: "Alice Pratama",
      email: "alice@example.com",
      nik: "3171234567890001",
      kkNumber: "3171234567890099",
      houseBlock: "Blok A",
      phone: "081234567890",
      orgRole: "karang_taruna",
      verificationStatus: "verified",
      communityId: "rt10",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    });
  });

  // Admin promotes Alice to Ketua Pemuda and adds admin record
  await assertSucceeds(
    adminDb.collection("residents").doc(WARGA_ALICE).update({
      orgRole: "ketua_pemuda",
      updatedAt: pastTime(1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("admins").doc(WARGA_ALICE).set({
      uid: WARGA_ALICE,
      email: "alice@example.com",
      displayName: "Alice Pratama",
      roleTitle: "Ketua Pemuda",
      createdAt: pastTime(1000),
    })
  );

  // Appointed admin can list admins, but cannot delete bootstrap admin
  await assertSucceeds(aliceDb.collection("admins").get());
  await assertFails(aliceDb.collection("admins").doc(ADMIN_UID).delete());

  // Admin can revoke Alice's admin access
  await assertSucceeds(adminDb.collection("admins").doc(WARGA_ALICE).delete());

  // Extended community settings update & activity log create/list
  await assertSucceeds(
    adminDb.collection("community_settings").doc("rt10").set({
      communityId: "rt10",
      ketuaRtTitle: "Ketua RT 10",
      ketuaRtName: "Pak H. Ahmad",
      ketuaRtPhone: "0812-1010-0010",
      ketuaRtNote: "Koordinasi warga",
      karangTarunaTitle: "Karang Taruna RT 10",
      karangTarunaName: "Alice Pratama",
      karangTarunaPhone: "0813-1010-2026",
      karangTarunaNote: "Kegiatan pemuda",
      rtIdentityTitle: "RT 10 / RW 03 Kelurahan Harmoni",
      secretariatAddress: "Balai Warga Blok A No. 1",
      pinnedAnnouncement: "Kerja bakti akbar Minggu pukul 07.00 WIB!",
      requireVerifiedForReport: true,
      updatedBy: "Admin Utama",
      updatedAt: pastTime(500),
    })
  );

  await assertSucceeds(
    adminDb.collection("activity_logs").doc("log_1").set({
      communityId: "rt10",
      actorUid: ADMIN_UID,
      actorName: "Admin Utama",
      actorRole: "Admin Utama RT 10",
      actionType: "Pengaturan RT",
      summary: "Memperbarui identitas RT 10 dan pengumuman tersemat",
      createdAt: pastTime(500),
    })
  );
  await assertSucceeds(adminDb.collection("activity_logs").where("communityId", "==", "rt10").get());
  await assertFails(aliceDb.collection("activity_logs").where("communityId", "==", "rt10").get());

  // Broadcast update by admin succeeds
  await assertSucceeds(
    adminDb.collection("broadcasts").doc("bc_edit").set({
      communityId: "rt10",
      published: true,
      title: "Info Awal",
      message: "Pesan awal",
      priority: "info",
      category: "umum",
      authorName: "Admin Utama",
      createdByUid: ADMIN_UID,
      createdAt: pastTime(1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("broadcasts").doc("bc_edit").update({
      title: "Info Diperbarui",
      message: "Pesan telah diperbarui admin",
      priority: "penting",
      category: "umum",
      published: true,
    })
  );
});


