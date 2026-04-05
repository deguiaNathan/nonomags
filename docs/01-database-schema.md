# LPG Inventory App — Database Schema

> Room (SQLite) local database. All timestamps stored as ISO-8601 strings (UTC).
> All UUIDs generated client-side to support offline creation.

---

## 1. Enums and Status Values

### UserRole
| Value | Description |
|---|---|
| `OWNER` | Full access. Can view reports, manage users, see audit trail. |
| `ADMIN` | Same as owner minus user deletion. |
| `STORE_MANAGER` | Creates transactions, manages daily inventory. Cannot edit/delete finalized receipts. |
| `STAFF` | Can do stock-in, view inventory. Cannot finalize outgoing transactions. |
| `DRIVER` | View-only access to their assigned transactions/receipts. |

### TankStatus
| Value | Description |
|---|---|
| `FILLED` | Tank is full and ready for sale/delivery. |
| `EMPTY` | Tank is empty, awaiting refill. |
| `FOR_REFILL` | Sent out to refilling plant. |
| `DAMAGED` | Tank is damaged, pulled from circulation. |
| `FOR_RETURN` | Marked for return to supplier. |

### MovementType
| Value | Description |
|---|---|
| `STOCK_IN` | New stock received at the store. |
| `STOCK_OUT` | Stock leaving via outgoing truck transaction. |
| `ADJUSTMENT` | Manual correction (increase or decrease). |
| `REVERSAL` | Reversal of a finalized transaction (correction method). |
| `RETURN_IN` | Returned tanks coming back to the store. |
| `REFILL_SEND` | Empty tanks sent out for refilling. |
| `REFILL_RECEIVE` | Refilled tanks received back. |
| `DAMAGE_OUT` | Tanks moved to damaged status. |

### TransactionStatus
| Value | Description |
|---|---|
| `DRAFT` | Transaction started, not yet signed or submitted. Editable. |
| `PENDING_SIGNATURE` | Items confirmed, awaiting digital signature. |
| `FINALIZED` | Signed and submitted. **Immutable.** |
| `VOIDED` | Reversed via a new reversal record. Original stays intact. |

### SyncStatus
| Value | Description |
|---|---|
| `PENDING` | Created locally, not yet sent to server. |
| `IN_PROGRESS` | Currently uploading. |
| `SYNCED` | Successfully synced with backend. |
| `FAILED` | Sync attempted but failed. Will retry. |

---

## 2. Table Definitions

### 2.1 `users`

| Column | Type | Constraints | Description |
|---|---|---|---|
| `id` | TEXT (UUID) | PK | Client-generated UUID. |
| `username` | TEXT | NOT NULL, UNIQUE | Login username. |
| `display_name` | TEXT | NOT NULL | Full name shown in UI. |
| `password_hash` | TEXT | NOT NULL | Hashed password (bcrypt/argon2 on server, cached locally). |
| `pin_hash` | TEXT | NULLABLE | Optional 4-6 digit PIN for quick re-auth. |
| `role` | TEXT | NOT NULL | Enum: `UserRole`. |
| `is_active` | INTEGER | NOT NULL, DEFAULT 1 | 1 = active, 0 = deactivated. |
| `created_at` | TEXT | NOT NULL | ISO-8601 UTC. |
| `updated_at` | TEXT | NOT NULL | ISO-8601 UTC. |
| `sync_status` | TEXT | NOT NULL, DEFAULT 'PENDING' | Enum: `SyncStatus`. |

**Index:** `idx_users_username` on `username`.

---

### 2.2 `tank_types`

Defines the catalog of tank sizes/brands the business handles.

