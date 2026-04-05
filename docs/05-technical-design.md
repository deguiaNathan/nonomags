# LPG Inventory App — Technical Design Document

> Authoritative implementation reference for Android client and backend.
> Companion files: [01-database-schema.md], [02-api-endpoints.md], [03-wireframes.md], [04-mvp-build-order.md]
> Kotlin Room entities: `app/src/main/java/com/lpginventory/data/entity/`
> DAOs: `app/src/main/java/com/lpginventory/data/dao/`
> Repositories: `app/src/main/java/com/lpginventory/data/repository/`

---

## 1. Final Data Model

### 1.1 Table Catalog

| # | Table | Purpose | Mutable? | Delete Rule |
|---|---|---|---|---|
| 1 | `users` | App users with roles and credentials | Yes (profile fields) | Soft delete (`is_active = 0`) |
| 2 | `devices` | Registered Android devices | Yes (status, last_seen) | Soft delete (`is_active = 0`) |
| 3 | `tank_types` | Catalog of LPG tank sizes/brands | Yes (name, description) | Soft delete (`is_active = 0`) |
| 4 | `customers` | Delivery customers / buyers | Yes (contact info) | Soft delete (`is_active = 0`) |
| 5 | `trucks` | Vehicles that pick up stock | Yes (plate, driver assignment) | Soft delete (`is_active = 0`) |
| 6 | `inventory_stock` | Current stock counts per type+status | Yes (quantity snapshots) | No delete — always exists |
| 7 | `inventory_movements` | Append-only ledger of every stock change | **Immutable** | **No update, no delete** |
| 8 | `outgoing_transactions` | Header for truck checkout | Status field only | **No delete** — status transitions only |
| 9 | `outgoing_transaction_items` | Line items per outgoing transaction | Mutable while DRAFT | Cascade delete only if parent DRAFT deleted |
| 10 | `signature_records` | Digital waiver signatures | **Immutable** | **No update, no delete** |
| 11 | `receipt_logs` | Frozen receipt snapshots | **Immutable** | **No update, no delete** |
| 12 | `audit_logs` | Activity trail | **Immutable** | **No update, no delete** |
| 13 | `sync_queue` | Offline sync queue | Yes (status, retry) | Delete only after confirmed SYNCED |

### 1.2 Table Definitions with Backend SQL

#### `users`

```sql
CREATE TABLE users (
    id              TEXT PRIMARY KEY,               -- UUID v4, client-generated
    server_id       TEXT UNIQUE,                    -- assigned by backend on first sync, NULL until synced
    username        TEXT NOT NULL UNIQUE,
    display_name    TEXT NOT NULL,
    password_hash   TEXT NOT NULL,                  -- bcrypt on server, cached locally
    pin_hash        TEXT,                           -- optional quick-auth PIN
    role            TEXT NOT NULL CHECK (role IN ('OWNER','ADMIN','STORE_MANAGER','STAFF','DRIVER')),
    is_active       INTEGER NOT NULL DEFAULT 1,
    created_at      TEXT NOT NULL,                  -- ISO-8601 UTC
    updated_at      TEXT NOT NULL,
    sync_status     TEXT NOT NULL DEFAULT 'PENDING' CHECK (sync_status IN ('PENDING','IN_PROGRESS','SYNCED','FAILED'))
);
CREATE INDEX idx_users_username ON users(username);
CREATE INDEX idx_users_role ON users(role);
```

#### `devices` (NEW)

Tracks each Android device that has logged into the app. Used for audit trail, sync provenance, and device management.

```sql
CREATE TABLE devices (
    id              TEXT PRIMARY KEY,               -- UUID v4, generated on first app launch
    device_name     TEXT NOT NULL,                  -- e.g., "Samsung Galaxy A54"
    android_id      TEXT NOT NULL UNIQUE,           -- Settings.Secure.ANDROID_ID
    os_version      TEXT NOT NULL,                  -- e.g., "Android 14"
    app_version     TEXT NOT NULL,                  -- e.g., "1.0.0"
    status          TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','REVOKED','LOST')),
    registered_by   TEXT NOT NULL REFERENCES users(id),
    last_seen_at    TEXT NOT NULL,                  -- updated on each app open
    last_sync_at    TEXT,                           -- last successful sync timestamp
    is_active       INTEGER NOT NULL DEFAULT 1,
    created_at      TEXT NOT NULL,
    updated_at      TEXT NOT NULL,
    sync_status     TEXT NOT NULL DEFAULT 'PENDING'
);
CREATE INDEX idx_devices_android_id ON devices(android_id);
CREATE INDEX idx_devices_status ON devices(status);
```

#### `tank_types`

```sql
CREATE TABLE tank_types (
    id              TEXT PRIMARY KEY,
    server_id       TEXT UNIQUE,
    name            TEXT NOT NULL UNIQUE,            -- "11kg Petron LPG"
    weight_kg       REAL NOT NULL,                   -- 11.0
    brand           TEXT,                            -- "Petron Gasul"
    description     TEXT,
    is_active       INTEGER NOT NULL DEFAULT 1,
    created_at      TEXT NOT NULL,
    updated_at      TEXT NOT NULL,
    sync_status     TEXT NOT NULL DEFAULT 'PENDING'
);
CREATE INDEX idx_tank_types_weight ON tank_types(weight_kg);
```

#### `customers`

```sql
CREATE TABLE customers (
    id              TEXT PRIMARY KEY,
    server_id       TEXT UNIQUE,
    name            TEXT NOT NULL,                   -- "Mang Tomas Delivery Services"
    contact_number  TEXT,
    address         TEXT,
    is_active       INTEGER NOT NULL DEFAULT 1,
    created_at      TEXT NOT NULL,
    updated_at      TEXT NOT NULL,
    sync_status     TEXT NOT NULL DEFAULT 'PENDING'
);
CREATE INDEX idx_customers_name ON customers(name);
```

#### `trucks` (NEW)

Separates vehicle data from customer data. A customer can have multiple trucks. A truck has a plate number and an optionally assigned driver.

```sql
CREATE TABLE trucks (
    id              TEXT PRIMARY KEY,
    server_id       TEXT UNIQUE,
    customer_id     TEXT NOT NULL REFERENCES customers(id),
    plate_number    TEXT NOT NULL,                   -- "ABC-1234"
    description     TEXT,                            -- "White Isuzu Elf"
    assigned_driver TEXT REFERENCES users(id),       -- optional FK to a DRIVER user
    is_active       INTEGER NOT NULL DEFAULT 1,
    created_at      TEXT NOT NULL,
    updated_at      TEXT NOT NULL,
    sync_status     TEXT NOT NULL DEFAULT 'PENDING'
);
CREATE UNIQUE INDEX idx_trucks_plate ON trucks(plate_number) WHERE is_active = 1;
CREATE INDEX idx_trucks_customer ON trucks(customer_id);
```

#### `inventory_stock`

```sql
CREATE TABLE inventory_stock (
    id              TEXT PRIMARY KEY,
    tank_type_id    TEXT NOT NULL REFERENCES tank_types(id),
    tank_status     TEXT NOT NULL CHECK (tank_status IN ('FILLED','EMPTY','FOR_REFILL','DAMAGED','FOR_RETURN')),
    quantity        INTEGER NOT NULL CHECK (quantity >= 0),  -- HARD CONSTRAINT: never negative
    last_movement_id TEXT REFERENCES inventory_movements(id),
    updated_at      TEXT NOT NULL,
    sync_status     TEXT NOT NULL DEFAULT 'PENDING',
    UNIQUE(tank_type_id, tank_status)
);
CREATE INDEX idx_stock_type ON inventory_stock(tank_type_id);
```

#### `inventory_movements`

**Append-only. No UPDATE. No DELETE.**

```sql
CREATE TABLE inventory_movements (
    id              TEXT PRIMARY KEY,
    server_id       TEXT UNIQUE,
    tank_type_id    TEXT NOT NULL REFERENCES tank_types(id),
    movement_type   TEXT NOT NULL CHECK (movement_type IN (
                        'STOCK_IN','STOCK_OUT','ADJUSTMENT','REVERSAL',
                        'RETURN_IN','REFILL_SEND','REFILL_RECEIVE','DAMAGE_OUT')),
    tank_status_from TEXT,                           -- NULL for STOCK_IN (no prior status)
    tank_status_to  TEXT NOT NULL,
    quantity        INTEGER NOT NULL CHECK (quantity > 0),  -- always positive, direction from type
    reference_type  TEXT,                            -- 'OUTGOING_TRANSACTION', 'MANUAL', 'REVERSAL'
    reference_id    TEXT,                            -- UUID of related record
    notes           TEXT,
    performed_by    TEXT NOT NULL REFERENCES users(id),
    device_id       TEXT NOT NULL REFERENCES devices(id),
    created_at      TEXT NOT NULL,
    sync_status     TEXT NOT NULL DEFAULT 'PENDING'
);
CREATE INDEX idx_movements_tank ON inventory_movements(tank_type_id);
CREATE INDEX idx_movements_ref ON inventory_movements(reference_type, reference_id);
CREATE INDEX idx_movements_created ON inventory_movements(created_at);
CREATE INDEX idx_movements_user ON inventory_movements(performed_by);
```

