# Khata Ledger App — Implementation Plan

> Derived from PRD, SAD, and UX Data Flow Map.
> Organized into 8 modules with phased deliverables. MVP-critical items are marked **[MVP]**.

---

## Module Index

| # | Module | Focus |
|---|--------|-------|
| 1 | Project Foundation | Setup, architecture skeleton, CI |
| 2 | Auth & Shop Management | Sign-in, shop creation, member access |
| 3 | Local Database & Offline Core | Room schema, DAOs, offline-first writes |
| 4 | Customer Management | Search, create, duplicate detection, archive |
| 5 | Ledger & Transactions | Debt/payment entry, balance calculation, void |
| 6 | Sync & Conflict Resolution | WorkManager sync, version checks, conflict UI |
| 7 | UI & Navigation | Compose screens, state management, accessibility |
| 8 | Audit, Security & Quality | Audit log, PIN/biometric, testing, crash reporting |

---

## Module 1 — Project Foundation

**Goal:** Establish the project skeleton so all other modules can build on a stable, consistent base.

### Deliverables

| # | Deliverable | Notes | Phase |
|---|-------------|-------|-------|
| 1.1 | Android project created with Kotlin + Jetpack Compose | Minimum SDK, Compose BOM, Material 3 | **[MVP]** |
| 1.2 | Hilt dependency injection wired up | AppComponent, module structure | **[MVP]** |
| 1.3 | Coroutines + Flow dependencies configured | Scope definitions for app/VM/repo layers | **[MVP]** |
| 1.4 | Base ViewModel and repository interfaces defined | Shared pattern all modules follow | **[MVP]** |
| 1.5 | Gradle module structure defined | `:app`, `:data`, `:domain`, `:ui` separation or agreed equivalent | **[MVP]** |
| 1.6 | CI pipeline configured | Lint, unit test, and build checks on push | Post-MVP |
| 1.7 | Sentry crash reporting integrated | DSN wired, basic breadcrumbs enabled | Post-MVP |
| 1.8 | Feature flag scaffold | Simple remote-config or local flag system for risky releases | Post-MVP |

---

## Module 2 — Auth & Shop Management

**Goal:** Let users sign in securely, create a shop, and manage who has access to it.

### Deliverables

| # | Deliverable | Notes | Phase |
|---|-------------|-------|-------|
| 2.1 | Supabase project created and configured | Auth, Realtime, RLS enabled | **[MVP]** |
| 2.2 | Google Sign-In via Supabase Auth | Token exchange, session storage in DataStore | **[MVP]** |
| 2.3 | Session refresh and expiry handling | Background token refresh, logout on expiry | **[MVP]** |
| 2.4 | Shop creation flow | Name input, owner assignment, persisted to Supabase | **[MVP]** |
| 2.5 | Shop membership table and RLS policies | `ShopMember` table; owner vs member roles enforced | **[MVP]** |
| 2.6 | Invite member by email/identifier | Owner-only; sends invite and adds to membership on acceptance | **[MVP]** |
| 2.7 | Remove member | Owner-only; revokes access immediately, queued if offline | **[MVP]** |
| 2.8 | Owner-only server-side verification | Critical operations rejected if role check fails | **[MVP]** |
| 2.9 | PIN / biometric app lock | Local lock screen using BiometricPrompt | Post-MVP |

---

## Module 3 — Local Database & Offline Core

**Goal:** Provide a reliable local-first data layer that works without internet and survives crashes.

### Deliverables

| # | Deliverable | Notes | Phase |
|---|-------------|-------|-------|
| 3.1 | Room database setup | Version 1 migration strategy defined upfront | **[MVP]** |
| 3.2 | Entity definitions | `Shop`, `ShopMember`, `Customer`, `Transaction`, `AuditLog`, `SyncOperation` | **[MVP]** |
| 3.3 | DAOs for all entities | CRUD + query methods using Flow for reactive reads | **[MVP]** |
| 3.4 | Balance calculation query | Derived from transaction history, not stored directly | **[MVP]** |
| 3.5 | DataStore for preferences and session flags | Auth state, device ID, sync metadata | **[MVP]** |
| 3.6 | Sync queue write path | Every local mutation enqueues a `SyncOperation` atomically | **[MVP]** |
| 3.7 | Crash-safe write pattern | Room transactions ensure partial writes do not corrupt state | **[MVP]** |
| 3.8 | Schema migration strategy | Additive-only migrations; version-gated changes | **[MVP]** |
| 3.9 | SQLCipher local encryption | Deferred; add only if device-level encryption is insufficient | Post-MVP |

---

## Module 4 — Customer Management

**Goal:** Enable fast customer lookup and creation while preventing duplicate accounts.

### Deliverables

