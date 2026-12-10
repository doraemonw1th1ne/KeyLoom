# KeyLoom Mods (Gradle Multi-Project)

This directory contains the Java / Minecraft mod modules for KeyLoom using a project-local Gradle 9 Wrapper (`mods/gradlew`):

- `shared-core/` — Pure Java 17 shared models (matching [`../schema/`](../schema/README.md)), `ConflictCalculator`, `OwnerModResolver`, `BurstWindowTracker`, `RebindDiffer`, and zero-dependency JSONL writers.
- `sampler/` — **KeyLoom: Sampler** (client-side only, zero mandatory dependencies, read-only Mixin local time-slice sampling across 5 environments / 4 builds):
  - `:sampler:neoforge` — Minecraft `1.21.1` NeoForge
  - `:sampler:forge` — Minecraft `1.20.1` Forge & NeoForge (`47.1.x`)
  - `:sampler:fabric:v1_21_1` — Minecraft `1.21.1` Fabric
  - `:sampler:fabric:v1_20_1` — Minecraft `1.20.1` Fabric
- `autobind/` — **KeyLoom: AutoBind** (planned V0.2 module for keybind management UI, radial menus, constraint solver, and preset import/export).

## Build & Test

```powershell
# Run shared-core unit tests and build all 4 Sampler JARs into mods/sampler/build/dist/
.\mods\gradlew.bat -p mods :shared-core:test :sampler:build
```

Collected JAR outputs (`mods/sampler/build/dist/`):
- `keyloom-sampler-neoforge-1.21.1-<version>.jar`
- `keyloom-sampler-forge-neoforge-1.20.1-<version>.jar`
- `keyloom-sampler-fabric-1.21.1-<version>.jar`
- `keyloom-sampler-fabric-1.20.1-<version>.jar`
