# KeyLoom: Sampler

Lightweight, client-side only Minecraft mod for **local time-slice sampling** of `KeyMapping` activity.

- **Zero Dependencies**: Drops directly into `mods/`.
- **Read-Only Observation**: Never cancels or mutates existing keybind behavior.
- **Crash-Safe Local Output**: Appends compact `manifest` and `slice` JSONL records to disk with zero network access.
