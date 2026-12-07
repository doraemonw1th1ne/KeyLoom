# KeyLoom Shared Schemas

This directory is the **single source of truth** for data contracts shared between:
- `mods/shared-core` & `mods/sampler` (Java JSONL writers & models)
- `mods/autobind` (Java priors & solver inputs)
- `analyzer-lab` (Python slice parsers & model exporters)

## Schema Versioning

- Current contract version: `schema: 1`
- All schema files follow **JSON Schema Draft 2020-12**.
- Any field addition or breaking change to `.jsonl` session records or distilled `known_priors.json` artifacts must update the corresponding schema here and pass the validation tests in `analyzer-lab/tests/`.

## Files

- `manifest.schema.json` — Session header written once on world join (`type: "manifest"`).
- `slice.schema.json` — Periodic active-play time-slice bucket (`type: "slice"`).
- `priors.schema.json` — Distilled cross-pack prior profiles & archetype matrix (`known_priors.json`).
- `examples/sample-session.jsonl` — Reference 2-line session example (`manifest` + `slice`).
