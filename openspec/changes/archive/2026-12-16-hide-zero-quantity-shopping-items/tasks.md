# Tasks

## 1. Domain filtering

- [x] 1.1 Update `aggregateShopping` in `app/src/main/java/mx/positivo/plandeequivalentes/domain/Calculations.kt` to exclude items whose aggregated quantity is 0 (using an epsilon check consistent with existing code), so only quantities > 0 are returned.
- [x] 1.2 Update `app/src/test/java/mx/positivo/plandeequivalentes/domain/CalculationsTest.kt` so the disabled-assignments shopping case expects the zero-quantity ingredient to be hidden (and add/adjust a case if needed), and verify `./gradlew test` passes.

## 2. UI/share consistency

- [x] 2.1 Confirm `ShoppingScreen` (`app/src/main/java/mx/positivo/plandeequivalentes/ui/ShoppingScreen.kt`) renders and shares from the filtered `aggregateShopping` result (no extra UI change expected); verify `./gradlew assembleDebug` passes and the shared text omits zero-quantity items.
