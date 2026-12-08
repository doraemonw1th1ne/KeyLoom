# NeoForge Keybind Empirical Audit (2026-12)

> **Language**: English | [中文](zh/empirical-keybind-audit.md)

> **Scope & Privacy Notice**: This report records aggregated statistics and public `KeyMapping` translation keys collected on **2026-12-08** across Modrinth NeoForge modpacks (Top 50 / Top 100 by downloads) and two local Minecraft `1.21.1` NeoForge modpack instances. No third-party `.mrpack` archives or raw configuration files are committed to this repository.

## 1. Methodology & Reproducibility

### 1.1 Modrinth Top 50 / Top 100 `.mrpack` Corpus

Modrinth search results (`project_type=modpack`, `categories=neoforge`, `index=downloads`) were audited using [`keyloom_lab.corpus.modrinth`](../analyzer-lab/src/keyloom_lab/corpus/modrinth.py):

```powershell
$env:PYTHONPATH="analyzer-lab/src"
python -m keyloom_lab modrinth-audit --limit 100 --max-size-mb 50 --cache-dir analyzer-lab/data/modrinth_neoforge --cutoffs 50,100
```

- Archives `<= 50 MB` (`79` packs) were cached and inspected locally (`local_file`).
- Archives `> 50 MB` (`21` packs, totaling `4,015.9 MB`) were inspected via `RemoteRangeFile` over `HTTP 206 Partial Content` (`http_range`), reading only the ZIP central directory, `modrinth.index.json`, and keybind override files (`options.txt`, `defaultoptions`, `yosbr`).
- **Coverage**: `50/50` in Top 50 (`local_file: 36`, `http_range: 14`) and `100/100` in Top 100 (`local_file: 79`, `http_range: 21`), with `0` skipped archives and `0` errors.

### 1.2 Local 1.21.1 NeoForge Instance Audits

Two large local NeoForge `1.21.1` modpacks were audited read-only across `instance.json`, `options.txt`, `config/`, and JAR metadata/bytecode (`META-INF/neoforge.mods.toml`, Jar-in-Jar nested archives, `en_us.json`, and concrete `IKeyConflictContext` classes):
- **Pack A** (`NeoForge 21.1.264`): `270` top-level JARs (`273` declared mods + `193` Jar-in-Jar sub-modules).
- **Pack B** (`NeoForge 21.1.256`, with Sinytra Connector): `299` top-level JARs (`315` declared mods + `227` Jar-in-Jar sub-modules).

---

## 2. Modrinth NeoForge Top 50 / Top 100 Corpus Results

### 2.1 Corpus Summary

| Metric | Top 50 (`n = 50`) | Top 100 (`n = 100`) |
| :--- | :---: | :---: |
| **Analyzed Packs** | `50` (`local_file: 36`, `http_range: 14`) | `100` (`local_file: 79`, `http_range: 21`) |
| **Minecraft Versions** | `1.21.1` (29), `26.3` (11), `1.20.1` (5), `26.1.2` (3), `1.21.4` (1), `1.21.10` (1) | `1.21.1` (54), `26.3` (18), `1.20.1` (13), `26.1.2` (6), `1.21.11` (3), `1.21.4` (2), `1.21.10` (2), `26.2` (1), `26.4-pre-3` (1) |
| **Packs with Keybind Overrides** | **29 / 50 (58.0%)** | **57 / 100 (57.0%)** |
| **Override Mechanisms** | `options.txt` (22), `defaultoptions` (6), `yosbr` (2) | `options.txt` (45), `defaultoptions` (11), `yosbr` (3) |
| **Keybind Tool Configs Present** | `mousetweaks` (18), `defaultoptions` (7), `malilib` (5), `imblocker` (4), `yosbr` (2), `nmuk` (1), `amecs` (1), `pingwheel` (1) | `mousetweaks` (35), `defaultoptions` (12), `malilib` (9), `imblocker` (7), `pingwheel` (5), `yosbr` (3), `amecs` (2), `controlling` (2), `nmuk` (1) |
| **Unique `KeyMapping` IDs** | `1,100` | `1,415` |
| **Total Key Entries / Unbound** | `3,568` / `1,278` | `6,856` / `2,343` |
| **Modifier Distribution** | `NONE`: 3,424 · `CONTROL`: 70 · `SHIFT`: 48 · `ALT`: 26 | `NONE`: 6,582 · `CONTROL`: 131 · `SHIFT`: 98 · `ALT`: 45 |
| **Format & Parser Validation** | `unparsed: 0` · `unexpected_modifiers: 0` · `scancode.*: 2` · `key.mouse.*: 281` | `unparsed: 0` · `unexpected_modifiers: 0` · `scancode.*: 2` · `key.mouse.*: 534` |
| **Non-`key.` Prefix Entries** | `842` (`gui`: 385, `iris`: 90, `keybind`: 89, `xaeroplus`: 60) | `1,632` (`gui`: 705, `iris`: 167, `keybind`: 158, `xaeroplus`: 108, `quark`: 62, `create`: 47) |

