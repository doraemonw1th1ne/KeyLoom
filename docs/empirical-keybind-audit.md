# Multi-Loader Keybind Empirical Audit (2026-12)

> **Language**: English | [中文](zh/empirical-keybind-audit.md)

> **Scope & Privacy Notice**: This report records aggregated statistics and public `KeyMapping` translation keys collected on **2026-12-08** across Modrinth NeoForge Top 50 / Top 100 modpacks, a **seven-stratum cross-loader / cross-version Modrinth corpus (`1,308` analyzed modpacks across `Forge`, `NeoForge`, and `Fabric` on `1.16.5`–`1.21.1`)**, and two local Minecraft `1.21.1` NeoForge modpack instances. No third-party `.mrpack` archives or raw configuration files are committed to this repository.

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

## 3. Seven-Stratum Cross-Loader & Cross-Version Corpus Audit (1,308 Modpacks)

To verify whether priors learned from `1.21.1` NeoForge generalize across loaders (`Forge`, `NeoForge`, `Fabric`), older Minecraft releases (`1.16.5`, `1.18.2`, `1.19.2`), and long-tail modpacks, we executed two exact-version stratified passes on **2026-12-08** via `keyloom_lab stratified-audit` (downloading `.mrpack` archives `< 2 MB` locally and inspecting larger archives via `HTTP 206` Range requests):

```powershell
# Phase 1: Mainstream MC 1.20.1 / 1.21.1 strata (1,050 queried)
python -m keyloom_lab stratified-audit --strata "forge:1.20.1:450,neoforge:1.21.1:200,fabric:1.20.1:200,fabric:1.21.1:200" --max-size-mb 2 --cache-dir analyzer-lab/data/modrinth_strata --workers 8

# Phase 2: Exact historical Forge strata (260 queried)
python -m keyloom_lab stratified-audit --strata "forge:1.19.2:100,forge:1.18.2:80,forge:1.16.5:80" --max-size-mb 2 --cache-dir analyzer-lab/data/modrinth_strata_legacy --workers 8
```

### 3.1 Cross-Stratum Summary (`71,545` Entries, `3,940` Unique Keys, `0` Schema Failures)

| Stratum | Analyzed / Queried | Packs w/ Overrides | Unique Keys | Total Entries | Unbound (`key.keyboard.unknown`) | Modified (`CTRL` / `SHIFT` / `ALT`) | `MaLiLib` Family Packs | Schema Failures |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| `forge_1.20.1` | `449 / 450` | `199` (`44.3%`) | `2,431` | `27,011` | `10,338` (`38.3%`) | `1,494` (`786` / `505` / `203`, `5.53%`) | `9` (`2.0%`) | `0` |
| `neoforge_1.21.1` | `200 / 200` | `100` (`50.0%`) | `1,941` | `13,227` | `4,913` (`37.1%`) | `660` (`330` / `234` / `96`, `4.99%`) | `17` (`8.5%`) | `0` |
| `fabric_1.20.1` | `200 / 200` | `126` (`63.0%`) | `1,268` | `10,729` | `4,334` (`40.4%`) | `13` (`9` / `4` / `0`, `0.12%`) | `36` (`18.0%`) | `0` |
| `fabric_1.21.1` | `200 / 200` | `132` (`66.0%`) | `1,153` | `10,700` | `4,465` (`41.7%`) | `13` (`6` / `7` / `0`, `0.12%`) | `31` (`15.5%`) | `0` |
| `forge_1.19.2` | `99 / 100` | `43` (`43.4%`) | `759` | `4,378` | `1,563` (`35.7%`) | `214` (`111` / `75` / `28`, `4.89%`) | `1` (`1.0%`) | `0` |
| `forge_1.18.2` | `80 / 80` | `34` (`42.5%`) | `690` | `2,904` | `809` (`27.9%`) | `145` (`84` / `44` / `17`, `4.99%`) | `1` (`1.3%`) | `0` |
| `forge_1.16.5` | `80 / 80` | `36` (`45.0%`) | `551` | `2,596` | `668` (`25.7%`) | `109` (`57` / `35` / `17`, `4.20%`) | `1` (`1.3%`) | `0` |
| **Total (7 Strata)** | **`1,308 / 1,310`** | **`670` (`51.2%`)** | **`3,940`** (global) | **`71,545`** | **`27,090` (`37.9%`)** | **`2,648` (`3.70%`)** | **`96` (`7.3%`)** | **`0`** |

