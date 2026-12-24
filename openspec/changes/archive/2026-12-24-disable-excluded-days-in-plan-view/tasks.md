# Tasks

## 1. Respect included days in the plan view

- [x] 1.1 Add an `includedDays: Set<Int>` parameter to `PlanViewScreen`, derive the effective day (`selectedDay` if included, otherwise the first included day or none), render excluded days as disabled chips that cannot change the shown day, and show a new `plan_view_no_included_days` message with no totals or meal cards when no day is included (keeping the existing empty-day message for included days without foods); verify the screen compiles via `./gradlew assembleDebug` and behaves as specified in the tests of 1.2.
- [x] 1.2 Update `PlanViewScreenTest` to pass `includedDays` (defaulting fixtures to all days included) and add coverage for: an excluded day's chip being disabled with the shown day unchanged; excluded Monday defaulting to Tuesday; the shown day becoming excluded and switching to the first included day; and no days included showing the no-included-days message with no totals and no food rows; verify `./gradlew connectedDebugAndroidTest` passes the updated test class.

## 2. Wire the included-days state

- [x] 2.1 Pass the already-collected `includedDays` state from `MainActivity` into `PlanViewScreen`, with no ViewModel or domain changes; verify `./gradlew assembleDebug` succeeds.

## 3. Integration verification

- [x] 3.1 Run `./gradlew test` and `./gradlew assembleDebug` and confirm both succeed, including the existing unit tests.
- [x] 3.2 Run `./gradlew connectedDebugAndroidTest` on a connected device or emulator and confirm the updated `PlanViewScreenTest` plus existing Compose tests pass.
- [x] 3.3 On a device, manually verify: unchecking a day in "Plan" disables its chip in "Ver plan" so it cannot be opened; opening "Ver plan" with Monday unchecked lands on the first included day; included days (including one with no selected foods) still work as before; unchecking every day shows the no-included-days message; and re-including a day makes it selectable again.

## Workflow follow-up

- Prerequisite before apply: archive `add-plan-view` first, so its "Day selection inside the plan view" requirement exists in the main `meal-plan-view` spec that this change modifies.
- Archive this change after the project's review requirements are satisfied.
- Verify the archived result.
