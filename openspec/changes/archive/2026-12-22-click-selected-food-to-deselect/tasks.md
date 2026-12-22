# Tasks

## 1. Clickable summary pill

- [x] 1.1 Add a `remove_selected_food` string resource ("Quitar %1$s") to `strings.xml` for the pill's accessible removal label; verify `./gradlew assembleDebug` succeeds with the new resource.
- [x] 1.2 Change `SelectedFoodsSummary` in `DayScreen.kt` to take id–name pairs plus an `onDeselectFood: (String) -> Unit` callback; make the whole pill clickable with merged semantics carrying the "Quitar <alimento>" label, add a decorative trailing close icon (`Icons.Filled.Close`, no separate content description), and switch the pill `testTag` from food name to food id, keeping the count line, empty state, and horizontally scrollable row unchanged; verify the existing empty/singular/plural summary rendering still passes in `DayScreenTest` with the new signature.
- [x] 1.3 Extend `DayScreenTest.kt` so clicking the "Manzana" pill invokes `onDeselectFood` with only Manzana's id, and the pill is found by its "Quitar Manzana" content description as a clickable, displayed node; verify the `DayScreenTest` Compose tests pass via `./gradlew connectedDebugAndroidTest` on a connected device or emulator.

## 2. Picker integration

- [x] 2.1 Wire the call site in `FoodPickerDialog`'s `PickerStep.Select` to pass `selectedOptions` as id–name pairs and remove the clicked id from `selectedIds` only (without touching `amounts` or `searchQuery`), leaving the checklist toggle unchanged; verify `./gradlew assembleDebug` succeeds and, on device/emulator, clicking a visible food's pill immediately removes it from the summary, decreases the count, and unchecks its checklist checkbox, and re-checking the row brings the pill back.
- [x] 2.2 Verify filter-hidden deselection and session semantics on device/emulator: select a food, type search text that hides it, click its pill and confirm the summary updates while the search text and filtered list stay unchanged; click the only remaining pill and confirm the explicit zero-selected state; confirm Continue gating matches checklist unchecking (disabled when deselecting all newly checked foods with no existing assignments, still enabled to save an empty assignment when deselecting all previously assigned foods).
- [x] 2.3 Verify Back/Cancel/Save/amount preservation on device/emulator: deselect by pill, continue to Distribute, and go Back to confirm the food stays deselected; type an amount, go Back, pill-deselect and re-check the food, continue again and confirm the typed amount is restored; pill-deselect then Cancel and confirm stored assignments are unchanged; pill-deselect then Continue and Save and confirm the saved assignments exclude the food.

## 3. Integration verification

- [x] 3.1 Run `./gradlew test` and `./gradlew assembleDebug` and confirm both succeed.
- [x] 3.2 Run `./gradlew connectedDebugAndroidTest` on a connected device or emulator and confirm the new and existing Compose tests pass.
- [x] 3.3 Install the debug APK on the wifi device (x14) details in @debug_devices.csv, manually verify in Día → a slot picker (e.g. Cereales) that clicking a pill below the "Seleccionar alimento" search box deselects that food, swiping horizontally across the pill row scrolls without deselecting, the summary stays anchored below the search field with the keyboard open and with many selected foods, and spot-check another food group and an enabled slot with zero portions.
