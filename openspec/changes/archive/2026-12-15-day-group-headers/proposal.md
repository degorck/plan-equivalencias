# Proposal

## Why

In the day detail, each meal is a flat list of rows where the food group only appears repeated inside every row's detail text ("Frutas · 1 porciones · …"), so identifying which rows belong to which group requires reading every line. A header per food group inside each meal makes the grouping scannable at a glance.

## What Changes

- In the day detail, show a **header naming the food group above that group's rows within each meal** (e.g. "Frutas" header, then its assigned foods / equivalent remainder; then "Verduras", etc.), keeping the current group order.
- Row detail text **no longer repeats the group name** under its header (e.g. "1 porciones · 0.5 taza" instead of "Frutas · 1 porciones · 0.5 taza").
- All groups keep showing per meal as today — including 0-portion and disabled groups, each with its header and its (possibly equivalent/inert) rows. Split allocations of a group stay grouped under the same header.
- Presentation only: no changes to the picker, template, totals, calculations, shopping list, or stored data. (Based on the synced main specs, which now include `disable-template-groups`, `split-slot-food-portions`, and `two-step-food-picker`.)

## Capabilities

### New Capabilities

- (none)

### Modified Capabilities

- `meal-plan-view`: day detail groups each meal's slots under a header naming the food group, and row details under a header no longer repeat the group name.

## Impact

- UI only: `DayScreen` meal rendering (header per slot/group + simplified row detail strings). No domain, data, navigation, or string-resource changes expected (group names already come from the catalog data in each slot).