- Only `2` out of `1,310` remote archives failed inspection (`#88 twd` in `forge_1.20.1` due to an overlapped ZIP entry `'overrides/options.txt'`, and `#29 fatcat-100-day-zombie-apocalypse` in `forge_1.19.2` due to a remote Range GET error).
- Every extracted entry (`71,545 / 71,545`, `0` unparsed lines, `0` unexpected modifier suffixes) validated cleanly against [`manifest.schema.json`](../schema/manifest.schema.json).

### 3.2 `Forge 1.20.1` Marginal Key Discovery Curve (Top 450)

| Rank Cutoff | Min Downloads at Cutoff | Cumulative Unique `KeyMapping` IDs | Marginal Keys Added (`Δ / 50 packs`) |
| :---: | :---: | :---: | :---: |
| `50` | `89,644` | `971` | `+971` |
| `100` | `41,705` | `1,229` | `+258` |
| `150` | `28,935` | `1,547` | `+318` |
| `200` | `19,587` | `1,745` | `+198` |
| `250` | `13,654` | `1,860` | `+115` |
| `300` | `9,546` | `1,936` | `+76` |
| `350` | `7,684` | `2,027` | `+91` |
| `400` | `6,701` | `2,263` | `+236` |
| `450` | `5,458` | `2,431` | `+168` |

The discovery curve does not flatten at Top 200: ranks `201–450` contribute `686` additional unique keys (`28.2%` of the `forge_1.20.1` vocabulary), driven by niche quest/RPG/anime modpacks entering around `~6,700` downloads (`+236` keys between Rank `350` and `400`).

### 3.3 Cross-Stratum Vocabulary Coverage Matrix

Each cell shows what percentage of the **row** stratum's unique `KeyMapping` IDs also appear in the **column** stratum:

| Row \ Covered By | `forge_1.20.1` (`2,431`) | `neoforge_1.21.1` (`1,941`) | `fabric_1.20.1` (`1,268`) | `fabric_1.21.1` (`1,153`) | `forge_1.19.2` (`759`) | `forge_1.18.2` (`690`) | `forge_1.16.5` (`551`) |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **`forge_1.20.1` (`2,431`)** | `100.0%` | `51.3%` (`1,248`) | `36.3%` (`883`) | `27.7%` (`673`) | `28.1%` (`683`) | `24.9%` (`606`) | `17.2%` (`417`) |
| **`neoforge_1.21.1` (`1,941`)** | `64.3%` (`1,248`) | `100.0%` | `36.9%` (`717`) | `36.8%` (`715`) | `27.8%` (`539`) | `24.6%` (`478`) | `17.7%` (`343`) |
| **`fabric_1.20.1` (`1,268`)** | `69.6%` (`883`) | `56.5%` (`717`) | `100.0%` | `61.6%` (`781`) | `30.0%` (`380`) | `25.9%` (`329`) | `18.5%` (`235`) |
| **`fabric_1.21.1` (`1,153`)** | `58.4%` (`673`) | `62.0%` (`715`) | `67.7%` (`781`) | `100.0%` | `25.8%` (`298`) | `23.8%` (`274`) | `17.9%` (`206`) |
| **`forge_1.19.2` (`759`)** | `90.0%` (`683`) | `71.0%` (`539`) | `50.1%` (`380`) | `39.3%` (`298`) | `100.0%` | `70.6%` (`536`) | `42.3%` (`321`) |
| **`forge_1.18.2` (`690`)** | `87.8%` (`606`) | `69.3%` (`478`) | `47.7%` (`329`) | `39.7%` (`274`) | `77.7%` (`536`) | `100.0%` | `42.5%` (`293`) |
| **`forge_1.16.5` (`551`)** | `75.7%` (`417`) | `62.3%` (`343`) | `42.6%` (`235`) | `37.4%` (`206`) | `58.3%` (`321`) | `53.2%` (`293`) | `100.0%` |

