# 多加载器整合包键位静态审计报告（2026-12）

> **Language**: [English](../empirical-keybind-audit.md) | 中文

> **范围与隐私声明**：本报告记录了 **2026-12-08** 对 Modrinth NeoForge Top 50 / Top 100 整合包、**七层跨加载器与跨版本 Modrinth 分层语料库（覆盖 `Forge`、`NeoForge` 与 `Fabric`，`1.16.5`–`1.21.1`，实际完成解析 `1,308` 份整合包）** 以及两份本地 Minecraft `1.21.1` NeoForge 实例的只读静态审计结果。文中仅保留聚合统计指标与公开 `KeyMapping` 翻译键 ID，不向本代码仓库提交任何第三方 `.mrpack` 归档或原始配置文件。

## 1. 审计方法与可复现性

### 1.1 Modrinth Top 50 / Top 100 `.mrpack` 语料

使用 [`keyloom_lab.corpus.modrinth`](../../analyzer-lab/src/keyloom_lab/corpus/modrinth.py) 检索 Modrinth API v2（`project_type=modpack`、`categories=neoforge`、`index=downloads`）：

```powershell
$env:PYTHONPATH="analyzer-lab/src"
python -m keyloom_lab modrinth-audit --limit 100 --max-size-mb 50 --cache-dir analyzer-lab/data/modrinth_neoforge --cutoffs 50,100
```

- 体积 `<= 50 MB` 的 `79` 份归档下载并缓存至本地解析（`local_file`）。
- 体积 `> 50 MB` 的 `21` 份大型归档（总计 `4,015.9 MB`）通过 `RemoteRangeFile` 发起 `HTTP 206 Partial Content` 分片请求（`http_range`），仅拉取 ZIP 中央目录、`modrinth.index.json` 以及键位覆盖文件（`options.txt`、`defaultoptions`、`yosbr`）。
- **样本覆盖率**：Top 50 达成 `50/50`（`local_file: 36`、`http_range: 14`），Top 100 达成 `100/100`（`local_file: 79`、`http_range: 21`），跳过数与错误数均为 `0`。

### 1.2 本地 1.21.1 NeoForge 实例静态审计

对两份本地大型 NeoForge `1.21.1` 整合包执行只读扫描，覆盖 `instance.json`、`options.txt`、`config/`、JAR 元数据与字节码（`META-INF/neoforge.mods.toml`、`Jar-in-Jar` 嵌套归档、`en_us.json` 以及 `IKeyConflictContext` 具体实现类）：
- **整合包 A**（`NeoForge 21.1.264`）：`270` 个顶层 JAR（声明模组 `273` 个 + `Jar-in-Jar` 子模块 `193` 个）。
- **整合包 B**（`NeoForge 21.1.256`，含 `Sinytra Connector`）：`299` 个顶层 JAR（声明模组 `315` 个 + `Jar-in-Jar` 子模块 `227` 个）。

---

## 2. Modrinth NeoForge Top 50 / Top 100 语料统计结果

### 2.1 整体汇总

