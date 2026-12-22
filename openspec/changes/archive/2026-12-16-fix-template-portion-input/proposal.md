# Proposal

## Why

The portion input fields in the template screen have a broken text input experience:
- Users cannot type normally (cursor jumps, characters disappear, or input is rejected)
- The `VisualTransformation { it }` on the `OutlinedTextField` interferes with normal text composition
- No input filtering allows invalid characters (letters, multiple decimal separators)
- Validation only happens on "Done" action, not during typing
- Local text state management is fragile and causes cursor jumps

## What Changes

- Remove the redundant `VisualTransformation { it }` that breaks normal text composition
- Add a `VisualTransformation` that filters input to only allow digits and a single decimal separator (comma or dot)
- Add proper text state management that doesn't cause cursor jumps
- Add real-time validation feedback (disabled Save/Continue when invalid)
- Keep decimal values with comma or dot, normalize to dot internally

## Capabilities

### Modified Capabilities

- `template-portion-input`: fix the text input behavior for portion fields in the template screen

## Impact

- UI only: TemplateScreen portion input fields
- No data model changes
- No domain logic changes
- Improves UX for editing template portions