# Proposal

## Why

Setting a template portion to 0 by typing it is easy to undo accidentally, and a 0-portion slot can still be tapped in the day plan to pick a food. Users need an explicit "off" state per meal + food group that locks portions at 0 and prevents food selection until the group is turned back on.

## What Changes

- Add a per-row checkbox in the portion template (one per meal + food group, e.g. Desayuno–Fruta). **Checked = off/disabled**: the group's portions become 0 on every day and the portion field is locked (no longer editable).
- Unchecking turns the group back on: the portion field is editable again starting at 0 (the previous portion value is not restored).
- Per-day concrete food selections for a disabled meal + group are **preserved but inactive** while portions are 0 (they are not deleted); in the day plan, a disabled slot's row stays visible with 0 portions but no longer opens the food picker, so its food cannot be selected/changed. If the group is turned back on and portions are set again, the preserved per-day foods are used again.
- Disabled state is persisted locally on the device (offline), like template portions and food selections, and is not overwritten by catalog/seed refresh. A group that is enabled with portion 0 remains fully editable/selectable — "off" is distinct from "0".
- No changes to SMAE calculations, shopping-list aggregation, or the catalog.

## Capabilities

### New Capabilities

- (none)

### Modified Capabilities

- `meal-plan-view`: add an off/disabled state per template meal + food group (checkbox locks portions at 0 on all days, field not editable, re-enable starts at 0 without restoring the prior value; per-day foods preserved but inactive), block food selection for disabled slots in the day view, and persist the disabled state locally.

## Impact

- UI: `TemplateScreen` gains the per-row checkbox + locked portion field; `DayScreen` rows for disabled meal + group no longer open the food picker (de-emphasized/inert).
- Data/local settings: persist the set of disabled meal + group combinations locally; turning a group off reuses the existing bulk portion update (portions → 0 on all days, `foodItemId` per day untouched).
- Domain/calculations unchanged: 0-portion slots already contribute zero quantity/macros and are excluded from the shopping list by name.
