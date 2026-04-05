# LPG Inventory App — MVP Build Order & Acceptance Criteria

> Each phase is a shippable increment. Phase 1 alone produces a usable local inventory app.
> Estimated scope is for a solo developer or small team using Claude for code generation.

---

## Phase Overview

```
Phase 1: Foundation + Auth + Inventory Core
   ↓
Phase 2: Outgoing Truck Workflow + Signature
   ↓
Phase 3: Immutable Receipts + Audit Trail
   ↓
Phase 4: Sync Engine + Backend Integration
   ↓
Phase 5: Polish + Admin Features + Hardening
```

---

## Phase 1: Foundation + Auth + Inventory Core

Everything needed to track tanks locally on a single device.

### Build Order

| Step | Module | Depends On | Output |
|---|---|---|---|
| 1.1 | Android project scaffold | — | Kotlin/Compose project with Hilt, Room, Navigation, Material 3 |
| 1.2 | Enums + Entity classes | 1.1 | All 11 Room entities compile |
| 1.3 | Room Database + DAOs | 1.2 | `LpgDatabase` with all DAOs, type converters, schema export |
| 1.4 | Providers (UUID, Time, DeviceInfo) | 1.1 | Testable abstractions for all repositories |
| 1.5 | AuthRepository + seed data | 1.3, 1.4 | Login/logout, PIN verify, pre-seeded test user |
| 1.6 | Login screen | 1.5 | Username/password login, offline indicator, session persistence |
| 1.7 | PIN lock screen | 1.5, 1.6 | Quick re-auth after app background, switch user |
| 1.8 | Main shell + bottom navigation | 1.6 | 5-tab scaffold: Dashboard, Inventory, Outgoing, Receipts, More |
| 1.9 | TankTypeDao + seed data | 1.3 | Pre-seeded: 11kg Petron, 22kg Petron, 50kg Petron, 11kg Solane |
| 1.10 | InventoryRepository | 1.3, 1.4 | stockIn(), adjust(), changeStatus() with @Transaction |
| 1.11 | Stock Summary screen | 1.10 | List all tank types with status bucket counts, filter tabs |
| 1.12 | Tank Type Detail screen | 1.10, 1.11 | Status breakdown bars, recent movements list |
| 1.13 | Stock In form | 1.10 | Tank type picker, status picker, quantity, notes, preview, confirm |
| 1.14 | Adjust Stock form | 1.10 | Increase/decrease toggle, mandatory reason, preview |
| 1.15 | Change Status form | 1.10 | From/to status, quantity, before/after preview |
| 1.16 | Dashboard (basic) | 1.10, 1.5 | Today's totals, quick stock overview, recent activity |
| 1.17 | More menu (basic) | 1.6 | Profile display, logout, app version |

### Acceptance Criteria — Phase 1

#### AC-1.1: Project Scaffold
- [ ] Project compiles with zero errors on Android API 26+ (Android 8.0)
- [ ] Hilt dependency injection is configured and a test `@HiltAndroidApp` launches
- [ ] Room database is created on first launch with all 11 tables
- [ ] Navigation component routes between 5 bottom tabs without crash
- [ ] Material 3 theme is applied with consistent colors and typography

#### AC-1.2: Login
- [ ] User can enter username and password and tap LOG IN
- [ ] Correct credentials → navigates to Dashboard
- [ ] Wrong credentials → shows inline error "Invalid username or password"
- [ ] Empty fields → LOG IN button stays disabled
- [ ] If device has no internet, banner shows "Offline mode — using cached credentials"
- [ ] After successful login, session persists across app restarts (DataStore)
- [ ] LOGIN action is recorded in audit_logs with user_id, device_id, timestamp

#### AC-1.3: PIN Lock
- [ ] After 5 minutes of inactivity, app shows PIN screen on return
- [ ] Correct 4-digit PIN → returns to previous screen
- [ ] Wrong PIN → shows "Incorrect PIN" and clears input
- [ ] 5 failed attempts → forces full password login
- [ ] "Use password instead" link navigates to login screen
- [ ] "Switch user" link clears session and navigates to login screen

