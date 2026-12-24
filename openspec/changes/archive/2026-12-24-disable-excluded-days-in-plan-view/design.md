# Design

## Context

See `proposal.md` for motivation. Current state that shapes this approach:

- `PlanViewScreen.kt` (from `add-plan-view`, implemented but not yet archived) keeps `selectedDay` in `remember { mutableIntStateOf(MIN_DAY) }`, renders all seven `FilterChip`s enabled, and has no access to inclusion state; its delta spec even asserts an excluded day "remains viewable".
- `MainActivity.kt` already collects `includedDays` from `MainViewModel` (`SettingsRepository.includedDays`, defaulting to all seven days before the stored value emits) and passes it to `WeekScreen` and `ShoppingScreen`.
- `PlanViewScreenTest` fixtures currently call the screen without any inclusion argument and assert Monday-first display.

## Goals / Non-Goals

**Goals:**

- Make the plan view selector respect the same per-day inclusion setting the weekly plan uses, with disabled (visible but unselectable) chips for excluded days.
- Handle the excluded-Monday start, a shown day becoming excluded, and the no-days-included case without extra navigation state.

**Non-Goals:**

- No change to the weekly plan inclusion toggle, its dimming, the day detail, or the shopping list.
- No new persistence: the chosen day remains session-only, and inclusion stays owned by the existing settings flow.

## Decisions

### Pass `includedDays` into `PlanViewScreen` and derive the effective day

Add a required `includedDays: Set<Int>` parameter, wired in `MainActivity` from the already-collected state. Keep the existing session `selectedDay` state, but compute the day actually shown as:

```kotlin
val effectiveDay = selectedDay.takeIf { it in includedDays } ?: includedDays.minOrNull()
```

Chips use `selected = effectiveDay == dayIndex` and `enabled = dayIndex in includedDays`; content is computed with `calcDay(effectiveDay, ...)` only when `effectiveDay != null`. Derivation (instead of initializing or correcting `selectedDay`) handles all cases uniformly: re-entering with Monday excluded shows the first included day, a live inclusion change moves off a newly excluded day, and the transient all-included initial flow value simply derives Monday until the stored set emits.

_Alternative considered_: a `LaunchedEffect` that rewrites `selectedDay` when it falls outside the included set. Rejected: it adds a state-write effect and a possible intermediate frame showing the excluded day, for no benefit over a pure derivation.

_Alternative considered_: removing excluded chips from the selector. Rejected because the request asks to disable those days, and keeping visible disabled chips communicates that the days exist but are not planned.

### Disabled chips keep their tags and labels

Excluded days use `FilterChip(enabled = false)`, which provides Material disabled styling and disabled semantics while keeping the existing `plan_view_day_<index>` test tags and full day-name labels. Tests assert the not-enabled state and that the shown day does not change, rather than attempting a click on a node with no click action.

### No-included-days is its own content branch, checked first

When `effectiveDay == null` (the included set is empty), the content area shows a new string `plan_view_no_included_days` ("Ningún día está incluido en el plan.") with test tag `plan_view_no_included`, and no totals or meal cards. This branch precedes the existing empty-day branch, which remains for an *included* day with no selected foods. The two messages stay distinct so "not planned" is never confused with "included but nothing chosen".

### Sequence after `add-plan-view` archive

This change's delta MODIFIES the "Day selection inside the plan view" requirement introduced by `add-plan-view`. That change is implemented (8/8) but not archived, so its requirement does not exist in the main spec yet. Implementation of this change should start only after `add-plan-view` is archived, which syncs that requirement into `openspec/specs/meal-plan-view/spec.md` with the exact text this delta's MODIFIED block copies and updates. The MODIFIED block in this change was written against that post-archive text and its "Excluded day remains viewable" scenario is replaced, not kept alongside.

## Risks / Trade-offs

- [Transient all-included default before the stored set emits could briefly show Monday] → Same pattern as the existing weekly/shopping screens using the same flow; the derived day corrects itself on emission with no extra state.
- [A user with every day excluded sees only a message and disabled chips] → Explicit spec scenario with a dedicated message; including any day in Plan restores the view immediately via recomposition.
- [Two active changes touch the same requirement until `add-plan-view` is archived] → Mitigated by the sequencing decision above; do not archive this change before `add-plan-view`.

## Migration Plan

No data or schema migration. Land after archiving `add-plan-view`. Rollback is reverting the `PlanViewScreen`/`MainActivity` wiring and the new string; inclusion state itself is untouched by this change.

## Open Questions

- None. Disabled-versus-removed chips, the first-included default, and the no-included-days state were settled as recorded assumptions in the proposal.
