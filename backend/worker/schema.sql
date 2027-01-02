-- Wasel Centralized Marketplace Database Schema (Cloudflare D1 / SQLite)
-- Zero mock/seed accounts included. Use /v1/auth/register and /v1/auth/bootstrap-admin.

PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS users (
  id TEXT PRIMARY KEY,
  name TEXT NOT NULL,
  email TEXT NOT NULL UNIQUE,
  phone TEXT NOT NULL DEFAULT '',
  password_hash TEXT NOT NULL,
  password_salt TEXT NOT NULL,
  role TEXT NOT NULL CHECK (role IN ('CUSTOMER', 'MERCHANT', 'DRIVER', 'ADMIN')),
  suspended INTEGER NOT NULL DEFAULT 0,
  created_at INTEGER NOT NULL,
  updated_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS categories (
  id TEXT PRIMARY KEY,
  name_ar TEXT NOT NULL,
  name_en TEXT NOT NULL,
  icon_key TEXT NOT NULL DEFAULT 'store',
  sort_order INTEGER NOT NULL DEFAULT 0,
  active INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS delivery_zones (
  id TEXT PRIMARY KEY,
  name_ar TEXT NOT NULL,
  name_en TEXT NOT NULL,
  city TEXT NOT NULL,
  delivery_fee REAL NOT NULL DEFAULT 20,
  driver_payout REAL NOT NULL DEFAULT 15,
  estimated_minutes INTEGER NOT NULL DEFAULT 35,
  active INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS coupons (
  code TEXT PRIMARY KEY,
  discount_percent REAL NOT NULL CHECK (discount_percent >= 0 AND discount_percent <= 100),
  max_discount REAL NOT NULL DEFAULT 0,
  min_order REAL NOT NULL DEFAULT 0,
  active INTEGER NOT NULL DEFAULT 1,
  created_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS stores (
  id TEXT PRIMARY KEY,
  owner_id TEXT NOT NULL REFERENCES users(id),
  name_ar TEXT NOT NULL,
  name_en TEXT NOT NULL DEFAULT '',
  description_ar TEXT NOT NULL DEFAULT '',
  category_id TEXT NOT NULL DEFAULT 'general',
  phone TEXT NOT NULL DEFAULT '',
  address TEXT NOT NULL,
  zone_id TEXT NOT NULL DEFAULT '',
  latitude REAL NOT NULL DEFAULT 0,
  longitude REAL NOT NULL DEFAULT 0,
  logo_url TEXT NOT NULL DEFAULT '',
  cover_url TEXT NOT NULL DEFAULT '',
  open_hours TEXT NOT NULL DEFAULT '09:00 - 23:00',
  open_now INTEGER NOT NULL DEFAULT 1,
  delivery_type TEXT NOT NULL DEFAULT 'PLATFORM' CHECK (delivery_type IN ('PLATFORM', 'STORE')),
  delivery_fee REAL NOT NULL DEFAULT 20,
  min_order REAL NOT NULL DEFAULT 0,
  estimated_minutes INTEGER NOT NULL DEFAULT 30,
  commission_percent REAL NOT NULL DEFAULT -1, -- -1 inherits platform default
  featured INTEGER NOT NULL DEFAULT 0,
  status TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'SUSPENDED')),
  rating_avg REAL NOT NULL DEFAULT 0,
  rating_count INTEGER NOT NULL DEFAULT 0,
  created_at INTEGER NOT NULL,
  updated_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_stores_owner ON stores(owner_id);
CREATE INDEX IF NOT EXISTS idx_stores_status_cat ON stores(status, category_id);

CREATE TABLE IF NOT EXISTS products (
  id TEXT PRIMARY KEY,
  store_id TEXT NOT NULL REFERENCES stores(id) ON DELETE CASCADE,
  owner_id TEXT NOT NULL REFERENCES users(id),
  category_id TEXT NOT NULL DEFAULT 'general',
  name_ar TEXT NOT NULL,
  name_en TEXT NOT NULL DEFAULT '',
  description_ar TEXT NOT NULL DEFAULT '',
  price REAL NOT NULL CHECK (price > 0),
  original_price REAL NOT NULL DEFAULT 0,
  image_url TEXT NOT NULL DEFAULT '',
  stock INTEGER NOT NULL DEFAULT 0,
  available INTEGER NOT NULL DEFAULT 1,
  bestseller INTEGER NOT NULL DEFAULT 0,
  created_at INTEGER NOT NULL,
  updated_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_products_store ON products(store_id, available);

CREATE TABLE IF NOT EXISTS drivers (
  user_id TEXT PRIMARY KEY REFERENCES users(id),
  vehicle_type TEXT NOT NULL DEFAULT 'MOTORCYCLE',
  vehicle_plate TEXT NOT NULL DEFAULT '',
  payout_account TEXT NOT NULL DEFAULT '',
  zone_id TEXT NOT NULL DEFAULT '',
  approval_status TEXT NOT NULL DEFAULT 'PENDING' CHECK (approval_status IN ('PENDING', 'APPROVED', 'SUSPENDED')),
  availability_status TEXT NOT NULL DEFAULT 'OFFLINE' CHECK (availability_status IN ('AVAILABLE', 'BUSY', 'OFFLINE')),
  last_lat REAL NOT NULL DEFAULT 0,
  last_lng REAL NOT NULL DEFAULT 0,
  completed_deliveries INTEGER NOT NULL DEFAULT 0,
  total_earnings REAL NOT NULL DEFAULT 0,
  unsettled_balance REAL NOT NULL DEFAULT 0,
  updated_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_drivers_status ON drivers(approval_status, availability_status, zone_id);

CREATE TABLE IF NOT EXISTS orders (
  id TEXT PRIMARY KEY,
  customer_id TEXT NOT NULL REFERENCES users(id),
  customer_name TEXT NOT NULL,
  customer_phone TEXT NOT NULL,
  delivery_address TEXT NOT NULL,
  customer_lat REAL NOT NULL DEFAULT 0,
  customer_lng REAL NOT NULL DEFAULT 0,
  store_id TEXT NOT NULL REFERENCES stores(id),
  store_owner_id TEXT NOT NULL REFERENCES users(id),
  store_name TEXT NOT NULL,
  store_lat REAL NOT NULL DEFAULT 0,
  store_lng REAL NOT NULL DEFAULT 0,
  driver_id TEXT NOT NULL DEFAULT '',
  driver_name TEXT NOT NULL DEFAULT '',
  driver_phone TEXT NOT NULL DEFAULT '',
  driver_lat REAL NOT NULL DEFAULT 0,
  driver_lng REAL NOT NULL DEFAULT 0,
  delivery_type TEXT NOT NULL DEFAULT 'PLATFORM' CHECK (delivery_type IN ('PLATFORM', 'STORE')),
  zone_id TEXT NOT NULL DEFAULT '',
  items_json TEXT NOT NULL,
  subtotal REAL NOT NULL,
  discount REAL NOT NULL DEFAULT 0,
  coupon_code TEXT NOT NULL DEFAULT '',
  delivery_fee REAL NOT NULL DEFAULT 0,
  commission_amount REAL NOT NULL DEFAULT 0,
  vendor_net REAL NOT NULL DEFAULT 0,
  driver_payout REAL NOT NULL DEFAULT 0,
  total REAL NOT NULL,
  payment_method TEXT NOT NULL DEFAULT 'CASH_ON_DELIVERY',
  payment_status TEXT NOT NULL DEFAULT 'PENDING' CHECK (payment_status IN ('PENDING', 'COLLECTED')),
  prep_minutes INTEGER NOT NULL DEFAULT 20,
  notes TEXT NOT NULL DEFAULT '',
  reject_reason TEXT NOT NULL DEFAULT '',
  status TEXT NOT NULL CHECK (status IN (
    'PENDING', 'ACCEPTED', 'PREPARING', 'READY', 'WAITING_FOR_DRIVER',
    'DRIVER_ASSIGNED', 'PICKED_UP', 'ON_THE_WAY', 'DELIVERED', 'CANCELLED'
  )),
  created_at INTEGER NOT NULL,
  updated_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_orders_customer ON orders(customer_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_orders_store ON orders(store_owner_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_orders_driver ON orders(driver_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_orders_dispatch ON orders(status, driver_id, zone_id);

CREATE TABLE IF NOT EXISTS order_status_history (
  id TEXT PRIMARY KEY,
  order_id TEXT NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
  status TEXT NOT NULL,
  actor_id TEXT NOT NULL,
  actor_role TEXT NOT NULL,
  note TEXT NOT NULL DEFAULT '',
  created_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS ledger_entries (
  id TEXT PRIMARY KEY,
  order_id TEXT NOT NULL UNIQUE REFERENCES orders(id),
  store_id TEXT NOT NULL,
  store_owner_id TEXT NOT NULL,
  driver_id TEXT NOT NULL DEFAULT '',
  gross_amount REAL NOT NULL,
  commission_amount REAL NOT NULL,
  vendor_net REAL NOT NULL,
  driver_payout REAL NOT NULL,
  total_collected REAL NOT NULL,
  status TEXT NOT NULL DEFAULT 'RECORDED' CHECK (status IN ('RECORDED', 'SETTLED')),
  created_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS reviews (
  id TEXT PRIMARY KEY,
  order_id TEXT NOT NULL REFERENCES orders(id),
  user_id TEXT NOT NULL REFERENCES users(id),
  target_type TEXT NOT NULL CHECK (target_type IN ('STORE', 'DRIVER')),
  target_id TEXT NOT NULL,
  rating INTEGER NOT NULL CHECK (rating >= 1 AND rating <= 5),
  comment TEXT NOT NULL DEFAULT '',
  created_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS device_tokens (
  id TEXT PRIMARY KEY,
  user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  role TEXT NOT NULL,
  fcm_token TEXT NOT NULL UNIQUE,
  platform TEXT NOT NULL DEFAULT 'android',
  updated_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS notifications (
  id TEXT PRIMARY KEY,
  recipient_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  role TEXT NOT NULL,
  title TEXT NOT NULL,
  body TEXT NOT NULL,
  order_id TEXT NOT NULL DEFAULT '',
  read_flag INTEGER NOT NULL DEFAULT 0,
  created_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_notifs_recipient ON notifications(recipient_id, created_at DESC);

-- Public reference categories (non-user catalog metadata)
INSERT OR IGNORE INTO categories (id, name_ar, name_en, icon_key, sort_order, active) VALUES
  ('restaurants', 'المطاعم', 'Restaurants', 'restaurant', 1, 1),
  ('fast_food', 'الوجبات السريعة', 'Fast Food', 'fastfood', 2, 1),
  ('sweets_bakery', 'الحلويات والمخابز', 'Sweets & Bakery', 'bakery', 3, 1),
  ('supermarket', 'السوبر ماركت', 'Supermarket', 'supermarket', 4, 1),
  ('grocery', 'البقالة', 'Grocery', 'grocery', 5, 1),
  ('pharmacy', 'الصيدليات', 'Pharmacies', 'pharmacy', 6, 1),
  ('drinks', 'المشروبات', 'Drinks', 'drink', 7, 1),
  ('clothing', 'الملابس', 'Clothing', 'clothing', 8, 1),
  ('electronics', 'الإلكترونيات', 'Electronics', 'electronics', 9, 1),
  ('general', 'متاجر متنوعة', 'General Stores', 'store', 10, 1);

CREATE TABLE IF NOT EXISTS app_settings (
  id TEXT PRIMARY KEY,
  brand_name TEXT NOT NULL DEFAULT 'واصل',
  brand_name_en TEXT NOT NULL DEFAULT 'Wasel',
  primary_hex TEXT NOT NULL DEFAULT '#E1481F',
  secondary_hex TEXT NOT NULL DEFAULT '#0F8A6E',
  default_commission_percent REAL NOT NULL DEFAULT 10,
  default_delivery_fee REAL NOT NULL DEFAULT 20,
  default_driver_payout REAL NOT NULL DEFAULT 15,
  cancellation_policy TEXT NOT NULL DEFAULT 'يمكن إلغاء الطلب مجاناً قبل قبول المتجر فقط.',
  support_phone TEXT NOT NULL DEFAULT '',
  support_whatsapp TEXT NOT NULL DEFAULT '',
  updated_at INTEGER NOT NULL
);

INSERT OR IGNORE INTO app_settings (id, updated_at) VALUES ('global', 0);

CREATE TABLE IF NOT EXISTS driver_payouts (
  id TEXT PRIMARY KEY,
  driver_id TEXT NOT NULL REFERENCES users(id),
  amount REAL NOT NULL CHECK (amount > 0),
  payout_account TEXT NOT NULL DEFAULT '',
  status TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'PAID')),
  note TEXT NOT NULL DEFAULT '',
  created_at INTEGER NOT NULL,
  updated_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_driver_payouts_driver ON driver_payouts(driver_id, created_at DESC);