#### AC-1.4: Stock Summary
- [ ] Shows all active tank types sorted by weight ascending
- [ ] Each card shows: tank name, FILLED/EMPTY/FOR_REFILL counts, DAMAGED count, total
- [ ] Status filter tabs (All, Filled, Empty, Damaged) filter the visible counts
- [ ] Data updates in real-time when stock changes (Room Flow)
- [ ] Tapping a tank type card navigates to Tank Type Detail
- [ ] FAB button "+ Stock In" navigates to Stock In form
- [ ] Empty state: "No tank types configured" if no tank types exist

#### AC-1.5: Tank Type Detail
- [ ] Shows tank name, brand, weight, total count
- [ ] Horizontal bars show relative quantity per status
- [ ] Three action buttons: Stock In, Adjust, Change Status
- [ ] Recent movements list shows last 20 movements for this tank type
- [ ] Each movement row shows: timestamp, type, quantity, status, user, notes
- [ ] "View all movements" link navigates to filtered movement history

#### AC-1.6: Stock In
- [ ] Tank type dropdown shows all active types with current stock count
- [ ] Status dropdown defaults to FILLED
- [ ] "Current stock: N" label updates when type/status selection changes
- [ ] Quantity field accepts only positive integers
- [ ] Quick-add buttons (+5, +10, +20, +50) increment the quantity field
- [ ] Preview shows: "120 current + 50 incoming = 170"
- [ ] Notes field is optional, accepts up to 500 characters
- [ ] CONFIRM button is disabled if tank type or quantity is missing
- [ ] On confirm: inventory_stock incremented, inventory_movement inserted, audit_log written — all in single Room transaction
- [ ] Success → snackbar "50 x 11kg Petron (FILLED) received" and navigates back
- [ ] If Room transaction fails → error dialog, no partial state change

#### AC-1.7: Adjust Stock
- [ ] Increase/Decrease radio toggle controls the direction
- [ ] Reason field is **required** — CONFIRM disabled if blank
- [ ] Decrease cannot exceed current stock — if attempted: error "Insufficient stock: 20 available"
- [ ] Preview shows calculation with correct sign: "20 current - 3 = 17" or "20 current + 3 = 23"
- [ ] On confirm: movement recorded with ADJUSTMENT type, stock updated, audit logged
- [ ] Success → snackbar and navigates back

#### AC-1.8: Change Status
- [ ] From Status dropdown only shows statuses that have quantity > 0
- [ ] To Status dropdown excludes the selected From Status
- [ ] Quantity cannot exceed the From Status available count
- [ ] Preview shows both buckets: "EMPTY: 45 → 25" and "FOR_REFILL: 30 → 50"
- [ ] On confirm: source decremented, destination incremented, movement recorded
- [ ] If source stock insufficient (race condition) → transaction rolls back, error shown

#### AC-1.9: Dashboard
- [ ] Shows today's stock-in total and stock-out total
- [ ] Shows count of finalized outgoing receipts today
- [ ] Shows count of open drafts for current user
- [ ] Quick stock overview lists top tank types with FILLED and EMPTY counts
- [ ] Recent activity shows last 10 movements/transactions
- [ ] All data is live-updating via Flow
- [ ] Tapping a recent activity item navigates to its detail

#### AC-1.10: More Menu + Logout
- [ ] Shows current user name and role
- [ ] Logout clears session, records LOGOUT in audit, navigates to login
- [ ] Menu items are role-gated: User Management visible only for OWNER/ADMIN
- [ ] App version and device ID displayed at bottom

---

## Phase 2: Outgoing Truck Workflow + Signature

The core business-critical flow: checking out tanks to a truck.

### Build Order

