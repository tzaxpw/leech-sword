# Forge 1.20.1 验证记录

- 环境：Minecraft 1.20.1、Forge 47.4.10、Java 17、Gradle 8.8。构建通过，运行测试使用同一份重映射后的游戏 JAR。
- 方法：使用独立验证模组驱动真正的 Forge 客户端进入临时单人超平坦世界。按键和移动由本地玩家执行；伤害、存档等边界条件由内置服务端的 Forge FakePlayer 与僵尸执行。测试工具源码位于 verification/Verify.java，不在模组主源码集和成品 JAR 内。验证工具只能在独立测试实例使用，它会创建临时世界并在完成后退出游戏。
- 标识：物品 leech:leech；存档 data/leech_storage.dat；Players 与 ReviveCooldowns 字段。运行前对照 V26 Fabric 项目，LeechRules.java、11 个资源及数据文件内容一致。

## 核验要点

- 原最大生命值 15 → 40，30 → 60，生命提升 II 叠加后为 76；两把剑不重复计算；吸收心不参与。保存 52/60 HP 并重新读取，仍为 52/60。反复切换 20 次不额外回血。
- 默认主手近战与方块属性变为 4、5.5。再加 0.75 外部近战属性后为 4.75。测试测量的是属性，未穷举各模组替换射线检测的行为。
- 右键在 60 HP 上限下恢复 1.5 HP，清除 9 种效果和摔落距离；不触发原版盾牌。10 点测试伤害实扣 3.5 HP。蜘蛛网进度 0.5，石头采掘速度 8。
- 核对真伤三种分支；400 HP 的测试僵尸额外损失 10 HP，缓慢 II 持续 120 tick。使用 kill() 触发复活后回满 60 HP；保护期内的再次 kill() 和虚空伤害未扣血。
- 实际模拟 N 召唤、G 打开六行箱子、本地生命值同步和连续上升超过 3 格；持剑使用中前进输入未被压低。
- 保护到第 100 tick 结束。未加入在线列表的测试角色在此期间仍有 3600 tick 冷却，执行一次在线递减后为 3599 tick。另行检查存档序列化往返、玩家隔离和仓库第 54 格。

## 测试边界

没有安装完整的 DeceasedCraft、没有运行独立多人服务器或真人联机，没有验证特定模组的感染致死逻辑、真实断线重连、跨加载器迁档或与其他移动/战斗模组的全部组合。未对模型姿势、字幕外观和声音进行人工验收。

## 本次运行的自动测试输出

```text
V26-PROBE PASS client startup
V26-PROBE PASS V26 heal and all three true-damage branches
V26-PROBE PASS floor, double, effects, save/load, no switch healing
V26-PROBE PASS reach stacking and combat/movement modifiers
V26-PROBE PASS right click, 9 cleanses, cobweb, mining, no shield
V26-PROBE PASS true damage, i-frames, slowness II and air jump
V26-PROBE PASS 65% block, lethal revival, kill and void protection
V26-PROBE PASS N summon and health sync
V26-PROBE PASS G 54 slots
V26-PROBE PASS actual client reach
V26-PROBE PASS client continuous ascent and no blocking slowdown
V26-PROBE PASS 100 tick immunity; shared cooldown, offline pause and storage NBT
V26-PROBE PASS FINISHED
```

成品 JAR SHA-256：`eba52cd955a822dd028e5c79411b0685e83b0ae7bed2eed629a7ab778d6f64c1`
