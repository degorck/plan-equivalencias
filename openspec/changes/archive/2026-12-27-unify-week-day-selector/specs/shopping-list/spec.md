# shopping-list Specification

## MODIFIED Requirements

### Requirement: Aggregate ingredients across selected days
The system SHALL generate a shopping list that aggregates quantities of the same ingredient (same food item and unit) across the days the user selects. The shopping list day selection SHALL default to the days currently marked as included in the plan. The days SHALL be presented in a horizontally scrollable carousel so that Sunday remains reachable when all day chips do not fit on screen. The days SHALL be labelled with the short labels L, M, Mi, J, V, S, D in Monday-to-Sunday order, in the same day-chip carousel presentation used by the plan view. The system SHALL show only ingredients whose aggregated quantity to buy is greater than 0.

#### Scenario: Same ingredient across days is summed
- **WHEN** the user generates a shopping list for days that contain the same food item with the same unit
- **THEN** the system shows a single list entry for that ingredient with quantity equal to the sum of its quantities across the selected days

#### Scenario: Default selection follows included days
- **WHEN** the user opens the shopping list and has marked specific days as included in the plan
- **THEN** the day selection defaults to those included days (all seven days when none have been changed from the default)

#### Scenario: User controls which days are included
- **WHEN** the user selects or deselects days for the shopping list
- **THEN** the system includes only the selected days in the aggregated list regardless of the plan inclusion toggle

#### Scenario: Sunday reachable in day carousel
- **WHEN** the user opens the shopping list on a screen where not all seven day chips fit at once
- **THEN** the system presents the days in a horizontally scrollable carousel and Sunday can be scrolled into view and selected or deselected like any other day, without clipping it off-screen

#### Scenario: Zero-quantity ingredient is hidden
- **WHEN** an ingredient's aggregated quantity to buy is 0 for the selected days and personas
- **THEN** the system does not show that ingredient in the shopping list

#### Scenario: Short day labels are shown in the carousel
- **WHEN** the user opens the shopping list
- **THEN** the day carousel shows the chips L, M, Mi, J, V, S, D in Monday-to-Sunday order, with the same short labels and carousel presentation as the day selector in the plan view
