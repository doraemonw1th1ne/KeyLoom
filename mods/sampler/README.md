# KeyLoom: Sampler

> **Language**: English | [中文](README_zh.md)

Lightweight, client-side only Minecraft mod for **local time-slice sampling** of `KeyMapping` activity.

## Supported Builds (V0.1)

| Minecraft | Loader | Output JAR | Required Dependencies |
| :---: | :---: | :--- | :--- |
| `1.21.1` | `NeoForge` | `keyloom-sampler-neoforge-1.21.1-<version>.jar` | None (`:shared-core` bundled) |
| `1.20.1` | `Forge` / `NeoForge (47.1.x)` | `keyloom-sampler-forge-neoforge-1.20.1-<version>.jar` | None (`:shared-core` bundled, auto-detects `loader`) |
| `1.21.1` | `Fabric` | `keyloom-sampler-fabric-1.21.1-<version>.jar` | None (`fabric-api` optional, enables `/keyloom` commands) |
| `1.20.1` | `Fabric` | `keyloom-sampler-fabric-1.20.1-<version>.jar` | None (`fabric-api` optional, enables `/keyloom` commands) |

- **Zero Mandatory Dependencies**: Drop the matching JAR directly into `mods/`.
- **Zero Keybind Registration**: Registers no `KeyMapping` entries, adds zero entries to the Controls screen, and never occupies or competes for physical keys.
- **Read-Only Instrumentation**: Uses a Mixin Duck Interface (`KeyMappingStats`) on `KeyMapping` and `Options.save()` without canceling or mutating vanilla/mod keybind execution.

## Local Storage & Data Scope

`KeyLoom: Sampler` runs **completely offline** (zero network I/O, no custom packet channels) and only counts triggers on registered `KeyMapping` entries—it never reads Mojang account UUIDs, usernames, chat messages, or raw unmapped keystrokes.

All output files are written under the Minecraft instance directory (`<gameDir>`, alongside `mods/`, `config/`, and `saves/`, inside `.minecraft/` or your launcher's per-pack isolated instance folder):

- **Session `.jsonl` logs**: `<gameDir>/keyloom/sessions/session-<UTC yyyyMMdd-HHmmss>-<sessionId-prefix8>.jsonl`
  - Written immediately upon world join (`manifest` record), appended & flushed every **`120s`** of unpaused active gameplay (`slice`), upon `/keyloom flush` or world exit (partial `slice`), and on keybind commits (`rebind`).
- **Local anonymous ID**: `<gameDir>/keyloom/player_id.txt` (randomly generated local UUID v4).

Quick locate in-game: run `/keyloom open` to open `<gameDir>/keyloom/sessions/` in your OS file explorer, or `/keyloom status` to print the active session file path.

## In-Game Client Commands

> Note: On **Fabric**, `/keyloom` commands require `fabric-api` (`fabric-command-api-v2`). Core `.jsonl` sampling works even without Fabric API.

- `/keyloom status` — Show current session status, registered key count, active slice timer, and the active `.jsonl` file path.
- `/keyloom top [limit]` — List top triggered `KeyMapping` IDs in the current session.
- `/keyloom flush` — Immediately flush the current time-slice bucket to disk.
- `/keyloom open` — Open `<gameDir>/keyloom/sessions/` in the OS file explorer.

## Build from Repository Root

```powershell
# Builds all 4 JARs and collects them under mods/sampler/build/dist/
.\mods\gradlew.bat -p mods :shared-core:test :sampler:build
```
