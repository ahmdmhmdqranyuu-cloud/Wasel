/**
 * Wasel Centralized Multi-App Marketplace API (Cloudflare Worker + D1)
 *
 * Serves three independent Android apps + Admin:
 *   - com.aistudio.wasel.customer  (role: CUSTOMER)
 *   - com.aistudio.wasel.merchant  (role: MERCHANT)
 *   - com.aistudio.wasel.driver    (role: DRIVER)
 *   - Admin console                (role: ADMIN)
 *
 * Zero hardcoded secrets. All SQL statements strictly parameterized.
 */

export interface Env {
  DB: D1Database;
  JWT_SECRET?: string;
  ADMIN_BOOTSTRAP_SECRET?: string;
  TELEGRAM_BOT_TOKEN?: string;
  TELEGRAM_CHAT_ID?: string;
  FCM_SERVICE_ACCOUNT_JSON?: string;
  ALLOWED_ORIGINS?: string;
  DEFAULT_COMMISSION_PERCENT?: string;
  DEFAULT_DELIVERY_FEE?: string;
  DEFAULT_DRIVER_PAYOUT?: string;
}

type Role = "CUSTOMER" | "MERCHANT" | "DRIVER" | "ADMIN";

interface JwtPayload {
  sub: string;
  role: Role;
  email: string;
  name: string;
  exp: number;
}

const textEnc = new TextEncoder();
const textDec = new TextDecoder();

function b64urlEncode(bytes: Uint8Array): string {
  let bin = "";
  for (let i = 0; i < bytes.length; i++) bin += String.fromCharCode(bytes[i]);
  return btoa(bin).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

function b64urlDecode(str: string): Uint8Array {
  const padded = str.replace(/-/g, "+").replace(/_/g, "/") + "===".slice((str.length + 3) % 4);
  const bin = atob(padded);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

function timingSafeEqual(a: Uint8Array, b: Uint8Array): boolean {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a[i] ^ b[i];
  return diff === 0;
}

export async function hashPassword(password: string, saltHex?: string): Promise<{ hash: string; salt: string }> {
  const saltBytes = saltHex
    ? Uint8Array.from(saltHex.match(/.{2}/g)!.map((h) => parseInt(h, 16)))
    : crypto.getRandomValues(new Uint8Array(16));
  const keyMat = await crypto.subtle.importKey("raw", textEnc.encode(password), "PBKDF2", false, ["deriveBits"]);
  const bits = await crypto.subtle.deriveBits(
    { name: "PBKDF2", salt: saltBytes, iterations: 100_000, hash: "SHA-256" },
    keyMat,
    256,
  );
  const hex = (arr: Uint8Array) => [...arr].map((x) => x.toString(16).padStart(2, "0")).join("");
  return { hash: hex(new Uint8Array(bits)), salt: hex(saltBytes) };
}

export async function verifyPassword(password: string, expectedHashHex: string, saltHex: string): Promise<boolean> {
  const { hash } = await hashPassword(password, saltHex);
  const a = textEnc.encode(hash);
  const b = textEnc.encode(expectedHashHex);
  return timingSafeEqual(a, b);
}

export async function signJwt(payload: Omit<JwtPayload, "exp">, secret: string, ttlSeconds = 60 * 60 * 24 * 7): Promise<string> {
  const header = b64urlEncode(textEnc.encode(JSON.stringify({ alg: "HS256", typ: "JWT" })));
  const body = b64urlEncode(textEnc.encode(JSON.stringify({ ...payload, exp: Math.floor(Date.now() / 1000) + ttlSeconds })));
  const data = `${header}.${body}`;
  const key = await crypto.subtle.importKey("raw", textEnc.encode(secret), { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
  const sig = new Uint8Array(await crypto.subtle.sign("HMAC", key, textEnc.encode(data)));
  return `${data}.${b64urlEncode(sig)}`;
}

export async function verifyJwt(token: string, secret: string): Promise<JwtPayload | null> {
  const parts = token.split(".");
  if (parts.length !== 3) return null;
  const [header, body, sig] = parts;
  try {
    const key = await crypto.subtle.importKey("raw", textEnc.encode(secret), { name: "HMAC", hash: "SHA-256" }, false, ["verify"]);
    const ok = await crypto.subtle.verify("HMAC", key, b64urlDecode(sig), textEnc.encode(`${header}.${body}`));
    if (!ok) return null;
    const payload = JSON.parse(textDec.decode(b64urlDecode(body))) as JwtPayload;
    if (!payload.sub || !payload.role || payload.exp < Math.floor(Date.now() / 1000)) return null;
    return payload;
  } catch {
    return null;
  }
}

export function round2(n: number): number {
  return Math.round(n * 100) / 100;
}

export function haversineKm(lat1: number, lng1: number, lat2: number, lng2: number): number {
  if (!Number.isFinite(lat1) || !Number.isFinite(lng1) || !Number.isFinite(lat2) || !Number.isFinite(lng2)) return 0;
  if (lat1 === 0 && lng1 === 0) return 0;
  if (lat2 === 0 && lng2 === 0) return 0;
  const toRad = (d: number) => (d * Math.PI) / 180;
  const dLat = toRad(lat2 - lat1);
  const dLng = toRad(lng2 - lng1);
  const a =
    Math.sin(dLat / 2) * Math.sin(dLat / 2) +
    Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng / 2) * Math.sin(dLng / 2);
  return round2(6371 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)));
}

export function calculateOrderTotals(params: {
  subtotal: number;
  discountPercent: number;
  maxDiscount: number;
  minOrder: number;
  deliveryFee: number;
  commissionPercent: number;
  driverPayout: number;
  deliveryType: "PLATFORM" | "STORE";
}) {
  const subtotal = round2(Math.max(0, params.subtotal));
  let discount = 0;
  if (params.discountPercent > 0 && subtotal >= params.minOrder) {
    discount = round2(subtotal * (params.discountPercent / 100));
    if (params.maxDiscount > 0 && discount > params.maxDiscount) discount = round2(params.maxDiscount);
  }
  const discounted = round2(Math.max(0, subtotal - discount));
  const deliveryFee = round2(Math.max(0, params.deliveryFee));
  const commissionAmount = round2(discounted * (Math.max(0, params.commissionPercent) / 100));
  const vendorNet = round2(Math.max(0, discounted - commissionAmount));
  const driverPayout = params.deliveryType === "PLATFORM" ? round2(Math.max(0, params.driverPayout)) : 0;
  const total = round2(discounted + deliveryFee);
  return { subtotal, discount, deliveryFee, commissionAmount, vendorNet, driverPayout, total };
}

function corsHeaders(req: Request, env: Env): Record<string, string> {
  const origin = req.headers.get("Origin");
  if (!origin) return {};
  const allowed = (env.ALLOWED_ORIGINS || "")
    .split(",")
    .map((s) => s.trim())
    .filter(Boolean);
  if (!allowed.includes(origin)) return {};
  return {
    "Access-Control-Allow-Origin": origin,
    "Access-Control-Allow-Headers": "Content-Type, Authorization",
    "Access-Control-Allow-Methods": "GET, POST, PATCH, DELETE, OPTIONS",
    "Vary": "Origin",
  };
}

function json(data: unknown, status = 200, extraHeaders: Record<string, string> = {}): Response {
  return new Response(JSON.stringify(data), {
    status,
    headers: { "Content-Type": "application/json; charset=utf-8", "Cache-Control": "no-store", ...extraHeaders },
  });
}

function newId(prefix: string): string {
  return `${prefix}_${crypto.randomUUID().replace(/-/g, "").slice(0, 12)}`;
}

async function readJson<T>(req: Request): Promise<T | null> {
  try {
    return (await req.json()) as T;
  } catch {
    return null;
  }
}

async function requireAuth(req: Request, env: Env, roles?: Role[]): Promise<{ user: JwtPayload } | { error: Response }> {
  const secret = env.JWT_SECRET;
  if (!secret) return { error: json({ error: "Server JWT_SECRET is not configured" }, 500) };
  const auth = req.headers.get("Authorization") || "";
  if (!auth.startsWith("Bearer ")) return { error: json({ error: "Missing Authorization Bearer token" }, 401) };
  const payload = await verifyJwt(auth.slice(7).trim(), secret);
  if (!payload) return { error: json({ error: "Invalid or expired token" }, 401) };

  const row = await env.DB.prepare("SELECT suspended, role FROM users WHERE id = ?").bind(payload.sub).first<{ suspended: number; role: Role }>();
  if (!row || row.suspended === 1) return { error: json({ error: "Account unavailable or suspended" }, 403) };

  const effectiveRole = row.role;
  if (roles && !roles.includes(effectiveRole)) {
    return { error: json({ error: "Forbidden for your account role" }, 403) };
  }
  return { user: { ...payload, role: effectiveRole } };
}

async function recordHistory(env: Env, orderId: string, status: string, actor: JwtPayload, note = "") {
  await env.DB.prepare(
    "INSERT INTO order_status_history (id, order_id, status, actor_id, actor_role, note, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)",
  )
    .bind(newId("hist"), orderId, status, actor.sub, actor.role, note, Date.now())
    .run();
}

async function notifyUser(env: Env, recipientId: string, role: Role, title: string, body: string, orderId = "") {
  await env.DB.prepare(
    "INSERT INTO notifications (id, recipient_id, role, title, body, order_id, read_flag, created_at) VALUES (?, ?, ?, ?, ?, ?, 0, ?)",
  )
    .bind(newId("ntf"), recipientId, role, title, body, orderId, Date.now())
    .run();
  // Optional: dispatch real FCM HTTP v1 push if FCM_SERVICE_ACCOUNT_JSON secret is configured
  if (env.FCM_SERVICE_ACCOUNT_JSON) {
    try {
      const tokens = await env.DB.prepare("SELECT fcm_token FROM device_tokens WHERE user_id = ?").bind(recipientId).all<{ fcm_token: string }>();
      if ((tokens.results || []).length > 0) {
        await sendFcmBestEffort(env.FCM_SERVICE_ACCOUNT_JSON, tokens.results.map((t) => t.fcm_token), title, body, { role, orderId });
      }
    } catch {
      // Non-fatal: in-app notification is already persisted in D1
    }
  }
}

async function sendFcmBestEffort(serviceAccountJson: string, tokens: string[], title: string, body: string, data: Record<string, string>) {
  const sa = JSON.parse(serviceAccountJson) as { project_id: string; client_email: string; private_key: string };
  if (!sa.project_id || !sa.client_email || !sa.private_key) return;
  const now = Math.floor(Date.now() / 1000);
  const hdr = b64urlEncode(textEnc.encode(JSON.stringify({ alg: "RS256", typ: "JWT" })));
  const claim = b64urlEncode(
    textEnc.encode(
      JSON.stringify({
        iss: sa.client_email,
        scope: "https://www.googleapis.com/auth/firebase.messaging",
        aud: "https://oauth2.googleapis.com/token",
        iat: now,
        exp: now + 3600,
      }),
    ),
  );
  const pem = sa.private_key.replace(/-----BEGIN PRIVATE KEY-----|-----END PRIVATE KEY-----|\s/g, "");
  const keyBytes = Uint8Array.from(atob(pem), (c) => c.charCodeAt(0));
  const cryptoKey = await crypto.subtle.importKey("pkcs8", keyBytes, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["sign"]);
  const sig = new Uint8Array(await crypto.subtle.sign("RSASSA-PKCS1-v1_5", cryptoKey, textEnc.encode(`${hdr}.${claim}`)));
  const assertion = `${hdr}.${claim}.${b64urlEncode(sig)}`;

  const tokenResp = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: `grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Ajwt-bearer&assertion=${encodeURIComponent(assertion)}`,
  });
  if (!tokenResp.ok) return;
  const { access_token } = (await tokenResp.json()) as { access_token?: string };
  if (!access_token) return;

  await Promise.all(
    tokens.map((token) =>
      fetch(`https://fcm.googleapis.com/v1/projects/${sa.project_id}/messages:send`, {
        method: "POST",
        headers: { Authorization: `Bearer ${access_token}`, "Content-Type": "application/json" },
        body: JSON.stringify({ message: { token, notification: { title, body }, data } }),
      }),
    ),
  );
}

