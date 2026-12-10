# KeyLoom Architecture

> **Language**: English | [中文](zh/architecture.md)

KeyLoom separates **data collection**, **offline statistical aggregation and model training**, **combinatorial layout solving**, and **in-game interaction** into four cleanly decoupled layers.

## 1. Local Time-Slice Sampling (`KeyLoom: Sampler`)

To prevent temporal dilution from global averaging (e.g., late-game combat mods being diluted by dozens of hours of early-game building), `KeyLoom: Sampler` records **time-sliced activity buckets** rather than flat session totals:

- **Duck Interface + Read-Only Mixin on `KeyMapping`**:
  - Hooks `consumeClick()`, `isDown()` / `setDown()`, and `matches()` / `matchesMouse()` using primitive counters with zero per-tick object allocations.
  - Never captures raw keystrokes, chat messages, or network traffic.
- **AFK & Pause Filtering**: Tracks both active play duration (`activeSec`, incremented only when in-world, unpaused, and window-focused) and wall-clock interval (`wallSec`, `endedAt`) to quantify pause/window-switch ratios.
- **Crash-Safe JSONL Append**:
  - Emits one `manifest` record at world join containing resolved `mods` versions from the loader runtime registry (`ModList`), `KeyMapping` bindings with `KeyModifier` tuples (`defaultModifier`/`boundModifier`), normalized `context` + deterministic `rawContext` (`FQN#ENUM_NAME` for enums, `Class.getName()` for non-enum/anonymous classes, never `getSimpleName()` or `Object.toString()`) for custom `IKeyConflictContext` implementations, nullable `enName`/`enCategory`/`ownerModId`, and `conflictCount`.
  - Appends periodic `slice` records (every ~2 minutes of active play) containing only keys triggered at least once.
  - Emits incremental `rebind` diff records (`afterSliceIdx`, `changes[]`) by diffing state at underlying commit hooks (`KeyMapping.resetMapping()` / `Options.save()`) rather than only `KeyBindsScreen.onClose()`, ensuring coverage across third-party keybind UIs such as `Visual Keybinder` and `Controlling`.

## 2. Offline Analysis & Cross-Pack Transfer (`KeyLoom: Analyzer Lab`)

KeyLoom intentionally **decouples profile prediction from physical key assignment**:
- Physical key assignment depends heavily on which other mods coexist in a specific modpack and cannot transfer directly across packs.
- Intrinsic action properties (`activeHeat`, `burstUrgency`, `holdProb`, `guiProb`, `handBound`, `archetype`) transfer reliably across modpacks.

Cross-pack transfer operates in three progressive tiers:
1. **Exact ID Priors (`known_priors.json`)**: Aggregated intrinsic profiles keyed directly by canonical `KeyMapping` translation key (`id`, rather than `modId:id` concatenation since translation keys frequently omit `modId` prefixes), using `ownerModId` verification during offline aggregation to disambiguate namespace-less keys (e.g., `key.special_ability`) across unrelated mods, active-slice high-percentile heat (e.g., P90), and burst density (`maxBurst10s`) while protecting uncovered late-game mods (`UNCOVERED_MOD`) from false pruning.
2. **Zero-Shot Fallback Model (`fallback_model.json`)**: Lightweight supervised ML (TF-IDF / token features + default key ergonomics + loader context) exported as compact weights for unseen mods or keys lacking `en_us` localization.
3. **Archetype Co-Occurrence & Mutual-Exclusion Matrix**: Summarizes slice co-occurrence at the functional archetype level (`COMBAT_ACTIVE`, `BUILDING_TECH`, `EXPLORATION_NAV`, `INVENTORY_GUI`, `SOCIAL_COMM`, `SYSTEM_CONFIG`, `MOVEMENT_CORE`), enabling safe context-aware sharing and radial clustering.

### Regime-Conditioned Normalization (Combat vs. Production/Building)

