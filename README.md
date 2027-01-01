# Genesis · Forge 1.20.1

在 IDEA 打开仓库根目录，等 Gradle 同步结束。默认配置 **Genesis - 构建两个 Mod** 点绿色运行按钮即可，也可以按 Shift + F10。两份成品都在本机的 `dist` 目录。装本体时已经包含 Lib。

| 写代码 | 看资料 |
| --- | --- |
| [源码包结构](docs/源码包结构.md) · [本体源码](src/main/java) · [资源](src/main/resources) · [测试](src/test) | [本体待办](docs/本体待办.md) · [重写进度与验收](docs/重写进度.md) · [原始计划表](docs/main/genesis_rewrite_plan.xlsx) · [67 项对照](docs/重写计划对照.md) |
| [Lib 源码](src-lib/main/java) · [资源](src-lib/main/resources) | [迁移任务](docs/迁移任务表.md) · [清单](docs/迁移清单.csv) · [计划](docs/迁移计划书.md) |
| [共用版本](gradle.properties) · [前置配置](gradle/dependencies.gradle) | [验收记录](docs/验证记录.md) · [迁移对比](docs/迁移总结与未迁移清单.md) |

## 运行和调试

- **Genesis - 启动客户端** 用于进游戏。开发实例在 `run`。
- **Genesis - 客户端调试** 由 Forge 同步时生成。在源码行号旁设置断点，选该配置后按 Shift + F9。若未生成，使用下方的手动调试。
- **Genesis - 服务端测试** 在隔离目录运行 Forge GameTest，通过 `verifyGameTests` 检查发现数和通过数。
- **手动调试** 文件夹内，先运行 **启动客户端等待调试**，显示端口 5005 后再用调试按钮启动 **附加调试 5005**。可在 [本体构造函数](src/main/java/miku/united_as_one/genesis/Genesis.java#L40) 下断点。

## 数据生成

- 运行 `.\gradlew.bat verifyGeneratedResources` 会在 `build/datagen-check` 单独生成数据，逐个比较路径和 JSON 内容。不会改动源码目录。
- 修改注册或生成逻辑后，运行 `.\gradlew.bat runData` 更新 [生成资源](src/generated/resources)，检查差异后一起提交。手工模型和完整的中英文译名维护在 [主资源目录](src/main/resources)。Forge 生成缓存不提交或打包。

## 构建约定

命令行执行 `.\gradlew.bat build --offline` 与 IDEA 双包配置等价。普通编译不保证更新发布 JAR。以本机 `dist/build-manifest.json` 中的时间和哈希确认最近一次成功输出。

### 完整验收

开发和运行使用 JDK 17。NeoForm 工具还需要 JDK 21。用 Gradle 工具链自动发现，或设置 `JAVA17_HOME` 和 `JAVA21_HOME`。首次构建需要准备依赖，缓存完整后可以追加 `--offline`。IDEA 默认离线，用命令行刷新依赖或设置 `ideaOnline=true` 后再同步。

```powershell
.\gradlew.bat clean
.\gradlew.bat genesisAcceptance
```

任务会运行 JUnit、10 个可执行检查、隔离数据生成、专服 GameTest、客户端与服务端启动准备、双包及内嵌 Lib 字节比对。实机联机、光影切换和长时性能采样另见[重写进度](docs/重写进度.md)。发布包已排除 GameTest、测试结构和生成缓存。

如需将缓存放在其他磁盘，可将 `GENESIS_DEPS` 设为本机依赖目录。Windows 启动脚本也能读取未跟踪的 `genesis-deps.local`，其中只写一行绝对路径。该目录允许放置 `jdk-17*`、`jdk-21*`、`gradle`、`tmp` 和可选的 `maven-cache`。IDEA 直接运行 Gradle 时需在 IDE 中选择相同的 JDK 和 Gradle 用户目录，使用本地 Maven 镜像时也要传入 `GENESIS_DEPS`。

[根构建](build.gradle) 负责本体和开发环境。[Lib](gradle/lib.gradle)、[依赖](gradle/dependencies.gradle)、[双包校验](gradle/distribution.gradle)、[保护构建](gradle/protection.gradle) 按用途分开。Java 法术卡界面随本体构建，C++ 加密保留在 [gradle/protection](gradle/protection)。原始文档内的旧命令和目录请对照 [验收记录](docs/验证记录.md)。
