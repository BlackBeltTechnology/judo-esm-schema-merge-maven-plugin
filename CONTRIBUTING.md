# Contributing to judo-esm-schema-merge-maven-plugin

## Development Environment

### Required Tools

| Tool | Version | Notes |
|------|---------|-------|
| JDK | 21+ | Project compiles with `source` and `target` set to 21 in pom.xml |
| Maven | 3.8+ | Or use the included `./mvnw` wrapper |

Verify your setup:

```bash
java -version    # Should show Java 21+
./mvnw -version  # Should show Maven 3.8+
```

## Code Structure

This is a single-module Maven plugin project (`maven-plugin` packaging). The key source locations are:

| Path | Contents |
|------|----------|
| `src/main/java/.../execute/` | Maven Mojo classes (`MergeSchemaModelsMojo`, `AbstractEpsilonMojo`) |
| `src/main/java/.../execute/model/` | YAML merge descriptor POJOs (`MergeModel`, `Entity`, `Feature`) |
| `src/main/java/.../plugin/` | Infrastructure (`MavenLog`, `MavenURIHandler`) |
| `src/main/resources/script/` | Epsilon EOL transformation script (`merge.eol`) |

```mermaid
graph TD
    subgraph "Maven Plugin Layer"
        A[AbstractEpsilonMojo] --> B[MergeSchemaModelsMojo]
    end
    subgraph "Model Layer"
        C[MergeModel] --> D[Entity]
        D --> E[Feature]
    end
    subgraph "Infrastructure"
        F[MavenLog]
        G[MavenURIHandler]
    end
    subgraph "Transformation"
        H["merge.eol (EOL Script)"]
    end

    B --> C
    B --> F
    B --> G
    B --> H
```

## Submission Guidelines

### Submitting an Issue

Before creating a new issue, search the [issue tracker](https://github.com/BlackBeltTechnology/judo-esm-schema-merge-maven-plugin/issues) — the problem may already be reported or resolved.

To help us reproduce the bug, please include:

- Output of `java -version` and `mvn -version`
- Your `pom.xml` or `.flattened-pom.xml` (when applicable)
- A minimal use-case that fails

> **Important:** A minimal reproduction scenario is essential for timely investigation. We need to isolate the problem before we can fix it.

File new issues using the [issue form](https://github.com/BlackBeltTechnology/judo-esm-schema-merge-maven-plugin/issues/new/choose).

### Submitting a PR

This project follows [GitHub's standard forking model](https://guides.github.com/activities/forking/). Fork the project to submit pull requests.

For details about the CI pipeline, see the [CI Flow documentation](.github/CIFLOW.md).

## Commands

### Run Tests

```bash
./mvnw clean test
```

### Run Full Build

```bash
./mvnw clean install
```
