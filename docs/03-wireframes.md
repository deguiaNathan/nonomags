# LPG Inventory App — Low-Fidelity Text Wireframes

> All screens are Jetpack Compose. Bottom navigation for main sections.
> Target devices: Android phones and tablets used by store staff.
> Design priority: large tap targets, clear labels, works in bright outdoor light.

---

## Screen Map

```
Login
  │
  ├── PIN Lock (re-auth)
  │
  └── Main Shell (BottomNav)
        ├── Tab 1: Dashboard
        ├── Tab 2: Inventory
        │     ├── Stock Summary
        │     ├── Tank Type Detail
        │     ├── Stock In Form
        │     ├── Adjust Stock Form
        │     └── Change Status Form
        ├── Tab 3: Outgoing (truck workflow)
        │     ├── Transaction List
        │     ├── New Transaction
        │     │     ├── Step 1: Select Customer
        │     │     ├── Step 2: Add Items
        │     │     ├── Step 3: Notes
        │     │     ├── Step 4: Review
        │     │     ├── Step 5: Sign Waiver
        │     │     ├── Step 6: Confirm Submit
        │     │     └── Step 7: Receipt View
        │     └── Transaction Detail (read-only for finalized)
        ├── Tab 4: Receipts
        │     ├── Receipt List
        │     └── Receipt Detail
        └── Tab 5: More
              ├── Users (admin)
              ├── Customers
              ├── Tank Types (admin)
              ├── Audit Log (admin)
              ├── Sync Status
              └── Settings / Logout
```

---

## 1. Login Screen

```
┌─────────────────────────────────────┐
│                                     │
│         [ LPG Inventory ]           │
│         ══════════════════          │
│                                     │
│    ┌───────────────────────────┐    │
│    │ Username                  │    │
│    │ manager_juan              │    │
│    └───────────────────────────┘    │
│                                     │
│    ┌───────────────────────────┐    │
│    │ Password                  │    │
│    │ ••••••••••••      [👁]    │    │
│    └───────────────────────────┘    │
│                                     │
│    ┌───────────────────────────┐    │
│    │        LOG IN             │    │
│    │    (primary button)       │    │
│    └───────────────────────────┘    │
│                                     │
│    ○ Remember me on this device     │
│                                     │
│    ┌───────────────────────────┐    │
│    │ ⚠ No internet detected.  │    │
│    │ Offline login available   │    │
│    │ if previously logged in.  │    │
│    └───────────────────────────┘    │
│                                     │
│    v1.0.0  Device: samsung-a54-001  │
└─────────────────────────────────────┘
```

---

## 2. PIN Lock Screen (quick re-auth)

```
┌─────────────────────────────────────┐
│                                     │
│         [ LPG Inventory ]           │
│                                     │
│       Welcome back, Juan            │
│                                     │
│         ┌──┐ ┌──┐ ┌──┐ ┌──┐        │
│         │● │ │● │ │  │ │  │        │
│         └──┘ └──┘ └──┘ └──┘        │
│                                     │
│         Enter your 4-digit PIN      │
│                                     │
│       ┌─────┐ ┌─────┐ ┌─────┐      │
│       │  1  │ │  2  │ │  3  │      │
│       └─────┘ └─────┘ └─────┘      │
│       ┌─────┐ ┌─────┐ ┌─────┐      │
│       │  4  │ │  5  │ │  6  │      │
│       └─────┘ └─────┘ └─────┘      │
│       ┌─────┐ ┌─────┐ ┌─────┐      │
│       │  7  │ │  8  │ │  9  │      │
│       └─────┘ └─────┘ └─────┘      │
│       ┌─────┐ ┌─────┐ ┌─────┐      │
│       │     │ │  0  │ │  ⌫  │      │
│       └─────┘ └─────┘ └─────┘      │
│                                     │
│       [ Use password instead ]      │
│       [ Switch user ]               │
│                                     │
└─────────────────────────────────────┘
```

---

## 3. Dashboard

```
┌─────────────────────────────────────┐
│ ☰  Dashboard           🔔  ◉ Juan  │
├─────────────────────────────────────┤
│                                     │
│  ┌──── Sync Status ───────────────┐ │
│  │ ● Online    3 pending uploads  │ │
│  │ Last sync: 5 min ago           │ │
│  └────────────────────────────────┘ │
│                                     │
│  ── Today's Summary ──────────────  │
│                                     │
│  ┌─────────┐  ┌─────────┐          │
│  │  Stock   │  │  Stock  │          │
│  │   In     │  │   Out   │          │
│  │          │  │         │          │
│  │   +75    │  │   -30   │          │
│  │  tanks   │  │  tanks  │          │
│  └─────────┘  └─────────┘          │
│                                     │
│  ┌─────────┐  ┌─────────┐          │
│  │ Outgoing │  │  Open   │          │
│  │ Receipts │  │ Drafts  │          │
│  │          │  │         │          │
│  │    2     │  │    1    │          │
│  │  today   │  │  draft  │          │
│  └─────────┘  └─────────┘          │
│                                     │
│  ── Quick Stock Overview ─────────  │
│                                     │
│  11kg Petron    FILLED  120         │
│                 EMPTY    45         │
│  22kg Petron    FILLED   60         │
│                 EMPTY    20         │
│  50kg Petron    FILLED   18         │
│                 EMPTY     7         │
│                                     │
│  ── Recent Activity ──────────────  │
│                                     │
│  08:20  OUT-20260326-0001           │
│         Mang Tomas · 30 tanks       │
│         FINALIZED ✓                 │
│                                     │
│  06:30  Stock In · 11kg Petron      │
│         +50 FILLED                  │
│         by Juan Dela Cruz           │
│                                     │
├─────────────────────────────────────┤
│ [Dashboard] [Inventory] [Outgoing]  │
│ [Receipts]  [More]                  │
└─────────────────────────────────────┘
```

