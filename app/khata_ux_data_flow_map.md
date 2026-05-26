# Khata Ledger App — UX Data Flow and Interaction Map

## 1) Overview

### Product Goal
The Khata Ledger App helps small shop owners and staff replace a manual ledger book with a faster, safer digital system for tracking customer dues and payments. The product must support quick counter-side entry, clear customer lookup, multi-user editing, offline operation, and safe recovery from errors or device failures.

### Target Users
- **Shop owner**: creates the shop account, manages members, and oversees all records.
- **Shopkeeper / staff member**: records debts and payments quickly during daily transactions.
- **Support/admin user**: reviews logs, resolves sync issues, and maintains the system.

### Primary Tasks / User Stories
1. **Find or create a customer quickly**
   - As a shopkeeper, I want to search for a customer by name and either select an existing profile or create a new one, so that I can avoid duplicate accounts.
2. **Record a debt or payment entry**
   - As a shopkeeper, I want to add a debt or payment to a customer’s ledger in a few taps, so that the interaction is faster than paper bookkeeping.
3. **Review a customer’s account history**
   - As a shopkeeper, I want to open a customer profile and see the running balance and transaction history, so that I can verify the account at any time.
4. **Handle shared shop access safely**
   - As a shop owner, I want to add or remove members from the shop account, so that multiple staff can work in the same ledger without losing accountability.
5. **Sync and recover records safely**
   - As a user, I want data to remain safe if the app closes, the device loses power, or the network is unavailable, so that records are not lost.

---

## 2) Data Flow Diagram (text-based)

### Core Entities
- **User**
  - `user_id`
  - `name`
  - `email`
  - `auth_provider`
  - `role_in_shop` (owner/member)
  - `status`

- **Session**
  - `session_id`
  - `user_id`
  - `device_id`
  - `shop_id`
  - `created_at`
  - `last_active_at`
  - `token_state`

- **Shop**
  - `shop_id`
  - `shop_name`
  - `owner_user_id`
  - `created_at`
  - `status`

- **Customer**
  - `customer_id`
  - `shop_id`
  - `first_name`
  - `last_name`
  - `reference` (optional)
  - `status` (`active`, `settled`, `archived`)
  - `settled_at`
  - `archived_at`
  - `created_by`
  - `updated_by`
  - `created_at`
  - `updated_at`

- **Transaction**
  - `transaction_id`
  - `shop_id`
  - `customer_id`
  - `type` (`debt`, `payment`, `void`)
  - `amount`
  - `note`
  - `created_by`
  - `updated_by`
  - `created_at`
  - `updated_at`
  - `version`
  - `is_voided`

- **AuditLog**
  - `audit_id`
  - `shop_id`
  - `actor_user_id`
  - `action_type`
  - `entity_type`
  - `entity_id`
  - `timestamp`
  - `metadata_json`

- **SyncOperation**
  - `operation_id`
  - `shop_id`
  - `device_id`
  - `entity_type`
  - `entity_id`
  - `operation_type`
  - `payload_json`
  - `version`
  - `sync_status`
  - `created_at`

- **UI State**
  - `screen_name`
  - `query_text`
  - `selected_customer_id`
  - `current_balance_view`
  - `validation_state`
  - `sync_status_view`

---

### Process Flow A — Search or Create Customer

**Entities touched:** User, Session, Customer, AuditLog, UI State

**Input**
- User types first name / last name / reference into search field.

**System actions**
1. Normalize query (trim spaces, lowercase, remove duplicate spacing).
2. Search local database first.
3. Return matching customers ordered by exact match, close match, then partial match.
4. If no exact match, show **Create New Customer** action.
5. If the user selects a result, load that customer profile.
6. If the user creates a new customer, validate required fields and save locally.
7. Log the creation event in audit log.
8. Queue the change for sync.

**Outputs**
- List of matching customer cards.
- Option to create a new customer.
- Confirmation that the customer was saved.

