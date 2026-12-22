# Proposal

## Why

In the portion template (`TemplateScreen`), a typed portion value is only persisted when the user presses Enter / the keyboard "Done" action (`KeyboardActions.onDone` in `PortionRow`). Tapping another field, scrolling, or navigating away first leaves the edited value uncommitted, so the change appears lost. Users must remember to press Enter after every portion to avoid silent data loss.

## What Changes

- Commit a valid portion value automatically when its input field loses focus (blur), without requiring Enter.
- Keep Enter / "Done" as an additional commit trigger so existing behavior is not removed.
- Flush any still-focused valid edit when leaving the template screen (back arrow, system back, or screen disposal) so navigation never drops an edit.
- Commit only when the parsed value differs from the stored value, avoiding redundant repository writes and repeated allocation trimming.
- Preserve the current live macro preview, input filtering, validation, and disabled-group behavior: invalid or empty text is never persisted, and the preview keeps the last valid value.
- Define the invalid-on-blur outcome explicitly: the field keeps its error state, nothing is committed, and the invalid text is discarded when the screen is left.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `template-portion-input`: add requirements for when a portion edit is committed (focus loss and screen exit), while keeping the existing decimal-input, validation, and preview semantics.

## Impact

- UI: `TemplateScreen.kt` (`PortionRow` focus handling and `TemplateScreen` exit flush); `MainActivity.kt` only if an explicit exit callback is needed.
- No changes to the persistence layer (`PlanRepository.setTemplatePortions`, `MainViewModel.setTemplatePortions`) or data model.
- No changes to `meal-plan-view` requirements: live macro totals still update from displayed values before the value is committed.
- Risk area: duplicate or late commits during recomposition/navigation, and focus changes caused by scrolling; mitigated by comparing against the stored value and by idempotent commit handling.
