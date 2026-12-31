const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_UID = "customer_1";
const VENDOR_UID = "vendor_1";
const DRIVER_UID = "driver_1";
const OTHER_UID = "other_1";
const ADMIN_EMAIL = "ahmdmhmdqrany11@gmail.com";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied access across all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("stores").where("status", "==", "APPROVED").get());
  await assertFails(db.collection("users").doc(CUSTOMER_UID).get());
  await assertFails(db.collection("orders").where("customerId", "==", CUSTOMER_UID).get());
});

test("User profile isolation and strict schema", async () => {
  const now = new Date(Date.now() - 1000);
  const cDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const oDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  await assertSucceeds(
    cDb.collection("users").doc(CUSTOMER_UID).set({
      userId: CUSTOMER_UID,
      name: "أحمد",
      email: "a@example.com",
      preferredLang: "ar",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Shadow field injection rejected
  await assertFails(
    cDb.collection("users").doc(CUSTOMER_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Cross-user read rejected
  await assertFails(oDb.collection("users").doc(CUSTOMER_UID).get());
});

test("Vendor creates PENDING store, admin approves, customer can list APPROVED only", async () => {
  const now = new Date(Date.now() - 2000);
  const vDb = testEnv.authenticatedContext(VENDOR_UID).firestore();
  const aDb = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const cDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();

  // Vendor cannot self-approve
  await assertFails(
    vDb.collection("stores").doc("store_bad").set({
      ownerId: VENDOR_UID,
      nameAr: "متجر",
      categoryId: "restaurants",
      address: "القاهرة",
      deliveryType: "PLATFORM",
      openNow: true,
      featured: false,
      ratingCount: 0,
      status: "APPROVED",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    vDb.collection("stores").doc("store_1").set({
      ownerId: VENDOR_UID,
      nameAr: "مطعم النيل",
      categoryId: "restaurants",
      address: "المعادي",
      deliveryType: "PLATFORM",
      openNow: true,
      featured: false,
      ratingCount: 0,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(cDb.collection("stores").doc("store_1").get());
  await assertSucceeds(
    aDb.collection("stores").doc("store_1").update({
      status: "APPROVED",
      featured: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(cDb.collection("stores").where("status", "==", "APPROVED").get());
  await assertFails(cDb.collection("stores").get());
});

test("Complete Order Lifecycle: Customer -> Vendor -> Driver -> Delivered (terminal lock)", async () => {
  const past = new Date(Date.now() - 5000);
  const now = new Date(Date.now() - 1000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("stores").doc("store_1").set({
      ownerId: VENDOR_UID,
      nameAr: "مطعم",
      categoryId: "restaurants",
      address: "القاهرة",
      deliveryType: "PLATFORM",
      openNow: true,
      featured: false,
      ratingCount: 0,
      status: "APPROVED",
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("drivers").doc(DRIVER_UID).set({
      userId: DRIVER_UID,
      name: "كريم",
      phone: "01000000000",
      vehicleType: "MOTORCYCLE",
      availabilityStatus: "AVAILABLE",
      approvalStatus: "APPROVED",
      activeOrderCount: 0,
      completedDeliveries: 0,
      totalEarnings: 0,
      unsettledBalance: 0,
      createdAt: past,
      updatedAt: past,
    });
  });

  const cDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const vDb = testEnv.authenticatedContext(VENDOR_UID).firestore();
  const dDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const oDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  await assertSucceeds(
    cDb.collection("orders").doc("ord_1").set({
      customerId: CUSTOMER_UID,
      customerName: "أحمد",
      storeId: "store_1",
      storeOwnerId: VENDOR_UID,
      storeName: "مطعم",
      driverId: "",
      deliveryType: "PLATFORM",
      items: [{ productId: "p1", name: "شاورما", qty: 2, unitPrice: 80 }],
      subtotal: 160,
      discount: 0,
      deliveryFee: 20,
      commissionAmount: 16,
      vendorNet: 144,
      driverPayout: 15,
      total: 180,
      paymentMethod: "CASH_ON_DELIVERY",
      paymentStatus: "PENDING",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Random user cannot view order
  await assertFails(oDb.collection("orders").doc("ord_1").get());

  // Vendor accepts & moves to WAITING_FOR_DRIVER
  await assertSucceeds(vDb.collection("orders").doc("ord_1").update({ status: "WAITING_FOR_DRIVER", updatedAt: now }));

  // Approved driver claims order
  await assertSucceeds(dDb.collection("orders").doc("ord_1").update({ status: "DRIVER_ASSIGNED", driverId: DRIVER_UID, updatedAt: now }));

  // Other driver cannot steal already assigned order
  await assertFails(oDb.collection("orders").doc("ord_1").update({ status: "DRIVER_ASSIGNED", driverId: OTHER_UID, updatedAt: now }));

  // Driver marks delivered & collected
  await assertSucceeds(dDb.collection("orders").doc("ord_1").update({ status: "DELIVERED", paymentStatus: "COLLECTED", updatedAt: now }));

  // Terminal state lock prevents further edits by non-admin
  await assertFails(dDb.collection("orders").doc("ord_1").update({ status: "ON_THE_WAY", updatedAt: now }));
  await assertFails(cDb.collection("orders").doc("ord_1").update({ status: "CANCELLED", updatedAt: now }));
});