| 统计指标 | Top 50（`n = 50`） | Top 100（`n = 100`） |
| :--- | :---: | :---: |
| **已解析整合包数** | `50`（`local_file: 36`, `http_range: 14`） | `100`（`local_file: 79`, `http_range: 21`） |
| **Minecraft 版本分布** | `1.21.1` (29), `26.3` (11), `1.20.1` (5), `26.1.2` (3), `1.21.4` (1), `1.21.10` (1) | `1.21.1` (54), `26.3` (18), `1.20.1` (13), `26.1.2` (6), `1.21.11` (3), `1.21.4` (2), `1.21.10` (2), `26.2` (1), `26.4-pre-3` (1) |
| **含键位覆盖文件的整合包** | **29 / 50 (58.0%)** | **57 / 100 (57.0%)** |
| **覆盖机制分布** | `options.txt` (22), `defaultoptions` (6), `yosbr` (2) | `options.txt` (45), `defaultoptions` (11), `yosbr` (3) |
| **包含的键位工具配置** | `mousetweaks` (18), `defaultoptions` (7), `malilib` (5), `imblocker` (4), `yosbr` (2), `nmuk` (1), `amecs` (1), `pingwheel` (1) | `mousetweaks` (35), `defaultoptions` (12), `malilib` (9), `imblocker` (7), `pingwheel` (5), `yosbr` (3), `amecs` (2), `controlling` (2), `nmuk` (1) |
| **去重后唯一 `KeyMapping` ID** | `1,100` | `1,415` |
| **总键位条目 / 未绑定条目** | `3,568` / `1,278` | `6,856` / `2,343` |
| **修饰键分布** | `NONE`: 3,424 · `CONTROL`: 70 · `SHIFT`: 48 · `ALT`: 26 | `NONE`: 6,582 · `CONTROL`: 131 · `SHIFT`: 98 · `ALT`: 45 |
| **格式与解析器校验** | `unparsed: 0` · `unexpected_modifiers: 0` · `scancode.*: 2` · `key.mouse.*: 281` | `unparsed: 0` · `unexpected_modifiers: 0` · `scancode.*: 2` · `key.mouse.*: 534` |
| **非 `key.` 前缀条目** | `842`（`gui`: 385, `iris`: 90, `keybind`: 89, `xaeroplus`: 60） | `1,632`（`gui`: 705, `iris`: 167, `keybind`: 158, `xaeroplus`: 108, `quark`: 62, `create`: 47） |

### 2.2 高共识解绑按键（Top 100）

整合包作者普遍将低频、旁观模式及辅助开关类动作设为未绑定（`key.keyboard.unknown`）以腾出主物理键位，同时保留核心地图与 HUD 快捷键：

| `KeyMapping` ID | 解绑包数 / 出现总包数 | 解绑率 | 对照（同模组保留绑定的按键） |
| :--- | :---: | :---: | :--- |
| `key.spectatorOutlines` | 52 / 52 | `100.0%` | — |
| `key.smoothCamera` | 49 / 52 | `94.2%` | — |
| `key.entityculling.toggle` | 38 / 38 | `100.0%` | — |
| `iris.keybind.wireframe` | 35 / 35 | `100.0%` | `iris.keybind.toggleShaders`（仅 6/44 未绑定） |
| `gui.xaero_zoom_in` / `zoom_out` / `toggle_map` / `toggle_waypoints` / `toggle_map_waypoints` / `toggle_slime` / `toggle_grid` | 24 / 24 | `100.0%` | `gui.xaero_waypoints_key`（1/24 未绑定）、`gui.xaero_minimap_settings`（3/24 未绑定）、`gui.xaero_enlarge_map`（6/24 未绑定） |

### 2.3 高频修饰键绑定（Top 100）

预设覆盖文件中的修饰键绑定高度集中在背包与配方查询 GUI 操作（尤以 JEI 为主）：

| `KeyMapping` ID | 修饰键绑定包数 / 出现总包数 |
| :--- | :---: |
| `key.jei.nextCategory`, `previousCategory`, `cheatItemStack`, `toggleHideIngredient`, `toggleWildcardHideIngredient` | 16 / 22 |
| `key.jei.toggleCheatModeConfigButton`, `toggleOverlay`, `focusSearch` | 15 / 22 |
| `key.jei.transferRecipeBookmark`, `maxTransferRecipeBookmark` | 13 / 20 |

### 2.4 预设覆盖文件内的残留冲突（Top 100）

在排除 **`288`** 条 MC 1.21.9+/26.x 的 F3 组合调试键（`key.debug.*`，其在 `options.txt` 中不带修饰键后缀序列化）后，作者整理过的预设中依然存在大量物理 `(boundKey, boundModifier)` 碰撞：

| 物理绑定（`boundKey`, `boundModifier`） | 存在残留冲突的整合包数 |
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

### 2.5 普通物理键位占用、核心原版键拆解与低竞争供给池（Top 100）

在 `52` 个含有效无修饰绑定条目的整合包中（已排除 `288` 条 F3 `key.debug.*` 记录），普通物理键（`boundModifier = NONE`）呈现清晰的生态分工：

