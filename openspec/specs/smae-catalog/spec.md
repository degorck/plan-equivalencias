# smae-catalog Specification

## Purpose

Provide a local, versioned catalog of Mexican food equivalents (SMAE/IMSS) — food groups with per-portion macro bases and food items with standard portions — that the app uses for calculations and that can be refreshed without rewriting plan data.

## Requirements

### Requirement: Seed catalog on first run
The system SHALL bundle a versioned SMAE catalog seed (food groups and food items) and populate the local store from it on first run so the app works fully offline.

#### Scenario: First launch populates catalog
- **WHEN** the app launches and no catalog data exists locally
- **THEN** the system loads the bundled seed and stores the food groups and food items locally with the seed's catalog version

#### Scenario: Existing catalog is not overwritten on normal launch
- **WHEN** the app launches and catalog data already exists locally
- **THEN** the system keeps the existing catalog data unchanged

### Requirement: Food groups define per-portion equivalents
The system SHALL store each food group with a stable identifier, a display name, and a per-portion equivalent macro base (kcal, protein, lipids, carbohydrates) used as the source for macro calculations.

#### Scenario: Group provides its equivalent base
- **WHEN** a food group is read from the catalog
- **THEN** the system provides its name and its per-portion macro base (kcal, protein, lipids, carbohydrates)

### Requirement: Food items define standard portions
The system SHALL store each food item with its food group, name, standard portion amount, and unit, representing one equivalent portion within that group.

#### Scenario: Item provides portion information
- **WHEN** a food item is read from the catalog
- **THEN** the system provides its group, name, portion amount, and unit

### Requirement: Catalog is refreshable independent of plan data
The system SHALL support refreshing catalog data (groups and items) by applying a newer versioned catalog seed without deleting or rewriting the user's plan data.

#### Scenario: Catalog refresh updates catalog but preserves plan
- **WHEN** a catalog seed with a newer version than the locally stored catalog is applied
- **THEN** the system updates food group and food item data to match the newer seed and preserves existing plan slots and settings

#### Scenario: Older or same catalog version is not applied
- **WHEN** a catalog seed with a version older than or equal to the locally stored catalog is applied
- **THEN** the system keeps the existing catalog data unchanged