#### `outgoing_transactions`

```sql
CREATE TABLE outgoing_transactions (
    id              TEXT PRIMARY KEY,
    server_id       TEXT UNIQUE,
    receipt_number  TEXT NOT NULL UNIQUE,            -- "OUT-20260326-0001"
    customer_id     TEXT NOT NULL REFERENCES customers(id),
    truck_id        TEXT REFERENCES trucks(id),      -- optional: which truck is loading
    status          TEXT NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','PENDING_SIGNATURE','FINALIZED','VOIDED')),
    notes           TEXT,
    total_items     INTEGER NOT NULL DEFAULT 0,
    created_by      TEXT NOT NULL REFERENCES users(id),
    finalized_at    TEXT,
    device_id       TEXT NOT NULL REFERENCES devices(id),
    created_at      TEXT NOT NULL,
    updated_at      TEXT NOT NULL,
    sync_status     TEXT NOT NULL DEFAULT 'PENDING'
);
CREATE INDEX idx_outgoing_receipt ON outgoing_transactions(receipt_number);
CREATE INDEX idx_outgoing_customer ON outgoing_transactions(customer_id);
CREATE INDEX idx_outgoing_truck ON outgoing_transactions(truck_id);
CREATE INDEX idx_outgoing_status ON outgoing_transactions(status);
CREATE INDEX idx_outgoing_created ON outgoing_transactions(created_at);
```

#### `outgoing_transaction_items`

```sql
CREATE TABLE outgoing_transaction_items (
    id              TEXT PRIMARY KEY,
    transaction_id  TEXT NOT NULL REFERENCES outgoing_transactions(id) ON DELETE CASCADE,
    tank_type_id    TEXT NOT NULL REFERENCES tank_types(id),
    tank_status     TEXT NOT NULL,
    quantity        INTEGER NOT NULL CHECK (quantity > 0),
    notes           TEXT,
    created_at      TEXT NOT NULL,
    UNIQUE(transaction_id, tank_type_id, tank_status)
);
CREATE INDEX idx_txn_items_txn ON outgoing_transaction_items(transaction_id);
```

#### `signature_records`

**Immutable. No UPDATE. No DELETE.**

```sql
CREATE TABLE signature_records (
    id              TEXT PRIMARY KEY,
    server_id       TEXT UNIQUE,
    transaction_id  TEXT NOT NULL UNIQUE REFERENCES outgoing_transactions(id),
    signer_name     TEXT NOT NULL,
    signer_role     TEXT NOT NULL,                   -- 'STORE_MANAGER', 'DRIVER', 'CUSTOMER'
    signature_data  BLOB NOT NULL,                   -- PNG bytes
    waiver_text     TEXT NOT NULL,
    signed_at       TEXT NOT NULL,
    device_id       TEXT NOT NULL REFERENCES devices(id),
    sync_status     TEXT NOT NULL DEFAULT 'PENDING'
);
CREATE INDEX idx_sig_txn ON signature_records(transaction_id);
```

#### `receipt_logs`

**Immutable. No UPDATE. No DELETE. This is the critical business rule.**

```sql
CREATE TABLE receipt_logs (
    id              TEXT PRIMARY KEY,
    server_id       TEXT UNIQUE,
    receipt_number  TEXT NOT NULL UNIQUE,
    transaction_id  TEXT NOT NULL UNIQUE REFERENCES outgoing_transactions(id),
    customer_name   TEXT NOT NULL,                   -- SNAPSHOT at finalization time
    truck_plate     TEXT,                            -- SNAPSHOT of truck plate at finalization
    items_snapshot  TEXT NOT NULL,                   -- JSON: frozen line items
    total_items     INTEGER NOT NULL,
    notes           TEXT,
    signature_id    TEXT NOT NULL REFERENCES signature_records(id),
    created_by      TEXT NOT NULL REFERENCES users(id),
    created_by_name TEXT NOT NULL,                   -- SNAPSHOT of user display name
    device_id       TEXT NOT NULL REFERENCES devices(id),
    finalized_at    TEXT NOT NULL,
    sync_status     TEXT NOT NULL DEFAULT 'PENDING'
);
CREATE INDEX idx_receipt_number ON receipt_logs(receipt_number);
CREATE INDEX idx_receipt_finalized ON receipt_logs(finalized_at);
CREATE INDEX idx_receipt_customer ON receipt_logs(customer_name);
```

#### `audit_logs`

**Immutable. No UPDATE. No DELETE.**

```sql
CREATE TABLE audit_logs (
    id              TEXT PRIMARY KEY,
    server_id       TEXT UNIQUE,
    user_id         TEXT NOT NULL REFERENCES users(id),
    action          TEXT NOT NULL,                   -- enum value
    entity_type     TEXT NOT NULL,
    entity_id       TEXT NOT NULL,
    details         TEXT,                            -- JSON context
    device_id       TEXT NOT NULL REFERENCES devices(id),
    created_at      TEXT NOT NULL,
    sync_status     TEXT NOT NULL DEFAULT 'PENDING'
);
CREATE INDEX idx_audit_user ON audit_logs(user_id);
CREATE INDEX idx_audit_entity ON audit_logs(entity_type, entity_id);
CREATE INDEX idx_audit_action ON audit_logs(action);
CREATE INDEX idx_audit_created ON audit_logs(created_at);
```

#### `sync_queue`

```sql
CREATE TABLE sync_queue (
    id              TEXT PRIMARY KEY,
    entity_type     TEXT NOT NULL,
    entity_id       TEXT NOT NULL,
    operation       TEXT NOT NULL CHECK (operation IN ('INSERT','UPDATE')),
    payload         TEXT NOT NULL,                   -- full JSON of the record
    retry_count     INTEGER NOT NULL DEFAULT 0,
    max_retries     INTEGER NOT NULL DEFAULT 5,
    last_error      TEXT,
    status          TEXT NOT NULL DEFAULT 'PENDING',
    created_at      TEXT NOT NULL,
    attempted_at    TEXT,
    UNIQUE(entity_type, entity_id, operation)        -- prevents duplicate queue entries
);
CREATE INDEX idx_sync_status ON sync_queue(status);
CREATE INDEX idx_sync_created ON sync_queue(created_at);
```

---

## 2. Relationship Map

### 2.1 Entity Relationships

```
users
  │
  ├──1:N──→ devices.registered_by
  ├──1:N──→ inventory_movements.performed_by
  ├──1:N──→ outgoing_transactions.created_by
  ├──1:N──→ receipt_logs.created_by
  ├──1:N──→ audit_logs.user_id
  └──1:N──→ trucks.assigned_driver (optional)

devices
  │
  ├──1:N──→ inventory_movements.device_id
  ├──1:N──→ outgoing_transactions.device_id
  ├──1:N──→ signature_records.device_id
  ├──1:N──→ receipt_logs.device_id
  └──1:N──→ audit_logs.device_id

customers
  │
  ├──1:N──→ trucks.customer_id
  └──1:N──→ outgoing_transactions.customer_id

trucks
  │
  └──1:N──→ outgoing_transactions.truck_id

tank_types
  │
  ├──1:N──→ inventory_stock.tank_type_id
  ├──1:N──→ inventory_movements.tank_type_id
  └──1:N──→ outgoing_transaction_items.tank_type_id

outgoing_transactions
  │
  ├──1:N──→ outgoing_transaction_items.transaction_id (CASCADE delete for DRAFT only)
  ├──1:1──→ signature_records.transaction_id
  └──1:1──→ receipt_logs.transaction_id

signature_records
  │
  └──1:1──→ receipt_logs.signature_id

inventory_movements
  │
  └──1:0..1→ inventory_stock.last_movement_id
```

### 2.2 Room Query Patterns

These are the joins you'll actually write in DAOs.

| Query Need | Tables Joined | Room Strategy |
|---|---|---|
| Stock summary with tank names | `inventory_stock` + `tank_types` | `@Query` with INNER JOIN, return `StockSummaryRow` data class |
| Transaction with all items | `outgoing_transactions` + `outgoing_transaction_items` | `@Transaction` method in DAO, two queries composed in code |
| Transaction with customer + truck | `outgoing_transactions` + `customers` + `trucks` | `@Query` with LEFT JOIN, return `TransactionDetailRow` |
| Receipt with signature metadata | `receipt_logs` + `signature_records` | `@Query` with INNER JOIN, return `ReceiptWithSignature` |
| Movement history with user names | `inventory_movements` + `users` | `@Query` with INNER JOIN, return `MovementWithUser` |
| Audit trail with user + entity | `audit_logs` + `users` | `@Query` with INNER JOIN, return `AuditWithUser` |

