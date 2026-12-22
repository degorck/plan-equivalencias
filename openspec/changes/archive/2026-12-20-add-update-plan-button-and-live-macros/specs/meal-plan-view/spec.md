# Spec Delta

## ADDED Requirements

### Requirement: Labeled action to update the plan

The weekly plan SHALL show a visible, text-labeled action named "Actualizar plan" that opens the portion template. The previous unlabeled pencil icon action SHALL NOT be used for this purpose.

#### Scenario: Labeled button replaces the pencil icon
- **WHEN** the user opens the weekly plan
- **THEN** the system shows a button labeled "Actualizar plan" and does not show the pencil icon action for the template

#### Scenario: Button opens the portion template
- **WHEN** the user taps "Actualizar plan"
- **THEN** the system opens the portion template screen with the current template portions

#### Scenario: Day navigation still works
- **WHEN** the user taps a day card in the weekly plan
- **THEN** the system opens that day's detail instead of the template

### Requirement: Live per-day macro totals in the portion template

The portion template SHALL keep a summary of kcal, protein, lipids, and carbohydrates for one day of the plan visible at the top while scrolling, and SHALL update it from the currently displayed portion values as soon as a valid value is entered, before that value is committed.

#### Scenario: Summary shows one day's totals
- **WHEN** the user opens the template
- **THEN** the summary shows one day's kcal, protein, lipids, and carbohydrates equal to the sum over all meal groups of each group's displayed portions multiplied by its per-portion equivalent macro base

#### Scenario: Summary updates while typing a valid portion
- **WHEN** the user changes a template portion field to another valid value greater than or equal to zero
- **THEN** the summary immediately reflects the new total for that group using the same equivalent macro base, without waiting to finish the field edit

#### Scenario: Invalid input does not change the summary
- **WHEN** the user leaves a portion field empty or enters an invalid value
- **THEN** the summary keeps the total based on the last valid value for that field

#### Scenario: Disabled group contributes zero
- **WHEN** a meal and food group is turned off in the template while it had a saved portion
- **THEN** the summary contributes zero for that group even before the change is persisted

#### Scenario: Summary stays visible while scrolling
- **WHEN** the user scrolls through the meal cards in the template
- **THEN** the macro summary remains visible at the top of the screen

#### Scenario: Summary is not scaled by people or days
- **WHEN** the plan has seven days and the shopping list is set to more than one person
- **THEN** the template summary still shows one day's totals, not the weekly total and not a total multiplied by the number of people

#### Scenario: Reopening shows saved totals
- **WHEN** the user leaves the template after committing a portion change and opens it again
- **THEN** the summary shows the saved portions with no leftover uncommitted preview
