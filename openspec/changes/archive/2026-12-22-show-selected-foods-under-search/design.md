# Design

## Context

See `proposal.md` for motivation and `specs/meal-plan-view/spec.md` for the behavior contract.

Observed current implementation:

- `FoodPickerDialog` in `DayScreen.kt` owns transient `selectedIds`, `searchQuery`, and `amounts` state, all keyed by the slot id. Selections are checked rows in a `LazyColumn`; nothing is persisted until the Distribute step's save action.
- `selectedOptions` is already derived from the loaded catalog options (`options.filter { it.id in selectedIds }`), so it is the natural source for the summary and preserves catalog order.
- The selection step currently places the search `OutlinedTextField`, an 8.dp spacer, and the bounded `LazyColumn(max = 420.dp)` directly in the dialog's `Column`.
- `TemplateScreen` already uses a non-scrolling totals card above its `LazyColumn`, establishing the project's precedent for keeping status visible instead of making it the first list row.
- The archived two-step-picker design explicitly rejected quick-add chips; this change must not revive that behavior.

Constraints: the picker is an `AlertDialog`, the food list has bounded height, and the keyboard may resize the dialog. The summary must derive from the same in-session selection state used by Continue and Distribute, without adding a second source of truth or changing save semantics.

## Goals / Non-Goals

**Goals:**

- Keep the live selected-food count and names visible immediately below the search field in the selection step.
- Make the summary follow `selectedIds` instantly for preselected, newly checked, unchecked, and search-filtered states.
- Keep the summary fixed while the options list scrolls, with bounded height and reachable names when many foods are selected.
- Leave selection, Continue/Back/Cancel, amount entry, and persistence behavior unchanged.

**Non-Goals:**

- Making summary items clickable, removable, or quick-add controls; removal stays in the checklist checkbox.
- Adding a separate screen, navigation route, or a new selection state holder.
- Showing portions in the summary; portion distribution remains the Distribute step's responsibility.
- Changing the search helper, allocation repository, database, or ViewModel APIs.
- Restricting the layout to `CEREALES`; every enabled slot picker uses it, including enabled slots with zero template portions.

## Decisions

### 1. Put the summary in the fixed dialog header

Render the count and names between the search field and the options `LazyColumn`, inside the same `Column` that currently holds both. The summary is therefore outside the scrolling list and remains directly below the search field while options scroll.

- **Alternative: `LazyColumn.stickyHeader`** — rejected. It still requires special handling for list scrolling, can overlap rows, and does not express that the summary belongs to the search header.
- **Alternative: showing selected rows first in the checklist** — rejected. They would still scroll away, duplicate rows, and change list ordering.
- The existing 420.dp list cap stays; the dialog owns overall sizing under keyboard resize.

### 2. Derive display data from `selectedOptions`

Use the already computed `selectedOptions` (loaded catalog options filtered by `selectedIds`) to produce the count and names. Do not iterate over the `Set` directly and do not introduce saved summary state.

- **Alternative: maintaining a separate selected-name list** — rejected because it could drift from `selectedIds` when rows are toggled, Back is used, or options load asynchronously.
- Catalog order is preserved, making the summary predictable and matching the checklist's order.
- Search filtering affects only `filteredOptions`; the summary continues to use `selectedOptions`.

### 3. Compact, read-only name pills with an explicit empty state

Show a count line plus a horizontally scrollable row of compact name labels. When the selection is empty, show an explicit "no foods selected" label instead of an empty row. Count text uses a plural string resource so one vs. many selections read correctly in Spanish.

- **Alternative: `FilterChip`/`InputChip` with click handling** — rejected. It would imply quick-add/remove behavior that the earlier picker design excluded and would let the summary mutate `selectedIds`.
- **Alternative: wrapping all names into multiple lines** — rejected because a long selection list would consume the dialog and shrink the food list. Horizontal scrolling keeps every name reachable while the count stays fixed.
- **Alternative: showing only the count** — rejected because the user also asked to see which foods are selected.

### 4. Extract a small testable summary composable

Keep `FoodPickerDialog` private, but extract the presentation of the count and names into a small `internal` composable that accepts the selected names. This keeps the state derivation in the dialog while allowing Compose tests to verify rendering without driving the full `DayScreen` persistence setup.

- **Alternative: making the whole dialog public/internal** — rejected because it exposes more of the screen than tests need.
- **Alternative: pure formatting helper only** — rejected because overflow, empty state, and semantics are part of the behavior being added.

## Risks / Trade-offs

- **Added header reduces vertical space for the checklist** → keep the summary to a count line plus a single horizontally scrollable row; preserve the existing list-height cap and let the dialog adjust.
- **Keyboard resize could push the summary off-screen** → the summary stays outside the scrollable list; verify with the soft keyboard open during manual testing.
- **Long food names overflow the row** → use horizontal scrolling and keep the count outside that scrolling row so the total remains visible.
- **Selected foods hidden by search are confusing** → the summary intentionally uses `selectedOptions`, not `filteredOptions`, so filtered-out selections still appear.
- **Accidental deselection from the new UI** → name labels are read-only; only checklist rows call the existing toggle logic.
- **Summary state diverges from Continue/Distribute** → all three consume `selectedIds`/`selectedOptions`; no separate persistence.

## Migration Plan

UI-only change with no data migration. Existing saved allocations and picker session behavior are unchanged. Rollback consists of removing the summary composable, its call site, and its string resources; no stored-state cleanup is needed.
