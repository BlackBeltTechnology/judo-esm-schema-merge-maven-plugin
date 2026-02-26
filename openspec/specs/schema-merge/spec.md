# Schema Merge Specification

## Purpose

Provides a Maven plugin goal (`merge-schema`) that merges ESM entity definitions, features (attributes and relations), and enumerations from a source schema model into a target model, based on a YAML merge descriptor.

## Architecture

The plugin is implemented as a single Maven Mojo (`MergeSchemaModelsMojo`) extending `AbstractEpsilonMojo`. It loads two EMF models (SCHEMA and TARGET) via `EsmModel.loadEsmModel()`, parses a YAML merge descriptor into `MergeModel` → `Entity` → `Feature` POJOs, and executes an Epsilon EOL transformation script (`merge.eol`) that performs the actual merge in three phases.

Key classes:
- `MergeSchemaModelsMojo` — Maven goal entry point, orchestrates the full merge lifecycle
- `AbstractEpsilonMojo` — provides Maven component injection (`RepositorySystem`, `RepositorySystemSession`, `RemoteRepository` list)
- `MergeModel` — root YAML descriptor POJO with `loadYamlURL(URL)` factory method
- `Entity` — entity descriptor with `name` and `Collection<Feature>`
- `Feature` — feature descriptor with `name`
- `MavenLog` — SLF4J Logger adapter wrapping Maven's `Log` API
- `MavenURIHandler` — EMF URI handler resolving `mvn://` URIs via Eclipse Aether

## Requirements

### Requirement: Entity creation and ID synchronization

The plugin SHALL create entities in the target model that exist in the source schema but not yet in the target, and SHALL synchronize entity IDs between source and target for existing entities.

#### Scenario: Entity does not exist in target
- **GIVEN** a merge descriptor listing entity "Address" and the target model does not contain an entity named "Address"
- **WHEN** the merge-schema goal executes
- **THEN** a new `EntityType` named "Address" is created in the target model's `entities` package with the same `name`, `createable`, `updateable`, `deleteable`, `abstract` properties and ID as the source entity

#### Scenario: Entity already exists in target with different ID
- **GIVEN** a merge descriptor listing entity "Address" and the target model already contains an entity named "Address" with a different ID
- **WHEN** the merge-schema goal executes
- **THEN** the target entity's ID is updated to match the source entity's ID

#### Scenario: Source entity not found
- **GIVEN** a merge descriptor listing entity "NonExistent" that does not exist in the source schema model
- **WHEN** the merge-schema goal executes
- **THEN** an exception is thrown with message "Entity: NonExistent does not exist in schema"

### Requirement: Feature copying

The plugin SHALL copy features (DataMember attributes and RelationFeature relations) from source entities to target entities for features listed in the merge descriptor that do not yet exist in the target.

#### Scenario: DataMember attribute does not exist in target
- **GIVEN** entity "Address" in the merge descriptor lists feature "city" and "city" is a `DataMember` in the source schema but does not exist in the target entity
- **WHEN** the merge-schema goal executes
- **THEN** a new `DataMember` is created in the target entity with `name`, `required`, `memberType`, `defaultExpression`, `getterExpression`, `identifier`, `dataType`, and ID copied from the source

#### Scenario: OneWayRelationMember does not exist in target
- **GIVEN** entity "Order" in the merge descriptor lists feature "customer" and "customer" is a `OneWayRelationMember` in the source schema
- **WHEN** the merge-schema goal executes
- **THEN** a new `OneWayRelationMember` is created in the target entity with `target`, `lower`, `upper`, `relationKind`, `memberType`, `createable`, `updateable`, `deleteable`, `reverseCascadeDelete`, `defaultExpression`, `rangeExpression`, `rangeType`, and `getterExpression` copied from the source

