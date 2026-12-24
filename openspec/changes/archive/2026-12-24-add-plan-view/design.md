# Design

## Context

See `proposal.md` for motivation. Current state that shapes this design:

- Navigation is a bottom `NavigationBar` in `MainActivity.kt` with three top-level destinations (`week`, `shopping`, `about`) plus two pushed routes (`day/{dayIndex}`, `template`). Each top-level destination navigates with `popUpTo(Week) { inclusive = false }` and `launchSingleTop = true`.
- The weekly plan (`WeekScreen.kt`, nav label "Plan") lists Mon–Sun macro summaries; tapping a day opens `DayScreen.kt`, which renders `calcDay(...)` meals/slots/allocations, including equivalent placeholders and unassigned remainders, and makes every enabled row tappable to open the two-step food picker.
- `domain/Calculations.kt` already computes everything the new view needs: `calcDay` with per-allocation `effectivePortions`, `quantity`, and `macros`, plus slot-based meal/day totals. Disabled template groups yield effective portions of 0, and over-cap allocations are virtually trimmed newest-first.
- `MainViewModel` already exposes `slots`, `allocations`, and `disabledTemplateGroups` as flows collected in `AppScaffold` and passed to the day screen; no new data source is required.
- Shared presentation helpers already exist in the `ui` package: `DayTotalsCard` and `MacroRow` (`DayScreen.kt`), `mealLabel` (`DayScreen.kt`), and `dayName` (`WeekScreen.kt`).

## Goals / Non-Goals

**Goals:**

- Add a top-level, read-only "Ver plan" tab that renders the same day layout as the day detail, filtered to concrete foods with effective portions > 0.
- Reuse `calcDay` and the existing card/macro helpers so quantities, kcals, and totals cannot drift from the day detail.
- Stay testable with the existing Compose instrumented-test style (`DayScreenTest`).

**Non-Goals:**

- No editing from the new view: no picker, checkboxes, portion fields, or "go edit" shortcut.
- No domain, database, backup, catalog, or shopping-list changes; no new persistence for the selected day.
- No change to the weekly plan, day detail, or template screens.

## Decisions

### New top-level destination `plan-view` in the bottom bar

Add `Dest.PlanView` with route `"plan-view"` and a fourth `NavigationBarItem` between Plan and Compras, labeled `nav_plan_view` ("Ver plan") with the Material `Visibility` icon. It is selected only when its own route is current (unlike Plan, which also covers pushed day routes), and it navigates with the same `popUpTo(Week) { inclusive = false }` + `launchSingleTop` options as the other tabs. The app bar title reuses the same "Ver plan" string; like the other top-level tabs it has no back affordance.

_Alternative considered_: a button on the weekly plan or inside the day detail. Rejected because the request asks for a dedicated view reachable as its own place in the app, and a persistent tab keeps the view one tap away from any top-level screen.

_Risk noted_: four items, one with a two-word label, must fit narrow screens; the label "Ver plan" is short enough for Material's always-show-label bar, and the implementation task includes a visual check (see Risks).

### New `PlanViewScreen` composable, no ViewModel or domain changes

Create `PlanViewScreen.kt` in the `ui` package with parameters mirroring `DayScreen` minus editing callbacks: `slots`, `allocations`, `disabledTemplateGroups`. It converts the disabled-group keys to pairs exactly as `DayScreen` does and computes `remember(...) { calcDay(selectedDay, slots, allocations, disabledGroups) }`. Because `AppScaffold` already collects the ViewModel flows, edits made in the editable screens recompose here automatically.

_Alternative considered_: a `showSelectedOnly` flag on `DayScreen`. Rejected: the day screen's picker state, disabled alpha styling, and placeholder rendering would all need conditional branches, and a separate composable keeps the read-only surface provably free of edit affordances.

### In-view day selector, session-only state

The screen holds `var selectedDay by remember { mutableIntStateOf(MIN_DAY) }` (Monday = 1, from `domain.MIN_DAY`/`MAX_DAY`). A horizontally scrollable row of selectable day chips (full `dayName` labels, `testTag("plan_view_day_<index>")`) sits above the scrolling content so the day can be switched without scrolling. The state is deliberately not saved to DataStore and not `rememberSaveable`: leaving and re-entering the tab starts again on Monday, matching the "starts on Monday" spec scenario. All seven days are always offered; `includedDays` is not passed in, so the selector ignores the inclusion toggles just like the day detail does.

