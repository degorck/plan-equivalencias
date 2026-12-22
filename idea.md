# Plan de Equivalentes (working name)

## Summary
A personal, offline Android app to follow a Mexican meal plan based on the **Sistema Mexicano de Alimentos Equivalentes (SMAE / IMSS)**. The app turns the existing `PlanAlimenticio Maggie.xlsx` workbook into a usable mobile experience: view the weekly plan, see macro totals, and generate a shopping list.

> Working name is generic (not personal). "Maggie" is only sample/local plan data, not the product name. The app is aimed at the **Mexican market** and should not imply it is an official IMSS application.

## Goals
- Show the weekly meal plan (Mon–Fri, as in the source plan) with 5 meals per day: Desayuno, Almuerzo, Comida, Colación, Cena.
- For each meal slot show: food group, selected food, portions, calculated quantity + unit, and macros (kcal, protein, lipids, carbs).
- Show per-meal and per-day macro totals.
- Generate a shopping list aggregated across selected days, scaled by a **number of people** multiplier (default 2), with check-off support and copy/share as text.
- Work fully offline (no server).

## Source / Domain
- Source workbook reviewed: `PlanAlimenticio Maggie.xlsx`.
- Nutrition model: **SMAE / IMSS "sistema de equivalentes"** (Mexican equivalents system).
  - Food groups (catalog): Frutas, Verduras, Cereales, Producto de origen animal (Proteínas), Lácteos, Leguminosas, Grasas con proteína (Aceites), Grasas (Aceites y grasa), Azúcares.
  - Each food item has a standard portion (`cantidad` + `unidad`) within its group.
  - Each group defines a per-portion macro equivalent (kcal/protein/lipids/carbs). Macros are calculated as `portions * group macro base` (per group, not per specific food), matching the workbook.
  - Quantity is calculated as `quantity = portions * food.portion_amount` with the food's unit (the workbook's VLOOKUP logic).
- Some plan slots may be "equivalent only" (portions/macros with no named food) and must be supported.

## Data Model (local, no-server DB)
Catalog tables (IMSS/SMAE, updatable) separated from plan data:

- `food_group`: id (stable key), name, kcal, protein_g, lipids_g, carbs_g (per-portion equivalent base), source_version, updated_at.
- `food_item`: id, group_id (FK), name, portion_amount, unit, active/notes.
- `meal_slot` (plan): day, meal, group_id, food_item_id (nullable), portions.
- `settings`: personas (shopping-list multiplier, default 2).

This keeps the IMSS catalog independent from the user's plan so the catalog can be refreshed without rewriting the plan.

## Catalog Updates (no server)
- Ship a versioned seed catalog bundled with the app (JSON exported from the workbook/IMSS tables) with a `catalog_version`; populate DB on first run.
- Allow catalog refresh without a backend by upserting `food_group`/`food_item` rows (e.g. via app updates and/or an in-app "Importar catálogo" from a local CSV/JSON file). Stable IDs/keys preserve plan references.
- Preserve the SMAE equivalent calculation when updating.

## Platform & Tech (proposed)
- Native **Android** app: Kotlin + Jetpack Compose + Material 3.
- Local storage: Room (SQLite) / DataStore; fully offline.
- UI language: Spanish (es-MX), Mexican food names and units (taza, pieza, rebanada, cucharada/cucharadita, grs, etc.).
- Distribution: installable APK (sideload) initially; Play Store possible later.

## MVP Scope
- Week view (Mon–Fri) + day/meal detail view with totals.
- Shopping list (aggregated, scaled by `personas`, check-off, share/copy).
- Bundled SMAE catalog + Maggie's plan as initial seed data (personal, view-mostly).

## Future / Optional
- Edit/swap foods and portions in-app; create custom plans.
- Add Sat–Sun / reusable weekly templates.
- In-app catalog import (CSV/JSON) for IMSS/SMAE updates.
- Export/share plan.

## Notes / Constraints
- Mexican-market specific (SMAE/IMSS basis, es-MX, local units/foods).
- Include disclaimer: based on SMAE; **not an official IMSS app**; does not replace guidance from a nutrition professional.
- Keep branding/name generic (no personal names).
