# Tasks

## 1. Day group headers

- [x] 1.1 In `DayScreen`, emit a heading-styled header naming the food group above each slot's rows within every meal card (preserving slot order, extra spacing before subsequent groups, header de-emphasized for disabled groups, never clickable), and remove the `"${groupName} · "` prefix from all row detail strings (allocated, remainder, and no-allocation rows); verify `./gradlew assembleDebug` succeeds and on device/emulator that each meal shows its group headers in order, split allocations sit under their group header, 0-portion/disabled groups still show header + rows, and no row detail repeats the group name.

## 2. Verification

- [x] 2.1 Run `./gradlew test` and `./gradlew assembleDebug` (both succeed), install on device/emulator, and verify the day detail end-to-end: headers present for every meal/group, tapping an enabled row under a header still opens the two-step picker, a disabled group's rows remain inert, and meal/day totals are unchanged from before the change for the same data.
