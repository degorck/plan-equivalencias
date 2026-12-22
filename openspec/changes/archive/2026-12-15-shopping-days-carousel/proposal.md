# Proposal

## Why

In the shopping list, the fixed row of day chips does not clearly show Sunday: on narrow screens or with larger text the last chip can be clipped/cut off, making Sunday hard or impossible to select. Presenting the days as a horizontally scrollable carousel keeps all seven days reachable without losing the current multi-day selection behavior.

## What Changes

- Replace the fixed (non-scrollable) row of day chips in the shopping list with a horizontally scrollable carousel (option A, confirmed by the user).
- Keep multi-selection of days and the existing default: the shopping-list day selection defaults to the days marked as included in the plan, and manual selection still controls which days are aggregated.
- Make all seven days (Monday–Sunday) reachable by scrolling, so Sunday is never clipped off-screen.
- No changes to aggregation, `personas` scaling, checks, sharing, data, or domain calculations.

## Capabilities

### New Capabilities

- (none)

### Modified Capabilities

- `shopping-list`: the day selector is presented as a horizontally scrollable carousel so every day (including Sunday) remains visible/reachable, while preserving multi-day selection with the default following the included days.

## Impact

- UI only: `ShoppingScreen` day selector presentation (fixed row → horizontally scrollable carousel of the same day chips). No data/domain/API changes, no new dependencies.
- Existing specs/behavior preserved: default day selection follows included days; manual toggles still determine which days are aggregated.