#### Scenario: TwoWayRelationMember does not exist in target
- **GIVEN** entity "Order" lists feature "items" which is a `TwoWayRelationMember` in the source schema
- **WHEN** the merge-schema goal executes
- **THEN** a new `TwoWayRelationMember` is created with the same properties as a one-way relation, plus in phase 3 the `partner` reference is wired to the corresponding feature in the partner entity

#### Scenario: Feature already exists in target
- **GIVEN** entity "Address" lists feature "city" and the target entity already has a feature named "city"
- **WHEN** the merge-schema goal executes
- **THEN** the existing feature's ID is synchronized with the source, and no new feature is created

### Requirement: Enumeration type handling

The plugin SHALL create enumeration types and their members in the target model when a merged DataMember references an EnumerationType.

#### Scenario: Enumeration type does not exist in target
- **GIVEN** a DataMember feature references an `EnumerationType` named "Currency" in the source schema, and no "Currency" enumeration exists in the target
- **WHEN** the merge-schema goal executes
- **THEN** a new `EnumerationType` named "Currency" is created in the target with all its `EnumerationMember` entries (name, ordinal, ID) copied from the source

#### Scenario: Enumeration member missing in target
- **GIVEN** an `EnumerationType` "Currency" exists in the target but is missing member "EUR" that exists in the source
- **WHEN** the merge-schema goal executes
- **THEN** a new `EnumerationMember` with name "EUR" is added to the target enumeration with the correct ordinal and ID

### Requirement: Consistency validation

The plugin SHALL validate consistency between source and target features after merging and throw exceptions on type mismatches.

#### Scenario: Feature type mismatch
- **GIVEN** entity "Address" lists feature "city" which is a `DataMember` in the source but a `RelationFeature` in the target
- **WHEN** the merge-schema goal executes
- **THEN** an exception is thrown with message "Feature type mismatch: city in Address"

#### Scenario: Relation target entity missing
- **GIVEN** a relation feature references target entity "Customer" but "Customer" is not in the target model
- **WHEN** the merge-schema goal executes
- **THEN** an exception is thrown with message "Relation target entity not found: Customer"

### Requirement: YAML merge descriptor loading

`MergeModel.loadYamlURL(URL)` SHALL parse a YAML file into a `MergeModel` object containing entities and their features using Jackson YAML deserialization.

#### Scenario: Valid YAML file
- **GIVEN** a YAML file with `entities` containing named entities with named features
- **WHEN** `MergeModel.loadYamlURL()` is called
- **THEN** a `MergeModel` is returned with the correctly deserialized entity and feature collections

#### Scenario: YAML file not found
- **GIVEN** a URL pointing to a non-existent YAML file
- **WHEN** `MergeModel.loadYamlURL()` is called
- **THEN** a warning is logged and `null` is returned (no exception thrown)

#### Scenario: Malformed YAML file
- **GIVEN** a URL pointing to an invalid YAML file
- **WHEN** `MergeModel.loadYamlURL()` is called
- **THEN** an `IllegalArgumentException` is thrown with message "Yaml file read error: ..."

### Requirement: Maven artifact URI resolution

`MavenURIHandler` SHALL resolve `mvn://` URIs to local file system paths by resolving Maven artifact coordinates via Eclipse Aether.

#### Scenario: Valid Maven artifact URI
- **GIVEN** a URI with scheme `mvn` and opaque part containing valid Maven coordinates (e.g., `mvn:group:artifact:version`)
- **WHEN** `canHandle(URI)` is called
- **THEN** it returns `true`

#### Scenario: Non-Maven URI
- **GIVEN** a URI with scheme `file` or `http`
- **WHEN** `canHandle(URI)` is called
- **THEN** it returns `false`

### Requirement: Model persistence

The plugin SHALL save the merged target model as XML with UTF-8 encoding and XML declaration.

#### Scenario: Successful merge and save
- **GIVEN** a successful merge execution
- **WHEN** the merge completes
- **THEN** the target model file is saved with `OPTION_DECLARE_XML=true`, `OPTION_ENCODING=UTF-8`, and `OPTION_KEEP_DEFAULT_CONTENT=true`