### 2.3 Room Relation Data Classes

```kotlin
// Used by DAO @Transaction queries — not stored in DB
data class TransactionWithDetails(
    val transaction: OutgoingTransactionEntity,
    val customer: CustomerEntity,
    val truck: TruckEntity?,
    val items: List<OutgoingTransactionItemEntity>,
    val signature: SignatureRecordEntity?
)

data class ReceiptWithSignature(
    val receipt: ReceiptLogEntity,
    val signature: SignatureRecordEntity
)

data class MovementWithUser(
    val id: String,
    val tankTypeId: String,
    val tankTypeName: String,
    val movementType: String,
    val tankStatusFrom: String?,
    val tankStatusTo: String,
    val quantity: Int,
    val notes: String?,
    val performedByName: String,
    val deviceName: String,
    val createdAt: String
)

data class StockSummaryRow(
    val tankTypeId: String,
    val tankTypeName: String,
    val weightKg: Double,
    val brand: String?,
    val tankStatus: String,
    val quantity: Int
)

data class AuditWithUser(
    val id: String,
    val userName: String,
    val action: String,
    val entityType: String,
    val entityId: String,
    val details: String?,
    val deviceName: String,
    val createdAt: String
)
```

---

## 3. Status and Enums

### 3.1 Complete Enum Definitions

#### `UserRole`
| Value | Can create txn | Can finalize | Can reverse | Can manage users | Can view audit |
|---|---|---|---|---|---|
| `OWNER` | Yes | Yes | Yes | Yes | Yes |
| `ADMIN` | Yes | Yes | Yes | Yes | Yes |
| `STORE_MANAGER` | Yes | Yes | No | No | No |
| `STAFF` | No | No | No | No | No |
| `DRIVER` | No | No | No | No | No |

#### `TankStatus`
| Value | Meaning | Example |
|---|---|---|
| `FILLED` | Full LPG tank ready for delivery/sale | 11kg Petron with gas, sealed |
| `EMPTY` | Returned or used tank, no gas | Customer returned empty 11kg |
| `FOR_REFILL` | Empty tank sent to refilling plant | Batch of 20 empties loaded for refill run |
| `DAMAGED` | Tank with valve leak, dent, or rust — pulled from circulation | Valve leak found on 22kg during inspection |
| `FOR_RETURN` | Marked for return to brand owner/supplier | Expired Solane tanks to return |

#### `MovementType`
| Value | Stock Effect | Reference |
|---|---|---|
| `STOCK_IN` | +quantity to target status | Manual entry, delivery receipt |
| `STOCK_OUT` | -quantity from target status | Outgoing transaction |
| `ADJUSTMENT` | +/- quantity (correction) | Physical count correction |
| `REVERSAL` | +quantity (undo a STOCK_OUT) | Voided outgoing transaction |
| `RETURN_IN` | +quantity to EMPTY or FILLED | Customer returned tanks |
| `REFILL_SEND` | -quantity from EMPTY, context only | Sent empties to refilling plant |
| `REFILL_RECEIVE` | +quantity to FILLED | Received refilled tanks back |
| `DAMAGE_OUT` | -quantity from source, +quantity to DAMAGED | Inspection found damage |

#### `TransactionStatus`
| Value | Editable? | Meaning |
|---|---|---|
| `DRAFT` | Yes — items, notes, customer can change | Transaction started, not yet submitted |
| `PENDING_SIGNATURE` | No — items locked, awaiting signature | Manager confirmed items, flow at signature step |
| `FINALIZED` | **No — fully immutable** | Signed, submitted, receipt generated, stock deducted |
| `VOIDED` | **No** | Reversed by admin — original data preserved, stock restored |

State machine:
```
DRAFT → PENDING_SIGNATURE → FINALIZED → VOIDED
                ↓
              DRAFT (if manager goes back before signing)
```
No other transitions are allowed.

#### `SyncStatus`
| Value | Meaning |
|---|---|
| `PENDING` | Created locally, not yet attempted |
| `IN_PROGRESS` | Currently being uploaded (set by SyncWorker) |
| `SYNCED` | Successfully confirmed by server |
| `FAILED` | Upload attempted and rejected — needs review or retry |

#### `DeviceStatus` (NEW)
| Value | Meaning |
|---|---|
| `ACTIVE` | Device is registered and allowed to sync |
| `REVOKED` | Admin revoked this device — it can still read local data but sync is blocked |
| `LOST` | Device reported lost/stolen — sync blocked, flagged for audit |

#### `AuditAction`
| Value | Entity Type | When |
|---|---|---|
| `LOGIN` | USER | User logs in |
| `LOGOUT` | USER | User logs out |
| `LOGIN_FAILED` | USER | Wrong credentials attempted |
| `STOCK_IN` | INVENTORY_MOVEMENT | Stock received |
| `STOCK_OUT` | INVENTORY_MOVEMENT | Stock sent out via transaction |
| `ADJUSTMENT` | INVENTORY_MOVEMENT | Manual correction |
| `DAMAGE_OUT` | INVENTORY_MOVEMENT | Tank moved to damaged |
| `REFILL_SEND` | INVENTORY_MOVEMENT | Empties sent for refill |
| `REFILL_RECEIVE` | INVENTORY_MOVEMENT | Refilled tanks received |
| `RETURN_IN` | INVENTORY_MOVEMENT | Tanks returned |
| `TRANSACTION_CREATED` | OUTGOING_TRANSACTION | Draft started |
| `TRANSACTION_SUBMITTED` | OUTGOING_TRANSACTION | Moved to PENDING_SIGNATURE |
| `SIGNATURE_ATTACHED` | SIGNATURE_RECORD | Waiver signed |
| `TRANSACTION_FINALIZED` | OUTGOING_TRANSACTION | Receipt generated, stock deducted |
| `REVERSAL_CREATED` | OUTGOING_TRANSACTION | Admin voided a transaction |
| `USER_CREATED` | USER | New user added |
| `USER_UPDATED` | USER | User profile/role changed |
| `USER_DEACTIVATED` | USER | User soft-deleted |
| `DEVICE_REGISTERED` | DEVICE | New device first launch |
| `DEVICE_REVOKED` | DEVICE | Admin revoked a device |
| `SYNC_COMPLETED` | DEVICE | Successful sync batch |
| `SYNC_FAILED` | DEVICE | Sync batch error |

---

## 4. Inventory Rules

### 4.1 Stock Integrity

| Rule | Enforcement Layer | Implementation |
|---|---|---|
| Inventory cannot go negative | DB + Repository | `CHECK(quantity >= 0)` on `inventory_stock`. DAO `decrementStock()` uses `WHERE quantity >= :amount` and returns affected rows — 0 means insufficient. Repository checks before write and throws inside `@Transaction`. |
| Every stock change must be recorded | Repository | Every `stockIn()`, `adjust()`, `changeStatus()` inserts an `inventory_movement` row. No direct updates to `inventory_stock` without a corresponding movement. |
| Every movement has actor + timestamp + device | DB | `performed_by`, `device_id`, `created_at` are all `NOT NULL` on `inventory_movements`. |
| Stock snapshot must match ledger | Periodic check | `SUM(movements)` by type should reconcile with `inventory_stock.quantity`. A background job can verify and flag discrepancies. |

### 4.2 Transaction Integrity

| Rule | Enforcement Layer | Implementation |
|---|---|---|
| Finalized receipts are immutable | DAO | `ReceiptLogDao` exposes only `@Insert` and `@Query`. No `@Update`, no `@Delete`. |
| Finalized transactions cannot be edited | DAO | `updateNotes()` includes `WHERE status = 'DRAFT'`. `finalize()` includes `WHERE status = 'PENDING_SIGNATURE'`. |
| Signature required before finalization | Repository | `finalize()` checks `signatureDao.getByTransactionId()` and throws if null. |
| Notes required before finalization | Repository | `submitForSignature()` checks `notes.isNullOrBlank()` and rejects. |
| Corrections via reversal only | Repository | `createReversal()` is the sole method that modifies a FINALIZED transaction's status. It adds stock back via REVERSAL movements and marks status VOIDED. The original receipt_log row is untouched. |
| Receipt number must be unique | DB | `UNIQUE` constraint on `receipt_number` in both `outgoing_transactions` and `receipt_logs`. |
| Every transaction has a receipt number | Repository | `createDraft()` generates `OUT-{YYYYMMDD}-{SEQ}` immediately using `countByDate()`. |

### 4.3 Sync Integrity

| Rule | Implementation |
|---|---|
| Duplicate submission prevention | `sync_queue` has `UNIQUE(entity_type, entity_id, operation)`. Server API returns `DUPLICATE` (not error) for already-synced records. Client marks these as SYNCED. |
| Idempotent uploads | Server uses client-generated UUID as idempotency key. If the UUID exists, server returns the existing record without re-processing. |
| Sync order matters | Push queue is FIFO by `created_at`. Movements must sync before the transactions that reference them. Transactions must sync before receipt logs. |
| Sync provenance | Every synced record carries `device_id`. Server logs which device uploaded each record. |
| Failed sync does not corrupt local data | Sync failures only update `sync_queue.status` and `retry_count`. Local Room data is never rolled back due to a sync failure. |

