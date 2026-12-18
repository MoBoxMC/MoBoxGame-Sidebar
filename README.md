# MoBoxGame-Sidebar

MoBoxGame 系列 Spigot 通用侧边栏插件，为大厅服和游戏服提供可配置、每个玩家独立的侧边栏。

## 功能

- 每个玩家使用独立计分板，互不影响。
- 标题与内容全部通过配置维护，默认每 20 tick 刷新一次。
- 支持全局默认、按世界覆盖和按服务器覆盖。
- 兼容 Spigot 1.8 的 16 字符 Team 限制，长行自动拆分且不闪烁。
- 支持颜色代码、空行占位和最多 15 行内容。
- 支持 `/sidebar toggle`、`/sidebar reload` 和 `/sidebar status`。
- 可选读取点券、等级和 VIP；对应插件缺失时不会影响 Sidebar 启动。
- 可选解析 PlaceholderAPI 的 `%placeholder%` 变量。
- 不需要数据库，不使用 Redis。

## 安装

### 环境要求

- Spigot 或 Paper 1.8.8
- Java 8
- 必需插件 `MoBoxGame-Lib-Spigot`
- 可选插件 `MoBoxGame-Points`、`MoBoxGame-Level`、`MoBoxGame-VIP`、`PlaceholderAPI`

### 安装步骤

1. 将 `MoBoxGame-Lib-Spigot-*.jar` 和 `MoBoxGame-Sidebar.jar` 放入服务器 `plugins/` 目录。
2. 启动一次服务器。
3. 在 `plugins/MoBoxGame-Lib/config.yml` 设置当前服务器的 `server-id`，例如 `lobby-01`、`hunter-01`。
4. 编辑 `plugins/MoBoxGame-Sidebar/config.yml` 的标题、内容和可选插件设置。
5. 执行 `/sidebar reload`，或重启服务器。

```text
plugins/
├─ MoBoxGame-Lib-Spigot-*.jar
├─ MoBoxGame-Sidebar.jar
├─ MoBoxGame-Sidebar/
│  ├─ config.yml
│  └─ messages.yml
└─ MoBoxGame-Lib/
   └─ config.yml
```

Sidebar 只安装在大厅服和游戏服，不安装在 Login 服。

`MoBoxGame-Lib` 是必需依赖，缺少时 Sidebar 不会启用。

## 配置

首次启动会在 `plugins/MoBoxGame-Sidebar/` 生成：

- `config.yml`
- `messages.yml`

配置和消息文件都带完整中文注释。升级插件时只会在文件不存在时重新生成，不会覆盖已有文件。

### 主要配置

| 配置 | 说明 |
| --- | --- |
| `config-version` | 配置结构版本，当前为 1 |
| `sidebar.default-enabled` | 玩家进入时是否默认显示侧边栏 |
| `sidebar.update-interval-ticks` | 刷新周期，默认 20 tick，即 1 秒 |
| `sidebar.max-line-length` | 单行最多显示的可见字符数，范围 1-32 |
| `sidebar.max-title-length` | 标题最多显示的可见字符数，范围 1-32 |
| `sidebar.blank-line` | 空行占位内容，默认一个空格 |
| `sidebar.title` | 全局默认标题 |
| `sidebar.lines` | 全局默认内容，最多显示 15 行 |
| `overrides.worlds` | 按世界名称覆盖标题或内容 |
| `overrides.servers` | 按 Lib `server-id` 覆盖标题或内容 |
| `format` | 时间、日期、VIP 到期时间和点券数字格式 |
| `integrations` | 点券、等级、VIP 与 PlaceholderAPI 开关 |

### 世界与服务器覆盖

覆盖节点可以只写 `title`，也可以只写 `lines`；未写的字段沿用上一层配置。

优先顺序：

```text
服务器覆盖 > 世界覆盖 > 全局默认
```

示例：

```yaml
overrides:
  worlds:
    world_nether:
      title: "&c&l下界"
      lines:
        - "&7玩家: &f{player}"
        - "&7世界: &f{world}"
        - ""
        - "&7在线: &f{online}&7/&f{max_players}"
  servers:
    lobby-01:
      title: "&b&l大厅"
```

### 颜色、长度与空行

- 使用 `&` 颜色代码，例如 `&b`、`&l`、`&r`。
- `max-line-length` 按可见字符计数，颜色代码不计数。
- Spigot 1.8 的 Team 前缀和后缀各自最多 16 个字符，颜色代码较多时插件会自动缩短该行。
- 内容列表中的空字符串会替换为 `sidebar.blank-line`。
- 侧边栏最多显示 15 行。

### 可选插件缺失时

