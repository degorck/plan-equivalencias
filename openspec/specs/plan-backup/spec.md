# plan-backup Specification

## Purpose

Lets the user keep the app fully local while exporting the editable weekly plan to a single backup file and later restoring it onto any installation of the app, replacing the current plan exactly.

## Requirements

### Requirement: Backup captures the editable weekly plan
The system SHALL export a backup containing the per-day slot portions for Monday–Sunday across all meals and food groups, the per-day food allocations assigned to each slot, the disabled template groups, and the included days. The backup SHALL be a versioned JSON file that identifies its format and records when it was exported and the catalog version it was made with.

#### Scenario: Current edits are captured

- **WHEN** the user has changed template portions, assigned foods to day slots, disabled a template group, and excluded a day, and then exports a backup
- **THEN** the exported file contains those exact portions, allocations, disabled groups, and day inclusions

#### Scenario: Non-plan state is excluded

- **WHEN** the number of people is not the default and some shopping-list items are checked, and the user exports a backup
- **THEN** neither the number of people nor the shopping-list checks are part of the exported plan data

### Requirement: Backup is written to a fixed Downloads folder
The system SHALL write each backup to a fixed, predictable folder in the device's shared Downloads area (`EquiMenu` subfolder) with a timestamped filename, SHALL NOT silently overwrite an earlier backup, and SHALL show the user the saved filename after a successful export. Exporting SHALL NOT require an account or network access.

#### Scenario: Repeated exports keep earlier backups

- **WHEN** the user exports a backup twice
- **THEN** both files exist in the fixed Downloads folder under different timestamped names

#### Scenario: Export failure is reported

- **WHEN** the backup cannot be written, for example because storage permission was denied on a device that requires it
- **THEN** the system shows an export error and does not present any file as saved

#### Scenario: Backup exported before the rename restores
- **WHEN** the user picks a backup file exported before the application was renamed to EquiMenu (for example, one stored in the former downloads subfolder)
- **THEN** the file is treated like any other valid backup — after confirmation, the editable weekly plan becomes the plan stored in that file

### Requirement: Restore requires explicit confirmation
The system SHALL validate a user-picked backup file before offering to apply it, SHALL describe the backup's creation date in a confirmation step that states the current plan will be replaced, and SHALL apply the backup only after the user confirms.

#### Scenario: Confirmed restore applies the backup

- **WHEN** the user picks a valid backup file and confirms the replacement
- **THEN** the editable weekly plan becomes the plan stored in that file

#### Scenario: Cancelling the confirmation changes nothing

- **WHEN** the user picks a valid backup file and cancels the confirmation step
- **THEN** the current portions, allocations, disabled groups, and included days remain unchanged

### Requirement: Invalid backups are rejected without changing data
The system SHALL reject a picked file that is not a readable backup, declares an unsupported format version, is incomplete or has duplicate slot entries, or contains invalid values such as out-of-range days or negative portions, showing a clear error and leaving all current plan data unchanged.

#### Scenario: Malformed or unsupported file is rejected

- **WHEN** the user picks a file that is not parseable backup JSON or declares a format version newer than the app supports
- **THEN** the system shows an invalid-backup error and the current plan is untouched

#### Scenario: Structurally invalid backup is rejected

- **WHEN** the user picks a backup with a missing slot entry, a duplicated slot, an unknown meal, or a negative portion
- **THEN** the system shows an invalid-backup error and the current plan is untouched

### Requirement: Restore rejects references missing from the current catalog
The system SHALL reject a backup whose food groups, disabled groups, or assigned foods do not exist in the current catalog, or whose assigned food belongs to a different food group than its slot, showing a clear error and leaving all current plan data unchanged. A differing recorded catalog version alone SHALL NOT reject a backup whose references all resolve.

#### Scenario: Unknown food reference is rejected

- **WHEN** the user picks a backup assigning a food that does not exist in the current catalog
- **THEN** the system shows an invalid-backup error and the current plan is untouched

#### Scenario: Food from another group is rejected

- **WHEN** the user picks a backup assigning a food to a slot of a different food group
- **THEN** the system shows an invalid-backup error and the current plan is untouched

#### Scenario: Different catalog version with resolvable references restores

- **WHEN** the user picks a backup recorded with another catalog version but every group and food it references exists in the current catalog in the correct groups
- **THEN** the backup is accepted as valid and can be confirmed and restored

### Requirement: Restore replaces exactly the backed-up plan state
On confirmed restore the system SHALL replace the per-day portions, food allocations, disabled template groups, and included days with the backup's values, SHALL leave the number of people, shopping-list checks, and catalog unchanged, and SHALL reflect the restored plan in the week and day views without restarting the app.

#### Scenario: Restored allocations keep their relative recency

- **WHEN** a backup contains two allocations for one slot and, after restoring it, the user lowers that slot's template portions below their total
- **THEN** the system trims first the allocation that was most recently assigned in the backup, as with allocations saved on this device

#### Scenario: Preserved allocations of a disabled group survive restore

- **WHEN** a backup has a disabled template group whose slots keep previously assigned foods at zero portions, and the user restores it
- **THEN** the group remains disabled with those foods still assigned, ready to contribute again under the existing rules if the group is re-enabled

#### Scenario: Excluded settings are untouched by restore

- **WHEN** the user restores a backup on a device with a non-default number of people and some checked shopping items
- **THEN** the number of people and the shopping-list checks keep their current device values
