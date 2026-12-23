# Spec Delta

## ADDED Requirements

### Requirement: Restored plan edits persist like manual edits

The system SHALL treat a restored weekly plan as persisted user edits: the restored portions, food allocations, disabled template groups, and included days SHALL survive an app restart and SHALL NOT be overwritten by a normal catalog or seed refresh.

#### Scenario: Restored plan survives restart

- **WHEN** the user restores a backup and relaunches the app
- **THEN** the restored portions, allocations, disabled groups, and included days are the ones shown

#### Scenario: Catalog refresh preserves a restored plan

- **WHEN** the SMAE catalog is refreshed to a newer version after a restore
- **THEN** the system keeps the restored portions, allocations, disabled groups, and included days unchanged
