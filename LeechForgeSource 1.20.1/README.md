# Leech Sword V27 · Forge 1.20.1

主手或副手持剑都能按住跳跃键连续空跳。双持只触发一次。第一人称左手横挡与右手互为镜像，左右惯用手均适用。主手属性、仓库按键和第三人称格挡沿用 V26。详见 [V27 实测记录](verification/V27/README.md)。

使用 Hold My Items 1.0.6 时，如已安装 Leech HMI Compat 1.1.0，请升级至 1.1.1。旧补丁只识别 V26。

运行版本：Minecraft 1.20.1、Forge 47.4.10、Java 17。物品 ID：`leech:leech`。不需要 Fabric API、额外距离模组或其他前置模组。

## 安装

把 Forge 成品 JAR 放入实例的 `mods` 目录。多人游戏中服务端与所有客户端均使用同一版 Forge JAR。不要把项目 ZIP、Fabric 版或 sources JAR 放进 mods。

DeceasedCraft 5.11.23 默认把 N 分给枪械检查和夜视等操作，把 G 分给射击模式切换。可在「选项 → 控制 → 按键绑定」搜索 Leech Sword 改键。

## V27 机制

| 操作 | 效果 |
| --- | --- |
| N | 没有剑时召唤一把；背包满则掉落 |
| 携带 | 背包或副手拥有至少一把时，生命上限为 max(原最大生命值 × 2, 40)，仍受属性上限约束。装备、药水等属性加成参与，吸收心不参与。多把不叠加，切换不回血 |
| 主手 | 攻击伤害 +10、攻击速度 +99、移动速度 +0.06、击退抗性 +1，近战和方块交互距离各 +1 |
| 命中 | 缓慢 II 持续 6 秒；额外真伤取 6、攻击者最大生命值 × 15%、目标最大生命值 ÷ 40 三者的最大值 |
| 右键 | 恢复最终生命上限的 2.5%（最低 1 HP），清除摔落距离，移除缓慢、反胃、黑暗、失明、缓降、挖掘疲劳、霉运、虚弱和飘浮 |
| 持续右键 | 全方向减伤 65%，保持举剑姿势，使用时不主动减速 |
| 致命伤害 | 物品栏有剑且冷却结束时，回满生命、不消耗剑，保护 100 tick。复活冷却按玩家共享，3600 在线 tick，离线暂停。20 TPS 时对应 5 秒和 180 秒 |
| 主手或副手持剑、空中按住跳跃 | 连续空跳，保留水平速度，不占用物品冷却 |
| G | 主手持剑时打开本人 54 格仓库 |
| 采掘 | 非空气方块基础采掘速度 8，蜘蛛网每次进度 50%，不取消蛛网碰撞 |

## 构建

使用 JDK 17，在包含 gradlew.bat 的目录执行 `.\gradlew.bat clean build`（Windows PowerShell），或 `./gradlew clean build`（Linux/macOS）。首次构建需联网下载 Gradle、Forge 与游戏依赖。成品位于 `build/libs/`。

- `src/main/java/com/yuheng/leech/core/LeechRules.java`：沿用 V26 的纯 Java 数值与计算。
- `LeechMod`、`client`、`net`：Forge 注册、按键与模型、双向网络。请求在服务端主线程校验。
- `item`、`handler`、`storage`：物品、战斗、复活和存档。距离改用 Forge 的 ENTITY_REACH / BLOCK_REACH 加法修改器，替换 Fabric 距离注入。
- `mixin`：生命保底与读档、伤害处理、复活保护、蜘蛛网及客户端移动。只对客户端加载移动相关注入。
- `src/main/resources`：Forge 元数据、Mixin 配置、V26 原贴图、V27 格挡模型、语言、真伤类型与标签。

保留 `leech_storage`、`Players`、`Items`、`Slot`、`ReviveCooldowns` 和生命修改器 UUID。未测试整个 Fabric 存档的跨加载器迁移。
