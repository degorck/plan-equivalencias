# Design

## Context

The `TemplateScreen` contains `PortionRow` composables with `OutlinedTextField` for entering portion values. The current implementation has several issues:

1. `VisualTransformation { it }` - This identity transformation interferes with Compose's text composition handling, causing cursor jumps and character loss during input
2. No input filtering - Users can type any character, but validation only occurs on "Done" action
3. Local text state (`var text by remember`) is recreated on recomposition, causing cursor position loss
3. The `keyboardActions.onDone` validation only runs on "Done", not during typing
4. No visual feedback for invalid values during editing

## Goals / Non-Goals

**Goals:**
- Fix text input to work normally (no cursor jumps, no character loss)
- Filter input to only allow valid decimal characters (digits, single comma/dot)
- Normalize comma to dot internally
- Provide real-time validation feedback
- Preserve existing behavior for valid inputs

**Non-Goals:**
- Change the data model or domain logic
- Change the template screen layout or navigation
- Add new features beyond fixing the input UX

## Decisions

### 1. Use `VisualTransformation` for input filtering instead of identity

Replace `VisualTransformation { it }` with a custom `VisualTransformation` that:
- Allows digits (0-9)
- Allows one decimal separator (comma or dot), normalized to dot in the output
- Rejects additional decimal separators
- Rejects all other characters

This approach filters at the composition level, preventing invalid characters from ever entering the text buffer.

### 2. Use `TextFieldValue` transformation for proper cursor handling

The `VisualTransformation` will work with `TextFieldValue` to maintain correct cursor position while filtering.

### 3. Add real-time validation state

Track validity of the current input:
- Valid: non-empty, parses to double >= 0
- Invalid: empty, negative, or malformed
- Show error state on the field when invalid
- Disable save action when any field is invalid

### 4. Normalize comma to dot on input

When user types comma, treat it as dot in the internal representation but show comma in the field (locale-aware). Or normalize to dot immediately for consistency.

### 5. Proper text state management

Instead of `var text by remember { mutableStateOf(...) }` which can cause issues with recomposition, use the `OutlinedTextField`'s internal state via `onValueChange` and `value` parameters properly.

## Implementation Plan

1. Create a `DecimalVisualTransformation` class that filters input
2. Update `PortionRow` to use the new transformation
3. Add validation state to track valid/invalid input
4. Show error state on invalid fields
4. Ensure proper text state management

## Risks / Trade-offs

- **Risk**: Custom `VisualTransformation` might have edge cases with paste operations
  - **Mitigation**: Test paste with valid/invalid content; the transformation will filter pasted text too
- **Risk**: Locale differences (comma vs dot as decimal separator)
  - **Mitigation**: Accept both comma and dot, normalize to dot internally
- **Trade-off**: Filtering at composition level means users can't temporarily have invalid state
  - **Mitigation**: This is actually desired - prevents invalid input entirely

## Migration Plan

- No data migration needed
- Pure UI fix in `TemplateScreen.kt`
- Backward compatible - existing valid data displays correctly