---

## 4. Inventory — Stock Summary

```
┌─────────────────────────────────────┐
│ ←  Inventory                 🔍     │
├─────────────────────────────────────┤
│                                     │
│  [ All ] [Filled] [Empty] [Damaged] │
│    ▲ selected                       │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ 11kg Petron LPG          ▸    │ │
│  │ ┌────────┬────────┬────────┐  │ │
│  │ │FILLED  │EMPTY   │REFILL  │  │ │
│  │ │  120   │  45    │  30    │  │ │
│  │ └────────┴────────┴────────┘  │ │
│  │ DAMAGED: 3   FOR_RETURN: 0    │ │
│  │ Total: 198 tanks              │ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ 22kg Petron LPG          ▸    │ │
│  │ ┌────────┬────────┬────────┐  │ │
│  │ │FILLED  │EMPTY   │REFILL  │  │ │
│  │ │  60    │  20    │  15    │  │ │
│  │ └────────┴────────┴────────┘  │ │
│  │ DAMAGED: 1   FOR_RETURN: 0    │ │
│  │ Total: 96 tanks               │ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ 50kg Petron LPG          ▸    │ │
│  │ ┌────────┬────────┬────────┐  │ │
│  │ │FILLED  │EMPTY   │REFILL  │  │ │
│  │ │  18    │   7    │   5    │  │ │
│  │ └────────┴────────┴────────┘  │ │
│  │ DAMAGED: 0   FOR_RETURN: 0    │ │
│  │ Total: 30 tanks               │ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ 11kg Solane LPG          ▸    │ │
│  │ ┌────────┬────────┬────────┐  │ │
│  │ │FILLED  │EMPTY   │REFILL  │  │ │
│  │ │  35    │  12    │   8    │  │ │
│  │ └────────┴────────┴────────┘  │ │
│  │ Total: 55 tanks               │ │
│  └────────────────────────────────┘ │
│                                     │
│           ┌───────────────┐         │
│           │  + Stock In   │         │
│           └───────────────┘         │
│             (FAB button)            │
│                                     │
├─────────────────────────────────────┤
│ [Dashboard] [Inventory] [Outgoing]  │
│ [Receipts]  [More]                  │
└─────────────────────────────────────┘
```

---

## 5. Inventory — Tank Type Detail

```
┌─────────────────────────────────────┐
│ ←  11kg Petron LPG                  │
├─────────────────────────────────────┤
│                                     │
│  Brand: Petron Gasul                │
│  Weight: 11.0 kg                    │
│  Total in store: 198 tanks          │
│                                     │
│  ── Status Breakdown ─────────────  │
│                                     │
│  FILLED ██████████████████░░  120   │
│  EMPTY  ██████████░░░░░░░░░░   45   │
│  REFILL ██████░░░░░░░░░░░░░░   30   │
│  DAMAGED█░░░░░░░░░░░░░░░░░░░    3   │
│  RETURN ░░░░░░░░░░░░░░░░░░░░    0   │
│                                     │
│  ┌──────────┐ ┌──────────┐          │
│  │ Stock In │ │  Adjust  │          │
│  └──────────┘ └──────────┘          │
│  ┌──────────────────────┐           │
│  │   Change Status      │           │
│  └──────────────────────┘           │
│                                     │
│  ── Recent Movements ─────────────  │
│                                     │
│  Mar 26, 08:15                      │
│  STOCK_OUT · 20 FILLED              │
│  → OUT-20260326-0001                │
│  by Juan Dela Cruz                  │
│                                     │
│  Mar 26, 06:30                      │
│  STOCK_IN · 50 FILLED              │
│  Delivery from Petron Pandacan      │
│  by Juan Dela Cruz                  │
│                                     │
│  Mar 25, 14:00                      │
│  DAMAGE_OUT · 1 FILLED → DAMAGED   │
│  Valve leak found                   │
│  by Maria Santos                    │
│                                     │
│  [ View all movements ]             │
│                                     │
├─────────────────────────────────────┤
│ [Dashboard] [Inventory] [Outgoing]  │
│ [Receipts]  [More]                  │
└─────────────────────────────────────┘
```

---

## 6. Stock In Form