| # | Deliverable | Notes | Phase |
|---|-------------|-------|-------|
| 4.1 | Customer creation form | First name (required), last name (required), reference (optional) | **[MVP]** |
| 4.2 | Input validation | Empty name blocked; invalid characters flagged | **[MVP]** |
| 4.3 | Live search-as-you-type | Queries local Room DB; ordered by exact → close → partial match | **[MVP]** |
| 4.4 | Query normalization | Trim whitespace, lowercase, collapse duplicate spaces | **[MVP]** |
| 4.5 | Similar-name duplicate warning | Alert shown before creating if close match exists; user must confirm | **[MVP]** |
| 4.6 | Select existing vs create new explicit flow | No auto-creation on ambiguous match | **[MVP]** |
| 4.7 | Customer status transitions | `active` → `settled` (auto on zero balance) → `archived` (manual) | **[MVP]** |
| 4.8 | Archive without history deletion | Archived customers remain searchable in history views | **[MVP]** |
| 4.9 | Customer profile header | Name, reference, status chip, balance summary, last updated | **[MVP]** |
| 4.10 | Merge duplicate customers | Reassign transactions from one profile to another; audit logged | Post-MVP |

---

## Module 5 — Ledger & Transactions

**Goal:** Allow fast debt and payment entry, maintain accurate running balances, and support reversals.

### Deliverables

| # | Deliverable | Notes | Phase |
|---|-------------|-------|-------|
| 5.1 | Add Debt entry | Amount + optional note; type = `debt` | **[MVP]** |
| 5.2 | Add Payment entry | Amount + optional note; type = `payment` | **[MVP]** |
| 5.3 | Amount validation | Numeric only, greater than zero, formatted as currency | **[MVP]** |
| 5.4 | Idempotent submission guard | Prevent double-tap duplicate submission using local debounce or operation ID | **[MVP]** |
| 5.5 | Running balance calculation | Sum of all non-voided transactions for a customer; reactive via Flow | **[MVP]** |
| 5.6 | Auto-settle on zero balance | Customer status set to `settled` when balance hits zero | **[MVP]** |
| 5.7 | Full transaction history view | Sorted by time; shows type, amount, note, creator, timestamp | **[MVP]** |
| 5.8 | Transaction immutability principle | No silent overwrites; edits tracked via version or reversal entry | **[MVP]** |
| 5.9 | Void / reversal entry | Creates a `void` type transaction; original preserved in history | **[MVP]** |
| 5.10 | Transaction detail sheet | Tap to expand: full metadata, creator, timestamps, void status | Post-MVP |
| 5.11 | Void requiring confirmation | Confirm dialog before marking a transaction void | **[MVP]** |

---

## Module 6 — Sync & Conflict Resolution

**Goal:** Keep cloud and local data in sync reliably, handle conflicts explicitly, and recover gracefully from failures.

### Deliverables

| # | Deliverable | Notes | Phase |
|---|-------------|-------|-------|
| 6.1 | WorkManager sync job | Triggered on connectivity restore; runs in background | **[MVP]** |
| 6.2 | Sync queue processor | Reads `SyncOperation` rows in order; sends to Supabase | **[MVP]** |
| 6.3 | Idempotent operation IDs | Duplicate `operation_id` silently ignored by server | **[MVP]** |
| 6.4 | Version-based conflict detection | Compare local `version` against server before applying edit | **[MVP]** |
| 6.5 | Optimistic locking on Supabase | Server rejects stale version; returns conflict status | **[MVP]** |
| 6.6 | Retry with exponential backoff | Failed sync operations retried; not dropped | **[MVP]** |
| 6.7 | Local copy preserved until ACK | Operation row only removed after server acknowledges | **[MVP]** |
| 6.8 | Conflict resolution UI | Shows local vs server version; user picks or reviews | **[MVP]** |
| 6.9 | Supabase Realtime subscription | Listen for changes on shop data from other devices | **[MVP]** |
| 6.10 | Sync status indicator in UI | Syncing / Synced / Conflict / Offline shown in header/banner | **[MVP]** |
| 6.11 | Recovery from partial write | On app restart, detect and resume incomplete sync operations | **[MVP]** |
| 6.12 | Backup and restore strategy | Supabase as source of truth; restore local DB from cloud on new device | **[MVP]** |

---

## Module 7 — UI & Navigation

**Goal:** Build all user-facing screens using Jetpack Compose with Material 3, supporting fast counter-side usage.

### Screens & Deliverables

| # | Screen / Component | Key Interactions | Phase |
|---|-------------------|-----------------|-------|
| 7.1 | Home / Search Screen | Search bar, recent customers list, quick action buttons | **[MVP]** |
| 7.2 | Search Suggestions Dropdown | Live results, balance preview, Create New option | **[MVP]** |
| 7.3 | Create Customer Form | Name fields, reference, duplicate warning dialog | **[MVP]** |
| 7.4 | Customer Profile Screen | Balance summary, status chip, Add Debt / Add Payment / Archive actions | **[MVP]** |
| 7.5 | Transaction History List | Scrollable timeline, type color coding, timestamps | **[MVP]** |
| 7.6 | Add Transaction Modal | Amount field, note field, Debt/Payment toggle, Save/Cancel | **[MVP]** |
| 7.7 | Void Confirmation Dialog | Confirm intent before voiding a transaction | **[MVP]** |
| 7.8 | Shop Settings Screen | Owner info, member list, Invite Member, Remove Member | **[MVP]** |
| 7.9 | Invite Member Modal | Input field, validation, send invite | **[MVP]** |
| 7.10 | Conflict Resolution Screen | Local vs server value display, resolution actions | **[MVP]** |
| 7.11 | Sync Status Banner | Persistent indicator for offline / syncing / conflict states | **[MVP]** |
| 7.12 | Navigation structure | Bottom nav or top-level nav graph; back stack handling | **[MVP]** |
| 7.13 | ViewModel layer for each screen | State holders using `StateFlow`, separation from repository | **[MVP]** |
| 7.14 | Accessibility pass | Content descriptions, focus order, live regions for errors and sync updates | Post-MVP |
| 7.15 | Tablet two-pane layout | Customer list left, profile right on larger screens | Post-MVP |