| Column | Type | Constraints | Description |
|---|---|---|---|
| `id` | TEXT (UUID) | PK | Client-generated UUID. |
| `name` | TEXT | NOT NULL, UNIQUE | e.g., "11kg Standard", "22kg Commercial", "50kg Industrial". |
| `weight_kg` | REAL | NOT NULL | Tank weight in kilograms. |
| `brand` | TEXT | NULLABLE | e.g., "Petron", "Solane", "Generic". |
| `description` | TEXT | NULLABLE | Optional notes about this tank type. |
| `is_active` | INTEGER | NOT NULL, DEFAULT 1 | Soft delete. |
| `created_at` | TEXT | NOT NULL | ISO-8601 UTC. |
| `updated_at` | TEXT | NOT NULL | ISO-8601 UTC. |
| `sync_status` | TEXT | NOT NULL, DEFAULT 'PENDING' | Enum: `SyncStatus`. |

---

### 2.3 `inventory_stock`

Current stock counts per tank type per status. This is the **materialized snapshot** — always derivable from `inventory_movements` but cached here for fast reads.

| Column | Type | Constraints | Description |
|---|---|---|---|
| `id` | TEXT (UUID) | PK | Client-generated UUID. |
| `tank_type_id` | TEXT | FK → `tank_types.id`, NOT NULL | Which tank type. |
| `tank_status` | TEXT | NOT NULL | Enum: `TankStatus`. Current status bucket. |
| `quantity` | INTEGER | NOT NULL, CHECK(quantity >= 0) | Current count. **Cannot go negative.** |
| `last_movement_id` | TEXT | FK → `inventory_movements.id`, NULLABLE | Last movement that changed this row. |
| `updated_at` | TEXT | NOT NULL | ISO-8601 UTC. |
| `sync_status` | TEXT | NOT NULL, DEFAULT 'PENDING' | Enum: `SyncStatus`. |

**Unique constraint:** `uq_stock_type_status` on (`tank_type_id`, `tank_status`).

---

### 2.4 `inventory_movements`

Append-only ledger. Every stock change is a row here. **Never updated or deleted.**

| Column | Type | Constraints | Description |
|---|---|---|---|
| `id` | TEXT (UUID) | PK | Client-generated UUID. |
| `tank_type_id` | TEXT | FK → `tank_types.id`, NOT NULL | Which tank type was moved. |
| `movement_type` | TEXT | NOT NULL | Enum: `MovementType`. |
| `tank_status_from` | TEXT | NULLABLE | Enum: `TankStatus`. Status before (for status changes). |
| `tank_status_to` | TEXT | NOT NULL | Enum: `TankStatus`. Status after. |
| `quantity` | INTEGER | NOT NULL, CHECK(quantity > 0) | Always positive. Direction implied by `movement_type`. |
| `reference_type` | TEXT | NULLABLE | What triggered this: 'OUTGOING_TRANSACTION', 'MANUAL', 'REVERSAL'. |
| `reference_id` | TEXT | NULLABLE | UUID of the related transaction/reversal. |
| `notes` | TEXT | NULLABLE | Free-text reason or context. |
| `performed_by` | TEXT | FK → `users.id`, NOT NULL | Who did this. |
| `device_id` | TEXT | NOT NULL | Unique device identifier. |
| `created_at` | TEXT | NOT NULL | ISO-8601 UTC. Immutable timestamp. |
| `sync_status` | TEXT | NOT NULL, DEFAULT 'PENDING' | Enum: `SyncStatus`. |

**Index:** `idx_movements_tank_type` on `tank_type_id`.
**Index:** `idx_movements_reference` on (`reference_type`, `reference_id`).
**Index:** `idx_movements_created` on `created_at`.

---

### 2.5 `customers`

Truck operators / delivery customers who receive outgoing stock.

| Column | Type | Constraints | Description |
|---|---|---|---|
| `id` | TEXT (UUID) | PK | Client-generated UUID. |
| `name` | TEXT | NOT NULL | Customer or company name. |
| `contact_number` | TEXT | NULLABLE | Phone number. |
| `address` | TEXT | NULLABLE | Delivery address. |
| `plate_number` | TEXT | NULLABLE | Truck plate number (if applicable). |
| `is_active` | INTEGER | NOT NULL, DEFAULT 1 | Soft delete. |
| `created_at` | TEXT | NOT NULL | ISO-8601 UTC. |
| `updated_at` | TEXT | NOT NULL | ISO-8601 UTC. |
| `sync_status` | TEXT | NOT NULL, DEFAULT 'PENDING' | Enum: `SyncStatus`. |

