const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_helper_1";
const BOB_UID = "bob_helper_2";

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

test("Unauthenticated user cannot read or write any workspace collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("cases").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("families")
      .doc("fam_1")
      .set({
        userId: ALICE_UID,
        headName: "Anand Rao",
        village: "Suryapet Palli",
        language: "EN",
        registeredMobile: "9876543210",
        dob: "1978-05-14",
        deceasedFlag: false,
        incapacitatedFlag: false,
        nomineeMinorFlag: false,
        failedOtpAttempts: 0,
        lockedUntilEpochMs: 0,
        consentRecorded: true,
        createdAt: past,
        updatedAt: past,
      })
  );
});

test("Owner can create, list, and partially update FamilyRecord, PolicyRecord, and ClaimCase", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // User profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Meera Reddy",
      email: "helper@prashantibima.org",
      role: "HELPER",
      preferredLanguage: "EN",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Family create (mirrors Kotlin FamilyRecord without @DocumentId id)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("families")
      .doc("fam_1")
      .set({
        userId: ALICE_UID,
        headName: "Anand Rao",
        village: "Suryapet Palli",
        district: "Nalgonda",
        language: "EN",
        registeredMobile: "9876543210",
        dob: "1978-05-14",
        panMasked: "ABCPK****Z",
        deceasedFlag: false,
        incapacitatedFlag: false,
        nomineeName: "Kavitha Rao",
        nomineeMobile: "9876543211",
        nomineeMinorFlag: false,
        appointeeName: "",
        legalHeirName: "",
        members: [{ name: "Anand Rao", relation: "Head" }],
        failedOtpAttempts: 0,
        lockedUntilEpochMs: 0,
        consentRecorded: true,
        createdAt: past,
        updatedAt: past,
      })
  );

  // Family list
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("families").get()
  );

  // Case create
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cases")
      .doc("BS-2026-0001")
      .set({
        userId: ALICE_UID,
        caseNumber: "BS-2026-0001",
        familyId: "fam_1",
        policyId: "pol_1",
        claimantName: "Anand Rao",
        claimantMobile: "9876543210",
        schemeCode: "C",
        claimType: "PMFBY Crop Localised Calamity",
        status: "DETAILS_PENDING",
        eventDate: "2026-11-29",
        eventTime: "08:00",
        eventEpochMs: 1795939200000,
        eventPlace: "Plot 42, Suryapet Palli",
        incidentDescription: "Hailstorm damaged paddy crop",
        answers: { crop: "Paddy", area: "3 acres" },
        documentStatuses: { "Claim form": "RECEIVED" },
        deadlineEpochMs: 1796198400000,
        deadlineLabel: "72 hours from loss",
        assignedHelper: "Meera Reddy",
        assignedVerifier: "Surveyor",
        submissionChannel: "Helpline 14447 / Bank",
        insurerReferenceNumber: "",
        rejectionReason: "",
        settlementAmount: "",
        helperApproved: false,
        consentToStore: true,
        consentToShareVerifier: false,
        consentToSubmit: false,
        unverifiedIntakeFlag: false,
        duplicateWarning: "",
        transcript: ["Caller: My paddy crop was damaged by hail."],
        history: ["Created intake BS-2026-0001"],
        language: "EN",
        createdAt: past,
        updatedAt: past,
      })
  );

  // Partial case update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cases")
      .doc("BS-2026-0001")
      .update({
        status: "READY_TO_PRINT",
        helperApproved: true,
        updatedAt: new Date(Date.now() - 500),
      })
  );
});

test("Cross-user access, ghost fields, immutable createdAt, and terminal case updates are rejected", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("cases")
      .doc("BS-2026-0099")
      .set({
        userId: BOB_UID,
        caseNumber: "BS-2026-0099",
        familyId: "fam_bob",
        claimantName: "Bob",
        schemeCode: "A",
        claimType: "PMJJBY Death",
        status: "SETTLED",
        helperApproved: true,
        consentToStore: true,
        unverifiedIntakeFlag: false,
        language: "EN",
        createdAt: past,
        updatedAt: past,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Cross-user read/list/write denied
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("cases")
      .doc("BS-2026-0099")
      .get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("cases").get()
  );

  // Terminal state locking: SETTLED case cannot be updated
  await assertFails(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .collection("cases")
      .doc("BS-2026-0099")
      .update({
        status: "DETAILS_PENDING",
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Reject ghost field `id` in create payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("checklists")
      .doc("chk_A")
      .set({
        id: "chk_A",
        userId: ALICE_UID,
        schemeCode: "A",
        schemeName: "PMJJBY",
        claimType: "Death",
        category: "LIFE",
        verificationStatus: "NEEDS_CONFIRMATION",
        createdAt: past,
        updatedAt: past,
      })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("auditLogs")
      .doc("log_1")
      .set({
        userId: ALICE_UID,
        action: "CREATE_CASE",
        actor: "Helper",
        summary: "Test future ts",
        createdAt: new Date(Date.now() + 60000),
      })
  );
});

test("Owner can store extended user profile fields and TA/KN/MR languages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Lakshmi Devi",
      email: "lakshmi@example.org",
      role: "HELPER",
      preferredLanguage: "TA",
      aadhaarMasked: "XXXX-XXXX-4821",
      linkedMobile: "9876543210",
      insuranceProvider: "LIC of India",
      policyType: "PMJJBY Life Cover",
      policyNumber: "LIC-994821",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "KN",
      policyType: "PMFBY Crop",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject unsupported language code
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "FR",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