### 2.2 High-Consensus Unbound Keys (Top 100)

Pack authors consistently unbind low-frequency, spectator, and auxiliary toggle actions to free primary physical keys while keeping core map/HUD toggles bound:

| `KeyMapping` ID | Unbound / Total Packs | Unbound Rate | Contrast (Related Keys Kept Bound) |
| :--- | :---: | :---: | :--- |
| `key.spectatorOutlines` | 52 / 52 | `100.0%` | — |
| `key.smoothCamera` | 49 / 52 | `94.2%` | — |
| `key.entityculling.toggle` | 38 / 38 | `100.0%` | — |
| `iris.keybind.wireframe` | 35 / 35 | `100.0%` | `iris.keybind.toggleShaders` (6/44 unbound) |
| `gui.xaero_zoom_in` / `zoom_out` / `toggle_map` / `toggle_waypoints` / `toggle_map_waypoints` / `toggle_slime` / `toggle_grid` | 24 / 24 | `100.0%` | `gui.xaero_waypoints_key` (1/24 unbound), `gui.xaero_minimap_settings` (3/24 unbound), `gui.xaero_enlarge_map` (6/24 unbound) |

### 2.3 Frequent Modifier-Bound Keys (Top 100)

Modifier usage in curated overrides concentrates heavily on inventory/recipe GUI actions (notably JEI):

| `KeyMapping` ID | Modifier-Bound / Total Packs |
| :--- | :---: |
| `key.jei.nextCategory`, `previousCategory`, `cheatItemStack`, `toggleHideIngredient`, `toggleWildcardHideIngredient` | 16 / 22 |
| `key.jei.toggleCheatModeConfigButton`, `toggleOverlay`, `focusSearch` | 15 / 22 |
| `key.jei.transferRecipeBookmark`, `maxTransferRecipeBookmark` | 13 / 20 |

### 2.4 Residual Conflicts Inside Curated Overrides (Top 100)

After excluding **`288`** MC 1.21.9+/26.x F3-chord debug bindings (`key.debug.*`, which serialize in `options.txt` without a modifier suffix), physical `(boundKey, boundModifier)` collisions still remain widespread in curated overrides:

| Physical Binding (`boundKey`, `boundModifier`) | Packs with Residual Conflict |
| :--- | :---: |
| `key.mouse.middle` (`NONE`) | `32` |
| `key.keyboard.left.shift` (`NONE`) | `30` |
| `key.keyboard.r` (`NONE`) | `29` |
| `key.mouse.right` (`NONE`) / `key.mouse.left` (`NONE`) | `27` / `25` |
| `key.keyboard.c` (`NONE`) | `27` |
| `key.keyboard.a` (`NONE`) | `23` |
| `key.keyboard.b` (`NONE`) | `19` |
| `key.keyboard.u` (`NONE`) / `key.keyboard.o` (`NONE`) | `17` / `17` |
| `key.keyboard.left.control` (`NONE`) / `key.keyboard.left.alt` (`NONE`) | `17` / `17` |
| `key.keyboard.v` (`NONE`) / `key.keyboard.space` (`NONE`) | `16` / `16` |
| `key.mouse.left` (`CONTROL`) | `16` |

### 2.5 Physical Key Occupancy, Core Vanilla Keys & Free Supply (Top 100)

Across `52` packs with bound non-modifier entries (`288` F3 `key.debug.*` entries excluded), bare physical keys (`boundModifier = NONE`) split into distinct operational roles:

