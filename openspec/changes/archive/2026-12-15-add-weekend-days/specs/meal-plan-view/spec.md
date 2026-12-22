# Spec Delta

## MODIFIED Requirements

### Requirement: Display weekly plan overview
The system SHALL display a week view listing Monday through Sunday, each showing a summary of that day's macro totals and whether the day is included in the plan.

#### Scenario: Week view shows seven days
- **WHEN** the user opens the plan
- **THEN** the system shows Monday through Sunday in order with each day's total kcal, protein, lipids, and carbohydrates

#### Scenario: Weekend days default to empty plan
- **WHEN** the app is seeded with the default plan that only defines Monday through Friday
- **THEN** Saturday and Sunday exist with the same meal structure but contain no named foods and their portions/macros total 0 until plan editing is supported

## ADDED Requirements

### Requirement: Per-day include-in-plan toggle
The system SHALL let the user mark each day as included in or excluded from the plan via a per-day control, persist the choice locally, and reflect it in the week view. All days SHALL be included by default.

#### Scenario: All days included by default
- **WHEN** the user has not changed any day inclusion setting
- **THEN** Monday through Sunday are all marked as included in the plan

#### Scenario: User excludes a day
- **WHEN** the user turns off inclusion for a day
- **THEN** the system persists that day as not included and the week view reflects the day as not included while keeping the day visible and its details viewable

#### Scenario: Inclusion persists across restart
- **WHEN** the user changes a day's inclusion and restarts the app
- **THEN** the previously saved inclusion state for each day is restored
