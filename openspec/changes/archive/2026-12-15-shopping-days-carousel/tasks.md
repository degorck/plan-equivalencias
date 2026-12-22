# Tasks

## 1. Shopping day carousel UI

- [x] 1.1 In `ShoppingScreen`, replace the fixed non-scrollable `Row` of day `FilterChip`s with a horizontally scrollable carousel (`LazyRow`, days 1–7 keyed in order, same short labels), preserving the existing `selectedDays` multi-selection state, the default-from-included-days initialization, and aggregation behavior with no domain/data changes; verify `./gradlew assembleDebug` succeeds.

## 2. Verification

- [x] 2.1 Run `./gradlew test` and `./gradlew assembleDebug` (both succeed), then install on device/emulator and verify on a narrow screen and/or enlarged font size that Sunday can be scrolled into view and selected/deselected without clipping, multiple days can remain selected at once, the initial selection still follows the included days, and the aggregated list includes only the selected days.