1. **核心原版键位占用拆解**：

| 物理键 | 原版条目数 | 非原版条目数 | 冲突包数 | 共存模式 |
| :--- | :---: | :---: | :---: | :--- |
| `E` (`key.inventory`) | `50` | **`3`** | `1` | 全社区几乎绝对保留的原版键位 |
| `Q` (`key.drop`) | `49` | **`8`** | `6` | 极低 Mod 侵入 |
| `F` (`key.swapOffhand`) | `50` | `14` | `14` | 几乎全部为 GUI / 全屏地图动作（`journeymap` 6、`jei.focusSearch` 5） |
| `W` / `A` / `S` / `D` | 各 `52` | `19` / `27` / `8` / `8` | `13` / `23` / `6` / `7` | `W`（`ponder` 8+2）与 `A`（`jei.bookmark` 21）为 GUI/悬停专属；飞行/载具 Mod 复用移动键 |
| `Space` (`key.jump`) | `54` | `22` | `16` | 刻意共享的跳跃扩展动作（`aether` 5、`create_sa.flying` 3、`parcool.WallJump` 3） |
| `Left Shift` / `Left Control` | `55` / `55` | `65` / `33` | `30` / `17` | 刻意共享的按住修饰扩展（`jade.show_details` 22、`jei.pauseRecipeCycling` 10、`create.shift/ctrl_modifier` 6） |
| `Tab` (`key.playerlist`) | `51` | `25` | `12` | 常被工具模式切换键复用（`simulated.rotate_mode` 5、`craftingtweaks` 3） |
| `C` (`saveToolbarActivator`) | `34` | `75` | `27` | 创造模式专属原版键在 34 个包中未解绑，与 Mod 严重碰撞 |
| `X` (`loadToolbarActivator`) | `44` | `34` | `13` | 创造模式专属原版键在 43 个包中未解绑，占用左手常用热键 |

2. **非调试 Mod 单键争夺热点**：
   - `R`（`116` 条 Mod 记录 / `47` 包 / `29` 包冲突）：`iris.keybind.reload` (27)、`jei.showRecipe` (21)、`tacz.reload.desc` (5) — 无原版占用的第一高争夺键。
   - `Left Alt`（`89` 条 / `25` 包 / `17` 包冲突）：`Create` 系列主导（`toolmenu` 9、`toolbelt` 9、`alt_modifier` 6、`copycats` 5）。
   - `V`（`83` / `32` 包）、`B`（`80` / `31` 包：`xaero_new_waypoint` 16 vs `sophisticatedbackpacks` 8）、`C`（`75` / `33` 包）、`O`（`62` / `43` 包）、`U`（`61` / `35` 包）、`K`（`58` / `41` 包）、`Z`（`57` / `34` 包）、`G`（`53` / `25` 包）。

3. **低竞争可分配物理键供给池**：
   - 左手近区：`` ` ``（`grave.accent`：仅 `15` 条 Mod 记录 / `11` 包）与 `F11`（仅 `1` 条 Mod 记录；原版全屏）。
   - 右侧标点区：`/`（`0` 条 Mod 记录；原版命令）、`.`（`7`）、`,`（`9`）、`'`（`10`）、`;`（`12`）、`\`（`13`）、`[`（`17`）。
   - 功能键与扩展键：`Caps Lock`（`1` 条 Mod 记录）、`Right Alt`（`2`）、`F7`（`5`）、`F12`（`6`）、`F10`（`8`）、`F9`（`12`）、`F8`（`15`）。

---

## 3. 七层跨加载器与跨版本整合包语料审计（1,308 份整合包）

为检验从 `1.21.1` NeoForge 归纳的先验规律与 Schema 契约能否泛化到多加载器（`Forge`、`NeoForge`、`Fabric`）、中早版本（`1.16.5`、`1.18.2`、`1.19.2`）及长尾整合包，我们在 **2026-12-08** 使用 `keyloom_lab stratified-audit` 进行了两阶段精确版本分层扫描（`< 2 MB` 的 `.mrpack` 归档本地缓存，更大归档通过 `HTTP 206` Range 分片读取）：

