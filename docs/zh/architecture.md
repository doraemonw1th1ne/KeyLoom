# KeyLoom 系统架构

> **Language**: [English](../architecture.md) | 中文

KeyLoom 将**运行时数据采样**、**离线统计聚合与模型训练**、**带约束组合优化求解**以及**游戏内交互界面**拆分为四个解耦的层次。

## 1. 本地时间片采样（`KeyLoom: Sampler`）

为避免“全局平均导致的时序稀释问题”（例如长周期整合包前期数十小时建造将后期战斗按键频率稀释为极低均值），`KeyLoom: Sampler` 按固定时间片采集活动计数，而非仅记录整局总数：

- **`Duck Interface` + `KeyMapping` 只读 `Mixin`**：
  - 挂钩 `consumeClick()`、`isDown()` / `setDown()` 以及 `matches()` / `matchesMouse()`，在 `KeyMapping` 实例上混入原始类型计数器，实现高频回调零堆内存分配。
  - 绝不捕获原始键盘字符序列、聊天消息或网络数据包。
- **挂机与暂停过滤**：同时记录有效活跃时长（`activeSec`，仅在进入世界、未暂停且窗口获得焦点时累加）与墙钟区间（`wallSec`、`endedAt`），用于量化暂停与切屏比例。
- **防崩溃追加落盘（JSONL）**：
  - 进世界时写入 1 条 `manifest` 记录，包含从加载器运行时注册表（`ModList`）获取的模组版本映射 `mods`、带 `KeyModifier` 二元组的 `KeyMapping` 绑定状态（`defaultModifier` / `boundModifier`）、归一化 `context` 与确定性 `rawContext`（枚举类型输出 `FQN#ENUM_NAME`，非枚举/匿名内部类输出 `Class.getName()`，禁用返回空串的 `getSimpleName()` 或带不稳定哈希的 `Object.toString()`）、可空字段 `enName` / `enCategory` / `ownerModId` 以及 `conflictCount`。
  - 每约 2 分钟有效游玩追加 1 条 `slice` 记录，仅写入本片内触发次数大于 0 的按键。
  - 在 `KeyMapping.resetMapping()` 或 `Options.save()` 状态提交点检测到键位变化时追加增量 `rebind` 差异记录（`afterSliceIdx`、`changes[]`），兼容 `Visual Keybinder`、`Controlling` 等第三方键位编辑界面。

## 2. 离线统计分析与跨包迁移（`KeyLoom: Analyzer Lab`）

KeyLoom 在架构上**将行为画像预测与物理键位分配解耦**：
- 物理键位分配高度依赖当前整合包内共存的竞争按键集合，不可直接跨包迁移；
- 动作的固有属性（`activeHeat`、`burstUrgency`、`holdProb`、`guiProb`、`handBound`、`archetype`）具备稳定的跨包可迁移性。

跨整合包迁移通过三层机制实现：
1. **精确 ID 先验表（`known_priors.json`）**：直接以规范化 `KeyMapping` 翻译键 `id` 为主键（不采用 `modId:id` 拼接，因实测大量键名不含 `modId` 前缀）聚合多包固有画像；针对无命名空间按键（如 `key.special_ability`），在离线聚合时校验 `ownerModId` 消除跨模组语义碰撞；基于活跃片高分位热度（如 P90）与突发密度（`maxBurst10s`）评分，并标记未游玩到的后期模组（`UNCOVERED_MOD`）防止误降权。
2. **零样本静态特征回退模型（`fallback_model.json`）**：针对未见过的新模组或缺少 `en_us` 译文的按键，基于 `TF-IDF` / 词法特征、作者默认键区位及加载器上下文训练轻量监督模型并导出紧凑权重。
3. **功能原型（Archetype）共现与互斥矩阵**：在 `COMBAT_ACTIVE`、`BUILDING_TECH`、`EXPLORATION_NAV`、`INVENTORY_GUI`、`SOCIAL_COMM`、`SYSTEM_CONFIG`、`MOVEMENT_CORE` 等功能原型层级汇总时间片共现关系，支持跨模组互斥工况复用与轮盘聚类。

### 工况识别与工况内归一化（消除战斗态与生产态量级偏置）

