# Spec Delta

## MODIFIED Requirements

### Requirement: Display day meals and slots
The system SHALL display a day view with five meals in order (Desayuno, Almuerzo, Comida, Colación, Cena), and for each meal show its slots by food group with the assigned food or foods (or an equivalent-only placeholder for any unassigned remainder), portions, calculated quantities with units, and macros. The system SHALL allow the user to assign portions of a slot on that day to one or more concrete foods from the SMAE catalog items of that slot's food group, provided the total assigned portions do not exceed the slot's template portions, and SHALL display all food-group rows for each meal even when portions are 0. For a slot whose meal and food group is disabled in the template, the system SHALL show the row with portion 0 but SHALL NOT allow selecting or changing its food assignments on that day. Within each meal, the system SHALL group slots under a header naming the food group, and the rows under a header SHALL NOT repeat the group name in their detail text.

#### Scenario: Day view shows meals and slot details
- **WHEN** the user selects a day
- **THEN** the system shows the five meals in order and each slot's group, assigned food names or equivalent placeholder, portions, quantities with units, and macros

#### Scenario: Group header separates slots within a meal
- **WHEN** the user opens the day detail for a meal that contains slots from several food groups
- **THEN** the system shows a header naming each food group above that group's assigned or equivalent rows in that meal, and the detail text of those rows does not repeat the group name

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