```powershell
# Phase 1：主流 MC 1.20.1 / 1.21.1 四层主语料（共查询 1,050 包）
python -m keyloom_lab stratified-audit --strata "forge:1.20.1:450,neoforge:1.21.1:200,fabric:1.20.1:200,fabric:1.21.1:200" --max-size-mb 2 --cache-dir analyzer-lab/data/modrinth_strata --workers 8

# Phase 2：历史 Forge 精确版本分层（共查询 260 包）
python -m keyloom_lab stratified-audit --strata "forge:1.19.2:100,forge:1.18.2:80,forge:1.16.5:80" --max-size-mb 2 --cache-dir analyzer-lab/data/modrinth_strata_legacy --workers 8
```

### 3.1 七层分层汇总（`71,545` 条记录、`3,940` 个唯一键、`0` 次 Schema 校验失败）

| 分层 | 完成解析 / 查询数 | 含预设包数（占比） | 唯一键数 | 总记录数 | 未绑定（`key.keyboard.unknown`） | 带修饰键（`CTRL` / `SHIFT` / `ALT`） | `MaLiLib` 家族包数 | Schema 失败数 |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| `forge_1.20.1` | `449 / 450` | `199`（`44.3%`） | `2,431` | `27,011` | `10,338`（`38.3%`） | `1,494`（`786` / `505` / `203`，`5.53%`） | `9`（`2.0%`） | `0` |
| `neoforge_1.21.1` | `200 / 200` | `100`（`50.0%`） | `1,941` | `13,227` | `4,913`（`37.1%`） | `660`（`330` / `234` / `96`，`4.99%`） | `17`（`8.5%`） | `0` |
| `fabric_1.20.1` | `200 / 200` | `126`（`63.0%`） | `1,268` | `10,729` | `4,334`（`40.4%`） | `13`（`9` / `4` / `0`，`0.12%`） | `36`（`18.0%`） | `0` |
| `fabric_1.21.1` | `200 / 200` | `132`（`66.0%`） | `1,153` | `10,700` | `4,465`（`41.7%`） | `13`（`6` / `7` / `0`，`0.12%`） | `31`（`15.5%`） | `0` |
| `forge_1.19.2` | `99 / 100` | `43`（`43.4%`） | `759` | `4,378` | `1,563`（`35.7%`） | `214`（`111` / `75` / `28`，`4.89%`） | `1`（`1.0%`） | `0` |
| `forge_1.18.2` | `80 / 80` | `34`（`42.5%`） | `690` | `2,904` | `809`（`27.9%`） | `145`（`84` / `44` / `17`，`4.99%`） | `1`（`1.3%`） | `0` |
| `forge_1.16.5` | `80 / 80` | `36`（`45.0%`） | `551` | `2,596` | `668`（`25.7%`） | `109`（`57` / `35` / `17`，`4.20%`） | `1`（`1.3%`） | `0` |
| **总计（7 层）** | **`1,308 / 1,310`** | **`670`（`51.2%`）** | **`3,940`**（全局去重） | **`71,545`** | **`27,090`（`37.9%`）** | **`2,648`（`3.70%`）** | **`96`（`7.3%`）** | **`0`** |

- 仅 `2 / 1,310` 个远程归档解析异常（`forge_1.20.1` 第 `88` 名 `twd` 因压缩包重叠条目 `'overrides/options.txt'` 触发 Zip 保护；`forge_1.19.2` 第 `29` 名 `fatcat-100-day-zombie-apocalypse` 远程 Range GET 失败）。
- 所有提取到的 **`71,545` 条绑定记录**（`0` 条未解析行、`0` 个未知修饰符后缀）均直接通过 [`manifest.schema.json`](../../schema/manifest.schema.json) 校验。

### 3.2 `Forge 1.20.1` 边际键位发现曲线（Top 450）

| 排名截断 | 截断处最低下载量 | 累计唯一 `KeyMapping` ID 数 | 边际新增键数（每 `50` 包增量） |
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

