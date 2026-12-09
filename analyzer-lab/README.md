# KeyLoom: Analyzer Lab

Offline analysis, cross-pack prior aggregation, and lightweight ML training toolkit for KeyLoom.

## Quickstart (with `uv`)

```bash
cd analyzer-lab
uv sync --group dev
uv run pytest
```

Or run the standard-library test suite directly from the repository root without installing packages:

```powershell
$env:PYTHONPATH="analyzer-lab/src"
python -m unittest discover -s analyzer-lab/tests -v
python -m keyloom_lab --version
```

## Directory Layout

- `src/keyloom_lab/` — Python package for slice parsing, heat/burst analysis, and prior export.
- `tests/` — Schema contract and pipeline unit tests.
- `data/` — Local raw `.jsonl` session files from `KeyLoom: Sampler` (**gitignored**; never committed).
- `artifacts/` — Lightweight exported model artifacts (`known_priors.json`, `fallback_model.json`) bundled into `KeyLoom: AutoBind`.

## TODO

- [ ] Passthrough cached Modrinth `display_categories` and `categories` in `keyloom_lab.corpus.modrinth` and evaluate genre-stratified conflict rates plus `key_id × tag` PMI signals for weak-supervision `archetype` labeling.
