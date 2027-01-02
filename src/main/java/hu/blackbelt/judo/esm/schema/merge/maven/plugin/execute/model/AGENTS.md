# AGENTS.md — `src/main/java/hu/blackbelt/judo/esm/schema/merge/maven/plugin/execute/model`

Plain Lombok models that hold the merge definition read from YAML.

| File | Purpose |
| --- | --- |
| `Entity.java` | Lombok POJO for one merge entity: `name` and `features` (a `Collection` of `Feature`). `mergeEntityBuilder` is the builder entry point. `@ToString(exclude = "parser")` names a field the class does not have. |
| `Feature.java` | Lombok POJO with only `name`. `mergeFeatureBuilder` is the builder entry point. Imports `java.util.Collection` without using it. |
| `MergeModel.java` | Loads the merge YAML with Jackson `YAMLFactory` in `loadYamlURL(URL)`. A missing file returns `null` with a warning; other read errors throw `IllegalArgumentException`. The stream is not closed explicitly; Jackson `readValue` closes it by default. The Javadoc on the type describes a generator model, not the merge model. |