| Step | Module | Depends On | Output |
|---|---|---|---|
| 2.1 | CustomerDao + CustomerEntity | 1.3 | CRUD for customers, search by name/plate |
| 2.2 | Customer management screen | 2.1 | List, search, add, edit customers |
| 2.3 | OutgoingTransactionRepository | 1.10, 2.1 | createDraft, addItem, removeItem, updateNotes, submitForSignature |
| 2.4 | Transaction List screen | 2.3 | All/Draft/Finalized/Voided tabs, grouped by date |
| 2.5 | Step 1: Select Customer | 2.1, 2.3 | Search, select, add new inline |
| 2.6 | Step 2: Add Items | 2.3, 1.10 | Add/edit/remove line items, stock availability check |
| 2.7 | Step 3: Notes | 2.3 | Required notes field, quick templates |
| 2.8 | Step 4: Review | 2.3 | Read-only summary with edit links back to steps 1–3 |
| 2.9 | Signature capture component | — | Canvas drawing, clear, PNG export as ByteArray |
| 2.10 | Step 5: Sign Waiver | 2.9, 2.3 | Waiver text, signer name, role, signature canvas, checkbox |
| 2.11 | Step 6: Confirm Submit | 2.3, 2.10 | Final gate, submit button, save-as-draft option |
| 2.12 | Finalize logic | 2.3, 1.10 | Atomic: decrement stock, record movements, lock transaction |
| 2.13 | Receipt View (post-submit) | 2.12 | Success state, full receipt display, share option |
| 2.14 | Resume draft flow | 2.3, 2.4 | Tapping a DRAFT in list resumes at correct step |

### Acceptance Criteria — Phase 2

#### AC-2.1: Customer Management
- [ ] Customer list shows all active customers sorted by name
- [ ] Search filters by name or plate number, results update as user types
- [ ] Add Customer form requires name, all other fields optional
- [ ] Duplicate name shows warning but does not block save
- [ ] Edit customer updates in real-time on list

#### AC-2.2: Transaction List
- [ ] Shows all outgoing transactions grouped by date, newest first
- [ ] Status tabs filter correctly: All, Drafts, Finalized, Voided
- [ ] Each card shows: status badge, receipt number, customer name, plate, item count, timestamp
- [ ] DRAFT cards show "Continue" action → resumes the checkout flow
- [ ] FINALIZED cards show "View" action → opens read-only detail
- [ ] VOIDED cards show the void reason
- [ ] FAB "+ New Outgoing" starts a new checkout flow

#### AC-2.3: Step 1 — Select Customer
- [ ] Shows recent customers first, then alphabetical list
- [ ] Search bar filters the list in real-time
- [ ] Selecting a customer highlights it with a radio indicator
- [ ] "+ Add New Customer" opens inline add form without leaving the flow
- [ ] NEXT button is disabled until a customer is selected
- [ ] Progress bar shows step 1 of 6

#### AC-2.4: Step 2 — Add Items
- [ ] Tank type dropdown shows all active types
- [ ] Status dropdown defaults to FILLED
- [ ] "Available: N" label shows current stock for selected type + status
- [ ] Quantity field validates: positive integer, does not exceed available stock
- [ ] Quick-add buttons (+5, +10, +20) increment quantity
- [ ] "+ Add to List" adds item to the running list above the form
- [ ] Added items show tank type, status, quantity, edit/remove buttons
- [ ] Edit reopens item in the form fields, Remove deletes with confirmation
- [ ] Duplicate tank type + status combination is blocked: "Already added — edit existing item"
- [ ] Running total shown: "Total: 30 tanks"
- [ ] NEXT disabled if item list is empty
- [ ] BACK preserves all added items

#### AC-2.5: Step 3 — Notes
- [ ] Notes textarea is required — NEXT disabled if blank
- [ ] Character counter shows "120/500"
- [ ] Quick template buttons insert predefined text: "Regular delivery", "Emergency order", "Partial load"
- [ ] Selecting a template replaces notes if empty, appends if not
- [ ] BACK preserves typed notes

#### AC-2.6: Step 4 — Review
- [ ] Shows receipt number (auto-generated), date, customer with plate
- [ ] Item table shows all line items with quantities and per-item notes
- [ ] Total row at bottom
- [ ] Notes section shows full notes text
- [ ] "Prepared By" shows current user name, role, device
- [ ] [Edit] links next to Customer, Items, Notes go back to the respective step
- [ ] Warning banner: "After signing, this record cannot be edited or deleted"
- [ ] "PROCEED TO SIGNATURE" button advances to step 5

#### AC-2.7: Step 5 — Sign Waiver
- [ ] Waiver text is displayed prominently and includes the receipt number and item count
- [ ] Signer Name field is pre-filled with current user's display name, editable
- [ ] Signing As radio buttons: Store Manager, Driver, Customer
- [ ] Signature canvas accepts finger/stylus drawing
- [ ] Drawing appears as dark ink on light background
- [ ] "Clear Signature" resets the canvas
- [ ] Checkbox "I agree to the waiver above" must be checked
- [ ] NEXT disabled until: signature is drawn (not blank canvas), signer name is filled, checkbox is checked
- [ ] Signature is saved as PNG ByteArray

