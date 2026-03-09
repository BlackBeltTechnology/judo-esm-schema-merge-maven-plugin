# JUDO ESM Schema Merge Maven Plugin - Project Documentation

## Project Overview


**Repository:** BlackBeltTechnology/judo-esm-schema-merge-maven-plugin
**License:** Eclipse Public License 2.0 (EPL-2.0)
**Java Version:** 21
**Build System:** Maven with Maven Wrapper (`mvnw`), flatten-maven-plugin for CI-friendly versioning

1. A Maven plugin that merges ESM (Entity Service Model) entity definitions across split schema/module architectures in the JUDO framework
2. Copies entities, features (attributes and relations), and enumerations from a source schema model into a target model based on a YAML merge descriptor
3. Uses Eclipse EMF for model loading/saving and Epsilon Object Language (EOL) for the actual transformation logic
4. Only adds elements and validates consistency — never removes existing elements from the target model
5. Provides a single Maven goal `merge-schema` bound to the `generate-resources` lifecycle phase

## Code Instructions

1. First think through the problem, read the codebase for relevant files.
2. Before you make any major changes, check in with me and I will verify the plan.
3. Please every step of the way just give me a high level explanation of what changes you made.
4. Make every task and code change you do as simple as possible. We want to avoid making any massive or complex changes. Every change should impact as little code as possible. Everything is about simplicity.
5. Maintain a documentation file that describes how the architecture of the app works inside and out.
6. Never speculate about code you have not opened. If the user references a specific file, you MUST read the file before answering. Make sure to investigate and read relevant files BEFORE answering questions about the codebase. Never make any claims about code before investigating unless you are certain of the correct answer - give grounded and hallucination-free answers.
7. For implementation use TDD (Test-Driven Development): write or update tests first to define the expected behaviour, verify they fail, then write the minimal implementation to make them pass.
8. Use DRY (Don't Repeat Yourself): extract reusable logic into separate classes, utilities, or components. If the same pattern appears in multiple places, refactor it into a shared helper.

## Directory Structure

```
judo-esm-schema-merge-maven-plugin/
├── pom.xml                          # Single-module Maven plugin project
├── mvnw / mvnw.cmd                  # Maven wrapper scripts
├── logback-test.xml                 # Test logging configuration
├── src/
│   └── main/
│       ├── java/.../plugin/
│       │   ├── MavenLog.java        # SLF4J Logger adapter for Maven logging
│       │   ├── MavenURIHandler.java  # EMF URI handler for mvn:// scheme
│       │   └── execute/
│       │       ├── AbstractEpsilonMojo.java    # Base Mojo with Maven component injection
│       │       ├── MergeSchemaModelsMojo.java   # Main plugin goal implementation
│       │       └── model/
│       │           ├── MergeModel.java  # YAML merge descriptor root model
│       │           ├── Entity.java      # Entity definition in merge descriptor
│       │           └── Feature.java     # Feature definition in merge descriptor
│       └── resources/
│           ├── script/merge.eol         # Epsilon EOL merge transformation script
│           └── META-INF/m2e/            # Eclipse M2E lifecycle mapping
├── .github/                             # CI workflows and issue templates
├── .vscode/                             # VS Code settings
└── .zed/                                # Zed editor settings
```

## Core Modules

This is a single-module project (no sub-modules). The codebase is organized into these functional layers:

### Plugin Layer

| Class | Type | Purpose |
|-------|------|---------|
| `MergeSchemaModelsMojo` | Maven Mojo | Main entry point — orchestrates model loading, YAML parsing, EOL execution, and model saving |
| `AbstractEpsilonMojo` | Abstract Mojo | Base class providing Maven component injection (`MavenProject`, `RepositorySystem`, `RepositorySystemSession`, `RemoteRepository` list) |

### Model Layer (YAML Descriptor POJOs)

| Class | Type | Purpose |
|-------|------|---------|
| `MergeModel` | Lombok POJO | Root of the YAML merge descriptor; contains `name`, `permission`, and a collection of `Entity` objects. Has a static `loadYamlURL()` factory method using Jackson YAML |
| `Entity` | Lombok POJO | Represents an entity to merge; has `name` and a collection of `Feature` objects |
| `Feature` | Lombok POJO | Represents a feature (attribute or relation) to merge; has `name` |

### Infrastructure Layer

| Class | Type | Purpose |
|-------|------|---------|
| `MavenLog` | Logger adapter | Implements SLF4J `Logger` interface by delegating to Maven's `Log` API. Used by Epsilon runtime |
| `MavenURIHandler` | EMF URI handler | Resolves `mvn://` URIs to Maven artifacts via Eclipse Aether, then delegates file I/O to NIO filesystem |

### Transformation Layer

| File | Type | Purpose |
|------|------|---------|
| `merge.eol` | Epsilon EOL script | Contains the actual merge logic in three phases: entity creation, feature copying, and two-way relation partner wiring |

## Technology Stack

### Core Technologies
- **Java 21** — compilation source and target
- **Eclipse EMF** (`org.eclipse.emf.ecore.xmi`) — model loading, saving, and manipulation
- **Epsilon** (`epsilon-runtime-execution`, `epsilon-runtime-utils`) — EOL script execution engine
- **JUDO Meta ESM** (`hu.blackbelt.judo.meta.esm.osgi`) — ESM metamodel providing `EntityType`, `DataMember`, `RelationFeature`, `EnumerationType`, etc.
- **Jackson** (`jackson-databind`, `jackson-dataformat-yaml`) — YAML merge descriptor deserialization
- **Lombok** — code generation for POJOs (`@Builder`, `@Getter`, `@Setter`, etc.)
- **Maven Plugin API** / **Maven Plugin Annotations** — plugin development framework
- **Eclipse Aether** — Maven artifact resolution for `mvn://` URI scheme

### Build & Quality
- **Maven Wrapper** (`mvnw`) — reproducible builds without requiring Maven pre-installed
- **flatten-maven-plugin** — CI-friendly versioning via `${revision}` property
- **maven-surefire-plugin** 3.5.1 — test execution with JaCoCo agent
- **JaCoCo** 0.8.12 — code coverage reporting
- **Logback** 1.5.12 — test logging configuration
- **sysout-over-slf4j** — redirects `System.out`/`System.err` to SLF4J during execution

## Build Commands

```bash
# Full build (compile, test, package, install)
./mvnw clean install

# Build without tests
./mvnw clean install -DskipTests

# Run tests only
./mvnw test

# Deploy-only mode (skip install and test)
./mvnw clean deploy -DdeployOnly=true
```

### Maven Profiles

| Profile | Purpose |
|---------|---------|
| `modules` | Active by default unless `-DskipModules=true` |
| `sign-artifacts` | Signs artifacts using `sign-maven-plugin` for release publishing |
| `release-central` | Deploys to Maven Central (OSSRH) via Nexus staging |
| `release-judong` | Deploys to JUDO NG private Nexus repository |
| `generate-github-asciidoc-diagrams` | Generates HTML documentation with PlantUML diagrams |
| `update-source-code-license` | Updates source file license headers (EPL-2.0) |

## Key Configuration Files

| File | Purpose |
|------|---------|
| `pom.xml` | Maven build configuration, dependency management, plugin definitions |
| `logback-test.xml` | Logback configuration for test execution (console appender, info level) |
| `src/main/resources/script/merge.eol` | Core merge transformation logic in Epsilon Object Language |
| `src/main/resources/META-INF/m2e/lifecycle-mapping-metadata.xml` | Eclipse M2E integration — tells Eclipse to ignore the `merge-schema` goal |

## Development Environment

**Required:**
- Java 21 JDK
- Maven 3.8+ (or use the included `./mvnw` wrapper)

**IDE Support:**
- VS Code settings provided in `.vscode/settings.json` (auto-format disabled, auto-build disabled)
- Zed editor settings provided in `.zed/settings.json`

**Surefire JVM Args:** Tests run with `--add-opens` flags for `java.base/java.lang`, `java.base/java.util`, and `java.base/java.time` (required by EMF/Epsilon reflection).

## Git Workflow

- **Main Branch:** `develop`
- **Versioning:** CI-friendly via `${revision}` property (default: `1.0.0-SNAPSHOT`), resolved by `flatten-maven-plugin`
- **Branching:** GitFlow-based — `develop`, `feature/JNG-xxx`, `release/x.y.z`, `bugfix/JNG-xxx`, `support/JNG-xxx`, `master`
- **Commit convention:** Every commit must reference a JIRA ticket (`JNG-xxx`)
- **PRs:** Follow GitHub's standard forking model

## Important Notes

1. The core merge logic lives in `src/main/resources/script/merge.eol` (Epsilon Object Language), not in Java. Modifying merge behavior requires editing this EOL script.
2. The merge operates in three sequential phases: (1) entity creation with ID synchronization, (2) feature copying with type validation, (3) two-way relation partner wiring.
3. The plugin only adds elements — it never deletes existing entities, features, or enumerations from the target model.
4. All YAML descriptor POJOs use Lombok annotations (`@Builder`, `@Getter`, `@Setter`). The `lombok-maven-plugin` runs `delombok` during `generate-sources` for Javadoc generation.
5. The `MavenURIHandler` enables loading EMF models from Maven artifact coordinates using `mvn://group:artifact:version` URI syntax.
6. There are currently no tests in this project.
7. The `MavenLog` adapter bridges Maven's logging API to SLF4J, which is required by the Epsilon runtime execution framework.

## Related Documentation

- [README.md](README.md) — project overview, usage examples, merge descriptor format
- [CONTRIBUTING.md](CONTRIBUTING.md) — development setup, submission guidelines
- [.github/CIFLOW.md](.github/CIFLOW.md) — CI/CD pipeline documentation, branch strategy, version numbering
