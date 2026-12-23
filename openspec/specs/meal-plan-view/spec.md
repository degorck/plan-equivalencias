# meal-plan-view Specification

## Purpose

Show the weekly SMAE-based meal plan (Mon–Sun) so a person can see each meal's foods, portions, quantities, and macro totals calculated with the equivalents model, and adjust template portions and per-day food choices.

## Requirements

### Requirement: Display weekly plan overview
The system SHALL display a week view listing Monday through Sunday, each showing a summary of that day's macro totals and whether the day is included in the plan.

#### Scenario: Week view shows seven days
- **WHEN** the user opens the plan
- **THEN** the system shows Monday through Sunday in order with each day's total kcal, protein, lipids, and carbohydrates

#### Scenario: Weekend days default to empty plan
- **WHEN** the app is seeded with the default plan that only defines Monday through Friday
- **THEN** Saturday and Sunday exist with the same meal structure but contain no named foods and their portions/macros total 0 until plan editing is supported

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

### Requirement: Calculate quantity from portions and item portion
The system SHALL calculate a slot's quantity as portions multiplied by the selected food item's standard portion amount, and display the item's unit.

#### Scenario: Quantity uses the item's standard portion
- **WHEN** a slot has a named food item and a portions value
- **THEN** the system shows quantity equal to portions multiplied by the item's standard portion amount and shows the item's unit

### Requirement: Calculate macros from portions and group equivalent
The system SHALL calculate a slot's macros as portions multiplied by the food group's per-portion equivalent macro base (kcal, protein, lipids, carbohydrates).

#### Scenario: Macros use the group equivalent base
- **WHEN** a slot has a portions value and a food group
- **THEN** the system shows kcal, protein, lipids, and carbohydrates equal to portions multiplied by that group's per-portion equivalent base

### Requirement: Show meal and day macro totals
The system SHALL show macro totals (kcal, protein, lipids, carbohydrates) for each meal and for the day as the sum of its slots' macros.

#### Scenario: Totals sum slot macros
- **WHEN** a day is displayed
- **THEN** each meal total and the day total equal the sum of kcal, protein, lipids, and carbohydrates of the slots included in that meal or day

### Requirement: Plan is read-only in MVP
The system SHALL present the seeded plan as read-only and SHALL NOT require the user to edit foods or portions to use the plan.

#### Scenario: User can view plan without editing
- **WHEN** the user navigates the week and day views
- **THEN** the system shows plan information without requiring any edit to foods or portions

### Requirement: Show SMAE basis and non-official disclaimer
The system SHALL display an About notice stating the plan is based on the Sistema Mexicano de Alimentos Equivalentes (SMAE/IMSS), is not an official IMSS app, and does not replace guidance from a nutrition professional.

#### Scenario: Disclaimer is visible
- **WHEN** the user opens the About/info section
- **THEN** the system shows the SMAE/IMSS basis and the non-official, not-a-substitute-for-professional-guidance notice

### Requirement: Per-day include-in-plan toggle
The system SHALL let the user mark each day as included in or excluded from the plan via a per-day control, persist the choice locally, and reflect it in the week view. All days SHALL be included by default.

#### Scenario: All days included by default
- **WHEN** the user has not changed any day inclusion setting
- **THEN** Monday through Sunday are all marked as included in the plan

#### Scenario: User excludes a day
- **WHEN** the user turns off inclusion for a day
- **THEN** the system persists that day as not included and the week view reflects the day as not included while keeping the day visible and its details viewable

#### Scenario: Inclusion persists across restart
- **WHEN** the user changes a day's inclusion and restarts the app
- **THEN** the previously saved inclusion state for each day is restored

### Requirement: Edit meal template portions
The system SHALL provide a meal template that defines the portion value (a decimal number, minimum 0) for each food group within each of the five meals, applied to all days. Editing a template portion SHALL update that meal-and-group slot's portions on every day while preserving each day's selected concrete food.