#### AC-2.8: Step 6 — Confirm Submit
- [ ] Warning text clearly states: "This action CANNOT be undone"
- [ ] Shows receipt number, customer name, item count, signer name
- [ ] "SUBMIT & FINALIZE" is a large, prominent button
- [ ] "GO BACK" returns to step 5
- [ ] "Save as Draft" saves current state and returns to transaction list
- [ ] On submit: loading indicator shown, all buttons disabled

#### AC-2.9: Finalization (atomic)
- [ ] All of the following happen in a single Room @Transaction:
  - Transaction status set to FINALIZED, finalized_at timestamp set
  - For each line item: inventory_stock decremented
  - For each line item: inventory_movement with STOCK_OUT inserted
  - receipt_log created with frozen items_snapshot JSON
  - audit_log entry inserted
- [ ] If ANY item has insufficient stock → entire transaction rolls back, error shown: "Insufficient stock for 11kg Petron FILLED: 15 available, 20 requested"
- [ ] If signature record is missing → rolls back, error: "Signature required"
- [ ] After success → Transaction status is FINALIZED, no further edits possible

#### AC-2.10: Receipt View (post-submit)
- [ ] Success banner shown at top
- [ ] Full receipt displayed: number, date, customer, items, notes, signature image
- [ ] Status shows "FINALIZED" with lock icon
- [ ] Sync status shows "Pending upload" or "Synced"
- [ ] "Share" option (future: PDF export)
- [ ] "New Outgoing" starts a fresh flow
- [ ] "Back to Transactions" returns to list

#### AC-2.11: Resume Draft
- [ ] Tapping a DRAFT from the transaction list resumes the checkout flow
- [ ] If draft has customer but no items → opens at Step 2
- [ ] If draft has items but no notes → opens at Step 3
- [ ] If draft has notes but no signature → opens at Step 4
- [ ] All previously entered data is preserved

---

## Phase 3: Immutable Receipts + Audit Trail

Lock down the data integrity layer.

### Build Order

| Step | Module | Depends On | Output |
|---|---|---|---|
| 3.1 | ReceiptRepository (read-only) | 2.12 | Query receipts, no update/delete methods |
| 3.2 | Receipt List screen | 3.1 | Search, date range, lock icon on every row |
| 3.3 | Receipt Detail screen | 3.1 | Frozen snapshot display, signature image, no edit controls |
| 3.4 | Immutability enforcement | 3.1 | DAO audit: verify no @Update/@Delete on receipt_logs |
| 3.5 | Reversal flow (admin only) | 2.3, 1.10 | createReversal(), confirmation dialog, reason required |
| 3.6 | AuditRepository | 1.3 | Read-only queries, filtered by user/entity/action/date |
| 3.7 | Audit Log screen | 3.6 | Filterable list, admin-only access |
| 3.8 | Role-based UI gating | 1.5 | Hide admin screens for non-admin, disable actions by role |

### Acceptance Criteria — Phase 3

#### AC-3.1: Receipt List
- [ ] Shows all finalized receipts, newest first, grouped by date
- [ ] Search filters by receipt number or customer name
- [ ] Date range picker filters by finalized_at
- [ ] Every row shows a lock icon — no edit or delete action exists anywhere
- [ ] Tapping a row opens Receipt Detail
- [ ] Banner at bottom: "All receipts are read-only and cannot be modified"

#### AC-3.2: Receipt Detail
- [ ] Displays data from receipt_logs.items_snapshot (frozen JSON), NOT from live transaction items
- [ ] Customer name shown is from receipt_logs.customer_name (snapshot), not from customers table
- [ ] Signature image rendered from signature_records.signature_data
- [ ] No edit button, no delete button, no modify action of any kind
- [ ] If transaction was later VOIDED, detail shows "Original transaction was reversed on [date]"