| 占位符 | 插件缺失时 |
| --- | --- |
| `{points}` | 显示 `integrations.points.missing-value`，默认 `&c不可用` |
| `{level}` | 显示 `integrations.level.missing-value`，默认 `0` |
| `{vip}` | 显示 `integrations.vip.missing-value`，默认 `&7普通玩家` |
| `{vip_expiry}` | 显示 `integrations.vip.expiry-missing-value`，默认 `-` |

插件已安装但读取失败时，会显示对应的 `unavailable-value`。

## 占位符

### 内置占位符

| 占位符 | 内容 |
| --- | --- |
| `{player}` | 玩家名 |
| `{display_name}` | 玩家显示名，可能包含称号前缀 |
| `{world}` | 当前世界名称 |
| `{server}` | MoBoxGame-Lib 的 `server-id` |
| `{online}` | 当前服务器在线人数 |
| `{max_players}` | 当前服务器最大人数 |
| `{ping}` | 玩家延迟，无法读取时使用 `placeholders.ping-unavailable` |
| `{time}` | 当前时间，格式由 `format.time` 控制 |
| `{date}` | 当前日期，格式由 `format.date` 控制 |
| `{points}` | 点券数量 |
| `{level}` | 玩家等级 |
| `{vip}` | 当前 VIP 名称 |
| `{vip_expiry}` | VIP 到期时间 |

### PlaceholderAPI

安装 PlaceholderAPI 后，可直接在标题和内容中使用 `%placeholder%` 变量。

未安装 PlaceholderAPI 时，变量会原样保留，Sidebar 仍可正常启动和显示。

### 点券读取顺序

`{points}` 依次尝试：

1. `MoBoxGame-Points` 公开 API。
2. PlaceholderAPI 的 `%moboxgame_points_formatted%`。
3. PlaceholderAPI 的 `%moboxgame_points%`。
4. 配置中的缺失值或不可用值。

API 返回的数值会按 `format.points` 格式化。

## 命令

| 命令 | 说明 |
| --- | --- |
| `/sidebar` | 查看可用命令 |
| `/sidebar help` | 查看可用命令 |
| `/sidebar toggle` | 开启或关闭自己的侧边栏 |
| `/sidebar reload` | 重载配置与消息 |
| `/sidebar status` | 查看刷新周期、显示人数和可选服务状态 |

## 权限

| 权限 | 默认 | 说明 |
| --- | --- | --- |
| `moboxgame.sidebar.use` | 所有玩家 | 允许切换自己的侧边栏 |
| `moboxgame.sidebar.admin` | OP | 允许使用全部管理命令 |
| `moboxgame.sidebar.admin.reload` | OP | 允许执行 `/sidebar reload` |
| `moboxgame.sidebar.admin.status` | OP | 允许执行 `/sidebar status` |

权限建议通过 LuckPerms 统一维护。

## 兼容性

- 服务端 API 基线：Spigot 1.8.8。
- 编译与运行基线：Java 8。
- 大厅服、1.8.8 游戏服可使用；Paper 1.8.8 与 Paper 26.3 已完成全新数据目录首次启动验证。
- 1.16.1 及其他更新版本后端可安装，升级前建议在对应服务端完成回归测试。
- 客户端版本由服务端和 ViaVersion、ViaBackwards 决定，Sidebar 不限制客户端版本。
- 可选安装 MoBoxGame-Points、MoBoxGame-Level、MoBoxGame-VIP、PlaceholderAPI。
- 不需要 MySQL，不使用 Redis。

## 常见问题

### 侧边栏内容被截短

Spigot 1.8 的 Team 前缀与后缀各自最多 16 个字符。颜色代码会占用这部分长度，因此颜色代码较多时可见字符会少于 32 个。减少单行颜色代码或缩短内容即可。

### 侧边栏没有显示

依次检查：

1. `MoBoxGame-Lib` 是否已安装并启用。
2. `plugins/MoBoxGame-Lib/config.yml` 中的 `server-id` 是否正确。
3. 玩家是否执行过 `/sidebar toggle` 关闭了侧边栏。
4. 控制台是否有配置读取或计分板冲突错误。

### `{points}` 一直显示不可用

确认 `MoBoxGame-Points` 已安装并启用，或安装 PlaceholderAPI 且已提供 `%moboxgame_points%` 变量。执行 `/sidebar status` 查看接入状态。

### `%placeholder%` 没有替换

确认 PlaceholderAPI 已安装并启用，对应变量已经注册。未安装时保留原样是正常行为。

### 修改配置后没有立即生效

执行：

```text
/sidebar reload
```

配置版本、刷新周期、覆盖规则和消息文件都可以通过该命令重载。修改 `messages.file` 后也建议执行一次重载确认文件正确生成。

### 与其他计分板插件冲突

Sidebar 会为显示侧边栏的玩家设置独立计分板。若同一玩家同时由其他计分板插件管理侧边栏，请只保留一个侧边栏插件，避免互相覆盖。