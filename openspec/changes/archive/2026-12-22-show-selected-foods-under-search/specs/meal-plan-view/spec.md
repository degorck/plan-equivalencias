# Spec Delta

## ADDED Requirements

### Requirement: Selected foods are summarized in the picker
The system SHALL show a live summary of the foods currently selected in the picker's food selection step directly below the food search field. The summary SHALL state how many foods are selected and list their names, including foods preselected from saved assignments and foods checked or unchecked during the current picker session.

#### Scenario: Preselected foods appear immediately
- **WHEN** the user opens a slot picker that already has saved food assignments
- **THEN** the summary shows the number of saved selected foods and their names before the user changes anything

#### Scenario: Checking and unchecking update the summary
- **WHEN** the user checks or unchecks a food in the selection list
- **THEN** the summary immediately reflects the new count and names without requiring Continue, Back, or save

#### Scenario: Empty selection is explicit
- **WHEN** the user unchecks all foods in a slot that previously had assignments
- **THEN** the summary shows zero selected foods and no food names

#### Scenario: The summary does not save anything by itself
- **WHEN** the summary appears or changes while the user is selecting foods
- **THEN** the slot's stored assignments remain unchanged until the user completes the existing save action

### Requirement: Selection summary stays anchored below search
The system SHALL keep the selected-food summary directly below the food search field while the food list is scrolled or filtered. The summary SHALL stay compact enough to leave the food list usable, and when not all selected names fit, every selected name SHALL remain reachable without moving the summary away from the search field.

#### Scenario: Scrolling the food list keeps the summary visible
- **WHEN** the user scrolls the selection list to reach foods farther down
- **THEN** the selected-food count and names remain visible directly below the search field

#### Scenario: Filtering does not hide selected foods from the summary
- **WHEN** the user types search text that excludes a selected food from the filtered list
- **THEN** that food still appears in the anchored summary and the count still includes it

#### Scenario: Many selected foods remain reachable
- **WHEN** the number or length of selected food names exceeds the space beside the count
- **THEN** the summary keeps the count visible and all selected names remain reachable without pushing the summary out of its position below the search field
