# ShulkerBoxDrop 使用说明

## 功能

玩家累计破坏潜影盒达到配置阈值后，系统会额外掉落一个与本次被破坏潜影盒内容一致的复制品，并清零该玩家计数。

- 计数按玩家 UUID 累计；破坏其他方块不会清零。
- 计数会保存到 `plugins/ShulkerBoxDrop/counts.yml`，退出、切换世界、服务器重启后仍保留。
- 被其他插件取消的破坏事件不会计数，也不会触发复制。
- 创造模式玩家不计数、不复制。
- 复制品包含内部物品，并复制潜影盒方块的自定义名称、锁定等容器元数据。
- 支持所有 16 种染色潜影盒及未染色版本。
- 支持 Minecraft 1.20.x 的 Spigot/Paper 服务端；不再声明支持 Folia。

## 安装

1. 下载最新版本的 `.jar` 文件。
2. 将 JAR 放入服务器 `plugins/` 目录。
3. 启动服务器，首次运行会自动生成配置文件。
4. 如需修改配置，编辑 `plugins/ShulkerBoxDrop/config.yml` 后执行 `/shulkerboxdrop reload` 或重启服务器。

## 配置

`plugins/ShulkerBoxDrop/config.yml`：

- `enabled`：插件总开关，默认 `true`。通过 `/shulkerboxdrop plugin on|off` 修改后会持久化，服务器重启后保持最后一次状态。
- `shulkerbox-break-threshold`：累计挖掘阈值，必须大于 0，默认 `10`。
- `whitelist-mode`：白名单模式开关，默认 `false`。
- `allowed-items`：白名单物品 ID 列表，默认空。支持 `minecraft:oak_planks` 或 `oak_planks`，保存时会规范化为完整 ID；非法物品会被拒绝。
- `disabled-players`：禁用复制权限的玩家 UUID 列表，默认空。

玩家累计计数保存在 `plugins/ShulkerBoxDrop/counts.yml`，与配置文件分开。

## 命令与权限

命令只有 `/shulkerboxdrop`，不提供 `/sbd` 别名。所有权限节点默认 `op`，控制台默认拥有全部权限；可在权限插件中按节点分别授予。

| 命令 | 说明 | 权限节点 |
|---|---|---|
| `/shulkerboxdrop` | 显示当前玩家有权限使用的命令帮助 | 无 |
| `/shulkerboxdrop plugin on` | 开启插件复制逻辑 | `shulkerboxdrop.plugin.on` |
| `/shulkerboxdrop plugin off` | 关闭插件复制逻辑 | `shulkerboxdrop.plugin.off` |
| `/shulkerboxdrop plugin reload` | 重载配置文件 | `shulkerboxdrop.plugin.reload` |
| `/shulkerboxdrop reload` | 重载配置文件 | `shulkerboxdrop.reload` |
| `/shulkerboxdrop status` | 查看插件状态 | `shulkerboxdrop.status` |
| `/shulkerboxdrop player disable <玩家名\|UUID>` | 禁用玩家的复制权限 | `shulkerboxdrop.player.disable` |
| `/shulkerboxdrop player enable <玩家名\|UUID>` | 恢复玩家的复制权限 | `shulkerboxdrop.player.enable` |
| `/shulkerboxdrop item add <物品id>` | 添加白名单物品 | `shulkerboxdrop.item.add` |
| `/shulkerboxdrop item remove <物品id>` | 移除白名单物品 | `shulkerboxdrop.item.remove` |
| `/shulkerboxdrop whitelist on` | 开启白名单模式 | `shulkerboxdrop.whitelist.on` |
| `/shulkerboxdrop whitelist off` | 关闭白名单模式 | `shulkerboxdrop.whitelist.off` |
| `/shulkerboxdrop threshold` | 查看挖掘阈值 | `shulkerboxdrop.threshold.view` |
| `/shulkerboxdrop threshold <数字>` | 设置挖掘阈值 | `shulkerboxdrop.threshold.set` |

补充说明：

- `player` 子命令支持 UUID、在线玩家名和服务器离线缓存中的玩家名。
- 白名单模式下，潜影盒内所有非空物品都必须在 `allowed-items` 中；达到阈值但校验失败时，本次不会复制，并会将计数清零。
- 阈值设置为 0 或负数会被拒绝；配置文件中若出现无效阈值，插件按默认值 `10` 处理。
- 被其他插件取消的方块破坏事件，以及创造模式玩家的破坏，都不会增加计数。

## 许可证

本项目基于 **MIT License** 开源，允许自由使用、修改和分发。详见仓库中的 [LICENSE](LICENSE) 文件。