### 3.4 Loader-Specific Divergence & V1 Schema Stress Cases

1. **Forge/NeoForge vs. Fabric Modifier Architecture**:
   - Fabric modpacks ship keybind presets at higher rates (`63.0%` in `1.20.1`, `66.0%` in `1.21.1`, aided by `YOSBR` in `49` and `40` packs) than Forge/NeoForge (`42.5%–50.0%`), yet vanilla `options.txt` modifier suffixes (`SHIFT`/`CONTROL`/`ALT`) drop to **`0.12%`** (`13` entries per Fabric stratum vs. `4.20%–5.53%` in Forge/NeoForge), because Fabric lacks native `KeyModifier` support (`Amecs` / `NMUK` store extra chords/alternates in Fabric-specific files, `4` and `1` packs observed).
2. **`MaLiLib` Client Ecosystem Concentration on Fabric**:
   - `MaLiLib` hotkeys (`litematica`, `tweakeroo`, `minihud`, `itemscroller`) appear in **`18.0%`** (`36/200`) of `fabric_1.20.1` and **`15.5%`** (`31/200`) of `fabric_1.21.1` packs, versus `1.0%–2.0%` across `Forge` strata and `8.5%` (`17/200`) on `neoforge_1.21.1`. `MaLiLib` stores ordered chord lists (e.g., `"A,C"`) in JSON configs outside vanilla `KeyMapping`.
3. **Non-Identifier `KeyMapping` Strings, Scancodes & Multi-Colon Keys**:
   - Audited presets contain human-prose or symbol-heavy IDs (e.g., `HubExtend: Hunger Games - Poke Ball (in / out, like key 4)`, `Reload Menu | CTRL + ALT + `, `[Forgery] Toggle Stance`) as well as hardware scancodes (`forge_1.20.1`: `4`, `neoforge_1.21.1`: `2`, `fabric_1.20.1`: `1`) and `3` multi-colon key lines in `fabric_1.21.1`. Because [`manifest.schema.json`](../schema/manifest.schema.json) leaves `id` and `boundKey`/`defaultKey` as arbitrary non-empty strings without identifier regexes, all `71,545` entries passed validation cleanly.
4. **Explicit Boundaries Outside V1 `schema/`**:
   - The V1 schemas deliberately model single `(boundKey, boundModifier)` vanilla `KeyMapping` bindings (`NONE` | `SHIFT` | `CONTROL` | `ALT`) and will not capture out-of-band systems (`MaLiLib` multi-key sequences, `Amecs` multi-modifier chords such as `Ctrl+Shift`, `NMUK` secondary alternate bindings per `id`, radial wheels such as `KeybindsGalore`, or gamepad/controller bindings) without V0.2 extension fields or dedicated sidecar schemas.

---

## 4. Deep Static Audits on Two 1.21.1 NeoForge Modpacks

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

## 5. Design Decisions Derived from Empirical Findings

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
| Historical Forge `1.16.5`–`1.19.2` shares `75.7%–90.0%` of keys with `forge_1.20.1`, while `fabric_1.20.1`/`1.21.1` still share `58.4%–69.6%` (`forge_1.20.1`) and `56.5%–62.0%` (`neoforge_1.21.1`) | Train base `priors` jointly across `Forge 1.20.1` + `NeoForge 1.21.1` + `Fabric`, keyed by canonical `id` with `(loader, mcVersion)` metadata for fallback weighting. |
| `18.0%` (`fabric_1.20.1`) / `15.5%` (`fabric_1.21.1`) packs use `MaLiLib`, while `Amecs`/`NMUK` introduce multi-modifier or alternate bindings beyond `NONE/SHIFT/CONTROL/ALT` | Keep V1 schemas scoped to single-tuple vanilla `KeyMapping` (`71,545/71,545` pass) and reserve out-of-band chord/multi-binding formats (`MaLiLib`, `Amecs`, `NMUK`) for a V0.2 adapter extension. |