**Data touched at each step**
- `query_text`: validated for length and allowed characters.
- `first_name`: required.
- `last_name`: required.
- `reference`: optional, may be blank.
- `customer_id`: generated internally.
- `created_by`: current authenticated user.
- `created_at`: server or local timestamp.

**Validations**
- First name cannot be empty.
- Last name cannot be empty.
- Duplicate detection should warn on similar names.
- Do not auto-create on ambiguous matches.

**Side effects**
- Local customer record created.
- Audit log entry written.
- Sync operation queued.

---

### Process Flow B — Add Debt or Payment

**Entities touched:** User, Session, Customer, Transaction, AuditLog, SyncOperation, UI State

**Input**
- User selects a customer and enters amount.
- User chooses transaction type: debt or payment.
- Optional note may be entered.

**System actions**
1. Validate customer is active or settled and allowed for new entries.
2. Validate amount is numeric and greater than zero.
3. Create a transaction row, not a direct balance overwrite.
4. Recalculate current balance from transaction history.
5. Update customer status if balance becomes zero.
6. Write audit log.
7. Queue sync operation.
8. Show success state and updated balance.

**Outputs**
- Updated customer balance.
- New transaction visible in history.
- Optional settlement status change.

**Data touched at each step**
- `customer_id`: required.
- `type`: debt or payment.
- `amount`: positive number.
- `note`: optional.
- `version`: increment if editing an existing item.
- `updated_at`: refreshed.
- `updated_by`: current user.

**Validations**
- Amount must be valid currency input.
- Debt/payment action must be explicit.
- Prevent duplicate submission on repeated taps.
- If offline, store locally first.

**Side effects**
- Transaction created.
- Running balance changes.
- Customer may become settled.
- Audit log entry added.
- Sync queued.

---

### Process Flow C — View Customer Profile

**Entities touched:** User, Session, Customer, Transaction, AuditLog, UI State

**Input**
- User opens a customer from search results or recent list.

**System actions**
1. Load customer header details.
2. Fetch running balance.
3. Fetch full transaction history sorted by time.
4. Show status and settlement metadata.
5. Present actions: add debt, add payment, archive, edit, merge, or void.

**Outputs**
- Customer profile view.
- Ledger history.
- Summary balance and account state.

**Data touched at each step**
- `customer_id`
- `first_name`, `last_name`, `reference`
- `status`
- `settled_at`
- transaction list fields

**Validations**
- Profile must belong to current shop.
- Hidden archived customers should still remain viewable through search/history.

**Side effects**
- A read event may be logged for debugging or analytics, if enabled.

---

### Process Flow D — Manage Shop Members

**Entities touched:** User, Shop, Session, AuditLog

**Input**
- Owner opens shop settings.
- Owner adds a member by email or approved login identifier.
- Owner removes a member if needed.

**System actions**
1. Verify current user is shop owner.
2. Validate target user identity.
3. Add member to shop membership table.
4. Remove member access if requested.
5. Record action in audit log.
6. Propagate access changes to future sync/auth checks.

**Outputs**
- Member added or removed.
- Updated access list.

**Data touched at each step**
- `shop_id`
- `owner_user_id`
- `member_user_id`
- `added_by`
- `removed_by`
- `timestamp`

**Validations**
- Only owner can manage membership.
- Member count or invitation format must be valid.

**Side effects**
- Access state changes immediately.
- Audit log entry written.

---

### Process Flow E — Sync, Conflict Detection, and Recovery

**Entities touched:** SyncOperation, Transaction, Customer, AuditLog, Session, UI State

**Input**
- App becomes online after offline use.
- Background sync process runs.

**System actions**
1. Read unsynced operations from queue.
2. Send operations to backend in order.
3. Backend validates IDs and versions.
4. If operation is new, apply it.
5. If operation conflicts, mark it for resolution.
6. Return success/failure state to local client.
7. Keep local copy until acknowledgement is received.
8. Retry failed operations with backoff.

