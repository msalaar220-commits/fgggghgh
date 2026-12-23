const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const PHARMACY_OWNER_UID = "pharm_owner_003";
const RIDER_UID = "rider_uid_004";
const ADMIN_UID = "admin_uid_005";
const ADMIN_EMAIL = "msalaar220@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(ms = 2000) {
  return new Date(Date.now() - ms);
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

test("Unauthenticated users cannot read or write marketplace data", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("pharmacies").where("status", "==", "approved").get());
  await assertFails(db.collection("products").where("active", "==", true).get());
  await assertFails(db.collection("orders").where("customerId", "==", ALICE_UID).get());
  await assertFails(db.collection("prescriptions").doc("rx_1").get());
});

test("Users can manage own profile, addresses, and cart; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = pastDate();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set({
    userId: ALICE_UID,
    fullName: "Alice Khan",
    email: "alice@example.com",
    preferredLanguage: "en",
    createdAt: now,
    updatedAt: now,
  }));

  // Bob cannot read or modify Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ fullName: "Hijacked", updatedAt: pastDate(500) }));

  // Alice cannot inject role/isAdmin shadow field
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ role: "admin", updatedAt: pastDate(500) }));

  // Future timestamp rejected
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("addresses").doc("addr_bad").set({
    label: "Home",
    recipientName: "Alice",
    phone: "+92 300 1234567",
    addressLine: "Block B Satellite Town",
    city: "Gujranwala",
    defaultAddress: true,
    createdAt: new Date(Date.now() + 60000),
    updatedAt: new Date(Date.now() + 60000),
  }));

  // Valid address & list query
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("addresses").doc("addr_1").set({
    label: "Home",
    recipientName: "Alice",
    phone: "+92 300 1234567",
    addressLine: "Block B Satellite Town",
    area: "Satellite Town",
    city: "Gujranwala",
    defaultAddress: true,
    createdAt: now,
    updatedAt: now,
  }));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("addresses").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("addresses").get());

  // Valid cart item
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("cartItems").doc("list_1").set({
    pharmacyProductId: "list_1",
    productId: "prod_1",
    productName: "Panadol Extra",
    pharmacyId: "pharm_1",
    pharmacyName: "Al-Shifa Medical Store",
    pharmacyOwnerId: PHARMACY_OWNER_UID,
    commissionPercent: 10,
    unitPricePkr: 95,
    quantity: 2,
    durationDays: 7,
    requiresPrescription: false,
    createdAt: now,
    updatedAt: now,
  }));
});

test("Email spoofing cannot gain Admin privileges", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = pastDate();

  const productPayload = {
    name: "Panadol Extra",
    genericName: "Paracetamol + Caffeine",
    brandName: "GSK",
    strength: "500mg/65mg",
    dosageForm: "Tablet",
    packSize: "Pack of 20",
    category: "Pain & Fever",
    description: "Pain relief",
    requiresPrescription: false,
    active: true,
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(spoofDb.collection("products").doc("prod_panadol").set(productPayload));
  await assertSucceeds(realAdminDb.collection("products").doc("prod_panadol").set(productPayload));
});