Raw trigger counts exhibit a severe cross-regime scale imbalance: combat actions (dodges, reloads, combat skills) often fire `30–100+` times per 2-minute slice, whereas core production, automation, and building hotkeys (wrenches, schematic tools, terminals) fire only `3–10` times per 2-minute slice. Comparing raw counts directly would cause combat bindings to drown out essential production bindings during training and layout solving.

`KeyLoom: Analyzer Lab` resolves this without discarding V1 `slice` simplicity:
1. **Regime Classification**: Classify/cluster active slices into regimes (`COMBAT`, `PRODUCTION_BUILD`, `EXPLORATION`, `INVENTORY_GUI`) using existing V1 signals (`maxBurst10s`, `gui / (inGame + gui)`, `holdTicks`, and `handMods`).
2. **Within-Regime `activeHeat`**: Compute importance as a function of **within-regime percentile rank and active-slice coverage**, ensuring core production hotkeys rank on par with core combat hotkeys rather than being compressed toward zero.
3. **Orthogonal `burstUrgency`**: Keep latency sensitivity (`burstUrgency`, driven by `maxBurst10s`) separate from importance (`activeHeat`)—combat keys reserve bare single-key triggers due to high burst urgency, whereas high-importance / lower-burst production keys remain protected in primary or ergonomic modifier/wheel/profile-shared slots instead of being relegated as low-priority config toggles.
4. **Future V0.2 Evaluation**: Once initial real `.jsonl` sessions are analyzed, evaluate whether V0.2 `slice` records need read-only world-event scalars (`damageTakenCount`, `attackEntityCount`, `blockPlaceOrBreakCount`) if input-only clustering shows ambiguity on mixed exploration/combat slices.

### Planned Enhancements (TODO)

- [ ] **Modpack Genre & Tag Ingestion (Offline-Only)**: Extract Modrinth `display_categories` and `categories` from cached `search_*.json` corpus metadata inside `analyzer-lab` (keeping [`manifest.schema.json`](../schema/manifest.schema.json) decoupled from external store tags to prevent training-serving skew). Use tags offline for: (1) weak-supervision / PMI signals to bootstrap `archetype` labels in `fallback_model.json`; (2) stratifying `optimization`/`lightweight` packs out of heavy-modpack conflict statistics; (3) Leave-One-Genre-Out offline validation splits; and (4) optional offline distillation of a zero-network `mods -> pack_archetype` classifier.

## 3. Constraint Optimization Solver & Local Adaptation (`mods/shared-core`)

Why **Traditional ML + Combinatorial Optimization + EMA Smoothing** instead of deep neural networks or reinforcement learning:
- **Sample Size & Runtime Footprint**: Thousands of unique `KeyMapping` entries fit compact linear/tree models (< 150 KB, < 10 ms startup, zero native ML runtime dependency inside Minecraft).
- **Hard Constraints**: Combinatorial optimization (priority greedy initialization + local search / simulated annealing) strictly respects protected keys (`WASD`, mouse buttons, user-locked keys) and keeps high-burst or hold-required actions out of incompatible radial triggers.
- **No Destructive Exploration**: Unlike RL, offline priors + explicit diff previews never randomly scramble bindings mid-combat.
- **Local EMA Adaptation**: As local slices accumulate in a specific modpack, final key weights blend smoothly from cross-pack priors to local observations:

  `weight_final = (1 - alpha) * prior_cross_pack + alpha * observed_local`

## 4. Client UI & Input Layer (`KeyLoom: AutoBind`)

- **Keybind Management Screen**: Search, conflict/unbound filtering, category grouping, virtual keyboard heatmap, and undo/snapshot safety.
- **Dual-Mode Radial Menu**: Supports both conflict-triggered wheels and custom grouped wheels, handling pulse (`consumeClick`), hold-to-toggle (`isDown`), and direct key-event matching (`matches`).
- **JSON Preset Serialization**: Exports and imports pure JSON keybind + wheel presets with mod filtering and diff previews (including modpack default export compatibility).
