<p align="center">
  <img src="images/banner.png" alt="JinkraBingo：Minecraft 团队宾果插件，五种模式、裁判面板、直播控制台">
</p>

<p align="center">
  <a href="https://github.com/Jinkra/JinkraBingo/releases/latest"><img src="https://img.shields.io/github/v/release/Jinkra/JinkraBingo?label=%E7%89%88%E6%9C%AC&color=ffd54a&labelColor=141413" alt="最新版本"></a>
  <a href="https://github.com/Jinkra/JinkraBingo/releases"><img src="https://img.shields.io/github/downloads/Jinkra/JinkraBingo/total?label=%E4%B8%8B%E8%BD%BD&color=5ee68a&labelColor=141413" alt="下载次数"></a>
  <img src="https://img.shields.io/badge/Paper-1.21.4-9cc0ff?labelColor=141413" alt="Paper 1.21.4">
  <img src="https://img.shields.io/badge/Java-21%2B-ff6b4a?labelColor=141413" alt="Java 21 以上">
  <a href="LICENSE"><img src="https://img.shields.io/badge/%E8%AE%B8%E5%8F%AF%E8%AF%81-GPL--3.0-aaa598?labelColor=141413" alt="GPL-3.0 许可证"></a>
</p>

<p align="center">
  <a href="#安装"><b>安装</b></a> ·
  <a href="#五种模式">五种模式</a> ·
  <a href="#一局怎么打">一局怎么打</a> ·
  <a href="#裁判和直播">裁判和直播</a> ·
  <a href="#指令和权限">指令和权限</a> ·
  <a href="#配置">配置</a> ·
  <a href="#常见问题">常见问题</a> ·
  <a href="#编译">编译</a>
</p>

JinkraBingo 是给比赛和直播用的 Minecraft 宾果插件。最多四队，每队拿到一张画着物品的卡片，去世界里把这些物品找齐，抢分、连线或抢格子。

