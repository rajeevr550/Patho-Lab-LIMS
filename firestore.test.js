const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_alice";
const ADMIN_EMAIL = "alice@patholab.in";
const PHLEB_UID = "phleb_bob";
const PHLEB_EMAIL = "bob@patholab.in";
const PATHO_UID = "patho_carol";
const PATHO_EMAIL = "carol@patholab.in";
const OUTSIDER_UID = "outsider_eve";
const OUTSIDER_EMAIL = "eve@other.in";
const LAB_ID = "lab_main_1";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function tsNow() {
  return new Date(Date.now() - 1000);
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

async function seedLabWithRoles() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const now = tsNow();
    const members = [ADMIN_UID, PHLEB_UID, PATHO_UID];
    await db.collection("labs").doc(LAB_ID).set({
      ownerUid: ADMIN_UID,
      memberUids: members,
      labName: "Diagnostic & Pathology Center",
      address: "124 Medical Plaza",
      phone: "9811045210",
      registrationNo: "REG-2026-01",
      defaultCollectionCenter: "Main Center",
      pathologistName: "Dr. Carol",
      pathologistDegree: "MD (Pathology)",
      technicianName: "Bob",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("labs").doc(LAB_ID).collection("staff").doc(ADMIN_UID).set({
      userId: ADMIN_UID, labId: LAB_ID, memberUids: members,
      email: ADMIN_EMAIL, displayName: "Alice", role: "ADMIN", active: true,
      createdAt: now, updatedAt: now,
    });
    await db.collection("labs").doc(LAB_ID).collection("staff").doc(PHLEB_UID).set({
      userId: PHLEB_UID, labId: LAB_ID, memberUids: members,
      email: PHLEB_EMAIL, displayName: "Bob", role: "PHLEBOTOMIST", active: true,
      createdAt: now, updatedAt: now,
    });
    await db.collection("labs").doc(LAB_ID).collection("staff").doc(PATHO_UID).set({
      userId: PATHO_UID, labId: LAB_ID, memberUids: members,
      email: PATHO_EMAIL, displayName: "Carol", role: "PATHOLOGIST", active: true,
      createdAt: now, updatedAt: now,
    });
  });
}

test("Unauthenticated users are blocked from all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("labs").where("memberUids", "array-contains", ADMIN_UID).get());
  await assertFails(unauthDb.collection("user_memberships").doc(ADMIN_UID).get());
  await assertFails(unauthDb.collection("lab_invites").where("inviteEmail", "==", ADMIN_EMAIL).get());
});