#### AC-3.3: Immutability Enforcement
- [ ] `ReceiptLogDao` has only `@Insert` and `@Query` annotations — verified by code review
- [ ] `SignatureRecordDao` has only `@Insert` and `@Query` annotations
- [ ] `InventoryMovementDao` has only `@Insert` and `@Query` annotations
- [ ] `AuditLogDao` has only `@Insert` and `@Query` annotations
- [ ] `OutgoingTransactionDao.finalize()` query includes `WHERE status = 'PENDING_SIGNATURE'` — cannot re-finalize
- [ ] `OutgoingTransactionDao.updateNotes()` includes `WHERE status = 'DRAFT'` — cannot edit after draft
- [ ] No screen in the app allows editing a FINALIZED transaction
- [ ] No screen in the app allows deleting a receipt_log

#### AC-3.4: Reversal
- [ ] Reverse button only visible to OWNER and ADMIN roles
- [ ] Reverse button only visible on FINALIZED transactions (not DRAFT, not already VOIDED)
- [ ] Confirmation dialog shows: receipt number, customer, item count, consequences
- [ ] Reason field is **required** — Confirm button disabled if blank
- [ ] On confirm (single Room @Transaction):
  - Original transaction status → VOIDED (original data preserved, not deleted)
  - For each line item: inventory_stock incremented (tanks returned)
  - For each line item: inventory_movement with REVERSAL type, reference_id = original transaction
  - audit_log entry with REVERSAL_CREATED action
- [ ] After reversal: transaction detail shows "VOIDED" badge and reversal reason
- [ ] The original receipt_log is **not deleted or modified** — it still shows in receipt list marked as voided
- [ ] Store Manager role cannot see or trigger reversal

#### AC-3.5: Audit Log Screen
- [ ] Only accessible by OWNER and ADMIN roles
- [ ] Dropdown filters: user, action type, date range
- [ ] Each entry shows: timestamp, user name, action, affected entity, device ID
- [ ] Tapping an entry with entity_type OUTGOING_TRANSACTION navigates to that transaction detail
- [ ] List loads paginated (20 items, "Load more" button)
- [ ] Actions logged include at minimum: LOGIN, LOGOUT, STOCK_IN, STOCK_OUT, ADJUSTMENT, TRANSACTION_CREATED, TRANSACTION_FINALIZED, REVERSAL_CREATED

#### AC-3.6: Role-Based UI Gating
- [ ] STORE_MANAGER: sees Dashboard, Inventory (all), Outgoing (create + view), Receipts (view only), More (customers, movement history, sync, logout)
- [ ] STORE_MANAGER: does NOT see User Management, Tank Type management, Audit Log, Reverse button
- [ ] STAFF: sees Dashboard, Inventory (stock in + view), Outgoing (view only), Receipts (view only), More (sync, logout)
- [ ] STAFF: cannot create outgoing transactions or finalize them
- [ ] DRIVER: sees Dashboard (limited), Outgoing (view assigned only), Receipts (view assigned only)
- [ ] DRIVER: cannot perform any stock operations or create transactions
- [ ] OWNER/ADMIN: sees everything, can reverse transactions, manage users and tank types
- [ ] If a restricted user navigates directly to a forbidden route → redirected to Dashboard with toast "Access denied"

---

## Phase 4: Sync Engine + Backend Integration

Connect the offline-first local app to a server.

### Build Order

| Step | Module | Depends On | Output |
|---|---|---|---|
| 4.1 | SyncQueueDao logic | 1.3 | Enqueue on every write, batch retrieval, retry tracking |
| 4.2 | Retrofit API client | — | API interface matching docs/02-api-endpoints.md |
| 4.3 | SyncRepository | 4.1, 4.2 | getNextBatch, markSynced, markFailed |
| 4.4 | SyncWorker (WorkManager) | 4.3 | Periodic sync, connectivity-aware, exponential backoff |
| 4.5 | Push sync (upload) | 4.4 | Batch POST to /sync/push, handle ACCEPTED/DUPLICATE/REJECTED |
| 4.6 | Pull sync (download) | 4.4 | POST /sync/pull for users, tank types, customers |
| 4.7 | Conflict resolution | 4.5, 4.6 | Server-wins for reference data, client-wins for transactions |
| 4.8 | Sync Status screen | 4.3 | Pending/failed/synced counts, manual sync button, queue list |
| 4.9 | Auth token management | 4.2 | Login via API when online, cache token, refresh before expiry |
| 4.10 | Dashboard sync badge | 4.3 | Show pending count and last sync time on dashboard |