```
┌─────────────────────────────────────┐
│ ←  Stock In                         │
├─────────────────────────────────────┤
│                                     │
│  Tank Type *                        │
│  ┌────────────────────────────┐     │
│  │ 11kg Petron LPG        ▾  │     │
│  └────────────────────────────┘     │
│                                     │
│  Status *                           │
│  ┌────────────────────────────┐     │
│  │ FILLED                  ▾  │     │
│  └────────────────────────────┘     │
│  Current stock: 120 FILLED          │
│                                     │
│  Quantity *                         │
│  ┌────────────────────────────┐     │
│  │        50                  │     │
│  └────────────────────────────┘     │
│  ┌────┐ ┌────┐ ┌────┐ ┌─────┐      │
│  │ +5 │ │+10 │ │+20 │ │ +50 │      │
│  └────┘ └────┘ └────┘ └─────┘      │
│                                     │
│  Notes                              │
│  ┌────────────────────────────┐     │
│  │ Delivery from Petron       │     │
│  │ Pandacan depot,            │     │
│  │ DR# 2026-0412             │     │
│  └────────────────────────────┘     │
│                                     │
│  ── Preview ──────────────────────  │
│  11kg Petron · FILLED               │
│  120 current + 50 incoming = 170    │
│                                     │
│  ┌────────────────────────────┐     │
│  │       CONFIRM STOCK IN     │     │
│  └────────────────────────────┘     │
│                                     │
└─────────────────────────────────────┘
```

---

## 7. Adjust Stock Form

```
┌─────────────────────────────────────┐
│ ←  Adjust Stock                     │
├─────────────────────────────────────┤
│                                     │
│  Tank Type *                        │
│  ┌────────────────────────────┐     │
│  │ 22kg Petron LPG        ▾  │     │
│  └────────────────────────────┘     │
│                                     │
│  Status *                           │
│  ┌────────────────────────────┐     │
│  │ EMPTY                   ▾  │     │
│  └────────────────────────────┘     │
│  Current stock: 20 EMPTY            │
│                                     │
│  Adjustment Type                    │
│  (●) Increase   ( ) Decrease        │
│                                     │
│  Quantity *                         │
│  ┌────────────────────────────┐     │
│  │        3                   │     │
│  └────────────────────────────┘     │
│                                     │
│  Reason (required) *                │
│  ┌────────────────────────────┐     │
│  │ Physical count found 3     │     │
│  │ extra empties behind rack  │     │
│  └────────────────────────────┘     │
│                                     │
│  ── Preview ──────────────────────  │
│  22kg Petron · EMPTY                │
│  20 current + 3 adjustment = 23    │
│                                     │
│  ┌────────────────────────────┐     │
│  │      CONFIRM ADJUSTMENT    │     │
│  └────────────────────────────┘     │
│                                     │
└─────────────────────────────────────┘
```

---

## 8. Change Status Form

```
┌─────────────────────────────────────┐
│ ←  Change Tank Status               │
├─────────────────────────────────────┤
│                                     │
│  Tank Type *                        │
│  ┌────────────────────────────┐     │
│  │ 11kg Petron LPG        ▾  │     │
│  └────────────────────────────┘     │
│                                     │
│  From Status *                      │
│  ┌────────────────────────────┐     │
│  │ EMPTY (45 available)    ▾  │     │
│  └────────────────────────────┘     │
│                                     │
│  To Status *                        │
│  ┌────────────────────────────┐     │
│  │ FOR_REFILL              ▾  │     │
│  └────────────────────────────┘     │
│                                     │
│  Quantity *                         │
│  ┌────────────────────────────┐     │
│  │        20                  │     │
│  └────────────────────────────┘     │
│                                     │
│  Notes                              │
│  ┌────────────────────────────┐     │
│  │ Batch for refill pickup    │     │
│  │ tomorrow AM                │     │
│  └────────────────────────────┘     │
│                                     │
│  ── Preview ──────────────────────  │
│  EMPTY:  45 → 25                    │
│  REFILL: 30 → 50                    │
│                                     │
│  ┌────────────────────────────┐     │
│  │     CONFIRM STATUS CHANGE  │     │
│  └────────────────────────────┘     │
│                                     │
└─────────────────────────────────────┘
```

---

## 9. Outgoing — Transaction List

```
┌─────────────────────────────────────┐
│ ←  Outgoing Transactions     🔍     │
├─────────────────────────────────────┤
│                                     │
│  [All] [Drafts] [Finalized] [Void] │
│                                     │
│  ── Today, Mar 26 ───────────────   │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ ● DRAFT                       │ │
│  │ OUT-20260326-0002              │ │
│  │ JR Gas Express · XYZ-5678     │ │
│  │ 0 items · Started 09:45       │ │
│  │                    [Continue ▸]│ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ ✓ FINALIZED                   │ │
│  │ OUT-20260326-0001              │ │
│  │ Mang Tomas · ABC-1234         │ │
│  │ 30 items · Finalized 08:20    │ │
│  │                       [View ▸]│ │
│  └────────────────────────────────┘ │
│                                     │
│  ── Yesterday, Mar 25 ───────────   │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ ✓ FINALIZED                   │ │
│  │ OUT-20260325-0003              │ │
│  │ Ate Nena Sari-sari            │ │
│  │ 15 items · Finalized 16:10    │ │
│  │                       [View ▸]│ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ ⊘ VOIDED                      │ │
│  │ OUT-20260325-0002              │ │
│  │ JR Gas Express · XYZ-5678     │ │
│  │ 10 items · Voided 14:30       │ │
│  │ Reason: Customer warehouse    │ │
│  │ was closed                    │ │
│  │                       [View ▸]│ │
│  └────────────────────────────────┘ │
│                                     │
│        ┌─────────────────┐          │
│        │ + New Outgoing  │          │
│        └─────────────────┘          │
│            (FAB button)             │
│                                     │
├─────────────────────────────────────┤
│ [Dashboard] [Inventory] [Outgoing]  │
│ [Receipts]  [More]                  │
└─────────────────────────────────────┘
```

