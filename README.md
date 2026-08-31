# SLATT Bingo

SLATT Bingo 是一个基于 Bukkit/Spigot 生态的《我的世界》服务端宾果（Bingo）游戏插件。玩家分组后共同完成一张 5×5 Bingo 卡牌，率先完成任意一条横线、竖线或对角线的队伍获胜；如果倒计时结束仍没有队伍完成 Bingo，则比赛按时间结束。

## 功能特性

- 5×5 Bingo 卡牌，共 25 个物品目标
- 所有队伍使用同一张卡牌，但各队独立记录收集进度
- 支持挖掘、拾取和合成等物品获取方式
- GUI 选择队伍、查看卡牌、管理队伍和编辑物品池
- 支持自定义队伍名称、队伍显示名称和队伍颜色
- 可配置比赛时长，默认 15 分钟
- 侧边栏计分板显示队伍进度和当前比赛阶段
- 通过 Chunky 自动预生成比赛区域
- 提供 PlaceholderAPI 兼容占位符扩展

## 环境要求

- Minecraft 1.20.4（构建依赖 `v12004`）
- Java 8 或更高版本
- Bukkit、Spigot 或 Paper 服务端
- [TabooLib 6.3](https://github.com/TabooLib/taboolib) 运行环境
- [TAB](https://www.spigotmc.org/resources/tab.57806/) 插件
- [Chunky](https://www.spigotmc.org/resources/chunky.81534/) 插件

插件通过 TabooLib 加载运行库。正式构建产物不需要手动安装 TabooLib 本体；TAB 和 Chunky 仍需安装在服务端中，Chunky 不可用时插件仍可启动，但不会执行区域预生成。

## 安装

1. 使用 Gradle 构建插件：

   ```bash
   ./gradlew build
   ```

2. 将 `build/libs/` 中生成的正式插件 JAR 放入服务端的 `plugins/` 目录。
3. 确认服务端已安装 TAB 和 Chunky。
4. 启动服务端，按需修改 `plugins/Bingo/config.yml` 和 `plugins/Bingo/items.yml`。
5. 重启服务端使配置和依赖生效。

## 游戏流程

1. 管理员在 `/bingo admin` 中确认队伍和物品池。
2. 玩家使用 `/bingo` 打开队伍选择界面并加入队伍。
3. 玩家使用 `/bingo list` 查看当前队伍的 Bingo 卡牌。
4. 管理员从管理面板开始比赛，插件会先进行 5 秒倒计时。
5. 玩家在游戏中收集卡牌所需物品；同一队伍的任意成员完成目标，都会为该队伍标记目标。
6. 完成任意一条横线、竖线或对角线的队伍立即获胜；若达到比赛时长，则比赛结束。

## 命令与权限

| 命令 | 说明 | 权限 |
| --- | --- | --- |
| `/bingo` | 打开队伍选择界面 | 无 |
| `/bingo list` | 查看 Bingo 卡牌 | 无 |
| `/bingo admin` | 打开管理面板 | `bingo.admin` |

管理面板提供以下操作：开始比赛、编辑物品池、管理队伍、预览卡牌，以及增加或减少比赛时长。物品池至少需要 25 种不同的有效物品，比赛才能开始。

## 配置

主要配置文件为 `plugins/Bingo/config.yml`：

```yaml
placeholder-identifier: 'bingo'
game-duration-seconds: 900

spawn:
  world: 'lobby'
  x: 0.5
  y: 64
  z: 0.5
  yaw: 0
  pitch: 0

teams:
  Red:
    display: '&c红队'
    color: RED
  Blue:
    display: '&9蓝队'
    color: BLUE

items:
  - 'IRON_PICKAXE'
  - 'STONE'
  - 'DIAMOND'
```

- `game-duration-seconds`：比赛时长，最短为 60 秒，默认值为 900 秒。
- `teams`：预设队伍。队伍可在管理面板中创建，队伍名称只允许 1 至 16 位字母、数字、下划线或短横线。
- `items`：Bingo 物品池。插件会从物品池中生成 25 个目标，建议配置多于 25 种物品以增加随机性。
- `assignments`：玩家 UUID 到队伍 ID 的分配结果，由插件自动维护。
- `spawn`：预留的出生点配置。
- `sneak-swap-action` 与 `main-command`：预留的外部菜单动作配置，具体行为取决于服务端安装的菜单插件。

物品也可以直接通过 `/bingo admin` 的“编辑物品池”界面调整。关闭编辑界面后，插件会自动保存物品池。

## 占位符

占位符标识符由 `placeholder-identifier` 决定，默认前缀为 `bingo`：

| 占位符 | 返回值 |
| --- | --- |
| `%bingo_team%` | 玩家当前队伍的显示名称 |
| `%bingo_phase%` | 当前比赛阶段名称 |

## 开发构建

构建正式发行版本：

```bash
./gradlew build
```

构建用于开发的 TabooLib API 版本：

```bash
./gradlew taboolibBuildApi -PDeleteCode
```

`-PDeleteCode` 会移除逻辑代码以减小产物体积，该产物用于开发环境，不可直接作为正常运行的插件使用。

## 项目结构

```text
src/main/kotlin/gg/jinkra/bingo/
├── Bingo.kt                         # 插件入口与事件注册
└── module/
    ├── Card.kt                      # Bingo 卡牌生成
    ├── TeamManager.kt               # 队伍与完成进度
    ├── command/                     # 命令注册
    ├── conf/                        # 配置访问
    ├── game/                        # 比赛阶段与生命周期
    ├── gui/                         # 管理、队伍和卡牌界面
    ├── listener/                    # 游戏进度监听
    └── scoreboard/                  # 计分板
```

## 许可证

本项目使用仓库中的 `LICENSE` 文件所声明的许可证。

## 构建发行版本

发行版本用于正常使用, 不含 TabooLib 本体。

```
./gradlew build
```

## 构建开发版本

开发版本包含 TabooLib 本体, 用于开发者使用, 但不可运行。

```
./gradlew taboolibBuildApi -PDeleteCode
```

> 参数 -PDeleteCode 表示移除所有逻辑代码以减少体积。


开发者：Jinkra
卡片资源：Happy
