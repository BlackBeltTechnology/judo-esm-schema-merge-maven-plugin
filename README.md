# JUDO ESM Schema Merge Maven Plugin

A Maven plugin that merges entity definitions across split schema/module architectures in the [JUDO framework](https://github.com/BlackBeltTechnology). It copies entities, features (attributes and relations), and enumerations from a **source schema model** into a **target model**, guided by a YAML merge descriptor.

The plugin only **adds** elements and **validates consistency** between source and target — it never removes existing elements from the target.

## How It Works

The merge process takes three inputs:

| Parameter | Description |
|-----------|-------------|
| `schemaModelFile` | The source ESM model to copy entities **from** |
| `targetModelFile` | The destination ESM model to merge **into** |
| `mergeModelFile` | A YAML descriptor defining **which** entities and features to merge |

The plugin loads both EMF models, parses the YAML descriptor, then executes an [Epsilon Object Language (EOL)](https://eclipse.dev/epsilon/doc/eol/) transformation script that performs a three-phase merge: entity creation, feature copying, and two-way relation partner assignment.

```mermaid
sequenceDiagram
    participant Maven as Maven Build
    participant Mojo as MergeSchemaModelsMojo
    participant YAML as MergeModel (YAML)
    participant EMF as EMF Runtime
    participant EOL as merge.eol Script

    Maven->>Mojo: execute() at generate-resources phase
    Mojo->>EMF: Load schema model (schemaModelFile)
    Mojo->>EMF: Load target model (targetModelFile)
    Mojo->>YAML: Parse merge descriptor (mergeModelFile)
    Mojo->>EOL: Execute merge.eol with SCHEMA + TARGET contexts
    EOL->>EOL: Phase 1: Create missing entities & enumerations
    EOL->>EOL: Phase 2: Copy features (attributes, relations)
    EOL->>EOL: Phase 3: Wire two-way relation partners
    EOL->>EMF: Commit changes
    Mojo->>EMF: Save merged target model (XML/UTF-8)
```

## Usage

### Command Line

```bash
mvn hu.blackbelt.judo:judo-esm-schema-merge-maven-plugin:1.0.0-SNAPSHOT:merge-schema \
   -DschemaModelFile=../Schema/model/Schema.model \
   -DtargetModelFile=model/Finance.model \
   -DmergeModelFile=model/merge.yml
```

### In pom.xml

```xml
<plugin>
    <groupId>hu.blackbelt.judo</groupId>
    <artifactId>judo-esm-schema-merge-maven-plugin</artifactId>
    <version>LATEST</version>
    <executions>
        <execution>
            <goals>
                <goal>merge-schema</goal>
            </goals>
            <configuration>
                <schemaModelFile>../Schema/model/Schema.model</schemaModelFile>
                <targetModelFile>model/Finance.model</targetModelFile>
                <mergeModelFile>model/merge.yml</mergeModelFile>
            </configuration>
        </execution>
    </executions>
</plugin>
```

## Merge Descriptor Format

The YAML merge file lists which entities and features to copy from the schema into the target:

```yaml
entities:

- name: Address
  features:
      - name: active
      - name: addressInformation
      - name: city
      - name: country
      - name: isBilling
      - name: isDelivery
      - name: isHeadquarters
      - name: isPostal
      - name: notes
      - name: postalCode
- name: BankAccount
  features:
      - name: accountNumber
      - name: active
      - name: bankName
      - name: currency
```

## Architecture

```mermaid
classDiagram
    class AbstractEpsilonMojo {
        +MavenProject project
        +RepositorySystem repoSystem
        +RepositorySystemSession repoSession
        +List~RemoteRepository~ repositories
        +Logger log
    }
    class MergeSchemaModelsMojo {
        +File schemaModelFile
        +File targetModelFile
        +File mergeModelFile
        +execute()
        +calculateEsm2PsmTransformationScriptURI() URI
    }
    class MergeModel {
        +String name
        +String permission
        +Collection~Entity~ entities
        +loadYamlURL(URL) MergeModel
    }
    class Entity {
        +String name
        +Collection~Feature~ features
    }
    class Feature {
        +String name
    }
    class MavenLog {
        +info(), debug(), warn(), error()
    }
    class MavenURIHandler {
        +canHandle(URI) boolean
        +createInputStream(URI) InputStream
    }

    AbstractEpsilonMojo <|-- MergeSchemaModelsMojo
    MergeSchemaModelsMojo --> MergeModel : parses YAML into
    MergeSchemaModelsMojo --> MavenLog : logging adapter
    MergeSchemaModelsMojo --> MavenURIHandler : resolves mvn:// URIs
    MergeModel --> Entity : contains
    Entity --> Feature : contains
```

### Merge EOL Script Phases

The core transformation logic lives in `src/main/resources/script/merge.eol`, not in Java. It operates in three phases:

1. **Entity creation** — iterates merge descriptor entities; creates missing entities in TARGET and synchronizes IDs for existing ones. Also creates missing `EnumerationType` instances with their members.
2. **Feature copying** — for each entity, copies missing `DataMember` (attributes) and `RelationFeature` (one-way / two-way relations) from SCHEMA to TARGET. Validates consistency between source and target feature types.
3. **Relation partner wiring** — for newly added `TwoWayRelationMember` features, sets the `partner` reference to complete bidirectional associations.

## Dependency Graph

```mermaid
graph LR
    subgraph External
        EMF["Eclipse EMF<br/>(model loading/saving)"]
        Epsilon["Epsilon EOL<br/>(transformation engine)"]
        EsmMeta["judo-meta-esm<br/>(ESM metamodel)"]
        EpsilonRT["epsilon-runtime<br/>(execution framework)"]
        Jackson["Jackson YAML<br/>(merge descriptor parsing)"]
        MavenAPI["Maven Plugin API<br/>(plugin lifecycle)"]
        Aether["Eclipse Aether<br/>(artifact resolution)"]
    end
    subgraph Plugin
        Mojo["MergeSchemaModelsMojo"]
        URIHandler["MavenURIHandler"]
        Model["MergeModel / Entity / Feature"]
        Script["merge.eol"]
    end
    Mojo --> EMF
    Mojo --> Epsilon
    Mojo --> EsmMeta
    Mojo --> EpsilonRT
    Mojo --> MavenAPI
    Model --> Jackson
    URIHandler --> Aether
    Script --> Epsilon
```

## Build

```bash
# Full build (uses Maven wrapper)
./mvnw clean install

# Skip tests
./mvnw clean install -DskipTests

# Run tests only
./mvnw test
```

> **Note:** This project requires Java 21. The pom.xml uses CI-friendly versioning via `${revision}` and the `flatten-maven-plugin`.
