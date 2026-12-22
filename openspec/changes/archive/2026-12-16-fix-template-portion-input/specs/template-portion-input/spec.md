# Spec Delta

## ADDED Requirements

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