1. **Core Vanilla Key Breakdown**:

| Physical Key | Vanilla Entries | Non-Vanilla Entries | Conflict Packs | Observed Coexistence Pattern |
| :--- | :---: | :---: | :---: | :--- |
| `E` (`key.inventory`) | `50` | **`3`** | `1` | Virtually untouched across the community |
| `Q` (`key.drop`) | `49` | **`8`** | `6` | Minimal mod intrusion |
| `F` (`key.swapOffhand`) | `50` | `14` | `14` | Almost exclusively GUI/fullscreen-map actions (`journeymap` 6, `jei.focusSearch` 5) |
| `W` / `A` / `S` / `D` | `52` each | `19` / `27` / `8` / `8` | `13` / `23` / `6` / `7` | `W` (`ponder` 8+2) and `A` (`jei.bookmark` 21) are GUI/hover-only; vehicle/flight mods share movement axes |
| `Space` (`key.jump`) | `54` | `22` | `16` | Intentional jump extensions (`aether` 5, `create_sa.flying` 3, `parcool.WallJump` 3) |
| `Left Shift` / `Left Control` | `55` / `55` | `65` / `33` | `30` / `17` | Intentional hold-modifiers (`jade.show_details` 22, `jei.pauseRecipeCycling` 10, `create.shift/ctrl_modifier` 6) |
| `Tab` (`key.playerlist`) | `51` | `25` | `12` | Shared by tool-mode switches (`simulated.rotate_mode` 5, `craftingtweaks` 3) |
| `C` (`saveToolbarActivator`) | `34` | `75` | `27` | Creative-only vanilla binding kept active in 34 packs while colliding heavily with mods |
| `X` (`loadToolbarActivator`) | `44` | `34` | `13` | Creative-only vanilla binding kept active in 43 packs, blocking a prime left-hand key |

2. **Top Non-Debug Mod Contention Hotspots**:
   - `R` (`116` mod entries / `47` packs / `29` conflicts): `iris.keybind.reload` (27), `jei.showRecipe` (21), `tacz.reload.desc` (5) — highest unreserved single-key hotspot.
   - `Left Alt` (`89` / `25` packs / `17` conflicts): Create suite (`toolmenu` 9, `toolbelt` 9, `alt_modifier` 6, `copycats` 5).
   - `V` (`83` / `32` packs), `B` (`80` / `31` packs: `xaero_new_waypoint` 16 vs `sophisticatedbackpacks` 8), `C` (`75` / `33` packs), `O` (`62` / `43` packs), `U` (`61` / `35` packs), `K` (`58` / `41` packs), `Z` (`57` / `34` packs), `G` (`53` / `25` packs).

3. **Low-Contention Physical Key Supply Pool**:
   - Left-hand accessible: `` ` `` (`grave.accent`: `15` mod entries / `11` packs) and `F11` (`1` mod entry; vanilla fullscreen).
   - Right-hand punctuation: `/` (`0` mod entries; vanilla command), `.` (`7`), `,` (`9`), `'` (`10`), `;` (`12`), `\` (`13`), `[` (`17`).
   - Function & peripheral keys: `Caps Lock` (`1` mod entry), `Right Alt` (`2`), `F7` (`5`), `F12` (`6`), `F10` (`8`), `F9` (`12`), `F8` (`15`).

---

## 3. Deep Static Audits on Two 1.21.1 NeoForge Modpacks

| Metric | Pack A (`NeoForge 21.1.264`) | Pack B (`NeoForge 21.1.256`) |
| :--- | :---: | :---: |
| **Top-Level JARs / Declared Mods / Jar-in-Jar** | `270` / `273` / `193` | `299` / `315` / `227` |
| **Total `options.txt` Keys (Bound / Unbound)** | `347` (`229` / `118`) | `445` (`267` / `178`) |
| **Modifier-Bound Keys** | `35` (`CONTROL`: 21, `SHIFT`: 7, `ALT`: 7) | `30` (`CONTROL`: 17, `SHIFT`: 7, `ALT`: 6) |
| **Conflicting `(key, modifier)` Pairs** | `50` (e.g., `left.alt`: 11, `tab`: 10, `x`: 9, `c`: 8) | `50` (e.g., `left.alt`: 12, `left.control`: 11, `tab`: 11, `c`: 9) |
| **Custom `IKeyConflictContext` Classes** | `5` | `8` (including `3` anonymous `$1`/`$2` inner classes) |
| **Non-Vanilla Keys Missing `en_us.json`** | `11` | `26` (including `22` orphaned keys left after mod removal) |
| **Non-Vanilla Keys Lacking `modId` Token Match** | `61 / 313` (`19.5%`) | `129 / 411` (`31.4%`) |

