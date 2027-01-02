import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { DatabaseSync } from "node:sqlite";
import { fileURLToPath } from "node:url";

import worker, {
  calculateOrderTotals,
  hashPassword,
  signJwt,
  verifyJwt,
  verifyPassword,
} from "../src/index.ts";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const schemaSql = fs.readFileSync(path.join(__dirname, "..", "schema.sql"), "utf8");

function createD1Adapter() {
  const db = new DatabaseSync(":memory:");
  db.exec(schemaSql);

  const makeStmt = (sql, binds = []) => ({
    bind(...values) {
      return makeStmt(sql, values);
    },
    async first() {
      const row = db.prepare(sql).get(...binds);
      return row ?? null;
    },
    async all() {
      const results = db.prepare(sql).all(...binds);
      return { results };
    },
    async run() {
      const info = db.prepare(sql).run(...binds);
      return { meta: { changes: Number(info.changes ?? 0) } };
    },
  });

  return {
    prepare(sql) {
      return makeStmt(sql);
    },
    async batch(stmts) {
      const out = [];
      db.exec("BEGIN");
      try {
        for (const s of stmts) out.push(await s.run());
        db.exec("COMMIT");
      } catch (err) {
        db.exec("ROLLBACK");
        throw err;
      }
      return out;
    },
    raw: db,
  };
}

function createEnv() {
  return {
    DB: createD1Adapter(),
    JWT_SECRET: "test-only-jwt-secret-value-for-unit-tests-123456",
    ADMIN_BOOTSTRAP_SECRET: "test-only-bootstrap-secret-987654",
    ALLOWED_ORIGINS: "https://app.example.com",
    DEFAULT_COMMISSION_PERCENT: "10",
    DEFAULT_DELIVERY_FEE: "20",
    DEFAULT_DRIVER_PAYOUT: "15",
  };
}

