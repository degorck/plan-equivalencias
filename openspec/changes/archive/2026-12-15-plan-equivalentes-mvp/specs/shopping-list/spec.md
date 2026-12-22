# Spec Delta

## Purpose

Produce a practical shopping list from the weekly plan by aggregating ingredient quantities across selected days and scaling them for the number of people.

## ADDED Requirements

### Requirement: Aggregate ingredients across selected days
The system SHALL generate a shopping list that aggregates quantities of the same ingredient (same food item and unit) across the days the user selects.

#### Scenario: Same ingredient across days is summed
- **WHEN** the user generates a shopping list for days that contain the same food item with the same unit
- **THEN** the system shows a single list entry for that ingredient with quantity equal to the sum of its quantities across the selected days

#### Scenario: User controls which days are included
- **WHEN** the user selects or deselects days for the shopping list
- **THEN** the system includes only the selected days in the aggregated list

### Requirement: Scale shopping list by personas
The system SHALL scale aggregated ingredient quantities by a `personas` multiplier (default 2) that the user can set.

#### Scenario: Default multiplier is two
- **WHEN** the user has not changed the `personas` setting
- **THEN** the system uses a multiplier of 2 when calculating shopping list quantities

#### Scenario: Changing personas rescales quantities
- **WHEN** the user changes the `personas` multiplier
- **THEN** the system recalculates shopping list quantities using the new multiplier

### Requirement: Exclude unnamed equivalent-only slots from ingredient list
The system SHALL exclude slots that have no named food item from the ingredient shopping list.

#### Scenario: Equivalent-only slot does not produce an ingredient line
- **WHEN** a selected day contains a slot with no named food item
- **THEN** the system does not add a nameless ingredient entry for that slot to the shopping list

### Requirement: Check off shopping list items
The system SHALL allow the user to mark shopping list items as checked and keep their checked state during use.

#### Scenario: User checks an item
- **WHEN** the user marks a shopping list item as checked
- **THEN** the system shows that item as checked until the user unchecks it

### Requirement: Share or copy shopping list
The system SHALL allow the user to copy or share the shopping list as plain text.

#### Scenario: User shares the list
- **WHEN** the user chooses to copy or share the shopping list
- **THEN** the system provides the list content as plain text including ingredient names and quantities