**Outputs**
- Synced state or conflict alert.
- Updated sync indicator.

**Data touched at each step**
- `operation_id`
- `version`
- `sync_status`
- `entity_type`
- `entity_id`
- `payload_json`

**Validations**
- Prevent duplicate replay using unique operation IDs.
- Compare record version before applying edit.
- Reject stale updates.

**Side effects**
- Cloud receives persisted data.
- Conflicts may require user review.
- Local sync queue shrinks after acknowledgement.

---

## 3) User Interaction Flows (step-by-step)

### Task 1: Find or Create a Customer

#### Screens / Modals
1. **Home / Search Screen**
2. **Search Suggestions Dropdown**
3. **Customer Detail Preview**
4. **Create Customer Form**
5. **Confirmation State**

#### In/Out Data
- **Input:** query text, selected suggestion, first name, last name, optional reference
- **Output:** selected customer profile or new customer record

#### Decision Points
- Does a matching customer already exist?
- Is the user choosing an existing account or creating a new one?
- Are required fields complete?

#### Success Path
1. User types a name.
2. The app displays similar matches.
3. User taps an existing customer or selects **Create New Customer**.
4. The app opens the profile or saves the new customer.
5. The app shows confirmation.

#### Error Path
- Search returns no match and user typed insufficient data.
- Required first or last name missing.
- App shows validation message and keeps user on form.

#### Edge Cases
- Two people have the same name.
- Search spelling is partial or inconsistent.
- User types while offline; local suggestions still appear.

---

### Task 2: Add Debt or Payment

#### Screens / Modals
1. **Customer Profile Screen**
2. **Quick Transaction Panel**
3. **Amount Entry Modal / Inline Field**
4. **Success Toast / Updated Profile**

#### In/Out Data
- **Input:** transaction type, amount, note
- **Output:** new transaction record and updated balance

#### Decision Points
- Is this a debt or a payment?
- Is the amount valid?
- Should the entry be saved locally because offline mode is active?

#### Success Path
1. User opens customer profile.
2. User taps **Add Debt** or **Add Payment**.
3. User enters amount and optional note.
4. App validates input.
5. App saves transaction and updates balance.
6. App shows success.

#### Error Path
- Amount is empty or non-numeric.
- Duplicate tap creates a risk of double submission; app blocks it.
- Conflict occurs during sync; app marks record for review.

#### Edge Cases
- Entry made offline and synced later.
- Same transaction submitted twice due to network retry.
- Balance becomes zero and customer becomes settled.

---

### Task 3: View Full Customer History

#### Screens / Modals
1. **Search Results List**
2. **Customer Profile Screen**
3. **Transaction History Timeline**
4. **Transaction Detail Sheet**

#### In/Out Data
- **Input:** customer selection
- **Output:** summary, history, status, and available actions

#### Decision Points
- Is the customer active, settled, or archived?
- Does the user need edit/void/archive actions?

#### Success Path
1. User selects a customer from search.
2. App loads summary balance and history.
3. User reviews ledger timeline.
4. User takes next action if needed.

#### Error Path
- History fails to load due to sync or local corruption.
- App should fall back to cached local data or show retry message.

#### Edge Cases
- Empty history for a new customer.
- Archived profile is opened from history search.
- Conflicting edits are visible in audit log.

---

### Task 4: Add or Remove Shop Members

#### Screens / Modals
1. **Shop Settings Screen**
2. **Member List Screen**
3. **Invite Member Modal**
4. **Remove Member Confirmation Modal**

#### In/Out Data
- **Input:** member identifier
- **Output:** updated access list

#### Decision Points
- Is the user the owner?
- Is the invited user valid and reachable?
- Should access be removed immediately?

#### Success Path
1. Owner opens shop settings.
2. Owner chooses add or remove member.
3. App validates identity and permissions.
4. App updates membership.
5. App records audit event.

#### Error Path
- Non-owner attempts to change membership.
- Invalid invite data.
- Network failure during invite sync.