test("Lab Admin creates workspace, staff self-record, and filtered queries succeed", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = tsNow();

  await assertSucceeds(
    adminDb.collection("labs").doc(LAB_ID).set({
      ownerUid: ADMIN_UID,
      memberUids: [ADMIN_UID],
      labName: "Diagnostic & Pathology Center",
      address: "124 Medical Plaza",
      phone: "9811045210",
      registrationNo: "REG-2026-01",
      defaultCollectionCenter: "Main Center",
      pathologistName: "Dr. Carol",
      pathologistDegree: "MD",
      technicianName: "Raj",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("labs").doc(LAB_ID).collection("staff").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      labId: LAB_ID,
      memberUids: [ADMIN_UID],
      email: ADMIN_EMAIL,
      displayName: "Alice",
      role: "ADMIN",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("user_memberships").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      activeLabId: LAB_ID,
      email: ADMIN_EMAIL,
      displayName: "Alice",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered query matches rule
  await assertSucceeds(adminDb.collection("labs").where("memberUids", "array-contains", ADMIN_UID).get());
  // Unfiltered list fails
  await assertFails(adminDb.collection("labs").get());
});

test("Invite-based staff onboarding verifies email and prevents role escalation", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const phlebDb = testEnv.authenticatedContext(PHLEB_UID, { email: PHLEB_EMAIL, email_verified: true }).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID, { email: OUTSIDER_EMAIL, email_verified: true }).firestore();
  const now = tsNow();

  await adminDb.collection("labs").doc(LAB_ID).set({
    ownerUid: ADMIN_UID,
    memberUids: [ADMIN_UID],
    labName: "Diagnostic & Pathology Center",
    address: "124 Medical Plaza",
    phone: "9811045210",
    registrationNo: "REG-2026-01",
    defaultCollectionCenter: "Main Center",
    pathologistName: "Dr. Carol",
    pathologistDegree: "MD",
    technicianName: "Raj",
    createdAt: now,
    updatedAt: now,
  });
  await adminDb.collection("labs").doc(LAB_ID).collection("staff").doc(ADMIN_UID).set({
    userId: ADMIN_UID, labId: LAB_ID, memberUids: [ADMIN_UID],
    email: ADMIN_EMAIL, displayName: "Alice", role: "ADMIN", active: true,
    createdAt: now, updatedAt: now,
  });

  // Admin creates invite for Bob as PHLEBOTOMIST
  await assertSucceeds(
    adminDb.collection("lab_invites").doc("inv_bob").set({
      labId: LAB_ID,
      labName: "Diagnostic & Pathology Center",
      inviteEmail: PHLEB_EMAIL,
      role: "PHLEBOTOMIST",
      invitedByUid: ADMIN_UID,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Outsider cannot read Bob's invite or join lab
  await assertFails(outsiderDb.collection("lab_invites").doc("inv_bob").get());
  await assertFails(
    outsiderDb.collection("labs").doc(LAB_ID).update({
      memberUids: [ADMIN_UID, OUTSIDER_UID],
      lastAcceptedInviteId: "inv_bob",
      updatedAt: tsNow(),
    })
  );

  // Bob reads his invite and joins
  await assertSucceeds(phlebDb.collection("lab_invites").where("inviteEmail", "==", PHLEB_EMAIL).get());
  await assertSucceeds(
    phlebDb.collection("labs").doc(LAB_ID).update({
      memberUids: [ADMIN_UID, PHLEB_UID],
      lastAcceptedInviteId: "inv_bob",
      updatedAt: tsNow(),
    })
  );

  // Bob cannot self-escalate to ADMIN (invite role is PHLEBOTOMIST)
  await assertFails(
    phlebDb.collection("labs").doc(LAB_ID).collection("staff").doc(PHLEB_UID).set({
      userId: PHLEB_UID, labId: LAB_ID, memberUids: [ADMIN_UID, PHLEB_UID],
      email: PHLEB_EMAIL, displayName: "Bob", role: "ADMIN", active: true,
      createdAt: now, updatedAt: now,
    })
  );

  // Bob creates his PHLEBOTOMIST staff record
  await assertSucceeds(
    phlebDb.collection("labs").doc(LAB_ID).collection("staff").doc(PHLEB_UID).set({
      userId: PHLEB_UID, labId: LAB_ID, memberUids: [ADMIN_UID, PHLEB_UID],
      email: PHLEB_EMAIL, displayName: "Bob", role: "PHLEBOTOMIST", active: true,
      createdAt: now, updatedAt: now,
    })
  );

  // Mark invite ACCEPTED
  await assertSucceeds(
    phlebDb.collection("lab_invites").doc("inv_bob").update({
      status: "ACCEPTED",
      updatedAt: tsNow(),
    })
  );
});

test("RBAC enforces role permissions on orders and test results", async () => {
  await seedLabWithRoles();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const phlebDb = testEnv.authenticatedContext(PHLEB_UID, { email: PHLEB_EMAIL, email_verified: true }).firestore();
  const pathoDb = testEnv.authenticatedContext(PATHO_UID, { email: PATHO_EMAIL, email_verified: true }).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID, { email: OUTSIDER_EMAIL, email_verified: true }).firestore();
  const members = [ADMIN_UID, PHLEB_UID, PATHO_UID];
  const now = tsNow();

  const orderPayload = {
    memberUids: members,
    sampleId: "LAB-2026-1001",
    patientId: "pat_1",
    patientName: "Rohan",
    patientAge: 34,
    patientGender: "MALE",
    patientMobile: "9876543210",
    doctorName: "Self",
    collectionCenter: "Main Center",
    collectionType: "WALK_IN",
    status: "REGISTERED",
    statusTimestampsJson: "{}",
    selectedTestsJson: "[]",
    subtotal: 350,
    discountType: "AMOUNT",
    discountValue: 0,
    netPayable: 350,
    amountPaid: 350,
    balanceDue: 0,
    paymentMode: "CASH",
    createdAtMillis: 1700000000000,
    updatedAtMillis: 1700000000000,
    createdAt: now,
    updatedAt: now,
  };

  // Phlebotomist cannot create billing orders
  await assertFails(phlebDb.collection("labs").doc(LAB_ID).collection("orders").doc("ord_1").set(orderPayload));

  // Admin creates order
  await assertSucceeds(adminDb.collection("labs").doc(LAB_ID).collection("orders").doc("ord_1").set(orderPayload));

  // Phlebotomist can move order to SAMPLE_COLLECTED
  await assertSucceeds(
    phlebDb.collection("labs").doc(LAB_ID).collection("orders").doc("ord_1").update({
      status: "SAMPLE_COLLECTED",
      statusTimestampsJson: "{\"SAMPLE_COLLECTED\":1700000001000}",
      updatedAtMillis: 1700000001000,
      updatedAt: tsNow(),
    })
  );

  // Phlebotomist cannot alter billing amountPaid
  await assertFails(
    phlebDb.collection("labs").doc(LAB_ID).collection("orders").doc("ord_1").update({
      amountPaid: 0,
      updatedAt: tsNow(),
    })
  );

  // Phlebotomist cannot enter test results
  const resultPayload = {
    memberUids: members,
    orderId: "ord_1",
    testId: "test_cbc",
    testCode: "CBC",
    testName: "Complete Blood Count",
    parameterValuesJson: "{\"cbc_hb\":\"14.2\"}",
    overriddenParams: [],
    notes: "Normal",
    updatedAtMillis: 1700000002000,
    createdAt: now,
    updatedAt: now,
  };
  await assertFails(phlebDb.collection("labs").doc(LAB_ID).collection("results").doc("ord_1_test_cbc").set(resultPayload));

  // Pathologist CAN enter test results and mark REPORT_READY
  await assertSucceeds(pathoDb.collection("labs").doc(LAB_ID).collection("results").doc("ord_1_test_cbc").set(resultPayload));
  await assertSucceeds(
    pathoDb.collection("labs").doc(LAB_ID).collection("orders").doc("ord_1").update({
      status: "REPORT_READY",
      statusTimestampsJson: "{\"REPORT_READY\":1700000003000}",
      updatedAtMillis: 1700000003000,
      updatedAt: tsNow(),
    })
  );

  // Outsider cannot read orders (unfiltered or targeting lab members) or single doc
  await assertFails(outsiderDb.collection("labs").doc(LAB_ID).collection("orders").get());
  await assertFails(outsiderDb.collection("labs").doc(LAB_ID).collection("orders").where("memberUids", "array-contains", ADMIN_UID).get());
  await assertFails(outsiderDb.collection("labs").doc(LAB_ID).collection("results").doc("ord_1_test_cbc").get());

  // Admin can update multi-branch list; Phlebotomist cannot
  await assertSucceeds(
    adminDb.collection("labs").doc(LAB_ID).update({
      branches: ["Main Center", "City Collection Point"],
      updatedAt: tsNow(),
    })
  );
  await assertFails(
    phlebDb.collection("labs").doc(LAB_ID).update({
      branches: ["Unauthorized Branch"],
      updatedAt: tsNow(),
    })
  );
});
