# Spec Delta

## Purpose

Show the weekly SMAE-based meal plan (Mon–Fri) so a person can see each meal's foods, portions, quantities, and macro totals calculated with the equivalents model.

## ADDED Requirements

### Requirement: Display weekly plan overview
The system SHALL display a week view listing Monday through Friday, each showing a summary of that day's macro totals.

#### Scenario: Week view shows five days
- **WHEN** the user opens the plan
- **THEN** the system shows Monday through Friday with each day's total kcal, protein, lipids, and carbohydrates

### Requirement: Display day meals and slots
The system SHALL display a day view with five meals in order (Desayuno, Almuerzo, Comida, Colación, Cena), and for each meal show its slots by food group with the selected food (or an equivalent-only placeholder), portions, calculated quantity with unit, and macros.

#### Scenario: Day view shows meals and slot details
- **WHEN** the user selects a day
- **THEN** the system shows the five meals in order and each slot's group, food name or equivalent placeholder, portions, quantity with unit, and macros

#### Scenario: Equivalent-only slot has no named food
- **WHEN** a slot has portions but no named food item
- **THEN** the system shows the slot as an equivalent (no food name) while still showing its portions, quantity/unit when available, and macros

### Requirement: Calculate quantity from portions and item portion
The system SHALL calculate a slot's quantity as portions multiplied by the selected food item's standard portion amount, and display the item's unit.

#### Scenario: Quantity uses the item's standard portion
- **WHEN** a slot has a named food item and a portions value
- **THEN** the system shows quantity equal to portions multiplied by the item's standard portion amount and shows the item's unit

### Requirement: Calculate macros from portions and group equivalent
The system SHALL calculate a slot's macros as portions multiplied by the food group's per-portion equivalent macro base (kcal, protein, lipids, carbohydrates).

#### Scenario: Macros use the group equivalent base
- **WHEN** a slot has a portions value and a food group
- **THEN** the system shows kcal, protein, lipids, and carbohydrates equal to portions multiplied by that group's per-portion equivalent base

### Requirement: Show meal and day macro totals
The system SHALL show macro totals (kcal, protein, lipids, carbohydrates) for each meal and for the day as the sum of its slots' macros.

#### Scenario: Totals sum slot macros
- **WHEN** a day is displayed
- **THEN** each meal total and the day total equal the sum of kcal, protein, lipids, and carbohydrates of the slots included in that meal or day

### Requirement: Plan is read-only in MVP
The system SHALL present the seeded plan as read-only and SHALL NOT require the user to edit foods or portions to use the plan.

#### Scenario: User can view plan without editing
- **WHEN** the user navigates the week and day views
- **THEN** the system shows plan information without requiring any edit to foods or portions

### Requirement: Show SMAE basis and non-official disclaimer
The system SHALL display an About notice stating the plan is based on the Sistema Mexicano de Alimentos Equivalentes (SMAE/IMSS), is not an official IMSS app, and does not replace guidance from a nutrition professional.

#### Scenario: Disclaimer is visible
- **WHEN** the user opens the About/info section
- **THEN** the system shows the SMAE/IMSS basis and the non-official, not-a-substitute-for-professional-guidance notice
