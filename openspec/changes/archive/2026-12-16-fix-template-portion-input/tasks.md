# Tasks

## 1. Fix text input in template portion fields

- [x] 1.1 Create `DecimalVisualTransformation` class that filters input to only allow digits, single decimal separator (comma or dot), normalizes comma to dot, and maintains cursor position
- [x] 1.2 Update `PortionRow` in `TemplateScreen.kt` to use the new `DecimalVisualTransformation` instead of `VisualTransformation { it }`
- [x] 1.3 Fix text state management in `PortionRow` to properly use `OutlinedTextField` value/onValueChange without local mutable state that causes cursor jumps
- [x] 1.4 Add real-time validation: track if current input is valid (non-empty, parses to double >= 0), show error state on field when invalid
- [x] 1.5 Verify `./gradlew assembleDebug` succeeds

## 2. Verification

- [x] 2.1 Run `./gradlew test` and `./gradlew assembleDebug` (both succeed)
- [x] 2.2 Install on device/emulator and verify:
  - Can type digits normally (0-9) without cursor jumps
  - Can type comma or dot as decimal separator
  - Second decimal separator is rejected
  - Letters and special characters are rejected
  - Comma is normalized to dot internally
  - Paste valid decimal works, invalid paste is rejected/sanitized
  - Error state shows for invalid values, clears when corrected
  - Template can be saved with valid values
  - Existing valid values display correctly