#### Edge Cases
- Member removed while offline; local revocation must sync later.
- User is already in the shop and gets invited again.

---

### Task 5: Sync and Recover Data

#### Screens / Modals
1. **Sync Status Banner**
2. **Background Sync View**
3. **Conflict Resolution Screen**
4. **Recovery / Restore Prompt**

#### In/Out Data
- **Input:** queued operations, record versions
- **Output:** synced records or conflict review

#### Decision Points
- Is the app online?
- Is the server version newer?
- Can the app resolve automatically or must it ask the user?

#### Success Path
1. App detects internet connectivity.
2. Queue begins syncing.
3. Server accepts operations.
4. UI updates to synced state.

#### Error Path
- Version conflict.
- Server reject due to stale data.
- Local database corruption.

#### Edge Cases
- Retry after timeout.
- Duplicate operation ID is ignored safely.
- App restarts during sync and resumes from queue.

---

## 4) Screen Wireframes (low-fidelity)

### A. Home / Search Screen

```text
+------------------------------------------------------+
| Khata Ledger                                        |
| [Search customer name...]                            |
|------------------------------------------------------|
| Recent customers                                     |
| - Raj Patel     ₹1,200 due      Active               |
| - Ahmed Khan    ₹0              Settled              |
| - Nisha Shah    ₹300 due        Active                |
|------------------------------------------------------|
| [+ Add Customer]   [+ Quick Debt]   [+ Quick Payment]|
+------------------------------------------------------+
```

**Header**: app title, shop name, sync status

**Content**: search box, recent customers, quick actions

**Actions**: add customer, quick transaction, open profile

**Navigation**: bottom tabs or simple home/settings access

---

### B. Search Suggestions Dropdown

```text
+----------------------------------------+
| Raj                                   |
|----------------------------------------|
| Raj Patel      ₹500 due    Active      |
| Rajesh Patel   ₹0          Settled     |
| Raj P.         ₹120 due     Archived   |
|----------------------------------------|
| Create new customer: Raj               |
+----------------------------------------+
```

**Header**: search context

**Content**: suggested matches, create-new option

**Actions**: select result, create new

---

### C. Customer Profile Screen

```text
+------------------------------------------------------+
| Raj Patel                              [Edit] [More] |
| Status: Active                                        |
| Outstanding: ₹1,250                                   |
|------------------------------------------------------|
| [Add Debt]   [Add Payment]   [Archive]               |
|------------------------------------------------------|
| Transaction History                                   |
| +500  Milk                          25 May 10:30     |
| -200  Payment                       26 May 08:15     |
| +950  Groceries                     27 May 19:40     |
|------------------------------------------------------|
| Added by: Rahul | Last updated: Today 10:30          |
+------------------------------------------------------+
```

**Header**: customer name, actions

**Content**: summary, balance, transaction list, metadata

**Actions**: add debt/payment, edit, archive

---

### D. Add Transaction Modal

```text
+------------------------------+
| Add Debt / Payment           |
|------------------------------|
| Amount: [________]           |
| Note:   [________]           |
| Type:   (Debt) (Payment)     |
|------------------------------|
| [Cancel]        [Save]       |
+------------------------------+
```

**Header**: title

**Content**: amount, note, type selector

**Actions**: cancel, save

---

### E. Shop Settings / Member Management

```text
+------------------------------------------------------+
| Shop Settings                                        |
|------------------------------------------------------|
| Owner: Divyesh                                       |
| Members                                               |
| - Rahul (Member)                          [Remove]   |
| - Priya (Member)                          [Remove]   |
|------------------------------------------------------|
| [Invite Member]                                      |
+------------------------------------------------------+
```

**Header**: shop settings title

**Content**: owner details, member list

**Actions**: invite, remove member

---

### F. Conflict Resolution Screen