async function reqJson(env, method, pathname, body, token) {
  const headers = { "Content-Type": "application/json" };
  if (token) headers.Authorization = `Bearer ${token}`;
  const req = new Request(`https://api.wasel.test${pathname}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });
  const res = await worker.fetch(req, env);
  const data = await res.json();
  return { status: res.status, data };
}

test("crypto helpers: PBKDF2 hash/verify and JWT tamper/expiry protection", async () => {
  const { hash, salt } = await hashPassword("Str0ng!Pass");
  assert.equal(await verifyPassword("Str0ng!Pass", hash, salt), true);
  assert.equal(await verifyPassword("Wrong!Pass", hash, salt), false);

  const secret = "unit-test-hmac-secret";
  const token = await signJwt({ sub: "u1", role: "CUSTOMER", email: "a@b.c", name: "Ali" }, secret, 60);
  const decoded = await verifyJwt(token, secret);
  assert.equal(decoded?.sub, "u1");
  assert.equal(decoded?.role, "CUSTOMER");

  // Tampered signature must fail
  assert.equal(await verifyJwt(token + "x", secret), null);
  // Wrong secret must fail
  assert.equal(await verifyJwt(token, "other-secret"), null);
  // Expired token must fail
  const expired = await signJwt({ sub: "u1", role: "CUSTOMER", email: "a@b.c", name: "Ali" }, secret, -10);
  assert.equal(await verifyJwt(expired, secret), null);
});

test("calculateOrderTotals recomputes discount, commission, vendor net, and driver payout", () => {
  const totals = calculateOrderTotals({
    subtotal: 200,
    discountPercent: 10,
    maxDiscount: 15,
    minOrder: 100,
    deliveryFee: 25,
    commissionPercent: 10,
    driverPayout: 18,
    deliveryType: "PLATFORM",
  });
  assert.deepEqual(totals, {
    subtotal: 200,
    discount: 15,
    deliveryFee: 25,
    commissionAmount: 18.5,
    vendorNet: 166.5,
    driverPayout: 18,
    total: 210,
  });
});

test("full 7-step marketplace order lifecycle with strict RBAC and atomic claim", async () => {
  const env = createEnv();

  // Public health & seeded reference categories
  const health = await reqJson(env, "GET", "/v1/health");
  assert.equal(health.status, 200);
  assert.equal(health.data.ok, true);

  const cats = await reqJson(env, "GET", "/v1/categories");
  assert.equal(cats.status, 200);
  assert.ok(cats.data.categories.length >= 5);

  // Self-registration blocks ADMIN role
  const badAdmin = await reqJson(env, "POST", "/v1/auth/register", {
    name: "Bad",
    email: "bad@example.com",
    password: "password123",
    role: "ADMIN",
  });
  assert.equal(badAdmin.status, 400);

  // Bootstrap admin once
  const admBoot = await reqJson(env, "POST", "/v1/auth/bootstrap-admin", {
    secret: env.ADMIN_BOOTSTRAP_SECRET,
    name: "Platform Admin",
    email: "admin@example.com",
    password: "AdminPassword!1",
  });
  assert.equal(admBoot.status, 201);
  const admLogin = await reqJson(env, "POST", "/v1/auth/login", {
    email: "admin@example.com",
    password: "AdminPassword!1",
  });
  assert.equal(admLogin.status, 200);
  const adminToken = admLogin.data.token;

  // Duplicate bootstrap rejected
  const dupBoot = await reqJson(env, "POST", "/v1/auth/bootstrap-admin", {
    secret: env.ADMIN_BOOTSTRAP_SECRET,
    name: "Admin2",
    email: "admin2@example.com",
    password: "AdminPassword!2",
  });
  assert.equal(dupBoot.status, 409);

  // Register Customer, Merchant, Driver 1, Driver 2
  const cust = await reqJson(env, "POST", "/v1/auth/register", {
    name: "Sara",
    email: "sara@example.com",
    phone: "0100000001",
    password: "CustomerPass1!",
    role: "CUSTOMER",
  });
  assert.equal(cust.status, 201);
  const customerToken = cust.data.token;

  const wrongPw = await reqJson(env, "POST", "/v1/auth/login", {
    email: "sara@example.com",
    password: "WrongPassword!",
  });
  assert.equal(wrongPw.status, 401);

  const merch = await reqJson(env, "POST", "/v1/auth/register", {
    name: "Chef Omar",
    email: "omar@example.com",
    phone: "0100000002",
    password: "MerchantPass1!",
    role: "MERCHANT",
  });
  assert.equal(merch.status, 201);
  const merchantToken = merch.data.token;

  const otherMerch = await reqJson(env, "POST", "/v1/auth/register", {
    name: "Other Vendor",
    email: "other@example.com",
    password: "MerchantPass2!",
    role: "MERCHANT",
  });
  const otherMerchantToken = otherMerch.data.token;

  const drv1 = await reqJson(env, "POST", "/v1/auth/register", {
    name: "Driver Ahmed",
    email: "d1@example.com",
    phone: "0100000003",
    password: "DriverPass1!",
    role: "DRIVER",
    vehicleType: "MOTORCYCLE",
    vehiclePlate: "ABC-123",
  });
  const driver1Id = drv1.data.user.id;
  const driver1Token = drv1.data.token;

  const drv2 = await reqJson(env, "POST", "/v1/auth/register", {
    name: "Driver Karim",
    email: "d2@example.com",
    phone: "0100000004",
    password: "DriverPass2!",
    role: "DRIVER",
  });
  const driver2Id = drv2.data.user.id;
  const driver2Token = drv2.data.token;

  // Admin creates coupon and zone
  assert.equal((await reqJson(env, "POST", "/v1/admin/coupons", { code: "WELCOME10", discountPercent: 10, maxDiscount: 20, minOrder: 50 }, adminToken)).status, 201);
  const zoneRes = await reqJson(env, "POST", "/v1/admin/zones", { id: "z_cairo", nameAr: "مدينة نصر", city: "Cairo", deliveryFee: 25, driverPayout: 18 }, adminToken);
  assert.equal(zoneRes.status, 201);

  // Merchant creates store (PENDING until Admin approval)
  const storeRes = await reqJson(env, "POST", "/v1/merchant/stores", {
    nameAr: "مطعم النيل",
    address: "شارع عباس العقاد",
    categoryId: "restaurants",
    zoneId: "z_cairo",
    latitude: 30.0561,
    longitude: 31.3301,
  }, merchantToken);
  assert.equal(storeRes.status, 201);
  const storeId = storeRes.data.id;

  // Other merchant cannot modify store
  assert.equal((await reqJson(env, "PATCH", `/v1/merchant/stores/${storeId}`, { openHours: "00:00 - 01:00" }, otherMerchantToken)).status, 403);

  // Admin approves store with 12% commission
  assert.equal((await reqJson(env, "PATCH", `/v1/admin/stores/${storeId}`, { status: "APPROVED", commissionPercent: 12 }, adminToken)).status, 200);

  // Merchant adds product (price 100)
  const prodRes = await reqJson(env, "POST", `/v1/merchant/stores/${storeId}/products`, {
    nameAr: "وجبة مشويات",
    price: 100,
    stock: 20,
  }, merchantToken);
  assert.equal(prodRes.status, 201);
  const productId = prodRes.data.id;

  // Other merchant cannot delete product
  assert.equal((await reqJson(env, "DELETE", `/v1/merchant/products/${productId}`, undefined, otherMerchantToken)).status, 403);

  // Customer creates order with tampered client price field (server must ignore and use DB price = 100 * 2 = 200)
  const orderRes = await reqJson(env, "POST", "/v1/orders", {
    storeId,
    items: [{ productId, qty: 2, unitPrice: 0.01 }],
    deliveryAddress: "شارع مكرم عبيد 12",
    customerPhone: "0100000001",
    customerLat: 30.065,
    customerLng: 31.345,
    couponCode: "welcome10",
  }, customerToken);
  assert.equal(orderRes.status, 201);
  const order = orderRes.data.order;
  assert.equal(order.subtotal, 200);
  assert.equal(order.discount, 20);
  assert.equal(order.deliveryFee, 25);
  assert.equal(order.commissionAmount, 21.6); // 12% of 180
  assert.equal(order.vendorNet, 158.4);
  assert.equal(order.driverPayout, 18);
  assert.equal(order.total, 205);

  const orderId = order.id;

  // Customer cannot accept order
  assert.equal((await reqJson(env, "POST", `/v1/orders/${orderId}/accept`, { prepMinutes: 15 }, customerToken)).status, 403);

  // Merchant accepts -> prepares -> ready
  assert.equal((await reqJson(env, "POST", `/v1/orders/${orderId}/accept`, { prepMinutes: 25 }, merchantToken)).status, 200);
  assert.equal((await reqJson(env, "POST", `/v1/orders/${orderId}/prepare`, {}, merchantToken)).status, 200);
  const readyRes = await reqJson(env, "POST", `/v1/orders/${orderId}/ready`, {}, merchantToken);
  assert.equal(readyRes.status, 200);
  assert.equal(readyRes.data.status, "WAITING_FOR_DRIVER");

  // Unapproved driver cannot claim
  assert.equal((await reqJson(env, "POST", `/v1/orders/${orderId}/claim`, {}, driver1Token)).status, 403);

  // Admin approves both drivers
  assert.equal((await reqJson(env, "PATCH", `/v1/admin/drivers/${driver1Id}`, { approvalStatus: "APPROVED" }, adminToken)).status, 200);
  assert.equal((await reqJson(env, "PATCH", `/v1/admin/drivers/${driver2Id}`, { approvalStatus: "APPROVED" }, adminToken)).status, 200);

  // Driver 1 toggles available & claims atomically; Driver 2 gets 409
  assert.equal((await reqJson(env, "PATCH", "/v1/driver/availability", { status: "AVAILABLE" }, driver1Token)).status, 200);
  const avail = await reqJson(env, "GET", "/v1/driver/orders/available", undefined, driver1Token);
  assert.equal(avail.data.orders.length, 1);

  assert.equal((await reqJson(env, "POST", `/v1/orders/${orderId}/claim`, {}, driver1Token)).status, 200);
  assert.equal((await reqJson(env, "POST", `/v1/orders/${orderId}/claim`, {}, driver2Token)).status, 409);

  // Driver 1 pushes live GPS; customer tracking sees live coords
  assert.equal((await reqJson(env, "POST", "/v1/driver/location", { lat: 30.06, lng: 31.338 }, driver1Token)).status, 200);
  const track = await reqJson(env, "GET", `/v1/orders/${orderId}/tracking`, undefined, customerToken);
  assert.equal(track.status, 200);
  assert.equal(track.data.order.driver_lat, 30.06);
  assert.equal(track.data.order.driver_lng, 31.338);

  // Unassigned driver cannot pickup/deliver
  assert.equal((await reqJson(env, "POST", `/v1/orders/${orderId}/pickup`, {}, driver2Token)).status, 403);

  // Pickup -> On The Way -> Deliver
  assert.equal((await reqJson(env, "POST", `/v1/orders/${orderId}/pickup`, {}, driver1Token)).status, 200);
  assert.equal((await reqJson(env, "POST", `/v1/orders/${orderId}/on-the-way`, {}, driver1Token)).status, 200);
  const deliver = await reqJson(env, "POST", `/v1/orders/${orderId}/deliver`, {}, driver1Token);
  assert.equal(deliver.status, 200);
  assert.equal(deliver.data.status, "DELIVERED");
  assert.equal(deliver.data.paymentStatus, "COLLECTED");

  // Double delivery rejected
  assert.equal((await reqJson(env, "POST", `/v1/orders/${orderId}/deliver`, {}, driver1Token)).status, 409);

  // Verify ledger & earnings reports
  const merchReport = await reqJson(env, "GET", "/v1/merchant/reports", undefined, merchantToken);
  assert.equal(merchReport.data.report.delivered_orders, 1);
  assert.equal(merchReport.data.report.gross_sales, 200);
  assert.equal(merchReport.data.report.total_commission, 21.6);
  assert.equal(merchReport.data.report.net_earnings, 158.4);

  const drvEarn = await reqJson(env, "GET", "/v1/driver/earnings", undefined, driver1Token);
  assert.equal(drvEarn.data.summary.completed_deliveries, 1);
  assert.equal(drvEarn.data.summary.total_earnings, 18);
  assert.equal(drvEarn.data.entries.length, 1);

  const adminLedger = await reqJson(env, "GET", "/v1/admin/ledger", undefined, adminToken);
  assert.equal(adminLedger.data.entries.length, 1);

  // Customer submits review (updates store rating average & count)
  const rev = await reqJson(env, "POST", `/v1/orders/${orderId}/review`, { rating: 5, comment: "ممتاز وسريع" }, customerToken);
  assert.equal(rev.status, 201);
  const dupRev = await reqJson(env, "POST", `/v1/orders/${orderId}/review`, { rating: 4 }, customerToken);
  assert.equal(dupRev.status, 409);
  const stores = await reqJson(env, "GET", "/v1/stores");
  assert.equal(stores.data.stores[0].rating_avg, 5);
  assert.equal(stores.data.stores[0].rating_count, 1);
});

test("media proxy rejects invalid file IDs cleanly without leaking secrets", async () => {
  const env = { ...createEnv(), TELEGRAM_BOT_TOKEN: "dummy-token" };
  const bad = await reqJson(env, "GET", "/v1/media/bad!");
  assert.equal(bad.status, 400);
});

test("admin dashboard endpoints: settings, safe user projection, suspension, coupons, and ledger settlement", async () => {
  const env = createEnv();

  // Public settings returns global defaults
  const pubSettings = await reqJson(env, "GET", "/v1/settings");
  assert.equal(pubSettings.status, 200);
  assert.equal(pubSettings.data.settings.brand_name, "واصل");

  // Bootstrap admin + customer + merchant + driver
  await reqJson(env, "POST", "/v1/auth/bootstrap-admin", {
    secret: env.ADMIN_BOOTSTRAP_SECRET,
    name: "Root Admin",
    email: "root@wasel.test",
    password: "AdminPassword!9",
  });
  const admLogin = await reqJson(env, "POST", "/v1/auth/login", { email: "root@wasel.test", password: "AdminPassword!9" });
  const adminToken = admLogin.data.token;
  const adminId = admLogin.data.user.id;

  const cust = await reqJson(env, "POST", "/v1/auth/register", {
    name: "Mona",
    email: "mona@wasel.test",
    phone: "0110000001",
    password: "CustomerPass1!",
    role: "CUSTOMER",
  });
  const customerId = cust.data.user.id;
  const customerToken = cust.data.token;

  const merch = await reqJson(env, "POST", "/v1/auth/register", {
    name: "Baker Ali",
    email: "baker@wasel.test",
    password: "MerchantPass1!",
    role: "MERCHANT",
  });
  const merchantToken = merch.data.token;

  const drv = await reqJson(env, "POST", "/v1/auth/register", {
    name: "Captain Ziad",
    email: "ziad@wasel.test",
    password: "DriverPass1!",
    role: "DRIVER",
    vehicleType: "CAR",
    vehiclePlate: "XYZ-777",
  });
  const driverId = drv.data.user.id;
  const driverToken = drv.data.token;

  // Non-admin blocked from all admin endpoints
  assert.equal((await reqJson(env, "GET", "/v1/admin/users", undefined, customerToken)).status, 403);
  assert.equal((await reqJson(env, "GET", "/v1/admin/stores", undefined, merchantToken)).status, 403);
  assert.equal((await reqJson(env, "PATCH", "/v1/admin/settings", { brandName: "Hack" }, driverToken)).status, 403);

  // Admin updates global settings and validates hex colors
  assert.equal((await reqJson(env, "PATCH", "/v1/admin/settings", { primaryHex: "bad-color" }, adminToken)).status, 400);
  const patched = await reqJson(env, "PATCH", "/v1/admin/settings", {
    brandName: "واصل بلس",
    primaryHex: "#4338CA",
    defaultCommissionPercent: 15,
    defaultDeliveryFee: 30,
    defaultDriverPayout: 22,
    supportPhone: "19999",
  }, adminToken);
  assert.equal(patched.status, 200);
  assert.equal(patched.data.settings.brand_name, "واصل بلس");
  assert.equal(patched.data.settings.default_commission_percent, 15);

  // Admin creates store, approves, creates product, creates order -> verifies global commission default (15%) is used
  const storeRes = await reqJson(env, "POST", "/v1/merchant/stores", { nameAr: "مخبز الشرق", address: "المعادي" }, merchantToken);
  const storeId = storeRes.data.id;
  assert.equal((await reqJson(env, "GET", "/v1/admin/stores", undefined, adminToken)).data.stores.length, 1);
  assert.equal((await reqJson(env, "PATCH", `/v1/admin/stores/${storeId}`, { status: "INVALID" }, adminToken)).status, 400);
  assert.equal((await reqJson(env, "PATCH", `/v1/admin/stores/${storeId}`, { status: "APPROVED", featured: true }, adminToken)).status, 200);
  const prodRes = await reqJson(env, "POST", `/v1/merchant/stores/${storeId}/products`, { nameAr: "تورتة", price: 100 }, merchantToken);
  const ordRes = await reqJson(env, "POST", "/v1/orders", {
    storeId,
    items: [{ productId: prodRes.data.id, qty: 1 }],
    deliveryAddress: "شارع 9",
  }, customerToken);
  assert.equal(ordRes.status, 201);
  assert.equal(ordRes.data.order.commissionAmount, 15); // inherited global 15%
  assert.equal(ordRes.data.order.driverPayout, 22); // inherited global 22

  // Complete delivery & settle ledger entry
  const orderId = ordRes.data.order.id;
  await reqJson(env, "PATCH", `/v1/admin/drivers/${driverId}`, { approvalStatus: "APPROVED" }, adminToken);
  await reqJson(env, "POST", `/v1/orders/${orderId}/accept`, { prepMinutes: 15 }, merchantToken);
  await reqJson(env, "POST", `/v1/orders/${orderId}/ready`, {}, merchantToken);
  await reqJson(env, "POST", `/v1/orders/${orderId}/claim`, {}, driverToken);
  await reqJson(env, "POST", `/v1/orders/${orderId}/pickup`, {}, driverToken);
  await reqJson(env, "POST", `/v1/orders/${orderId}/deliver`, {}, driverToken);

  const overview = await reqJson(env, "GET", "/v1/admin/overview", undefined, adminToken);
  assert.equal(overview.status, 200);
  assert.equal(overview.data.users, 4);
  assert.equal(overview.data.stores, 1);
  assert.equal(overview.data.drivers, 1);
  assert.equal(overview.data.financial.commission, 15);

  const ledgerList = await reqJson(env, "GET", "/v1/admin/ledger", undefined, adminToken);
  const ledgerId = ledgerList.data.entries[0].id;
  const settled = await reqJson(env, "PATCH", `/v1/admin/ledger/${ledgerId}`, {}, adminToken);
  assert.equal(settled.status, 200);
  assert.equal(settled.data.status, "SETTLED");
  const driverProfile = await reqJson(env, "GET", "/v1/driver/profile", undefined, driverToken);
  assert.equal(driverProfile.data.driver.unsettled_balance, 0);

  // Admin drivers list & orders list
  const driversList = await reqJson(env, "GET", "/v1/admin/drivers", undefined, adminToken);
  assert.equal(driversList.data.drivers[0].name, "Captain Ziad");
  const adminOrders = await reqJson(env, "GET", "/v1/admin/orders", undefined, adminToken);
  assert.equal(adminOrders.data.orders.length, 1);

  // Admin users list MUST NEVER leak password_hash or password_salt
  const usersRes = await reqJson(env, "GET", "/v1/admin/users", undefined, adminToken);
  assert.equal(usersRes.status, 200);
  for (const u of usersRes.data.users) {
    assert.equal("password_hash" in u, false);
    assert.equal("password_salt" in u, false);
  }

  // Admin cannot suspend self; can suspend/unsuspend customer
  assert.equal((await reqJson(env, "PATCH", `/v1/admin/users/${adminId}`, { suspended: true }, adminToken)).status, 400);
  assert.equal((await reqJson(env, "PATCH", `/v1/admin/users/${customerId}`, { suspended: true }, adminToken)).status, 200);
  assert.equal((await reqJson(env, "GET", "/v1/orders/my", undefined, customerToken)).status, 403);
  assert.equal((await reqJson(env, "POST", "/v1/auth/login", { email: "mona@wasel.test", password: "CustomerPass1!" })).status, 401);
  assert.equal((await reqJson(env, "PATCH", `/v1/admin/users/${customerId}`, { suspended: false }, adminToken)).status, 200);
  assert.equal((await reqJson(env, "GET", "/v1/orders/my", undefined, customerToken)).status, 200);

  // Coupons list & delete
  await reqJson(env, "POST", "/v1/admin/coupons", { code: "SAVE20", discountPercent: 20 }, adminToken);
  assert.equal((await reqJson(env, "GET", "/v1/admin/coupons", undefined, adminToken)).data.coupons.length, 1);
  assert.equal((await reqJson(env, "DELETE", "/v1/admin/coupons/SAVE20", undefined, adminToken)).status, 200);
  assert.equal((await reqJson(env, "GET", "/v1/admin/coupons", undefined, adminToken)).data.coupons.length, 0);
});

test("auth profile/refresh, store detail, nearby driver routing, order detail, and notification read", async () => {
  const env = createEnv();
  await reqJson(env, "POST", "/v1/auth/bootstrap-admin", {
    secret: env.ADMIN_BOOTSTRAP_SECRET,
    name: "Admin",
    email: "adm@routing.test",
    password: "AdminPassword!1",
  });
  const adminToken = (await reqJson(env, "POST", "/v1/auth/login", { email: "adm@routing.test", password: "AdminPassword!1" })).data.token;

  const cust = await reqJson(env, "POST", "/v1/auth/register", { name: "Nadia", email: "nadia@routing.test", phone: "0120001", password: "Password!1", role: "CUSTOMER" });
  const customerToken = cust.data.token;
  const merch = await reqJson(env, "POST", "/v1/auth/register", { name: "Store Owner", email: "owner@routing.test", password: "Password!1", role: "MERCHANT" });
  const merchantToken = merch.data.token;
  const drv = await reqJson(env, "POST", "/v1/auth/register", {
    name: "Fast Driver",
    email: "drv@routing.test",
    password: "Password!1",
    role: "DRIVER",
    payoutAccount: "SECRET-BANK-999",
  });
  const driverId = drv.data.user.id;
  const driverToken = drv.data.token;

  // Auth /me get, patch, refresh
  const me = await reqJson(env, "GET", "/v1/auth/me", undefined, customerToken);
  assert.equal(me.status, 200);
  assert.equal(me.data.user.email, "nadia@routing.test");
  const patchedMe = await reqJson(env, "PATCH", "/v1/auth/me", { name: "Nadia Ali", phone: "0129999", role: "ADMIN" }, customerToken);
  assert.equal(patchedMe.status, 200);
  assert.equal(patchedMe.data.user.name, "Nadia Ali");
  assert.equal(patchedMe.data.user.role, "CUSTOMER"); // cannot self-escalate
  const refreshed = await reqJson(env, "POST", "/v1/auth/refresh", {}, customerToken);
  assert.equal(refreshed.status, 200);
  assert.ok(refreshed.data.token.length > 20);

  // Store detail with product_count
  const st = await reqJson(env, "POST", "/v1/merchant/stores", { nameAr: "كافيه النور", address: "الزمالك", latitude: 30.06, longitude: 31.22 }, merchantToken);
  await reqJson(env, "PATCH", `/v1/admin/stores/${st.data.id}`, { status: "APPROVED" }, adminToken);
  const prod = await reqJson(env, "POST", `/v1/merchant/stores/${st.data.id}/products`, { nameAr: "قهوة", price: 50 }, merchantToken);
  const detail = await reqJson(env, "GET", `/v1/stores/${st.data.id}`);
  assert.equal(detail.status, 200);
  assert.equal(detail.data.store.product_count, 1);

  // Nearby driver routing sorted by distance and excluding payout_account / email
  await reqJson(env, "PATCH", `/v1/admin/drivers/${driverId}`, { approvalStatus: "APPROVED" }, adminToken);
  await reqJson(env, "PATCH", "/v1/driver/availability", { status: "AVAILABLE" }, driverToken);
  await reqJson(env, "POST", "/v1/driver/location", { lat: 30.065, lng: 31.225 }, driverToken);
  assert.equal((await reqJson(env, "GET", "/v1/drivers/nearby?lat=30.06&lng=31.22", undefined, customerToken)).status, 403);
  const nearby = await reqJson(env, "GET", "/v1/drivers/nearby?lat=30.06&lng=31.22&radiusKm=10", undefined, merchantToken);
  assert.equal(nearby.status, 200);
  assert.equal(nearby.data.drivers.length, 1);
  assert.ok(nearby.data.drivers[0].distance_km > 0 && nearby.data.drivers[0].distance_km < 2);
  assert.equal("payout_account" in nearby.data.drivers[0], false);
  assert.equal("email" in nearby.data.drivers[0], false);

  // Order detail RBAC + notification read
  const ord = await reqJson(env, "POST", "/v1/orders", { storeId: st.data.id, items: [{ productId: prod.data.id, qty: 1 }], deliveryAddress: "الزمالك 5" }, customerToken);
  const orderId = ord.data.order.id;
  assert.equal((await reqJson(env, "GET", `/v1/orders/${orderId}`, undefined, driverToken)).status, 403);
  assert.equal((await reqJson(env, "GET", `/v1/orders/${orderId}`, undefined, customerToken)).status, 200);
  assert.equal((await reqJson(env, "GET", `/v1/orders/${orderId}`, undefined, merchantToken)).status, 200);

  const notifs = await reqJson(env, "GET", "/v1/notifications", undefined, merchantToken);
  assert.ok(notifs.data.notifications.length >= 1);
  const nId = notifs.data.notifications[0].id;
  assert.equal((await reqJson(env, "PATCH", `/v1/notifications/${nId}/read`, {}, merchantToken)).status, 200);
  const notifsAfter = await reqJson(env, "GET", "/v1/notifications", undefined, merchantToken);
  assert.equal(notifsAfter.data.notifications[0].read_flag, 1);
});

test("arrived-store step, approaching alert (once), and driver payout lifecycle", async () => {
  const env = createEnv();
  const boot = await reqJson(env, "POST", "/v1/auth/bootstrap-admin", {
    name: "Root", email: "admin@payout.test", password: "Password!1", secret: env.ADMIN_BOOTSTRAP_SECRET,
  });
  assert.equal(boot.status, 201, JSON.stringify(boot.data));
  const adminToken = (await reqJson(env, "POST", "/v1/auth/login", { email: "admin@payout.test", password: "Password!1" })).data.token;
  assert.ok(adminToken);

  const cust = await reqJson(env, "POST", "/v1/auth/register", { name: "Omar", email: "omar@payout.test", phone: "01001", password: "Password!1", role: "CUSTOMER" });
  const merch = await reqJson(env, "POST", "/v1/auth/register", { name: "Chef", email: "chef@payout.test", password: "Password!1", role: "MERCHANT" });
  const drv = await reqJson(env, "POST", "/v1/auth/register", { name: "Kareem", email: "kareem@payout.test", password: "Password!1", role: "DRIVER", payoutAccount: "INSTAPAY-0100" });

  await reqJson(env, "PATCH", `/v1/admin/drivers/${drv.data.user.id}`, { approvalStatus: "APPROVED" }, adminToken);
  const st = await reqJson(env, "POST", "/v1/merchant/stores", { nameAr: "برجر واصل", address: "المعادي", latitude: 29.96, longitude: 31.26 }, merch.data.token);
  await reqJson(env, "PATCH", `/v1/admin/stores/${st.data.id}`, { status: "APPROVED" }, adminToken);
  const prod = await reqJson(env, "POST", `/v1/merchant/stores/${st.data.id}/products`, { nameAr: "وجبة برجر", price: 120 }, merch.data.token);

  const ord = await reqJson(env, "POST", "/v1/orders", {
    storeId: st.data.id,
    items: [{ productId: prod.data.id, qty: 1 }],
    deliveryAddress: "دجلة 10",
    customerPhone: "01001",
    customerLat: 29.97,
    customerLng: 31.27,
  }, cust.data.token);
  assert.equal(ord.status, 201, JSON.stringify(ord.data));
  const orderId = ord.data.order.id;

  await reqJson(env, "POST", `/v1/orders/${orderId}/accept`, { prepMinutes: 15 }, merch.data.token);
  await reqJson(env, "POST", `/v1/orders/${orderId}/ready`, {}, merch.data.token);
  await reqJson(env, "POST", `/v1/orders/${orderId}/claim`, {}, drv.data.token);

  // RBAC: customer cannot call arrived-store
  assert.equal((await reqJson(env, "POST", `/v1/orders/${orderId}/arrived-store`, {}, cust.data.token)).status, 403);
  const arrived = await reqJson(env, "POST", `/v1/orders/${orderId}/arrived-store`, {}, drv.data.token);
  assert.equal(arrived.status, 200);
  assert.equal(arrived.data.status, "ARRIVED_AT_STORE");

  await reqJson(env, "POST", `/v1/orders/${orderId}/pickup`, {}, drv.data.token);
  await reqJson(env, "POST", `/v1/orders/${orderId}/on-the-way`, {}, drv.data.token);

  // Approaching alert triggered once when <= 0.5 km
  await reqJson(env, "POST", "/v1/driver/location", { lat: 29.971, lng: 31.271, orderId }, drv.data.token);
  await reqJson(env, "POST", "/v1/driver/location", { lat: 29.9705, lng: 31.2705, orderId }, drv.data.token);
  const tracking = await reqJson(env, "GET", `/v1/orders/${orderId}/tracking`, undefined, cust.data.token);
  const approachingEvents = tracking.data.history.filter((h) => h.status === "APPROACHING_CUSTOMER");
  assert.equal(approachingEvents.length, 1);

  await reqJson(env, "POST", `/v1/orders/${orderId}/deliver`, {}, drv.data.token);

  // Payout RBAC & balance enforcement
  assert.equal((await reqJson(env, "POST", "/v1/driver/payouts", { amount: 5 }, cust.data.token)).status, 403);
  const earningsBefore = await reqJson(env, "GET", "/v1/driver/earnings", undefined, drv.data.token);
  const balance = earningsBefore.data.summary.unsettled_balance;
  assert.ok(balance > 0);
  assert.equal((await reqJson(env, "POST", "/v1/driver/payouts", { amount: balance + 10 }, drv.data.token)).status, 409);

  const payoutReq = await reqJson(env, "POST", "/v1/driver/payouts", { amount: balance, note: "تحويل أسبوعي" }, drv.data.token);
  assert.equal(payoutReq.status, 201);
  const payoutId = payoutReq.data.payout.id;

  // Duplicate withdrawal exceeding remaining available balance must fail
  assert.equal((await reqJson(env, "POST", "/v1/driver/payouts", { amount: 1 }, drv.data.token)).status, 409);

  // Admin approves and marks PAID -> deducts unsettled_balance
  const adminPayouts = await reqJson(env, "GET", "/v1/admin/payouts", undefined, adminToken);
  assert.equal(adminPayouts.status, 200);
  assert.equal(adminPayouts.data.payouts.length, 1);
  const paidRes = await reqJson(env, "PATCH", `/v1/admin/payouts/${payoutId}`, { status: "PAID", note: "تم التحويل" }, adminToken);
  assert.equal(paidRes.status, 200);
  const earningsAfter = await reqJson(env, "GET", "/v1/driver/earnings", undefined, drv.data.token);
  assert.equal(earningsAfter.data.summary.unsettled_balance, 0);
});
