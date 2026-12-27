# meal-plan-view Specification

## MODIFIED Requirements

### Requirement: Day selection inside the plan view
The system SHALL show one day of the prepared plan at a time in the plan view, with a selector for Monday through Sunday. Days marked as not included in the weekly plan SHALL be shown disabled and SHALL NOT be selectable. The selector SHALL start on the first included day when the view is opened, and SHALL keep the chosen day only for the current session. The selector SHALL label the days with the short labels L, M, Mi, J, V, S, D in Monday-to-Sunday order instead of their full day names, and SHALL present them in the same horizontally scrollable chip carousel as the shopping list.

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

#### Scenario: Short day labels are shown instead of full names
- **WHEN** the user opens "Ver plan"
- **THEN** the day selector shows the chips L, M, Mi, J, V, S, D in Monday-to-Sunday order and does not show the full day names (Lunes, Martes, Miércoles, Jueves, Viernes, Sábado, Domingo) in the selector

#### Scenario: Sunday reachable in plan view day carousel
- **WHEN** the user opens "Ver plan" on a screen where not all seven day chips fit at once
- **THEN** the system presents the days in a horizontally scrollable carousel and Sunday can be scrolled into view and selected like any other included day, without clipping it off-screen
