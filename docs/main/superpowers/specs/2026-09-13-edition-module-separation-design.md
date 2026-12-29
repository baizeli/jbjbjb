# Genius Genesis 四版本模块拆分设计

## 目标

把当前依赖条件排除规则的四版本构建改成显式模块组合。主源码树只保留可直接开发、调试和发布的纯 Java 本体；加密保护与 C++ 铁魔法 UI 分别位于两个独立模块。最终仍输出四个单 JAR，玩家不需要额外安装 companion JAR。

## 模块边界

### 纯 Java 本体

目录为 `src/main`。它包含通用玩法、资源、普通 Mixin 和纯 Java 铁魔法 UI。该目录不能引用保护模块或 Native UI 模块中的类型，也不能包含 Transformation Service、保护专用 Mixin、JNI 桥接类或 Native 文件。

当前 `pure-java/src/main` 中用于替换 Native UI 的实现迁入主源码树，成为唯一的基础实现。以后普通功能默认在这里开发，无需判断当前是否处于加密构建。

### 加密保护模块

目录为 `modules/protection`，包含：

- `miku.united_as_one.core` 下的 Transformation Service、保护运行时和保护专用 Mixin；
- `genius_genesis.protection.mixins.json`；
- class、贴图、索引、签名及 PNG/GLSL 载体处理所需的运行时代码；
- Windows/Linux `genesis_bootstrap` Native 源码和构建配置。

普通无加密构建不读取这个源码根。两个加密构建显式加入该模块，然后执行类加密、资源加密、签名和 Native 引导库装配。

### Native UI 模块

目录为 `modules/native-ui`，包含：

- C++ 铁魔法 UI 的 Java JNI 桥接、仅 Native UI 使用的 Mixin 和资源；
- `genesis_core` 的 C++ 源码、测试和构建配置；
- Native UI 所需的数据结构与加载器。

它依赖纯 Java 本体公开的稳定接口，但纯 Java 本体不反向依赖它。启用该模块时，它以同名实现或明确的接口绑定替换纯 Java UI，实现选择由构建组合完成，不在业务代码中判断版本。

现有 `genesis_core` 只支持 Windows x86-64，因此两个 Native UI Edition 的客户端平台范围保持为 Windows x86-64。保护模块的 `genesis_bootstrap.dll` 与 `libgenesis_bootstrap.so` 继续覆盖 Windows/Linux x86-64；两个纯 Java UI Edition 可在这两个平台运行。将铁魔法 UI 的 C++ 核心移植为 Linux `.so` 属于后续独立任务，不在本次目录拆分中暗示已支持。

## 四版本组合

| 发布文件 | 纯 Java 本体 | 加密保护模块 | Native UI 模块 |
| --- | --- | --- | --- |
| `genius_genesis-1.20.1-forge-2.0-pure-java.jar` | 是 | 否 | 否 |
| `genius_genesis-1.20.1-forge-2.0.jar` | 是 | 否 | 是 |
| `genius_genesis-1.20.1-forge-2.0-pure-java-protected.jar` | 是 | 是 | 否 |
| `genius_genesis-1.20.1-forge-2.0-native-protected.jar` | 是 | 是 | 是 |

每个发布文件仍是可单独安装的 JAR。保护模块不是 JarJar 依赖，也不额外发布；它只在两个 protected 任务中合入顶层 JAR，确保 ModLauncher 能在 Forge 扫描阶段发现 Transformation Service。

## 构建结构

Gradle 使用明确的源码集合装配四个 Edition，不再依靠从完整主输出中排除几十个类：

1. 基础编译只读取 `src/main`。
2. Native UI 编译在基础输出上增加 `modules/native-ui`。
3. Protected 编译在选定 UI 输出上增加 `modules/protection`。
4. Reobf 对每个组合的完整输入执行一次，避免 CoreMod 或 Mixin 类漏过重映射。
5. 保护任务只接受包含保护模块的内部 Reobf 输入；普通 JAR 任务无法意外携带保护模块。

IDEA 保留一个“构建：四版本（正式发布）”入口。该入口清理上一轮 Edition 输出后依次构建四种组合，并在结束时执行内容矩阵检查。

## 边界检查

构建验证必须直接检查最终 ZIP 条目：

- 两个无加密版均不得包含 `META-INF/services/cpw.mods.modlauncher.api.ITransformationService`、`miku/united_as_one/core/**`、`genius_genesis.protection.mixins.json` 或 `genesis_bootstrap`。
- 两个纯 Java UI 版均不得包含 `genesis_core.dll` 或 Native UI 专用 JNI 桥接实现。
- 两个 Native UI 版必须包含正确路径下的 `genesis_core.dll`。
- 两个加密版必须包含 Transformation Service、保护专用 Mixin、随机 data 元数据和 Windows/Linux bootstrap 库。
- 四个 JAR 之间不得因增量构建残留而串入另一个 Edition 的类或资源。

## 测试与生产验收

迁移采用先失败后修复的回归测试：先让当前纯 Java 无加密 JAR 因包含 CoreMod 条目失败，再完成模块迁移并让四版本内容矩阵通过。随后执行：

1. Java/Gradle 单元测试和四版本正式构建。
2. 两个加密版在 Windows/Linux、Java 17/21 下的实际 Native 解密探针与篡改矩阵。
3. 将四个最终 JAR 逐一放入 `D:\mc\.minecraft\versions\1.20.1-Forge_47.4.16\mods`，每次只保留一个待测 Genesis JAR。
4. 使用该实例真实 Forge 47.4.16 客户端启动到标题界面，检查日志中的模组发现、Mixin、资源加载、JNI 和崩溃记录。
5. 每个版本测试后保存独立日志与启动耗时记录，最后恢复测试前的 mods 目录状态。

## 迁移安全

源码移动使用 Git 可追踪的重命名。构建缓存、Native 暂存和测试输出继续位于 `D:\dhahdaeiofhuioae` 或项目的 `build` 目录。现有用户暂存的文件不纳入迁移提交。任何一个组合构建或生产启动失败时停止发布，并保留对应日志用于定位。
