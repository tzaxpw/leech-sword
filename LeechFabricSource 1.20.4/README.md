# Leech Sword V27 · Fabric 1.20.4

主手或副手持剑都能按住跳跃键连续空跳。双持只触发一次。第一人称左手横挡与右手互为镜像，左右惯用手均适用。主手属性、仓库按键和第三人称格挡沿用 V26。详见 [V27 实测记录](verification/V27/README.md)。

**安装**：使用 Fabric Loader 0.19.2 和 Fabric API 0.97.3+1.20.4。客户端和服务端使用同一份正式 JAR，先移出旧版。完整 Fabric API 已包含所需模块。不要安装源码包或 `-sources.jar`。

**构建**：在本目录用 JDK 21 执行 `.\gradlew.bat clean build`（Windows）或 `./gradlew clean build`（Linux/macOS）。输出在 `build/libs/`，目标 Java 17。项目使用 Gradle 9.4.1、Loom 1.16.3、Yarn 1.20.4+build.3。修改版本请编辑 `gradle.properties`。

**迁移**：建议解压到新目录。更新旧工程时请先备份，整体替换 `src` 并同步根目录构建文件，勿合并遗留的旧类。不要覆盖自己的 Git 元数据，不要复制旧的构建输出。

**生命上限**：背包有剑即生效，最终值是原有上限的两倍，至少 40 HP，仍受属性上限限制。多把不叠加，取放不回血。原有主动回血、真伤和复活按最终值计算。

1.20.1 → 1.20.4 的改动与验证范围见 [移植说明](PORT-1.20.4.md)。[V26-Report.md](V26-Report.md) 记录的是 1.20.1 版的测试，不代表 1.20.4 已通过。`verification/V27/` 为本版本实测记录，其余验证资料来自 1.20.1，不属于生产代码。
