# Tasks

## 1. Read-only plan view screen

- [x] 1.1 Add the `nav_plan_view` ("Ver plan") and `plan_view_empty` string resources in `strings.xml`; verify `./gradlew assembleDebug` succeeds with the new resources.
- [x] 1.2 Create `PlanViewScreen.kt` with a top app bar titled "Ver plan", a horizontally scrollable Monday–Sunday day selector (full day names, `plan_view_day_<index>` test tags, Monday selected by default via session-only `remember` state), and day content computed with `calcDay` from the passed `slots`, `allocations`, and `disabledTemplateGroups`; verify the screen compiles and shows Monday content for fixture data in the tests of 1.4.
- [x] 1.3 Render only allocations with `effectivePortions > 1e-9`, omitting equivalent placeholders, unassigned remainders, zero/disabled slots, and any group heading or meal card with no visible rows, while reusing `DayTotalsCard`, `MacroRow`, `mealLabel`, `dayName`, and `formatAmount` so day/meal totals and row kcals match the day detail; render rows with no `clickable` modifier and keep group headings as accessibility headings above their rows; when no meal has visible rows, show only the selector and the `plan_view_empty` message with no totals or meal cards; verify rendering behavior through the tests of 1.4.
- [x] 1.4 Add `PlanViewScreenTest` instrumented tests with hand-built `SlotWithFood`/`AllocationWithFood` fixtures covering: a selected food visible with portions, quantity + unit, and kcal; a split slot showing one row per food; an unassigned remainder, a zero-portion slot, and a disabled group hidden; group headings present without repeating the group name in row details; visible rows having no click action; day/meal totals equal to the day detail values including a hidden remainder; Monday shown by default and switching days via the selector; and the empty-day message with no meal cards; verify `./gradlew connectedDebugAndroidTest` passes the new test class.

## 2. Bottom-navigation integration

- [x] 2.1 Add a `PlanView` destination (`"plan-view"` route) in `MainActivity.kt`, a fourth `NavigationBarItem` labeled "Ver plan" (Visibility icon) between Plan and Compras that is selected only on its own route and navigates with the existing `popUpTo(Week)` + `launchSingleTop` options, and a `NavHost` composable wiring `PlanViewScreen` to the already-collected `slots`, `allocations`, and `disabledTemplateGroups` state with no ViewModel or domain changes; verify `./gradlew assembleDebug` succeeds and the existing Plan/Compras/Acerca de destinations still navigate as before.

## 3. Integration verification

- [x] 3.1 Run `./gradlew test` and `./gradlew assembleDebug` and confirm both succeed, including the existing unit tests.
- [x] 3.2 Run `./gradlew connectedDebugAndroidTest` on a connected device or emulator and confirm the new `PlanViewScreenTest` plus existing Compose tests (`DayScreenTest`, `TemplateScreenTest`, `AboutScreenTest`) pass.
- [x] 3.3 On a device, manually verify: the "Ver plan" tab opens the view selected in the bar; switching days shows each day's selected foods only; tapping a food row does nothing; a day with nothing selected shows the empty message and still allows switching days; edits made in the day detail and "Actualizar plan" appear here; the four-item bar fits on the narrowest supported width without wrapping; and the editable screens behave unchanged.
