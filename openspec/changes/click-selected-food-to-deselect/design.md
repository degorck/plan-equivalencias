# Design

## Context

See `proposal.md` for motivation and `specs/meal-plan-view/spec.md` for the behavior contract.

Observed current implementation:

- `SelectedFoodsSummary` in `DayScreen.kt` is an `internal` composable taking `foodNames: List<String>`. It renders the selected count line plus a horizontally scrollable `Row` of compact `Surface` pills (`testTag("selected_food_pill_$name")`, `secondaryContainer`/`labelSmall`), with an explicit empty state. The pills have no click handling.
- Its only call site is `FoodPickerDialog`'s `PickerStep.Select`, directly below the search `OutlinedTextField` and above the checklist: `SelectedFoodsSummary(foodNames = selectedOptions.map { it.name })`, where `selectedOptions = options.filter { it.id in selectedIds }`. The ids are discarded at this boundary.
- `FoodPickerDialog` owns the in-session `selectedIds` (preseeded from `slot.allocations`, keyed by slot id), `searchQuery`, and `amounts`. The checklist row toggle (`selectedIds = if (selected) selectedIds - item.id else selectedIds + item.id`, `Role.Checkbox`) is the only selection mutator; it does not touch `amounts` or `searchQuery` on uncheck, so re-checking a food in the same session restores its typed amount. `canContinue`, `entries`, `assignedTotal`, `valid`, and `selectedOptions` are all derived from `selectedIds`, so any code path that removes an id from `selectedIds` inherits Continue gating, Distribute contents, and Back preservation for free.
- The archived `show-selected-foods-under-search` design deliberately made these pills read-only and rejected clickable chips because removal was out of scope then. This change intentionally supersedes that decision for deselection only: summary pills only ever contain already-selected foods, so a pill click can only remove — it cannot revive the quick-add behavior the two-step picker design excluded.
- `material-icons-extended` is already a dependency (`Icons.Filled.*` used in `MainActivity`/`TemplateScreen`), and the summary strings (`no_selected_foods`, `selected_foods_count`) already exist in `strings.xml`.

Constraints: the summary must stay anchored below the search field, compact, and horizontally scrollable; the dialog has bounded height and resizes with the keyboard; no stored assignment may change before the existing Save.

## Goals / Non-Goals

**Goals:**

- Clicking/tapping a selected food's pill in the selection-step summary deselects exactly that food, with immediate summary/checkbox/Continue updates.
- Pill deselection works for foods hidden by the current search filter or scrolled out of the checklist.
- Pill deselection is semantically identical to unchecking the checklist row, including preserved session amounts and session-only persistence.

**Non-Goals:**

- Quick-add from the summary (pills exist only for selected foods), or any action in the Distribute step (amount rows stay as they are).
- Confirmation dialogs, undo snackbars, or a "clear all" action.
- Changes to search matching, the ViewModel, repository, database, or saved-allocation semantics.

## Decisions

### 1. Pass ids with names to the summary, plus a remove-only callback

Change `SelectedFoodsSummary` to accept the selected foods as id–name pairs in catalog order (`selectedOptions.map { it.id to it.name }`) and an `onDeselectFood: (String) -> Unit` callback that receives the food id. The dialog wires it as `onDeselectFood = { selectedIds = selectedIds - it }` — the exact same mutation as unchecking a checklist row.

- **Alternative: pass `List<FoodItemEntity>`** — rejected: it couples the small presentation composable (and its tests) to the Room entity when it only needs id and name; the previous change extracted it precisely to accept plain display data.
- **Alternative: pass names and look the id up by name in the dialog** — rejected: names are display text, not keys (the entity has no unique constraint on name per group), so a lookup can deselect the wrong or no food.
- **Alternative: a dedicated summary-item data class** — rejected as overkill for a single call site; the codebase already uses `Pair` for id-bearing picker data (`onSave: (List<Pair<String, Double>>) -> Unit`).

