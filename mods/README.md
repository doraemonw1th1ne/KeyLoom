# KeyLoom Mods (Gradle Multi-Project)

This directory contains the Java / Minecraft mod modules for KeyLoom using a project-local Gradle 9 Wrapper (`mods/gradlew`):

- `shared-core/` — Pure Java shared models (matching [`../schema/`](../schema/README.md)), `ConflictCalculator`, `OwnerModResolver`, `BurstWindowTracker`, `RebindDiffer`, and zero-dependency JSONL writers.
- `sampler/` — **KeyLoom: Sampler** (`:sampler:neoforge` targeting Minecraft `1.21.1` NeoForge; client-side only, zero dependencies, read-only Mixin local time-slice sampling).
- `autobind/` — **KeyLoom: AutoBind** (planned V0.2 module for keybind management UI, radial menus, constraint solver, and preset import/export).

## Build & Test

```powershell
# Run shared-core unit tests and build the NeoForge 1.21.1 Sampler JAR
.\mods\gradlew.bat -p mods :shared-core:test :sampler:build
```

Output JAR: `mods/sampler/neoforge/build/libs/keyloom-sampler-neoforge-0.1.0-SNAPSHOT.jar`.
