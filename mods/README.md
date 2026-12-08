# KeyLoom Mods (Gradle Multi-Project)

This directory contains the Java / Minecraft mod modules for KeyLoom:

- `shared-core/` — Pure Java shared models (matching `../schema/`), `KeyMapping` abstractions, and constraint solver core.
- `sampler/` — **KeyLoom: Sampler** (client-side only, zero dependencies, read-only Mixin local time-slice sampling).
- `autobind/` — **KeyLoom: AutoBind** (keybind screen, radial menus, constraint-based conflict solver, config import/export).

> **Note**: Gradle Wrapper (`gradlew`) and loader-specific build plugins (Fabric Loom / ModDevGradle / Architectury / Stonecutter) will be added once the target Minecraft version and mod loader matrix are finalized for V0.1.
