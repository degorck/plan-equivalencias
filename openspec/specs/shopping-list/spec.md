# shopping-list Specification

## Purpose

Produce a practical shopping list from the weekly plan by aggregating ingredient quantities across selected days and scaling them for the number of people.

## Requirements

### Requirement: Aggregate ingredients across selected days
The system SHALL generate a shopping list that aggregates quantities of the same ingredient (same food item and unit) across the days the user selects among those included in the plan. The shopping list day selection SHALL default to the days currently marked as included in the plan. Days marked as not included in the plan SHALL be shown disabled and dimmed in the carousel, SHALL NOT be selectable, and SHALL NOT contribute to the aggregated list even if the shopping selection still contains them. The days SHALL be presented in a horizontally scrollable carousel so that Sunday remains reachable when all day chips do not fit on screen. The days SHALL be labelled with the short labels L, M, Mi, J, V, S, D in Monday-to-Sunday order, in the same day-chip carousel presentation used by the plan view. The system SHALL show only ingredients whose aggregated quantity to buy is greater than 0.

#### Scenario: Same ingredient across days is summed
- **WHEN** the user generates a shopping list for days that contain the same food item with the same unit
- **THEN** the system shows a single list entry for that ingredient with quantity equal to the sum of its quantities across the selected days

#### Scenario: Default selection follows included days
- **WHEN** the user opens the shopping list and has marked specific days as included in the plan
- **THEN** the day selection defaults to those included days (all seven days when none have been changed from the default)

#### Scenario: User controls which days are included
- **WHEN** the user selects or deselects included days for the shopping list
- **THEN** the system includes only the selected included days in the aggregated list, and a day marked as not included in the plan cannot be added to the list by toggling it

#### Scenario: Sunday reachable in day carousel
- **WHEN** the user opens the shopping list on a screen where not all seven day chips fit at once
- **THEN** the system presents the days in a horizontally scrollable carousel and Sunday can be scrolled into view and selected or deselected like any other included day, without clipping it off-screen

#### Scenario: Zero-quantity ingredient is hidden
- **WHEN** an ingredient's aggregated quantity to buy is 0 for the selected days and personas
- **THEN** the system does not show that ingredient in the shopping list

#### Scenario: Short day labels are shown in the carousel
- **WHEN** the user opens the shopping list
- **THEN** the day carousel shows the chips L, M, Mi, J, V, S, D in Monday-to-Sunday order, with the same short labels and carousel presentation as the day selector in the plan view

#### Scenario: Excluded day chip is blocked and dimmed
- **WHEN** the user opens the shopping list and Tuesday is marked as not included in the plan
- **THEN** Tuesday's chip is shown disabled and dimmed, is not selected, and activating it does not add Tuesday to the shopping selection

#### Scenario: Excluded day does not contribute to the list
- **WHEN** the shopping selection still contains a day that is marked as not included in the plan
- **THEN** the aggregated list contains only ingredients from selected included days, and that excluded day's ingredients are absent from the list

#### Scenario: No included days blocks every chip
- **WHEN** the user opens the shopping list with every day marked as not included in the plan
- **THEN** every day chip is disabled, no day is effectively selected, and the list shows no ingredients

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
The system SHALL allow the user to copy or share the shopping list as plain text, including only the ingredients currently shown in the list.

#### Scenario: User shares the list
- **WHEN** the user chooses to copy or share the shopping list
- **THEN** the system provides the list content as plain text including ingredient names and quantities for the items shown

### Requirement: Aggregate split food allocations
The system SHALL aggregate shopping quantities from each selected day slot's assigned food portions: every effective assignment SHALL contribute its assigned portions multiplied by the food's standard portion amount, scaled by the `personas` multiplier and grouped by food item and unit. The unassigned equivalent remainder of a slot SHALL NOT produce an ingredient line.

#### Scenario: Split foods aggregate separately
- **WHEN** a selected day assigns 1 portion of manzana and 1 portion of fresa within a 2-portion Fruta slot
- **THEN** the shopping list includes manzana with quantity based on 1 assigned portion (summed across the selected days with their assignments) and fresa independently, each scaled by `personas`, and no ingredient line for any unassigned remainder

#### Scenario: Disabled assignments contribute zero
- **WHEN** a meal and food group is disabled in the template for selected days
- **THEN** its preserved assignments contribute zero quantity to the shopping list and the ingredient is hidden while its aggregated quantity remains 0 until the group is re-enabled and portions are set above 0