发现曲线在 Top 200 并未收口：第 `201–450` 名额外贡献了 `686` 个新键位（占 `forge_1.20.1` 总词表的 `28.2%`），主要来自下载量约 `~6,700` 区间的 RPG/任务/漫改长尾整合包（第 `350–400` 名单段新增 `+236` 键）。

### 3.3 跨分层词表重合率矩阵

表格第 `(行, 列)` 单元格表示**行分层**的唯一 `KeyMapping` ID 中同时出现在**列分层**中的比例：

| 行分层 \ 被列分层覆盖 | `forge_1.20.1` (`2,431`) | `neoforge_1.21.1` (`1,941`) | `fabric_1.20.1` (`1,268`) | `fabric_1.21.1` (`1,153`) | `forge_1.19.2` (`759`) | `forge_1.18.2` (`690`) | `forge_1.16.5` (`551`) |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **`forge_1.20.1` (`2,431`)** | `100.0%` | `51.3%`（`1,248`） | `36.3%`（`883`） | `27.7%`（`673`） | `28.1%`（`683`） | `24.9%`（`606`） | `17.2%`（`417`） |
| **`neoforge_1.21.1` (`1,941`)** | `64.3%`（`1,248`） | `100.0%` | `36.9%`（`717`） | `36.8%`（`715`） | `27.8%`（`539`） | `24.6%`（`478`） | `17.7%`（`343`） |
| **`fabric_1.20.1` (`1,268`)** | `69.6%`（`883`） | `56.5%`（`717`） | `100.0%` | `61.6%`（`781`） | `30.0%`（`380`） | `25.9%`（`329`） | `18.5%`（`235`） |
| **`fabric_1.21.1` (`1,153`)** | `58.4%`（`673`） | `62.0%`（`715`） | `67.7%`（`781`） | `100.0%` | `25.8%`（`298`） | `23.8%`（`274`） | `17.9%`（`206`） |
| **`forge_1.19.2` (`759`)** | `90.0%`（`683`） | `71.0%`（`539`） | `50.1%`（`380`） | `39.3%`（`298`） | `100.0%` | `70.6%`（`536`） | `42.3%`（`321`） |
| **`forge_1.18.2` (`690`)** | `87.8%`（`606`） | `69.3%`（`478`） | `47.7%`（`329`） | `39.7%`（`274`） | `77.7%`（`536`） | `100.0%` | `42.5%`（`293`） |
| **`forge_1.16.5` (`551`)** | `75.7%`（`417`） | `62.3%`（`343`） | `42.6%`（`235`） | `37.4%`（`206`） | `58.3%`（`321`） | `53.2%`（`293`） | `100.0%` |

### 3.4 加载器生态分化与 V1 Schema 边界检验

1. **Forge/NeoForge 与 Fabric 的修饰键架构差异**：
   - Fabric 整合包内置默认键位预设的比例显著更高（`1.20.1` 为 `63.0%`，`1.21.1` 为 `66.0%`，其中 `49` 个与 `40` 个包使用 `YOSBR`），高于 Forge/NeoForge（`42.5%–50.0%`）；但原版 `options.txt` 中带修饰键后缀（`SHIFT`/`CONTROL`/`ALT`）的条目在 Fabric 上骤降至 **`0.12%`**（两个 Fabric 分层各仅 `13` 条，对比 Forge/NeoForge 的 `4.20%–5.53%`）。原因是 Fabric 无原生 `KeyModifier` 接口，由 `Amecs` / `NMUK` 等模组以扩展配置保存组合键或副键（分别检出 `4` 与 `1` 个包）。
2. **`MaLiLib` 系客户端生态在 Fabric 高度集中**：
   - `MaLiLib` 热键系（`litematica`、`tweakeroo`、`minihud`、`itemscroller`）在 `fabric_1.20.1` 占比 **`18.0%`**（`36/200`）、`fabric_1.21.1` 占比 **`15.5%`**（`31/200`），而 `Forge` 历史/主流分层仅 `1.0%–2.0%`、`neoforge_1.21.1` 为 `8.5%`（`17/200`）。`MaLiLib` 在独立 JSON 中存储有序多键序列（如 `"A,C"`），脱离原版 `KeyMapping`。