### 4.4 Reversal Example

Scenario: Mang Tomas truck loaded 20 x 11kg Petron (FILLED) + 10 x 22kg Petron (FILLED). Transaction finalized. Then driver returns — customer warehouse was closed.

```
Before reversal:
  inventory_stock: 11kg FILLED = 100, 22kg FILLED = 50
  outgoing_transactions: OUT-20260326-0001 status = FINALIZED

Admin creates reversal with reason: "Customer warehouse closed, full load returned"

After reversal (single @Transaction):
  1. outgoing_transactions: OUT-20260326-0001 status = VOIDED
  2. inventory_stock: 11kg FILLED = 120 (+20), 22kg FILLED = 60 (+10)
  3. inventory_movements: 2 new rows with movement_type = REVERSAL,
     reference_id = OUT-20260326-0001
  4. audit_logs: REVERSAL_CREATED entry
  5. receipt_logs: UNCHANGED — original receipt row stays exactly as-is
```

---

## 5. Room Entity Design

### 5.1 Dual ID Pattern (Local UUID + Server ID)

Every entity that syncs to the server uses this pattern:

```kotlin
@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey
    val id: String,           // Client-generated UUID — used for all local FK references

    @ColumnInfo(name = "server_id")
    val serverId: String?,    // NULL until first successful sync. Server assigns this.
    // ...
)
```

**Why dual IDs?**
- `id` (UUID): generated offline via `UUID.randomUUID()`. Used as PK and in all local foreign keys. Available immediately, no server round-trip needed.
- `server_id`: assigned by the backend on first sync. Used for server-side queries, reports, and external API references.

**Sync resolution:**
1. Client creates record with `id = UUID`, `server_id = null`, `sync_status = PENDING`.
2. SyncWorker POSTs record to server. Server generates `server_id`, stores both IDs.
3. Server responds with `{ "id": "<client_uuid>", "server_id": "<server_assigned>" }`.
4. Client updates `server_id` and `sync_status = SYNCED`.

**Collision handling:**
UUID v4 collision probability is ~1 in 2^122. In practice, zero. Server also validates uniqueness on both `id` and `server_id`.

### 5.2 New Entity: DeviceEntity

```kotlin
@Entity(
    tableName = "devices",
    indices = [
        Index(value = ["android_id"], unique = true),
        Index(value = ["status"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["registered_by"],
            onDelete = ForeignKey.RESTRICT
        )
    ]
)
data class DeviceEntity(
    @PrimaryKey
    val id: String,

    @ColumnInfo(name = "device_name")
    val deviceName: String,               // "Samsung Galaxy A54"

    @ColumnInfo(name = "android_id")
    val androidId: String,                // Settings.Secure.ANDROID_ID

    @ColumnInfo(name = "os_version")
    val osVersion: String,                // "Android 14"

    @ColumnInfo(name = "app_version")
    val appVersion: String,               // "1.0.0"

    @ColumnInfo(name = "status")
    val status: DeviceStatus = DeviceStatus.ACTIVE,

    @ColumnInfo(name = "registered_by")
    val registeredBy: String,

    @ColumnInfo(name = "last_seen_at")
    val lastSeenAt: String,

    @ColumnInfo(name = "last_sync_at")
    val lastSyncAt: String? = null,

    @ColumnInfo(name = "is_active", defaultValue = "1")
    val isActive: Boolean = true,

    @ColumnInfo(name = "created_at")
    val createdAt: String,

    @ColumnInfo(name = "updated_at")
    val updatedAt: String,

    @ColumnInfo(name = "sync_status", defaultValue = "PENDING")
    val syncStatus: SyncStatus = SyncStatus.PENDING
)
```

### 5.3 New Entity: TruckEntity

```kotlin
@Entity(
    tableName = "trucks",
    indices = [
        Index(value = ["plate_number"]),
        Index(value = ["customer_id"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customer_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["assigned_driver"],
            onDelete = ForeignKey.SET_NULL
        )
    ]
)
data class TruckEntity(
    @PrimaryKey
    val id: String,

    @ColumnInfo(name = "server_id")
    val serverId: String? = null,

    @ColumnInfo(name = "customer_id")
    val customerId: String,

    @ColumnInfo(name = "plate_number")
    val plateNumber: String,              // "ABC-1234"

    @ColumnInfo(name = "description")
    val description: String? = null,      // "White Isuzu Elf"

    @ColumnInfo(name = "assigned_driver")
    val assignedDriver: String? = null,

    @ColumnInfo(name = "is_active", defaultValue = "1")
    val isActive: Boolean = true,

    @ColumnInfo(name = "created_at")
    val createdAt: String,

    @ColumnInfo(name = "updated_at")
    val updatedAt: String,

    @ColumnInfo(name = "sync_status", defaultValue = "PENDING")
    val syncStatus: SyncStatus = SyncStatus.PENDING
)
```

### 5.4 Updated OutgoingTransactionEntity (with truck_id)

```kotlin
@Entity(
    tableName = "outgoing_transactions",
    indices = [
        Index(value = ["receipt_number"], unique = true),
        Index(value = ["customer_id"]),
        Index(value = ["truck_id"]),
        Index(value = ["status"]),
        Index(value = ["created_at"])
    ],
    foreignKeys = [
        ForeignKey(entity = CustomerEntity::class, parentColumns = ["id"], childColumns = ["customer_id"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = TruckEntity::class, parentColumns = ["id"], childColumns = ["truck_id"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["created_by"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = DeviceEntity::class, parentColumns = ["id"], childColumns = ["device_id"], onDelete = ForeignKey.RESTRICT)
    ]
)
data class OutgoingTransactionEntity(
    @PrimaryKey
    val id: String,

    @ColumnInfo(name = "server_id")
    val serverId: String? = null,

    @ColumnInfo(name = "receipt_number")
    val receiptNumber: String,

    @ColumnInfo(name = "customer_id")
    val customerId: String,

    @ColumnInfo(name = "truck_id")
    val truckId: String? = null,          // NEW: which truck is loading

    @ColumnInfo(name = "status", defaultValue = "DRAFT")
    val status: TransactionStatus = TransactionStatus.DRAFT,

    @ColumnInfo(name = "notes")
    val notes: String? = null,

    @ColumnInfo(name = "total_items", defaultValue = "0")
    val totalItems: Int = 0,

    @ColumnInfo(name = "created_by")
    val createdBy: String,

    @ColumnInfo(name = "finalized_at")
    val finalizedAt: String? = null,

    @ColumnInfo(name = "device_id")
    val deviceId: String,

    @ColumnInfo(name = "created_at")
    val createdAt: String,

    @ColumnInfo(name = "updated_at")
    val updatedAt: String,

    @ColumnInfo(name = "sync_status", defaultValue = "PENDING")
    val syncStatus: SyncStatus = SyncStatus.PENDING
)
```

### 5.5 Updated ReceiptLogEntity (with truck_plate snapshot)

```kotlin
@Entity(tableName = "receipt_logs")
data class ReceiptLogEntity(
    // ... existing fields ...

    @ColumnInfo(name = "truck_plate")
    val truckPlate: String? = null,       // NEW: snapshot of plate at finalization

    // ... rest unchanged ...
)
```

### 5.6 Immutability Pattern Summary

For immutable tables, the DAO enforces the contract:

```kotlin
@Dao
interface ReceiptLogDao {
    @Insert
    suspend fun insert(receipt: ReceiptLogEntity)

    @Query("SELECT * FROM receipt_logs WHERE id = :id")
    suspend fun getById(id: String): ReceiptLogEntity?

    // ... more @Query methods ...

    // NO @Update METHODS EXIST
    // NO @Delete METHODS EXIST
    // This is intentional and must survive code review.
}
```

This same pattern applies to: `ReceiptLogDao`, `SignatureRecordDao`, `InventoryMovementDao`, `AuditLogDao`.

> **Code review checkpoint:** Any PR that adds `@Update` or `@Delete` to these four DAOs must be rejected.

### 5.7 Common Embedded Fields

To reduce boilerplate, use a reusable sync metadata pattern:

```kotlin
data class SyncMeta(
    @ColumnInfo(name = "sync_status", defaultValue = "PENDING")
    val syncStatus: SyncStatus = SyncStatus.PENDING,

    @ColumnInfo(name = "created_at")
    val createdAt: String,

    @ColumnInfo(name = "updated_at")
    val updatedAt: String
)
```

However, Room `@Embedded` does not work well when field names collide across entities. In practice, declare the fields directly on each entity as already done. The redundancy is acceptable for clarity.

---

## 6. DAO and Repository Plan