---

## 10–16. OUTGOING TRUCK WIREFLOW (7 steps)

### Step 1: Select Customer

```
┌─────────────────────────────────────┐
│ ←  New Outgoing                     │
│     Step 1 of 6: Select Customer    │
├─────────────────────────────────────┤
│                                     │
│  ○─────○─────○─────○─────○─────○    │
│  1     2     3     4     5     6    │
│  ▲                                  │
│                                     │
│  Search customer or plate number    │
│  ┌────────────────────────────┐     │
│  │ 🔍 Search...               │     │
│  └────────────────────────────┘     │
│                                     │
│  ── Recent ───────────────────────  │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ ○ Mang Tomas Delivery Svc     │ │
│  │   Plate: ABC-1234             │ │
│  │   Rizal St., Quezon City      │ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ ○ JR Gas Express              │ │
│  │   Plate: XYZ-5678             │ │
│  │   Mabini Ave., Caloocan       │ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ ○ Ate Nena Sari-sari & LPG   │ │
│  │   No truck / walk-in          │ │
│  │   Bonifacio Rd., Marikina     │ │
│  └────────────────────────────────┘ │
│                                     │
│  [ + Add New Customer ]             │
│                                     │
│  ┌────────────────────────────────┐ │
│  │          NEXT →                │ │
│  │   (disabled until selected)    │ │
│  └────────────────────────────────┘ │
│                                     │
└─────────────────────────────────────┘
```

### Step 2: Add Items

```
┌─────────────────────────────────────┐
│ ←  New Outgoing                     │
│     Step 2 of 6: Add Items          │
├─────────────────────────────────────┤
│                                     │
│  ●─────○─────○─────○─────○─────○    │
│  1     2     3     4     5     6    │
│        ▲                            │
│                                     │
│  Customer: Mang Tomas · ABC-1234   │
│                                     │
│  ── Added Items ──────────────────  │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ 11kg Petron · FILLED           │ │
│  │ Qty: 20    (120 in stock)      │ │
│  │              [Edit] [Remove]   │ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ 22kg Petron · FILLED           │ │
│  │ Qty: 10    (60 in stock)       │ │
│  │              [Edit] [Remove]   │ │
│  └────────────────────────────────┘ │
│                                     │
│  Total: 30 tanks                    │
│                                     │
│  ── Add More ─────────────────────  │
│                                     │
│  Tank Type *                        │
│  ┌────────────────────────────┐     │
│  │ Select tank type...     ▾  │     │
│  └────────────────────────────┘     │
│                                     │
│  Status *              Quantity *   │
│  ┌──────────────┐  ┌────────────┐   │
│  │ FILLED    ▾  │  │     0      │   │
│  └──────────────┘  └────────────┘   │
│  Available: --     [+5][+10][+20]   │
│                                     │
│  Item note (optional)               │
│  ┌────────────────────────────┐     │
│  │                            │     │
│  └────────────────────────────┘     │
│                                     │
│  [ + Add to List ]                  │
│                                     │
│  ┌──────────┐  ┌─────────────────┐  │
│  │ ← BACK   │  │     NEXT →      │  │
│  └──────────┘  └─────────────────┘  │
│                                     │
│  ⚠ NEXT disabled if 0 items added  │
│                                     │
└─────────────────────────────────────┘
```

### Step 3: Notes & Remarks

```
┌─────────────────────────────────────┐
│ ←  New Outgoing                     │
│     Step 3 of 6: Notes              │
├─────────────────────────────────────┤
│                                     │
│  ●─────●─────○─────○─────○─────○    │
│  1     2     3     4     5     6    │
│              ▲                      │
│                                     │
│  Customer: Mang Tomas · ABC-1234   │
│  Items: 30 tanks (2 line items)     │
│                                     │
│  Notes / Remarks (required) *       │
│  ┌────────────────────────────┐     │
│  │ Regular weekly delivery    │     │
│  │ for Mang Tomas. 20x 11kg  │     │
│  │ filled + 10x 22kg filled. │     │
│  │ Driver confirmed count at  │     │
│  │ loading dock.              │     │
│  │                            │     │
│  │                            │     │
│  │                            │     │
│  └────────────────────────────┘     │
│  12/500 characters                  │
│                                     │
│  ── Quick Templates ──────────────  │
│  [ Regular delivery ]               │
│  [ Emergency order ]                │
│  [ Partial load ]                   │
│                                     │
│                                     │
│  ┌──────────┐  ┌─────────────────┐  │
│  │ ← BACK   │  │     NEXT →      │  │
│  └──────────┘  └─────────────────┘  │
│                                     │
│  ⚠ NEXT disabled if notes empty    │
│                                     │
└─────────────────────────────────────┘
```

### Step 4: Review

