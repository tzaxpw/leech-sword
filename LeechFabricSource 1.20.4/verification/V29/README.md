# Leech Sword V29 · Fabric-1.20.4

- 成品 Leech-Sword-V29-Fabric-1.20.4.jar
- SHA-256 `C59C04FCCD046AC9B8939C7BBBF9A1892C4338594E98001637C5EA629785E31F`
- 构建方式　Gradle Wrapper 与 Loom 离线 build，目标 Java 17。
- 隔离客户端与内置服务端　Java 17、Fabric Loader 0.16.10、Fabric API 0.97.3+1.20.4

## 验证方法

`Check.java` 是单独测试模组源码，未打入正式 JAR。仅在空白临时实例使用。启动参数为 `-Dleech.isolatedV29=true`，将储物键绑定为 C，游戏目录放一份非空 V28 仓库副本 `legacy.dat` 并加载对应物品模组。测试会新建超平坦世界、重置测试角色的物品栏并自动退出。真实存档与个人配置不在仓库中。

1. 分别核对旧仓库每个占用槽位、物品、数量和标签，第 2–4 页应为空。另用 216 组带编号的满堆测试 NBT 往返，核对玩家隔离和复活冷却。
2. 用客户端键位事件进入标准界面，检查 54 + 36 个菜单槽。对满页执行快速转移，发送跳页与越界请求。连续点击下一页 8 次，随后重发过期菜单编号。光标持有物品时同时验证按钮与直接请求均无法翻页。
3. 鼠标拖拽把 24 颗有标签的钻石均分到两格。用原版 Shift-click 的 QUICK_MOVE 操作移出再移入。检查第 128 和 215 号槽，点击上一页返回首页。关闭菜单，逐格核对服务端、写盘后重新读入的 216 格，进入下界再打开第 2 页检查数量。

未测试独立多人服务器、掉线重连、完整整合包或第三方一键整理的所有路径。

```text
V29 PASS all 216 NBT slots + cooldown + UUID
V29 PASS legacy stacks
V29 PASS full page + invalid navigation
V29 PASS rapid / stale / cursor / drag
V29 PASS quick move both ways
V29 PASS disk save + reload all 216
V29 PASS cross dimension
V29 COMPLETE
```