---

### 2.6 `outgoing_transactions`

Header for each outgoing truck checkout. The critical business workflow.

| Column | Type | Constraints | Description |
|---|---|---|---|
| `id` | TEXT (UUID) | PK | Client-generated UUID. |
| `receipt_number` | TEXT | NOT NULL, UNIQUE | Auto-generated: `OUT-{YYYYMMDD}-{SEQ}`. |
| `customer_id` | TEXT | FK → `customers.id`, NOT NULL | Who is taking the stock. |
| `status` | TEXT | NOT NULL, DEFAULT 'DRAFT' | Enum: `TransactionStatus`. |
| `notes` | TEXT | NULLABLE | Manager's notes/remarks. |
| `total_items` | INTEGER | NOT NULL, DEFAULT 0 | Sum of all line item quantities. |
| `created_by` | TEXT | FK → `users.id`, NOT NULL | Store manager who created this. |
| `finalized_at` | TEXT | NULLABLE | Timestamp when status became FINALIZED. |
| `device_id` | TEXT | NOT NULL | Device that created the transaction. |
| `created_at` | TEXT | NOT NULL | ISO-8601 UTC. |
| `updated_at` | TEXT | NOT NULL | ISO-8601 UTC. |
| `sync_status` | TEXT | NOT NULL, DEFAULT 'PENDING' | Enum: `SyncStatus`. |

**Index:** `idx_outgoing_receipt` on `receipt_number`.
**Index:** `idx_outgoing_customer` on `customer_id`.
**Index:** `idx_outgoing_status` on `status`.

---

### 2.7 `outgoing_transaction_items`

Line items for each outgoing transaction.

| Column | Type | Constraints | Description |
|---|---|---|---|
| `id` | TEXT (UUID) | PK | Client-generated UUID. |
| `transaction_id` | TEXT | FK → `outgoing_transactions.id`, NOT NULL | Parent transaction. |
| `tank_type_id` | TEXT | FK → `tank_types.id`, NOT NULL | Which tank type. |
| `tank_status` | TEXT | NOT NULL | Enum: `TankStatus`. Status of tanks being sent out. |
| `quantity` | INTEGER | NOT NULL, CHECK(quantity > 0) | How many. |
| `notes` | TEXT | NULLABLE | Per-item remarks. |
| `created_at` | TEXT | NOT NULL | ISO-8601 UTC. |

**Unique constraint:** `uq_txn_item_type_status` on (`transaction_id`, `tank_type_id`, `tank_status`).

---

### 2.8 `signature_records`

Digital waiver/signature captured before finalizing an outgoing transaction.

| Column | Type | Constraints | Description |
|---|---|---|---|
| `id` | TEXT (UUID) | PK | Client-generated UUID. |
| `transaction_id` | TEXT | FK → `outgoing_transactions.id`, NOT NULL, UNIQUE | One signature per transaction. |
| `signer_name` | TEXT | NOT NULL | Name of person signing (manager or receiver). |
| `signer_role` | TEXT | NOT NULL | 'STORE_MANAGER', 'DRIVER', 'CUSTOMER'. |
| `signature_data` | BLOB | NOT NULL | PNG image bytes of the signature. |
| `waiver_text` | TEXT | NOT NULL | The waiver/disclaimer text that was agreed to. |
| `signed_at` | TEXT | NOT NULL | ISO-8601 UTC. When signature was captured. |
| `device_id` | TEXT | NOT NULL | Device used for signing. |
| `sync_status` | TEXT | NOT NULL, DEFAULT 'PENDING' | Enum: `SyncStatus`. |