3. **非典型 `KeyMapping` 字符串、扫描码与多冒号行实测**：
   - 语料中实测出现大量带空格、标点与竖线的非标识符级键名（如 `HubExtend: Hunger Games - Poke Ball (in / out, like key 4)`、`Reload Menu | CTRL + ALT + `、`[Forgery] Toggle Stance`），以及硬件扫描码绑定（`forge_1.20.1` `4` 条、`neoforge_1.21.1` `2` 条、`fabric_1.20.1` `1` 条）与 `fabric_1.21.1` 中的 `3` 条多冒号 `options.txt` 行。由于 [`manifest.schema.json`](../../schema/manifest.schema.json) 对 `id` 和 `boundKey`/`defaultKey` 未强加标识符正则限制，全部 `71,545` 条记录 `0` 失败通过验证。
4. **V1 Schema 明确未覆盖的数据边界（预留至 V0.2 演进）**：
   - V1 Schema 刻意只建模单二元组 `(boundKey, boundModifier)`（枚举仅含 `NONE` / `SHIFT` / `CONTROL` / `ALT`）的原版 `KeyMapping` 体系；诸如 `MaLiLib` 有序热键序列、`Amecs` 多修饰键组合（如 `Ctrl+Shift`）、`NMUK` 同键多绑（副键）、`KeybindsGalore` 轮盘分组以及手柄控制器绑定均在当前 V1 建模边界之外。

---

## 4. 两份本地 1.21.1 NeoForge 整合包深度静态审计

| 指标 | 整合包 A（`NeoForge 21.1.264`） | 整合包 B（`NeoForge 21.1.256`） |
| :--- | :---: | :---: |
| **顶层 JAR / 声明模组 / `Jar-in-Jar`** | `270` / `273` / `193` | `299` / `315` / `227` |
| **`options.txt` 按键总数（已绑定 / 未绑定）** | `347`（`229` / `118`） | `445`（`267` / `178`） |
| **带修饰键绑定数** | `35`（`CONTROL`: 21, `SHIFT`: 7, `ALT`: 7） | `30`（`CONTROL`: 17, `SHIFT`: 7, `ALT`: 6） |
| **冲突的 `(key, modifier)` 二元组数** | `50`（如 `left.alt`: 11, `tab`: 10, `x`: 9, `c`: 8） | `50`（如 `left.alt`: 12, `left.control`: 11, `tab`: 11, `c`: 9） |
| **自定义 `IKeyConflictContext` 类** | `5` | `8`（含 `3` 个 `$1`/`$2` 匿名内部类） |
| **缺失 `en_us.json` 译文的非原版按键** | `11` | `26`（含 `22` 个卸载模组后遗留的孤立键） |
| **无法通过词法拆分匹配 `modId` 的非原版按键** | `61 / 313`（`19.5%`） | `129 / 411`（`31.4%`） |

- **跨包键位重合度**：整合包 A（`347` 键）与整合包 B（`445` 键）共享 **`255` 个完全相同的 `KeyMapping` ID**（占整合包 B 总键数的 **`57.3%`**），验证了精确 ID 先验查表作为首选跨包迁移层的有效性。
- **无命名空间翻译键**：整合包 B 包含不带模组前缀的 `key.special_ability`（由 `alexscaves` 注册），表明若 `priors` 索引完全忽略 `ownerModId` 将存在跨模组语义碰撞风险。
- **非原版改键界面**：整合包 B 使用 `visual_keybinder` 而非 `controlling`，证明会话内重绑跟踪必须挂钩底层状态提交点，而非特定 GUI `Screen` 类。

---

## 5. 实证结论对 V1 Schema 与求解器设计的约束映射