test("Pharmacy onboarding prevents self-approval; Admin approves", async () => {
  const ownerDb = testEnv.authenticatedContext(PHARMACY_OWNER_UID, { email: "owner@pharm.pk", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = pastDate();

  // Cannot self-approve on create
  await assertFails(ownerDb.collection("pharmacies").doc("p_bad").set({
    name: "Self Approved Pharmacy",
    ownerId: PHARMACY_OWNER_UID,
    licenseNumber: "DSL-123",
    phone: "+92 300 0000000",
    address: "Main Road",
    city: "Gujranwala",
    status: "approved",
    commissionPercent: 5,
    qualifiedPersonVerified: true,
    onlineSaleAuthorized: true,
    createdAt: now,
    updatedAt: now,
  }));

  // Pending registration succeeds
  await assertSucceeds(ownerDb.collection("pharmacies").doc("p_ok").set({
    name: "Al-Shifa Medical Store",
    ownerId: PHARMACY_OWNER_UID,
    licenseNumber: "DSL-GRW-1042",
    phone: "+92 300 4128901",
    address: "Satellite Town",
    city: "Gujranwala",
    status: "pending",
    commissionPercent: 10,
    qualifiedPersonVerified: false,
    onlineSaleAuthorized: false,
    createdAt: now,
    updatedAt: now,
  }));

  // Owner cannot self-approve via update
  await assertFails(ownerDb.collection("pharmacies").doc("p_ok").update({
    status: "approved",
    updatedAt: pastDate(500),
  }));

  // Admin can approve
  await assertSucceeds(adminDb.collection("pharmacies").doc("p_ok").update({
    status: "approved",
    qualifiedPersonVerified: true,
    onlineSaleAuthorized: true,
    updatedAt: pastDate(500),
  }));
});

test("Multi-pharmacy split order, privacy isolation, and rider stop completion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const ownerDb = testEnv.authenticatedContext(PHARMACY_OWNER_UID, { email: "owner@pharm.pk", email_verified: true }).firestore();
  const riderDb = testEnv.authenticatedContext(RIDER_UID, { email: "rider@pharmly.pk", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = pastDate();

  // Alice creates main order
  await assertSucceeds(aliceDb.collection("orders").doc("ord_1").set({
    orderNumber: "PHM-12345",
    customerId: ALICE_UID,
    customerName: "Alice Khan",
    phone: "+92 300 1234567",
    addressLabel: "Home",
    addressLine: "Block B Satellite Town",
    area: "Satellite Town",
    city: "Gujranwala",
    requiresPrescription: false,
    pharmacyIds: ["pharm_1"],
    pharmacyOwnerIds: [PHARMACY_OWNER_UID],
    pharmacyCount: 1,
    status: "placed",
    subtotalPkr: 190,
    deliveryFeePkr: 150,
    discountPkr: 0,
    totalPkr: 340,
    paymentMethod: "cod",
    paymentStatus: "pending",
    createdAt: now,
    updatedAt: now,
  }));

  // Suborder & delivery
  await assertSucceeds(aliceDb.collection("pharmacyOrders").doc("sub_1").set({
    orderId: "ord_1",
    orderNumber: "PHM-12345",
    customerId: ALICE_UID,
    pharmacyId: "pharm_1",
    pharmacyName: "Al-Shifa Medical Store",
    pharmacyOwnerId: PHARMACY_OWNER_UID,
    itemsSummary: "Panadol Extra x2 (7d)",
    itemCount: 2,
    subtotalPkr: 190,
    commissionPercent: 10,
    commissionPkr: 19,
    pharmacyPayoutPkr: 171,
    payoutStatus: "pending",
    status: "pending",
    createdAt: now,
    updatedAt: now,
  }));

  await assertSucceeds(aliceDb.collection("deliveries").doc("del_1").set({
    orderId: "ord_1",
    orderNumber: "PHM-12345",
    customerId: ALICE_UID,
    dropoffAddress: "Block B Satellite Town",
    codAmountPkr: 340,
    status: "unassigned",
    deliveryOtp: "4829",
    codCollected: false,
    pickupStopsCount: 1,
    createdAt: now,
    updatedAt: now,
  }));

  // Cross-user Bob blocked from reading Alice's order, suborder, or delivery
  await assertFails(bobDb.collection("orders").doc("ord_1").get());
  await assertFails(bobDb.collection("pharmacyOrders").doc("sub_1").get());
  await assertFails(bobDb.collection("deliveries").doc("del_1").get());

  // Pharmacy owner cannot access unfiltered list, only own scoped list
  await assertFails(ownerDb.collection("pharmacyOrders").get());
  await assertSucceeds(ownerDb.collection("pharmacyOrders").where("pharmacyOwnerId", "==", PHARMACY_OWNER_UID).get());
  await assertSucceeds(ownerDb.collection("pharmacyOrders").doc("sub_1").update({
    status: "accepted",
    updatedAt: pastDate(400),
  }));

  // Admin assigns rider; rider reads delivery & completes
  await assertSucceeds(adminDb.collection("deliveries").doc("del_1").update({
    riderId: RIDER_UID,
    riderName: "Usman Rider",
    status: "assigned",
    updatedAt: pastDate(300),
  }));
  await assertSucceeds(riderDb.collection("deliveries").where("riderId", "==", RIDER_UID).get());
  await assertFails(riderDb.collection("deliveries").get());
  await assertSucceeds(riderDb.collection("deliveries").doc("del_1").update({
    status: "delivered",
    codCollected: true,
    proofNote: "OTP verified",
    updatedAt: pastDate(100),
  }));
});

test("Prescription privacy: riders and other customers cannot access Rx", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const ownerDb = testEnv.authenticatedContext(PHARMACY_OWNER_UID, { email: "owner@pharm.pk", email_verified: true }).firestore();
  const riderDb = testEnv.authenticatedContext(RIDER_UID, { email: "rider@pharmly.pk", email_verified: true }).firestore();
  const now = pastDate();

  await assertSucceeds(aliceDb.collection("prescriptions").doc("rx_1").set({
    customerId: ALICE_UID,
    assignedPharmacyId: "pharm_1",
    assignedPharmacyOwnerId: PHARMACY_OWNER_UID,
    assignedPharmacyName: "Al-Shifa Medical Store",
    patientName: "Alice Khan",
    notes: "Augmentin 625 twice daily",
    status: "submitted",
    createdAt: now,
    updatedAt: now,
  }));

  // Customer cannot self-approve
  await assertFails(aliceDb.collection("prescriptions").doc("rx_1").update({
    status: "approved",
    updatedAt: pastDate(400),
  }));

  // Rider blocked from reading prescription
  await assertFails(riderDb.collection("prescriptions").doc("rx_1").get());

  // Assigned pharmacy pharmacist can verify
  await assertSucceeds(ownerDb.collection("prescriptions").doc("rx_1").update({
    status: "approved",
    reviewedByName: "Dr. Salman Tariq",
    reviewedByRegNo: "PPC-A-19284",
    verifiedDosageSummary: "1 tablet twice daily",
    approvedQuantity: 14,
    durationDays: 7,
    updatedAt: pastDate(200),
  }));
});
