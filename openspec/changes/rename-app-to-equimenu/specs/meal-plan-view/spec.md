# meal-plan-view Specification

## ADDED Requirements

### Requirement: Application name is EquiMenu
The system SHALL present the application under the name EquiMenu: the launcher label and the application-name heading shown in the About screen SHALL read EquiMenu, and neither SHALL show the former name Plan de Equivalentes.

#### Scenario: About screen shows the EquiMenu name
- **WHEN** the user opens the About screen
- **THEN** the application name shown is EquiMenu and the former name Plan de Equivalentes is not shown

#### Scenario: Launcher shows the EquiMenu name
- **WHEN** the user looks at the installed application in the launcher or system settings
- **THEN** its name is EquiMenu and not Plan de Equivalentes
