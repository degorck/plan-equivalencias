# Template Portion Input Specification

## Purpose

TBD - Update purpose after archive.

## Requirements

### Requirement: Valid decimal input for portion fields
The system SHALL allow users to enter decimal portion values normally in the template screen portion fields.

#### Scenario: Type digits and decimal separator
- **WHEN** the user types digits (0-9) and a decimal separator (comma or dot)
- **THEN** the characters appear in the field normally without cursor jumps or character loss

#### Scenario: Only valid characters accepted
- **WHEN** the user types a letter or invalid symbol
- **THEN** the character is rejected and does not appear in the field

#### Scenario: Single decimal separator
- **WHEN** the user types a second decimal separator (comma or dot)
- **THEN** the second separator is rejected

#### Scenario: Comma and dot both accepted
- **WHEN** the user types either comma (,) or dot (.) as decimal separator
- **THEN** both are accepted and normalized internally to dot

#### Scenario: Paste valid decimal
- **WHEN** the user pastes a valid decimal number (e.g., "1.5" or "1,5")
- **THEN** the value is accepted and normalized

#### Scenario: Paste invalid text rejected
- **WHEN** the user pastes text containing letters or multiple separators
- **THEN** the paste is rejected or sanitized to valid decimal

### Requirement: Real-time validation feedback
The system SHALL provide immediate visual feedback when the portion value is invalid.

#### Scenario: Invalid value shows error state
- **WHEN** the field contains an invalid value (empty, negative, or malformed)
- **THEN** the field shows an error indication and the template cannot be saved with this value

#### Scenario: Valid value clears error
- **WHEN** the user corrects an invalid value to a valid decimal >= 0
- **THEN** the error indication disappears and the value can be saved

### Requirement: Portion edit commits on focus loss
The system SHALL persist a valid portion value when its input field loses focus, without requiring the user to press Enter or a keyboard done action.

#### Scenario: Moving to another field saves the previous value
- **WHEN** the user types a valid portion in one field and taps or tabs to another portion field
- **THEN** the first value is persisted at the edited value even though Enter was not pressed

#### Scenario: Leaving the field by tapping elsewhere saves the value
- **WHEN** the user edits a valid portion and taps another control or a non-editable area so the field loses focus
- **THEN** the edited value is persisted

#### Scenario: Explicit done still commits immediately
- **WHEN** the user presses Enter or the keyboard done action while a portion field is focused with a valid value
- **THEN** the value is persisted immediately without waiting for the field to lose focus

### Requirement: Pending portion edits commit on leaving the template
The system SHALL persist a valid edited portion that has not otherwise been committed before the template screen is closed.

#### Scenario: Back navigation saves a focused edit
- **WHEN** the user types a valid value in a portion field and then closes the template while that field is still focused
- **THEN** the value is persisted before the template closes

#### Scenario: Reopening shows the committed value
- **WHEN** the template is reopened after an edit that was committed on focus loss or on screen exit
- **THEN** the field and the macro summary show the committed value with no leftover uncommitted preview

### Requirement: Invalid portion text is never committed
The system SHALL NOT persist an empty or invalid portion value when the field loses focus or the screen is closed, and SHALL keep the error indication until the value is corrected.

#### Scenario: Focus loss with invalid text keeps the last saved value
- **WHEN** the user clears a portion field or leaves invalid text in it and moves focus elsewhere
- **THEN** no new value is persisted, the field shows its error state, and the macro summary keeps the last valid value

#### Scenario: Leaving the screen discards invalid text
- **WHEN** the user closes the template while a field contains invalid or empty text
- **THEN** the stored portion remains unchanged and reopening the template shows the stored value
