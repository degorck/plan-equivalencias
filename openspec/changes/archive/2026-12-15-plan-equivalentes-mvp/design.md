# Design

## Context

See `proposal.md` for motivation. This is a greenfield native Android app (no existing code in the repo; only `PlanAlimenticio Maggie.xlsx` and `idea.md`). The workbook encodes a Mexican SMAE/IMSS meal plan (Mon–Fri, 5 meals/day, 9 food groups) with quantity/macro calculations based on per-group equivalents and a shopping list scaled by a `personas` multiplier. The app must work fully offline for the Mexican market (es-MX).

Constraints to preserve (from the workbook/SMAE model):
- Macros are per-portion **group equivalent** bases (not per food item). `macros = portions * group base`.
- Quantity is per food item. `quantity = portions * item.portion_amount`, unit = item.unit.
- Some slots have portions but no named food (equivalent-only) — they contribute macros/totals but no ingredient line.
- Catalog (IMSS/SMAE) must be updatable independently of plan data; no backend.
- Generic branding; not an official IMSS app.

## Goals / Non-Goals

**Goals:**
- Deliver a small, offline, read-only MVP: week/day plan view with totals + shopping list with check-off/share.
- Model catalog and plan as local DB tables so the SMAE catalog can be refreshed without touching plan data.
- Keep calculations faithful to the SMAE equivalent model and the workbook.

**Non-Goals:**
- Editing foods/portions, custom plan creation, Sat–Sun/templates.
- In-app catalog file import (future), user accounts, sync, or any server/API.
- Per-food macro nutrition database (we use group-equivalent bases only).

## Decisions

- **Platform/UI:** Native Android, Kotlin, Jetpack Compose, Material 3, single-activity, es-MX strings. *Why:* requested; simplest offline mobile delivery. *Alt:* Flutter/RN (cross-platform, more setup) or PWA (no store friction) — deferred; Android-native chosen per request.
- **Local storage:** Room (SQLite) for catalog + plan + shopping-list check state; DataStore (Preferences) for small settings (`personas`, seeded/catalog version). *Why:* structured relational data (groups/items/slots) fits Room; easy upsert for catalog refresh. *Alt:* bundle JSON only (no query/checkoff persistence) — insufficient for check-off and clean catalog updates.
- **Data model (tables):**
  - `food_group(id TEXT PK, name, kcal, protein_g, lipids_g, carbs_g, source_version, updated_at)` — per-portion equivalent base.
  - `food_item(id TEXT PK, group_id FK, name, portion_amount REAL, unit, active)` — standard portion.
  - `meal_slot(id PK, day_index 1-5, meal_type, group_id FK, food_item_id FK NULL, portions REAL)` — plan; `food_item_id` nullable for equivalent-only slots.
  - `shopping_check(item_key TEXT PK, checked)` (or keyed by item name+unit) for check-off persistence.
  - `personas` stored in DataStore (default 2).
  *Why:* mirrors workbook; keeps catalog separate from plan (refresh-safe). Stable string IDs (e.g. group keys like `VERDURAS`/`PROTEINAS`, item keys) preserve references.
- **Seed & catalog refresh:** A versioned JSON asset (`catalog_version`, groups, items, and the initial plan) bundled in the app. On first run (or when seed version > stored catalog version) import via Room transaction: upsert groups/items; seed plan only if no plan exists. *Why:* offline, deterministic, satisfies "refresh without rewriting plan data". *Alt:* in-app file import — out of scope for MVP (can reuse same upsert path later).
- **Calculations:** Performed in a small domain layer (not in SQL): `qty = portions * portion_amount` (null-safe when no item); `macros = portions * group.(kcal|protein|lipids|carbs)`. Totals = sum of slot macros per meal/day. Shopping aggregation groups by (normalized item name, unit) summing `qty * personas` over selected days; slots with no item are skipped. *Why:* matches workbook exactly and is easy to unit-test.
- **One-time xlsx extraction:** A small, repeatable offline script (e.g. Python) reads `PlanAlimenticio Maggie.xlsx` and emits the versioned seed JSON into `app/src/main/assets/`. This runs at dev time; the app never reads xlsx at runtime. *Why:* reproducible and auditable; avoids shipping/parsing xlsx on device.
- **Navigation:** 3 destinations — Week (home), Day detail (arg: day), Shopping list; plus About dialog/screen. Bottom nav or simple top-level navigation. *Why:* maps 1:1 to MVP scope.
- **Branding/disclaimer:** App name "Plan de Equivalentes" (working title), package/id generic (no personal name). About screen shows SMAE/IMSS basis and "no es una app oficial del IMSS; no sustituye orientación de un nutriólogo".

## Risks / Trade-offs

- [SMAE bases differ by source/version] → Store `source_version` per group/seed; keep values explicit in the seed JSON; refresh via versioned seed. Confirmed values match the workbook's IMSS-style table.
- [xlsx quirks: AZUCARES header shift, "equivalent-only" slots, group-name mapping] → Normalize during extraction (map plan group labels to catalog group IDs: producto de origen animal→PROTEINAS, grasas con proteína→ACEITES, grasas→ACEITES_Y_GRASA; handle null food).
- [Floating-point portions/quantities] → Use REAL/Double for amounts, format for display (trim trailing zeros) like the sheet.
- [Personal seed data in a generic app] → "Maggie" is only the bundled sample plan content, not branding; can be replaced later. Acceptable for MVP.

## Migration Plan

- No existing users/data. First install seeds DB from bundled JSON.
- Future catalog update: bump seed `catalog_version` and ship new JSON; app upserts catalog on next launch, keeps plan/settings/checks.
- Rollback: reinstall previous APK (local-only data).

## Open Questions

- (none blocking MVP) Confirm final Play-Store package name/branding before release; confirm in-app "Importar catálogo" file format (JSON vs CSV) when that v2 feature is scoped.