### 6.1 New DAOs

#### DeviceDao

```kotlin
@Dao
interface DeviceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(device: DeviceEntity)

    @Query("SELECT * FROM devices WHERE android_id = :androidId AND is_active = 1")
    suspend fun getByAndroidId(androidId: String): DeviceEntity?

    @Query("SELECT * FROM devices WHERE id = :id")
    suspend fun getById(id: String): DeviceEntity?

    @Query("UPDATE devices SET last_seen_at = :now, app_version = :version WHERE id = :id")
    suspend fun updateLastSeen(id: String, now: String, version: String)

    @Query("UPDATE devices SET last_sync_at = :now WHERE id = :id")
    suspend fun updateLastSync(id: String, now: String)

    @Query("UPDATE devices SET status = :status, updated_at = :now WHERE id = :id")
    suspend fun updateStatus(id: String, status: DeviceStatus, now: String)

    @Query("SELECT * FROM devices WHERE is_active = 1 ORDER BY last_seen_at DESC")
    fun observeAll(): Flow<List<DeviceEntity>>
}
```

#### TruckDao

```kotlin
@Dao
interface TruckDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(truck: TruckEntity)

    @Update
    suspend fun update(truck: TruckEntity)

    @Query("SELECT * FROM trucks WHERE id = :id")
    suspend fun getById(id: String): TruckEntity?

    @Query("SELECT * FROM trucks WHERE customer_id = :customerId AND is_active = 1 ORDER BY plate_number")
    fun observeByCustomer(customerId: String): Flow<List<TruckEntity>>

    @Query("SELECT * FROM trucks WHERE is_active = 1 ORDER BY plate_number")
    fun observeAll(): Flow<List<TruckEntity>>

    @Query("""
        SELECT * FROM trucks
        WHERE is_active = 1
          AND (plate_number LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%')
        ORDER BY plate_number
    """)
    suspend fun search(query: String): List<TruckEntity>

    @Query("UPDATE trucks SET is_active = 0, updated_at = :now WHERE id = :id")
    suspend fun deactivate(id: String, now: String)
}
```

### 6.2 Repository Responsibilities (updated)

| Repository | Responsibilities | Key Methods |
|---|---|---|
| `AuthRepository` | Login (online + offline fallback), PIN verify, logout, session management, role permission checks | `login()`, `verifyPin()`, `logout()`, `canCreateTransaction(role)`, `canReverse(role)` |
| `DeviceRepository` | Device registration on first launch, heartbeat updates, device status management | `registerOrUpdate()`, `heartbeat()`, `getDeviceId()` |
| `InventoryRepository` | Stock in, adjust, change status — each as atomic Room @Transaction with movement + stock update + audit | `stockIn()`, `adjust()`, `changeStatus()`, `observeStockSummary()` |
| `OutgoingTransactionRepository` | Full truck checkout lifecycle: draft → items → notes → signature → finalize → reversal | `createDraft()`, `addItem()`, `removeItem()`, `updateNotes()`, `submitForSignature()`, `attachSignature()`, `finalize()`, `createReversal()` |
| `ReceiptRepository` | Read-only receipt access. **No mutation methods.** | `observeAll()`, `search()`, `getById()`, `getSignature()` |
| `AuditRepository` | Read-only audit trail queries with filters | `observeRecent()`, `observeByUser()`, `observeByEntity()` |
| `SyncRepository` | Queue management: enqueue, batch retrieval, mark synced/failed, purge | `getNextBatch()`, `markSynced()`, `markFailed()`, `observePendingCount()` |
| `CustomerRepository` | CRUD for customers | `getActive()`, `search()`, `insert()`, `update()` |
| `TruckRepository` | CRUD for trucks, filtered by customer | `getByCustomer()`, `search()`, `insert()`, `update()` |

### 6.3 Updated OutgoingTransactionDao (with truck)

Add to the existing DAO:

```kotlin
// Updated createDraft support
@Query("""
    UPDATE outgoing_transactions
    SET truck_id = :truckId, updated_at = :now, sync_status = 'PENDING'
    WHERE id = :id AND status = 'DRAFT'
""")
suspend fun updateTruck(id: String, truckId: String?, now: String): Int

// Transaction detail with customer + truck names
@Query("""
    SELECT
        t.*,
        c.name AS customerName,
        c.contact_number AS customerContact,
        tr.plate_number AS truckPlate,
        tr.description AS truckDescription,
        u.display_name AS createdByName
    FROM outgoing_transactions t
    INNER JOIN customers c ON c.id = t.customer_id
    LEFT JOIN trucks tr ON tr.id = t.truck_id
    INNER JOIN users u ON u.id = t.created_by
    WHERE t.id = :id
""")
suspend fun getDetailById(id: String): TransactionDetailRow?
```

---

## 7. API Contract

### 7.1 New/Updated Endpoints

The base API is documented in `02-api-endpoints.md`. Below are additions and refinements for the new tables and idempotency strategies.

#### POST `/auth/login`
- **Idempotency:** Not needed (stateless auth)
- **Offline behavior:** Client falls back to cached credentials in Room

#### GET `/devices`
Admin endpoint to list all registered devices.

**Response (200):**
```json
{
  "devices": [
    {
      "id": "dev-001",
      "device_name": "Samsung Galaxy A54",
      "android_id": "a1b2c3d4e5f6",
      "os_version": "Android 14",
      "app_version": "1.0.0",
      "status": "ACTIVE",
      "registered_by_name": "Juan Dela Cruz",
      "last_seen_at": "2026-03-26T08:00:00Z",
      "last_sync_at": "2026-03-26T08:45:00Z"
    }
  ]
}
```

#### PUT `/devices/{id}/status`
Admin endpoint to revoke/reactivate a device.

**Request:**
```json
{
  "status": "REVOKED",
  "reason": "Device reported lost by staff"
}
```

#### GET `/trucks`
**Query params:** `?customer_id=`, `?search=`

**Response (200):**
```json
{
  "trucks": [
    {
      "id": "trk-001",
      "customer_id": "c-001",
      "customer_name": "Mang Tomas Delivery Services",
      "plate_number": "ABC-1234",
      "description": "White Isuzu Elf",
      "assigned_driver": "Pedro Reyes",
      "is_active": true
    }
  ]
}
```

#### POST `/trucks`
**Request:**
```json
{
  "id": "trk-002",
  "customer_id": "c-001",
  "plate_number": "DEF-5678",
  "description": "Blue Mitsubishi Canter",
  "assigned_driver": "u-driver-001"
}
```

### 7.2 Idempotency Strategy

| Endpoint | Idempotency Key | Strategy |
|---|---|---|
| `POST /sync/push` | `entity_id` per batch item | Server checks if UUID exists. If yes → returns `DUPLICATE`, not error. Client marks as SYNCED. |
| `POST /outgoing-transactions` | `id` field (client UUID) | Server `INSERT ... ON CONFLICT(id) DO NOTHING`. Returns existing record if duplicate. |
| `POST /inventory/movements` (via sync) | `id` field | Same as above. UUID is the idempotency key. |
| `POST /auth/login` | N/A | Stateless — repeated calls are fine. |
| `PUT /users/{id}` | `updated_at` | Server rejects if `updated_at` < server's version (optimistic concurrency). |

### 7.3 Sync Ordering

The `POST /sync/push` batch must respect dependency order:

```
1. users (if locally created)
2. devices
3. customers
4. trucks
5. tank_types (if locally created)
6. inventory_movements
7. outgoing_transactions + items + signature (bundled)
8. receipt_logs
9. audit_logs (last — references all other entities)
```

The SyncWorker sorts the queue by `entity_type` in this priority order before batching.

---

## 8. Example JSON Payloads

### 8.1 Login Response

```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJ1c2VyX2lkIjoiMDAxIiwicm9sZSI6IlNUT1JFX01BTkFHRVIifQ.abc123",
  "expires_at": "2026-03-27T06:00:00Z",
  "user": {
    "id": "u-juan-001",
    "server_id": "sv-u-10042",
    "username": "manager_juan",
    "display_name": "Juan Dela Cruz",
    "role": "STORE_MANAGER",
    "is_active": true
  },
  "device": {
    "id": "dev-samsung-a54-001",
    "status": "ACTIVE"
  }
}
```

### 8.2 Inventory Stock Item

```json
{
  "tank_type_id": "tt-11kg-petron",
  "tank_type_name": "11kg Petron LPG",
  "weight_kg": 11.0,
  "brand": "Petron Gasul",
  "buckets": [
    { "tank_status": "FILLED", "quantity": 120 },
    { "tank_status": "EMPTY", "quantity": 45 },
    { "tank_status": "FOR_REFILL", "quantity": 30 },
    { "tank_status": "DAMAGED", "quantity": 3 },
    { "tank_status": "FOR_RETURN", "quantity": 0 }
  ],
  "total_tanks": 198
}
```

### 8.3 Inventory Movement

