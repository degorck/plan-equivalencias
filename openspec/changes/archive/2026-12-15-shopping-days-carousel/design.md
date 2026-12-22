# Design

## Context

See proposal.md for motivation. Current state: in `ShoppingScreen.kt` the day selector is a fixed, non-scrollable `Row` of seven `FilterChip`s inside the shopping list's `LazyColumn` header. Selection state (`selectedDays`, saveable) defaults from `includedDays` via an initializing `LaunchedEffect`, and aggregated items are computed from that selected set via the existing domain aggregation. The fixed row can clip Sunday (day 7, "D") when the chips do not all fit (narrow screen / larger font scale).

## Goals / Non-Goals

**Goals:**
- Present the seven days as a horizontally scrollable carousel so Sunday is always reachable, even when not all chips fit on screen.
- Preserve existing behavior exactly: multi-day selection, default = included days, manual toggles control aggregation, order Monday–Sunday, same short day labels.
- UI-only change; no data, domain, or persistence changes.

**Non-Goals:**
- Pager / one-day-at-a-time navigation (option B, explicitly not chosen).
- Changing aggregation semantics, `personas`, checks, sharing, or the included-days setting.
- Auto-scrolling to a particular day or persisting carousel scroll position.

## Decisions

- **Carousel = horizontal `LazyRow` of the same `FilterChip`s (in `ShoppingScreen`):** replace the fixed `Row` with a horizontally scrollable `LazyRow` (state via `rememberLazyListState`), items keyed by day index 1..7 in order, same `FilterChip` selected/onClick logic and same `dayShort` labels. Rationale: idiomatic Compose scrolling list, keeps chips lazy/keyed, and a horizontal lazy list nested as a header item inside the vertical `LazyColumn` is allowed (perpendicular axes). (Alt considered: `Row` + `horizontalScroll` modifier — workable for 7 items, but `LazyRow` is the standard carousel/list primitive. Alt rejected: wrapping chips to two rows (`FlowRow`) — changes layout height and does not match the requested carousel. Alt rejected: pager/swipe pages — single-day selection would break multi-day aggregation semantics.)
- **Selection state untouched:** keep `selectedDays` (`rememberSaveable`) and the `includedDays` initialization `LaunchedEffect` exactly as-is; the carousel is presentation-only and reads/writes the same state. Aggregated items therefore recalculate identically.
- **No scroll-position persistence:** scroll state is session-local (`rememberLazyListState`); only the selected-days state remains saveable as today. This avoids extra saved-state plumbing for a purely presentational offset.

## Risks / Trade-offs

- [Sunday off-screen initially, scroll affordance not obvious] → Mitigation: keep compact chip spacing plus end content padding so the row reads as scrollable, and verify on a narrow screen / enlarged font that Sunday can be scrolled into view and tapped (included in tasks verification).
- [Nested lazy containers] → Mitigation: horizontal `LazyRow` inside vertical `LazyColumn` is perpendicular nesting (supported); keep the carousel as a single header item, not per-row.
- [Accessibility] → Mitigation: chips remain individual focusable/selectable elements in day order; do not merge them into a single node.

## Migration Plan

- Code-only UI change; no Room/DataStore migration, no seed change. Deploy by rebuilding/installing the app.
- Rollback: revert the `ShoppingScreen` selector change to the fixed row; user selections/settings are unaffected either way.

## Open Questions

- (none — carousel style resolved with the user as option A: horizontally scrollable carousel preserving multi-selection.)
