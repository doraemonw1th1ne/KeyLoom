# KeyLoom Shared Schemas

This directory holds the **canonical schema definitions** for data serialization contracts shared between:
- `mods/shared-core` & `mods/sampler` (Java JSONL writers & domain models)
- `mods/autobind` (Java prior loaders & constraint solver inputs)
- `analyzer-lab` (Python slice parsers, statistical aggregators & model exporters)

## Schema Versioning & Invariants

- Current contract version: `schema: 1`
- All schema files conform to **JSON Schema Draft 2020-12** with `additionalProperties: false` on record objects.
- **Key-Modifier Tuple Representation**: Physical bindings are modeled as `(key, modifier)` pairs (`NONE`, `SHIFT`, `CONTROL`, `ALT`) for both defaults and user bindings. Unbound actions (`key.keyboard.unknown`) always report `conflictCount: 0`.
- **Conflict Context Preservation**: Normalized `context` includes `CUSTOM` alongside `UNIVERSAL`, `IN_GAME`, `GUI`, and `UNKNOWN`, while `rawContext` (`minLength: 1` when non-null) retains deterministic `IKeyConflictContext` identifiers (`FQN#ENUM_NAME` for enum contexts, `Class.getName()` for non-enum or anonymous classes; never `Class.getSimpleName()` or unstable `Object.toString()` identity hashes).
- **Nullable Localization & Ownership**: `enName`, `enCategory`, and `ownerModId` are explicitly nullable (`string | null`) rather than falling back to synthetic strings when absent from loaded language resources or uninferable from translation key prefixes.
- **Runtime Mod Registry Map**: `manifest.mods` maps resolved `modId` -> resolved runtime version string (including Jar-in-Jar sub-modules and resolved build placeholders from the loader registry).
- **Mid-Session Rebind Emission**: `rebind` records should be diffed and emitted at state-commit hooks (`KeyMapping.resetMapping()` or `Options.save()`) rather than solely `KeyBindsScreen.onClose()`, ensuring compatibility with third-party keybind UIs (e.g., `Visual Keybinder`, `Controlling`).
- **Canonical Keying & Collision Disambiguation in `priors`**: `priors.schema.json` indexes entries directly by canonical `KeyMapping` translation key (`id`), avoiding brittle `modId:id` prefix concatenation. During offline aggregation, namespace-less keys (e.g., `key.special_ability`) must be cross-checked against `ownerModId` to detect and disambiguate semantic collisions across unrelated mods.
- Any breaking change to these schemas must update the contracts here and pass the schema validation suite in `analyzer-lab/tests/`.

## Files

- `manifest.schema.json` — Session header, runtime mod version map, and full `KeyMapping` state snapshot emitted once on world join (`type: "manifest"`).
- `slice.schema.json` — Periodic active-play time-slice bucket with `activeSec`, `wallSec`, `endedAt`, and non-zero key metrics (`type: "slice"`).
- `rebind.schema.json` — Incremental mid-session rebind delta emitted when key assignments change (`type: "rebind"`).
- `priors.schema.json` — Aggregated cross-pack intrinsic profiles and archetype co-occurrence/mutual-exclusion matrix (`known_priors.json`).
- `examples/sample-session.jsonl` — Reference 3-line session log (`manifest` + `slice` + `rebind`).
- `examples/sample-priors.json` — Reference aggregated priors payload conforming to `priors.schema.json`.
