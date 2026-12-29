# Leech Sword V28 · Forge-1.20.1

- 成品 Leech-Sword-V28-Forge-1.20.1.jar
- SHA-256 `0494CA1709D7F1CA549CEFB5C7A3F82E7BF76478AAC7D931CA3B9CA617A3CE1E`
- 测试环境 Java 17、Forge 47.4.10、Hold My Items 1.0.6、Leech HMI Compat 1.1.2
- 使用 Java 17 目标离线编译全部源码，按 Forge 47.4.10 映射用 ForgeAutoRenamingTool 重映射。Mixin 未改，沿用 V27 refmap。HMI 日志确认已排除 Leech 专属第一人称渲染。另以旧键位 N（召唤）和 C（仓库）再次验证，V 不触发召唤，N 通过 10 组召唤和交换测试。

用户已在完整 DeceasedCraft DH Edition 中实测确认 Forge V28 可用。该实例保留 N 召唤或换剑、C 打开仓库，因为 V 已用于 TaCZ 近战。两版 Fabric 的测试均在独立实例中完成。

## 隔离客户端与内置服务端

Check.java 是独立测试模组源码，未打入正式 JAR。仅在临时游戏目录通过 -Dleech.isolatedV28=true 启用，会新建超平坦世界并重设测试角色物品栏。测试通过游戏按键映射模拟按键，走正式客户端事件、发包、服务端处理和物品栏同步。未测试独立多人服务器。

1. 新配置下按 N 不召唤，按 V 在无剑时正常插入。第 1 格有物品时新剑进入下一空格，满包只掉落一把。
2. 背包、快捷栏分别测试第 1 格为空及有 23 颗自定义 NBT 钻石的情况。再测第 1 格已有剑、仅副手有剑、多剑及第 1 格与其他格同时有剑。有剑用例重复按键，核对服务端原对象、两端全部 41 格、数量、NBT、掉落实体及选中格。
3. 模式 0–3 为右惯用手主手、副手和左惯用手主手、副手。模式 4 为双持，5 为空手。检查格挡状态、第一和第三人称截图及空跳。五组持剑 20 tick 上升约 6.76 格，空手约 1.02 格。

## 测试输出

~~~text
V28 PASS old N server + client
V28 PASS summon server + client
V28 PASS bag empty server + client
V28 PASS bag swap server + client
V28 PASS hotbar empty server + client
V28 PASS hotbar swap server + client
V28 PASS first slot server + client
V28 PASS offhand only server + client
V28 PASS multiple server + client
V28 PASS first plus others server + client
V28 PASS full bag server + client
PROBE mode=0 arm=RIGHT use=MAIN_HAND dy=6.7617946535536575 server=6.42801598688699 block=true vy=0.2487030981737773
PROBE mode=1 arm=RIGHT use=OFF_HAND dy=6.7617946535536575 server=6.42801598688699 block=true vy=0.2487030981737773
PROBE mode=2 arm=LEFT use=MAIN_HAND dy=6.7617946535536575 server=6.42801598688699 block=true vy=0.2487030981737773
PROBE mode=3 arm=LEFT use=OFF_HAND dy=6.7617946535536575 server=6.42801598688699 block=true vy=0.2487030981737773
PROBE mode=4 arm=RIGHT use=MAIN_HAND dy=6.7617946535536575 server=6.42801598688699 block=true vy=0.2487030981737773
PROBE mode=5 arm=RIGHT use=MAIN_HAND dy=1.024424088213685 server=1.252203340253729 block=false vy=-0.22768848754498797
PROBE PASS V28
~~~
