# Genesis · Forge 1.20.1

在 IDEA 打开 **neo**，等 Gradle 同步结束。默认配置 **Genesis - 构建两个 Mod** 点绿色运行按钮即可，也可以按 Shift + F10。两份成品都在 [dist](dist)。装本体时已经包含 Lib。

| 写代码 | 看资料 |
| --- | --- |
| [本体源码](src/main/java) · [资源](src/main/resources) · [测试](src/test) | [本体待办](docs/本体待办.md) · [重写进度与验收](docs/重写进度.md) · [原始计划表](docs/main/genesis_rewrite_plan.xlsx) |
| [Lib 源码](src-lib/main/java) · [资源](src-lib/main/resources) | [迁移任务](docs/迁移任务表.md) · [清单](docs/迁移清单.csv) · [计划](docs/迁移计划书.md) |
| [共用版本](gradle.properties) · [前置配置](gradle/dependencies.gradle) | [验收记录](docs/验证记录.md) · [迁移对比](docs/迁移总结与未迁移清单.md) |

## 运行和调试

- **Genesis - 启动客户端** 用于进游戏。开发实例在 `run`。
- **Genesis - 客户端调试** 由 Forge 同步时生成。在源码行号旁设置断点，选该配置后按 Shift + F9。若未生成，使用下方的手动调试。
- **Genesis - 服务端测试** 在隔离目录运行 Forge GameTest，检查日志中 4 项测试是否全部通过。
- **手动调试** 文件夹内，先运行 **启动客户端等待调试**，显示端口 5005 后再用调试按钮启动 **附加调试 5005**。可在 [GenesisLib 构造函数](src-lib/main/java/miku/bai_ze_li/genesis/GenesisLib.java#L21) 下断点。

## 构建约定

命令行执行 `.\gradlew.bat build --offline` 与 IDEA 双包配置等价。普通编译不保证更新发布 JAR。以 [清单](dist/build-manifest.json) 的时间和哈希确认最近一次成功输出。

IDEA 使用本机 E 盘 JDK 17。此工程在 IDEA 内默认离线，命令行新增依赖时用 `.\gradlew.bat build --refresh-dependencies`，然后重新同步。若要让 IDEA 联网同步，可在 gradle.properties 临时加入 `ideaOnline=true` 并关闭 IDEA 自带的离线开关。

[根构建](build.gradle) 负责本体和开发环境。[Lib](gradle/lib.gradle)、[依赖](gradle/dependencies.gradle)、[双包校验](gradle/distribution.gradle)、[保护构建](gradle/protection.gradle) 按用途分开。Java 法术卡界面随本体构建，C++ 加密保留在 [gradle/protection](gradle/protection)。原始文档内的旧命令和目录请对照 [验收记录](docs/验证记录.md)。
