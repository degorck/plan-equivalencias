# Spec Delta

## ADDED Requirements

### Requirement: Select foods before assigning portions
The system SHALL present per-day food assignment as two steps in one picker: first selecting foods from the slot group's SMAE catalog through a searchable checklist preselecting the currently assigned foods, then distributing decimal portions among the selected foods only. Going back to selection SHALL preserve the selection and amounts entered in the same dialog session, and cancelling SHALL discard all changes.

#### Scenario: Select foods first, then distribute portions
- **WHEN** the user opens the food picker for an enabled slot, checks manzana and fresa, and continues
- **THEN** the distribute step shows amount fields only for manzana and fresa (amounts of previously assigned foods preseeded, newly selected foods at 0), and saving replaces the slot's assignments with the entered amounts

#### Scenario: Search filters the selection list
- **WHEN** the user types search text in the selection step
- **THEN** the system shows only foods of the slot's group whose name matches the text (case- and accent-insensitive substring match, for example "datil" matches "dátil seco")

#### Scenario: Continue requires a selection or a clear
- **WHEN** no food is checked and the slot has no existing assignments
- **THEN** the continue action is unavailable, while deselecting all previously assigned foods still allows continuing and saving an empty assignment (fully equivalent slot)

#### Scenario: Back preserves selection and amounts
- **WHEN** the user goes back from the distribute step to the selection step and continues again
- **THEN** the previously checked foods and the amounts already typed in this dialog session are still present

#### Scenario: Cancel discards changes
- **WHEN** the user cancels or dismisses the picker after changing the selection or amounts
- **THEN** the slot's stored assignments remain unchanged

#### Scenario: Save is blocked over the template cap
- **WHEN** the amounts entered in the distribute step total more than the slot's template portions
- **THEN** the system does not allow saving until the total fits the template portions
