# `…merge.maven.plugin.execute`

Mojo layer. Holds the plugin's single goal and the abstract base that injects the Maven and
Aether services the Epsilon runtime needs. YAML descriptor POJOs live in `model/`.

| File | Purpose |
|---|---|
| `AbstractEpsilonMojo.java` | Base `AbstractMojo` injecting `MavenProject project`, `@Component RepositorySystem repoSystem`, `RepositorySystemSession repoSession`, `List<RemoteRepository> repositories`; the last two are `required`, so a subclass goal cannot run outside a resolvable session. Field `log` wraps `getLog()` in `MavenLog`. Static initialiser runs `SysOutOverSLF4J.sendSystemOutAndErrToSLF4J()` once per classloader. |
| `MergeSchemaModelsMojo.java` | `@Mojo(name = "merge-schema", defaultPhase = GENERATE_RESOURCES)` — the plugin's only goal. Requires `schemaModelFile`, `targetModelFile`, `mergeModelFile`; loads both as `EsmModel`, binds them as Epsilon models `SCHEMA` and `TARGET`, injects `esmUtils` and the parsed `mergeModel`, runs `merge.eol`, then rewrites `targetModelFile` in place. → see `MergeSchemaModelsMojo.AGENTS.md` |
