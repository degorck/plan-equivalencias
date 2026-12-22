# Design

## Context

See proposal.md for motivation. Current state in `DayScreen.kt`: each meal is a `Card` whose slots are rendered flat — for each slot (one food group) its allocation/remainder rows show a detail string prefixed with the group name (`"${slot.groupName} · X porciones · qty unit"`), followed by a divider. There is no per-group heading, so group boundaries are only recoverable by reading each row's prefix. All 9 groups render per meal today (including 0-portion and disabled slots), in slot order from the data layer.

## Goals / Non-Goals

**Goals:**
- Render a header naming the food group above each slot's rows inside every meal card, preserving current group order.
- Remove the now-redundant group-name prefix from row detail text under the header.
- Keep every group visible per meal (0-portion, disabled, no-allocation slots included) with their existing row content, tap behavior, and totals.

**Non-Goals:**
- A single top-of-day legend instead of per-meal grouping (explicitly chosen against), color-coding groups, or collapsing/expanding groups.
- Any change to slot/row ordering logic, picker, template, domain calculations, or data.

## Decisions

- **Header emitted per slot in the existing meal loop:** in `DayScreen`'s `meal.slots.forEachIndexed`, emit the group header (`slot.groupName`) once per slot before that slot's rows — a semibold small title (e.g. `titleSmall`, `onSurfaceVariant`/primary-tinted), with extra top spacing between slot blocks (not before the first), plus `semantics { heading() }` so screen readers can navigate by group. Rationale: one slot == one group in the model, so the header naturally sits above exactly its allocation/remainder/equivalent rows (split foods stay grouped), and no regrouping/sorting logic is introduced. (Alt rejected: regrouping all rows by group at the meal level — same visual result but new grouping code for no benefit since slots are already one-per-group.)
- **Drop the group prefix from row details:** the three detail constructions (allocated rows, remainder row, no-allocation equivalent row) stop prepending `"${groupName} · "`, keeping portions/quantity/unit text unchanged. The header carries identity, so no information is lost.
- **Disabled/zero groups keep header + rows:** header renders for every slot like today; disabled slots additionally de-emphasize the header with the same reduced alpha as their rows (still readable, still non-interactive — header itself is never clickable).
- **Keep existing dividers/spacing otherwise:** per-row `HorizontalDivider` and row tap targets are untouched, so picker opening and disabled inertness behave exactly as before.

## Risks / Trade-offs

- [Longer day page (45 headers across 5 meals)] → Accepted trade-off for scannability; headers are compact single-line text with modest spacing.
- [Header mistaken for a tappable row] → Mitigation: header uses heading styling/semantics and no click handler; only food rows are clickable as today.

## Migration Plan

- Presentation-only code change; no data/domain migration. Rollback is a code revert.

## Open Questions

- (none — per-meal group headers and removing the repeated group prefix confirmed with the user.)
