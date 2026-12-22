# Spec Delta

## MODIFIED Requirements

### Requirement: Display day meals and slots
The system SHALL display a day view with five meals in order (Desayuno, Almuerzo, Comida, Colación, Cena), and for each meal show its slots by food group with the selected food (or an equivalent-only placeholder), portions, calculated quantity with unit, and macros. The system SHALL allow the user to select a concrete food for a slot on that day from the SMAE catalog items of that slot's food group (or leave it unnamed), and SHALL display all food-group rows for each meal even when portions are 0. For a slot whose meal and food group is disabled in the template, the system SHALL show the row with portion 0 but SHALL NOT allow selecting or changing its concrete food on that day.

#### Scenario: Day view shows meals and slot details
- **WHEN** the user selects a day
- **THEN** the system shows the five meals in order and each slot's group, food name or equivalent placeholder, portions, quantity with unit, and macros

#### Scenario: Equivalent-only slot has no named food
- **WHEN** a slot has portions but no named food item
- **THEN** the system displays the slot as an equivalent placeholder with its portions and macros but without a concrete-food quantity

#### Scenario: Choose a food from the group catalog
- **WHEN** the user selects a concrete food for a slot on a day
- **THEN** the system shows only foods from that slot's food group, saves the selection for that day-and-slot, and recalculates that slot's quantity and macros using the selected food's portion and the group's macro base

#### Scenario: Leave slot as unnamed equivalent
- **WHEN** the user clears the concrete food selection for a slot
- **THEN** the system keeps the slot as an unnamed equivalent showing its portions and macros with no concrete-food quantity

#### Scenario: Zero-portion row remains visible
- **WHEN** a slot has portion 0
- **THEN** the system still shows the slot's food-group row for that meal with zero quantity and zero macros

#### Scenario: Disabled slot cannot change food
- **WHEN** a meal and food group is disabled in the template and the user tries to change the concrete food of that slot on a day
- **THEN** the system does not allow selecting or changing the food for that slot, keeps any previously selected food unchanged, and the slot's portions, quantity, and macros remain 0

#### Scenario: Enabled zero-portion slot remains selectable
- **WHEN** a meal and food group is enabled in the template with portion 0 and the user selects a concrete food for that slot on a day
- **THEN** the system saves the food selection as usual, with quantity and macros remaining 0 until portions are set above 0

### Requirement: Persist plan edits locally
The system SHALL persist template portion values, disabled template groups (meal + food group), and per-day food selections locally on the device so they remain after restarting the app and are not overwritten by normal catalog/seed refresh.

#### Scenario: Edits survive restart
- **WHEN** the user edits template portions or selects foods and restarts the app
- **THEN** the previously saved template portions and per-day food selections are restored

#### Scenario: Catalog refresh preserves edits
- **WHEN** the SMAE catalog is refreshed to a newer version
- **THEN** the system keeps the user's template portions and per-day food selections unchanged

## ADDED Requirements

### Requirement: Disable meal template group
The system SHALL let the user turn a meal and food group off in the template via its checkbox (checked = off). While off, that slot's portions SHALL be 0 on every day and its template portion SHALL NOT be editable. Turning it back on SHALL make the portion editable starting at 0 without restoring the previous value, and SHALL NOT delete per-day food selections.

#### Scenario: Turning off locks portions at zero
- **WHEN** the user checks the off checkbox for a meal and food group in the template
- **THEN** the system sets that slot's portions to 0 on every day, disables editing of its template portion field, and keeps each day's previously selected concrete food unchanged but contributing zero

#### Scenario: Turning back on starts editable at zero
- **WHEN** the user unchecks a previously disabled meal and food group in the template
- **THEN** the system makes its template portion editable again with value 0 (the previous portion is not restored), keeps each day's preserved food selections, and those foods contribute again once portions are set above 0
