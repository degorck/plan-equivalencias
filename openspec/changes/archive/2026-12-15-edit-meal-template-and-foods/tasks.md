# Tasks

## 1. Data layer (template portions & food selection)

- [x] 1.1 Add Room DAO methods to list SMAE food items by group and to update a slot's selected `foodItemId` (nullable) for a specific day+meal+group, and verify with a unit test that updating a slot's food keeps other fields intact and allows null (equivalent).
- [x] 1.2 Add a Room DAO/repository method to update template portions by setting `portions` for all slots matching a meal+group across every day in a single transaction (rejecting negative values, allowing decimals), and verify with a unit test that all days' portions change while each day's `foodItemId` is preserved and 0 is accepted.

## 2. UI - per-day food selection

- [x] 2.1 In the day view, add a control to pick a concrete food for a slot from that slot's group catalog (plus an "equivalente (sin alimento)" option), wiring it to the update method, and verify on device/emulator that choosing/clearing a food persists across restart and recalculates quantity/macros and the shopping list.

## 3. UI - meal template portion editor

- [x] 3.1 Add a template editor screen/section showing each meal's 9 group rows with an editable decimal portion (min 0) that applies to all days, wiring it to the bulk-update method, and verify on device/emulator that changing a portion updates every day (food kept), 0-portion rows remain visible with zero totals, and values persist across restart.

## 4. Verification

- [x] 4.1 Run `./gradlew test` and `./gradlew assembleDebug` and verify both succeed; confirm catalog refresh/seed backfill does not overwrite edited portions or food selections (covered by/consistent with importer tests).
