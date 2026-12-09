# KeyLoom: Sampler

Lightweight, client-side only Minecraft mod for **local time-slice sampling** of `KeyMapping` activity (V0.1 implemented for **Minecraft `1.21.1` NeoForge** under `neoforge/`).

- **Zero Dependencies**: Bundles `:shared-core` directly into the output JAR (`keyloom-sampler-neoforge-*.jar`); drop it directly into `mods/`.
- **Read-Only Instrumentation**: Uses a Mixin Duck Interface (`KeyMappingStats`) on `KeyMapping` and `Options.save()` without canceling or mutating vanilla/mod keybind execution.
- **Crash-Safe Local Output**: Writes compact `manifest`, `slice` (every `120s` of active unpaused gameplay), and `rebind` JSONL records to `<gameDir>/keyloom/sessions/` with zero network access.

## In-Game Client Commands

- `/keyloom status` — Show current session status, registered key count, active slice timer, and output file path.
- `/keyloom top [limit]` — List top triggered `KeyMapping` IDs in the current session.
- `/keyloom flush` — Immediately flush the current time-slice bucket to disk.
- `/keyloom open` — Open `<gameDir>/keyloom/sessions/` in the OS file explorer.

## Build from Repository Root

```powershell
.\mods\gradlew.bat -p mods :shared-core:test :sampler:build
```