### Acceptance Criteria — Phase 4

#### AC-4.1: Sync Queue
- [ ] Every insert to inventory_movements, outgoing_transactions, receipt_logs, audit_logs, signature_records also enqueues a sync_queue entry
- [ ] sync_queue stores the full JSON payload needed for the API call
- [ ] Duplicate entity_id entries in sync_queue are prevented

#### AC-4.2: Push Sync
- [ ] WorkManager schedules sync every 15 minutes when network is available
- [ ] Sync processes records in FIFO order (oldest first)
- [ ] Batch size is 20 records per API call
- [ ] On API response ACCEPTED → sync_queue.status = SYNCED, entity sync_status = SYNCED
- [ ] On API response DUPLICATE → sync_queue.status = SYNCED (already on server, no error)
- [ ] On API response REJECTED → sync_queue.status = FAILED, retry_count incremented, last_error stored
- [ ] After 5 consecutive failures for a record → stops retrying, marked FAILED for manual review
- [ ] Network loss mid-sync → current batch aborted, retried on next cycle
- [ ] Sync does not block UI — runs on background thread via WorkManager

#### AC-4.3: Pull Sync
- [ ] On each sync cycle, after push completes, pull is executed
- [ ] Pulls changes to users, tank_types, customers since last_sync_at
- [ ] New/updated records upserted into local Room tables
- [ ] Deactivated users/tank types/customers marked is_active = false locally
- [ ] last_sync_at timestamp stored in DataStore, updated after successful pull
- [ ] Does not overwrite locally-created records that haven't been pushed yet

#### AC-4.4: Conflict Resolution
- [ ] Reference data (users, tank types, customers): server wins — server version replaces local
- [ ] Transactional data (movements, transactions, receipts): client wins — local is source of truth
- [ ] If server rejects a transaction (e.g., invalid customer_id), sync entry is marked FAILED with server error message
- [ ] No automatic deletion of local data based on server response

#### AC-4.5: Sync Status Screen
- [ ] Shows connection status: Online/Offline
- [ ] Shows last successful sync timestamp
- [ ] Shows counts: pending, failed, synced today
- [ ] Lists pending items with entity type, summary, queued time
- [ ] Lists failed items with error message, retry count
- [ ] "SYNC NOW" button triggers immediate sync cycle
- [ ] "Clear Synced Records" purges completed entries from queue

#### AC-4.6: Online Auth
- [ ] When online: login calls POST /auth/login, stores JWT + user in local DB
- [ ] When offline: login checks cached credentials in Room
- [ ] Token auto-refreshes 10 minutes before expiry via /auth/refresh
- [ ] If refresh fails → user continues offline, re-authenticates when network returns
- [ ] JWT is stored in EncryptedSharedPreferences

---

## Phase 5: Polish + Admin Features + Hardening

### Build Order

| Step | Module | Depends On | Output |
|---|---|---|---|
| 5.1 | Tank Type management (admin) | 1.9 | CRUD screen for tank types, admin-only |
| 5.2 | User management (admin) | 1.5 | Create/edit/deactivate users, role assignment |
| 5.3 | Movement history screen | 1.10 | Full filterable list, all movement types |
| 5.4 | Error handling hardening | All | Consistent error dialogs, crash recovery, data integrity checks |
| 5.5 | Share receipt (PDF/image) | 2.13 | Generate shareable receipt image or PDF |
| 5.6 | Dark mode support | 1.1 | Material 3 dynamic theme |
| 5.7 | Tablet layout optimization | All | Two-pane layout for list/detail on tablets |
| 5.8 | Automated tests | All | Unit tests for repositories, UI tests for truck flow |
| 5.9 | Performance optimization | All | Pagination on large lists, index verification, startup time |
| 5.10 | Security hardening | 4.9 | ProGuard/R8, certificate pinning, encrypted DB option |

### Acceptance Criteria — Phase 5