```
┌─────────────────────────────────────┐
│ ←  New Outgoing                     │
│     Step 4 of 6: Review             │
├─────────────────────────────────────┤
│                                     │
│  ●─────●─────●─────○─────○─────○    │
│  1     2     3     4     5     6    │
│                    ▲                │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ Receipt #: OUT-20260326-0001   │ │
│  │ Date: Mar 26, 2026 08:15      │ │
│  └────────────────────────────────┘ │
│                                     │
│  ── Customer ─────────────────────  │
│  Mang Tomas Delivery Services       │
│  Plate: ABC-1234                    │
│  Rizal St., Quezon City      [Edit] │
│                                     │
│  ── Items ────────────────────────  │
│  ┌────────────────────────────────┐ │
│  │ #  Item              Qty      │ │
│  │ 1  11kg Petron       20       │ │
│  │    FILLED                      │ │
│  │    Note: Standard household    │ │
│  │                                │ │
│  │ 2  22kg Petron       10       │ │
│  │    FILLED                      │ │
│  │    Note: For restaurant clients│ │
│  │                                │ │
│  │ ─────────────────────────────  │ │
│  │ TOTAL                30 tanks  │ │
│  └────────────────────────────────┘ │
│                                [Edit]│
│                                     │
│  ── Notes ────────────────────────  │
│  Regular weekly delivery for Mang   │
│  Tomas. 20x 11kg filled + 10x 22kg │
│  filled. Driver confirmed count     │
│  at loading dock.              [Edit]│
│                                     │
│  ── Prepared By ──────────────────  │
│  Juan Dela Cruz (Store Manager)     │
│  Device: samsung-a54-001            │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ ⚠ Please review carefully.    │ │
│  │ After signing, this record     │ │
│  │ cannot be edited or deleted.   │ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌──────────┐  ┌─────────────────┐  │
│  │ ← BACK   │  │  PROCEED TO     │  │
│  │          │  │  SIGNATURE →    │  │
│  └──────────┘  └─────────────────┘  │
│                                     │
└─────────────────────────────────────┘
```

### Step 5: Digital Waiver & Signature

```
┌─────────────────────────────────────┐
│ ←  New Outgoing                     │
│     Step 5 of 6: Sign Waiver        │
├─────────────────────────────────────┤
│                                     │
│  ●─────●─────●─────●─────○─────○    │
│  1     2     3     4     5     6    │
│                          ▲          │
│                                     │
│  ── Digital Waiver ───────────────  │
│  ┌────────────────────────────────┐ │
│  │ I, the undersigned, certify    │ │
│  │ that the items listed in       │ │
│  │ receipt OUT-20260326-0001      │ │
│  │ (30 tanks) have been           │ │
│  │ physically counted and loaded  │ │
│  │ onto the designated truck.     │ │
│  │                                │ │
│  │ I accept responsibility for    │ │
│  │ the accuracy of this record    │ │
│  │ and acknowledge that this      │ │
│  │ receipt cannot be modified     │ │
│  │ after submission.              │ │
│  └────────────────────────────────┘ │
│                                     │
│  Signer Name *                      │
│  ┌────────────────────────────┐     │
│  │ Juan Dela Cruz             │     │
│  └────────────────────────────┘     │
│                                     │
│  Signing As                         │
│  (●) Store Manager  ( ) Driver      │
│  ( ) Customer                       │
│                                     │
│  ── Sign Below ───────────────────  │
│  ┌────────────────────────────────┐ │
│  │                                │ │
│  │                                │ │
│  │      ~ signature area ~        │ │
│  │     (canvas for finger/        │ │
│  │      stylus drawing)           │ │
│  │                                │ │
│  │                                │ │
│  └────────────────────────────────┘ │
│         [ Clear Signature ]         │
│                                     │
│  ☐ I agree to the waiver above *   │
│                                     │
│  ┌──────────┐  ┌─────────────────┐  │
│  │ ← BACK   │  │  NEXT →         │  │
│  └──────────┘  └─────────────────┘  │
│                                     │
│  ⚠ NEXT requires: signature drawn, │
│    signer name filled, checkbox ✓   │
│                                     │
└─────────────────────────────────────┘
```

### Step 6: Final Confirmation

```
┌─────────────────────────────────────┐
│ ←  New Outgoing                     │
│     Step 6 of 6: Confirm & Submit   │
├─────────────────────────────────────┤
│                                     │
│  ●─────●─────●─────●─────●─────○    │
│  1     2     3     4     5     6    │
│                                ▲    │
│                                     │
│  ┌────────────────────────────────┐ │
│  │                                │ │
│  │    ⚠  FINAL CONFIRMATION      │ │
│  │                                │ │
│  │  You are about to finalize     │ │
│  │  this outgoing transaction.    │ │
│  │                                │ │
│  │  This action CANNOT be undone. │ │
│  │  The receipt will be locked    │ │
│  │  and cannot be edited or       │ │
│  │  deleted.                      │ │
│  │                                │ │
│  │  Receipt: OUT-20260326-0001    │ │
│  │  Customer: Mang Tomas         │ │
│  │  Items: 30 tanks              │ │
│  │  Signed by: Juan Dela Cruz    │ │
│  │                                │ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │                                │ │
│  │      ✓  SUBMIT & FINALIZE     │ │
│  │                                │ │
│  │   (large, prominent button)    │ │
│  │                                │ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │        ← GO BACK              │ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │    Save as Draft (close)      │ │
│  └────────────────────────────────┘ │
│                                     │
└─────────────────────────────────────┘
```

