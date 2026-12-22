# Design

## Context

See `proposal.md` for motivation and `specs/template-portion-input/spec.md` for the behavior contract.

Observed current implementation:

- `PortionRow` in `TemplateScreen.kt` holds local `text` and `error` state. `onValueChange` filters input, updates `error`, and sends a valid value to `onPreviewChange` for the live macro summary, but does not persist it.
- Persistence happens only in `keyboardActions.onDone`: it parses `text`, calls `onPortionChange`, clears the preview, normalizes the field text, and clears `error`.
- `onPortionChange` is wired to `MainViewModel.setTemplatePortions`, which launches `PlanRepository.setTemplatePortions`; that repository call runs in a transaction and trims per-day allocations to the new cap.
- The template has no explicit save button: the top bar only has a back action (`nav.popBackStack()`), so system back and the arrow both risk leaving an edit uncommitted.
- Disabled groups already force portions to 0, disable the field, and preserve per-day food selections.

Constraints: live macro totals must still update from displayed values before commit; existing decimal filtering and comma-to-dot normalization must stay; invalid values must not reach the repository (`require(portions >= 0.0)`).

## Goals / Non-Goals

**Goals:**

- Make focus loss the primary commit trigger while keeping Enter/"Done" as a second trigger.
- Guarantee that closing the template does not drop a valid edit that is still focused or pending.
- Keep commits idempotent so focus events, Done, and exit flush cannot produce duplicate writes.
- Preserve all existing input, validation, preview, and disabled-group behavior.

**Non-Goals:**

- Changing the repository, ViewModel API, database schema, or allocation-trimming rules.
- Adding a global save button or changing template layout/navigation.
- Introducing debounced typing commits or changing how the macro summary is calculated.
- Changing how per-day food assignments are saved.

## Decisions

### 1. Commit on focus loss, not on a timer

Use field focus observation (`onFocusChanged`/focus state) to commit when `isFocused` transitions from true to false. Keep `keyboardActions.onDone` calling the same shared commit helper.

- **Alternative: debounced auto-save while typing** — rejected. Each commit writes to the database and trims allocations, so committing an intermediate value such as `1` while the user is typing `1.5` would cause unnecessary writes and premature trimming. Blur commits once per finished edit.
- **Alternative: explicit "Guardar" button** — rejected. It adds UI and still loses edits when the user navigates away or taps another field without noticing the button; it does not match the reported workflow.
- **Trade-off**: keyboard dismissal that does not clear focus will not commit; decision 2 covers that case.

### 2. Parent-owned pending-edit registry flushed on exit

Move the "commit pending edit" capability up to `TemplateScreen`: keep a small registry of pending valid edits keyed by `(meal, groupId)`, updated by each row's commit helper and cleared once the stored value catches up. A `DisposableEffect` in `TemplateScreen` flushes the registry when the screen leaves, so both the top-bar back arrow and system back are covered without adding a `BackHandler` or changing navigation.

- **Alternative: rely only on focus-loss events during disposal** — rejected. Focus events during composition disposal are not reliable enough to guarantee persistence before navigation.
- **Alternative: intercept back with `BackHandler`** — rejected. It would cover system back but not every other way the composable can be removed (e.g. route change), and would duplicate commit logic.
- The registry is UI state only; no changes to `MainActivity` wiring are expected.

### 3. Idempotent commit with a stored-value guard

The shared commit helper parses and validates the text, then calls `onPortionChange` only when the parsed value is valid, non-negative, and different from the last committed/stored value for that row. After a successful commit it clears the preview only when the stored value flows back (existing `LaunchedEffect` behavior), avoiding a summary flicker.

- **Alternative: dedupe in ViewModel or repository** — rejected. The ViewModel does not know the displayed value, and changing the repository API would affect callers outside this screen.
- Duplicate commits that still occur are harmless because the repository write is idempotent, but the guard avoids repeated allocation trimming.

### 4. Invalid text is not committed and is discarded on exit

When the field loses focus with empty or invalid text, the helper does not call `onPortionChange`: the field keeps `isError = true`, the live summary keeps the last valid value, and nothing is persisted. If the screen is closed in that state, the stored portion stays unchanged.

- **Alternative: revert immediately to the stored value on blur** — rejected. It removes the error feedback before the user can see and correct the mistake.
- **Alternative: persist 0 for invalid/empty input** — rejected. It is destructive and contradicts "invalid values are not saved".
- The invalid attempt is lost on exit; this is the accepted trade-off and is documented in the spec scenarios.

### 5. Respect disabled groups during focus changes

The commit helper skips committing when the row is disabled. Disabling already persists 0 through `onDisabledChange`; a trailing focus-loss event from the newly disabled field must not write the old value back.

## Risks / Trade-offs

- **Focus events during recomposition or scrolling → spurious commits**: guard with the stored-value comparison and an explicit "focused then unfocused" transition, not just `isFocused == false` on first composition.
- **Late focus-loss callback after the screen is disposed → lost write**: parent-owned exit flush commits before disposal finishes; commits are idempotent.
- **Repeated database writes / allocation trimming → performance and unexpected trimming**: commit only on a changed valid value; keep the existing repository transaction and trimming rules untouched.
- **Invalid text left in a field → user's typed attempt is discarded on exit**: error state is shown while editing; spec explicitly defines that nothing invalid is persisted.
- **Keyboard dismissal may not remove focus → no blur commit**: exit flush covers navigation; Enter/"Done" remains available.

## Migration Plan

No data migration. Roll out as a UI-only change; existing saved portions and per-day assignments are unaffected. Rollback consists of reverting the UI commit triggers; no schema or stored-state cleanup is needed.

## Open Questions

None.