```json
{
  "id": "m-20260326-001",
  "server_id": null,
  "tank_type_id": "tt-11kg-petron",
  "movement_type": "STOCK_IN",
  "tank_status_from": null,
  "tank_status_to": "FILLED",
  "quantity": 50,
  "reference_type": "MANUAL",
  "reference_id": null,
  "notes": "Delivery from Petron Pandacan depot. DR# 2026-0412. Received by Juan at loading bay.",
  "performed_by": "u-juan-001",
  "performed_by_name": "Juan Dela Cruz",
  "device_id": "dev-samsung-a54-001",
  "device_name": "Samsung Galaxy A54",
  "created_at": "2026-03-26T06:30:00Z",
  "sync_status": "PENDING"
}
```

### 8.4 Outgoing Transaction Submit (full payload for sync)

```json
{
  "id": "txn-20260326-001",
  "receipt_number": "OUT-20260326-0001",
  "customer_id": "c-mang-tomas-001",
  "truck_id": "trk-abc1234",
  "status": "FINALIZED",
  "notes": "Regular weekly delivery for Mang Tomas. 20x 11kg filled + 10x 22kg filled. Driver Pedro confirmed count at loading dock. All seals intact.",
  "total_items": 30,
  "created_by": "u-juan-001",
  "finalized_at": "2026-03-26T08:20:00Z",
  "device_id": "dev-samsung-a54-001",
  "created_at": "2026-03-26T08:00:00Z",
  "items": [
    {
      "id": "ti-001",
      "tank_type_id": "tt-11kg-petron",
      "tank_status": "FILLED",
      "quantity": 20,
      "notes": "Standard household stock for Quezon City route"
    },
    {
      "id": "ti-002",
      "tank_type_id": "tt-22kg-petron",
      "tank_status": "FILLED",
      "quantity": 10,
      "notes": "For restaurant clients along Mabini Ave"
    }
  ],
  "signature": {
    "id": "sig-001",
    "signer_name": "Juan Dela Cruz",
    "signer_role": "STORE_MANAGER",
    "signature_data": "iVBORw0KGgoAAAANSUhEUgAA... (base64 PNG)",
    "waiver_text": "I, the undersigned, certify that the 30 tank(s) listed in receipt OUT-20260326-0001 have been physically counted and loaded onto truck ABC-1234. I accept responsibility for the accuracy of this record and acknowledge that this receipt cannot be modified after submission.",
    "signed_at": "2026-03-26T08:18:00Z",
    "device_id": "dev-samsung-a54-001"
  }
}
```

### 8.5 Finalized Receipt Log

```json
{
  "id": "r-20260326-001",
  "receipt_number": "OUT-20260326-0001",
  "transaction_id": "txn-20260326-001",
  "customer_name": "Mang Tomas Delivery Services",
  "truck_plate": "ABC-1234",
  "items_snapshot": [
    {
      "tank_type_id": "tt-11kg-petron",
      "tank_type_name": "11kg Petron LPG",
      "tank_status": "FILLED",
      "quantity": 20,
      "notes": "Standard household stock for Quezon City route"
    },
    {
      "tank_type_id": "tt-22kg-petron",
      "tank_type_name": "22kg Petron LPG",
      "tank_status": "FILLED",
      "quantity": 10,
      "notes": "For restaurant clients along Mabini Ave"
    }
  ],
  "total_items": 30,
  "notes": "Regular weekly delivery for Mang Tomas. Driver Pedro confirmed count at loading dock.",
  "signature_id": "sig-001",
  "created_by": "u-juan-001",
  "created_by_name": "Juan Dela Cruz",
  "device_id": "dev-samsung-a54-001",
  "finalized_at": "2026-03-26T08:20:00Z",
  "sync_status": "SYNCED"
}
```

### 8.6 Signature Upload Metadata

```json
{
  "id": "sig-001",
  "transaction_id": "txn-20260326-001",
  "signer_name": "Juan Dela Cruz",
  "signer_role": "STORE_MANAGER",
  "waiver_text": "I, the undersigned, certify that the 30 tank(s) listed in receipt OUT-20260326-0001 have been physically counted and loaded onto truck ABC-1234...",
  "signed_at": "2026-03-26T08:18:00Z",
  "device_id": "dev-samsung-a54-001",
  "image_size_bytes": 24576,
  "image_format": "PNG",
  "image_dimensions": "600x200"
}
```

### 8.7 Audit Log Entry

```json
{
  "id": "a-20260326-004",
  "user_id": "u-juan-001",
  "user_name": "Juan Dela Cruz",
  "action": "TRANSACTION_FINALIZED",
  "entity_type": "OUTGOING_TRANSACTION",
  "entity_id": "txn-20260326-001",
  "details": {
    "receipt_number": "OUT-20260326-0001",
    "customer": "Mang Tomas Delivery Services",
    "truck": "ABC-1234",
    "total_items": 30,
    "items": [
      { "type": "11kg Petron", "status": "FILLED", "qty": 20 },
      { "type": "22kg Petron", "status": "FILLED", "qty": 10 }
    ]
  },
  "device_id": "dev-samsung-a54-001",
  "device_name": "Samsung Galaxy A54",
  "created_at": "2026-03-26T08:20:00Z"
}
```

---

## 9. Wireframes

Full wireframes are in `03-wireframes.md` (25 screens). Below are the additions for the new truck selection and device management screens.

### 9.1 Truck Selection (within outgoing flow Step 1)

```
┌─────────────────────────────────────┐
│ ←  New Outgoing                     │
│     Step 1 of 6: Customer & Truck   │
├─────────────────────────────────────┤
│                                     │
│  ── Select Customer ──────────────  │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ ● Mang Tomas Delivery Svc     │ │
│  │   09171234567                  │ │
│  │   Rizal St., Quezon City      │ │
│  └────────────────────────────────┘ │
│                                     │
│  ── Select Truck ─────────────────  │
│  (appears after customer selected)  │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ ○ ABC-1234                     │ │
│  │   White Isuzu Elf             │ │
│  │   Driver: Pedro Reyes         │ │
│  └────────────────────────────────┘ │
│  ┌────────────────────────────────┐ │
│  │ ○ DEF-5678                     │ │
│  │   Blue Mitsubishi Canter      │ │
│  │   Driver: (unassigned)        │ │
│  └────────────────────────────────┘ │
│                                     │
│  [ + Add New Truck ]                │
│  [ Skip — no truck ]                │
│                                     │
│  ┌──────────────────────────────┐   │
│  │          NEXT →              │   │
│  └──────────────────────────────┘   │
│                                     │
└─────────────────────────────────────┘
```

### 9.2 Device Management (Admin only, under More menu)

```
┌─────────────────────────────────────┐
│ ←  Registered Devices               │
├─────────────────────────────────────┤
│                                     │
│  ┌────────────────────────────────┐ │
│  │ ● ACTIVE                       │ │
│  │ Samsung Galaxy A54             │ │
│  │ dev-samsung-a54-001            │ │
│  │ Android 14 · App v1.0.0       │ │
│  │ Registered by: Juan Dela Cruz  │ │
│  │ Last seen: 5 min ago          │ │
│  │ Last sync: 10 min ago         │ │
│  │                   [Revoke ▸]  │ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ ● ACTIVE                       │ │
│  │ Xiaomi Redmi Note 12           │ │
│  │ dev-xiaomi-note12-002          │ │
│  │ Android 13 · App v1.0.0       │ │
│  │ Registered by: Maria Santos    │ │
│  │ Last seen: 2 hours ago        │ │
│  │ Last sync: 2 hours ago        │ │
│  │                   [Revoke ▸]  │ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ ⊘ REVOKED                      │ │
│  │ Samsung Galaxy A32             │ │
│  │ dev-samsung-a32-003            │ │
│  │ Revoked: Device lost by staff  │ │
│  │               [Reactivate ▸]  │ │
│  └────────────────────────────────┘ │
│                                     │
└─────────────────────────────────────┘
```

---

## 10. Outgoing Transaction Wireflow

Full wireflow is in `03-wireframes.md`, section "Wireflow: Outgoing Truck Transaction". Below is the updated version with truck selection and all edge cases.

### 10.1 Updated Step-by-Step Flow

