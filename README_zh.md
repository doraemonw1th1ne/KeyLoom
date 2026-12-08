# KeyLoom（织键）

> **Language**: [English](README.md) | 中文

纯客户端 Minecraft 键位管理与行为采样套件：**KeyLoom: AutoBind**（键位管理界面、径向轮盘与约束求解器）、**KeyLoom: Sampler**（本地时间片 `KeyMapping` 采样器）以及 **KeyLoom: Analyzer Lab**（离线切片分析与跨整合包先验建模）。

## 套件组件

| 组件 | 路径 | 说明 |
| :--- | :--- | :--- |
| **KeyLoom: AutoBind** | [`mods/autobind`](mods/autobind) | 纯客户端键位管理 Mod：虚拟键盘视图、冲突/自定义径向轮盘、带约束冲突求解器及 JSON 预设导入导出。 |
| **KeyLoom: Sampler** | [`mods/sampler`](mods/sampler) | 零依赖纯客户端 Mod，通过只读 `Mixin` 挂钩 `KeyMapping` 实现本地时间片采样。 |
| **KeyLoom: Analyzer Lab** | [`analyzer-lab`](analyzer-lab) | 离线 Python 工具链，负责时间片聚合、热度/突发度评分、功能原型共现分析及跨整合包先验权重导出。 |
| **Shared Core** | [`mods/shared-core`](mods/shared-core) | 跨 Mod 共享的纯 Java 核心模块（Schema 数据模型、`KeyMapping` 抽象与约束求解器）。 |
| **Shared Schemas** | [`schema`](schema) | Java 端与 Python 端共享的规范化 JSON Schema Draft 2020-12 定义（`manifest`、`slice`、`rebind`、`priors`）。 |

## 纯本地采样原则（`KeyLoom: Sampler`）

`KeyLoom: Sampler` 仅执行**本地时间片采样**：
- **纯本地明文输出**：在本地生成紧凑的 `.jsonl` 会话文件，便于玩家自查或自愿分享。
- **零网络 I/O**：不包含任何后台上报、遥测服务端点或统计服务器通信。
- **只读观测插桩**：仅通过只读 `Mixin` 统计 `KeyMapping` 动作触发次数、按住时长、界面上下文（`IN_GAME` / `GUI`）及主手物品所属 `modId`，绝不篡改游戏行为，也不记录原始键盘字符或聊天内容。

## Monorepo 目录结构

```text
KeyLoom/
├── README.md
├── README_zh.md
├── LICENSE
├── docs/                   # 架构设计与实证审计文档（含 docs/zh/ 中文版）
├── schema/                 # 共享 JSON Schema 契约与参考样例
├── mods/                   # Java / Gradle 多项目 Mod 工程
│   ├── shared-core/        # 共享 POJO、抽象层与约束求解器
│   ├── sampler/            # KeyLoom: Sampler (common / fabric / neoforge / forge)
│   └── autobind/           # KeyLoom: AutoBind (common / fabric / neoforge / forge)
├── analyzer-lab/           # KeyLoom: Analyzer Lab (Python / uv)
│   ├── src/keyloom_lab/
│   ├── tests/
│   ├── data/               # 本地原始 .jsonl 会话与 .mrpack 缓存（已加入 .gitignore）
│   └── artifacts/          # 导出的先验表与轻量模型权重
└── .github/
    ├── workflows/          # 按路径过滤的 CI 与带前缀 Tag 发版流水线
    └── ISSUE_TEMPLATE/     # 按组件分类的问题反馈模板
```

## 文档与实证审计

- [架构设计](docs/zh/architecture.md) — 四层解耦架构、跨整合包迁移层级与组合优化求解器设计。
- [共享 Schema 契约](schema/README.md) — V1 规范化 JSON Schema 定义（`manifest`、`slice`、`rebind`、`priors`）。
- [多加载器整合包键位静态审计报告（2026-12）](docs/zh/empirical-keybind-audit.md) — 针对 Modrinth NeoForge Top 100、七层跨加载器/跨版本 Modrinth 分层语料库（`Forge`、`NeoForge`、`Fabric` on `1.16.5`–`1.21.1`，完成解析 `1,308` 份整合包）及两份 `1.21.1` NeoForge 本地实例的实测审计：
  - **七层跨加载器全量检验（`1,308 / 1,310` 包完成解析）**：`670` 个整合包（`51.2%`）携带键位预设，共采集 `71,545` 条绑定记录与 `3,940` 个全局唯一键位 ID，对 [`manifest.schema.json`](schema/manifest.schema.json) 的 Schema 校验失败数为 `0`。其中 `Fabric` 预设率达 `63.0%`–`66.0%`（`YOSBR`），但原版修饰键条目仅 `0.12%`（`MaLiLib` 占 `15.5%`–`18.0%`），对比 `Forge`/`NeoForge` 的 `4.20%`–`5.53%`。
  - **高共识解绑、残留冲突与低竞争供给**：`key.entityculling.toggle`（`38/38` 未绑定）与 `iris.keybind.wireframe`（`35/35` 未绑定）呈现高度解绑共识，而排除 `288` 条 F3 `key.debug.*` 组合键后，预设内依然在 `key.mouse.middle`（`32` 包）、`key.keyboard.r`（`29` 包）与 `key.keyboard.c`（`27` 包）存在高频残留冲突；同时 `grave.accent`（`15` 条 Mod 记录）与 `/`（`0` 条）竞争极低。
  - **跨包与跨分层重合度验证**：两份本地 `1.21.1` NeoForge 实例共享 `255` 个 `KeyMapping` ID（`57.3%`）；历史 Forge `1.16.5`–`1.19.2` 与 `forge_1.20.1` 重合度达 `75.7%`–`90.0%`，`fabric_1.20.1`/`1.21.1` 与 `forge_1.20.1`/`neoforge_1.21.1` 亦保留 `56.5%`–`69.6%` 重合，同时明确划定 `MaLiLib`、`Amecs` 与 `NMUK` 等外挂键位系统属于 V1 Schema 之外的 V0.2 扩展边界。

## 发版 Tag 约定

单仓库内各子组件通过带前缀的 Git Tag 独立打包发版：
- `sampler/vX.Y.Z` — 构建并发布 **KeyLoom: Sampler**
- `autobind/vX.Y.Z` — 构建并发布 **KeyLoom: AutoBind**

## 版本路线

1. **V0.1 — 本地采样与离线分析**：实现 `KeyLoom: Sampler` 与 `KeyLoom: Analyzer Lab`，完成真实整合包时间片数据采集与统计分析。
2. **V0.2 — AutoBind 界面、预设导出与径向轮盘**：实现键位管理界面、JSON 预设导入导出与双模式径向轮盘。
3. **V1.0 — 跨包先验模型、约束求解器与本地 EMA 自适应**：集成离线先验表（`known_priors.json`）、轻量机器学习回退权重（`fallback_model.json`）、组合约束求解器与本地 EMA 平滑微调。

## 开源协议

基于 [MIT License](LICENSE) 开源。