---

## Module 8 — Audit, Security & Quality

**Goal:** Ensure data integrity, traceability, and production readiness.

### Deliverables

| # | Deliverable | Notes | Phase |
|---|-------------|-------|-------|
| 8.1 | Audit log writes on all major actions | Create, edit, void, archive, member add/remove logged with actor + timestamp | **[MVP]** |
| 8.2 | Creator and updater attribution on all records | `created_by`, `updated_by` populated from session user | **[MVP]** |
| 8.3 | Audit log viewable by owner | Read-only log screen in shop settings | Post-MVP |
| 8.4 | RLS policies for all Supabase tables | Shop-scoped access; members cannot access other shops | **[MVP]** |
| 8.5 | TLS enforced for all network calls | No plaintext fallback | **[MVP]** |
| 8.6 | Android sandbox as primary local protection | No unnecessary external storage writes | **[MVP]** |
| 8.7 | Minimum data principle | No phone numbers or unnecessary PII collected at MVP | **[MVP]** |
| 8.8 | Unit tests — domain logic | Balance calculation, validation rules, conflict detection, status transitions | **[MVP]** |
| 8.9 | Unit tests — sync logic | Queue processing, retry, idempotency, version conflict | **[MVP]** |
| 8.10 | Compose UI tests | Search flow, transaction entry, conflict resolution screen | Post-MVP |
| 8.11 | Sentry error tracking | Crashes, sync failures, permission errors surfaced in dashboard | Post-MVP |
| 8.12 | Index and query review | Add DB indexes on `shop_id`, `customer_id`, `sync_status` at minimum | **[MVP]** |

---

## Phased Delivery Summary

### Phase 1 — MVP

Deliver a working offline-first digital ledger that replaces a paper khata book.

Covered modules: 1 (full), 2 (items 2.1–2.8), 3 (items 3.1–3.8), 4 (items 4.1–4.9), 5 (items 5.1–5.11), 6 (full), 7 (items 7.1–7.13), 8 (items 8.1–8.2, 8.4–8.6, 8.8–8.9, 8.12)

**Exit criteria:**
- Shop can be created and members invited
- Customers can be searched, created, and archived
- Debt and payment entries work offline and sync to cloud
- Balance is always derived from transaction history
- Conflicts are detected and presented to the user
- Audit log records all major actions
- Unit tests pass for core domain and sync logic

---

### Phase 2 — Hardening & Polish

Improve reliability, accessibility, and operational visibility after MVP validation.

Covered items: 1.6, 1.7, 1.8, 2.9, 3.9, 7.14, 7.15, 8.3, 8.10, 8.11

**Exit criteria:**
- CI pipeline is green on every push
- Sentry dashboard shows crash and sync failure rates
- Accessibility pass completed
- PIN/biometric lock available
- Audit log screen available to shop owner

---

### Phase 3 — Deferred Features

Deliver only after Phase 2 is stable and validated with real users.

Covered items: 4.10 (merge duplicates), 5.10 (transaction detail sheet), 7.15 (tablet layout)

Items explicitly out of scope until further planning: analytics dashboards, AI suggestions, payment links, WhatsApp integration, multi-branch support, customer portal, barcode/QR lookup, export automation.

---

## Cross-Module Dependencies

```
Module 1 (Foundation)
    └── All other modules depend on this first

Module 2 (Auth)
    └── Module 3 needs session/device ID for DataStore
    └── Module 6 needs authenticated Supabase client
    └── Module 8 needs user ID for audit attribution

Module 3 (Local DB)
    └── Module 4, 5 write customer and transaction rows here
    └── Module 6 reads sync queue from here

Module 4 (Customers)
    └── Module 5 needs a resolved customer_id before a transaction is created
    └── Module 7 search screen depends on Module 4 repository

Module 5 (Transactions)
    └── Module 6 syncs transaction and customer records
    └── Module 7 profile and history screens depend on Module 5 repository

Module 6 (Sync)
    └── Depends on Modules 3, 4, 5 being stable before sync correctness can be tested

Module 7 (UI)
    └── Depends on ViewModels from Modules 4, 5, 6 being complete

Module 8 (Audit/Quality)
    └── Audit writes are co-located with Modules 4, 5, 2 actions
    └── Tests cover logic from Modules 3, 4, 5, 6
```

---

*Last updated based on: `khata_app_prd_sad.md` and `khata_ux_data_flow_map.md`*
