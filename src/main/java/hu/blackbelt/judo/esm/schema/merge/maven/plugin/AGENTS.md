# `hu.blackbelt.judo.esm.schema.merge.maven.plugin`

Adapter layer between Maven's runtime services and the Epsilon/EMF stack the merge goal
drives: Maven logging bridged to SLF4J, and Maven artifact coordinates bridged to EMF URIs.
The goal implementations live in `execute/`.

| File | Purpose |
|---|---|
| `MavenLog.java` | Adapts Maven `org.apache.maven.plugin.logging.Log` to `org.slf4j.Logger` so Epsilon runtime output reaches the Mojo. Formats with `String.format`, so callers must pass `%s`, never SLF4J `{}`. `isTraceEnabled()` returns false and every `trace(String…)` overload is a no-op — trace is dropped. Static `determinateLogLevel(Log)` maps Maven verbosity onto Epsilon `LogLevel`, default `INFO`. |
| `MavenURIHandler.java` | Resolves `mvn://` EMF URIs to local artifact files. Extends `URIHandlerImpl`; `canHandle(URI)` accepts scheme `mvn` only, `getArtifactFile(URI)` reads `uri.opaquePart()` as an Aether `DefaultArtifact` and resolves it through `RepositorySystem` to a `file:` URI. Lombok `@Builder` requires `repoSystem`, `repositories`, `repoSession`. I/O delegates to `NioFilesystemnRelativePathURIHandlerImpl`. |
