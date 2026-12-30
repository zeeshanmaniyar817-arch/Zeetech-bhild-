const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_zeeshan";
const ADMIN_EMAIL = "zeeshanmaniyar9270@gmail.com";
const ALICE_UID = "alice_buyer";
const BOB_UID = "bob_other";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function unverifiedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function buyerContext(uid = ALICE_UID, email = "alice@example.com") {
  return testEnv.authenticatedContext(uid, {
    email,
    email_verified: true,
  });
}

function sampleProduct(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    title: "Business Billing Android App",
    category: "MOBILE_APP",
    subcategory: "Business Application",
    description: "Complete GST billing and inventory management Android application with PDF invoice export.",
    features: ["GST Invoices", "Offline Sync", "PDF Export"],
    priceInr: 3000,
    pricingType: "STARTING_AT",
    status: "AVAILABLE",
    imageUrl: "https://example.com/cover.png",
    screenshotUrls: ["https://example.com/shot1.png"],
    demoVideoUrl: "https://example.com/demo",
    liveDemoUrl: "https://example.com/live",
    version: "v1.0.0",
    platformTech: "Kotlin / Jetpack Compose",
    createdBy: ADMIN_UID,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("products").get());
  await assertFails(db.collection("orders").get());
  await assertFails(db.collection("storeSettings").doc("main").get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
});

test("Email spoofing (unverified admin email) is blocked", async () => {
  const spoofDb = unverifiedAdminContext().firestore();
  await assertFails(spoofDb.collection("products").doc("prod_1").set(sampleProduct({ createdBy: "spoof_uid" })));
  await assertFails(spoofDb.collection("productDeliverables").doc("prod_1").get());
});

test("Admin can create/update products & vault; buyer can read products only, never vault", async () => {
  const aDb = adminContext().firestore();
  const uDb = buyerContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(aDb.collection("products").doc("prod_1").set(sampleProduct()));
  await assertSucceeds(
    aDb.collection("productDeliverables").doc("prod_1").set({
      productId: "prod_1",
      downloadUrl: "https://downloads.example.com/billing.apk",
      fileName: "billing-v1.apk",
      fileSizeLabel: "18 MB",
      deliveryInstructions: "Install APK and login with admin credentials.",
      updatedAt: now,
    })
  );

  // Buyer reads catalog OK
  await assertSucceeds(uDb.collection("products").doc("prod_1").get());
  await assertSucceeds(uDb.collection("products").get());

  // Buyer blocked from modifying catalog or reading protected vault
  await assertFails(uDb.collection("products").doc("prod_2").set(sampleProduct({ createdBy: ALICE_UID })));
  await assertFails(uDb.collection("productDeliverables").doc("prod_1").get());
  await assertFails(uDb.collection("productDeliverables").get());
});

