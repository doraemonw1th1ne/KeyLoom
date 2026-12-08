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
| 即使经过作者手动整理，Top 100 中仍有 `32` 个包在 `mouse.middle`、`29` 个包在 `r`、`27` 个包在 `c` 存在冲突 | 仅靠静态解绑无法消化高密度整合包冲突，必须依靠 `KeyLoom: AutoBind` 的上下文隔离、径向轮盘与约束求解器。 |
| `288` 条 MC 1.21.9+/26.x F3 组合调试键（`key.debug.*`）不带修饰键后缀序列化 | `KeyLoom: Sampler` 与 `KeyLoom: AutoBind` 在裸键冲突检测中必须排除 `key.debug.*`，避免在 `A`/`S`/`D`/`C`/`B`/`G` 上产生假阳性冲突。 |
| `Space`（`22` 条 Mod 记录）与 `Left Shift`/`Control`（`65`/`33`）承载大量刻意共享的动作扩展（`aether`、`parcool`、`jade`、`create`） | 求解器需保留此类按住修饰与跳跃扩展共享，不可强行迁移到其他键位。 |
| 创造模式专属的 `saveToolbarActivator`（`C`，`34` 包）与 `loadToolbarActivator`（`X`，`43` 包）长期默认绑定 | 在生存模式排键预设中不应将 `C` 与 `X` 按 `WASD`/`E`/`Q`/`F` 同等级硬锁定。 |
| `grave.accent`（`15` 条 Mod 记录）、`/`（`0`）、`.`/`,`/`'`/`;`/`F7`–`F12` 竞争极低 | 使用实测社区键位占用度加权求解器的人体工学空闲供给评分，而非仅凭几何距离。 |
