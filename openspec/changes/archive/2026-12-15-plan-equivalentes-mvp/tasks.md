# Tasks

## 1. Project setup

- [x] 1.1 Create a new Android app project (Kotlin, Jetpack Compose, Material 3, minSdk/targetSdk set) with package/name "Plan de Equivalentes" (generic, no personal name) and verify it builds (`./gradlew assembleDebug`) and launches to an empty home screen.
- [x] 1.2 Add dependencies (Room, DataStore, Navigation Compose, JSON serialization) and configure Room schema export; verify the project compiles with the dependencies resolved.

## 2. Seed extraction and bundled catalog/plan

- [x] 2.1 Write a repeatable extraction script that reads `PlanAlimenticio Maggie.xlsx` and emits a versioned seed JSON (catalog_version, food groups with per-portion macro bases, food items with portion+unit, and the Mon–Fri plan slots including equivalent-only null-food slots) into the app assets; verify the JSON contains all 9 groups, all food items, and 5 days x 5 meals of slots.
- [x] 2.2 Normalize workbook quirks in the extraction (map "producto de origen animal"→PROTEINAS, "grasas con proteína"→ACEITES, "grasas"→ACEITES_Y_GRASA; fix AZUCARES header shift; preserve null-food slots) and verify the normalized group IDs and a known equivalent-only slot are present in the JSON.

## 3. Data layer (Room/DataStore) and seeding

- [x] 3.1 Implement Room entities/DAO/database for `food_group`, `food_item`, `meal_slot`, and shopping-check state, plus a DataStore for `personas` (default 2) and stored catalog version; verify the database builds and unit tests confirm entities/DAOs insert and read back expected rows.
- [x] 3.2 Implement seed importer that loads the bundled JSON and upserts the catalog on first run or when seed version is newer, while seeding plan only if none exists and never overwriting plan/settings/checks on catalog refresh; verify unit tests cover first-seed, no-op same-version, and newer-version refresh preserving plan slots.

## 4. Domain calculations

- [x] 4.1 Implement calculation functions: slot quantity = portions * item portion amount (null-safe), slot macros = portions * group macro base, and meal/day totals as sums; verify unit tests match workbook values (e.g. a known day total and an equivalent-only slot).
- [x] 4.2 Implement shopping-list aggregation (group by ingredient name+unit over selected days, scale by `personas`, exclude null-food slots) and verify unit tests cover summing, scaling by personas, day selection, and exclusion of unnamed slots.

## 5. Plan UI (week/day)

- [x] 5.1 Build the Week view showing Mon–Fri with per-day macro totals and navigation to a day; verify on device/emulator the five days render with totals matching calculations.
- [x] 5.2 Build the Day view showing 5 meals in order with slots (group, food or "equivalente" placeholder, portions, quantity+unit, macros) and meal/day totals; verify a day with an equivalent-only slot renders the placeholder and correct totals.
- [x] 5.3 Add the About/info screen with the SMAE/IMSS basis and the non-official/not-a-substitute-for-professional-guidance disclaimer in es-MX; verify the disclaimer text is visible from the UI.

## 6. Shopping list UI

- [x] 6.1 Build the Shopping list screen with day selection, `personas` control (default 2), aggregated ingredient list, and check-off that persists; verify checking an item persists across app restart and changing personas/days rescales the list.
- [x] 6.2 Add copy/share of the shopping list as plain text (ingredient names and quantities); verify the share intent / copied text contains the aggregated items.

## 7. Integration and polish

- [x] 7.1 Wire navigation (Week, Day, Shopping list, About) and confirm end-to-end flow on an emulator/device: launch (seed loads) → view week/day totals → generate shopping list scaled by personas → check/share; verify `./gradlew test` and `./gradlew assembleDebug` pass.
- [x] 7.2 Verify offline behavior (airplane mode) and that branding/name contain no personal name and the es-MX strings render correctly; confirm the APK installs from the debug build.
