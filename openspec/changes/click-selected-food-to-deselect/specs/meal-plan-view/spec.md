# Spec Delta

## ADDED Requirements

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
