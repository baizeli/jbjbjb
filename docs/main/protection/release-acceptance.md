# 保护版发布验收

## 发布闸门

最终发布包必须由 `finalizeProtectedVmpJar` 生成，并满足以下条件：

- `pure-java-protected` 不得包含 `genesis_core.dll`，但必须包含 Windows/Linux 保护 Bootstrap。
- 清单必须记录 `vmp=true`，Windows DLL 必须与冻结输入不同，且与最终 JAR 条目逐字节一致。
- 不得出现 `classes.ggc`、明文业务实现、Java/Native 密钥、源码、PDB、映射表或根目录 `natives/`。
- 类容器分散到全部现有 `assets/genius_genesis/textures/misc/*.png` 中；载体保持原尺寸和像素，可由 Minecraft 与普通图片查看器正常显示。
- 签名覆盖清单、索引、类分片、加密纹理、Bootstrap、本地库、Mixin 配置、JarJar 元数据和每个嵌套依赖。
- 当前工程没有 `.fsh`、`.vsh` 或 `.glsl` 着色器源码；现有 3 个物品着色效果 JSON 配置保持可读，但已纳入签名防篡改。

## 自动验收

Windows：

```powershell
.\scripts\verify-protected-release.ps1 -Archive <最终JAR>
```

Linux：

```bash
./scripts/verify-protected-release.sh <最终JAR>
```

两侧都要求 `GENESIS_JAVA17_HOME` 和 `GENESIS_JAVA21_HOME` 指向 x86-64 JDK。脚本执行静态泄漏检查、签名/结构检查、完整篡改矩阵，并使用 JAR 内真实 Bootstrap 解密全部类和纹理。Windows 还需执行生产 Forge 客户端验收；Linux 构建机执行 SO 探针。

冻结的 VMP 前中间包只能用于诊断，分别显式传 `-AllowPreVmp` 或 `--allow-pre-vmp`。探针包还需显式传 `-AllowProbe` 或 `--allow-probe`，二者都不是发布结果。

## 当前已验证基线（2026-09-09）

- Windows x86-64、Java 17：374 个保护类、364 张保护纹理全部认证和恢复成功。
- 纯 Java UI 的 12 项篡改矩阵全部拒绝，包括 JarJar 元数据、嵌套 JAR 和着色效果配置。
- 完整探针进程墙钟约 1.37 秒，包含 JVM 启动、签名校验、Native 加载、全部类与纹理解密。
- 旧 `genesisvmp.dll` 仍有五个长 JNI 导出，不能用于新版本。

以下项目必须在拿到本次 BuildId 对应的人工 VMProtect DLL 和 Linux 构建机产物后填写，不允许用探针结果代替：

- Windows Java 17/21 生产 Forge 客户端：待验收。
- Linux Java 17/21 Native 探针：待验收。
- 最终 VMP 与未保护基线的 10,000 次 Native 帧计算中位数/P99：待验收。
- 2,000 Tick、固定渲染场景、冷启动和峰值内存：待验收。

性能门槛沿用计划：Native 高频路径中位耗时增幅不超过 2%，P99 不超过 5%；冷启动不超过 3 秒额外开销，峰值内存增量不超过 96 MiB。超限时先取消 `nativeFrameInto` 等高频函数的虚拟化，不能删除签名、BuildId 或 AES-GCM 验证。

该方案提高静态恢复与替换成本，但拥有本机控制权的攻击者仍可能借助 JVMTI、调试器或进程内存取得 JVM 最终执行的数据；验收结论不得描述为“绝对无法破解”。
