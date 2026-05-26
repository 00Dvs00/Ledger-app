# Khata Ledger App — PRD & SAD

## 1) Requirements & Planning (PRD)

### 1.1 Introduction

#### App Purpose
The app is a digital khata/ledger system for small shops that tracks money owed by customers, payments received, and account history. It is designed to be faster than a manual ledger book while reducing data loss, duplicate entries, and confusion caused by multiple people updating the same shop account.

#### Problem Statement
Manual khata books are:
- slow to search
- easy to misread or misplace
- difficult to keep in sync across multiple shopkeepers
- vulnerable to data loss from damage, theft, or mistakes
- prone to duplicate customer accounts when names are entered inconsistently

The app solves this by providing a fast, offline-first, collaborative, and recoverable ledger system with clear auditability.

---

### 1.2 User Personas

#### Persona 1: Shop Owner
- Creates the shop account
- Invites or removes shop members
- Needs visibility into all records
- Wants confidence that data is secure and recoverable
- Values low maintenance and simple controls

#### Persona 2: Shopkeeper / Staff Member
- Adds customer debts and payments quickly at the counter
- Needs a very fast search-and-add workflow
- May share the same device or use a different device
- Should be able to work offline and sync later

#### Persona 3: Returning Customer (indirect user)
- Not a direct app user
- Appears in the system as a customer profile
- May have repeated borrowing and repayment cycles
- Needs records to remain consistent across time even if name spelling changes

#### Persona 4: Developer / Support Admin
- Needs a clean schema and reliable sync model
- Needs audit logs for debugging and conflict resolution
- Needs safe migrations as the app evolves

---

### 1.3 Functional Requirements

#### Account and Access
- Users can create a shop account.
- The creator becomes the shop owner.
- The owner can add or remove other people from the shop account.
- Added members can perform ledger actions such as create, read, update, and archive within the shop.
- The app stores which user made each change.
- Users can sign in securely.

#### Customer Management
- Users can create a customer profile using first name and last name.
- The system supports an optional reference field, such as nickname, house number, or descriptive tag.
- The app shows live name suggestions while typing.
- The app warns about similar existing names to reduce duplicate accounts.
- Users can select an existing customer or create a new one explicitly.
- Users can archive a customer without deleting history.
- Users can merge duplicate customer accounts later if needed.

#### Ledger and Transactions
- Users can add debt entries.
- Users can add payment entries.
- Each transaction stores amount, date/time, type, note, and creator.
- The app calculates the current balance from the transaction history.
- The app shows full transaction history for each customer.
- Transactions are immutable in principle; edits should create a traceable change or reversal when possible.
- The app marks a customer as settled when the balance becomes zero.
- Settled customers remain available in historical records.

#### Search and Navigation
- Users can search customers by name or reference.
- Search results should show a compact profile preview, not just raw records.
- Search results should include current balance, status, and last updated information.
- Users can open a customer profile to see the complete ledger history.

#### Collaboration and Auditability
- The app stores who created, edited, voided, or archived each record.
- The app keeps an audit log of major actions.
- The app supports multiple shopkeepers working on the same shop account.
- The system detects conflicting edits and prevents silent overwrites.

#### Offline, Sync, and Recovery
- The app works without internet access.
- Changes are stored locally first.
- Local changes sync to the cloud when connectivity is restored.
- The app can recover from app crashes or partial writes.
- The app maintains backups and replication so records remain safe if a device fails.
- The system prevents duplicate sync operations using unique operation IDs.

#### Security
- The app can be protected with PIN or biometric lock.
- Sensitive data is stored securely on-device.
- Cloud access is restricted to authenticated shop members.
- Only authorized users can access a given shop account.

---

### 1.4 Non-Functional Requirements

#### Security
- Secure authentication for all users.
- Role-based access for owner and members.
- Encrypted transport for all network communication.
- On-device protection using Android sandboxing and optional encryption.
- Clear audit trail for sensitive changes.

