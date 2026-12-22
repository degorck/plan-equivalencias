# Tasks

## 1. Settings layer (disabled template groups)

- [x] 1.1 Add a persisted disabled-template-groups setting in `SettingsRepository` (DataStore string set of `"<meal>|<groupId>"`, default empty = all enabled) with `setTemplateGroupDisabled(meal, groupId, disabled)`, expose it from `MainViewModel` as a `StateFlow`, and verify with a unit test (extend `SettingsRepositoryTest`) that the default is empty and disabling/re-enabling a meal + group persists; confirm the existing bulk-update test still shows portions → 0 preserves each day's `foodItemId`.

- [x] 1.2 Wire the toggle through `MainViewModel`: `setTemplateGroupDisabled` sets portions to 0 via the existing bulk update first (preserving per-day foods) and only then persists the disabled flag (re-enable only clears the flag, portions stay 0); guard `setTemplatePortions` and `setSlotFood` to ignore calls for a disabled meal + group; verify `./gradlew test` passes.

## 2. UI - template checkbox and day-plan blocking

- [x] 2.1 In `TemplateScreen`, add a per-row checkbox labelled "Apagado" (checked = off) that disables the row's portion field (`enabled = !disabled`) and wires to `setTemplateGroupDisabled` (add the string resource), deriving each row's disabled state from the persisted set; verify on device/emulator that checking a row locks its field at 0 on all days, unchecking makes it editable again at 0 without restoring the previous value, and an enabled row typed to 0 remains editable.

- [x] 2.2 In `DayScreen`, make rows whose meal + group is disabled visible at 0 portions but de-emphasized and non-clickable (food picker never opens; previously selected food preserved and unchanged), while enabled rows (including enabled-at-0) keep the current picker behavior; verify on device/emulator that a disabled slot (e.g. Desayuno–Fruta) cannot be tapped to change its food, its quantity/macros stay 0, and after re-enabling the template group and setting portions > 0 the preserved per-day food (e.g. fresa) contributes again.

## 3. Verification

- [x] 3.1 Run `./gradlew test` and `./gradlew assembleDebug` (both succeed), install on device/emulator, and verify end-to-end: disabling persists across app restart, re-enabling does not restore the old portion, per-day foods survive disable/re-enable, enabled-at-0 remains selectable, and day/meal totals and the shopping list reflect 0 for disabled slots.
