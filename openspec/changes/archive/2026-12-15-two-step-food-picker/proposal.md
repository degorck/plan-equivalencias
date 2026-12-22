# Proposal

## Why

The current allocation picker shows every food in the group with a decimal amount field, so selecting the few foods actually used (e.g. manzana and fresa) means scrolling a long catalog list past dozens of irrelevant amount fields. Selecting foods first and only then distributing portions makes the common task — pick 1–3 foods and split the portions among them — much faster and clearer.

## What Changes

- Rework the day food picker into a **two-step flow** in the same dialog:
  - **Step 1 – Select:** a checklist (checkbox per food) of the slot group's SMAE catalog, preselecting the slot's currently assigned foods. A new **text search** filters the list by food name.
  - **Step 2 – Distribute:** decimal amount fields shown **only for the selected foods** (as today), with the existing "Asignado: X de Y porciones" summary, Save validation (amounts ≥ 0, sum ≤ template portions), Back to Step 1, and Cancel discarding everything.
- Moving back from Step 2 preserves the selection and the amounts typed in this dialog session; Cancel/dismiss never writes anything.
- Deselecting all previously assigned foods still allows continuing to Step 2 and saving an empty assignment (fully equivalent slot), preserving today's clear-all path.
- No changes to allocation storage, validation/repository rules, disabled-group blocking, calculations, or the shopping list — this is a picker UX change only. (Built on `split-slot-food-portions`, which should be synced/archived first.)

## Capabilities

### New Capabilities

- (none)

### Modified Capabilities

- `meal-plan-view`: the per-day food picker becomes select-first (searchable checklist preselecting current assignments), then distribute portions among the selected foods only, with Back preserving in-dialog state and Cancel discarding.

## Impact

- UI only: `FoodPickerDialog` in `DayScreen` gains step state, selection/search state, and Continue/Back buttons (new string resources); a small pure name-matching helper for search filtering (case/accent-insensitive) is added and unit-tested.
- No data, domain-calculation, repository, or shopping-list changes; existing Save validation (sum ≤ template portions) and disabled-slot blocking are reused unchanged.
