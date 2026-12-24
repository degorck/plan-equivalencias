# Spec Delta

## ADDED Requirements

### Requirement: Read-only plan view tab

The system SHALL provide a bottom-navigation destination labeled "Ver plan" that opens a read-only view of the prepared plan. The destination SHALL be additional to the existing Plan, Compras, and Acerca de destinations, and SHALL become the selected destination while it is open.

#### Scenario: User opens the plan view from the navigation bar
- **WHEN** the user taps "Ver plan" in the bottom navigation bar from any top-level destination
- **THEN** the system shows the read-only prepared-plan view with "Ver plan" as the selected navigation destination, and the Plan, Compras, and Acerca de destinations remain available

#### Scenario: Plan view reflects saved edits without reopening the app
- **WHEN** the user changes a food assignment or template portion in the editable screens and then opens "Ver plan"
- **THEN** the plan view shows the updated selected foods and quantities from the saved plan

### Requirement: Day selection inside the plan view

The system SHALL show one day of the prepared plan at a time in the plan view, with a selector for Monday through Sunday. The selector SHALL start on Monday when the view is opened, SHALL keep the chosen day only for the current session, and SHALL allow selecting every day regardless of its per-day inclusion setting.

#### Scenario: Monday is shown first
- **WHEN** the user opens "Ver plan" without having chosen a day in this session
- **THEN** the selected day is Monday and the selector offers Monday through Sunday as selectable days

#### Scenario: Choosing another day switches only the day shown
- **WHEN** the user selects Wednesday in the day selector
- **THEN** the plan view shows Wednesday's prepared foods instead of Monday's, without leaving the "Ver plan" destination

#### Scenario: Excluded day remains viewable
- **WHEN** a day is marked as not included in the weekly plan and the user selects it in the plan view
- **THEN** the system still shows that day's selected foods in the plan view

### Requirement: Only selected foods with portions are shown

The system SHALL show, for the selected day, only rows for concrete foods whose effective assigned portions are greater than 0. Each visible row SHALL show the food name, its effective portions, its quantity with unit, and its kcal. Equivalent-only placeholders, unassigned remainders, and zero-portion rows SHALL NOT be shown.

#### Scenario: Selected foods show portions, quantity, and kcal
- **WHEN** a slot on the selected day has 1 portion assigned to a concrete food
- **THEN** the plan view shows that food with 1 portion, the quantity equal to 1 multiplied by the food's standard portion with its unit, and its kcal, under its meal and food-group heading

#### Scenario: Unassigned remainder is hidden
- **WHEN** a slot has 2 template portions with only 1 portion assigned to a concrete food
- **THEN** the plan view shows only the assigned food row for 1 portion and does not show an equivalent placeholder row for the remaining portion

#### Scenario: Split assignments each show their own row
- **WHEN** a slot's portions are split across two concrete foods with portions greater than 0
- **THEN** the plan view shows one row per food, each with its own effective portions, quantity with unit, and kcal

### Requirement: Empty groups and meals are omitted

The system SHALL show a food-group heading or a meal only when it has at least one visible food row. Within a visible meal, each heading SHALL name the food group above that group's visible rows, and the detail text of those rows SHALL NOT repeat the group name.

#### Scenario: Slot with no selected food is hidden
- **WHEN** a slot's portions are entirely unassigned, zero, or contributed only by a disabled template group
- **THEN** the plan view shows no row, group heading, or meal card for that slot

#### Scenario: Group heading separates visible rows
- **WHEN** the selected day's meal has visible foods from several food groups
- **THEN** the plan view shows a heading naming each group above that group's visible food rows, and the detail text of those rows does not repeat the group name

### Requirement: Macro presentation matches the day detail

For visible content, the system SHALL present macros exactly as the day detail does for the same day and meal: a day totals card, a per-meal macro row (kcal, protein, lipids, carbohydrates), and kcal on each visible food row. Meal and day totals SHALL equal the day detail totals for that day and meal, even when hidden unassigned remainders make visible row kcals sum to less.

#### Scenario: Totals match the day detail
- **WHEN** the user compares a day shown in the plan view with the same day in the day detail
- **THEN** the day totals, each visible meal's macro row, and each shared food row's kcal are equal in both views

#### Scenario: Totals include portions whose remainder is hidden
- **WHEN** a visible meal also has unassigned remainder portions that the plan view hides
- **THEN** the meal macro row and day totals still equal the day detail totals including that remainder, while only the assigned food rows are listed

### Requirement: Plan view has no editing affordances

The system SHALL present the plan view as read-only. Activating a visible food row SHALL NOT open the food picker or any other editing control, and the view SHALL NOT show checkboxes, portion fields, or edit actions for foods, groups, or days.

#### Scenario: Activating a row does not open the picker
- **WHEN** the user taps a visible food row in the plan view
- **THEN** no food picker or editing control opens and the stored plan assignments remain unchanged

#### Scenario: Editing stays in the existing screens
- **WHEN** the user wants to change foods or portions while looking at the prepared plan
- **THEN** those changes remain available only through the existing Plan, day detail, and "Actualizar plan" screens, not from the plan view

### Requirement: Empty day in the plan view

When the selected day has no concrete food with effective portions greater than 0, the system SHALL show an explicit empty-state message stating that the day has no selected foods, and SHALL NOT show meal cards or equivalent placeholder rows for that day.

#### Scenario: Day with nothing selected shows the empty state
- **WHEN** the user selects a day whose slots have no selected concrete foods with portions greater than 0
- **THEN** the plan view shows the no-selected-foods message for that day and shows no meal cards, group headings, or placeholder rows, while the day selector remains available to choose another day
