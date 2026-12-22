# Spec Delta

## ADDED Requirements

### Requirement: Aggregate split food allocations
The system SHALL aggregate shopping quantities from each selected day slot's assigned food portions: every effective assignment SHALL contribute its assigned portions multiplied by the food's standard portion amount, scaled by the `personas` multiplier and grouped by food item and unit. The unassigned equivalent remainder of a slot SHALL NOT produce an ingredient line.

#### Scenario: Split foods aggregate separately
- **WHEN** a selected day assigns 1 portion of manzana and 1 portion of fresa within a 2-portion Fruta slot
- **THEN** the shopping list includes manzana with quantity based on 1 assigned portion (summed across the selected days with their assignments) and fresa independently, each scaled by `personas`, and no ingredient line for any unassigned remainder

#### Scenario: Disabled assignments contribute zero
- **WHEN** a meal and food group is disabled in the template for selected days
- **THEN** its preserved assignments contribute zero quantity to the shopping list until the group is re-enabled and portions are set above 0
