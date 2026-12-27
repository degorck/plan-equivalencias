# plan-backup Specification

## MODIFIED Requirements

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
