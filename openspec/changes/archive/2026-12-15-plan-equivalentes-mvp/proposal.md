# Proposal

## Why

The current meal plan lives in `PlanAlimenticio Maggie.xlsx`, which is hard to use day-to-day on a phone (viewing meals, checking quantities, and building a shopping list). Turning it into a small offline Android app makes the plan easy to follow for the Mexican market, while preserving the SMAE/IMSS equivalents model the workbook is based on.

## What Changes

- Create a native Android (Kotlin + Jetpack Compose, Material 3) offline MVP named (working title) "Plan de Equivalentes" (generic name; no personal branding). UI in Spanish (es-MX).
- Seed a local (Room/SQLite) SMAE food catalog (9 groups + food items with standard portions and per-group equivalent macro bases) versioned and bundled with the app, populated on first run. Catalog is stored in tables (not hardcoded) so it can be refreshed in future releases without rewriting plan data.
- Seed the initial weekly plan (Lun–Vie, 5 meals/day: Desayuno, Almuerzo, Comida, Colación, Cena) as read-only data, including support for "equivalent-only" slots (portions with no named food).
- Provide a plan view: week overview and day/meal detail showing group, food (or equivalent), portions, calculated quantity+unit, and macros (kcal/protein/lipids/carbs) with per-meal and per-day totals.
- Provide a shopping list that aggregates ingredients across selected days, scaled by a `personas` multiplier (default 2), with check-off and copy/share as text.
- Include an About/disclaimer: based on the Sistema Mexicano de Alimentos Equivalentes (SMAE/IMSS); not an official IMSS app; does not replace guidance from a nutrition professional.
- Out of scope for this MVP: editing/swapping foods or portions, creating custom plans, Sat–Sun/templates, in-app catalog file import, user accounts, or any backend/server.

## Capabilities

### New Capabilities
- `smae-catalog`: Local, versioned SMAE/IMSS food-equivalents catalog (food groups with per-portion macro bases and food items with standard portions/units), bundled as seed data and updatable via app releases.
- `meal-plan-view`: Read-only weekly meal plan (Mon–Fri, 5 meals/day) that displays slots by group and calculates quantity and macros using the SMAE equivalents model, including per-meal/day totals.
- `shopping-list`: Shopping list aggregated from the plan for selected days, scaled by a `personas` multiplier, with check-off and share/copy.

### Modified Capabilities
- (none)

## Impact

- New Android app codebase (Kotlin, Jetpack Compose, Material 3) and local persistence (Room/SQLite, e.g. DataStore for settings/checks).
- One-time extraction of `PlanAlimenticio Maggie.xlsx` into versioned seed JSON (catalog + plan) bundled as app assets.
- No external APIs, no backend/server, no network dependency for core use.
- Mexican-market specific content: es-MX UI, Mexican food names/units, SMAE/IMSS basis and non-official disclaimer.