```text
+------------------------------------------------------+
| Conflict Detected                                    |
|------------------------------------------------------|
| This record was changed on another device.           |
|------------------------------------------------------|
| Local version:  ₹500                                 |
| Server version: ₹700                                 |
|------------------------------------------------------|
| [Use Server Version]   [Review Changes]   [Cancel]  |
+------------------------------------------------------+
```

**Header**: conflict title

**Content**: local vs server values

**Actions**: resolve, review, cancel

---

## 5) UI/UX Considerations

### Accessibility Notes
- Ensure every interactive element is reachable with keyboard navigation.
- Use semantic roles for inputs, buttons, dialogs, lists, and alerts.
- Provide readable focus states for every actionable component.
- Use proper labels for search fields, amount inputs, and modal controls.
- Announce errors and sync updates using accessible live regions.
- Maintain sufficient contrast for text and status chips.
- Support large text scaling without breaking layouts.

### Responsiveness and Viewport Behavior
- Mobile-first layout with compact one-handed usage in mind.
- Search and quick actions should remain visible on small screens.
- History lists should scroll independently without hiding the main balance.
- Modals should fit within narrow devices and remain dismissible.
- Tablet layouts may use two panes: customer list on the left, profile on the right.

### Branding and Tone
- Visual tone should feel practical, trustworthy, and low-friction.
- Use a clean palette with one primary action color and restrained status colors.
- Typography should be highly legible, with large enough labels for shop use.
- Avoid playful visual noise; this is a transactional utility app.
- Status language should be plain and short: Active, Settled, Archived, Syncing, Conflict.

---

## 6) Prototypes and Testing Plan

### What to click to test each flow

#### Flow 1 — Find or Create Customer
- Tap search bar.
- Type a first name or full name.
- Check whether suggestions appear.
- Tap an existing customer.
- Repeat and choose Create New.
- Confirm customer is created.

#### Flow 2 — Add Debt or Payment
- Open customer profile.
- Tap Add Debt.
- Enter amount and note.
- Save.
- Repeat with Add Payment.
- Check updated balance and history.

#### Flow 3 — View History
- Open customer from search.
- Scroll through transaction history.
- Open a transaction detail if available.
- Confirm status and timestamps are visible.

#### Flow 4 — Member Management
- Open shop settings.
- Invite a member.
- Verify access appears in member list.
- Remove a member.
- Confirm permission changes are enforced.

#### Flow 5 — Sync and Conflict
- Add a transaction offline.
- Restore connectivity.
- Confirm sync occurs.
- Simulate a second device editing the same record.
- Verify conflict handling screen appears.

### Metrics to Validate
- **Time to complete customer lookup**
  - Target: a few seconds or less.
- **Time to add a transaction**
  - Target: very low friction; ideally under 10 seconds.
- **Error rate in customer creation**
  - Measure duplicate names, missing fields, and invalid submissions.
- **Drop-off rate in transaction flow**
  - Measure where users abandon the process.
- **Conflict resolution frequency**
  - Track how often stale edits occur.
- **Sync success rate**
  - Measure acknowledged operations versus failed retries.
- **Recovery success rate**
  - Measure how often records are restored after app restart or crash.

---

## 7) Deliverables

### File Naming and Structure
Recommended file name:
- `khata_ledger_ux_data_flow_map.md`

Suggested structure:
- `01_overview`
- `02_data_flow_diagram`
- `03_user_interaction_flows`
- `04_screen_wireframes`
- `05_ui_ux_considerations`
- `06_prototypes_and_testing_plan`
- `07_deliverables`

### Additional Artifacts to Capture
- Assumptions about offline behavior
- Assumptions about member permissions
- Validation rules for name fields and amounts
- Conflict resolution policy
- Notes on sync retry behavior
- Final MVP scope boundaries
- Open questions for product and engineering review

---

## Closing Note
This UX map is intended to keep the app fast enough to replace a manual khata book while still protecting data integrity, supporting multiple shopkeepers, and allowing safe recovery in real-world conditions.