```
Transaction List
    │
    ├── [ + New Outgoing ] (FAB)
    │
    ▼
Step 1: Select Customer & Truck
    │  • Search/select customer (required)
    │  • After customer selected: show their trucks
    │  • Select truck (optional — "Skip, no truck" allowed)
    │  • Validation: customer must be selected
    │
    │ NEXT →
    ▼
Step 2: Add Items
    │  • Select tank type + status + quantity
    │  • Check stock availability in real-time
    │  • Add to running list, edit/remove allowed
    │  • Validation: ≥ 1 item, all quantities > 0, all within available stock
    │
    │ NEXT →
    ▼
Step 3: Notes & Remarks
    │  • Required text field
    │  • Quick templates available
    │  • Validation: not blank
    │
    │ NEXT →
    ▼
Step 4: Review
    │  • Read-only summary of everything
    │  • [Edit] links back to steps 1, 2, 3
    │  • Warning: "After signing, this cannot be edited"
    │  • No validation (display only)
    │
    │ PROCEED TO SIGNATURE →
    │
    │ ** STATUS TRANSITION: DRAFT → PENDING_SIGNATURE **
    │ ** Items and notes are now locked **
    │ ** Stock availability re-validated here **
    │
    ▼
Step 5: Sign Waiver
    │  • Waiver text displayed (dynamic: includes receipt # and count)
    │  • Signer name (pre-filled, editable)
    │  • Signer role (Store Manager / Driver / Customer)
    │  • Signature canvas (draw with finger)
    │  • Checkbox: "I agree to the waiver"
    │  • Validation: all four required — name, signature, role, checkbox
    │
    │ NEXT →
    ▼
Step 6: Confirm & Submit
    │  • Final confirmation with receipt #, customer, truck, item count, signer
    │  • Three options:
    │      ┌─────────────────────────────────────┐
    │      │ [ SUBMIT & FINALIZE ]  ← primary     │
    │      │ [ GO BACK ]           ← secondary    │
    │      │ [ Save as Draft ]     ← tertiary     │
    │      └─────────────────────────────────────┘
    │
    │ SUBMIT & FINALIZE
    ▼
Processing (Room @Transaction) ─────────────────────────
    │                                                    │
    │  1. Validate status == PENDING_SIGNATURE           │
    │  2. Validate signature exists                      │
    │  3. For each item:                                 │
    │     a. decrementStock() — returns 0 if insufficient│
    │     b. insert inventory_movement (STOCK_OUT)       │
    │  4. Set status = FINALIZED, finalized_at = now     │
    │  5. Create receipt_log with frozen snapshots       │
    │  6. Insert audit_log                               │
    │  7. Enqueue to sync_queue                          │
    │                                                    │
    │  ** ANY FAILURE → FULL ROLLBACK **                 │
    ─────────────────────────────────────────────────────
    │
    ├── SUCCESS → Receipt View (locked 🔒)
    │     • Full receipt displayed
    │     • [ Share ] [ New Outgoing ] [ Back to List ]
    │     • Sync status badge: "Pending upload" or "Synced"
    │
    └── FAILURE → Error Dialog
          • Insufficient stock:
            "Cannot finalize: only 15 x 11kg Petron FILLED in stock, but 20 requested.
             Please go back and adjust quantities."
            [ Go Back to Step 2 ]
          • Signature missing:
            "Signature not found. Please sign the waiver."
            [ Go Back to Step 5 ]
          • Unexpected error:
            "Something went wrong. Your data is saved as a draft. Please try again."
            [ Back to Transaction List ]
```

### 10.2 Edge Cases

| Scenario | Behavior |
|---|---|
| User leaves app mid-flow | Transaction saved as DRAFT. Resume from Transaction List. |
| Phone battery dies at step 4 | DRAFT persists in Room. On restart, list shows resumable draft. |
| Internet drops during finalization | Finalization is 100% local (Room). Sync happens later via WorkManager. |
| Two managers create drafts for same customer simultaneously | Both get unique receipt numbers. Both can finalize independently (stock is checked at finalize time). |
| Stock drops between step 2 and step 6 | Re-validated at `submitForSignature()` AND at `finalize()`. If insufficient, error shown with current available count. |
| Manager presses back from Step 5 | Returns to Step 4 (Review). Signature canvas is cleared. Status reverts to DRAFT so items can be edited. |
| Manager selects "Save as Draft" at Step 6 | Transaction stays as DRAFT. All items, notes, customer preserved. Signature is discarded (must re-sign). |
| Duplicate submit (double-tap on FINALIZE) | Button is disabled + loading indicator on first tap. Room @Transaction prevents double execution. |

---

## 11. Locked Receipt Behavior

### 11.1 After Finalization — What Becomes Read-Only

| Field / Entity | Status | Detail |
|---|---|---|
| `outgoing_transactions.status` | FINALIZED | Only changeable to VOIDED via admin reversal |
| `outgoing_transactions.notes` | Frozen | DAO `updateNotes()` has `WHERE status = 'DRAFT'` — no effect on FINALIZED |
| `outgoing_transactions.customer_id` | Frozen | No update query exists for FINALIZED transactions |
| `outgoing_transactions.truck_id` | Frozen | Same |
| `outgoing_transaction_items.*` | Frozen | No update/delete queries work when parent status ≠ DRAFT |
| `receipt_logs.*` | **Permanently immutable** | DAO has no `@Update` or `@Delete` — enforced at code level |
| `signature_records.*` | **Permanently immutable** | DAO has no `@Update` or `@Delete` |
| `inventory_movements` (STOCK_OUT rows) | **Permanently immutable** | DAO has no `@Update` or `@Delete` |

### 11.2 What Actions Remain Allowed After Finalization

| Action | Who | How |
|---|---|---|
| **View receipt** | All roles | Receipt Detail screen — read-only display of frozen snapshot |
| **View signature** | All roles | Signature image rendered from BLOB on receipt detail |
| **Share receipt** | All roles | Generate PNG/PDF from frozen data, share via Android sheet |
| **View audit trail** | OWNER, ADMIN | Audit Log screen filtered by entity_id = transaction ID |
| **Reverse transaction** | OWNER, ADMIN only | Creates reversal: VOIDED status + REVERSAL movements + stock restored |
| **Search receipts** | All roles | Receipt list with search by number or customer name |

### 11.3 How Reversal Works

1. Admin navigates to Transaction Detail for a FINALIZED transaction.
2. Taps "Reverse This Transaction" (button only visible to OWNER/ADMIN).
3. Reversal Confirmation Dialog appears.
4. Admin enters a required reason: "Customer warehouse closed, full load returned."
5. On confirm, `OutgoingTransactionRepository.createReversal()` executes a single Room @Transaction:
   - Status changes: FINALIZED → VOIDED
   - For each original line item: `stockDao.incrementStock()` restores the quantity
   - For each item: new `inventory_movement` with `type = REVERSAL` and `reference_id = original transaction ID`
   - `audit_log` entry with `action = REVERSAL_CREATED`
6. The original `receipt_log` row is **never touched**. It remains in the receipt list.
7. Receipt Detail now shows: "VOIDED — Reversed on Mar 26, 2026. Reason: Customer warehouse closed."

### 11.4 How Adjustment Works (for inventory corrections unrelated to a transaction)

Adjustments are **not** tied to a specific transaction. They are standalone stock corrections:

1. Manager opens Adjust Stock form.
2. Selects tank type, status, increase/decrease, quantity.
3. Enters mandatory reason: "Physical count found 3 extra empties behind rack."
4. On confirm: `InventoryRepository.adjust()` creates a movement with `type = ADJUSTMENT`.
5. Stock is updated. The adjustment is permanent and shows in movement history.
6. Adjustments do NOT modify any existing receipt or transaction.

### 11.5 How History Viewing Works Without Editing

The system provides **four read-only views** that give full visibility without any mutation capability:

| View | Shows | Accessed By |
|---|---|---|
| Receipt List | All finalized receipts with frozen snapshots | All roles |
| Receipt Detail | Full receipt: items, notes, signature, timestamps | All roles |
| Movement History | Chronological log of every stock change with actor and device | STAFF+ |
| Audit Log | Every action taken in the app with before/after context | ADMIN+ |

No view provides an edit or delete button for finalized data. The UI literally does not render mutation controls for records in FINALIZED or VOIDED state.

### 11.6 How Admins Investigate Without Rewriting History

If an admin suspects an error:

1. **Audit Log:** Filter by user, date, or entity. See exactly who did what and when.
2. **Movement History:** Filter by tank type. See every stock-in, stock-out, adjustment, reversal in order.
3. **Receipt Detail:** View the frozen snapshot — this is what was recorded at the time, regardless of current state.
4. **Reconciliation:** Compare `SUM(movements)` against `inventory_stock.quantity`. If they diverge, the movement log is the source of truth.

The admin can then create a **corrective adjustment** or **reversal** — both of which are new records, never overwrites.

---

## 12. UX Recommendations

### 12.1 Store Environment Constraints

| Constraint | Design Response |
|---|---|
| Bright outdoor light at loading dock | High-contrast UI, dark text on light background, avoid thin/light gray text |
| Dirty or wet hands | Large tap targets: minimum 48dp, prefer 56dp for primary actions |
| Rushed operations during truck loading | Minimize taps per action. Quick-add buttons for common quantities (+5, +10, +20) |
| Low/no internet | Prominent offline badge. Never show "loading" for local data. Sync status always visible. |
| Multiple users share a device | PIN lock on return. Easy "Switch User" access. |

### 12.2 Tap Flow Optimization

