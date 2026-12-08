# Local Raw Sampling & Corpus Data

Place raw local files in this directory for offline analysis:
- Raw `.jsonl` session logs exported by `KeyLoom: Sampler`
- Downloaded `.mrpack` / `.zip` modpack archives and Modrinth/CurseForge API caches (e.g., `modrinth_neoforge/`)

All files and subdirectories under `analyzer-lab/data/` (except this `README.md` and `.gitkeep`) and all `*.mrpack` / `*.jsonl` files are ignored by Git (`.gitignore`) so large archives and third-party modpack overrides are never committed to the repository.
