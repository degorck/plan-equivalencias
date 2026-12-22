# Spec Delta

## ADDED Requirements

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
