# Wasel Central Marketplace API Documentation

**Base URL:** Configured via `API_BASE_URL` in each Android app (`.env` / Secrets panel — never hardcoded).  
**Auth Header:** `Authorization: Bearer <JWT>`  
**Roles:** `CUSTOMER` · `MERCHANT` · `DRIVER` · `ADMIN`

## 1. Authentication & Security
| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/v1/auth/register` | Public | Register `CUSTOMER`, `MERCHANT`, or `DRIVER` (`ADMIN` blocked). Returns `{ token, user }`. |
| `POST` | `/v1/auth/login` | Public | Verify email + password (PBKDF2-SHA256) and issue signed HS256 JWT (7d TTL). |
| `GET` / `PATCH` | `/v1/auth/me` | Any Auth | Fetch current profile or safely update own `name` / `phone`. |
| `POST` | `/v1/auth/refresh` | Any Auth | Re-issue a signed 7d JWT using effective database role. |
| `POST` | `/v1/auth/bootstrap-admin` | Secret | One-time Admin creation requiring `ADMIN_BOOTSTRAP_SECRET` Worker secret. |
| `POST` | `/v1/devices/register` | Any Auth | Register Android FCM token for role-routed push alerts. |
| `GET` | `/v1/notifications` | Any Auth | Fetch latest 50 notifications for current user. |
| `PATCH` | `/v1/notifications/:id/read` | Any Auth | Mark one of the current user's notifications as read. |

## 2. Public Catalog
| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/v1/categories` | Active marketplace categories. |
| `GET` | `/v1/zones` | Active delivery zones & fees. |
| `GET` | `/v1/settings` | Global branding, default commission %, delivery fee, driver payout & support contacts. |
| `GET` | `/v1/stores?categoryId=&q=` | Approved stores filtered by category/search. |
| `GET` | `/v1/stores/:id` | Single approved store detail including `product_count`. |
| `GET` | `/v1/stores/:id/products` | Available products for a store. |
| `GET` | `/v1/drivers/nearby?lat=&lng=&radiusKm=` | Approved `AVAILABLE` drivers sorted by distance & ETA (`MERCHANT`/`ADMIN` only, safe projection). |

## 3. Customer App (`CUSTOMER`)
| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/v1/orders` | Create order (server recomputes prices, coupons, delivery fee, commission & net). |
| `GET` | `/v1/orders/my` | List customer's orders. |
| `GET` | `/v1/orders/:id` | Order detail for authorized customer, store owner, assigned driver, or admin. |
| `GET` | `/v1/orders/:id/tracking` | Live order status, driver GPS & status history. |
| `POST` | `/v1/orders/:id/cancel` | Cancel order while `PENDING`. |
| `POST` | `/v1/orders/:id/review` | Submit 1-5 rating for `DELIVERED` order (`STORE` or `DRIVER`). |

## 4. Merchant App (`MERCHANT`)
| Method | Endpoint | Description |
|---|---|---|
| `GET` / `POST` | `/v1/merchant/stores` | List or register merchant store (`PENDING` until Admin approval). |
| `PATCH` | `/v1/merchant/stores/:id` | Update store profile, opening hours, open/closed status, logo/cover. |
| `GET` / `POST` | `/v1/merchant/stores/:id/products` | List all merchant products (incl. unavailable) or create product. |
| `PATCH` / `DELETE` | `/v1/merchant/products/:id` | Edit price/stock/availability or delete product. |
| `GET` | `/v1/merchant/orders` | Incoming & historical orders for merchant's stores. |
| `POST` | `/v1/orders/:id/accept` | Accept order & set `prepMinutes`. |
| `POST` | `/v1/orders/:id/reject` | Reject order with reason. |
| `POST` | `/v1/orders/:id/prepare` | Mark `PREPARING`. |
| `POST` | `/v1/orders/:id/ready` | Mark `WAITING_FOR_DRIVER` (notifies approved available drivers). |
| `GET` | `/v1/merchant/reports` | Gross sales, platform commissions & net earnings. |

## 5. Driver App (`DRIVER`)
| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/v1/driver/profile` | Driver profile, approval status, earnings & unsettled balance. |
| `PATCH` | `/v1/driver/availability` | Toggle `AVAILABLE` / `BUSY` / `OFFLINE`. |
| `POST` | `/v1/driver/location` | Push live `{ lat, lng }` synced onto active orders. |
| `GET` | `/v1/driver/orders/available` | Orders waiting for driver (approved drivers only). |
| `GET` | `/v1/driver/orders/assigned` | Driver's active & completed deliveries. |
| `GET` | `/v1/driver/earnings` | Earnings summary & delivered ledger entries. |
| `POST` | `/v1/orders/:id/claim` | Atomic claim (`WAITING_FOR_DRIVER` → `DRIVER_ASSIGNED`). |
| `POST` | `/v1/orders/:id/pickup` | Confirm pickup (`PICKED_UP`). |
| `POST` | `/v1/orders/:id/on-the-way` | Mark `ON_THE_WAY`. |
| `POST` | `/v1/orders/:id/deliver` | Mark `DELIVERED`, collect payment, record `ledger_entries` & update driver earnings. |

## 6. Image Upload & Admin
| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/v1/upload` | Merchant/Driver/Admin | Multipart `file` image relay (uses server-side `TELEGRAM_BOT_TOKEN`). |
| `GET` | `/v1/media/:fileId` | Public | Safe image proxy streaming Telegram file without exposing bot token. |
| `GET` | `/v1/admin/overview` | `ADMIN` | Platform counts (incl. pending approvals, active orders) & ledger totals. |
| `PATCH` | `/v1/admin/settings` | `ADMIN` | Update branding, default commission %, delivery fee, driver payout & support contacts. |
| `GET` | `/v1/admin/stores` | `ADMIN` | List all stores (incl. `PENDING` and `SUSPENDED`). |
| `PATCH` | `/v1/admin/stores/:id` | `ADMIN` | Approve/suspend, feature, set custom commission % (`-1` inherits global default). |
| `GET` | `/v1/admin/drivers` | `ADMIN` | List all delivery drivers with vehicle & earnings summary. |
| `PATCH` | `/v1/admin/drivers/:id` | `ADMIN` | Approve or suspend driver accounts. |
| `GET` | `/v1/admin/users` | `ADMIN` | List users (safe projection excluding password columns). |
| `PATCH` | `/v1/admin/users/:id` | `ADMIN` | Suspend or reactivate user accounts (self-suspension prevented). |
| `GET` | `/v1/admin/orders` | `ADMIN` | Latest 100 orders across all stores for platform monitoring. |
| `GET` | `/v1/admin/ledger` | `ADMIN` | Latest 100 recorded ledger entries. |
| `PATCH` | `/v1/admin/ledger/:id` | `ADMIN` | Mark ledger entry `SETTLED` and deduct driver's unsettled balance atomically. |
| `GET` / `POST` | `/v1/admin/coupons` | `ADMIN` | List, create, or update coupon codes. |
| `DELETE` | `/v1/admin/coupons/:code` | `ADMIN` | Delete a coupon code. |
| `POST` | `/v1/admin/zones` | `ADMIN` | Create or update delivery zone fees & driver payout. |
