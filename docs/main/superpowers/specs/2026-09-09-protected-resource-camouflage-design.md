# Genius Genesis 保护资源隐蔽化设计

## 目标

保护版 JAR 不再暴露根目录 `protection/`、可读的 `manifest.properties`、固定 `classes.idx` 或成对的 `.png/.sb` 结构。运行时仍在加载任何 Native 文件前完成签名与哈希校验，并保持 Java 17、Java 21、Windows 和 Linux 四类运行路径。

普通版构建不使用这一协议。Java 类仍保留在其合法包路径；只有保护元数据、类密文、贴图密文和 Native 资源改变存放方式。本模组没有需要运行的自定义着色器。

## JAR 布局

保护版使用以下布局：

- 全部 `assets/genius_genesis/textures/misc/*.png` 都保持为有效、可预览的 PNG，同时包含私有辅助 Chunk。保护版标准像素区只保存构建器生成的低价值诱饵图，原始像素只存在于认证加密 Chunk 中。
- 构建器另外生成少量 `assets/genius_genesis/shaders/include/*.vsh` 和 `.fsh`。它们是可作为文本打开的有效 GLSL 外壳，分行注释中承载一部分认证加密后的类字节码。
- `textures/misc/white.png` 是固定的最小启动入口。保护版中它和其他贴图一样显示构建器生成的诱饵像素，并额外包含二进制描述 Chunk。
- 类索引放在 `data/genius_genesis/<随机目录>/<随机文件名>`。
- 签名清单和 Ed25519 签名分别放在两个独立的 `data/genius_genesis/<随机目录>/<随机文件名>`。
- 其他保护数据使用独立随机目录和文件名，不使用 `protection`、`manifest`、`classes`、`index`、`signature` 等可读名称。
- Native 文件固定放在：
  - `miku/united_as_one/genesis/api/spell/eldritch/genesis_bootstrap.dll`
  - `miku/united_as_one/genesis/api/spell/eldritch/libgenesis_bootstrap.so`
  - `miku/united_as_one/genesis/api/spell/eldritch/genesis_core.dll`（仅 Native UI 版）

固定启动入口是运行时必须保留的最小定位信息。其 Java 字符串会经过现有混淆流程，但不能作为密码学秘密。

## 二进制启动描述

删除 `manifest.properties`。启动描述采用有长度上限的二进制格式，不包含字段名、注释、时间戳或可读模式名称。字段按固定顺序编码：

1. 协议版本和标志位；
2. Edition 数值编号；
3. BuildId；
4. 模组 ID 与版本；
5. 类索引路径；
6. 签名清单路径；
7. 签名路径；
8. 当前 Edition 所需的 Native 资源路径与 SHA-256。

解析器在使用路径前验证 UTF-8、长度、命名空间、目录穿越和重复字段。描述内容本身必须出现在签名清单中；运行时根据未信任描述找到签名材料，验证 Ed25519 后，再用签名清单反向认证启动 PNG。任何路径替换、Chunk 修改或资源交换都会失败。

## 类与贴图载体

构建器随机打乱全部 `misc` PNG 的顺序，把类密文尽量均匀分布到所有图片。每个类记录继续使用独立 HKDF 派生密钥、盐、ClassId、Nonce 和 AES-GCM 认证。

PNG 在 `IEND` 前增加私有辅助 Chunk。图片查看器忽略未知辅助 Chunk，因此载体能够正常打开，但显示的是诱饵图而非原始贴图。读取器验证 PNG 签名、所有 Chunk CRC、唯一私有 Chunk 和严格 IEND。

贴图密文从独立 `.sb` 文件迁入对应 PNG 的另一个私有 Chunk：

- 所有受保护贴图的标准像素区均使用构建器生成的有效诱饵图；不能把任意原始贴图轮换到其他文件，否则完整贴图库仍会泄露。
- 诱饵图只以 `build-support/decoys/` 中独立提供的母图为输入，不读取、降采样或变换任何原始游戏贴图。构建器从母图生成多种裁剪、镜像、调色、噪声和透明度变体，输出尺寸从 `64/96/128/192/256` 中确定性选择，绝不输出正常的 16×16 标准像素区。
- 原始 PNG 像素只存在于认证加密 Chunk 中；Minecraft 需要的 `.mcmeta` 仍作为普通资源保留。
- 运行时资源钩子检测贴图密文 Chunk，认证解密后把原始 PNG 字节交给 Minecraft。
- 最终保护版不再生成 `.sb` 文件。

## GLSL 伪装载体

JAR 中不存在 Java 源码；这里伪装的是认证加密后的类字节码。必须由 JVM、Forge 或 Mixin 发现的骨架 `.class` 仍保留在合法类包路径。

构建器每次生成若干成对的 `.vsh/.fsh`，使用自然的着色器文件名和最小合法 GLSL 结构。密文使用分行 Base64URL 放在块注释中，注释带有紧凑二进制头的编码结果，不包含 `class`、`protection`、`payload` 等说明文字。文件通过严格解析器还原密文，并由类索引记录文件路径、偏移和长度。