#### Performance
- Customer search should feel instant for normal shop datasets.
- Transaction entry should take only a few taps.
- The app should remain responsive on mid-range Android devices.
- Sync should run in the background without blocking the UI.

#### Scalability
- The database design should support many customers and transactions per shop.
- The data model should scale from a small shop to a busier retail store.
- Cloud sync should support multiple devices for the same shop.

#### Reliability
- No single device failure should destroy ledger history.
- Transactions must survive app crashes and unexpected shutdowns.
- The app must be able to restore from backup or cloud data.
- Conflicts must be detected and handled safely.

#### Usability
- The workflow should remain faster than a manual paper ledger.
- Minimal training should be required.
- The app should be suitable for quick counter-side use.

---

### 1.5 Scope

#### MVP Scope
The first release should include:
- shop account creation
- owner-managed member access
- customer creation with first and last name
- optional reference field
- search-as-you-type with similar-name suggestions
- create new vs select existing customer flow
- add debt and payment entries
- running balance calculation from transactions
- customer profile with full history
- settled and archived states
- offline-first local database
- cloud sync
- audit log and creator attribution
- basic conflict detection
- backup and recovery strategy

#### Delayed Items
These should be postponed until after MVP validation:
- advanced analytics dashboards
- AI-based suggestions
- payment links and online collections
- WhatsApp or messaging integrations
- multi-branch support
- customer-facing portal
- barcode or QR customer lookup
- highly advanced permission hierarchies
- export/report automation beyond basic backup and history

---

## 2) Tech Stack & Architecture (SAD)

### 2.1 System Overview

The system follows an offline-first client-server model.

```text
+-------------------+        +-------------------+        +-------------------+
|   Android App     | <----> |   Supabase API    | <----> | PostgreSQL DB     |
| Kotlin + Compose  |        | Auth + Realtime   |        | Customers, Txns   |
| Room + WorkManager|        | RLS + Sync       |        | Audit Logs        |
+-------------------+        +-------------------+        +-------------------+
        |
        | local-first writes
        v
+-------------------+
| Local Room DB     |
| Offline cache     |
| Sync queue        |
+-------------------+
```

#### Interaction flow
- The app writes to local storage first.
- The local database holds customer, transaction, and sync state.
- WorkManager retries background sync when connectivity returns.
- Supabase stores cloud data and resolves access control.
- Realtime updates help keep multiple devices in sync.

---

### 2.2 Tech Stack Decision

#### Frontend
- **Kotlin**: primary Android language; stable, modern, and strongly supported.
- **Jetpack Compose**: fast UI development with a declarative model suitable for frequent screen updates.
- **Material 3**: consistent design system and accessible components.
- **ViewModel**: clear separation of UI state from business logic.
- **Coroutines + Flow**: ideal for async work, state observation, and sync streams.
- **Hilt**: dependency injection for maintainable architecture.

#### Local Storage
- **Room**: structured local database for offline-first caching and transactional storage.
- **DataStore**: lightweight storage for preferences, session flags, and sync metadata.
- **WorkManager**: reliable background sync and retry scheduling.

#### Backend / Cloud
- **Supabase**: chosen for PostgreSQL-backed relational storage, authentication, row-level security, and realtime updates.
- **Supabase Auth with Google Sign-In**: avoids phone OTP complexity and supports quick login.
- **Supabase Realtime**: helps synchronize shop data across devices.
- **Supabase RLS**: enforces shop-level access control.

#### Testing and Quality
- **JUnit 5**: unit tests for core logic.
- **MockK**: mocking dependencies in Kotlin tests.
- **Compose UI tests**: UI behavior and interaction checks.
- **Sentry**: crash reporting and error visibility.

#### Optional / Deferred
- **SQLCipher**: deferred until post-MVP if additional local database encryption is needed beyond Android sandboxing.

---

### 2.3 Data Model

