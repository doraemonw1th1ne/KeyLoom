# KeyLoom: Sampler（本地时间片采样器）

> **Language**: [English](README.md) | 中文

轻量级纯客户端 Minecraft 模组，用于对已注册 `KeyMapping` 的触发行为执行**本地时间片采样**。

## 支持版本与构建产物（V0.1）

| Minecraft | 加载器 | 产物文件名 | 前置依赖 |
| :---: | :---: | :--- | :--- |
| `1.21.1` | `NeoForge` | `keyloom-sampler-neoforge-1.21.1-<version>.jar` | 无需前置（已内嵌 `:shared-core`） |
| `1.20.1` | `Forge` / `NeoForge (47.1.x)` | `keyloom-sampler-forge-neoforge-1.20.1-<version>.jar` | 无需前置（已内嵌 `:shared-core`，运行期自动识别 `loader`） |
| `1.21.1` | `Fabric` | `keyloom-sampler-fabric-1.21.1-<version>.jar` | 无需强制前置（装 `fabric-api` 时启用 `/keyloom` 指令） |
| `1.20.1` | `Fabric` | `keyloom-sampler-fabric-1.20.1-<version>.jar` | 无需强制前置（装 `fabric-api` 时启用 `/keyloom` 指令） |

- **零强制前置**：将对应版本 JAR 直接放入 `mods/` 即可运行。
- **零新增 Keybind**：不注册任何 `KeyMapping`，不会在游戏「按键绑定」设置中增加任何条目，也不会与任何模组争夺物理键位。
- **只读插桩**：通过 `KeyMappingStats`（`Duck Interface`）与 `Mixin` 只读挂钩 `KeyMapping` 及 `Options.save()`，绝不取消或改写原有按键行为。

## 本地存储与数据采集范围

`KeyLoom: Sampler` **完全离线运行**（无网络 I/O、不注册自定义网络包通道），仅统计已注册 `KeyMapping` 的触发计数，不读取 Mojang 账户 UUID 或玩家用户名，也绝不捕获聊天文本或未绑定的裸键盘输入事件。

所有输出文件均保存在当前游戏实例根目录 `<gameDir>` 下（即与 `mods/`、`config/`、`saves/` 同级的 `.minecraft` 或启动器版本/整合包隔离目录）：

- **单局会话切片目录**：`<gameDir>/keyloom/sessions/`
- **文件名格式**：`session-<UTC时间 yyyyMMdd-HHmmss>-<sessionId前8位>.jsonl`
  - 进入世界时立即写入 `manifest`；此后每 **`120` 秒**有效游玩（未暂停且窗口获得焦点）、执行 `/keyloom flush` 或退出世界时追加写入 `slice` 并实时 `flush()`；发生改键提交时追加写入 `rebind`。
- **本地匿名 ID 文件**：`<gameDir>/keyloom/player_id.txt`（纯本地随机生成的 UUID v4）。

游戏内快速定位：输入 `/keyloom open` 可直接在系统文件资源管理器中打开 `<gameDir>/keyloom/sessions/`；输入 `/keyloom status` 会打印当前正在写入的完整 `.jsonl` 文件路径。

## 游戏内客户端指令

> 注：在 **Fabric** 端，`/keyloom` 客户端指令需要搭配 `fabric-api`（`fabric-command-api-v2`）；即使未安装 `fabric-api`，核心后台 `.jsonl` 采样依然正常工作。

- `/keyloom status` — 查看当前采样会话状态、已注册按键数、当前时间片计时与完整 `.jsonl` 输出路径。
- `/keyloom top [limit]` — 查看本局累计触发次数排名前 `N` 的 `KeyMapping` ID。
- `/keyloom flush` — 立即将当前时间片数据写入磁盘文件。
- `/keyloom open` — 在文件资源管理器中打开 `<gameDir>/keyloom/sessions/`。

## 从仓库根目录构建

```powershell
# 编译全部 4 个版本 JAR 并统一收集到 mods/sampler/build/dist/
.\mods\gradlew.bat -p mods :shared-core:test :sampler:build
```