---

### 2.9 `receipt_logs`

Immutable receipt records. Generated when a transaction is finalized. **Never updated. Never deleted.**

| Column | Type | Constraints | Description |
|---|---|---|---|
| `id` | TEXT (UUID) | PK | Client-generated UUID. |
| `receipt_number` | TEXT | NOT NULL, UNIQUE | Matches `outgoing_transactions.receipt_number`. |
| `transaction_id` | TEXT | FK → `outgoing_transactions.id`, NOT NULL, UNIQUE | Source transaction. |
| `customer_name` | TEXT | NOT NULL | Snapshot of customer name at time of receipt. |
| `items_snapshot` | TEXT | NOT NULL | JSON string: full line-item details frozen at finalization. |
| `total_items` | INTEGER | NOT NULL | Total quantity across all items. |
| `notes` | TEXT | NULLABLE | Snapshot of notes. |
| `signature_id` | TEXT | FK → `signature_records.id`, NOT NULL | Link to signature. |
| `created_by` | TEXT | FK → `users.id`, NOT NULL | Who finalized. |
| `created_by_name` | TEXT | NOT NULL | Snapshot of user display name. |
| `device_id` | TEXT | NOT NULL | Device that generated the receipt. |
| `finalized_at` | TEXT | NOT NULL | ISO-8601 UTC. Moment of finalization. |
| `sync_status` | TEXT | NOT NULL, DEFAULT 'PENDING' | Enum: `SyncStatus`. |

> **Immutability rule:** The Room DAO for this table exposes only `@Insert` and `@Query`. No `@Update` or `@Delete` methods exist. The `items_snapshot` JSON preserves the exact state at finalization so it cannot be retroactively altered by editing related tables.

---

### 2.10 `audit_logs`

Tracks every significant action in the app. Append-only.

| Column | Type | Constraints | Description |
|---|---|---|---|
| `id` | TEXT (UUID) | PK | Client-generated UUID. |
| `user_id` | TEXT | FK → `users.id`, NOT NULL | Who performed the action. |
| `action` | TEXT | NOT NULL | e.g., 'STOCK_IN', 'STOCK_OUT', 'TRANSACTION_CREATED', 'TRANSACTION_FINALIZED', 'LOGIN', 'LOGOUT', 'REVERSAL_CREATED'. |
| `entity_type` | TEXT | NOT NULL | Table/entity affected: 'OUTGOING_TRANSACTION', 'INVENTORY_MOVEMENT', etc. |
| `entity_id` | TEXT | NOT NULL | UUID of the affected record. |
| `details` | TEXT | NULLABLE | JSON with before/after or contextual info. |
| `device_id` | TEXT | NOT NULL | Device where action occurred. |
| `created_at` | TEXT | NOT NULL | ISO-8601 UTC. |
| `sync_status` | TEXT | NOT NULL, DEFAULT 'PENDING' | Enum: `SyncStatus`. |

**Index:** `idx_audit_user` on `user_id`.
**Index:** `idx_audit_entity` on (`entity_type`, `entity_id`).
**Index:** `idx_audit_created` on `created_at`.

---

### 2.11 `sync_queue`

Tracks every pending record that needs to be pushed to the backend.

| Column | Type | Constraints | Description |
|---|---|---|---|
| `id` | TEXT (UUID) | PK | Client-generated UUID. |
| `entity_type` | TEXT | NOT NULL | Which table: 'OUTGOING_TRANSACTION', 'INVENTORY_MOVEMENT', etc. |
| `entity_id` | TEXT | NOT NULL | UUID of the record to sync. |
| `operation` | TEXT | NOT NULL | 'INSERT' or 'UPDATE'. Never 'DELETE' for immutable tables. |
| `payload` | TEXT | NOT NULL | JSON serialization of the record. |
| `retry_count` | INTEGER | NOT NULL, DEFAULT 0 | Number of failed attempts. |
| `last_error` | TEXT | NULLABLE | Last error message from sync attempt. |
| `status` | TEXT | NOT NULL, DEFAULT 'PENDING' | Enum: `SyncStatus`. |
| `created_at` | TEXT | NOT NULL | ISO-8601 UTC. When queued. |
| `attempted_at` | TEXT | NULLABLE | ISO-8601 UTC. Last attempt time. |

