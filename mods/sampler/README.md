# KeyLoom: Sampler

Lightweight, client-side only Minecraft mod for **local time-slice sampling** of `KeyMapping` activity.

- **Zero Dependencies**: Drops directly into `mods/`.
- **Read-Only Instrumentation**: Never cancels or mutates existing keybind behavior.
- **Crash-Safe Local Output**: Appends compact `manifest`, `slice`, and `rebind` JSONL records to disk with zero network access.