#### Scenario: Template change applies to all days
- **WHEN** the user sets the portion for a meal and food group in the template to a new value (>= 0, decimals allowed)
- **THEN** the system stores the template portion and updates that meal-and-group slot's portions on every day, keeping each day's selected concrete food unchanged

#### Scenario: Zero portions keep the row
- **WHEN** a template portion for a meal and food group is 0
- **THEN** the slot remains present for that meal and group with portion 0 and contributes zero quantity and zero macros

### Requirement: Persist plan edits locally
The system SHALL persist template portion values, disabled template groups (meal + food group), and per-day food selections (including portions assigned to each specific food) locally on the device so they remain after restarting the app and are not overwritten by normal catalog/seed refresh.

#### Scenario: Edits survive restart
- **WHEN** the user edits template portions or selects foods and restarts the app
- **THEN** the previously saved template portions, disabled template groups, and per-day food selections are restored

#### Scenario: Catalog refresh preserves edits
- **WHEN** the SMAE catalog is refreshed to a newer version
- **THEN** the system keeps the user's template portions, disabled template groups, and per-day food selections unchanged

### Requirement: Disable meal template group
The system SHALL let the user turn a meal and food group off in the template via its checkbox (checked = off). While off, that slot's portions SHALL be 0 on every day and its template portion SHALL NOT be editable. Turning it back on SHALL make the portion editable starting at 0 without restoring the previous value, and SHALL NOT delete per-day food selections.

#### Scenario: Turning off locks portions at zero
- **WHEN** the user checks the off checkbox for a meal and food group in the template
- **THEN** the system sets that slot's portions to 0 on every day, disables editing of its template portion field, and keeps each day's previously selected concrete food unchanged but contributing zero

#### Scenario: Turning back on starts editable at zero
- **WHEN** the user unchecks a previously disabled meal and food group in the template
- **THEN** the system makes its template portion editable again with value 0 (the previous portion is not restored), keeps each day's preserved food selections, and those foods contribute again once portions are set above 0

### Requirement: Split slot portions across foods
The system SHALL let the user split a day slot's template portions across multiple concrete foods of the same group by assigning decimal portions per food. The total assigned portions SHALL NOT exceed the slot's template portions, and saving assignments SHALL replace the slot's previous assignments for that day. Any unassigned remainder SHALL remain an unnamed equivalent.

#### Scenario: Split two portions across two foods
- **WHEN** a slot's template portion is 2 (for example Fruta at Desayuno) and the user assigns 1 portion to manzana and 1 portion to fresa
- **THEN** the day view shows one row for manzana and one for fresa, each with quantity equal to 1 multiplied by that food's standard portion, the slot macros based on 2 portions, and no equivalent remainder row

#### Scenario: Assignments cannot exceed template portions
- **WHEN** the user tries to save assignments for a slot whose total exceeds the slot's template portions
- **THEN** the system does not save the assignments above the template portion limit

#### Scenario: Partial assignment leaves equivalent remainder
- **WHEN** the user assigns 1 of a slot's 2 template portions to a concrete food
- **THEN** the day view shows the assigned food row for 1 portion and an equivalent row for the remaining 1 portion

#### Scenario: Lowering template portions trims newest assignments first
- **WHEN** template portions for a meal and food group are lowered below a day's total assigned portions
- **THEN** the system reduces the most recently saved assignments first (removing an assignment that reaches 0) until the day's assigned total fits the new template portions, on every affected day

#### Scenario: Disabled group preserves assignments inactive
- **WHEN** a meal and food group with saved assignments is disabled in the template
- **THEN** the assignments are kept unchanged but contribute zero while disabled, and after re-enabling they contribute again up to the current template portions (trimmed newest-first if their total exceeds it)

#### Scenario: Existing single-food selection migrates to full assignment
- **WHEN** the app is updated for an existing slot that had one concrete food selected
- **THEN** that food becomes assigned the slot's current portions and no equivalent remainder remains for that slot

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