| 实测观察 | Schema / 架构设计决策 |
| :--- | :--- |
| Top 100 含 `276` 条修饰键记录；本地单包含 `30–35` 条 | 在 [`manifest.schema.json`](../../schema/manifest.schema.json) 与 [`rebind.schema.json`](../../schema/rebind.schema.json) 中将绑定建模为 `(key, modifier)` 二元组（`defaultModifier`、`boundModifier`）。 |
| 每包存在 `5–8` 个自定义 `IKeyConflictContext` 类（含 `$1`/`$2` 匿名类） | 为 `context` 枚举新增 `CUSTOM`，并配合非空 `rawContext`（`FQN#ENUM_NAME` 或 `Class.getName()`；禁用 `getSimpleName()` 与 `Object.toString()`）。 |
| `19.5%–31.4%` 的按键 ID 不含 `modId` 词元；存在 `193–227` 个 `Jar-in-Jar` 模块及 `${file.jarVersion}` 占位符 | `manifest.mods` 必须从加载器运行时注册表（`ModList`）读取，而非静态扫描 JAR 文件。 |
| 每包有 `11–26` 个按键缺少 `en_us.json` 译文，且存在 `key.special_ability` 等无命名空间键 | `enName`、`enCategory` 与 `ownerModId` 设为可空（`string \| null`）；[`priors.schema.json`](../../schema/priors.schema.json) 以规范化 `id` 为主键并在离线聚合时通过 `ownerModId` 进行碰撞消歧。 |
| 存在多样化第三方键位编辑器（`visual_keybinder`、`controlling`、`keybindsgalore`） | 在 `KeyMapping.resetMapping()` / `Options.save()` 处发射 `rebind` 差分记录，而非仅依赖 `KeyBindsScreen.onClose()`。 |
| 即使经过作者手动整理，Top 100 中仍有 `32` 个包在 `mouse.middle`、`29` 个包在 `r`、`27` 个包在 `c` 存在冲突 | 仅靠静态解绑无法消化高密度整合包冲突，必须依靠 `KeyLoom: AutoBind` 的上下文隔离、径向轮盘与约束求解器。 |
| `288` 条 MC 1.21.9+/26.x F3 组合调试键（`key.debug.*`）不带修饰键后缀序列化 | `KeyLoom: Sampler` 与 `KeyLoom: AutoBind` 在裸键冲突检测中必须排除 `key.debug.*`，避免在 `A`/`S`/`D`/`C`/`B`/`G` 上产生假阳性冲突。 |
| `Space`（`22` 条 Mod 记录）与 `Left Shift`/`Control`（`65`/`33`）承载大量刻意共享的动作扩展（`aether`、`parcool`、`jade`、`create`） | 求解器需保留此类按住修饰与跳跃扩展共享，不可强行迁移到其他键位。 |
| 创造模式专属的 `saveToolbarActivator`（`C`，`34` 包）与 `loadToolbarActivator`（`X`，`43` 包）长期默认绑定 | 在生存模式排键预设中不应将 `C` 与 `X` 按 `WASD`/`E`/`Q`/`F` 同等级硬锁定。 |
| `grave.accent`（`15` 条 Mod 记录）、`/`（`0`）、`.`/`,`/`'`/`;`/`F7`–`F12` 竞争极低 | 使用实测社区键位占用度加权求解器的人体工学空闲供给评分，而非仅凭几何距离。 |
| 历史 Forge `1.16.5`–`1.19.2` 与 `forge_1.20.1` 键位重合率达 `75.7%–90.0%`，`fabric_1.20.1`/`1.21.1` 与 `forge_1.20.1` 重合 `58.4%–69.6%`（与 `neoforge_1.21.1` 重合 `56.5%–62.0%`） | 跨 `Forge 1.20.1` + `NeoForge 1.21.1` + `Fabric` 联合训练基础 `priors`，以规范化 `id` 为主键并附带 `(loader, mcVersion)` 元数据权重回退。 |
| `fabric_1.20.1`/`1.21.1` 分别有 `18.0%` / `15.5%` 整合包使用 `MaLiLib`，而 `Amecs`/`NMUK` 引入 `NONE/SHIFT/CONTROL/ALT` 之外的多修饰/副键机制 | 保持 V1 Schema 专注单二元组原版 `KeyMapping` 契约（`71,545/71,545` 实测通过），将 `MaLiLib`/`Amecs`/`NMUK` 等外挂按键系统留作 V0.2 适配器扩展。 |
