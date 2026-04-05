# LPG Inventory App — REST API Endpoints

> Base URL: `https://api.lpginventory.com/v1`
> Auth: Bearer token (JWT) in `Authorization` header for all endpoints except login.
> All timestamps: ISO-8601 UTC.
> All IDs: UUID v4 strings.

---

## 1. Authentication

### POST `/auth/login`

Authenticate user and receive JWT token.

**Request:**
```json
{
  "username": "manager_juan",
  "password": "securepass123"
}
```

**Response (200):**
```json
{
  "token": "eyJhbGciOiJIUzI1NiIs...",
  "expires_at": "2026-03-27T08:00:00Z",
  "user": {
    "id": "u-1a2b3c4d-5678-9012-abcd-ef0123456789",
    "username": "manager_juan",
    "display_name": "Juan Dela Cruz",
    "role": "STORE_MANAGER",
    "is_active": true
  }
}
```

**Error (401):**
```json
{
  "error": "INVALID_CREDENTIALS",
  "message": "Username or password is incorrect"
}
```

---

### POST `/auth/refresh`

Refresh an expiring token.

**Request:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiIs..."
}
```

**Response (200):**
```json
{
  "token": "eyJhbGciOiJIUzI1NiIs...NEW",
  "expires_at": "2026-03-27T10:00:00Z"
}
```

---

### POST `/auth/verify-pin`

Quick re-auth for active session.

**Request:**
```json
{
  "user_id": "u-1a2b3c4d-5678-9012-abcd-ef0123456789",
  "pin": "1234"
}
```

**Response (200):**
```json
{
  "valid": true
}
```

---

## 2. Users (Owner/Admin only)

### GET `/users`

**Response (200):**
```json
{
  "users": [
    {
      "id": "u-1a2b3c4d-5678-9012-abcd-ef0123456789",
      "username": "manager_juan",
      "display_name": "Juan Dela Cruz",
      "role": "STORE_MANAGER",
      "is_active": true,
      "created_at": "2026-01-15T06:30:00Z"
    },
    {
      "id": "u-2b3c4d5e-6789-0123-bcde-f01234567890",
      "username": "staff_maria",
      "display_name": "Maria Santos",
      "role": "STAFF",
      "is_active": true,
      "created_at": "2026-02-01T08:00:00Z"
    },
    {
      "id": "u-3c4d5e6f-7890-1234-cdef-012345678901",
      "username": "driver_pedro",
      "display_name": "Pedro Reyes",
      "role": "DRIVER",
      "is_active": true,
      "created_at": "2026-02-10T09:00:00Z"
    }
  ]
}
```

### POST `/users`

**Request:**
```json
{
  "id": "u-4d5e6f70-8901-2345-def0-123456789012",
  "username": "staff_ana",
  "display_name": "Ana Gonzales",
  "password": "temp_pass_456",
  "role": "STAFF",
  "pin": "5678"
}
```

**Response (201):**
```json
{
  "id": "u-4d5e6f70-8901-2345-def0-123456789012",
  "username": "staff_ana",
  "display_name": "Ana Gonzales",
  "role": "STAFF",
  "is_active": true,
  "created_at": "2026-03-26T10:00:00Z"
}
```

### PUT `/users/{id}`

**Request:**
```json
{
  "display_name": "Ana G. Gonzales",
  "role": "STORE_MANAGER"
}
```

**Response (200):** Updated user object.

### DELETE `/users/{id}`

Soft-deactivates. Response: `204 No Content`.

---

## 3. Tank Types

### GET `/tank-types`

**Response (200):**
```json
{
  "tank_types": [
    {
      "id": "tt-11kg-petron",
      "name": "11kg Petron LPG",
      "weight_kg": 11.0,
      "brand": "Petron Gasul",
      "description": "Standard household tank",
      "is_active": true
    },
    {
      "id": "tt-22kg-petron",
      "name": "22kg Petron LPG",
      "weight_kg": 22.0,
      "brand": "Petron Gasul",
      "description": "Commercial / restaurant use",
      "is_active": true
    },
    {
      "id": "tt-50kg-petron",
      "name": "50kg Petron LPG",
      "weight_kg": 50.0,
      "brand": "Petron Gasul",
      "description": "Industrial tank",
      "is_active": true
    },
    {
      "id": "tt-11kg-solane",
      "name": "11kg Solane LPG",
      "weight_kg": 11.0,
      "brand": "Solane",
      "description": "Standard household tank",
      "is_active": true
    }
  ]
}
```

### POST `/tank-types`

**Request:**
```json
{
  "id": "tt-2.7kg-petron",
  "name": "2.7kg Petron Sakto",
  "weight_kg": 2.7,
  "brand": "Petron Gasul",
  "description": "Budget / small household tank"
}
```

**Response (201):** Created tank type object.

### PUT `/tank-types/{id}`

**Request:**
```json
{
  "description": "Budget household tank - Sakto line"
}
```

**Response (200):** Updated tank type object.

---

## 4. Customers

### GET `/customers`

**Query params:** `?search=` (searches name and plate number)

**Response (200):**
```json
{
  "customers": [
    {
      "id": "c-abc12345-0001-4000-a000-000000000001",
      "name": "Mang Tomas Delivery Services",
      "contact_number": "09171234567",
      "address": "123 Rizal St., Brgy. San Jose, Quezon City",
      "plate_number": "ABC-1234",
      "is_active": true,
      "created_at": "2026-01-20T07:00:00Z"
    },
    {
      "id": "c-abc12345-0001-4000-a000-000000000002",
      "name": "JR Gas Express",
      "contact_number": "09189876543",
      "address": "456 Mabini Ave., Caloocan City",
      "plate_number": "XYZ-5678",
      "is_active": true,
      "created_at": "2026-02-05T08:00:00Z"
    }
  ]
}
```

### POST `/customers`

**Request:**
```json
{
  "id": "c-abc12345-0001-4000-a000-000000000003",
  "name": "Ate Nena Sari-sari & LPG",
  "contact_number": "09201112233",
  "address": "789 Bonifacio Rd., Marikina City",
  "plate_number": null
}
```

**Response (201):** Created customer object.

### PUT `/customers/{id}`

**Request:**
```json
{
  "contact_number": "09201112244",
  "plate_number": "DEF-9012"
}
```

**Response (200):** Updated customer object.

---

## 5. Inventory Stock (read-only from server's perspective)

### GET `/inventory/stock`

Current snapshot. The server computes this from synced movements.

**Response (200):**
```json
{
  "stock": [
    {
      "tank_type_id": "tt-11kg-petron",
      "tank_type_name": "11kg Petron LPG",
      "weight_kg": 11.0,
      "brand": "Petron Gasul",
      "buckets": [
        { "tank_status": "FILLED", "quantity": 120 },
        { "tank_status": "EMPTY", "quantity": 45 },
        { "tank_status": "FOR_REFILL", "quantity": 30 },
        { "tank_status": "DAMAGED", "quantity": 3 }
      ]
    },
    {
      "tank_type_id": "tt-22kg-petron",
      "tank_type_name": "22kg Petron LPG",
      "weight_kg": 22.0,
      "brand": "Petron Gasul",
      "buckets": [
        { "tank_status": "FILLED", "quantity": 60 },
        { "tank_status": "EMPTY", "quantity": 20 },
        { "tank_status": "FOR_REFILL", "quantity": 15 }
      ]
    },
    {
      "tank_type_id": "tt-50kg-petron",
      "tank_type_name": "50kg Petron LPG",
      "weight_kg": 50.0,
      "brand": "Petron Gasul",
      "buckets": [
        { "tank_status": "FILLED", "quantity": 18 },
        { "tank_status": "EMPTY", "quantity": 7 }
      ]
    }
  ]
}
```

### GET `/inventory/stock/{tankTypeId}`

Single tank type breakdown.

**Response (200):**
```json
{
  "tank_type_id": "tt-11kg-petron",
  "tank_type_name": "11kg Petron LPG",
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

---

## 6. Inventory Movements

### GET `/inventory/movements`

**Query params:**
- `?tank_type_id=` — filter by tank type
- `?movement_type=` — filter by STOCK_IN, STOCK_OUT, ADJUSTMENT, etc.
- `?from=` / `?to=` — date range (ISO-8601)
- `?limit=` / `?offset=` — pagination (default limit 50)

**Response (200):**
```json
{
  "movements": [
    {
      "id": "m-aaa11111-1111-4000-a000-000000000001",
      "tank_type_id": "tt-11kg-petron",
      "movement_type": "STOCK_IN",
      "tank_status_from": null,
      "tank_status_to": "FILLED",
      "quantity": 50,
      "reference_type": "MANUAL",
      "reference_id": null,
      "notes": "Delivery from Petron Pandacan depot, DR# 2026-0412",
      "performed_by": "u-1a2b3c4d-5678-9012-abcd-ef0123456789",
      "performed_by_name": "Juan Dela Cruz",
      "device_id": "device-samsung-a54-001",
      "created_at": "2026-03-26T06:30:00Z"
    },
    {
      "id": "m-aaa11111-1111-4000-a000-000000000002",
      "tank_type_id": "tt-11kg-petron",
      "movement_type": "STOCK_OUT",
      "tank_status_from": null,
      "tank_status_to": "FILLED",
      "quantity": 20,
      "reference_type": "OUTGOING_TRANSACTION",
      "reference_id": "txn-bbb22222-2222-4000-b000-000000000001",
      "notes": "Loaded to Mang Tomas truck",
      "performed_by": "u-1a2b3c4d-5678-9012-abcd-ef0123456789",
      "performed_by_name": "Juan Dela Cruz",
      "device_id": "device-samsung-a54-001",
      "created_at": "2026-03-26T08:15:00Z"
    },
    {
      "id": "m-aaa11111-1111-4000-a000-000000000003",
      "tank_type_id": "tt-22kg-petron",
      "movement_type": "DAMAGE_OUT",
      "tank_status_from": "FILLED",
      "tank_status_to": "DAMAGED",
      "quantity": 1,
      "reference_type": "MANUAL",
      "reference_id": null,
      "notes": "Valve leak found during inspection",
      "performed_by": "u-2b3c4d5e-6789-0123-bcde-f01234567890",
      "performed_by_name": "Maria Santos",
      "device_id": "device-xiaomi-note12-002",
      "created_at": "2026-03-26T09:00:00Z"
    }
  ],
  "total": 3,
  "limit": 50,
  "offset": 0
}
```

---

## 7. Outgoing Transactions

### POST `/outgoing-transactions`

Create a new draft (from offline sync).

**Request:**
```json
{
  "id": "txn-bbb22222-2222-4000-b000-000000000001",
  "receipt_number": "OUT-20260326-0001",
  "customer_id": "c-abc12345-0001-4000-a000-000000000001",
  "status": "FINALIZED",
  "notes": "Regular weekly delivery for Mang Tomas. 20x 11kg filled + 10x 22kg filled. Driver confirmed count at loading dock.",
  "total_items": 30,
  "created_by": "u-1a2b3c4d-5678-9012-abcd-ef0123456789",
  "finalized_at": "2026-03-26T08:20:00Z",
  "device_id": "device-samsung-a54-001",
  "created_at": "2026-03-26T08:00:00Z",
  "updated_at": "2026-03-26T08:20:00Z",
  "items": [
    {
      "id": "ti-ccc33333-3333-4000-c000-000000000001",
      "tank_type_id": "tt-11kg-petron",
      "tank_status": "FILLED",
      "quantity": 20,
      "notes": "Standard household stock"
    },
    {
      "id": "ti-ccc33333-3333-4000-c000-000000000002",
      "tank_type_id": "tt-22kg-petron",
      "tank_status": "FILLED",
      "quantity": 10,
      "notes": "For restaurant clients"
    }
  ],
  "signature": {
    "id": "sig-ddd44444-4444-4000-d000-000000000001",
    "signer_name": "Juan Dela Cruz",
    "signer_role": "STORE_MANAGER",
    "signature_data": "<base64-encoded-png>",
    "waiver_text": "I certify that the items listed above have been physically counted and loaded onto the truck. I accept responsibility for the accuracy of this record.",
    "signed_at": "2026-03-26T08:18:00Z",
    "device_id": "device-samsung-a54-001"
  }
}
```

**Response (201):**
```json
{
  "id": "txn-bbb22222-2222-4000-b000-000000000001",
  "receipt_number": "OUT-20260326-0001",
  "status": "FINALIZED",
  "synced_at": "2026-03-26T08:45:00Z"
}
```

**Error (409 — duplicate):**
```json
{
  "error": "DUPLICATE_TRANSACTION",
  "message": "Transaction txn-bbb22222-2222-4000-b000-000000000001 already exists",
  "existing_id": "txn-bbb22222-2222-4000-b000-000000000001"
}
```

### GET `/outgoing-transactions`

**Query params:**
- `?status=FINALIZED` / `DRAFT` / `VOIDED`
- `?customer_id=`
- `?from=` / `?to=`
- `?limit=` / `?offset=`

**Response (200):**
```json
{
  "transactions": [
    {
      "id": "txn-bbb22222-2222-4000-b000-000000000001",
      "receipt_number": "OUT-20260326-0001",
      "customer_id": "c-abc12345-0001-4000-a000-000000000001",
      "customer_name": "Mang Tomas Delivery Services",
      "status": "FINALIZED",
      "notes": "Regular weekly delivery for Mang Tomas. 20x 11kg filled + 10x 22kg filled.",
      "total_items": 30,
      "created_by_name": "Juan Dela Cruz",
      "finalized_at": "2026-03-26T08:20:00Z",
      "created_at": "2026-03-26T08:00:00Z"
    }
  ],
  "total": 1,
  "limit": 50,
  "offset": 0
}
```

### GET `/outgoing-transactions/{id}`

Full detail with items and signature metadata.

**Response (200):**
```json
{
  "id": "txn-bbb22222-2222-4000-b000-000000000001",
  "receipt_number": "OUT-20260326-0001",
  "customer": {
    "id": "c-abc12345-0001-4000-a000-000000000001",
    "name": "Mang Tomas Delivery Services",
    "plate_number": "ABC-1234"
  },
  "status": "FINALIZED",
  "notes": "Regular weekly delivery for Mang Tomas. 20x 11kg filled + 10x 22kg filled. Driver confirmed count at loading dock.",
  "total_items": 30,
  "items": [
    {
      "id": "ti-ccc33333-3333-4000-c000-000000000001",
      "tank_type_id": "tt-11kg-petron",
      "tank_type_name": "11kg Petron LPG",
      "tank_status": "FILLED",
      "quantity": 20,
      "notes": "Standard household stock"
    },
    {
      "id": "ti-ccc33333-3333-4000-c000-000000000002",
      "tank_type_id": "tt-22kg-petron",
      "tank_type_name": "22kg Petron LPG",
      "tank_status": "FILLED",
      "quantity": 10,
      "notes": "For restaurant clients"
    }
  ],
  "signature": {
    "id": "sig-ddd44444-4444-4000-d000-000000000001",
    "signer_name": "Juan Dela Cruz",
    "signer_role": "STORE_MANAGER",
    "signed_at": "2026-03-26T08:18:00Z",
    "has_image": true
  },
  "created_by": "u-1a2b3c4d-5678-9012-abcd-ef0123456789",
  "created_by_name": "Juan Dela Cruz",
  "finalized_at": "2026-03-26T08:20:00Z",
  "created_at": "2026-03-26T08:00:00Z"
}
```

---

## 8. Reversals

### POST `/outgoing-transactions/{id}/reverse`

**Request:**
```json
{
  "reason": "Driver returned all tanks — customer warehouse was closed. Full load returned to store.",
  "reversed_by": "u-1a2b3c4d-5678-9012-abcd-ef0123456789",
  "reversed_at": "2026-03-26T14:30:00Z",
  "device_id": "device-samsung-a54-001"
}
```

**Response (200):**
```json
{
  "transaction_id": "txn-bbb22222-2222-4000-b000-000000000001",
  "new_status": "VOIDED",
  "reversal_movements": [
    {
      "id": "m-eee55555-5555-4000-e000-000000000001",
      "tank_type_id": "tt-11kg-petron",
      "movement_type": "REVERSAL",
      "quantity": 20,
      "tank_status_to": "FILLED"
    },
    {
      "id": "m-eee55555-5555-4000-e000-000000000002",
      "tank_type_id": "tt-22kg-petron",
      "movement_type": "REVERSAL",
      "quantity": 10,
      "tank_status_to": "FILLED"
    }
  ],
  "message": "Transaction voided. 30 tanks restored to inventory."
}
```

**Error (400):**
```json
{
  "error": "INVALID_STATE",
  "message": "Transaction is DRAFT, only FINALIZED transactions can be reversed"
}
```

---

## 9. Receipt Logs (read-only)

### GET `/receipts`

**Query params:**
- `?search=` — receipt number or customer name
- `?from=` / `?to=`
- `?limit=` / `?offset=`

**Response (200):**
```json
{
  "receipts": [
    {
      "id": "r-fff66666-6666-4000-f000-000000000001",
      "receipt_number": "OUT-20260326-0001",
      "transaction_id": "txn-bbb22222-2222-4000-b000-000000000001",
      "customer_name": "Mang Tomas Delivery Services",
      "total_items": 30,
      "notes": "Regular weekly delivery for Mang Tomas.",
      "created_by_name": "Juan Dela Cruz",
      "finalized_at": "2026-03-26T08:20:00Z"
    }
  ],
  "total": 1,
  "limit": 50,
  "offset": 0
}
```

### GET `/receipts/{id}`

**Response (200):**
```json
{
  "id": "r-fff66666-6666-4000-f000-000000000001",
  "receipt_number": "OUT-20260326-0001",
  "transaction_id": "txn-bbb22222-2222-4000-b000-000000000001",
  "customer_name": "Mang Tomas Delivery Services",
  "items_snapshot": [
    {
      "tank_type_id": "tt-11kg-petron",
      "tank_type_name": "11kg Petron LPG",
      "tank_status": "FILLED",
      "quantity": 20,
      "notes": "Standard household stock"
    },
    {
      "tank_type_id": "tt-22kg-petron",
      "tank_type_name": "22kg Petron LPG",
      "tank_status": "FILLED",
      "quantity": 10,
      "notes": "For restaurant clients"
    }
  ],
  "total_items": 30,
  "notes": "Regular weekly delivery for Mang Tomas. 20x 11kg filled + 10x 22kg filled. Driver confirmed count at loading dock.",
  "signature_id": "sig-ddd44444-4444-4000-d000-000000000001",
  "created_by_name": "Juan Dela Cruz",
  "device_id": "device-samsung-a54-001",
  "finalized_at": "2026-03-26T08:20:00Z"
}
```

### GET `/receipts/{id}/signature-image`

Returns the raw PNG image of the signature.

**Response (200):** `Content-Type: image/png` — binary PNG data.

---

## 10. Signatures

### GET `/signatures/{id}`

**Response (200):**
```json
{
  "id": "sig-ddd44444-4444-4000-d000-000000000001",
  "transaction_id": "txn-bbb22222-2222-4000-b000-000000000001",
  "signer_name": "Juan Dela Cruz",
  "signer_role": "STORE_MANAGER",
  "waiver_text": "I certify that the items listed above have been physically counted and loaded onto the truck. I accept responsibility for the accuracy of this record.",
  "signed_at": "2026-03-26T08:18:00Z",
  "device_id": "device-samsung-a54-001",
  "has_image": true
}
```

---

## 11. Sync

### POST `/sync/push`

Batch upload of offline-created records. The mobile app sends all pending queue entries in one call.

**Request:**
```json
{
  "device_id": "device-samsung-a54-001",
  "batch": [
    {
      "entity_type": "INVENTORY_MOVEMENT",
      "entity_id": "m-aaa11111-1111-4000-a000-000000000001",
      "operation": "INSERT",
      "payload": {
        "id": "m-aaa11111-1111-4000-a000-000000000001",
        "tank_type_id": "tt-11kg-petron",
        "movement_type": "STOCK_IN",
        "tank_status_to": "FILLED",
        "quantity": 50,
        "notes": "Delivery from Petron Pandacan depot, DR# 2026-0412",
        "performed_by": "u-1a2b3c4d-5678-9012-abcd-ef0123456789",
        "device_id": "device-samsung-a54-001",
        "created_at": "2026-03-26T06:30:00Z"
      }
    },
    {
      "entity_type": "OUTGOING_TRANSACTION",
      "entity_id": "txn-bbb22222-2222-4000-b000-000000000001",
      "operation": "INSERT",
      "payload": {
        "id": "txn-bbb22222-2222-4000-b000-000000000001",
        "receipt_number": "OUT-20260326-0001",
        "customer_id": "c-abc12345-0001-4000-a000-000000000001",
        "status": "FINALIZED",
        "notes": "Regular weekly delivery",
        "total_items": 30,
        "created_by": "u-1a2b3c4d-5678-9012-abcd-ef0123456789",
        "finalized_at": "2026-03-26T08:20:00Z",
        "device_id": "device-samsung-a54-001",
        "created_at": "2026-03-26T08:00:00Z",
        "items": [
          {
            "id": "ti-ccc33333-3333-4000-c000-000000000001",
            "tank_type_id": "tt-11kg-petron",
            "tank_status": "FILLED",
            "quantity": 20
          },
          {
            "id": "ti-ccc33333-3333-4000-c000-000000000002",
            "tank_type_id": "tt-22kg-petron",
            "tank_status": "FILLED",
            "quantity": 10
          }
        ],
        "signature": {
          "id": "sig-ddd44444-4444-4000-d000-000000000001",
          "signer_name": "Juan Dela Cruz",
          "signer_role": "STORE_MANAGER",
          "signature_data": "<base64-encoded-png>",
          "waiver_text": "I certify that the items listed above have been physically counted and loaded onto the truck.",
          "signed_at": "2026-03-26T08:18:00Z"
        }
      }
    }
  ]
}
```

**Response (200):**
```json
{
  "results": [
    {
      "entity_id": "m-aaa11111-1111-4000-a000-000000000001",
      "status": "ACCEPTED",
      "server_id": "m-aaa11111-1111-4000-a000-000000000001"
    },
    {
      "entity_id": "txn-bbb22222-2222-4000-b000-000000000001",
      "status": "ACCEPTED",
      "server_id": "txn-bbb22222-2222-4000-b000-000000000001"
    }
  ],
  "accepted": 2,
  "rejected": 0,
  "synced_at": "2026-03-26T08:45:00Z"
}
```

**Response with conflicts (200):**
```json
{
  "results": [
    {
      "entity_id": "m-aaa11111-1111-4000-a000-000000000001",
      "status": "DUPLICATE",
      "message": "Already synced"
    },
    {
      "entity_id": "txn-bbb22222-2222-4000-b000-000000000001",
      "status": "ACCEPTED",
      "server_id": "txn-bbb22222-2222-4000-b000-000000000001"
    }
  ],
  "accepted": 1,
  "rejected": 0,
  "duplicates": 1,
  "synced_at": "2026-03-26T08:45:00Z"
}
```

### POST `/sync/pull`

Pull server-side changes since last sync (for reference data: users, tank types, customers).

**Request:**
```json
{
  "device_id": "device-samsung-a54-001",
  "last_sync_at": "2026-03-25T18:00:00Z",
  "entity_types": ["USER", "TANK_TYPE", "CUSTOMER"]
}
```

**Response (200):**
```json
{
  "changes": {
    "users": [
      {
        "id": "u-4d5e6f70-8901-2345-def0-123456789012",
        "username": "staff_ana",
        "display_name": "Ana Gonzales",
        "role": "STAFF",
        "is_active": true,
        "updated_at": "2026-03-26T10:00:00Z"
      }
    ],
    "tank_types": [],
    "customers": [
      {
        "id": "c-abc12345-0001-4000-a000-000000000002",
        "name": "JR Gas Express",
        "contact_number": "09189876543",
        "plate_number": "XYZ-5678",
        "is_active": true,
        "updated_at": "2026-03-26T06:00:00Z"
      }
    ]
  },
  "server_time": "2026-03-26T10:30:00Z"
}
```

---

## 12. Audit Logs (Owner/Admin only)

### GET `/audit-logs`

**Query params:**
- `?user_id=`
- `?entity_type=` — OUTGOING_TRANSACTION, INVENTORY_MOVEMENT, USER, etc.
- `?entity_id=`
- `?action=` — LOGIN, STOCK_IN, TRANSACTION_FINALIZED, REVERSAL_CREATED, etc.
- `?from=` / `?to=`
- `?limit=` / `?offset=`

**Response (200):**
```json
{
  "audit_logs": [
    {
      "id": "a-ggg77777-7777-4000-a000-000000000001",
      "user_id": "u-1a2b3c4d-5678-9012-abcd-ef0123456789",
      "user_name": "Juan Dela Cruz",
      "action": "TRANSACTION_FINALIZED",
      "entity_type": "OUTGOING_TRANSACTION",
      "entity_id": "txn-bbb22222-2222-4000-b000-000000000001",
      "details": {
        "receiptNumber": "OUT-20260326-0001",
        "totalItems": 30
      },
      "device_id": "device-samsung-a54-001",
      "created_at": "2026-03-26T08:20:00Z"
    },
    {
      "id": "a-ggg77777-7777-4000-a000-000000000002",
      "user_id": "u-1a2b3c4d-5678-9012-abcd-ef0123456789",
      "user_name": "Juan Dela Cruz",
      "action": "LOGIN",
      "entity_type": "USER",
      "entity_id": "u-1a2b3c4d-5678-9012-abcd-ef0123456789",
      "details": null,
      "device_id": "device-samsung-a54-001",
      "created_at": "2026-03-26T06:00:00Z"
    }
  ],
  "total": 2,
  "limit": 50,
  "offset": 0
}
```

---

## Endpoint Summary Table

| # | Method | Path | Auth | Description |
|---|---|---|---|---|
| 1 | POST | `/auth/login` | None | Authenticate, get JWT |
| 2 | POST | `/auth/refresh` | Bearer | Refresh expiring token |
| 3 | POST | `/auth/verify-pin` | Bearer | Quick PIN re-auth |
| 4 | GET | `/users` | Admin+ | List all users |
| 5 | POST | `/users` | Admin+ | Create user |
| 6 | PUT | `/users/{id}` | Admin+ | Update user |
| 7 | DELETE | `/users/{id}` | Admin+ | Deactivate user |
| 8 | GET | `/tank-types` | Any | List tank types |
| 9 | POST | `/tank-types` | Admin+ | Create tank type |
| 10 | PUT | `/tank-types/{id}` | Admin+ | Update tank type |
| 11 | GET | `/customers` | Staff+ | List/search customers |
| 12 | POST | `/customers` | Manager+ | Create customer |
| 13 | PUT | `/customers/{id}` | Manager+ | Update customer |
| 14 | GET | `/inventory/stock` | Staff+ | Current stock snapshot |
| 15 | GET | `/inventory/stock/{id}` | Staff+ | Single tank type stock |
| 16 | GET | `/inventory/movements` | Staff+ | Movement history |
| 17 | POST | `/outgoing-transactions` | Manager+ | Sync finalized transaction |
| 18 | GET | `/outgoing-transactions` | Staff+ | List transactions |
| 19 | GET | `/outgoing-transactions/{id}` | Staff+ | Transaction detail |
| 20 | POST | `/outgoing-transactions/{id}/reverse` | Admin+ | Reverse/void transaction |
| 21 | GET | `/receipts` | Staff+ | List receipt logs |
| 22 | GET | `/receipts/{id}` | Staff+ | Receipt detail |
| 23 | GET | `/receipts/{id}/signature-image` | Staff+ | Signature PNG |
| 24 | GET | `/signatures/{id}` | Staff+ | Signature metadata |
| 25 | POST | `/sync/push` | Any | Batch upload offline data |
| 26 | POST | `/sync/pull` | Any | Pull reference data changes |
| 27 | GET | `/audit-logs` | Admin+ | Query audit trail |

**Auth level key:** Admin+ = OWNER or ADMIN, Manager+ = OWNER/ADMIN/STORE_MANAGER, Staff+ = all except DRIVER, Any = all authenticated users.
