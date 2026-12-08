# KeyLoom（织键）

> **Language**: English | [中文](README_zh.md)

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

## Documentation & Empirical Audit

- [Architecture](docs/architecture.md) — Four-layer system design, cross-pack transfer tiers, and solver formulation.
- [Shared Schemas](schema/README.md) — Canonical V1 JSON Schema definitions (`manifest`, `slice`, `rebind`, `priors`).
- [NeoForge Keybind Empirical Audit (2026-12)](docs/empirical-keybind-audit.md) — Static analysis across Modrinth NeoForge Top 100 `.mrpack` archives and two `1.21.1` NeoForge modpacks:
  - **100/100 Top 100 coverage** (`79` local + `21` via HTTP Range): `57.0%` ship keybind overrides (`1,415` unique keys, `6,856` entries, `0` parser errors across `options.txt` / `defaultoptions` / `yosbr`).
  - **High-consensus unbinds, residual conflicts & free supply**: `key.entityculling.toggle` (`38/38` unbound) and `iris.keybind.wireframe` (`35/35` unbound) contrast with persistent bare-key conflicts (excluding `288` F3 `key.debug.*` chords) on `key.mouse.middle` (`32` packs), `key.keyboard.r` (`29`), and `key.keyboard.c` (`27`), while keys such as `grave.accent` (`15` mod entries) and `/` (`0`) remain low-contention.
  - **57.3% cross-pack overlap**: Two `1.21.1` NeoForge modpacks (`347` and `445` keys) share `255` identical `KeyMapping` IDs, while also exposing custom `IKeyConflictContext` anonymous classes, Jar-in-Jar sub-modules, and missing `en_us` entries that shaped the V1 schema.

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
