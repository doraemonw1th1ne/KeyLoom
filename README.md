# KeyLoom（织键）

A client-side Minecraft keybind management and sampling suite: **KeyLoom: AutoBind** (keybind screen, radial menus, constraint-based conflict solver), **KeyLoom: Sampler** (local time-slice `KeyMapping` sampler), and **KeyLoom: Analyzer Lab** (offline slice analysis and cross-pack prior modeling).

## Suite Components

| Component | Path | Description |
| :--- | :--- | :--- |
| **KeyLoom: AutoBind** | [`mods/autobind`](mods/autobind) | Client-side keybind screen, virtual keyboard view, conflict/custom radial menus, constraint-based conflict solver, and JSON preset import/export. |
| **KeyLoom: Sampler** | [`mods/sampler`](mods/sampler) | Client-side, zero-dependency mod using read-only Mixin hooks on `KeyMapping` for local time-slice sampling. |
| **KeyLoom: Analyzer Lab** | [`analyzer-lab`](analyzer-lab) | Offline Python toolkit for time-slice aggregation, heat/burst scoring, archetype co-occurrence analysis, and cross-pack prior export. |
| **Shared Core** | [`mods/shared-core`](mods/shared-core) | Pure Java core shared across KeyLoom mods (schema models, `KeyMapping` abstractions, constraint solver). |
| **Shared Schemas** | [`schema`](schema) | Canonical JSON Schema Draft 2020-12 definitions (`manifest`, `slice`, `rebind`, `priors`) shared between Java mods and Python tooling. |

## Local-Only Sampling Policy (`KeyLoom: Sampler`)

`KeyLoom: Sampler` performs **local time-slice sampling** only:
- **Local Plain-Text Output**: Writes compact `.jsonl` session files locally for player inspection or voluntary sharing.
- **Zero Network I/O**: No background uploads, telemetry endpoints, or analytics servers.
- **Read-Only Instrumentation**: Uses read-only Mixin hooks on `KeyMapping` to record action consumption counts, hold durations, screen context (`IN_GAME` / `GUI`), and main-hand mod ID without altering gameplay or capturing raw keystrokes or chat text.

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
│   └── artifacts/          # Exported priors & lightweight model weights
└── .github/
    ├── workflows/          # Path-filtered CI & tag-prefixed releases
    └── ISSUE_TEMPLATE/     # Component-scoped bug report templates
```

## Release Tag Convention

Components release independently from this monorepo using prefixed Git tags:
- `sampler/vX.Y.Z` — builds and packages **KeyLoom: Sampler**
- `autobind/vX.Y.Z` — builds and packages **KeyLoom: AutoBind**

## Roadmap

1. **V0.1 — Local Sampling & Offline Analysis**: Implement `KeyLoom: Sampler` and `KeyLoom: Analyzer Lab` to collect and analyze modpack keybind usage slices.
2. **V0.2 — AutoBind UI, Presets & Radial Menus**: Implement the keybind management screen, JSON preset import/export, and dual-mode radial menus.
3. **V1.0 — Cross-Pack Priors, Constraint Solver & Local EMA Adaptation**: Integrate exported cross-pack priors (`known_priors.json`), lightweight ML fallback weights (`fallback_model.json`), combinatorial constraint solver, and local EMA weight blending.

## License

Licensed under the [MIT License](LICENSE).