#### AC-5.1: Tank Type Management
- [ ] Admin can add new tank type: name (required), weight (required), brand (optional), description (optional)
- [ ] Admin can edit existing tank type name, brand, description
- [ ] Admin can deactivate a tank type (soft delete) — does not delete existing inventory or history
- [ ] Deactivated tank types no longer appear in Stock In or Outgoing Item dropdowns
- [ ] Non-admin users do not see this screen

#### AC-5.2: User Management
- [ ] Admin can create user: username (unique), display name, password, role, optional PIN
- [ ] Admin can edit user: display name, role, reset password, reset PIN
- [ ] Admin can deactivate user — user can no longer log in
- [ ] Admin cannot deactivate themselves
- [ ] Roles available: OWNER, ADMIN, STORE_MANAGER, STAFF, DRIVER
- [ ] All user changes are audit-logged

#### AC-5.3: Movement History
- [ ] Shows all inventory_movements across all tank types
- [ ] Filters: tank type, movement type (STOCK_IN, STOCK_OUT, ADJUSTMENT, etc.), date range
- [ ] Each row: timestamp, type badge, tank type, quantity, status change, user, notes
- [ ] Paginated: 50 per page, "Load more" button
- [ ] Tapping a movement with reference_type OUTGOING_TRANSACTION navigates to that transaction

#### AC-5.4: Error Handling
- [ ] All Room @Transaction failures show a user-friendly error dialog (not a crash)
- [ ] Network errors during sync show a non-blocking toast, not a crash
- [ ] If database is corrupted → app detects on startup, offers "Reset local data" or "Contact admin"
- [ ] All unhandled exceptions are caught by a global handler and logged to audit

#### AC-5.5: Share Receipt
- [ ] "Share" button on receipt detail generates a PNG or PDF of the receipt
- [ ] Shared file includes: receipt number, date, customer, items, notes, signature image
- [ ] Uses Android share sheet — user can send via messaging apps, email, save to files
- [ ] Generated file does not include sensitive data (user IDs, device IDs)

#### AC-5.6: Automated Tests
- [ ] Unit tests for InventoryRepository: stockIn, adjust, changeStatus — including negative stock prevention
- [ ] Unit tests for OutgoingTransactionRepository: full lifecycle draft → finalize, insufficient stock rollback, reversal
- [ ] Unit tests for AuthRepository: login success/failure, role permission checks
- [ ] UI tests for outgoing truck flow: complete 6-step flow with assertions at each step
- [ ] All tests pass in CI before merge

---

## Cross-Cutting Acceptance Criteria (all phases)

These apply to every feature across all phases.

#### AC-X.1: Offline-First
- [ ] Every screen that displays data reads from Room (local), never directly from API
- [ ] Every write operation saves to Room first, then enqueues for sync
- [ ] App is fully functional with airplane mode enabled (except initial login if no cached credentials)
- [ ] No "loading" spinner when reading local data — data appears instantly from Room Flow

#### AC-X.2: Data Integrity
- [ ] inventory_stock.quantity never goes below 0 in any scenario
- [ ] Every inventory_movement has non-null: performed_by, device_id, created_at
- [ ] Every outgoing_transaction has a unique receipt_number
- [ ] Every finalized transaction has exactly one signature_record
- [ ] Every finalized transaction has exactly one receipt_log
- [ ] receipt_logs.items_snapshot matches the items at the moment of finalization (not current state)

#### AC-X.3: Audit Completeness
- [ ] The following actions are always logged to audit_logs:
  - LOGIN, LOGOUT
  - STOCK_IN, STOCK_OUT, ADJUSTMENT, REVERSAL
  - DAMAGE_OUT, REFILL_SEND, REFILL_RECEIVE, RETURN_IN
  - TRANSACTION_CREATED, TRANSACTION_FINALIZED, REVERSAL_CREATED
  - USER_CREATED, USER_UPDATED, USER_DEACTIVATED
- [ ] Every audit_log entry has: user_id, action, entity_type, entity_id, device_id, created_at

#### AC-X.4: Performance
- [ ] App cold start to Dashboard: under 3 seconds on mid-range Android device
- [ ] Stock Summary loads: under 1 second for up to 20 tank types
- [ ] Outgoing flow step transitions: under 500ms
- [ ] Finalization (Room @Transaction): under 2 seconds for 10 line items
- [ ] Sync batch of 20 records: under 10 seconds on 3G connection
