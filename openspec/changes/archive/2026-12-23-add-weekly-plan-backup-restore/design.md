# Design

## Context

See `proposal.md` for motivation and `specs/plan-backup/spec.md` (plus the `meal-plan-view` delta) for the behavior contract.

Observed current implementation:

- User-editable plan data lives in two stores: Room (`meal_slot` portions per day, `slot_food_allocation` per-day food assignments) and DataStore (`included_days`, `disabled_template_groups` encoded as `meal|groupId`); personas, catalog version, and shopping checks are separate state that this change must not touch.
- The seeded grid is 7 days × 5 meals × 9 food groups = 315 slots, and it is **not uniform**: in `seed.json` many meal+group pairs have portions Mon–Fri but 0 on Sat–Sun (verified: 20 non-uniform pairs). Editing a template portion later uniformizes all days (`updatePortionsForMealGroup`), but a fresh install's plan is per-day different, so a backup must store the materialized per-day portions to round-trip faithfully.
- Allocations are authoritative for display: `DayScreen` renders rows from allocations, and the legacy `meal_slot.foodItemId` column has no remaining writer (`updateSlotFood` has no callers) and only feeds a fallback quantity in `Calculations`. Backups therefore export allocations, not the legacy column.
- Two reachable states break naive "allocations must fit portions" validation: disabling a group zeroes portions but preserves allocations (`PlanRepository.setTemplatePortions(..., trimAllocations = false)`, covered by `PlanEditTest.disablePathPreservesAllocationsWithoutTrimming`), and re-enabling leaves portions at 0 with preserved allocations that `effectiveAllocationPortions` virtually trims newest-first. Restore must not reject or trim these states.
- `SeedImporter.seedIfNeeded()` already guarantees an existing plan is never reseeded and a newer catalog refresh leaves plan edits intact — restored data is safe once written, provided seeding has run before export/restore reads.
- The app already depends on `kotlinx-serialization-json` (used with the `SeedModels` pattern) and is manual-DI through `PlanApp` (e.g. `SeedImporter(context, db, settings)`). `minSdk` is 26, target is 36, and the manifest declares no permissions.

Constraints: the user chose a **fixed folder** (not a per-export location picker), **replace-all with confirmation** on restore, and **reject-with-clear-error** validation. The app must stay fully local.

## Goals / Non-Goals

**Goals:**

- Round-trip the editable weekly plan exactly (per-day portions including the seeded weekend pattern, allocations with their recency, disabled groups, included days) between installations.
- Validate the entire file before any write, so an invalid backup can never partially apply.
- Keep the implementation consistent with existing patterns: serialization DTOs mirroring `SeedModels`, a repository mirroring `SeedImporter`, manual DI in `PlanApp`, and About-screen UI receiving ViewModel callbacks.

**Non-Goals:**

- Exporting or restoring the SMAE catalog, personas, shopping checks, or legacy `foodItemId` values.
- Merging backups, automatic/scheduled backups, or any network transfer.
- Adding a Room schema migration or new Room entities.

## Decisions

### 1. Versioned JSON DTO with natural slot keys

New serializable models in `data/backup/` (mirroring `data/seed/SeedModels.kt`), pretty-printed:

```json
{
  "format": "plan-equivalentes-backup",
  "formatVersion": 1,
  "exportedAt": 1790000000000,
  "catalogVersion": "smae-imss-mx-v1",
  "includedDays": [1, 2, 3, 4, 5],
  "disabledTemplateGroups": [{ "meal": "Comida", "groupId": "CEREALES" }],
  "slots": [
    { "dayIndex": 1, "meal": "Desayuno", "groupId": "FRUTAS", "portions": 1.0,
      "allocations": [{ "foodItemId": "FRUTAS:manzana", "portions": 1.0, "updatedAt": 123 }] }
  ]
}
```

Slots are ordered by day, `MEAL_ORDER`, then groupId; allocations keep database order within a slot. Parsing uses a strict `Json` config (`ignoreUnknownKeys = false`, the kotlinx default) so unknown fields are malformed input, and a future format change must bump `formatVersion`.