**Index:** `idx_sync_status` on `status`.
**Index:** `idx_sync_entity` on (`entity_type`, `entity_id`).

---

## 3. Relationship Map

```
users
  │
  ├──< inventory_movements.performed_by
  ├──< outgoing_transactions.created_by
  ├──< receipt_logs.created_by
  └──< audit_logs.user_id

tank_types
  │
  ├──< inventory_stock.tank_type_id
  ├──< inventory_movements.tank_type_id
  └──< outgoing_transaction_items.tank_type_id

customers
  │
  └──< outgoing_transactions.customer_id

outgoing_transactions
  │
  ├──< outgoing_transaction_items.transaction_id
  ├──1 signature_records.transaction_id
  └──1 receipt_logs.transaction_id

signature_records
  │
  └──1 receipt_logs.signature_id

inventory_movements
  │
  └──? inventory_stock.last_movement_id
```

### Relationship summary

| Parent | Child | Cardinality | FK Column |
|---|---|---|---|
| `users` | `inventory_movements` | 1 : N | `performed_by` |
| `users` | `outgoing_transactions` | 1 : N | `created_by` |
| `users` | `receipt_logs` | 1 : N | `created_by` |
| `users` | `audit_logs` | 1 : N | `user_id` |
| `tank_types` | `inventory_stock` | 1 : N | `tank_type_id` |
| `tank_types` | `inventory_movements` | 1 : N | `tank_type_id` |
| `tank_types` | `outgoing_transaction_items` | 1 : N | `tank_type_id` |
| `customers` | `outgoing_transactions` | 1 : N | `customer_id` |
| `outgoing_transactions` | `outgoing_transaction_items` | 1 : N | `transaction_id` |
| `outgoing_transactions` | `signature_records` | 1 : 1 | `transaction_id` |
| `outgoing_transactions` | `receipt_logs` | 1 : 1 | `transaction_id` |
| `signature_records` | `receipt_logs` | 1 : 1 | `signature_id` |
| `inventory_movements` | `inventory_stock` | 1 : 0..1 | `last_movement_id` |

---

## 4. Key Constraints Summary

| Rule | Enforcement |
|---|---|
| Inventory cannot go negative | `CHECK(quantity >= 0)` on `inventory_stock.quantity` + validation in Repository layer before writing movement. |
| Finalized receipts are immutable | `receipt_logs` Room DAO has **no** `@Update` or `@Delete`. Only `@Insert` and `@Query`. |
| Finalized transactions cannot be edited | App logic: if `outgoing_transactions.status == FINALIZED`, all write operations are blocked. DAO update method includes `WHERE status != 'FINALIZED'`. |
| Every outgoing transaction needs a signature | `signature_records.transaction_id` is required before status can move to `FINALIZED`. Enforced in domain logic. |
| Every outgoing transaction needs notes | Validated in ViewModel before allowing submission (notes field cannot be blank). |
| Every movement has user + device + timestamp | `performed_by`, `device_id`, `created_at` are all NOT NULL on `inventory_movements`. |
| Receipt numbers are unique | UNIQUE constraint on `receipt_number` in both `outgoing_transactions` and `receipt_logs`. |
| One signature per transaction | UNIQUE constraint on `signature_records.transaction_id`. |
| Corrections via reversal only | No update/delete on finalized records. A new `inventory_movement` with `movement_type = REVERSAL` and `reference_id` pointing to original transaction is created instead. |
| Offline UUID uniqueness | UUIDs generated client-side using `UUID.randomUUID()`. Collision probability is negligible. Server validates on sync. |
