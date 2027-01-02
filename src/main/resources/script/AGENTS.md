# AGENTS.md — `src/main/resources/script`

Epsilon EOL script used by the schema merge goal.

| File | Purpose |
| --- | --- |
| `merge.eol` | Copies `SCHEMA` entities, features, enumerations and ids into `TARGET` from `mergeModel`. Defects: the generalization check throws "not defined in target" when the super type is in the target; `getTargetEnumMember` runs on the source `enumType`; `ref.target` is set to the source `entityToCopy`. |