_Alternative considered_: defaulting to today's weekday. Rejected: the app has no today concept anywhere, and a fixed Monday default keeps behavior deterministic and testable.

### Filtering is a rendering projection of `DayCalc`, totals stay template-based

Rendering walks `day.meals` in `MEAL_ORDER` (as `calcDay` returns them) and keeps only allocations with `effectivePortions > 1e-9` — the same epsilon convention used in `Calculations.kt`. Slots with no kept allocation and meals with no kept slot are skipped entirely, so no empty group headings or meal cards appear and unassigned remainders (which `DayScreen` renders as placeholder rows) are never emitted. Disabled groups need no special casing: their effective portions are 0 and they filter out, while their preserved assignments stay stored untouched.

Totals are **not** recomputed over visible rows: the day totals card uses `day.totals` and each meal's `MacroRow` uses `meal.totals` from `calcDay`, identical to the day detail. This is the user-selected "same macros as the day screen" option; the consequence — visible row kcals may sum to less than the meal total when a remainder is hidden — is documented in the spec scenarios so it is expected behavior, not a bug.

Each visible row reuses the day detail's exact text: food name, detail `"${formatAmount(effectivePortions)} $portionsWord · ${formatAmount(quantity)} ${unit}"`, and trailing `"${formatAmount(kcal)} kcal"`, separated by `HorizontalDivider`, with the group name as a heading above its rows (including the accessibility `heading()` semantics) and no group name repeated in row details.

_Alternative considered_: computing visible-only totals. Rejected for this change because it would silently diverge from the day detail totals the user asked to keep, and would need its own domain helper and tests.

### Read-only by construction

Rows are plain `Row`s without `clickable`, and the composable receives no `loadFoods`/`onAllocationsSelected` callbacks, so there is no path from this screen to the picker or to any mutation. The empty-day branch (no visible meals) renders the selector plus a single `plan_view_empty` message ("Este día no tiene alimentos seleccionados.") and omits the totals card and meal cards, per the empty-day spec scenario.

### Strings and tests

Add two es-MX strings in `strings.xml`: `nav_plan_view` ("Ver plan", also used as the app bar title) and `plan_view_empty`. Add `PlanViewScreenTest` under `androidTest` following `DayScreenTest`/`TemplateScreenTest` fixture style (hand-built `SlotWithFood`/`AllocationWithFood` lists, as in `CalculationsTest` helpers), covering: selected food visible with portions/quantity/kcal; remainder and zero/disabled slots hidden; meal with no visible rows absent; day selector switches days and starts on Monday; empty-day message; row has no click action. No unit test is needed for filtering math because it reuses `calcDay`, which is already covered.

## Risks / Trade-offs

- [Four bottom-bar items crowd small screens] → Use the short "Ver plan" label and verify on the smallest supported width during implementation; if the label wraps, shorten the icon/label only (behavior unchanged).
- [Totals include hidden remainders, so visible kcals may not add up to the meal total] → Accepted per the selected spec option; scenarios in the delta spec state this explicitly so QA does not file it as a defect. Revisit only if users find it confusing.
- [Selector resets to Monday when the tab is re-entered] → Accepted: `remember` (not saveable/persisted) matches the spec's session-only wording and avoids new settings storage.
- [Duplicated row-rendering code vs. `DayScreen`] → Accepted for this change: sharing via extraction would touch the working day detail; the identical format strings keep both screens visually consistent, and extraction can be a later refactor.

## Migration Plan

Additive only: new route, new screen file, two strings, one test file. No schema or data migration. Rollback is removing the destination, its nav item, `PlanViewScreen.kt`, and the new strings/tests; existing routes and data are untouched.

## Open Questions

- None. Entry point, filtering rule, macro presentation, and read-only behavior were settled with the user before writing the artifacts; remaining choices (icon, route name, chip styling) do not affect the spec.