### After Submit: Receipt View

```
┌─────────────────────────────────────┐
│       Receipt Confirmed ✓           │
├─────────────────────────────────────┤
│                                     │
│  ┌────────────────────────────────┐ │
│  │         ✓ SUCCESS              │ │
│  │  Transaction has been          │ │
│  │  finalized and locked.         │ │
│  └────────────────────────────────┘ │
│                                     │
│  ══════════════════════════════════  │
│         OUTGOING RECEIPT            │
│  ══════════════════════════════════  │
│                                     │
│  Receipt #: OUT-20260326-0001       │
│  Date: Mar 26, 2026 08:20 AM       │
│  Status: FINALIZED 🔒              │
│                                     │
│  ── Customer ─────────────────────  │
│  Mang Tomas Delivery Services       │
│  Plate: ABC-1234                    │
│                                     │
│  ── Items ────────────────────────  │
│  ┌────────────────────────────────┐ │
│  │ #  Item              Qty      │ │
│  │ 1  11kg Petron LPG    20      │ │
│  │    Status: FILLED              │ │
│  │                                │ │
│  │ 2  22kg Petron LPG    10      │ │
│  │    Status: FILLED              │ │
│  │ ─────────────────────────────  │ │
│  │ TOTAL                 30      │ │
│  └────────────────────────────────┘ │
│                                     │
│  ── Notes ────────────────────────  │
│  Regular weekly delivery for Mang   │
│  Tomas. Driver confirmed count.     │
│                                     │
│  ── Signature ────────────────────  │
│  ┌────────────────────────────────┐ │
│  │   ~ signature image ~          │ │
│  └────────────────────────────────┘ │
│  Signed by: Juan Dela Cruz          │
│  Role: Store Manager                │
│  Time: 08:18 AM                     │
│                                     │
│  ── Record Info ──────────────────  │
│  Created by: Juan Dela Cruz         │
│  Device: samsung-a54-001            │
│  Sync: ● Pending upload             │
│                                     │
│  ┌──────────┐  ┌─────────────────┐  │
│  │  Share   │  │  New Outgoing   │  │
│  └──────────┘  └─────────────────┘  │
│                                     │
│  [ ← Back to Transactions ]        │
│                                     │
├─────────────────────────────────────┤
│ [Dashboard] [Inventory] [Outgoing]  │
│ [Receipts]  [More]                  │
└─────────────────────────────────────┘
```

---

## 17. Outgoing — Transaction Detail (read-only for finalized)

```
┌─────────────────────────────────────┐
│ ←  Transaction Detail               │
├─────────────────────────────────────┤
│                                     │
│  OUT-20260326-0001                  │
│  Status: FINALIZED 🔒               │
│  Finalized: Mar 26, 2026 08:20     │
│                                     │
│  ── Customer ─────────────────────  │
│  Mang Tomas Delivery Services       │
│  Plate: ABC-1234                    │
│  09171234567                        │
│                                     │
│  ── Items ────────────────────────  │
│  1. 11kg Petron · FILLED · x20     │
│     Note: Standard household stock  │
│  2. 22kg Petron · FILLED · x10     │
│     Note: For restaurant clients    │
│  ─────────────────────              │
│  Total: 30 tanks                    │
│                                     │
│  ── Notes ────────────────────────  │
│  Regular weekly delivery for Mang   │
│  Tomas. Driver confirmed count.     │
│                                     │
│  ── Signature ────────────────────  │
│  [signature image preview]          │
│  Juan Dela Cruz · Store Manager     │
│  Signed: 08:18 AM                   │
│                                     │
│  ── Audit Trail ──────────────────  │
│  08:00  TRANSACTION_CREATED         │
│  08:15  PENDING_SIGNATURE           │
│  08:18  SIGNATURE_ATTACHED          │
│  08:20  TRANSACTION_FINALIZED       │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ 🔒 This record is locked.     │ │
│  │ It cannot be edited or deleted.│ │
│  └────────────────────────────────┘ │
│                                     │
│  [ View Receipt ]    [ Share ]      │
│                                     │
│  ── Admin Only ───────────────────  │
│  [ Reverse This Transaction ]       │
│  (visible only to OWNER/ADMIN)      │
│                                     │
└─────────────────────────────────────┘
```

---

## 18. Receipts — Receipt List