- **Cross-Pack Key Overlap**: Pack A (`347` keys) and Pack B (`445` keys) share **`255` identical `KeyMapping` IDs** (**`57.3%`** of Pack B's total keys), validating exact-ID prior lookup as the primary cross-pack transfer tier.
- **Namespace-Less Translation Keys**: Pack B contains `key.special_ability` (registered by `alexscaves` without a mod namespace prefix), demonstrating potential semantic collision if `priors` indexing ignores `ownerModId`.
- **Alternative Keybind UIs**: Pack B uses `visual_keybinder` instead of `controlling`, confirming that mid-session rebind tracking must hook state-commit points rather than specific GUI screen classes.

---

## 4. Design Decisions Derived from Empirical Findings

| Empirical Observation | Schema / Architecture Decision |
| :--- | :--- |
| `276` modifier-bound entries in Top 100 (`CONTROL`/`SHIFT`/`ALT`); `30–35` per local pack | Model bindings as `(key, modifier)` tuples (`defaultModifier`, `boundModifier`) in [`manifest.schema.json`](../schema/manifest.schema.json) and [`rebind.schema.json`](../schema/rebind.schema.json). |
| `5–8` custom `IKeyConflictContext` classes per pack, including anonymous `$1`/`$2` classes | Add `CUSTOM` to `context` enum plus non-empty `rawContext` (`FQN#ENUM_NAME` or `Class.getName()`; forbid `getSimpleName()` and `Object.toString()`). |
| `19.5%–31.4%` of key IDs lack a `modId` token; `193–227` Jar-in-Jar modules; `${file.jarVersion}` placeholders | Populate `manifest.mods` from the loader runtime registry (`ModList`) rather than static JAR parsing. |
| `11–26` keys per pack have no `en_us.json` string; namespace-less keys like `key.special_ability` exist | Make `enName`, `enCategory`, and `ownerModId` nullable (`string \| null`); index [`priors.schema.json`](../schema/priors.schema.json) by canonical `id` and disambiguate collisions via `ownerModId`. |
| Third-party keybind UIs (`visual_keybinder`, `controlling`, `keybindsgalore`) | Emit `rebind` diffs at `KeyMapping.resetMapping()` / `Options.save()` rather than only `KeyBindsScreen.onClose()`. |
| `35` packs in Top 100 still have conflicts on `key.mouse.middle` (`32`), `r` (`29`), `c` (`27`) even after author curation | Static unbinding alone cannot resolve dense packs; runtime context separation, radial menus, and constraint solving in `KeyLoom: AutoBind` remain necessary. |
| `288` MC 1.21.9+/26.x F3-chord `key.debug.*` entries serialize without modifier suffixes | Exclude `key.debug.*` from bare-key conflict detection in both `KeyLoom: Sampler` and `KeyLoom: AutoBind` to avoid false-positive conflicts on `A`/`S`/`D`/`C`/`B`/`G`. |
| `Space` (`22` mod entries) and `Left Shift`/`Control` (`65`/`33`) host intentional vanilla extensions (`aether`, `parcool`, `jade`, `create`) | Preserve intentional hold-modifier and jump-extension sharing rather than forcibly relocating them. |
| Creative-only `saveToolbarActivator` (`C`, `34` packs) and `loadToolbarActivator` (`X`, `43` packs) remain bound by default | Do not hard-lock `C` and `X` with `WASD`/`E`/`Q`/`F` in Survival solver presets. |
| `grave.accent` (`15` mod entries), `/` (`0`), `.`/` ,`/`'`/` ;`/`F7`–`F12` show minimal mod contention | Seed ergonomic solver free-supply scores using measured community occupancy rather than uniform key distances. |
