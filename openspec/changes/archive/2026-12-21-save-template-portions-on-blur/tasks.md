# Tasks

## 1. Shared commit decision helper

- [x] 1.1 Extract an internal pure helper in `TemplateScreen.kt` that decides whether the current field text should be committed: normalize comma to dot, accept only non-negative valid decimals, and skip values equal to the last committed/stored value; verify by reading the code path and confirming `PortionRow` no longer duplicates parse logic.
- [x] 1.2 Add JUnit unit tests for the helper covering a changed valid value, an unchanged value, comma input (`1,5` → `1.5`), empty text, malformed text, and a negative value; verify `./gradlew test` passes.

## 2. Commit on focus loss in PortionRow

- [x] 2.1 Give each `PortionRow` input a focus state/target and commit through the shared helper when focus is genuinely lost (focused → unfocused transition), skipping the initial composition event; verify with an instrumented Compose UI test that typing a value and tapping another portion field persists the first value without pressing Enter.
- [x] 2.2 Route `keyboardActions.onDone` through the same helper so Enter/"Done" still commits immediately while the field stays focused; verify with an instrumented Compose UI test that pressing IME Done persists the value.
- [x] 2.3 Keep invalid or empty text uncommitted on blur, with `isError` still shown and the live macro preview keeping the last valid value; verify with a unit test for the helper plus an instrumented UI test that clears a field, moves focus, and confirms the stored value is unchanged.
- [x] 2.4 Skip commit when the row is disabled so a trailing focus-loss event cannot overwrite the `0` written when the group was turned off; verify by disabling a group with an edited value, re-enabling it, and confirming the field starts at `0`.

## 3. Flush pending edits on screen exit

- [x] 3.1 Add a parent-owned registry in `TemplateScreen` of pending valid edits keyed by `(meal, groupId)` and a `DisposableEffect` that commits them when the screen is removed; verify with an instrumented Compose UI test that typing in a focused field and pressing back persists the value through the top-bar arrow and through system back.
- [x] 3.2 Clear the draft preview only when the stored value flows back into the row, so the summary never flickers and reopening shows saved values with no uncommitted preview; verify with an instrumented UI test that checks the summary immediately after blur and after reopening the template.

## 4. Integration verification

- [x] 4.1 Run `./gradlew test` and `./gradlew assembleDebug` and confirm both succeed.
- [x] 4.2 Install on wifi device (x14), I manually verify the full flow: edit a portion and tap another field without Enter (reopen shows the saved value), Enter still commits immediately, back while a field is focused saves it, live macro totals update while typing before commit, invalid/empty text shows an error and saves nothing, disabled groups stay at `0`, and rapidly switching fields produces no duplicate or late writes.