test("User profile PII isolation and owner create/update", async () => {
  const aliceDb = buyerContext(ALICE_UID).firestore();
  const bobDb = buyerContext(BOB_UID, "bob@example.com").firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Kumar",
      email: "alice@example.com",
      phone: "9876543210",
      company: "Kumar Tech",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or list Alice's PII
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Owner updates allowed fields, cannot mutate userId or createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice K.",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost role field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Orders enforce price integrity, block buyer self-verification, allow UTR submission & admin delivery", async () => {
  const aDb = adminContext().firestore();
  const aliceDb = buyerContext(ALICE_UID).firestore();
  const bobDb = buyerContext(BOB_UID, "bob@example.com").firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(aDb.collection("products").doc("prod_app").set(sampleProduct()));

  const validOrder = {
    userId: ALICE_UID,
    customerName: "Alice Kumar",
    customerEmail: "alice@example.com",
    productId: "prod_app",
    productTitle: "Business Billing Android App",
    productCategory: "MOBILE_APP",
    amountInr: 3000,
    paymentMethod: "UPI",
    transactionRef: "",
    paymentStatus: "PENDING_VERIFICATION",
    orderStatus: "AWAITING_PAYMENT",
    deliveryUrl: "",
    deliveryFileName: "",
    deliveryNotes: "",
    receiptNumber: "ZDH-2026-1001",
    createdAt: now,
    updatedAt: now,
  };

  // Price tampering rejected
  await assertFails(aliceDb.collection("orders").doc("ord_bad_price").set({ ...validOrder, amountInr: 1 }));

  // Self-verifying payment or injecting deliveryUrl on create rejected
  await assertFails(aliceDb.collection("orders").doc("ord_spoof").set({ ...validOrder, paymentStatus: "VERIFIED", orderStatus: "DELIVERED" }));
  await assertFails(aliceDb.collection("orders").doc("ord_url").set({ ...validOrder, deliveryUrl: "https://evil.example.com/apk" }));

  // Valid order create succeeds
  await assertSucceeds(aliceDb.collection("orders").doc("ord_1").set(validOrder));

  // Buyer filtered query succeeds, unfiltered query fails
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("orders").get());

  // Bob cannot read Alice's order
  await assertFails(bobDb.collection("orders").doc("ord_1").get());

  // Buyer submits real UTR reference
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").update({
      paymentMethod: "UPI",
      transactionRef: "436512345678",
      paymentStatus: "SUBMITTED",
      orderStatus: "UNDER_REVIEW",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Buyer cannot self-verify
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      paymentStatus: "VERIFIED",
      orderStatus: "DELIVERED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin verifies and delivers product
  await assertSucceeds(
    aDb.collection("orders").doc("ord_1").update({
      paymentStatus: "VERIFIED",
      orderStatus: "DELIVERED",
      deliveryUrl: "https://downloads.example.com/billing-v1.apk",
      deliveryFileName: "billing-v1.apk",
      deliveryNotes: "Direct APK download verified. Support available 24x7.",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aDb.collection("orders").get());

  // Once delivered, buyer cannot tamper with transactionRef
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      transactionRef: "999999999999",
      paymentStatus: "SUBMITTED",
      orderStatus: "UNDER_REVIEW",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Custom requests & quotations workflow enforces role boundaries", async () => {
  const aDb = adminContext().firestore();
  const aliceDb = buyerContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("customRequests").doc("req_1").set({
      userId: ALICE_UID,
      customerName: "Alice",
      customerEmail: "alice@example.com",
      customerPhone: "9876543210",
      category: "WEBSITE",
      projectTitle: "College Admission Portal",
      requirements: "Online student registration, fee payment tracking, and admin reporting.",
      budgetInr: 12000,
      timelineDays: 21,
      status: "OPEN",
      quotedPriceInr: 0,
      adminNotes: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Buyer cannot quote themselves
  await assertFails(
    aliceDb.collection("customRequests").doc("req_1").update({
      status: "QUOTED",
      quotedPriceInr: 500,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin sends quote
  await assertSucceeds(
    aDb.collection("customRequests").doc("req_1").update({
      status: "QUOTED",
      quotedPriceInr: 11500,
      adminNotes: "Includes responsive website, admin dashboard, and deployment guide.",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Buyer accepts quote
  await assertSucceeds(
    aliceDb.collection("customRequests").doc("req_1").update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Support tickets enforce ownership and admin reply isolation", async () => {
  const aDb = adminContext().firestore();
  const aliceDb = buyerContext(ALICE_UID).firestore();
  const bobDb = buyerContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("supportTickets").doc("tkt_1").set({
      userId: ALICE_UID,
      customerName: "Alice",
      customerEmail: "alice@example.com",
      orderId: "ord_1",
      ticketType: "SUPPORT",
      subject: "Need setup help",
      message: "Please share installation steps for the app.",
      status: "OPEN",
      adminReply: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("supportTickets").doc("tkt_1").get());
  await assertFails(aliceDb.collection("supportTickets").doc("tkt_1").update({ adminReply: "spoofed", updatedAt: new Date(Date.now() - 500) }));
  await assertSucceeds(aDb.collection("supportTickets").doc("tkt_1").update({ status: "RESOLVED", adminReply: "Steps sent via email.", updatedAt: new Date(Date.now() - 500) }));
  await assertSucceeds(aliceDb.collection("supportTickets").doc("tkt_1").update({ status: "CLOSED", updatedAt: new Date(Date.now() - 100) }));
});

test("Future timestamp injection and @DocumentId key injection are rejected", async () => {
  const aDb = adminContext().firestore();
  await assertFails(
    aDb.collection("products").doc("prod_future").set(
      sampleProduct({ createdAt: new Date(Date.now() + 60000) })
    )
  );
  await assertFails(
    aDb.collection("products").doc("prod_id").set(
      sampleProduct({ id: "prod_id" })
    )
  );
});
