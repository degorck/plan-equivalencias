# Spec Delta

## MODIFIED Requirements

### Requirement: Display day meals and slots
The system SHALL display a day view with five meals in order (Desayuno, Almuerzo, Comida, Colación, Cena), and for each meal show its slots by food group with the selected food (or an equivalent-only placeholder), portions, calculated quantity with unit, and macros. The system SHALL allow the user to select a concrete food for a slot on that day from the SMAE catalog items of that slot's food group (or leave it unnamed), and SHALL display all food-group rows for each meal even when portions are 0.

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

## ADDED Requirements

### Requirement: Edit meal template portions
The system SHALL provide a meal template that defines the portion value (a decimal number, minimum 0) for each food group within each of the five meals, applied to all days. Editing a template portion SHALL update that meal-and-group slot's portions on every day while preserving each day's selected concrete food.

#### Scenario: Template change applies to all days
- **WHEN** the user sets the portion for a meal and food group in the template to a new value (>= 0, decimals allowed)
- **THEN** the system stores the template portion and updates that meal-and-group slot's portions on every day, keeping each day's selected concrete food unchanged

#### Scenario: Zero portions keep the row
- **WHEN** a template portion for a meal and food group is 0
- **THEN** the slot remains present for that meal and group with portion 0 and contributes zero quantity and zero macros

### Requirement: Persist plan edits locally
The system SHALL persist template portion values and per-day food selections locally on the device so they remain after restarting the app and are not overwritten by normal catalog/seed refresh.

#### Scenario: Edits survive restart
- **WHEN** the user edits template portions or selects foods and restarts the app
- **THEN** the previously saved template portions and per-day food selections are restored

#### Scenario: Catalog refresh preserves edits
- **WHEN** the SMAE catalog is refreshed to a newer version
- **THEN** the system keeps the user's template portions and per-day food selections unchanged
