# Proposal

## Why

The weekly plan edits (template portions, per-day food selections, disabled groups, included days) persist only in the device-local Room database and DataStore. Reinstalling the app, changing phones, or losing device data loses all of that customization, and there is currently no way to export or import it. The user wants to keep the app fully local — no accounts, cloud, or network sync — but to be able to back up the editable weekly plan to a file and restore it later from that file.

## What Changes

- Add a backup action that exports the current editable weekly plan to a single versioned JSON file written to a fixed, predictable folder in the shared Downloads area (`Download/PlanDeEquivalentes/`), with a timestamped filename announced to the user after export.
- The backup contains only the weekly-plan data editable by the user: per-day slot portions (Monday–Sunday, all meals and food groups), per-day food allocations (food and portions assigned to each slot), disabled template groups, and included days. It excludes the number of people, shopping-list checks, the SMAE catalog itself, and legacy single-food slot values.
- Add a restore action that lets the user pick a backup file, validates the whole file before touching any data, asks for explicit confirmation (showing when the backup was created), and only then replaces the current editable weekly plan with the file's contents.
- Restore is all-or-nothing: a malformed file, an unsupported format version, or any reference to a food group/food that does not exist in the current catalog (or a food assigned to a slot of a different group) is rejected with a clear error and leaves every current setting unchanged.
- Both actions live on the existing About screen; nothing is uploaded, synced, or sent anywhere, and no new network or account surface is introduced.

## Capabilities

### New Capabilities

- `plan-backup`: export and restore of the editable weekly plan as a single versioned JSON file in a fixed Downloads folder — what is included, how it is validated, and confirmation/replace semantics on restore.

### Modified Capabilities

- `meal-plan-view`: a restored plan counts as persisted user edits with the same guarantees as manual edits — it survives restart and is not overwritten by a later seed/catalog refresh.

## Impact

- Data: new backup DTO/format (version 1) plus read queries over existing Room tables (`meal_slot`, `slot_food_allocation`, catalog groups/items) and DataStore settings (`included_days`, `disabled_template_groups`). No schema migration: restore updates existing rows by their natural key (day + meal + group) instead of relying on numeric slot ids from the export device.
- UI: `AboutScreen.kt` gains a backup section (export/restore buttons, confirmation dialog, progress and success/error messages) and `strings.xml` gains the Spanish labels; `MainActivity.kt`/`MainViewModel.kt` wire the new actions through.
- Platform: no dependencies added (kotlinx-serialization JSON is already present). Writing to public Downloads uses MediaStore on API 29+ with no permission; API 26–28 requires `WRITE_EXTERNAL_STORAGE` (declared with `maxSdkVersion 28`) and a runtime permission request. Import uses the system document picker, so no storage-read permission is needed.
- Explicitly out of scope: cloud sync/accounts, automatic periodic backups, importing the SMAE catalog, merging two backups, and restoring the number of people or shopping-list checks.
