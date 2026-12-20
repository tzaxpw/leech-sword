# 移植说明：Fabric 1.20.1 → 1.20.4

玩法数值、物品 ID、四个网络频道、属性 UUID 和存档键均未改变。

## 改动

文件 | 内容
---|---
gradle.properties | Minecraft 1.20.4、Yarn 1.20.4+build.3、Fabric API 0.97.3+1.20.4；版本号为 1.0.0+v26.mc1.20.4，避免与 1.20.1 的 JAR 重名
build.gradle、fabric.mod.json | 新增 fabric-object-builder-api-v1（>=12.1.0）；Minecraft 依赖由 ~1.20.1 收紧为 1.20.4
LeechStorageState | 改用 PersistentState.Type；读取旧仓库时对物品运行原版数据修复；在 leech_storage 内写入 DataVersion
LeechReach | 仅注释

**fabric-object-builder-api-v1 不可移除。** 本模组给 PersistentState.Type 传入 null DataFixTypes，由该模块处理。缺少它时，原版读取会出错并从空数据开始，之后保存会覆盖仓库和复活冷却。

**仓库物品修复。** 1.20.3 把 minecraft:grass 改名为 minecraft:short_grass。原版不认识 leech_storage 的结构，不会修复其中的物品，所以由本模组调用原版 ITEM_STACK 修复器。没有 DataVersion 的旧文件按 1.20.1（3465）处理。

## 已核对

- 用 Yarn 与 Intermediary 映射对比 1.20.1 和 1.20.4：本模组用到的类与成员，除 PersistentStateManager.getOrCreate 外，签名没有影响调用的变化。
- LeechStorageState 按 1.20.4 签名的桩类编译通过。
- 距离注入用到的 6.0、9.0、64.0 常量及 MAX_BREAK_SQUARED_DISTANCE，与 Reach Entity Attributes 2.5.0（1.20.4）的注入点一致。可选联动请用 REA 2.5.0。

## 未验证

没有用真实的 1.20.4 完整编译，也没有启动过游戏。请先用存档副本检查：

1. `gradlew clean build` 成功，客户端和专用服务端均能启动。
2. 旧存档：仓库 54 格内容（含矮草丛、装有物品的潜影盒）和剩余冷却都还在；保存重进后仍在。
3. 生存模式近战 4 格、方块 5.5 格。这几处注入设为 require = 0，失效时不会报错。
4. 格挡时移动和冲刺、空中跳跃、两刻破蜘蛛网。
5. 复活、5 秒无敌、虚空和 /kill。
6. 格挡模型、G 键仓库、N 键召唤。