- **Alternative: collapsed template entries (45 meal+group portions)** — rejected. Applying one template value to all days would destroy the seeded non-uniform weekend portions and change weekend totals on restore.
- **Alternative: exporting numeric slot/allocation ids** — rejected. Ids are seed/device-specific; the natural key (dayIndex + meal + groupId) is portable across installs. Allocation order plus `updatedAt` preserves newest-first tie-breaking without exporting autogen ids.
- **Alternative: ZIP/binary** — rejected; the pretty JSON is only tens of KB and stays human-inspectable.

### 2. Export reads entities directly and writes to public Downloads

A new `PlanBackupRepository(context, db, settings, seedImporter, clock)` (wired in `PlanApp`, passed to `MainViewModelFactory`) first awaits `seedImporter.seedIfNeeded()`, then reads entity-level rows via new DAO queries (`getAllSlots`, `getAllAllocations` — `SELECT *`, not the JOIN projections, so no allocation is silently dropped), settings via one-shot flow reads, and serializes the DTO.

Writing goes to the fixed shared folder `Download/PlanDeEquivalentes/` with filename `plan-semanal-yyyyMMdd-HHmmss.json`:

- **API 29+**: MediaStore Downloads collection (`RELATIVE_PATH`, `DISPLAY_NAME`, MIME `application/json`, `IS_PENDING` set during the write and cleared after; the pending row is deleted on failure). No permission needed.
- **API 26–28**: `WRITE_EXTERNAL_STORAGE` declared with `android:maxSdkVersion="28"`, requested at runtime from the About screen before export; the file is written to `Environment.getExternalStoragePublicDirectory(DIRECTORY_DOWNLOADS)/PlanDeEquivalentes/`. Denial shows the export error.
- Same-second name collisions get a numeric suffix instead of overwriting.

- **Alternative: SAF `CreateDocument` (user picks the location each time)** — rejected; the user explicitly chose a fixed, predictable folder over a file-dialog flow.
- **Alternative: app-specific external files dir** — rejected; it hides under `Android/data/…`, is deleted on uninstall, and is not the visible Downloads folder the user asked for.

### 3. Validate everything against a catalog snapshot before writing

Parsing and validation are pure functions over the DTO plus a snapshot (current groups, item id → groupId map via a new `getAllItems` query, and the expected slot grid derived from them). Any failure raises a typed backup error (malformed JSON, `format` mismatch, unsupported `formatVersion`, incomplete/invalid structure, unknown reference, inconsistent disabled group) that the UI maps to a Spanish message; nothing has been written yet.

Rules for format v1:

- `format` exact, `formatVersion == 1` (newer is "unsupported"), `exportedAt >= 0` and `catalogVersion` non-blank are required.
- `includedDays` ⊆ 1..7 with no duplicates (empty is allowed: all days excluded is reachable today).
- Each disabled entry names a valid meal and existing group, without duplicates, and every slot of a disabled meal+group has portions 0 (the invariant the disable path maintains; nonzero would corrupt day totals, which ignore the disabled flag).
- `slots` is exactly the expected grid (7 × 5 × current groups): no missing, extra, or duplicate natural keys; unknown meals/groups, out-of-range days, and negative or non-finite portions are rejected.
- Each allocation's food exists in the current catalog and belongs to the slot's group; portions are finite and > 0; no duplicate food within a slot; `updatedAt >= 0`.
- A differing `catalogVersion` is **not** by itself grounds for rejection — reference resolution against the current catalog decides (this is what lets a backup made before a catalog refresh still restore when ids are unchanged).

Deliberately **no** "allocations fit portions" check: disabled/re-enabled states legitimately exceed 0 portions with preserved allocations (see Context), and `effectiveAllocationPortions` already defines how they contribute. Trimming or rejecting them would destroy data the app itself created.