#### Core entities

```text
Shop
- shop_id (PK)
- owner_user_id
- shop_name
- created_at
- status

ShopMember
- member_id (PK)
- shop_id (FK)
- user_id (FK)
- role
- added_by
- added_at

Customer
- customer_id (PK)
- shop_id (FK)
- first_name
- last_name
- reference
- status (active / settled / archived)
- settled_at
- archived_at
- created_by
- created_at
- updated_at

Transaction
- transaction_id (PK)
- customer_id (FK)
- shop_id (FK)
- type (debt / payment / void)
- amount
- note
- created_by
- created_at
- updated_by
- updated_at
- version
- is_voided

AuditLog
- audit_id (PK)
- shop_id (FK)
- actor_user_id
- action_type
- entity_type
- entity_id
- timestamp
- metadata_json

SyncOperation
- operation_id (PK)
- device_id
- shop_id (FK)
- entity_type
- entity_id
- operation_type
- payload_json
- version
- sync_status
- created_at
```

#### Relationship overview

```text
Shop 1 ---- * ShopMember
Shop 1 ---- * Customer
Shop 1 ---- * Transaction
Shop 1 ---- * AuditLog
Customer 1 ---- * Transaction
Shop 1 ---- * SyncOperation
```

#### Data rules
- Customers are identified by `customer_id`, not by name.
- Transactions are append-first and should not overwrite balances directly.
- Balance is derived from transaction totals.
- Every important action creates an audit log entry.
- Version fields are used to detect stale updates.

---

### 2.4 Security & Compliance

#### Authentication
- Use Supabase Auth with Google Sign-In.
- Sessions should be short-lived and refresh securely.
- Owner-only operations must be verified server-side.

#### Authorization
- Enforce shop-scoped access.
- Only authorized users can read or modify data for their shop.
- Owner can add or remove shop members.
- Members can perform ledger CRUD but cannot manage access.

#### Encryption
- All network traffic must use TLS.
- Sensitive local data should be protected by Android sandboxing and optional device-level encryption.
- If enabled later, local database encryption can be added with SQLCipher.

#### Data privacy
- Store only the minimum information needed for ledger operations.
- Avoid unnecessary personal data such as phone numbers unless a future requirement explicitly needs them.
- Provide visibility into who changed what and when.
- Keep a recoverable history for business accountability.

#### Audit and integrity
- Preserve historical records.
- Use immutable or append-only patterns where possible.
- Log voids and reversals rather than deleting financial history silently.

---

### 2.5 Assumptions & Constraints

#### Assumptions
- Most users have Android phones.
- Shopkeepers prefer quick manual entry over long forms.
- Internet may be intermittent, so offline usage is required.
- Multiple shop members may update the same account.
- Ledger data needs to remain visible for long periods.

#### Constraints
- The app must remain usable on mid-range devices.
- The workflow must stay faster than paper-ledger entry.
- Customer names are not guaranteed to be unique.
- Old app versions may exist on some devices, so schema evolution must be backward-compatible where possible.
- The system should tolerate crashes, network loss, and stale clients.

#### Deployment notes
- Mobile app distributed through standard Android channels.
- Backend hosted with Supabase.
- Schema changes must be versioned and migrated carefully.
- Background sync should be retry-based and idempotent.
- Monitoring should cover crashes, sync failures, and permission issues.

#### Maintenance notes
- Keep data model additive where possible.
- Use feature flags for risky releases.
- Maintain clear audit logs for troubleshooting.
- Periodically review indexes and query performance as data grows.
- Preserve backward compatibility during rollout windows.

---

## Summary
This system is designed to replace manual khata books with a fast, reliable, multi-user digital ledger. The PRD defines a practical MVP that focuses on speed, duplication control, auditability, and data safety. The SAD uses an offline-first Android architecture with Room, WorkManager, and Supabase to support collaboration, sync, and long-term reliability.