它由 [BingoReloaded](https://github.com/Steaf23/BingoReloaded)（作者 Steaf23）改来，重做了计分、界面和赛事管理，玩家看到的文字都是中文。

| | |
| --- | --- |
| **五种模式** | 比分、连线、封锁、完全、轮换，卡片 3x3 或 5x5 |
| **会变的规则书** | 选好队就发一本，带目录，内容跟着这一局的模式和设置走 |
| **看得懂的卡片** | 拿在手里就能看到连成的线、差一格的线、丢了的物品和各队进度 |
| **裁判面板** | 不用记指令：改设置、暂停、调时间、改分、查背包、让来晚的人加入 |
| **直播控制台** | 直播成员不参赛，能看实时排行、追踪物品、跟拍选手 |
| **掉线不亏** | 回来接着打，队伍、物品和卡片都在 |
| **自动换图** | 每局结束换一张新地图 |

## 五种模式

| 模式 | 怎么赢 | 完成后物品丢了 |
| --- | --- | --- |
| **比分** `regular` | 先到目标分，默认 20 分 | 扣 1 分，找回来再加 |
| **连线** `line` | 先连成指定条数的线，横、竖、斜都算 | 没关系 |
| **封锁** `lockout` | 所有队抢同一张卡，任务只归最先完成的队，抢得最多的赢 | 没关系 |
| **完全** `complete` | 先完成指定项数，不看连线 | 没关系 |
| **轮换** `hotswap` | 所有队抢同一张卡，完成的格子会换成新任务 | 没关系 |

都可以限时。时间到了还是平手，比分模式算没有胜者；连线模式先比谁的下一条线更接近连成；其余情况进入加赛，先拿到指定物品的队伍获胜。

**比分模式怎么算分**

- 拿到任务物品加 1 分。全队都没人带着它了，扣 1 分。
- 连成一条线，第一个连成的队加 5 分，第二个加 4 分，第三个加 3 分，之后加 1 分。连线加的分不会收回。
- 每秒检查一次，背包、鼠标上拿着的、合成格里的都算。

## 一局怎么打

**1. 选队。** 右键旗帜或输入 `/bingo`，从红、蓝、黄、绿里选一队。没选的人开局时自动分配。选好后会收到规则书。

<img src="images/rulebook.png" alt="规则书：封面带目录，后面是怎么赢、怎么得分、时间、死亡和掉线、开局配置、看懂任务卡、常用指令">

**2. 开局。** 至少两队有人才能开。各队传送到不同的出生点，每人发一套开局工具和一张任务卡。任务卡在副手，和规则书一样不能丢弃，也不能放进容器。

**3. 找物品。** 卡片会按模式标出你该注意的格子：

<img src="images/cards.png" alt="手持卡片在各个模式下的样子：白框是连成的线，金框是差一格的线，红框是丢失的物品，底色是抢到的队伍">

| 标记 | 意思 |
| --- | --- |
| 打勾 | 自己队完成了 |
| 白框 | 已经连成的线 |
| 金框 | 完成这一格就能连成线 |
| 红框 | 物品丢了，被扣了分 |
| 队伍底色 | 封锁、轮换模式里那队抢走了 |
| 灰叉 | 任务作废，或者等着换新 |
| 顶上横条 | 轮换模式里这个任务的倒计时 |

**4. 看计分板。** 右侧显示各队名次、成员、进度和自己的任务数。主世界白天文字会自动变亮，天黑后换回来。

<img src="images/scoreboard.png" alt="计分板：准备阶段和对局中，白天和黑夜两种配色">

**死亡、掉线和退出**

- 死亡随机掉背包里的 1～2 格，掉在原地，能捡回来，其余物品保留。任务卡和规则书不会掉。
- 掉线后可以回来接着打。比分模式下，60 秒内带着的物品仍然算在队伍里。
- 对手全部离开后倒数 60 秒，有人回来就停，没人回来则留下的队伍获胜。
- `/bingo leave` 退出这一局，变成旁观，身上的东西留在原地给队友捡。
- 开局工具不能用来完成任务。同队玩家互相打不出伤害。

## 裁判和直播

<img src="images/referee.png" alt="裁判面板、裁判成员名单、中途加入菜单">

**裁判面板** `/bingo admin`

- 改这一局的模式、目标、时间、套件、效果和卡片，也能存成预设。
- 开局、暂停、继续、加减时间、结束。
- 比分模式直接加减分，其他模式直接改某一格算谁完成。
- 看每名选手的血量、位置和背包，给他补发卡片，或把他移出对局。
- 让开局后才来的人加入某一队。

**直播控制台** `/bingo console`

- 实时排行，以及每个任务物品现在在谁身上。
- 看各队的卡片和成员，传送过去或切到第一人称。
- 直播成员只旁观，不占队伍名额。

**谁能用**

| | 裁判面板 | 直播控制台 | 改裁判名单 |
| --- | :---: | :---: | :---: |
| OP | ✔ | ✔ | ✔ |
| 裁判成员 | ✔ | ✔ | |
| 直播成员 | | ✔ | |

两份名单都在裁判面板下方管理，不用给他们 OP。

## 安装

**你需要**：Paper 1.21.4，Java 21 以上，[packetevents](https://github.com/retrooper/packetevents) 2.7.0。[PlaceholderAPI](https://github.com/PlaceholderAPI/PlaceholderAPI) 可选。

1. 从 [发行版](https://github.com/Jinkra/JinkraBingo/releases/latest) 下载 jar，和 packetevents 一起放进 `plugins`。
2. 启动一次，再关掉服务器。
3. 打开 `plugins/BingoReloaded/config.yml`，把下面这几项改掉，文件里没有的加上：

   ```yaml
   configuration: MULTIPLE        # 比赛世界由插件管理，每局才能换新地图
   clearDefaultWorlds: false
   playerTeleportStrategy: TEAM   # 同队的人传送到一起
   teleportMaxDistance: 5000      # 开局传送的范围，默认一百万格太远
   removeTaskItems: false         # 比分模式必须关，否则完成时物品被收走，马上又扣分
   ```

4. 启动后由 OP 先进服，搭好等待区。玩家会被送到主世界的 -35, 142, -50，那里多半是半空，用这条指令铺一块玻璃：

   ```
   /fill -45 141 -60 -25 141 -40 glass
   ```

5. 让至少两队有人，OP 输入 `/bingo admin` 开局。

插件在服务器里的名字仍然是 `BingoReloaded`，配置和数据都在 `plugins/BingoReloaded`，不能和原版同时装。

第一次启动会建好预设 `SLATT_26ZNQ` 并设为默认：比分模式、5x5、硬核套件、无效果、每队 4 人、限时 40 分钟、先到 20 分。

## 指令和权限

**玩家**

| 指令 | 作用 |
| --- | --- |
| `/bingo` | 准备阶段选队，对局中看任务卡 |
| `/bingo rules` | 翻开规则书 |
| `/bingo getcard` | 补发任务卡 |
| `/bingo back` | 回到死亡地点，复活后 60 秒内有效 |
| `/bingo leave` | 退出这一局 |
| `/bingo about` | 插件信息和这一局的设置 |
| `/btc` | 开关队伍聊天 |

**裁判**

| 指令 | 作用 |
| --- | --- |
| `/bingo admin` | 裁判面板 |
| `/bingo console` | 直播控制台，直播成员也能用 |
| `/bingo start`、`/bingo end` | 开局、结束 |
| `/bingo deathmatch` | 直接加赛 |

**控制台和自动化**

`/autobingo <世界名> <操作>` 能用指令完成同样的设置，适合命令方块和脚本。默认世界名是 `bingo_world`：

```
autobingo bingo_world gamemode line 5
autobingo bingo_world linegoal 2
autobingo bingo_world winscore 30
autobingo bingo_world duration 60
autobingo bingo_world start
```

| 权限 | 默认 | 作用 |
| --- | --- | --- |
| `bingo.player` | 所有人 | 参加游戏 |
| `bingo.admin` | OP | `/autobingo`、卡片和预设编辑等管理功能 |

裁判面板只认 OP 和裁判名单，不看 `bingo.admin`。

## 配置

`config.yml` 里每一项都有说明。下面几项是这个版本新增的，自带文件里没有写，要改就自己加：

| 配置 | 默认 | 作用 |
| --- | --- | --- |
| `slattWinScore` | `20` | 比分模式的初始目标分，预设里存过的以预设为准 |
| `slattResetWorldEachGame` | `true` | 每局结束换新地图，需要 `configuration: MULTIPLE` |
| `slattAutoStart` | `false` | 人数够了自动开局 |
| `slattLobbyWorld` | `world` | 等待区所在的世界，要和玩家进服的世界一致 |
| `slattPreventFriendlyFire` | `true` | 同队不能互相伤害 |

其他文件：

| 文件 | 内容 |
| --- | --- |
| `scoreboards.yml` | 计分板的每一行，文件开头有写法说明 |
| `slatt_items.yml` | 任务物品列表，自带 521 种 |
| `referees.yml`、`broadcasters.yml` | 裁判和直播名单，用面板改就行 |
| `placeholders.yml` | 占位符的显示格式 |

装了 PlaceholderAPI 后可以用 `%bingoreloaded_team_name%`、`%bingoreloaded_game_status%`、`%bingoreloaded_current_time%`、`%bingoreloaded_setting_gamemode%` 等占位符。

## 常见问题

<details>
<summary><b>能不能换等待区的位置</b></summary>

世界可以用 `slattLobbyWorld` 换，坐标（-35, 142, -50）写死在 `SlattLobby.java` 里，要改源码重新编译。换世界时，玩家进服也要落在那个世界，否则进不了 Bingo。
</details>

<details>
<summary><b>比分模式里刚完成就扣分</b></summary>

`removeTaskItems` 还是 `true`，物品一完成就被收走，插件会当成丢了。改成 `false` 再重启。
</details>

<details>
<summary><b>打完一局地图没有换</b></summary>

检查 `configuration` 是不是 `MULTIPLE`。`SINGULAR` 模式用的是服务器主世界，没法删掉重建。
</details>

<details>
<summary><b>开局时服务器卡住</b></summary>

新地图要现场生成。`teleportMaxDistance` 不要设得太大；如果设得很小，而附近又全是海，插件会一直重选落点，同样会卡。
</details>

<details>
<summary><b>离线模式下玩家头像不对</b></summary>

菜单头像优先用玩家身上的皮肤。没有的话按名字向 Mojang 查，查不到就显示默认头像。
</details>

<details>
<summary><b>从旧版升级后，自己改的计分板不见了</b></summary>

插件换了新样式，原文件改名成 `scoreboards.old.yml`，照着新文件里的说明改回去就行。
</details>

<details>
<summary><b>日志里有 World unloaded</b></summary>

开局不到 30 秒就结束时会出现，没有影响。
</details>

## 编译

在 Windows 上运行，需要 JDK 21 以上：

```powershell
.\build.ps1 -Server D:\你的服务端 -Jdk "C:\Program Files\Eclipse Adoptium\jdk-21"
```

`-Server` 指向一个启动过一次的 Paper 1.21.4 服务端，它的 `plugins` 里要有 packetevents 和 PlaceholderAPI。成品在 `dist`。

- 新增的代码主要在 `io.github.steaf23.bingoreloaded.slatt` 包里。
- 源码基于 BingoReloaded 2025-01-18 的提交 [`d21068f`](https://github.com/Steaf23/BingoReloaded/commit/d21068fe748dcb22a78cadbcc13b86c941e077ff)，2026 年 12 月从编译好的 jar 反编译还原，所以早期代码没有注释。
- 没有带官方后来加的数据包，地形是原版的。
- `libs/bundled.jar` 是打包进插件的第三方库，许可证在 jar 里。

## 许可证

[GPL-3.0](LICENSE)，和 BingoReloaded 相同
原插件版权归 Steaf23 及其贡献者所有
本二次开发版本由 Jinkra 开发
卡片资源来自 Happy和Jinkra

页面里的图是按插件的真实数据画的预览，字体和游戏里略有不同。