```
┌─────────────────────────────────────┐
│ ←  Receipt Logs              🔍     │
├─────────────────────────────────────┤
│                                     │
│  ┌────────────────────────────┐     │
│  │ 🔍 Search receipt # or     │     │
│  │   customer name...         │     │
│  └────────────────────────────┘     │
│                                     │
│  Date range: [Mar 1] to [Mar 26]   │
│                                     │
│  ── Mar 26 ───────────────────────  │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ OUT-20260326-0001         🔒  │ │
│  │ Mang Tomas Delivery Services   │ │
│  │ 30 tanks · 08:20 AM           │ │
│  │ by Juan Dela Cruz              │ │
│  │ Sync: ✓ Synced            ▸   │ │
│  └────────────────────────────────┘ │
│                                     │
│  ── Mar 25 ───────────────────────  │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ OUT-20260325-0003         🔒  │ │
│  │ Ate Nena Sari-sari & LPG      │ │
│  │ 15 tanks · 04:10 PM           │ │
│  │ by Juan Dela Cruz              │ │
│  │ Sync: ✓ Synced            ▸   │ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ OUT-20260325-0001         🔒  │ │
│  │ JR Gas Express                 │ │
│  │ 25 tanks · 10:30 AM           │ │
│  │ by Juan Dela Cruz              │ │
│  │ Sync: ✓ Synced            ▸   │ │
│  └────────────────────────────────┘ │
│                                     │
│  🔒 All receipts are read-only     │
│     and cannot be modified.         │
│                                     │
├─────────────────────────────────────┤
│ [Dashboard] [Inventory] [Outgoing]  │
│ [Receipts]  [More]                  │
└─────────────────────────────────────┘
```

---

## 19. Receipts — Receipt Detail

Same layout as "After Submit: Receipt View" (screen 16) but accessed from the receipt list. Includes the signature image, full item breakdown, and frozen snapshot data. No edit controls visible.

---

## 20. More — Menu

```
┌─────────────────────────────────────┐
│ ←  More                             │
├─────────────────────────────────────┤
│                                     │
│  ┌────────────────────────────────┐ │
│  │ 👤 Juan Dela Cruz              │ │
│  │    Store Manager               │ │
│  │    Last login: Today 06:00     │ │
│  └────────────────────────────────┘ │
│                                     │
│  ── Management ───────────────────  │
│                                     │
│  [ 👥 Customers                ▸ ] │
│                                     │
│  [ 🛢 Tank Types               ▸ ] │
│  (Admin/Owner only)                 │
│                                     │
│  [ 👤 User Management          ▸ ] │
│  (Admin/Owner only)                 │
│                                     │
│  ── History & Audit ──────────────  │
│                                     │
│  [ 📋 Movement History         ▸ ] │
│                                     │
│  [ 🔍 Audit Log                ▸ ] │
│  (Admin/Owner only)                 │
│                                     │
│  ── System ───────────────────────  │
│                                     │
│  [ 🔄 Sync Status              ▸ ] │
│  3 pending · Last: 5 min ago        │
│                                     │
│  [ ⚙ Settings                  ▸ ] │
│                                     │
│  [ 🚪 Log Out                    ] │
│                                     │
│  ── App Info ─────────────────────  │
│  Version 1.0.0                      │
│  Device: samsung-a54-001            │
│                                     │
├─────────────────────────────────────┤
│ [Dashboard] [Inventory] [Outgoing]  │
│ [Receipts]  [More]                  │
└─────────────────────────────────────┘
```

---

## 21. User Management (Admin/Owner only)

```
┌─────────────────────────────────────┐
│ ←  User Management                  │
├─────────────────────────────────────┤
│                                     │
│  ┌────────────────────────────────┐ │
│  │ Juan Dela Cruz                 │ │
│  │ @manager_juan · STORE_MANAGER  │ │
│  │ Active ●                  [▸] │ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ Maria Santos                   │ │
│  │ @staff_maria · STAFF           │ │
│  │ Active ●                  [▸] │ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ Pedro Reyes                    │ │
│  │ @driver_pedro · DRIVER         │ │
│  │ Active ●                  [▸] │ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ Ana Gonzales                   │ │
│  │ @staff_ana · STAFF             │ │
│  │ Active ●                  [▸] │ │
│  └────────────────────────────────┘ │
│                                     │
│        [ + Add User ]               │
│                                     │
└─────────────────────────────────────┘
```

---

## 22. Customer Management

```
┌─────────────────────────────────────┐
│ ←  Customers                 🔍     │
├─────────────────────────────────────┤
│                                     │
│  ┌────────────────────────────┐     │
│  │ 🔍 Search name or plate... │     │
│  └────────────────────────────┘     │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ Mang Tomas Delivery Svc       │ │
│  │ ABC-1234 · 09171234567        │ │
│  │ Rizal St., Quezon City    [▸] │ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ JR Gas Express                 │ │
│  │ XYZ-5678 · 09189876543        │ │
│  │ Mabini Ave., Caloocan     [▸] │ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ Ate Nena Sari-sari & LPG      │ │
│  │ No plate · 09201112233        │ │
│  │ Bonifacio Rd., Marikina   [▸] │ │
│  └────────────────────────────────┘ │
│                                     │
│        [ + Add Customer ]           │
│                                     │
└─────────────────────────────────────┘
```

---

## 23. Audit Log (Admin/Owner only)

