# KeyLoom: Sampler

> **Language**: English | [中文](README_zh.md)

Lightweight, client-side only Minecraft mod for **local time-slice sampling** of `KeyMapping` activity (V0.1 implemented for **Minecraft `1.21.1` NeoForge** under `neoforge/`).

- **Zero Dependencies**: Bundles `:shared-core` directly into the output JAR (`keyloom-sampler-neoforge-*.jar`); drop it directly into `mods/`.
- **Zero Keybind Registration**: Registers no `KeyMapping` entries (`RegisterKeyMappingsEvent` is unused), adds zero entries to the Controls screen, and never occupies or competes for physical keys.
- **Read-Only Instrumentation**: Uses a Mixin Duck Interface (`KeyMappingStats`) on `KeyMapping` and `Options.save()` without canceling or mutating vanilla/mod keybind execution.

## Local Storage & Data Scope

`KeyLoom: Sampler` runs **completely offline** (zero network I/O, no custom packet channels) and only counts triggers on registered `KeyMapping` entries—it never reads Mojang account UUIDs, usernames, chat messages, or raw unmapped keystrokes.

All output files are written under the Minecraft instance directory (`<gameDir>`, resolved via `FMLPaths.GAMEDIR` — alongside `mods/`, `config/`, and `saves/`, inside `.minecraft/` or your launcher's per-pack isolated instance folder):

- **Session `.jsonl` logs**: `<gameDir>/keyloom/sessions/session-<UTC yyyyMMdd-HHmmss>-<sessionId-prefix8>.jsonl`
  - Written immediately upon world join (`manifest` record), appended & flushed every **`120s`** of unpaused active gameplay (`slice`), upon `/keyloom flush` or world exit (partial `slice`), and on keybind commits (`rebind`).
- **Local anonymous ID**: `<gameDir>/keyloom/player_id.txt` (randomly generated local UUID v4).

Quick locate in-game: run `/keyloom open` to open `<gameDir>/keyloom/sessions/` in your OS file explorer, or `/keyloom status` to print the active session file path.

## In-Game Client Commands

- `/keyloom status` — Show current session status, registered key count, active slice timer, and the active `.jsonl` file path.
- `/keyloom top [limit]` — List top triggered `KeyMapping` IDs in the current session.
- `/keyloom flush` — Immediately flush the current time-slice bucket to disk.
- `/keyloom open` — Open `<gameDir>/keyloom/sessions/` in the OS file explorer.

## Build from Repository Root

```powershell
.\mods\gradlew.bat -p mods :shared-core:test :sampler:build
```
