# JinkraBingo

SLATT 团队的 Minecraft 宾果（Bingo）插件，基于 [BingoReloaded](https://github.com/Steaf23/BingoReloaded)（作者 Steaf23）3.1.0 开发版修改，适用于 Paper 1.21.4。

插件在服务器里的名字仍是 `BingoReloaded`，配置在 `plugins/BingoReloaded`。

> 这个仓库以前是另一份从头写的 1.20.4 插件，旧代码在提交历史和 `bata` 发行版里。

## 和原版的区别

- **积分制**（普通模式）：完成物品目标加 1 分，物品不在队伍身上了就扣 1 分；连成一线按先后加 5、4、3、1 分。先到目标分的队伍获胜，默认 20 分。
- **固定四队**：红、蓝、黄、绿，没选队的玩家开局时自动分配。
- **卡组**：自带 521 种物品的列表 `slatt_items` 和卡片 `slatt_card`。
- **直播成员**：不参赛，只旁观；控制台菜单里有实时排行、物品追踪、队伍信息和快捷传送。
- 每局结束自动换新地图，新增的提示和菜单都是中文。

新增的配置，自带的 `config.yml` 里没有写，不写就用默认值；要改就自己加进 `plugins/BingoReloaded/config.yml`：

| 配置 | 默认 | 作用 |
| --- | --- | --- |
| `slattWinScore` | `20` | 获胜需要的分数 |
| `slattResetWorldEachGame` | `true` | 每局结束自动换新地图，需要 `configuration: MULTIPLE` |
| `slattAutoJoinSession` | `true` | 玩家进服后自动进入 Bingo |
| `slattAutoStart` | `false` | 人数够了自动开局 |
| `slattLobbyWorld` | `world` | 等待区所在的世界 |
| `slattPreventFriendlyFire` | `true` | 禁止队友互相伤害 |

## 安装

1. Paper 1.21.4，Java 21 以上。
2. 装好 [packetevents](https://github.com/retrooper/packetevents) 2.7.0；想用占位符再装 [PlaceholderAPI](https://github.com/PlaceholderAPI/PlaceholderAPI)。
3. 把编译好的 jar 放进 `plugins`，重启。

`/bingo` 打开菜单，`/bingo console` 打开直播控制台，`/autobingo` 用命令开局。管理权限是 `bingo.admin`，默认 OP 有。

## 编译

在 Windows 上运行，JDK 21 以上：

```powershell
.\build.ps1 -Server D:\你的服务端 -Jdk "C:\Program Files\Eclipse Adoptium\jdk-21"
```

`-Server` 指向一个启动过一次的 Paper 1.21.4 服务端，`plugins` 里要有 packetevents 和 PlaceholderAPI。成品在 `dist`。

`libs/bundled.jar` 是打包进插件的 Apache Commons 等第三方库，许可证在 jar 里。

## 源码说明

- 2026 年 12 月从 2026-07-28 编译的 jar 反编译还原，原来的注释没有保留。逻辑和那个 jar 逐个方法比对过。
- 基于官方 2025-01-18 的提交 [`d21068f`](https://github.com/Steaf23/BingoReloaded/commit/d21068fe748dcb22a78cadbcc13b86c941e077ff)，比 3.1.0 正式版早。新增的代码主要在 `io.github.steaf23.bingoreloaded.slatt` 包里。

已知问题：

- 启动时会报 `bingoreloaded datapack is not loaded!`，这个版本没有带数据包，不影响开局。
- 对局结束后回等待区的坐标（-35, 142, -50）写死在 `PostGamePhase.java`，换地图要改代码。
- 同一个卡片种子，重启后出的卡不同。
- 开局不到 30 秒就结束时，日志会报 `World unloaded`，无害。

## 许可证

[GPL-3.0](LICENSE)，和 BingoReloaded 相同。原插件版权归 Steaf23 及其贡献者所有，SLATT 版由 Jinkra 修改，卡片资源来自 Happy。
