# NeoForge 整合包键位静态审计报告（2026-12）

> **Language**: [English](../empirical-keybind-audit.md) | 中文

> **范围与隐私声明**：本报告记录了 **2026-12-08** 对 Modrinth NeoForge 整合包（下载量 Top 50 / Top 100）及两份本地 Minecraft `1.21.1` NeoForge 实例的只读静态审计结果。文中仅保留聚合统计指标与公开 `KeyMapping` 翻译键 ID，不向本代码仓库提交任何第三方 `.mrpack` 归档或原始配置文件。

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

即便在作者已整理并随包分发键位预设的整合包中，无修饰单键上的物理 `(boundKey, boundModifier)` 碰撞依然普遍存在：

| 物理绑定（`boundModifier = NONE`） | 存在残留冲突的整合包数 |
| :--- | :---: |
| `key.keyboard.c` | `35` |
| `key.keyboard.a` | `33` |
| `key.mouse.middle` | `32` |
| `key.keyboard.left.shift` | `30` |
| `key.keyboard.r` | `29` |
| `key.mouse.right` | `27` |
| `key.mouse.left` | `25` |
| `key.keyboard.g` / `key.keyboard.b` | `21` / `21` |
| `key.keyboard.v` | `20` |

---

## 3. 两份本地 1.21.1 NeoForge 整合包深度静态审计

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

## 4. 实证结论对 V1 Schema 与求解器设计的约束映射

| 实测观察 | Schema / 架构设计决策 |
| :--- | :--- |
| Top 100 含 `276` 条修饰键记录；本地单包含 `30–35` 条 | 在 [`manifest.schema.json`](../../schema/manifest.schema.json) 与 [`rebind.schema.json`](../../schema/rebind.schema.json) 中将绑定建模为 `(key, modifier)` 二元组（`defaultModifier`、`boundModifier`）。 |
| 每包存在 `5–8` 个自定义 `IKeyConflictContext` 类（含 `$1`/`$2` 匿名类） | 为 `context` 枚举新增 `CUSTOM`，并配合非空 `rawContext`（`FQN#ENUM_NAME` 或 `Class.getName()`；禁用 `getSimpleName()` 与 `Object.toString()`）。 |
| `19.5%–31.4%` 的按键 ID 不含 `modId` 词元；存在 `193–227` 个 `Jar-in-Jar` 模块及 `${file.jarVersion}` 占位符 | `manifest.mods` 必须从加载器运行时注册表（`ModList`）读取，而非静态扫描 JAR 文件。 |
| 每包有 `11–26` 个按键缺少 `en_us.json` 译文，且存在 `key.special_ability` 等无命名空间键 | `enName`、`enCategory` 与 `ownerModId` 设为可空（`string \| null`）；[`priors.schema.json`](../../schema/priors.schema.json) 以规范化 `id` 为主键并在离线聚合时通过 `ownerModId` 进行碰撞消歧。 |
| 存在多样化第三方键位编辑器（`visual_keybinder`、`controlling`、`keybindsgalore`） | 在 `KeyMapping.resetMapping()` / `Options.save()` 处发射 `rebind` 差分记录，而非仅依赖 `KeyBindsScreen.onClose()`。 |
| 即使经过作者手动整理，Top 100 中仍有 `35` 个包存在 `key.keyboard.c` 冲突 | 仅靠静态解绑无法消化高密度整合包冲突，必须依靠 `KeyLoom: AutoBind` 的上下文隔离、径向轮盘与约束求解器。 |
