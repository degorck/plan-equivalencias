# Spec Delta

## MODIFIED Requirements

### Requirement: Day selection inside the plan view

The system SHALL show one day of the prepared plan at a time in the plan view, with a selector for Monday through Sunday. Days marked as not included in the weekly plan SHALL be shown disabled and SHALL NOT be selectable. The selector SHALL start on the first included day when the view is opened, and SHALL keep the chosen day only for the current session.

#### Scenario: First included day is shown first
- **WHEN** the user opens "Ver plan" without having chosen a day in this session and Monday is included
- **THEN** the selected day is Monday and every included day is selectable in the selector

#### Scenario: Excluded Monday is skipped
- **WHEN** Monday is marked as not included and Tuesday is included, and the user opens "Ver plan" without having chosen a day in this session
- **THEN** the selected day is Tuesday and Monday's selector entry is disabled

#### Scenario: Choosing another day switches only the day shown
- **WHEN** the user selects Wednesday, an included day, in the day selector
- **THEN** the plan view shows Wednesday's prepared foods instead of the previously shown day's, without leaving the "Ver plan" destination

#### Scenario: Excluded day cannot be selected
- **WHEN** a day is marked as not included in the weekly plan and its selector entry is shown
- **THEN** the entry is disabled and activating it does not change the day shown in the plan view

#### Scenario: Shown day becomes excluded
- **WHEN** the currently shown day stops being included while the plan view is open and another day remains included
- **THEN** the plan view switches to the first included day instead of continuing to show the excluded day

#### Scenario: Included day without foods remains selectable
- **WHEN** the user selects an included day that has no selected foods with portions greater than 0
- **THEN** the plan view shows that day with the empty-day message defined for the selected day

## ADDED Requirements

### Requirement: No included days in the plan view

When no day is included in the weekly plan, the system SHALL show every day in the plan view selector disabled, SHALL display a message stating that no days are included in the plan, and SHALL NOT show day totals, meal cards, or food rows.

#### Scenario: No day included shows the no-included-days state
- **WHEN** the user opens "Ver plan" with every day marked as not included in the weekly plan
- **THEN** all seven selector entries are disabled, the view shows the no-included-days message, and no day totals, meal cards, or food rows are shown