### 2. Remove from `selectedIds` only — do not clear amounts or search text

The callback removes only the id from `selectedIds`; it must not delete the food's entry from `amounts` and must not touch `searchQuery`. This makes pill deselection indistinguishable from checklist unchecking: a food re-selected later in the same session (via its checkbox) restores the amount typed earlier, Back/Continue round-trips preserve the deselection, and deselecting a filter-hidden food leaves the user's typed search intact.

- **Alternative: a distinct "remove food" operation that also clears its amount** — rejected: it would make the two deselect paths diverge (spec: "Re-selecting restores the amount typed in the session") and add state logic for no user benefit.
- **Alternative: toggle (`selectedIds +/- id`) in the summary** — rejected: pills only render selected foods, so the summary path is remove-only by construction; a toggle API would invite accidentally re-adding from a stale render.

### 3. Keep the compact pill, make the whole pill clickable with a trailing close affordance

Keep the existing `Surface` pill visuals (shape, `secondaryContainer`, `labelSmall`, padding, horizontally scrollable row, count outside the row) so the anchored layout from `show-selected-foods-under-search` does not regress. Make the entire pill the tap target (the request is to click the food itself, not only a small icon), using the clickable `Surface` variant so ripple feedback marks it as tappable, and append a small trailing `Icons.Filled.Close` glyph after the name as the visual affordance that the pill removes the food. The pill carries merged semantics with a content description / click label from a new string resource (e.g. `remove_selected_food` = "Quitar %1$s"); the decorative close icon itself has no separate content description.

- **Alternative: Material3 `InputChip` with a trailing close icon** — rejected: its default chip height and styling are larger/heavier than the current label pills, in a dialog where vertical space above the keyboard-expanding checklist is already tight (documented risk of the previous change). The custom pill preserves the established compact look with the same semantics.
- **Alternative: clickable pill with no visual change** — rejected: nothing would signal removability to users who did not ask for this feature; the trailing × is the standard removable-chip affordance and costs only a little pill width inside the already-scrollable row.
- **Alternative: only the × icon clickable** — rejected: a tiny target inside a horizontally scrolling row is hard to hit; the user explicitly wants to click the food name/pill.
- Pill `testTag` changes from the food name to the food id (`selected_food_pill_<id>`) so tags stay unique and callback-correct even if two foods in a group share a display name; no existing test depends on the name-based tag.

### 4. No confirmation step

A pill click deselects immediately, with no dialog or undo affordance. Deselection is in-session only and trivially reversible (re-check the row; Cancel discards everything; nothing is stored before Save), so friction would defeat the purpose of the shortcut.

- **Alternative: confirm-before-remove** — rejected: it adds a dialog per deselection, breaking the direct-manipulation flow the summary exists to provide.

## Risks / Trade-offs

- **Accidental tap while horizontally scrolling the pill row** → Compose cancels a click once the gesture becomes a scroll drag, so swiping across pills scrolls instead of deselecting; and any accidental deselect is reversible in-session (re-check the row) and never persists before Save.
- **Discoverability / changed affordance** → trailing close glyph plus ripple from the clickable surface; assistive label ("Quitar <alimento>") covers non-visual identification.
- **Selected food hidden by search is removed without seeing its checkbox change** → intended: the summary count/names update immediately, which is the feedback; the checkbox reflects the same `selectedIds` when the filter is cleared.
- **Wider pills (name + icon) in a tight dialog** → the row already scrolls horizontally with the count kept outside it; list-height cap and anchored position are unchanged.
- **Summary state diverges from Continue/Distribute** → impossible by construction: pill, checkbox, `canContinue`, and `entries` all consume the single `selectedIds` state.

## Migration Plan

UI-only change with no data migration. Existing saved allocations and picker session behavior are unchanged. Rollback consists of reverting the `SelectedFoodsSummary` signature/pill rendering, its call site, and the new string resource; no stored-state cleanup is needed.
