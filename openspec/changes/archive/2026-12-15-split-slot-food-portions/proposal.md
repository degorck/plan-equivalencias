# Proposal

## Why

Today each day slot (meal + food group) can name only one concrete food, so a template portion of 2 fruit portions must be all apple or all strawberry. Letting the user split a slot's portions across several foods of the same group matches how people actually eat and keeps quantities, macros, and the shopping list accurate.

## What Changes

- Per day, allow assigning portions of a meal + group slot to **multiple concrete foods** of that group (e.g. template Fruta = 2 → manzana 1 + fresa 1). Assignments are decimals ≥ 0 entered per food in the day picker with Save/Cancel; their sum **must not exceed** the slot's template portions. Unassigned remainder stays as the unnamed equivalent.
- Day view shows one row per assigned food (quantity = assigned portions × that food's standard portion) plus an equivalent row only when a remainder exists. Slot macros still use the slot's total template portions × group base (assigned + remainder).
- **BREAKING (data model):** a slot no longer holds a single `foodItemId`; per-food allocations are stored per slot. Existing single-food selections migrate to an allocation of all current slot portions for that food; slots with no food remain fully equivalent. (Migration must preserve the existing plan — no destructive wipe.)
- If template portions are later lowered below a day's assigned sum, allocations are **trimmed newest-first** (most recently saved allocation reduced first, allocations reaching 0 removed) until they fit — confirmed option B. The disabled-group flow is exempt: turning a group off still preserves its allocations inactive (not trimmed) until re-enabled portions are set.
- Disabled template groups keep the current rule: their slots show allocations preserved at effective 0 and the picker does not open.
- Shopping list aggregates each allocation's quantity (scaled by personas) per food + unit; the equivalent remainder never enters the list.

## Capabilities

### New Capabilities

- (none)

### Modified Capabilities

- `meal-plan-view`: split a slot's template portions across multiple concrete foods per day (sum ≤ template portions, remainder as equivalent), show one row per allocation, trim allocations newest-first when template portions are lowered, and persist allocations locally. (Built on `disable-template-groups`, which should be synced/archived first.)
- `shopping-list`: aggregate shopping quantities from per-food allocations within each slot instead of a single food per slot.

## Impact

- Data: new per-slot allocation storage + Room migration from the current single-`foodItemId` model (v1 → v2 with a real migration; seed/importer and catalog unchanged). Template bulk portion updates gain trimming; the disable path must not trim.
- Domain/UI: `SlotCalc`/`calcDay` expand allocations + remainder; `aggregateShopping` sums effective allocation quantities; the day picker changes from single-radio immediate-select to per-food amounts with Save/Cancel and sum validation.
- No new dependencies, no backend; SMAE catalog and macro formulas unchanged.
