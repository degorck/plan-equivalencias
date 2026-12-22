# Tasks

## 1. Summary UI building blocks

- [x] 1.1 Add Spanish plural/empty-state string resources for the selected-food count and the no-selection message in `strings.xml`; verify a Compose test shows the singular form for one food and the plural form for several foods.
- [x] 1.2 Add an internal `SelectedFoodsSummary` composable in `DayScreen.kt` that renders the count, read-only compact name labels, and an explicit empty state; verify a Compose test covers zero, one, and multiple names without any click handler that changes selection.

## 2. Integrate with the food picker

- [x] 2.1 Place the summary directly after the search field and before the options list in `PickerStep.Select`, passing names derived from `selectedOptions` (`options.filter { it.id in selectedIds }`); verify an instrumented Compose test shows the saved assignment count and names immediately when a picker opens.
- [x] 2.2 Feed the summary from the same `selectedIds` state used by Continue and Distribute, leaving selection changes only in the existing checklist row callback; verify an instrumented test checks and unchecks foods and sees the count/names and Continue behavior update together without storing assignments early.
- [x] 2.3 Keep the summary outside the scrollable checklist and unaffected by `searchQuery`, while preserving the existing bounded list height; verify an instrumented test types a search that hides a selected food, scrolls the checklist, and still sees that food and the total count in the anchored summary.
- [x] 2.4 Constrain the name labels to a compact horizontally scrollable row so many or long names do not push the summary away from the search field; verify a Compose test with many long names keeps the count visible and can reach the last name.

## 3. Integration verification

- [x] 3.1 Add coverage for the clear-all path and the full two-step flow: unchecking all foods shows zero in the summary, and Cancel/Back/Cancel still leaves stored allocations unchanged until Save; verify the relevant instrumented tests pass.
- [x] 3.2 Run `./gradlew test` and `./gradlew assembleDebug` and confirm both succeed.
- [x] 3.3 Run `./gradlew connectedDebugAndroidTest` on a connected device or emulator and confirm the new and existing Compose tests pass.
- [x] 3.4 Install the debug APK on the wifi device (x14), manually verify in Día → Cereales that saved foods are summarized under the search box, checking/unchecking updates the count immediately, search and scrolling do not hide the summary, the keyboard does not push it away, many names remain reachable, and saving/Cancel/back behave as before; also spot-check another food group and an enabled slot with zero portions.