不同玩法工况下的原始触发频次天然不在同一量级：战斗态按键（换弹、翻滚、法术等）在单个 `2` 分钟时间片内常达 `30–100+` 次，而机械动力、AE2、建筑/蓝图工具等生产与建造态核心按键在 `2` 分钟内通常仅触发 `3–10` 次。若直接拿绝对频次排序或训练模型，战斗键会在数值上压倒所有生产键，导致生产核心按键被误降权。

`KeyLoom: Analyzer Lab` 在不破坏 V1 简洁采样契约的前提下通过以下四点解决：
1. **时间片工况识别**：利用 V1 `slice` 已有信号（`maxBurst10s`、`gui / (inGame + gui)` 界面占比、`holdTicks` 与 `handMods`），先将活跃时间片聚类/分类为 `COMBAT`、`PRODUCTION_BUILD`、`EXPLORATION` 与 `INVENTORY_GUI` 等工况。
2. **工况内归一化 `activeHeat`**：在主导工况切片内部分别计算按键触发频次的**工况内分位排名 + 同工况切片覆盖率**，使生产态核心按键与战斗态核心按键在“重要性”维度上处于同一权重区间。
3. **`activeHeat` 与 `burstUrgency` 正交解耦**：重要度（`activeHeat`）与低延迟敏感度（基于 `maxBurst10s` 的 `burstUrgency`）相互独立——高突发的战斗键严格独占左手裸单键，而高重要度、低突发的生产键绝不会被当成低频配置键回收，既保留在主热键区，也可安全配合修饰键、主槽轮盘或利用 `archetypeMatrix` 互斥性在战斗/生产双 Profile 间共享物理键位。
4. **V0.2 可选演进留口**：首批真实 `.jsonl` 会话回流验证后，若纯输入特征在“轻战斗 + 探索”混合切片中仍有歧义，再评估于 V0.2 `slice` 中补充 2–3 个只读环境计数标量（如 `damageTakenCount`、`attackEntityCount`、`blockPlaceOrBreakCount`）作为工况锚点。

### 后续待办（TODO）

- [ ] **离线语料补充整合包类型与 TAG（仅限离线层）**：在 `analyzer-lab` 中直接复用已缓存的 `search_*.json` 语料元数据，透传 Modrinth `display_categories` 与 `categories`（保持与 [`manifest.schema.json`](../../schema/manifest.schema.json) 解耦，避免线上缺乏外部商店标签导致 Training-Serving Skew）。离线用途包括：① 作为 `archetype` 弱监督与 `key_id × tag` PMI 关联特征辅助训练 `fallback_model.json`；② 将 `optimization`/`lightweight` 纯优化包与重度整合包冲突统计分层去偏；③ 支持 Leave-One-Genre-Out 离线泛化验证划分；④ 离线蒸馏零网络 `mods -> pack_archetype` 轻量推断器。

## 3. 约束优化求解器与本地自适应（`mods/shared-core`）

选用**传统轻量机器学习 + 组合优化 + 指数移动平均（EMA）平滑**而非深度神经网络或强化学习（RL）的工程依据：
- **样本规模与客户端开销**：数千个唯一 `KeyMapping` 条目适合线性模型与浅层树模型（导出权重 `< 150 KB`、加载耗时 `< 10 ms`，客户端无需引入原生深度学习推理运行时）。
- **硬约束保障**：组合优化（优先级贪心初始化 + 局部搜索 / 模拟退火）严格保护核心基础键（`WASD`、鼠标键、用户锁定键），并禁止将高突发或需持续长按的动作误放入普通轮盘。
- **无破坏性试探**：不同于 RL 的在线探索，离线先验配合显式 Diff 预览不会在战斗中途随机打乱玩家键位。
- **本地 EMA 平滑微调**：随着当前整合包本地时间片不断累积，最终权重由跨包先验平滑过渡至本地实测观测：

  `weight_final = (1 - alpha) * prior_cross_pack + alpha * observed_local`

## 4. 客户端界面与输入层（`KeyLoom: AutoBind`）

- **键位管理界面**：支持搜索、冲突/未绑定过滤、分类分组、虚拟键盘热力视图与快照撤销。
- **双模式径向轮盘**：同时支持冲突触发轮盘与自定义分组轮盘，分别适配脉冲触发（`consumeClick`）、按住转开关锁存（`isDown`）以及底层按键事件注入（`matches`）。
- **JSON 预设序列化**：导入导出纯净的键位与轮盘 JSON 预设，支持按已安装模组过滤、变更 Diff 预览以及整合包默认配置格式导出。
