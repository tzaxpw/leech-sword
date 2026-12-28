# V27 双手回归测试

环境为 Java 17、Forge 47.4.10。使用本机 Forge 47.4.10 客户端类、Mojang 映射和 Forge Auto Renaming Tool 编译并重映射，沿用 V26 未变的 Mixin 目标映射 leech.refmap.json。未完成 ForgeGradle 在线构建。另用 Hold My Items 1.0.6 + Leech HMI Compat 1.1.1 联测通过。1.1.0 只接受 V26。

Check.java 是独立客户端测试模组的源码，未打入成品。仅限隔离实例，需显式设置 -Dleech.isolatedTest=true。它会创建临时单人超平坦世界，用内置服务端切换双手物品，模拟按住使用键与跳跃键，截图后退出该测试客户端。

模式 0 到 5 依次为右惯用手主手、右惯用手副手、左惯用手主手、左惯用手副手、双持、空手。每组在按下跳跃键 20 tick 后记录客户端高度差 dy。server 为第 48 至 63 步在服务端观测的最大高度差。截图文件名的 30 和 42 分别为第一人称与第三人称正面。

五组持剑均连续上升约 6.76 格，空手未连续上升。双持仅使用主手格挡。格挡模型的左手旋转考虑了游戏对 Y、Z 角及 X 位移的自动镜像，并额外绕剑的局部 Y 轴转 180°，使斜向剑刃与右手互为镜像。第三人称沿用原版 BLOCK。

用户在完整 DeceasedCraft DH Edition 中实测确认可用。上述自动测试在独立世界完成，未覆盖独立多人服、跨版本存档或全部 V26 机制。历史 V26 报告仅适用于之前的构建。

SHA-256  b1a6facf98139d391ba02d0feac53ed66bc92c2cd00a01afb64e926687fdcca9

```text
PROBE mode=0 arm=RIGHT use=MAIN_HAND dy=6.7617946535536575 server=6.42801598688699 block=true vy=0.2487030981737773
PROBE mode=1 arm=RIGHT use=OFF_HAND dy=6.7617946535536575 server=6.42801598688699 block=true vy=0.2487030981737773
PROBE mode=2 arm=LEFT use=MAIN_HAND dy=6.7617946535536575 server=6.42801598688699 block=true vy=0.2487030981737773
PROBE mode=3 arm=LEFT use=OFF_HAND dy=6.7617946535536575 server=6.42801598688699 block=true vy=0.2487030981737773
PROBE mode=4 arm=RIGHT use=MAIN_HAND dy=6.7617946535536575 server=6.42801598688699 block=true vy=0.2487030981737773
PROBE mode=5 arm=RIGHT use=MAIN_HAND dy=1.024424088213685 server=1.252203340253729 block=false vy=-0.22768848754498797
PROBE PASS V27
```
