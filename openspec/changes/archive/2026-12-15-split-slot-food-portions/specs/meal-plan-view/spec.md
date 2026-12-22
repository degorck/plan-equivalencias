# Spec Delta

## MODIFIED Requirements

### Requirement: Display day meals and slots
The system SHALL display a day view with five meals in order (Desayuno, Almuerzo, Comida, Colación, Cena), and for each meal show its slots by food group with the assigned food or foods (or an equivalent-only placeholder for any unassigned remainder), portions, calculated quantities with units, and macros. The system SHALL allow the user to assign portions of a slot on that day to one or more concrete foods from the SMAE catalog items of that slot's food group, provided the total assigned portions do not exceed the slot's template portions, and SHALL display all food-group rows for each meal even when portions are 0. For a slot whose meal and food group is disabled in the template, the system SHALL show the row with portion 0 but SHALL NOT allow selecting or changing its food assignments on that day.

#### Scenario: Day view shows meals and slot details
- **WHEN** the user selects a day
- **THEN** the system shows the five meals in order and each slot's group, assigned food names or equivalent placeholder, portions, quantities with units, and macros

#### Scenario: Equivalent-only slot has no named food
- **WHEN** a slot or its unassigned remainder has portions but no named food item
- **THEN** the system displays that part as an equivalent placeholder with its portions and macros but without a concrete-food quantity

#### Scenario: Choose a food from the group catalog
- **WHEN** the user assigns portions to one or more concrete foods for a slot on a day
- **THEN** the system shows only foods from that slot's food group, saves the assignments for that day-and-slot, recalculates each assigned food's quantity as its assigned portions multiplied by the food's standard portion, and keeps the slot's macros based on its total template portions times the group's macro base

#### Scenario: Leave slot as unnamed equivalent
- **WHEN** the user leaves part or all of a slot's portions unassigned
- **THEN** the system keeps the unassigned remainder as an unnamed equivalent showing its portions and macros with no concrete-food quantity

#### Scenario: Zero-portion row remains visible
- **WHEN** a slot has portion 0
- **THEN** the system still shows the slot's food-group row for that meal with zero quantity and zero macros

#### Scenario: Disabled slot cannot change food
- **WHEN** a meal and food group is disabled in the template and the user tries to change the food assignments of that slot on a day
- **THEN** the system does not allow selecting or changing the foods for that slot, keeps any previously assigned foods unchanged, and the slot's effective portions, quantities, and macros remain 0

#### Scenario: Enabled zero-portion slot remains selectable
- **WHEN** a meal and food group is enabled in the template with portion 0
- **THEN** the system still shows the slot's group foods for selection, but any saved assignment must total 0, so the slot remains an equivalent with zero quantity and zero macros until portions are set above 0

### Requirement: Persist plan edits locally
The system SHALL persist template portion values, disabled template groups (meal + food group), and per-day food selections (including portions assigned to each specific food) locally on the device so they remain after restarting the app and are not overwritten by normal catalog/seed refresh.

#### Scenario: Edits survive restart
- **WHEN** the user edits template portions or selects foods and restarts the app
- **THEN** the previously saved template portions, disabled template groups, and per-day food selections are restored

#### Scenario: Catalog refresh preserves edits
- **WHEN** the SMAE catalog is refreshed to a newer version
- **THEN** the system keeps the user's template portions, disabled template groups, and per-day food selections unchanged

## ADDED Requirements

### Requirement: Split slot portions across foods
The system SHALL let the user split a day slot's template portions across multiple concrete foods of the same group by assigning decimal portions per food. The total assigned portions SHALL NOT exceed the slot's template portions, and saving assignments SHALL replace the slot's previous assignments for that day. Any unassigned remainder SHALL remain an unnamed equivalent.

#### Scenario: Split two portions across two foods
- **WHEN** a slot's template portion is 2 (for example Fruta at Desayuno) and the user assigns 1 portion to manzana and 1 portion to fresa
- **THEN** the day view shows one row for manzana and one for fresa, each with quantity equal to 1 multiplied by that food's standard portion, the slot macros based on 2 portions, and no equivalent remainder row

#### Scenario: Assignments cannot exceed template portions
- **WHEN** the user tries to save assignments for a slot whose total exceeds the slot's template portions
- **THEN** the system does not save the assignments above the template portion limit

#### Scenario: Partial assignment leaves equivalent remainder
- **WHEN** the user assigns 1 of a slot's 2 template portions to a concrete food
- **THEN** the day view shows the assigned food row for 1 portion and an equivalent row for the remaining 1 portion

#### Scenario: Lowering template portions trims newest assignments first
- **WHEN** template portions for a meal and food group are lowered below a day's total assigned portions
- **THEN** the system reduces the most recently saved assignments first (removing an assignment that reaches 0) until the day's assigned total fits the new template portions, on every affected day

#### Scenario: Disabled group preserves assignments inactive
- **WHEN** a meal and food group with saved assignments is disabled in the template
- **THEN** the assignments are kept unchanged but contribute zero while disabled, and after re-enabling they contribute again up to the current template portions (trimmed newest-first if their total exceeds it)

#### Scenario: Existing single-food selection migrates to full assignment
- **WHEN** the app is updated for an existing slot that had one concrete food selected
- **THEN** that food becomes assigned the slot's current portions and no equivalent remainder remains for that slot