```
┌─────────────────────────────────────┐
│ ←  Audit Log                        │
├─────────────────────────────────────┤
│                                     │
│  Filter by:                         │
│  User: [All users         ▾]       │
│  Action: [All actions     ▾]       │
│  Date: [Mar 25] to [Mar 26]        │
│                                     │
│  ── Mar 26 ───────────────────────  │
│                                     │
│  08:20 · Juan Dela Cruz             │
│  TRANSACTION_FINALIZED              │
│  OUT-20260326-0001 · 30 items       │
│  Device: samsung-a54-001            │
│                                     │
│  08:18 · Juan Dela Cruz             │
│  SIGNATURE_ATTACHED                 │
│  OUT-20260326-0001                  │
│  Device: samsung-a54-001            │
│                                     │
│  08:00 · Juan Dela Cruz             │
│  TRANSACTION_CREATED                │
│  OUT-20260326-0001                  │
│  Device: samsung-a54-001            │
│                                     │
│  06:30 · Juan Dela Cruz             │
│  STOCK_IN                           │
│  11kg Petron · +50 FILLED           │
│  Device: samsung-a54-001            │
│                                     │
│  06:00 · Juan Dela Cruz             │
│  LOGIN                              │
│  Device: samsung-a54-001            │
│                                     │
│  [ Load more... ]                   │
│                                     │
└─────────────────────────────────────┘
```

---

## 24. Sync Status

```
┌─────────────────────────────────────┐
│ ←  Sync Status                      │
├─────────────────────────────────────┤
│                                     │
│  ── Connection ───────────────────  │
│  Status: ● Online                   │
│  Last sync: Mar 26, 08:45 AM       │
│                                     │
│  ── Queue ────────────────────────  │
│  Pending:  3 records                │
│  Failed:   0 records                │
│  Synced:  47 records (today)        │
│                                     │
│  ── Pending Items ────────────────  │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ ○ INVENTORY_MOVEMENT           │ │
│  │   Stock In · 11kg Petron · +50 │ │
│  │   Queued: 06:30 AM             │ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ ○ OUTGOING_TRANSACTION         │ │
│  │   OUT-20260326-0001 · 30 items │ │
│  │   Queued: 08:20 AM             │ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │ ○ SIGNATURE_RECORD             │ │
│  │   sig-ddd44444... · Juan       │ │
│  │   Queued: 08:18 AM             │ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │        SYNC NOW               │ │
│  └────────────────────────────────┘ │
│                                     │
│  ┌────────────────────────────────┐ │
│  │    Clear Synced Records       │ │
│  └────────────────────────────────┘ │
│                                     │
│  ── Failed (if any) ──────────────  │
│  (empty state: "No failed syncs")   │
│                                     │
└─────────────────────────────────────┘
```

---

## 25. Reversal Confirmation Dialog (Admin only)

```
┌─────────────────────────────────────┐
│                                     │
│  ┌────────────────────────────────┐ │
│  │                                │ │
│  │   ⚠ Reverse Transaction?      │ │
│  │                                │ │
│  │   OUT-20260325-0002            │ │
│  │   JR Gas Express               │ │
│  │   10 tanks                     │ │
│  │                                │ │
│  │   This will:                   │ │
│  │   • Mark transaction as VOIDED │ │
│  │   • Return 10 tanks to stock   │ │
│  │   • Create reversal records    │ │
│  │   • The original receipt       │ │
│  │     stays in the log.          │ │
│  │                                │ │
│  │   Reason (required) *          │ │
│  │   ┌────────────────────────┐   │ │
│  │   │ Customer warehouse was │   │ │
│  │   │ closed. Full load      │   │ │
│  │   │ returned to store.     │   │ │
│  │   └────────────────────────┘   │ │
│  │                                │ │
│  │  [Cancel]  [Confirm Reversal]  │ │
│  │                                │ │
│  └────────────────────────────────┘ │
│                                     │
└─────────────────────────────────────┘
```

---

## Wireflow: Outgoing Truck Transaction (end-to-end)

```
Transaction List
    │
    ├── [+ New Outgoing] (FAB)
    │
    ▼
Step 1: Select Customer ─── validation: customer selected
    │                        error: "Please select a customer"
    │ NEXT →
    ▼
Step 2: Add Items ────────── validation: ≥1 item, qty > 0, stock available
    │                        error: "Insufficient stock: 5 available, 10 requested"
    │                        error: "Add at least one item"
    │ NEXT →
    ▼
Step 3: Notes ────────────── validation: notes not blank
    │                        error: "Notes are required"
    │ NEXT →
    ▼
Step 4: Review ───────────── no validation (read-only)
    │                        [Edit] links go back to steps 1/2/3
    │ PROCEED TO SIGNATURE →
    ▼
Step 5: Sign Waiver ──────── validation: signature drawn, name filled, checkbox checked
    │                        error: "Please draw your signature"
    │                        error: "Signer name is required"
    │                        error: "You must agree to the waiver"
    │ NEXT →
    ▼
Step 6: Confirm Submit ───── final gate
    │                        [Save as Draft] → back to transaction list
    │ SUBMIT & FINALIZE
    ▼
Processing... (Room @Transaction)
    │
    ├── SUCCESS → Receipt View (locked 🔒)
    │              • share receipt
    │              • start new outgoing
    │              • back to list
    │
    └── FAILURE → Error Dialog
                   • "Insufficient stock for 11kg Petron"
                   • "Signature not found"
                   • [Go Back to Review]

At ANY step:
    • ← BACK goes to previous step (state preserved)
    • Android back button = same as ← BACK
    • If user leaves mid-flow, transaction stays as DRAFT
    • DRAFT is resumable from Transaction List
```