| Screen | Taps to Complete | Strategy |
|---|---|---|
| Stock In (50 units) | 5 taps | Select type → select status → tap "+50" → tap CONFIRM → done |
| Outgoing Transaction (2 items) | ~15 taps across 6 steps | Stepper keeps context. BACK preserves state. Quick templates for notes. |
| View Receipt | 2 taps | Tap receipt in list → full detail |
| Reverse Transaction | 4 taps | Tap transaction → Reverse button → type reason → Confirm |

### 12.3 Color and Status Conventions

| Status | Color | Icon | Usage |
|---|---|---|---|
| FILLED | Green (#2E7D32) | Solid circle | Stock counts, tank status badge |
| EMPTY | Orange (#E65100) | Empty circle | Stock counts, tank status badge |
| FOR_REFILL | Blue (#1565C0) | Arrow circle | Status badge |
| DAMAGED | Red (#C62828) | Warning triangle | Status badge, alerts |
| FOR_RETURN | Gray (#616161) | Return arrow | Status badge |
| DRAFT | Yellow (#F9A825) | Pencil | Transaction status |
| FINALIZED | Green (#2E7D32) | Lock + check | Transaction/receipt status |
| VOIDED | Red (#C62828) | Strikethrough circle | Transaction status |
| SYNCED | Green (#2E7D32) | Cloud check | Sync badge |
| PENDING | Orange (#E65100) | Cloud upload | Sync badge |
| FAILED | Red (#C62828) | Cloud error | Sync badge |
| OFFLINE | Gray (#9E9E9E) | Cloud off | Connection status |

### 12.4 Warning Dialog Rules

Show a blocking dialog **only** for:
- Finalization (irreversible)
- Reversal (irreversible)
- Logout (clears session)
- Delete draft (data loss)

Use non-blocking snackbars for:
- Successful stock-in, adjustment, status change
- Sync completion
- Item added to transaction

Do **not** show confirmation for:
- Navigation between steps (auto-saves as draft)
- Changing a dropdown selection
- Typing into a text field

### 12.5 Offline State Indicators

```
┌─ Top Bar ─────────────────────────────────────┐
│ ● Online               │ ○ Offline            │
│ (green dot, subtle)    │ (gray dot + banner)  │
│                        │ "Working offline —    │
│                        │  changes will sync    │
│                        │  when connected"      │
└────────────────────────┴──────────────────────┘
```

- The offline banner appears below the top bar on every screen.
- It is gray, not red — offline is a normal operating mode, not an error.
- Sync count badge on Dashboard: "3 pending" with orange dot.
- All write operations work identically online and offline.

### 12.6 Finalized State Indicators

Every screen that shows a FINALIZED record must display:
- 🔒 Lock icon next to the status badge
- Green "FINALIZED" chip
- No edit, delete, or modify controls rendered
- Footer text: "This record is locked and cannot be modified."

For VOIDED records:
- Red "VOIDED" chip with strikethrough styling
- Reversal reason and date shown below the chip
- "Original receipt preserved in history" text

### 12.7 Tablet vs Phone Layout

| Screen | Phone | Tablet (landscape) |
|---|---|---|
| Transaction List | Full-width list | Left: list (40%), Right: detail pane (60%) |
| Inventory Summary | Full-width cards | 2-column grid |
| Receipt Detail | Full-width scroll | Side panel: items left, signature right |
| Outgoing Flow Steps | Full screen per step | Steps 1-3 stacked left, review on right |
| Audit Log | Full-width list | Left: log list, Right: detail pane |

Use `WindowSizeClass` from Jetpack Compose Material 3 to detect and adapt.

---

## 13. MVP Build Order

Detailed build order with acceptance criteria is in `04-mvp-build-order.md`. Below is the condensed developer sequence for Claude-assisted coding.

### Phase 1: Database Layer (code first, test in isolation)

```
1.  Enums.kt                          — all 7 enum classes
2.  UserEntity.kt                     — with server_id pattern
3.  DeviceEntity.kt                   — NEW
4.  TankTypeEntity.kt
5.  CustomerEntity.kt
6.  TruckEntity.kt                    — NEW
7.  InventoryStockEntity.kt
8.  InventoryMovementEntity.kt
9.  OutgoingTransactionEntity.kt      — with truck_id
10. OutgoingTransactionItemEntity.kt
11. SignatureRecordEntity.kt
12. ReceiptLogEntity.kt               — with truck_plate snapshot
13. AuditLogEntity.kt
14. SyncQueueEntity.kt
15. EnumConverters.kt
16. LpgDatabase.kt                    — all entities registered
17. All DAOs (one per entity)
18. Relation data classes              — StockSummaryRow, TransactionWithDetails, etc.
19. Providers.kt                      — UuidProvider, TimeProvider, DeviceInfo
```

### Phase 2: Repositories

```
20. AuthRepository.kt
21. DeviceRepository.kt               — NEW
22. InventoryRepository.kt
23. CustomerRepository.kt
24. TruckRepository.kt                — NEW
25. OutgoingTransactionRepository.kt
26. ReceiptRepository.kt              — read-only
27. AuditRepository.kt                — read-only
28. SyncRepository.kt
```

### Phase 3: DI + Navigation Shell

```
29. Hilt modules (DatabaseModule, RepositoryModule, ProviderModule)
30. Navigation graph with 5 bottom tabs
31. Theme.kt (Material 3, color conventions from §12.3)
32. Main shell with bottom nav
```

### Phase 4: Auth Screens

```
33. LoginScreen + LoginViewModel
34. PinLockScreen + PinLockViewModel
35. Session management (DataStore)
```

### Phase 5: Inventory Screens

```
36. StockSummaryScreen + ViewModel
37. TankTypeDetailScreen + ViewModel
38. StockInScreen + ViewModel
39. AdjustStockScreen + ViewModel
40. ChangeStatusScreen + ViewModel
```

### Phase 6: Customer & Truck Management

```
41. CustomerListScreen + ViewModel
42. AddEditCustomerScreen
43. TruckListScreen + ViewModel
44. AddEditTruckScreen
```

### Phase 7: Outgoing Truck Flow (the critical path)

```
45. TransactionListScreen + ViewModel
46. Step1_SelectCustomerTruckScreen
47. Step2_AddItemsScreen
48. Step3_NotesScreen
49. Step4_ReviewScreen
50. SignatureCaptureComponent          — Canvas composable for drawing
51. Step5_SignWaiverScreen
52. Step6_ConfirmSubmitScreen
53. ReceiptViewScreen (post-submit)
54. TransactionDetailScreen (read-only for finalized)
55. Draft resume logic
```

### Phase 8: Receipts & Audit

```
56. ReceiptListScreen + ViewModel
57. ReceiptDetailScreen (read-only)
58. ReversalConfirmationDialog
59. AuditLogScreen + ViewModel (admin only)
60. Role-based UI gating across all screens
```

### Phase 9: Dashboard

```
61. DashboardScreen + ViewModel
62. Today's summary cards
63. Quick stock overview
64. Recent activity feed
```

### Phase 10: Sync Layer

```
65. SyncWorker (WorkManager)
66. Retrofit API client (interface matching §7)
67. Push sync logic (batch upload with idempotency)
68. Pull sync logic (reference data download)
69. Conflict resolution
70. SyncStatusScreen + ViewModel
71. Dashboard sync badge
```

### Phase 11: Polish

```
72. Device management screen (admin)
73. User management screen (admin)
74. Tank type management screen (admin)
75. Movement history screen
76. Share receipt (PNG/PDF export)
77. Tablet layouts (WindowSizeClass)
78. Error handling hardening
79. Unit tests (repositories)
80. UI tests (outgoing flow)
```

---

## 14. Output Format Notes

This document is structured for direct implementation use:

- **Section 1** (Data Model): Copy SQL DDL directly into migration scripts or use as Room schema reference.
- **Section 3** (Enums): Copy enum definitions into `Enums.kt`.
- **Section 5** (Room Entities): Copy Kotlin data classes into entity files.
- **Section 6** (DAOs): Copy method signatures into DAO interfaces.
- **Section 7** (API Contract): Use as Retrofit interface specification.
- **Section 8** (JSON Payloads): Use as API test fixtures and Postman examples.
- **Section 10** (Wireflow): Use as the acceptance test script for the outgoing flow.
- **Section 11** (Locked Receipts): Use as the test plan for immutability verification.
- **Section 13** (Build Order): Use as the step-by-step coding sequence, item by item.

All examples use real LPG business data:
- Tank types: 11kg Petron, 22kg Petron, 50kg Petron, 11kg Solane
- Customers: Mang Tomas Delivery Services, JR Gas Express, Ate Nena Sari-sari
- Trucks: ABC-1234 (White Isuzu Elf), DEF-5678 (Blue Mitsubishi Canter)
- Users: Juan Dela Cruz (Store Manager), Maria Santos (Staff), Pedro Reyes (Driver)
- Movements: Petron Pandacan depot deliveries, valve leak damage, weekly delivery routes