这些文件不配套生成 shader program JSON，也没有游戏代码引用，因此 Minecraft 不会编译或执行它们。即使被编辑器或工具打开，它们也表现为普通 GLSL 文本。构建测试使用 GLSL 语法检查器验证外壳，不依赖显卡驱动。

Base64URL 会让放入 GLSL 的密文体积增加约三分之一。为控制 JAR 大小和启动开销，大部分类载荷继续使用二进制 PNG Chunk，构建器只把随机一部分分散到数个 VSH/FSH；每个 GLSL 载体首次使用时解码一次，并进入与 PNG 相同的有界缓存。

## JVM 暴露边界（后续阶段）

只要 Java 方法最终由 JVM 执行，JVM 在定义类时就必须得到完整 ClassFile 或等价的完整方法表示。JVMTI Agent、启动 Agent 或修改过的 JVM 可以在类转换/定义边界复制这些内容；隐藏类、临时 `byte[]` 和加载后清零都不能提供绝对阻止。

本轮资源隐蔽化不迁移粗粒度 JNI 算法，只维持现有 Native 解密、Native 临时缓冲区安全清零和 Java 解密数组 `finally` 清零。以下强化留到单独实施阶段。

保护版采用分级处理：

- Forge、Mixin 和普通业务类继续从 Native 按类认证解密。解密结果不缓存，ASM 消费后立即清零 Java 数组，Native 临时缓冲区使用安全清零。
- Native UI 保护版中的密钥、许可判定和 Spell HUD 动画算法不以 Java 方法体形式发布，继续使用现有的少量粗粒度 JNI 调用。JVM 只能取得参数、结果和 Java 调用壳，无法从 ClassFile 恢复这些算法的完整实现。
- 纯 Java UI 保护版必须让 JVM 执行 `PureJavaSpellCardEngine`，所以该 Edition 无法阻止受控 JVM 取得完整实现；它只能依靠认证加密、按需恢复、混淆、短生命周期缓冲区和插桩检测提高提取成本。若把该实现迁入 Native，它就不再是纯 Java UI Edition。
- 高频渲染和逐实体循环不得拆成细粒度 JNI 调用；调用边界按一次操作或一批数据组织，避免 JNI 往返成为性能瓶颈。

离线客户端的操作者最终控制进程，仍可修改 JVM、修改 Native 或抓取运行结果。本设计承诺提高静态复制与常规 JVM 提取成本，不宣称客户端代码绝对不可恢复。

## 启动与校验顺序

1. 从固定 `white.png` 读取二进制启动描述，不加载 Native。
2. 严格校验描述结构及随机资源路径。
3. 加载随机位置的签名清单与签名，验证 Ed25519。
4. 通过签名清单认证启动 PNG、类索引、全部载体、Native 文件、JarJar 元数据与关键启动类。
5. 校验当前平台 Native 文件哈希后提取加载。
6. 初始化类转换器；类与贴图按需认证解密，GLSL 伪装载体按需进行文本解码。
7. SERVICE 层切换前预加载之后仍需使用的保护辅助类。

任何步骤失败都终止保护版启动，不提供 Java 密钥或降级路径。

## 正式构建

IDEA 的“构建：四版本（正式发布）”直接输出两个普通版和两个非 VMP 保护版。两个保护版同时生成 Windows DLL 与 Linux SO，不再把 host-only probe 复制到 `build/libs`。VMP 加工不属于本阶段，也不是正式 JAR 的构建前提。

项目的 Gradle 用户目录、Wrapper、工具链下载和临时验证目录统一使用 `D:\dhahdaeiofhuioae`。Linux 构建发行版与交换文件也放在该目录；Windows 重启并完成 WSL 安装后才能生成跨平台正式保护版。

## 兼容性与拒绝规则

保护版校验器拒绝：

- 根 `protection/` 目录；
- `manifest.properties`；
- 旧固定类容器或索引路径；
- 任意 `.sb`；
- `lib/genesis_*.dll` 和 `lib/libgenesis_*.so`；
- 未被签名清单覆盖的 JarJar、Native、PNG/GLSL 载体或启动元数据；
- 未引用、重复、交换、损坏或超限的私有 Chunk。

此升级不兼容旧保护产物；必须完整重建，不能把新旧资源混合。

## 验证

- 单元测试先证明全部 `misc` PNG 被使用、诱饵图可被标准 PNG 解码器打开，并证明标准像素区不等于任何原始贴图。
- 格式测试覆盖截断、重复 Chunk、CRC、路径穿越、错误 Edition 和交叉 BuildId。
- 防篡改矩阵覆盖二进制描述、随机索引、签名、PNG/GLSL 载体、贴图 Chunk、Native 和 JarJar。
- 两个保护 Edition 分别运行 Java 17/21 Native 验证。
- Forge 客户端和服务端验证类恢复、贴图解密和资源重载；独立语法检查验证生成的 GLSL 外壳。
- 正式发布还要求 Windows/Linux Native、Forge 客户端/服务端与性能门槛全部通过。