export default {
  async fetch(req: Request, env: Env): Promise<Response> {
    const cors = corsHeaders(req, env);
    if (req.method === "OPTIONS") return new Response(null, { status: 204, headers: cors });

    const url = new URL(req.url);
    const path = url.pathname.replace(/\/+$/, "") || "/";
    const method = req.method.toUpperCase();

    try {
      // === Health ===
      if (path === "/" || path === "/v1/health") {
        return json({ ok: true, service: "wasel-central-api", version: "1.0.0" }, 200, cors);
      }

      // === AUTH ===
      if (path === "/v1/auth/register" && method === "POST") {
        if (!env.JWT_SECRET) return json({ error: "Server JWT_SECRET is not configured" }, 500, cors);
        const body = await readJson<{ name?: string; email?: string; phone?: string; password?: string; role?: string; vehicleType?: string; vehiclePlate?: string; payoutAccount?: string; zoneId?: string }>(req);
        if (!body?.name?.trim() || !body.email?.trim() || !body.password || body.password.length < 6) {
          return json({ error: "Valid name, email, and password (min 6 chars) are required" }, 400, cors);
        }
        const role = (body.role || "CUSTOMER").toUpperCase();
        if (!["CUSTOMER", "MERCHANT", "DRIVER"].includes(role)) {
          return json({ error: "Self-registration allows only CUSTOMER, MERCHANT, or DRIVER" }, 400, cors);
        }
        const email = body.email.trim().toLowerCase();
        const existing = await env.DB.prepare("SELECT id FROM users WHERE email = ?").bind(email).first();
        if (existing) return json({ error: "Email already registered" }, 409, cors);

        const id = newId("usr");
        const now = Date.now();
        const { hash, salt } = await hashPassword(body.password);
        await env.DB.prepare(
          "INSERT INTO users (id, name, email, phone, password_hash, password_salt, role, suspended, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, 0, ?, ?)",
        )
          .bind(id, body.name.trim(), email, (body.phone || "").trim(), hash, salt, role, now, now)
          .run();

        if (role === "DRIVER") {
          await env.DB.prepare(
            "INSERT INTO drivers (user_id, vehicle_type, vehicle_plate, payout_account, zone_id, approval_status, availability_status, updated_at) VALUES (?, ?, ?, ?, ?, 'PENDING', 'OFFLINE', ?)",
          )
            .bind(id, (body.vehicleType || "MOTORCYCLE").toUpperCase(), (body.vehiclePlate || "").trim(), (body.payoutAccount || "").trim(), (body.zoneId || "").trim(), now)
            .run();
        }
        const token = await signJwt({ sub: id, role: role as Role, email, name: body.name.trim() }, env.JWT_SECRET);
        return json({ token, user: { id, name: body.name.trim(), email, phone: (body.phone || "").trim(), role } }, 201, cors);
      }

      if (path === "/v1/auth/login" && method === "POST") {
        if (!env.JWT_SECRET) return json({ error: "Server JWT_SECRET is not configured" }, 500, cors);
        const body = await readJson<{ email?: string; password?: string }>(req);
        if (!body?.email || !body.password) return json({ error: "Email and password required" }, 400, cors);
        const email = body.email.trim().toLowerCase();
        const user = await env.DB.prepare(
          "SELECT id, name, email, phone, password_hash, password_salt, role, suspended FROM users WHERE email = ?",
        )
          .bind(email)
          .first<{ id: string; name: string; email: string; phone: string; password_hash: string; password_salt: string; role: Role; suspended: number }>();
        if (!user || user.suspended === 1) return json({ error: "Invalid credentials" }, 401, cors);
        const ok = await verifyPassword(body.password, user.password_hash, user.password_salt);
        if (!ok) return json({ error: "Invalid credentials" }, 401, cors);

        const token = await signJwt({ sub: user.id, role: user.role, email: user.email, name: user.name }, env.JWT_SECRET);
        return json({ token, user: { id: user.id, name: user.name, email: user.email, phone: user.phone, role: user.role } }, 200, cors);
      }

      if (path === "/v1/auth/me" && method === "GET") {
        const auth = await requireAuth(req, env);
        if ("error" in auth) return auth.error;
        const user = await env.DB.prepare(
          "SELECT id, name, email, phone, role, created_at FROM users WHERE id = ?",
        )
          .bind(auth.user.sub)
          .first<{ id: string; name: string; email: string; phone: string; role: Role; created_at: number }>();
        if (!user) return json({ error: "Account not found" }, 404, cors);
        return json({ user }, 200, cors);
      }

      if (path === "/v1/auth/me" && method === "PATCH") {
        const auth = await requireAuth(req, env);
        if ("error" in auth) return auth.error;
        const body = await readJson<{ name?: string; phone?: string }>(req);
        if (!body) return json({ error: "Invalid JSON body" }, 400, cors);
        const nextName = body.name !== undefined ? body.name.trim() : null;
        const nextPhone = body.phone !== undefined ? body.phone.trim().slice(0, 40) : null;
        if (nextName !== null && nextName.length < 2) {
          return json({ error: "Name must be at least 2 characters" }, 400, cors);
        }
        await env.DB.prepare(
          "UPDATE users SET name = COALESCE(?, name), phone = COALESCE(?, phone), updated_at = ? WHERE id = ?",
        )
          .bind(nextName, nextPhone, Date.now(), auth.user.sub)
          .run();
        const updated = await env.DB.prepare(
          "SELECT id, name, email, phone, role, created_at FROM users WHERE id = ?",
        )
          .bind(auth.user.sub)
          .first();
        return json({ user: updated }, 200, cors);
      }

      if (path === "/v1/auth/refresh" && method === "POST") {
        const auth = await requireAuth(req, env);
        if ("error" in auth) return auth.error;
        const user = await env.DB.prepare(
          "SELECT id, name, email, phone, role FROM users WHERE id = ?",
        )
          .bind(auth.user.sub)
          .first<{ id: string; name: string; email: string; phone: string; role: Role }>();
        if (!user) return json({ error: "Account not found" }, 404, cors);
        const token = await signJwt({ sub: user.id, role: user.role, email: user.email, name: user.name }, env.JWT_SECRET!);
        return json({ token, user }, 200, cors);
      }

      // One-time protected admin bootstrap
      if (path === "/v1/auth/bootstrap-admin" && method === "POST") {
        if (!env.JWT_SECRET || !env.ADMIN_BOOTSTRAP_SECRET) {
          return json({ error: "Bootstrap disabled: configure JWT_SECRET and ADMIN_BOOTSTRAP_SECRET" }, 403, cors);
        }
        const body = await readJson<{ secret?: string; name?: string; email?: string; password?: string }>(req);
        if (!body?.secret || !timingSafeEqual(textEnc.encode(body.secret), textEnc.encode(env.ADMIN_BOOTSTRAP_SECRET))) {
          return json({ error: "Invalid bootstrap secret" }, 403, cors);
        }
        const adminExists = await env.DB.prepare("SELECT id FROM users WHERE role = 'ADMIN' LIMIT 1").first();
        if (adminExists) return json({ error: "Admin already exists" }, 409, cors);
        if (!body.name || !body.email || !body.password || body.password.length < 8) {
          return json({ error: "Provide name, email, and strong password (8+ chars)" }, 400, cors);
        }
        const id = newId("adm");
        const now = Date.now();
        const { hash, salt } = await hashPassword(body.password);
        await env.DB.prepare(
          "INSERT INTO users (id, name, email, phone, password_hash, password_salt, role, suspended, created_at, updated_at) VALUES (?, ?, ?, '', ?, ?, 'ADMIN', 0, ?, ?)",
        )
          .bind(id, body.name.trim(), body.email.trim().toLowerCase(), hash, salt, now, now)
          .run();
        return json({ ok: true, id }, 201, cors);
      }

      // === PUBLIC CATALOG ===
      if (path === "/v1/categories" && method === "GET") {
        const res = await env.DB.prepare("SELECT * FROM categories WHERE active = 1 ORDER BY sort_order ASC").all();
        return json({ categories: res.results || [] }, 200, cors);
      }

      if (path === "/v1/zones" && method === "GET") {
        const res = await env.DB.prepare("SELECT * FROM delivery_zones WHERE active = 1 ORDER BY name_ar ASC").all();
        return json({ zones: res.results || [] }, 200, cors);
      }

      if (path === "/v1/settings" && method === "GET") {
        const row = await env.DB.prepare("SELECT * FROM app_settings WHERE id = 'global'").first();
        const fallback = {
          id: "global",
          brand_name: "واصل",
          brand_name_en: "Wasel",
          primary_hex: "#E1481F",
          secondary_hex: "#0F8A6E",
          default_commission_percent: Number(env.DEFAULT_COMMISSION_PERCENT || 10),
          default_delivery_fee: Number(env.DEFAULT_DELIVERY_FEE || 20),
          default_driver_payout: Number(env.DEFAULT_DRIVER_PAYOUT || 15),
          cancellation_policy: "يمكن إلغاء الطلب مجاناً قبل قبول المتجر فقط.",
          support_phone: "",
          support_whatsapp: "",
          updated_at: 0,
        };
        return json({ settings: row || fallback }, 200, cors);
      }

      if (path === "/v1/stores" && method === "GET") {
        const categoryId = url.searchParams.get("categoryId")?.trim() || "";
        const q = url.searchParams.get("q")?.trim() || "";
        const sql =
          "SELECT * FROM stores WHERE status = 'APPROVED'" +
          (categoryId ? " AND category_id = ?" : "") +
          (q ? " AND (name_ar LIKE ? OR name_en LIKE ?)" : "") +
          " ORDER BY featured DESC, rating_avg DESC, created_at DESC";
        const binds: unknown[] = [];
        if (categoryId) binds.push(categoryId);
        if (q) binds.push(`%${q}%`, `%${q}%`);
        const stmt = env.DB.prepare(sql);
        const res = await (binds.length ? stmt.bind(...binds) : stmt).all();
        return json({ stores: res.results || [] }, 200, cors);
      }

      const storeDetailMatch = path.match(/^\/v1\/stores\/([^/]+)$/);
      if (storeDetailMatch && method === "GET") {
        const storeId = decodeURIComponent(storeDetailMatch[1]);
        const store = await env.DB.prepare(
          "SELECT s.*, (SELECT COUNT(*) FROM products p WHERE p.store_id = s.id AND p.available = 1) as product_count FROM stores s WHERE s.id = ? AND s.status = 'APPROVED'",
        )
          .bind(storeId)
          .first();
        if (!store) return json({ error: "Store not found" }, 404, cors);
        return json({ store }, 200, cors);
      }

      const storeProductsMatch = path.match(/^\/v1\/stores\/([^/]+)\/products$/);
      if (storeProductsMatch && method === "GET") {
        const storeId = decodeURIComponent(storeProductsMatch[1]);
        const res = await env.DB.prepare("SELECT * FROM products WHERE store_id = ? AND available = 1 ORDER BY bestseller DESC, created_at DESC")
          .bind(storeId)
          .all();
        return json({ products: res.results || [] }, 200, cors);
      }

      // Nearby available approved drivers for dispatch routing (safe projection, no payout/email leak)
      if (path === "/v1/drivers/nearby" && method === "GET") {
        const auth = await requireAuth(req, env, ["MERCHANT", "ADMIN"]);
        if ("error" in auth) return auth.error;
        const latParam = Number(url.searchParams.get("lat") || 0);
        const lngParam = Number(url.searchParams.get("lng") || 0);
        const maxRadius = Math.max(1, Math.min(200, Number(url.searchParams.get("radiusKm") || 25)));
        const hasOrigin = Number.isFinite(latParam) && Number.isFinite(lngParam) && latParam !== 0 && lngParam !== 0;
        const rows = await env.DB.prepare(
          `SELECT d.user_id, u.name, d.vehicle_type, d.vehicle_plate, d.zone_id, d.availability_status,
                  d.last_lat, d.last_lng, d.completed_deliveries, d.updated_at
           FROM drivers d JOIN users u ON u.id = d.user_id
           WHERE d.approval_status = 'APPROVED' AND d.availability_status = 'AVAILABLE' AND u.suspended = 0
           LIMIT 50`,
        ).all<any>();
        const drivers = (rows.results || [])
          .map((d) => {
            const distKm = hasOrigin ? haversineKm(latParam, lngParam, Number(d.last_lat || 0), Number(d.last_lng || 0)) : 0;
            const etaMin = distKm > 0 ? Math.max(2, Math.min(120, Math.round((distKm / 28) * 60))) : 0;
            return { ...d, distance_km: distKm, eta_minutes: etaMin };
          })
          .filter((d) => !hasOrigin || d.distance_km === 0 || d.distance_km <= maxRadius)
          .sort((a, b) => a.distance_km - b.distance_km);
        return json({ drivers }, 200, cors);
      }

      // === DEVICE TOKENS & NOTIFICATIONS ===
      if (path === "/v1/devices/register" && method === "POST") {
        const auth = await requireAuth(req, env);
        if ("error" in auth) return auth.error;
        const body = await readJson<{ fcmToken?: string; platform?: string }>(req);
        if (!body?.fcmToken || body.fcmToken.length < 20) return json({ error: "Invalid fcmToken" }, 400, cors);
        await env.DB.prepare(
          "INSERT INTO device_tokens (id, user_id, role, fcm_token, platform, updated_at) VALUES (?, ?, ?, ?, ?, ?) ON CONFLICT(fcm_token) DO UPDATE SET user_id = excluded.user_id, role = excluded.role, updated_at = excluded.updated_at",
        )
          .bind(newId("dev"), auth.user.sub, auth.user.role, body.fcmToken, body.platform || "android", Date.now())
          .run();
        return json({ ok: true }, 200, cors);
      }

      if (path === "/v1/notifications" && method === "GET") {
        const auth = await requireAuth(req, env);
        if ("error" in auth) return auth.error;
        const res = await env.DB.prepare("SELECT * FROM notifications WHERE recipient_id = ? ORDER BY created_at DESC LIMIT 50")
          .bind(auth.user.sub)
          .all();
        return json({ notifications: res.results || [] }, 200, cors);
      }

      const notifReadMatch = path.match(/^\/v1\/notifications\/([^/]+)\/read$/);
      if (notifReadMatch && method === "PATCH") {
        const auth = await requireAuth(req, env);
        if ("error" in auth) return auth.error;
        const notifId = decodeURIComponent(notifReadMatch[1]);
        const res = await env.DB.prepare("UPDATE notifications SET read_flag = 1 WHERE id = ? AND recipient_id = ?")
          .bind(notifId, auth.user.sub)
          .run();
        if (!res.meta.changes) return json({ error: "Notification not found" }, 404, cors);
        return json({ ok: true }, 200, cors);
      }

      // === IMAGE UPLOAD RELAY (zero bot token in Android) ===
      if ((path === "/v1/upload" || path === "/upload") && method === "POST") {
        const auth = await requireAuth(req, env, ["MERCHANT", "DRIVER", "ADMIN"]);
        if ("error" in auth) return auth.error;
        if (!env.TELEGRAM_BOT_TOKEN || !env.TELEGRAM_CHAT_ID) {
          return json({ error: "Image upload storage secrets are not configured on the Worker" }, 503, cors);
        }
        const form = await req.formData();
        const file = form.get("file");
        if (!(file instanceof File)) return json({ error: "Missing multipart file field" }, 400, cors);
        if (!file.type.startsWith("image/") || file.size > 5 * 1024 * 1024) {
          return json({ error: "Only images up to 5MB are allowed" }, 400, cors);
        }
        const tgForm = new FormData();
        tgForm.append("chat_id", env.TELEGRAM_CHAT_ID);
        tgForm.append("photo", file, file.name);
        const tgRes = await fetch(`https://api.telegram.org/bot${env.TELEGRAM_BOT_TOKEN}/sendPhoto`, {
          method: "POST",
          body: tgForm,
        });
        if (!tgRes.ok) return json({ error: "Upstream upload failed" }, 502, cors);
        const tgJson = (await tgRes.json()) as { result?: { photo?: Array<{ file_id: string }> } };
        const fileId = tgJson.result?.photo?.slice(-1)[0]?.file_id;
        if (!fileId) return json({ error: "Upload response missing file_id" }, 502, cors);
        const fileInfoRes = await fetch(`https://api.telegram.org/bot${env.TELEGRAM_BOT_TOKEN}/getFile?file_id=${encodeURIComponent(fileId)}`);
        const fileInfo = (await fileInfoRes.json()) as { result?: { file_path?: string } };
        const filePath = fileInfo.result?.file_path;
        return json({ file_id: fileId, url: filePath ? `${url.origin}/v1/media/${encodeURIComponent(fileId)}` : "" }, 201, cors);
      }

      // Safe image proxy — never exposes TELEGRAM_BOT_TOKEN to clients
      const mediaMatch = path.match(/^\/v1\/media\/([^/]+)$/);
      if (mediaMatch && method === "GET") {
        if (!env.TELEGRAM_BOT_TOKEN) return json({ error: "Media proxy not configured" }, 503, cors);
        const fileId = decodeURIComponent(mediaMatch[1]);
        if (!/^[A-Za-z0-9_-]{8,160}$/.test(fileId)) return json({ error: "Invalid file id" }, 400, cors);
        const infoRes = await fetch(`https://api.telegram.org/bot${env.TELEGRAM_BOT_TOKEN}/getFile?file_id=${encodeURIComponent(fileId)}`);
        if (!infoRes.ok) return json({ error: "Media not found" }, 404, cors);
        const info = (await infoRes.json()) as { result?: { file_path?: string } };
        const fp = info.result?.file_path;
        if (!fp || fp.includes("..")) return json({ error: "Media unavailable" }, 404, cors);
        const fileRes = await fetch(`https://api.telegram.org/file/bot${env.TELEGRAM_BOT_TOKEN}/${fp}`);
        if (!fileRes.ok) return json({ error: "Media fetch failed" }, 502, cors);
        const rawType = fileRes.headers.get("Content-Type") || "image/jpeg";
        const safeType = rawType.startsWith("image/") ? rawType : "image/jpeg";
        return new Response(fileRes.body, {
          status: 200,
          headers: {
            "Content-Type": safeType,
            "Cache-Control": "public, max-age=86400",
            "X-Content-Type-Options": "nosniff",
            ...cors,
          },
        });
      }

      // === CUSTOMER ORDERS ===
      if (path === "/v1/orders" && method === "POST") {
        const auth = await requireAuth(req, env, ["CUSTOMER"]);
        if ("error" in auth) return auth.error;
        const body = await readJson<{
          storeId?: string;
          items?: Array<{ productId: string; qty: number }>;
          deliveryAddress?: string;
          customerPhone?: string;
          customerLat?: number;
          customerLng?: number;
          couponCode?: string;
          notes?: string;
        }>(req);
        if (!body?.storeId || !Array.isArray(body.items) || body.items.length === 0 || !body.deliveryAddress?.trim()) {
          return json({ error: "storeId, non-empty items, and deliveryAddress are required" }, 400, cors);
        }
        const store = await env.DB.prepare("SELECT * FROM stores WHERE id = ? AND status = 'APPROVED'").bind(body.storeId).first<any>();
        if (!store || store.open_now !== 1) return json({ error: "Store is unavailable or closed" }, 400, cors);

        let subtotal = 0;
        const verifiedItems: Array<{ productId: string; name: string; qty: number; unitPrice: number }> = [];
        for (const reqItem of body.items) {
          const qty = Math.floor(Number(reqItem.qty) || 0);
          if (!reqItem.productId || qty <= 0 || qty > 50) return json({ error: "Invalid item quantity" }, 400, cors);
          const prod = await env.DB.prepare("SELECT id, name_ar, price, available FROM products WHERE id = ? AND store_id = ?")
            .bind(reqItem.productId, store.id)
            .first<{ id: string; name_ar: string; price: number; available: number }>();
          if (!prod || prod.available !== 1) return json({ error: `Product unavailable: ${reqItem.productId}` }, 400, cors);
          subtotal += prod.price * qty;
          verifiedItems.push({ productId: prod.id, name: prod.name_ar, qty, unitPrice: prod.price });
        }

        let couponPct = 0;
        let maxDiscount = 0;
        let minOrder = 0;
        let appliedCoupon = "";
        if (body.couponCode?.trim()) {
          const c = await env.DB.prepare("SELECT * FROM coupons WHERE code = ? AND active = 1")
            .bind(body.couponCode.trim().toUpperCase())
            .first<{ code: string; discount_percent: number; max_discount: number; min_order: number }>();
          if (c) {
            couponPct = c.discount_percent;
            maxDiscount = c.max_discount;
            minOrder = c.min_order;
            appliedCoupon = c.code;
          }
        }

        const [zone, settings] = await Promise.all([
          store.zone_id
            ? env.DB.prepare("SELECT delivery_fee, driver_payout FROM delivery_zones WHERE id = ?").bind(store.zone_id).first<{ delivery_fee: number; driver_payout: number }>()
            : Promise.resolve(null),
          env.DB.prepare("SELECT default_commission_percent, default_delivery_fee, default_driver_payout FROM app_settings WHERE id = 'global'")
            .first<{ default_commission_percent: number; default_delivery_fee: number; default_driver_payout: number }>(),
        ]);
        const defaultComm = settings?.default_commission_percent ?? Number(env.DEFAULT_COMMISSION_PERCENT || 10);
        const defaultFee = settings?.default_delivery_fee ?? Number(env.DEFAULT_DELIVERY_FEE || 20);
        const defaultPayout = settings?.default_driver_payout ?? Number(env.DEFAULT_DRIVER_PAYOUT || 15);
        const commPct = store.commission_percent >= 0 ? store.commission_percent : defaultComm;
        const totals = calculateOrderTotals({
          subtotal,
          discountPercent: couponPct,
          maxDiscount,
          minOrder,
          deliveryFee: zone?.delivery_fee ?? store.delivery_fee ?? defaultFee,
          commissionPercent: commPct,
          driverPayout: zone?.driver_payout ?? defaultPayout,
          deliveryType: store.delivery_type,
        });

        const orderId = newId("ord");
        const now = Date.now();
        await env.DB.prepare(
          `INSERT INTO orders (
            id, customer_id, customer_name, customer_phone, delivery_address, customer_lat, customer_lng,
            store_id, store_owner_id, store_name, store_lat, store_lng, delivery_type, zone_id,
            items_json, subtotal, discount, coupon_code, delivery_fee, commission_amount, vendor_net,
            driver_payout, total, notes, status, created_at, updated_at
          ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING', ?, ?)`,
        )
          .bind(
            orderId,
            auth.user.sub,
            auth.user.name,
            (body.customerPhone || "").trim(),
            body.deliveryAddress.trim(),
            Number(body.customerLat || 0),
            Number(body.customerLng || 0),
            store.id,
            store.owner_id,
            store.name_ar,
            store.latitude,
            store.longitude,
            store.delivery_type,
            store.zone_id || "",
            JSON.stringify(verifiedItems),
            totals.subtotal,
            totals.discount,
            appliedCoupon,
            totals.deliveryFee,
            totals.commissionAmount,
            totals.vendorNet,
            totals.driverPayout,
            totals.total,
            (body.notes || "").trim(),
            now,
            now,
          )
          .run();

        await recordHistory(env, orderId, "PENDING", auth.user, "Order created by customer");
        await notifyUser(env, store.owner_id, "MERCHANT", `طلب جديد #${orderId}`, `${store.name_ar} — الإجمالي: ${totals.total}`, orderId);
        return json({ order: { id: orderId, status: "PENDING", ...totals, items: verifiedItems } }, 201, cors);
      }

      if (path === "/v1/orders/my" && method === "GET") {
        const auth = await requireAuth(req, env, ["CUSTOMER"]);
        if ("error" in auth) return auth.error;
        const res = await env.DB.prepare("SELECT * FROM orders WHERE customer_id = ? ORDER BY created_at DESC LIMIT 50")
          .bind(auth.user.sub)
          .all();
        return json({ orders: res.results || [] }, 200, cors);
      }

      const orderDetailMatch = path.match(/^\/v1\/orders\/([^/]+)$/);
      if (orderDetailMatch && method === "GET") {
        const auth = await requireAuth(req, env);
        if ("error" in auth) return auth.error;
        const orderId = decodeURIComponent(orderDetailMatch[1]);
        const order = await env.DB.prepare("SELECT * FROM orders WHERE id = ?").bind(orderId).first<any>();
        if (!order) return json({ error: "Order not found" }, 404, cors);
        const allowed =
          auth.user.role === "ADMIN" ||
          order.customer_id === auth.user.sub ||
          order.store_owner_id === auth.user.sub ||
          order.driver_id === auth.user.sub;
        if (!allowed) return json({ error: "Forbidden" }, 403, cors);
        return json({ order }, 200, cors);
      }

      const trackingMatch = path.match(/^\/v1\/orders\/([^/]+)\/tracking$/);
      if (trackingMatch && method === "GET") {
        const auth = await requireAuth(req, env);
        if ("error" in auth) return auth.error;
        const orderId = decodeURIComponent(trackingMatch[1]);
        const order = await env.DB.prepare("SELECT * FROM orders WHERE id = ?").bind(orderId).first<any>();
        if (!order) return json({ error: "Order not found" }, 404, cors);
        const allowed =
          auth.user.role === "ADMIN" ||
          order.customer_id === auth.user.sub ||
          order.store_owner_id === auth.user.sub ||
          order.driver_id === auth.user.sub;
        if (!allowed) return json({ error: "Forbidden" }, 403, cors);
        const history = await env.DB.prepare("SELECT status, actor_role, note, created_at FROM order_status_history WHERE order_id = ? ORDER BY created_at ASC")
          .bind(orderId)
          .all();
        return json({ order, history: history.results || [] }, 200, cors);
      }

      const reviewMatch = path.match(/^\/v1\/orders\/([^/]+)\/review$/);
      if (reviewMatch && method === "POST") {
        const auth = await requireAuth(req, env, ["CUSTOMER"]);
        if ("error" in auth) return auth.error;
        const orderId = decodeURIComponent(reviewMatch[1]);
        const order = await env.DB.prepare("SELECT * FROM orders WHERE id = ?").bind(orderId).first<any>();
        if (!order) return json({ error: "Order not found" }, 404, cors);
        if (order.customer_id !== auth.user.sub) return json({ error: "Forbidden" }, 403, cors);
        if (order.status !== "DELIVERED") return json({ error: "Only DELIVERED orders can be reviewed" }, 409, cors);
        const body = await readJson<{ rating?: number; comment?: string; targetType?: string }>(req);
        const rating = Math.round(Number(body?.rating || 0));
        if (rating < 1 || rating > 5) return json({ error: "Rating must be between 1 and 5" }, 400, cors);
        const targetType = (body?.targetType || "STORE").toUpperCase() === "DRIVER" ? "DRIVER" : "STORE";
        const targetId = targetType === "DRIVER" ? order.driver_id : order.store_id;
        if (!targetId) return json({ error: "Review target unavailable" }, 400, cors);
        const dup = await env.DB.prepare("SELECT id FROM reviews WHERE order_id = ? AND user_id = ? AND target_type = ?")
          .bind(orderId, auth.user.sub, targetType)
          .first();
        if (dup) return json({ error: "Already reviewed" }, 409, cors);
        const id = newId("rev");
        await env.DB.prepare(
          "INSERT INTO reviews (id, order_id, user_id, target_type, target_id, rating, comment, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
        )
          .bind(id, orderId, auth.user.sub, targetType, targetId, rating, String(body?.comment || "").trim().slice(0, 500), Date.now())
          .run();
        if (targetType === "STORE") {
          const stats = await env.DB.prepare("SELECT COUNT(*) as c, COALESCE(AVG(rating), 0) as avg_r FROM reviews WHERE target_type = 'STORE' AND target_id = ?")
            .bind(targetId)
            .first<{ c: number; avg_r: number }>();
          await env.DB.prepare("UPDATE stores SET rating_avg = ?, rating_count = ?, updated_at = ? WHERE id = ?")
            .bind(round2(stats?.avg_r || rating), stats?.c || 1, Date.now(), targetId)
            .run();
        }
        return json({ id, rating, targetType, targetId }, 201, cors);
      }

      // === MERCHANT ROUTES ===
      if (path === "/v1/merchant/stores" && method === "GET") {
        const auth = await requireAuth(req, env, ["MERCHANT", "ADMIN"]);
        if ("error" in auth) return auth.error;
        const res = await env.DB.prepare("SELECT * FROM stores WHERE owner_id = ? ORDER BY created_at DESC").bind(auth.user.sub).all();
        return json({ stores: res.results || [] }, 200, cors);
      }

      if (path === "/v1/merchant/stores" && method === "POST") {
        const auth = await requireAuth(req, env, ["MERCHANT", "ADMIN"]);
        if ("error" in auth) return auth.error;
        const b = await readJson<any>(req);
        if (!b?.nameAr?.trim() || !b?.address?.trim()) return json({ error: "nameAr and address are required" }, 400, cors);
        const id = newId("str");
        const now = Date.now();
        await env.DB.prepare(
          `INSERT INTO stores (id, owner_id, name_ar, name_en, description_ar, category_id, phone, address, zone_id, latitude, longitude, open_hours, delivery_fee, min_order, status, created_at, updated_at)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING', ?, ?)`,
        )
          .bind(
            id,
            auth.user.sub,
            b.nameAr.trim(),
            (b.nameEn || "").trim(),
            (b.descriptionAr || "").trim(),
            (b.categoryId || "general").trim(),
            (b.phone || "").trim(),
            b.address.trim(),
            (b.zoneId || "").trim(),
            Number(b.latitude || 0),
            Number(b.longitude || 0),
            (b.openHours || "09:00 - 23:00").trim(),
            Number(b.deliveryFee ?? 20),
            Number(b.minOrder ?? 0),
            now,
            now,
          )
          .run();
        return json({ id, status: "PENDING" }, 201, cors);
      }

      const merchantStorePatch = path.match(/^\/v1\/merchant\/stores\/([^/]+)$/);
      if (merchantStorePatch && method === "PATCH") {
        const auth = await requireAuth(req, env, ["MERCHANT", "ADMIN"]);
        if ("error" in auth) return auth.error;
        const storeId = decodeURIComponent(merchantStorePatch[1]);
        const store = await env.DB.prepare("SELECT owner_id FROM stores WHERE id = ?").bind(storeId).first<{ owner_id: string }>();
        if (!store) return json({ error: "Store not found" }, 404, cors);
        if (auth.user.role !== "ADMIN" && store.owner_id !== auth.user.sub) return json({ error: "Forbidden" }, 403, cors);
        const b = await readJson<any>(req);
        await env.DB.prepare(
          "UPDATE stores SET name_ar = COALESCE(?, name_ar), description_ar = COALESCE(?, description_ar), open_hours = COALESCE(?, open_hours), open_now = COALESCE(?, open_now), phone = COALESCE(?, phone), logo_url = COALESCE(?, logo_url), cover_url = COALESCE(?, cover_url), updated_at = ? WHERE id = ?",
        )
          .bind(
            b?.nameAr ?? null,
            b?.descriptionAr ?? null,
            b?.openHours ?? null,
            typeof b?.openNow === "boolean" ? (b.openNow ? 1 : 0) : null,
            b?.phone ?? null,
            b?.logoUrl ?? null,
            b?.coverUrl ?? null,
            Date.now(),
            storeId,
          )
          .run();
        return json({ ok: true }, 200, cors);
      }

      const merchantAddProd = path.match(/^\/v1\/merchant\/stores\/([^/]+)\/products$/);
      if (merchantAddProd && method === "GET") {
        const auth = await requireAuth(req, env, ["MERCHANT", "ADMIN"]);
        if ("error" in auth) return auth.error;
        const storeId = decodeURIComponent(merchantAddProd[1]);
        const store = await env.DB.prepare("SELECT owner_id FROM stores WHERE id = ?").bind(storeId).first<{ owner_id: string }>();
        if (!store) return json({ error: "Store not found" }, 404, cors);
        if (auth.user.role !== "ADMIN" && store.owner_id !== auth.user.sub) return json({ error: "Forbidden" }, 403, cors);
        const res = await env.DB.prepare("SELECT * FROM products WHERE store_id = ? ORDER BY created_at DESC").bind(storeId).all();
        return json({ products: res.results || [] }, 200, cors);
      }

      if (merchantAddProd && method === "POST") {
        const auth = await requireAuth(req, env, ["MERCHANT", "ADMIN"]);
        if ("error" in auth) return auth.error;
        const storeId = decodeURIComponent(merchantAddProd[1]);
        const store = await env.DB.prepare("SELECT owner_id, category_id FROM stores WHERE id = ?").bind(storeId).first<{ owner_id: string; category_id: string }>();
        if (!store) return json({ error: "Store not found" }, 404, cors);
        if (auth.user.role !== "ADMIN" && store.owner_id !== auth.user.sub) return json({ error: "Forbidden" }, 403, cors);
        const b = await readJson<any>(req);
        const price = Number(b?.price || 0);
        if (!b?.nameAr?.trim() || price <= 0) return json({ error: "nameAr and positive price required" }, 400, cors);
        const id = newId("prd");
        const now = Date.now();
        await env.DB.prepare(
          "INSERT INTO products (id, store_id, owner_id, category_id, name_ar, name_en, description_ar, price, original_price, image_url, stock, available, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, ?, ?)",
        )
          .bind(id, storeId, store.owner_id, b.categoryId || store.category_id, b.nameAr.trim(), (b.nameEn || "").trim(), (b.descriptionAr || "").trim(), price, Number(b.originalPrice || 0), (b.imageUrl || "").trim(), Math.max(0, Math.floor(Number(b.stock || 0))), now, now)
          .run();
        return json({ id }, 201, cors);
      }

      const merchantProdMatch = path.match(/^\/v1\/merchant\/products\/([^/]+)$/);
      if (merchantProdMatch && (method === "PATCH" || method === "DELETE")) {
        const auth = await requireAuth(req, env, ["MERCHANT", "ADMIN"]);
        if ("error" in auth) return auth.error;
        const prodId = decodeURIComponent(merchantProdMatch[1]);
        const prod = await env.DB.prepare("SELECT owner_id FROM products WHERE id = ?").bind(prodId).first<{ owner_id: string }>();
        if (!prod) return json({ error: "Product not found" }, 404, cors);
        if (auth.user.role !== "ADMIN" && prod.owner_id !== auth.user.sub) return json({ error: "Forbidden" }, 403, cors);
        if (method === "DELETE") {
          await env.DB.prepare("DELETE FROM products WHERE id = ?").bind(prodId).run();
          return json({ ok: true }, 200, cors);
        }
        const b = await readJson<any>(req);
        if (b?.price !== undefined && Number(b.price) <= 0) return json({ error: "Price must be positive" }, 400, cors);
        await env.DB.prepare(
          "UPDATE products SET name_ar = COALESCE(?, name_ar), price = COALESCE(?, price), original_price = COALESCE(?, original_price), stock = COALESCE(?, stock), available = COALESCE(?, available), image_url = COALESCE(?, image_url), updated_at = ? WHERE id = ?",
        )
          .bind(
            b?.nameAr ?? null,
            b?.price !== undefined ? Number(b.price) : null,
            b?.originalPrice !== undefined ? Number(b.originalPrice) : null,
            b?.stock !== undefined ? Math.max(0, Math.floor(Number(b.stock))) : null,
            typeof b?.available === "boolean" ? (b.available ? 1 : 0) : null,
            b?.imageUrl ?? null,
            Date.now(),
            prodId,
          )
          .run();
        return json({ ok: true }, 200, cors);
      }

      if (path === "/v1/merchant/orders" && method === "GET") {
        const auth = await requireAuth(req, env, ["MERCHANT", "ADMIN"]);
        if ("error" in auth) return auth.error;
        const res = await env.DB.prepare("SELECT * FROM orders WHERE store_owner_id = ? ORDER BY created_at DESC LIMIT 100")
          .bind(auth.user.sub)
          .all();
        return json({ orders: res.results || [] }, 200, cors);
      }

      if (path === "/v1/merchant/reports" && method === "GET") {
        const auth = await requireAuth(req, env, ["MERCHANT", "ADMIN"]);
        if ("error" in auth) return auth.error;
        const row = await env.DB.prepare(
          "SELECT COUNT(*) as delivered_orders, COALESCE(SUM(gross_amount), 0) as gross_sales, COALESCE(SUM(commission_amount), 0) as total_commission, COALESCE(SUM(vendor_net), 0) as net_earnings FROM ledger_entries WHERE store_owner_id = ?",
        )
          .bind(auth.user.sub)
          .first();
        return json({ report: row || { delivered_orders: 0, gross_sales: 0, total_commission: 0, net_earnings: 0 } }, 200, cors);
      }

      // === ORDER TRANSITIONS (Atomic RBAC Lifecycle) ===
      const orderAction = path.match(/^\/v1\/orders\/([^/]+)\/(accept|reject|prepare|ready|claim|arrived-store|pickup|on-the-way|deliver|cancel)$/);
      if (orderAction && method === "POST") {
        const auth = await requireAuth(req, env);
        if ("error" in auth) return auth.error;
        const orderId = decodeURIComponent(orderAction[1]);
        const action = orderAction[2];
        const body = (await readJson<any>(req)) || {};
        const order = await env.DB.prepare("SELECT * FROM orders WHERE id = ?").bind(orderId).first<any>();
        if (!order) return json({ error: "Order not found" }, 404, cors);

        const now = Date.now();
        if (action === "cancel") {
          if (order.customer_id !== auth.user.sub && auth.user.role !== "ADMIN") return json({ error: "Forbidden" }, 403, cors);
          if (order.status !== "PENDING") return json({ error: "Order can only be cancelled while PENDING" }, 409, cors);
          await env.DB.prepare("UPDATE orders SET status = 'CANCELLED', reject_reason = ?, updated_at = ? WHERE id = ?")
            .bind(String(body.reason || "Cancelled by customer"), now, orderId).run();
          await recordHistory(env, orderId, "CANCELLED", auth.user, String(body.reason || ""));
          await notifyUser(env, order.store_owner_id, "MERCHANT", `تم إلغاء الطلب #${orderId}`, "ألغى العميل الطلب", orderId);
          return json({ ok: true, status: "CANCELLED" }, 200, cors);
        }

        if (["accept", "reject", "prepare", "ready"].includes(action)) {
          if (order.store_owner_id !== auth.user.sub && auth.user.role !== "ADMIN") return json({ error: "Forbidden" }, 403, cors);
          if (action === "accept") {
            const prep = Math.max(5, Math.min(180, Math.floor(Number(body.prepMinutes || 20))));
            const res = await env.DB.prepare("UPDATE orders SET status = 'ACCEPTED', prep_minutes = ?, updated_at = ? WHERE id = ? AND status = 'PENDING'")
              .bind(prep, now, orderId).run();
            if (!res.meta.changes) return json({ error: "Order must be PENDING to accept" }, 409, cors);
            await recordHistory(env, orderId, "ACCEPTED", auth.user, `Prep time: ${prep} min`);
            await notifyUser(env, order.customer_id, "CUSTOMER", `تم قبول طلبك #${orderId}`, `وقت التجهيز المتوقع: ${prep} دقيقة`, orderId);
            return json({ ok: true, status: "ACCEPTED", prepMinutes: prep }, 200, cors);
          }
          if (action === "reject") {
            const res = await env.DB.prepare("UPDATE orders SET status = 'CANCELLED', reject_reason = ?, updated_at = ? WHERE id = ? AND status IN ('PENDING','ACCEPTED')")
              .bind(String(body.reason || "Rejected by merchant"), now, orderId).run();
            if (!res.meta.changes) return json({ error: "Order cannot be rejected in current status" }, 409, cors);
            await recordHistory(env, orderId, "CANCELLED", auth.user, String(body.reason || ""));
            await notifyUser(env, order.customer_id, "CUSTOMER", `تعذر تنفيذ طلبك #${orderId}`, String(body.reason || "اعتذر المتجر"), orderId);
            return json({ ok: true, status: "CANCELLED" }, 200, cors);
          }
          if (action === "prepare") {
            const res = await env.DB.prepare("UPDATE orders SET status = 'PREPARING', updated_at = ? WHERE id = ? AND status = 'ACCEPTED'")
              .bind(now, orderId).run();
            if (!res.meta.changes) return json({ error: "Order must be ACCEPTED to prepare" }, 409, cors);
            await recordHistory(env, orderId, "PREPARING", auth.user);
            await notifyUser(env, order.customer_id, "CUSTOMER", `جاري تجهيز طلبك #${orderId}`, `${order.store_name} يجهز طلبك الآن`, orderId);
            return json({ ok: true, status: "PREPARING" }, 200, cors);
          }
          if (action === "ready") {
            const nextStatus = order.delivery_type === "PLATFORM" ? "WAITING_FOR_DRIVER" : "READY";
            const res = await env.DB.prepare("UPDATE orders SET status = ?, updated_at = ? WHERE id = ? AND status IN ('ACCEPTED','PREPARING')")
              .bind(nextStatus, now, orderId).run();
            if (!res.meta.changes) return json({ error: "Order must be ACCEPTED or PREPARING to mark ready" }, 409, cors);
            await recordHistory(env, orderId, nextStatus, auth.user);
            if (nextStatus === "WAITING_FOR_DRIVER") {
              const drvList = await env.DB.prepare("SELECT user_id FROM drivers WHERE approval_status = 'APPROVED' AND availability_status = 'AVAILABLE' LIMIT 20").all<{ user_id: string }>();
              for (const d of drvList.results || []) {
                await notifyUser(env, d.user_id, "DRIVER", `طلب متاح للتوصيل #${orderId}`, `${order.store_name} → ${order.delivery_address}`, orderId);
              }
            }
            return json({ ok: true, status: nextStatus }, 200, cors);
          }
        }

        if (action === "claim") {
          if (auth.user.role !== "DRIVER") return json({ error: "Only DRIVER can claim orders" }, 403, cors);
          const drv = await env.DB.prepare("SELECT d.*, u.phone FROM drivers d JOIN users u ON u.id = d.user_id WHERE d.user_id = ?")
            .bind(auth.user.sub).first<any>();
          if (!drv || drv.approval_status !== "APPROVED") return json({ error: "Driver account not approved yet" }, 403, cors);
          const res = await env.DB.prepare(
            "UPDATE orders SET driver_id = ?, driver_name = ?, driver_phone = ?, driver_lat = ?, driver_lng = ?, status = 'DRIVER_ASSIGNED', updated_at = ? WHERE id = ? AND driver_id = '' AND status = 'WAITING_FOR_DRIVER'",
          )
            .bind(auth.user.sub, auth.user.name, drv.phone || "", drv.last_lat || order.store_lat, drv.last_lng || order.store_lng, now, orderId)
            .run();
          if (!res.meta.changes) return json({ error: "Order already claimed or unavailable" }, 409, cors);
          await recordHistory(env, orderId, "DRIVER_ASSIGNED", auth.user);
          await notifyUser(env, order.customer_id, "CUSTOMER", `تم تعيين مندوب #${orderId}`, `المندوب ${auth.user.name} في طريقه للمتجر`, orderId);
          return json({ ok: true, status: "DRIVER_ASSIGNED" }, 200, cors);
        }

        if (["arrived-store", "pickup", "on-the-way", "deliver"].includes(action)) {
          if (order.driver_id !== auth.user.sub && auth.user.role !== "ADMIN") return json({ error: "Only assigned driver can update delivery" }, 403, cors);
          if (action === "arrived-store") {
            if (order.status !== "DRIVER_ASSIGNED") return json({ error: "Order must be DRIVER_ASSIGNED" }, 409, cors);
            await env.DB.prepare("UPDATE orders SET updated_at = ? WHERE id = ? AND status = 'DRIVER_ASSIGNED'").bind(now, orderId).run();
            await recordHistory(env, orderId, "ARRIVED_AT_STORE", auth.user, "وصل المندوب إلى المتجر للاستلام");
            await notifyUser(env, order.store_owner_id, "MERCHANT", `وصل المندوب للمتجر #${orderId}`, `المندوب ${auth.user.name} وصل لاستلام الطلب`, orderId);
            await notifyUser(env, order.customer_id, "CUSTOMER", `وصل المندوب للمتجر #${orderId}`, "جاري استلام طلبك من المتجر الآن", orderId);
            return json({ ok: true, status: "ARRIVED_AT_STORE" }, 200, cors);
          }
          if (action === "pickup") {
            const res = await env.DB.prepare("UPDATE orders SET status = 'PICKED_UP', updated_at = ? WHERE id = ? AND status = 'DRIVER_ASSIGNED'").bind(now, orderId).run();
            if (!res.meta.changes) return json({ error: "Order must be DRIVER_ASSIGNED" }, 409, cors);
            await recordHistory(env, orderId, "PICKED_UP", auth.user);
            await notifyUser(env, order.customer_id, "CUSTOMER", `استلم المندوب طلبك #${orderId}`, "في انتظار التحرك إليك", orderId);
            return json({ ok: true, status: "PICKED_UP" }, 200, cors);
          }
          if (action === "on-the-way") {
            const res = await env.DB.prepare("UPDATE orders SET status = 'ON_THE_WAY', updated_at = ? WHERE id = ? AND status = 'PICKED_UP'").bind(now, orderId).run();
            if (!res.meta.changes) return json({ error: "Order must be PICKED_UP" }, 409, cors);
            await recordHistory(env, orderId, "ON_THE_WAY", auth.user);
            await notifyUser(env, order.customer_id, "CUSTOMER", `المندوب في الطريق إليك #${orderId}`, "تابع موقع المندوب على الخريطة الحية", orderId);
            return json({ ok: true, status: "ON_THE_WAY" }, 200, cors);
          }
          if (action === "deliver") {
            const res = await env.DB.prepare(
              "UPDATE orders SET status = 'DELIVERED', payment_status = 'COLLECTED', driver_lat = customer_lat, driver_lng = customer_lng, updated_at = ? WHERE id = ? AND status IN ('PICKED_UP','ON_THE_WAY')",
            ).bind(now, orderId).run();
            if (!res.meta.changes) return json({ error: "Order must be PICKED_UP or ON_THE_WAY to deliver" }, 409, cors);

            // Atomic ledger accounting record + driver earnings update
            await env.DB.batch([
              env.DB.prepare(
                "INSERT OR IGNORE INTO ledger_entries (id, order_id, store_id, store_owner_id, driver_id, gross_amount, commission_amount, vendor_net, driver_payout, total_collected, status, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'RECORDED', ?)",
              ).bind(newId("led"), orderId, order.store_id, order.store_owner_id, order.driver_id, order.subtotal, order.commission_amount, order.vendor_net, order.driver_payout, order.total, now),
              env.DB.prepare(
                "UPDATE drivers SET completed_deliveries = completed_deliveries + 1, total_earnings = total_earnings + ?, unsettled_balance = unsettled_balance + ?, updated_at = ? WHERE user_id = ?",
              ).bind(order.driver_payout, order.driver_payout, now, order.driver_id),
            ]);
            await recordHistory(env, orderId, "DELIVERED", auth.user, "Payment collected on delivery");
            await notifyUser(env, order.customer_id, "CUSTOMER", `تم توصيل طلبك #${orderId}`, "شكراً لاختيارك واصل! قيّم تجربتك الآن", orderId);
            await notifyUser(env, order.store_owner_id, "MERCHANT", `اكتمل الطلب #${orderId}`, `صافي المتجر المضاف: ${order.vendor_net}`, orderId);
            return json({ ok: true, status: "DELIVERED", paymentStatus: "COLLECTED" }, 200, cors);
          }
        }
      }

      // === DRIVER ROUTES ===
      if (path === "/v1/driver/profile" && method === "GET") {
        const auth = await requireAuth(req, env, ["DRIVER"]);
        if ("error" in auth) return auth.error;
        const row = await env.DB.prepare("SELECT d.*, u.name, u.phone, u.email FROM drivers d JOIN users u ON u.id = d.user_id WHERE d.user_id = ?")
          .bind(auth.user.sub).first();
        return json({ driver: row }, 200, cors);
      }

      if (path === "/v1/driver/availability" && method === "PATCH") {
        const auth = await requireAuth(req, env, ["DRIVER"]);
        if ("error" in auth) return auth.error;
        const b = await readJson<{ status?: string }>(req);
        const st = (b?.status || "OFFLINE").toUpperCase();
        if (!["AVAILABLE", "BUSY", "OFFLINE"].includes(st)) return json({ error: "Invalid availability status" }, 400, cors);
        await env.DB.prepare("UPDATE drivers SET availability_status = ?, updated_at = ? WHERE user_id = ?")
          .bind(st, Date.now(), auth.user.sub).run();
        return json({ ok: true, availabilityStatus: st }, 200, cors);
      }

      if (path === "/v1/driver/location" && method === "POST") {
        const auth = await requireAuth(req, env, ["DRIVER"]);
        if ("error" in auth) return auth.error;
        const b = await readJson<{ lat?: number; lng?: number; orderId?: string }>(req);
        const lat = Number(b?.lat);
        const lng = Number(b?.lng);
        if (!Number.isFinite(lat) || !Number.isFinite(lng) || lat < -90 || lat > 90 || lng < -180 || lng > 180) {
          return json({ error: "Invalid GPS coordinates" }, 400, cors);
        }
        const now = Date.now();
        await env.DB.prepare("UPDATE drivers SET last_lat = ?, last_lng = ?, updated_at = ? WHERE user_id = ?")
          .bind(lat, lng, now, auth.user.sub).run();
        await env.DB.prepare("UPDATE orders SET driver_lat = ?, driver_lng = ?, updated_at = ? WHERE driver_id = ? AND status IN ('DRIVER_ASSIGNED','PICKED_UP','ON_THE_WAY')")
          .bind(lat, lng, now, auth.user.sub).run();
        // Automatically notify customer once when driver is approaching (< 0.5 km) while ON_THE_WAY
        const activeOnWay = await env.DB.prepare(
          "SELECT id, customer_id, customer_lat, customer_lng FROM orders WHERE driver_id = ? AND status = 'ON_THE_WAY'",
        )
          .bind(auth.user.sub)
          .all<{ id: string; customer_id: string; customer_lat: number; customer_lng: number }>();
        for (const o of activeOnWay.results || []) {
          const distKm = haversineKm(lat, lng, o.customer_lat, o.customer_lng);
          if (distKm > 0 && distKm <= 0.5) {
            const already = await env.DB.prepare(
              "SELECT id FROM order_status_history WHERE order_id = ? AND status = 'APPROACHING_CUSTOMER' LIMIT 1",
            )
              .bind(o.id)
              .first();
            if (!already) {
              await recordHistory(env, o.id, "APPROACHING_CUSTOMER", auth.user, `المندوب على بُعد ${Math.round(distKm * 1000)} متر`);
              await notifyUser(env, o.customer_id, "CUSTOMER", `اقترب المندوب منك #${o.id}`, `يبعد حوالي ${Math.round(distKm * 1000)} متر عن موقعك`, o.id);
            }
          }
        }
        return json({ ok: true, lat, lng }, 200, cors);
      }

      if (path === "/v1/driver/orders/available" && method === "GET") {
        const auth = await requireAuth(req, env, ["DRIVER"]);
        if ("error" in auth) return auth.error;
        const drv = await env.DB.prepare("SELECT approval_status FROM drivers WHERE user_id = ?").bind(auth.user.sub).first<{ approval_status: string }>();
        if (!drv || drv.approval_status !== "APPROVED") return json({ orders: [], note: "Pending admin approval" }, 200, cors);
        const res = await env.DB.prepare("SELECT * FROM orders WHERE status = 'WAITING_FOR_DRIVER' AND driver_id = '' ORDER BY created_at DESC LIMIT 30").all();
        return json({ orders: res.results || [] }, 200, cors);
      }

      if (path === "/v1/driver/orders/assigned" && method === "GET") {
        const auth = await requireAuth(req, env, ["DRIVER"]);
        if ("error" in auth) return auth.error;
        const res = await env.DB.prepare("SELECT * FROM orders WHERE driver_id = ? ORDER BY created_at DESC LIMIT 50").bind(auth.user.sub).all();
        return json({ orders: res.results || [] }, 200, cors);
      }

      if (path === "/v1/driver/earnings" && method === "GET") {
        const auth = await requireAuth(req, env, ["DRIVER"]);
        if ("error" in auth) return auth.error;
        const summary = await env.DB.prepare(
          "SELECT completed_deliveries, total_earnings, unsettled_balance FROM drivers WHERE user_id = ?",
        )
          .bind(auth.user.sub)
          .first();
        const deliveries = await env.DB.prepare(
          "SELECT id, order_id, driver_payout, total_collected, status, created_at FROM ledger_entries WHERE driver_id = ? ORDER BY created_at DESC LIMIT 50",
        )
          .bind(auth.user.sub)
          .all();
        return json({
          summary: summary || { completed_deliveries: 0, total_earnings: 0, unsettled_balance: 0 },
          entries: deliveries.results || [],
        }, 200, cors);
      }

      if (path === "/v1/driver/payouts" && method === "GET") {
        const auth = await requireAuth(req, env, ["DRIVER"]);
        if ("error" in auth) return auth.error;
        const res = await env.DB.prepare(
          "SELECT id, driver_id, amount, payout_account, status, note, created_at, updated_at FROM driver_payouts WHERE driver_id = ? ORDER BY created_at DESC LIMIT 50",
        )
          .bind(auth.user.sub)
          .all();
        return json({ payouts: res.results || [] }, 200, cors);
      }

      if (path === "/v1/driver/payouts" && method === "POST") {
        const auth = await requireAuth(req, env, ["DRIVER"]);
        if ("error" in auth) return auth.error;
        const b = await readJson<{ amount?: number; payoutAccount?: string; note?: string }>(req);
        const amount = round2(Number(b?.amount));
        if (!Number.isFinite(amount) || amount <= 0) {
          return json({ error: "Amount must be a positive number" }, 400, cors);
        }
        const drv = await env.DB.prepare("SELECT payout_account, unsettled_balance, approval_status FROM drivers WHERE user_id = ?")
          .bind(auth.user.sub)
          .first<{ payout_account: string; unsettled_balance: number; approval_status: string }>();
        if (!drv || drv.approval_status !== "APPROVED") {
          return json({ error: "Driver account not approved" }, 403, cors);
        }
        const pendingSumRow = await env.DB.prepare(
          "SELECT COALESCE(SUM(amount), 0) as total_pending FROM driver_payouts WHERE driver_id = ? AND status IN ('PENDING','APPROVED')",
        )
          .bind(auth.user.sub)
          .first<{ total_pending: number }>();
        const availableToWithdraw = round2(Math.max(0, Number(drv.unsettled_balance || 0) - Number(pendingSumRow?.total_pending || 0)));
        if (amount > availableToWithdraw) {
          return json({ error: `الرصيد المتاح للسحب هو ${availableToWithdraw}` }, 409, cors);
        }
        const account = String(b?.payoutAccount ?? drv.payout_account ?? "").trim().slice(0, 120);
        if (account.length < 4) {
          return json({ error: "يرجى إدخال بيانات حساب التحويل أو المحفظة" }, 400, cors);
        }
        const note = String(b?.note ?? "").trim().slice(0, 200);
        const now = Date.now();
        const id = newId("pay");
        await env.DB.prepare(
          "INSERT INTO driver_payouts (id, driver_id, amount, payout_account, status, note, created_at, updated_at) VALUES (?, ?, ?, ?, 'PENDING', ?, ?, ?)",
        )
          .bind(id, auth.user.sub, amount, account, note, now, now)
          .run();
        const payout = await env.DB.prepare(
          "SELECT id, driver_id, amount, payout_account, status, note, created_at, updated_at FROM driver_payouts WHERE id = ?",
        )
          .bind(id)
          .first();
        return json({ payout }, 201, cors);
      }

      // === ADMIN ROUTES ===
      if (path === "/v1/admin/overview" && method === "GET") {
        const auth = await requireAuth(req, env, ["ADMIN"]);
        if ("error" in auth) return auth.error;
        const [usersCount, storesCount, driversCount, pendingStores, pendingDrivers, activeOrders, totals] = await Promise.all([
          env.DB.prepare("SELECT COUNT(*) as c FROM users").first<{ c: number }>(),
          env.DB.prepare("SELECT COUNT(*) as c FROM stores").first<{ c: number }>(),
          env.DB.prepare("SELECT COUNT(*) as c FROM drivers").first<{ c: number }>(),
          env.DB.prepare("SELECT COUNT(*) as c FROM stores WHERE status = 'PENDING'").first<{ c: number }>(),
          env.DB.prepare("SELECT COUNT(*) as c FROM drivers WHERE approval_status = 'PENDING'").first<{ c: number }>(),
          env.DB.prepare("SELECT COUNT(*) as c FROM orders WHERE status NOT IN ('DELIVERED','CANCELLED')").first<{ c: number }>(),
          env.DB.prepare("SELECT COUNT(*) as orders, COALESCE(SUM(gross_amount),0) as gross, COALESCE(SUM(commission_amount),0) as commission, COALESCE(SUM(driver_payout),0) as driver_payouts FROM ledger_entries").first(),
        ]);
        return json({
          users: usersCount?.c || 0,
          stores: storesCount?.c || 0,
          drivers: driversCount?.c || 0,
          pending_stores: pendingStores?.c || 0,
          pending_drivers: pendingDrivers?.c || 0,
          active_orders: activeOrders?.c || 0,
          financial: totals,
        }, 200, cors);
      }

      if (path === "/v1/admin/settings" && method === "PATCH") {
        const auth = await requireAuth(req, env, ["ADMIN"]);
        if ("error" in auth) return auth.error;
        const b = await readJson<{
          brandName?: string;
          brandNameEn?: string;
          primaryHex?: string;
          secondaryHex?: string;
          defaultCommissionPercent?: number;
          defaultDeliveryFee?: number;
          defaultDriverPayout?: number;
          cancellationPolicy?: string;
          supportPhone?: string;
          supportWhatsapp?: string;
        }>(req);
        if (!b) return json({ error: "Invalid JSON body" }, 400, cors);
        const hexRe = /^#[0-9A-Fa-f]{6}$/;
        if (b.primaryHex !== undefined && !hexRe.test(b.primaryHex.trim())) {
          return json({ error: "primaryHex must be #RRGGBB" }, 400, cors);
        }
        if (b.secondaryHex !== undefined && !hexRe.test(b.secondaryHex.trim())) {
          return json({ error: "secondaryHex must be #RRGGBB" }, 400, cors);
        }
        if (b.defaultCommissionPercent !== undefined && (Number(b.defaultCommissionPercent) < 0 || Number(b.defaultCommissionPercent) > 100 || !Number.isFinite(Number(b.defaultCommissionPercent)))) {
          return json({ error: "defaultCommissionPercent must be between 0 and 100" }, 400, cors);
        }
        if (b.defaultDeliveryFee !== undefined && (Number(b.defaultDeliveryFee) < 0 || !Number.isFinite(Number(b.defaultDeliveryFee)))) {
          return json({ error: "defaultDeliveryFee must be non-negative" }, 400, cors);
        }
        if (b.defaultDriverPayout !== undefined && (Number(b.defaultDriverPayout) < 0 || !Number.isFinite(Number(b.defaultDriverPayout)))) {
          return json({ error: "defaultDriverPayout must be non-negative" }, 400, cors);
        }
        const now = Date.now();
        await env.DB.prepare("INSERT OR IGNORE INTO app_settings (id, updated_at) VALUES ('global', ?)").bind(now).run();
        await env.DB.prepare(
          `UPDATE app_settings SET
            brand_name = COALESCE(?, brand_name),
            brand_name_en = COALESCE(?, brand_name_en),
            primary_hex = COALESCE(?, primary_hex),
            secondary_hex = COALESCE(?, secondary_hex),
            default_commission_percent = COALESCE(?, default_commission_percent),
            default_delivery_fee = COALESCE(?, default_delivery_fee),
            default_driver_payout = COALESCE(?, default_driver_payout),
            cancellation_policy = COALESCE(?, cancellation_policy),
            support_phone = COALESCE(?, support_phone),
            support_whatsapp = COALESCE(?, support_whatsapp),
            updated_at = ?
          WHERE id = 'global'`,
        )
          .bind(
            b.brandName?.trim() || null,
            b.brandNameEn?.trim() || null,
            b.primaryHex?.trim() || null,
            b.secondaryHex?.trim() || null,
            b.defaultCommissionPercent !== undefined ? round2(Number(b.defaultCommissionPercent)) : null,
            b.defaultDeliveryFee !== undefined ? round2(Number(b.defaultDeliveryFee)) : null,
            b.defaultDriverPayout !== undefined ? round2(Number(b.defaultDriverPayout)) : null,
            b.cancellationPolicy !== undefined ? String(b.cancellationPolicy).trim().slice(0, 500) : null,
            b.supportPhone !== undefined ? String(b.supportPhone).trim().slice(0, 40) : null,
            b.supportWhatsapp !== undefined ? String(b.supportWhatsapp).trim().slice(0, 40) : null,
            now,
          )
          .run();
        const updated = await env.DB.prepare("SELECT * FROM app_settings WHERE id = 'global'").first();
        return json({ ok: true, settings: updated }, 200, cors);
      }

      if (path === "/v1/admin/stores" && method === "GET") {
        const auth = await requireAuth(req, env, ["ADMIN"]);
        if ("error" in auth) return auth.error;
        const res = await env.DB.prepare(
          "SELECT s.*, u.name as owner_name, u.email as owner_email FROM stores s LEFT JOIN users u ON u.id = s.owner_id ORDER BY s.created_at DESC LIMIT 200",
        ).all();
        return json({ stores: res.results || [] }, 200, cors);
      }

      if (path === "/v1/admin/drivers" && method === "GET") {
        const auth = await requireAuth(req, env, ["ADMIN"]);
        if ("error" in auth) return auth.error;
        const res = await env.DB.prepare(
          "SELECT d.*, u.name, u.email, u.phone, u.suspended FROM drivers d JOIN users u ON u.id = d.user_id ORDER BY d.updated_at DESC LIMIT 200",
        ).all();
        return json({ drivers: res.results || [] }, 200, cors);
      }

      if (path === "/v1/admin/users" && method === "GET") {
        const auth = await requireAuth(req, env, ["ADMIN"]);
        if ("error" in auth) return auth.error;
        const res = await env.DB.prepare(
          "SELECT id, name, email, phone, role, suspended, created_at, updated_at FROM users ORDER BY created_at DESC LIMIT 200",
        ).all();
        return json({ users: res.results || [] }, 200, cors);
      }

      const adminUserPatch = path.match(/^\/v1\/admin\/users\/([^/]+)$/);
      if (adminUserPatch && method === "PATCH") {
        const auth = await requireAuth(req, env, ["ADMIN"]);
        if ("error" in auth) return auth.error;
        const userId = decodeURIComponent(adminUserPatch[1]);
        const b = await readJson<{ suspended?: boolean }>(req);
        if (typeof b?.suspended !== "boolean") return json({ error: "suspended boolean required" }, 400, cors);
        if (userId === auth.user.sub && b.suspended) {
          return json({ error: "Admins cannot suspend their own account" }, 400, cors);
        }
        const res = await env.DB.prepare("UPDATE users SET suspended = ?, updated_at = ? WHERE id = ?")
          .bind(b.suspended ? 1 : 0, Date.now(), userId)
          .run();
        if (!res.meta.changes) return json({ error: "User not found" }, 404, cors);
        return json({ ok: true }, 200, cors);
      }

      if (path === "/v1/admin/orders" && method === "GET") {
        const auth = await requireAuth(req, env, ["ADMIN"]);
        if ("error" in auth) return auth.error;
        const res = await env.DB.prepare("SELECT * FROM orders ORDER BY created_at DESC LIMIT 100").all();
        return json({ orders: res.results || [] }, 200, cors);
      }

      if (path === "/v1/admin/ledger" && method === "GET") {
        const auth = await requireAuth(req, env, ["ADMIN"]);
        if ("error" in auth) return auth.error;
        const res = await env.DB.prepare("SELECT * FROM ledger_entries ORDER BY created_at DESC LIMIT 100").all();
        return json({ entries: res.results || [] }, 200, cors);
      }

      const adminLedgerPatch = path.match(/^\/v1\/admin\/ledger\/([^/]+)$/);
      if (adminLedgerPatch && method === "PATCH") {
        const auth = await requireAuth(req, env, ["ADMIN"]);
        if ("error" in auth) return auth.error;
        const ledgerId = decodeURIComponent(adminLedgerPatch[1]);
        const entry = await env.DB.prepare("SELECT id, driver_id, driver_payout, status FROM ledger_entries WHERE id = ?")
          .bind(ledgerId)
          .first<{ id: string; driver_id: string; driver_payout: number; status: string }>();
        if (!entry) return json({ error: "Ledger entry not found" }, 404, cors);
        if (entry.status === "SETTLED") return json({ ok: true, status: "SETTLED" }, 200, cors);
        const stmts = [
          env.DB.prepare("UPDATE ledger_entries SET status = 'SETTLED' WHERE id = ? AND status = 'RECORDED'").bind(ledgerId),
        ];
        if (entry.driver_id && entry.driver_payout > 0) {
          stmts.push(
            env.DB.prepare(
              "UPDATE drivers SET unsettled_balance = MAX(0, unsettled_balance - ?), updated_at = ? WHERE user_id = ?",
            ).bind(entry.driver_payout, Date.now(), entry.driver_id),
          );
        }
        await env.DB.batch(stmts);
        return json({ ok: true, status: "SETTLED" }, 200, cors);
      }

      if (path === "/v1/admin/coupons" && method === "GET") {
        const auth = await requireAuth(req, env, ["ADMIN"]);
        if ("error" in auth) return auth.error;
        const res = await env.DB.prepare("SELECT * FROM coupons ORDER BY created_at DESC LIMIT 100").all();
        return json({ coupons: res.results || [] }, 200, cors);
      }

      if (path === "/v1/admin/coupons" && method === "POST") {
        const auth = await requireAuth(req, env, ["ADMIN"]);
        if ("error" in auth) return auth.error;
        const b = await readJson<{ code?: string; discountPercent?: number; maxDiscount?: number; minOrder?: number }>(req);
        const code = (b?.code || "").trim().toUpperCase();
        const pct = Number(b?.discountPercent ?? -1);
        if (!code || !/^[A-Z0-9_-]{3,24}$/.test(code) || pct <= 0 || pct > 100) {
          return json({ error: "Valid coupon code and discountPercent (1-100) required" }, 400, cors);
        }
        await env.DB.prepare(
          "INSERT INTO coupons (code, discount_percent, max_discount, min_order, active, created_at) VALUES (?, ?, ?, ?, 1, ?) ON CONFLICT(code) DO UPDATE SET discount_percent = excluded.discount_percent, max_discount = excluded.max_discount, min_order = excluded.min_order, active = 1",
        )
          .bind(code, pct, Math.max(0, Number(b?.maxDiscount || 0)), Math.max(0, Number(b?.minOrder || 0)), Date.now())
          .run();
        return json({ code, discountPercent: pct }, 201, cors);
      }

      const adminCouponDelete = path.match(/^\/v1\/admin\/coupons\/([^/]+)$/);
      if (adminCouponDelete && method === "DELETE") {
        const auth = await requireAuth(req, env, ["ADMIN"]);
        if ("error" in auth) return auth.error;
        const code = decodeURIComponent(adminCouponDelete[1]).trim().toUpperCase();
        const res = await env.DB.prepare("DELETE FROM coupons WHERE code = ?").bind(code).run();
        if (!res.meta.changes) return json({ error: "Coupon not found" }, 404, cors);
        return json({ ok: true }, 200, cors);
      }

      if (path === "/v1/admin/zones" && method === "POST") {
        const auth = await requireAuth(req, env, ["ADMIN"]);
        if ("error" in auth) return auth.error;
        const b = await readJson<{ id?: string; nameAr?: string; nameEn?: string; city?: string; deliveryFee?: number; driverPayout?: number; estimatedMinutes?: number }>(req);
        if (!b?.nameAr?.trim() || !b?.city?.trim()) return json({ error: "nameAr and city required" }, 400, cors);
        const id = (b.id || newId("zon")).trim();
        await env.DB.prepare(
          "INSERT INTO delivery_zones (id, name_ar, name_en, city, delivery_fee, driver_payout, estimated_minutes, active) VALUES (?, ?, ?, ?, ?, ?, ?, 1) ON CONFLICT(id) DO UPDATE SET name_ar = excluded.name_ar, delivery_fee = excluded.delivery_fee, driver_payout = excluded.driver_payout, estimated_minutes = excluded.estimated_minutes, active = 1",
        )
          .bind(id, b.nameAr.trim(), (b.nameEn || b.nameAr).trim(), b.city.trim(), Math.max(0, Number(b.deliveryFee ?? 20)), Math.max(0, Number(b.driverPayout ?? 15)), Math.max(10, Math.floor(Number(b.estimatedMinutes ?? 35))))
          .run();
        return json({ id }, 201, cors);
      }

      const adminStorePatch = path.match(/^\/v1\/admin\/stores\/([^/]+)$/);
      if (adminStorePatch && method === "PATCH") {
        const auth = await requireAuth(req, env, ["ADMIN"]);
        if ("error" in auth) return auth.error;
        const b = await readJson<{ status?: string; featured?: boolean; commissionPercent?: number }>(req);
        const nextStatus = b?.status !== undefined ? b.status.trim().toUpperCase() : null;
        if (nextStatus !== null && !["PENDING", "APPROVED", "SUSPENDED"].includes(nextStatus)) {
          return json({ error: "Invalid store status" }, 400, cors);
        }
        const comm = b?.commissionPercent !== undefined ? Number(b.commissionPercent) : null;
        if (comm !== null && (!Number.isFinite(comm) || comm < -1 || comm > 100)) {
          return json({ error: "commissionPercent must be -1 (inherit) or 0-100" }, 400, cors);
        }
        const res = await env.DB.prepare(
          "UPDATE stores SET status = COALESCE(?, status), featured = COALESCE(?, featured), commission_percent = COALESCE(?, commission_percent), updated_at = ? WHERE id = ?",
        )
          .bind(
            nextStatus,
            typeof b?.featured === "boolean" ? (b.featured ? 1 : 0) : null,
            comm,
            Date.now(),
            decodeURIComponent(adminStorePatch[1]),
          )
          .run();
        if (!res.meta.changes) return json({ error: "Store not found" }, 404, cors);
        return json({ ok: true }, 200, cors);
      }

      const adminDriverPatch = path.match(/^\/v1\/admin\/drivers\/([^/]+)$/);
      if (adminDriverPatch && method === "PATCH") {
        const auth = await requireAuth(req, env, ["ADMIN"]);
        if ("error" in auth) return auth.error;
        const b = await readJson<{ approvalStatus?: string }>(req);
        const st = (b?.approvalStatus || "").toUpperCase();
        if (!["PENDING", "APPROVED", "SUSPENDED"].includes(st)) return json({ error: "Invalid status" }, 400, cors);
        const res = await env.DB.prepare("UPDATE drivers SET approval_status = ?, updated_at = ? WHERE user_id = ?")
          .bind(st, Date.now(), decodeURIComponent(adminDriverPatch[1]))
          .run();
        if (!res.meta.changes) return json({ error: "Driver not found" }, 404, cors);
        return json({ ok: true }, 200, cors);
      }

      if (path === "/v1/admin/payouts" && method === "GET") {
        const auth = await requireAuth(req, env, ["ADMIN"]);
        if ("error" in auth) return auth.error;
        const res = await env.DB.prepare(
          "SELECT p.id, p.driver_id, u.name as driver_name, u.phone as driver_phone, p.amount, p.payout_account, p.status, p.note, p.created_at, p.updated_at FROM driver_payouts p LEFT JOIN users u ON u.id = p.driver_id ORDER BY p.created_at DESC LIMIT 100",
        ).all();
        return json({ payouts: res.results || [] }, 200, cors);
      }

      const adminPayoutPatch = path.match(/^\/v1\/admin\/payouts\/([^/]+)$/);
      if (adminPayoutPatch && method === "PATCH") {
        const auth = await requireAuth(req, env, ["ADMIN"]);
        if ("error" in auth) return auth.error;
        const payoutId = decodeURIComponent(adminPayoutPatch[1]);
        const b = await readJson<{ status?: string; note?: string }>(req);
        const st = (b?.status || "").toUpperCase();
        if (!["APPROVED", "REJECTED", "PAID"].includes(st)) {
          return json({ error: "Invalid payout status" }, 400, cors);
        }
        const existing = await env.DB.prepare("SELECT * FROM driver_payouts WHERE id = ?").bind(payoutId).first<any>();
        if (!existing) return json({ error: "Payout request not found" }, 404, cors);
        if (existing.status === "PAID" || existing.status === "REJECTED") {
          return json({ error: "Payout request already finalized" }, 409, cors);
        }
        const now = Date.now();
        const note = b?.note !== undefined ? String(b.note).trim().slice(0, 200) : existing.note;
        if (st === "PAID") {
          await env.DB.batch([
            env.DB.prepare("UPDATE driver_payouts SET status = 'PAID', note = ?, updated_at = ? WHERE id = ? AND status IN ('PENDING','APPROVED')")
              .bind(note, now, payoutId),
            env.DB.prepare("UPDATE drivers SET unsettled_balance = MAX(0, unsettled_balance - ?), updated_at = ? WHERE user_id = ?")
              .bind(existing.amount, now, existing.driver_id),
          ]);
          await notifyUser(env, existing.driver_id, "DRIVER", "تم تحويل مستحقاتك", `تم تحويل مبلغ ${existing.amount} بنجاح إلى ${existing.payout_account}`, "");
        } else {
          await env.DB.prepare("UPDATE driver_payouts SET status = ?, note = ?, updated_at = ? WHERE id = ?")
            .bind(st, note, now, payoutId)
            .run();
          await notifyUser(
            env,
            existing.driver_id,
            "DRIVER",
            st === "APPROVED" ? "تم اعتماد طلب السحب" : "تم رفض طلب السحب",
            note || (st === "APPROVED" ? "جاري تجهيز التحويل المالي" : "يرجى مراجعة الإدارة"),
            "",
          );
        }
        return json({ ok: true, status: st }, 200, cors);
      }

      return json({ error: "Route not found" }, 404, cors);
    } catch (err) {
      return json({ error: err instanceof Error ? err.message : "Internal server error" }, 500, cors);
    }
  },
};
