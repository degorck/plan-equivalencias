# Tasks

## 1. Labeled plan update action

- [x] 1.1 Add an `update_plan` string with the text "Actualizar plan" in `strings.xml`, remove the unused `edit_template` string, and verify `./gradlew assembleDebug` passes with no unresolved resource references.
- [x] 1.2 Replace the pencil `IconButton` in `WeekScreen`'s top app bar with the labeled button wired to `onEditTemplate`, and remove the unused Edit icon imports in `WeekScreen.kt` and `MainActivity.kt`; verify on-device that "Actualizar plan" opens the portion template, no pencil action remains, and tapping a day still opens that day's detail.

## 2. One-day template totals calculation

- [x] 2.1 Add `calcTemplateDailyMacros(slots, overrides, disabledGroups)` in `Calculations.kt` using one representative slot per meal and food group, override-or-stored portions, zero for disabled groups, and the group equivalent macro base; verify it compiles and that its signature is usable from `TemplateScreen`.
- [x] 2.2 Add unit tests in `CalculationsTest.kt` for one-day (not seven-day) totals, multiple meals and groups, overrides, disabled groups, zero portions, and no scaling by people or selected days; verify `./gradlew test --tests '*CalculationsTest'` passes.

## 3. Live totals panel in the template

- [x] 3.1 Render a fixed totals card above the scrolling meal list in `TemplateScreen` by reusing `DayTotalsCard`/`MacroRow` with the values from `calcTemplateDailyMacros`; verify on-device that the card shows the saved one-day kcal/prot/líp/carb totals and stays visible while scrolling.
- [x] 3.2 Wire transient draft overrides from `PortionRow` into the totals: update on each valid value, remove on empty/invalid input, clear on commit, and force zero for disabled groups; verify on-device that totals change as a valid value is typed before Done, invalid input leaves them unchanged, and turning a group off zeroes its contribution.
- [x] 3.3 Verify on-device that leaving and reopening the template after committing shows saved totals with no leftover uncommitted preview.

## 4. Integration verification

- [x] 4.1 Run `./gradlew test` and `./gradlew assembleDebug` and confirm both succeed after all changes.
- [x] 4.2 Install the debug APK on the wifi device and confirm the weekly-plan button, live totals, disabled-group behavior, scroll persistence of the panel, and existing portion input validation still work together.