### Requirement: Selected foods can be deselected from the summary
The system SHALL let the user deselect a selected food by clicking or tapping its pill in the anchored selected-foods summary directly below the food search field in the selection step. Deselecting SHALL remove the food from the current picker-session selection, update the summary count and names immediately, and uncheck its checklist checkbox if that row is visible.

#### Scenario: Clicking a pill deselects a visible food
- **WHEN** the user clicks the pill of a selected food that is also visible in the checklist
- **THEN** that food is removed from the summary, the selected count decreases by one, and its checklist checkbox becomes unchecked

#### Scenario: Clicking a pill deselects a food hidden by the search filter
- **WHEN** the current search text excludes a selected food from the filtered checklist and the user clicks that food's pill in the summary
- **THEN** that food is deselected and disappears from the summary, while the search text and the filtered list are unchanged

#### Scenario: Clicking the only pill shows the empty state
- **WHEN** the user clicks the pill of the only selected food
- **THEN** the summary shows zero selected foods with no pills, as when the food is unchecked in the checklist

#### Scenario: A deselected food can be re-selected from the checklist
- **WHEN** the user deselects a food by clicking its pill and then checks its row in the checklist
- **THEN** the food returns to the summary and the count increases again

### Requirement: Pill deselection keeps picker-session semantics
Deselecting by clicking a summary pill SHALL behave exactly like unchecking the food's checklist row: it SHALL change only the in-memory picker-session selection, SHALL NOT store anything by itself, and SHALL leave Continue gating, Back preservation, amounts entered in the session, and Cancel behavior unchanged.

#### Scenario: Pill deselection alone does not save
- **WHEN** the user deselects foods by clicking their pills and then cancels the picker
- **THEN** the slot's stored assignments remain unchanged

#### Scenario: Saved assignments exclude pill-deselected foods
- **WHEN** the user deselects a food by clicking its pill, continues to the distribute step, and saves
- **THEN** the saved assignments for the slot exclude the pill-deselected food

#### Scenario: Continue gating follows pill deselection
- **WHEN** the user clicks the pills of all selected foods in a slot with no existing assignments
- **THEN** the continue action is unavailable, while deselecting all previously assigned foods by pill still allows continuing and saving an empty assignment

#### Scenario: Back preserves a pill deselection
- **WHEN** the user deselects a food by clicking its pill, continues to the distribute step, and goes back to the selection step
- **THEN** the food remains deselected in the summary and its checklist checkbox remains unchecked

#### Scenario: Re-selecting restores the amount typed in the session
- **WHEN** the user has typed an amount for a food in the distribute step, goes back, deselects it by clicking its pill, re-selects it in the checklist, and continues again
- **THEN** the amount typed earlier in the same picker session is still present for that food

### Requirement: Summary pills communicate the deselect action
Each selected-food pill SHALL be presented as an activatable control whose accessible label names both the food and the removal action (for example, "Quitar Manzana"), so the deselect action is operable and identifiable without relying on sighted pointer use alone.

#### Scenario: Assistive technology announces the removal action
- **WHEN** a user navigating by accessibility focus reaches a selected food's pill
- **THEN** the pill is activatable and its label indicates that activating it removes that named food from the selection

### Requirement: Restored plan edits persist like manual edits

The system SHALL treat a restored weekly plan as persisted user edits: the restored portions, food allocations, disabled template groups, and included days SHALL survive an app restart and SHALL NOT be overwritten by a normal catalog or seed refresh.

#### Scenario: Restored plan survives restart

- **WHEN** the user restores a backup and relaunches the app
- **THEN** the restored portions, allocations, disabled groups, and included days are the ones shown

#### Scenario: Catalog refresh preserves a restored plan

- **WHEN** the SMAE catalog is refreshed to a newer version after a restore
- **THEN** the system keeps the restored portions, allocations, disabled groups, and included days unchanged