- **Alternative: apply through `PlanRepository.setSlotAllocations`/`setTemplatePortions`** — rejected. Those enforce save-time caps and uniformize portions across days, which is exactly the wrong semantics for a faithful restore.
- **Alternative: skip unknown references and restore the rest** — rejected per the user's decision; silent partial restores hide corruption.

Import reads the picked file through the system document picker (`OpenDocument`, `application/json`) with a bounded read (a few MB is far above a real backup's size), so no storage-read permission is needed on any API level.

### 4. Restore applies in one Room transaction, then one DataStore edit

After the user confirms, `PlanBackupRepository.restore(backup)`:

1. Re-checks the catalog/grid snapshot (the parsed DTO is held in the ViewModel between confirmation steps).
2. In a single `db.withTransaction`: maps each backup slot's natural key to the existing row id, updates that row's portions and clears legacy `foodItemId` to NULL (allocations are authoritative; this prevents a stale seeded single-food fallback on the target device), deletes all allocations, and inserts the backup allocations in file order with their **preserved `updatedAt`** — so newest-first trimming after restore behaves exactly as on the source device.
3. In a single DataStore `edit`: replaces `included_days` and `disabled_template_groups` (new `SettingsRepository.replacePlanSettings(...)`); personas and catalog version are never written. An empty included-days list stores an empty set under a present key, which the existing flow correctly reads as "no days included" rather than the default.

Room + DataStore cannot commit atomically together; the ordering (Room first) plus idempotent re-restore bounds the crash window to "plan portions/allocations restored, settings stale — restore the same file again". The important guarantee — an invalid file changes **nothing** — comes from Decision 3, since validation precedes all writes.

### 5. About screen owns picking/permission; ViewModel owns backup state

`AboutScreen` gains a backup card (export button, restore button, explanatory text naming the fixed folder) and receives from `MainViewModel`: busy flag, one-shot message (`Exported(fileName)` / `Restored` / `Failed(reason)` mapped to string resources in the UI), the pending-restore preview (export date for the confirmation dialog), and callbacks `exportBackup()`, `prepareRestore(uri)`, `confirmRestore()`, `cancelRestore()`, `clearBackupMessage()`. The document-picker launcher lives in `AboutScreen` (Compose activity-result APIs), and on API < 29 the permission launcher sits next to it; the repository re-checks permission before writing. Existing week/day ViewModel flows observe Room/DataStore directly, so a restore is reflected everywhere without manual refresh or restart.

- **Alternative: performing file IO inside composables** — rejected; it would bypass the repository/ViewModel pattern and make the round-trip untestable at the data layer.

## Risks / Trade-offs

- **A future catalog gains a group or removes a food** → older backups fail the strict grid/reference validation and are rejected with a clear error. Accepted for v1 (the catalog is a bundled asset tied to the recorded `catalogVersion`); a format v2 migration path remains available.
- **Hand-edited backups** → strict unknown-key and completeness rules reject most edits. Accepted: backups are app-generated artifacts; the error states the file is not a valid backup.
- **Crash between the Room commit and the DataStore edit** → plan/settings briefly diverge; mitigated by Room-first ordering and idempotent re-restore, as described in Decision 4.
- **MediaStore leftovers** → a failed write deletes its `IS_PENDING` row; a hard process kill mid-write can leave a pending entry that MediaStore eventually hides, but no corrupt "successful" backup is ever announced.
- **API 26–28 users** → export needs a runtime permission the app never needed before; denial is reported as an export error with no file presented as saved. There is no silent fallback to a hidden folder.
- **Fresh-install race** → export/restore await `seedImporter.seedIfNeeded()` first, so catalog and slot grids always exist before validation reads them.

## Migration Plan

No schema or data migration: existing installs keep their current plan untouched; the feature only adds queries (`getAllSlots`, `getAllAllocations`, `getAllItems`, `deleteAllAllocations`, per-slot restore update), one DataStore bulk-replace method, UI, and the maxSdk-capped permission declaration. Backups written by this version are plain files in Downloads and are ignored by older builds. Rollback = remove the feature code, strings, and permission declaration; exported files remain harmlessly in Downloads, and no stored-state cleanup is needed.
