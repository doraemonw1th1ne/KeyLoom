# KeyLoom（织键）

A modern Minecraft keybind management suite featuring **KeyLoom: AutoBind** (modern UI, radial menu & smart constraint solver), **KeyLoom: Sampler** (local time-slice sampling), and **KeyLoom: Analyzer Lab** (offline analysis & cross-pack model training).

## Suite Components

| Component | Path | Description |
| :--- | :--- | :--- |
| **KeyLoom: AutoBind** | [`mods/autobind`](mods/autobind) | Client-side keybind management mod: virtual keyboard UI, conflict & custom radial menus, smart conflict solver, and clean preset export/import. |
| **KeyLoom: Sampler** | [`mods/sampler`](mods/sampler) | Lightweight, zero-dependency, read-only `KeyMapping` local time-slice sampling mod for collecting real modpack usage profiles. |
| **KeyLoom: Analyzer Lab** | [`analyzer-lab`](analyzer-lab) | Offline Python toolkit for time-slice aggregation, heat/burst scoring, archetype co-occurrence analysis, and lightweight cross-pack prior export. |
| **Shared Core** | [`mods/shared-core`](mods/shared-core) | Pure Java core shared across KeyLoom mods (schema models, `KeyMapping` abstractions, constraint solver). |
| **Shared Schemas** | [`schema`](schema) | Single source of truth JSON Schemas (`manifest`, `slice`, `priors`) shared between Java mods and Python tooling. |

## Privacy & Local-First Guarantees (`KeyLoom: Sampler`)

`KeyLoom: Sampler` performs **local time-slice sampling** only:
- **100% Local Plain-Text Output**: Writes compact `.jsonl` session files locally for player self-inspection or voluntary sharing.
- **Zero Network Access**: No background uploads, telemetry endpoints, or analytics servers.
- **Read-Only Observation**: Observes `KeyMapping` action consumption counts, hold durations, screen context (`IN_GAME` / `GUI`), and main-hand mod ID without altering gameplay or capturing raw keystrokes or chat text.

## Monorepo Structure

```text
KeyLoom/
├── README.md
├── LICENSE
├── docs/                   # Architecture & design documentation
├── schema/                 # Shared JSON Schema contracts & examples
├── mods/                   # Java / Gradle multi-project mods
│   ├── shared-core/        # Shared POJOs, abstractions & solver logic
│   ├── sampler/            # KeyLoom: Sampler (common / fabric / neoforge / forge)
│   └── autobind/           # KeyLoom: AutoBind (common / fabric / neoforge / forge)
├── analyzer-lab/           # KeyLoom: Analyzer Lab (Python / uv)
│   ├── src/keyloom_lab/
│   ├── tests/
│   ├── data/               # Local raw .jsonl sessions (gitignored)
│   └── artifacts/          # Distilled lightweight priors & model weights
└── .github/
    ├── workflows/          # Path-filtered CI & tag-prefixed releases
    └── ISSUE_TEMPLATE/     # Component-scoped bug report templates
```

## Release Tag Convention

Components release independently from this monorepo using prefixed Git tags:
- `sampler/vX.Y.Z` — builds and packages **KeyLoom: Sampler**
- `autobind/vX.Y.Z` — builds and packages **KeyLoom: AutoBind**

## Roadmap

1. **V0.1 — Local Sampling & Offline Analysis**: Ship `KeyLoom: Sampler` and `KeyLoom: Analyzer Lab` to collect and analyze real modpack keybind usage slices.
2. **V0.2 — AutoBind Foundation**: Deliver the modern keybind UI, JSON preset import/export, and dual-mode radial menu engine.
3. **V1.0 — Cross-Pack Intelligence**: Ship distilled cross-pack priors (`known_priors.json`), lightweight ML fallback weights (`fallback_model.json`), constraint solver, and local EMA adaptation.

## License

Licensed under the [MIT License](LICENSE).
