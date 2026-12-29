# VMProtect 手工封装流程

保护版分两阶段构建。第一阶段已经完成类加密、资源加密、BuildId 绑定和 Native 自测；第二阶段只接受人工 VMProtect 输出，绝不重新生成密钥或重新编译 DLL。

## 1. 准备一次性会话

先构建完整的 `pure-java-protected` JAR，然后执行：

```powershell
.\scripts\prepare-manual-vmp.ps1 -Archive .\build\libs\genius_genesis-1.20.1-forge-2.0-pure-java-protected.jar
```

任务输出会话目录：`build/protection/manual-vmp/<BuildId>/<edition>/`。`input/windows/` 是 VMProtect 输入；处理后的文件必须按原名写入 `output/windows/`。不要修改 `base.jar`、`input/` 或 `request.properties`。

## 2. VMProtect 设置

- `genesis_bootstrap.dll`：保护密钥派生、认证解密和 BuildId 校验相关逻辑。
- 高频帧计算、内存复制、PNG 解析不使用虚拟化；它们只用轻量变形或保持原样，避免每帧性能下降。
- Linux `libgenesis_bootstrap.so` 不经过 Windows VMProtect，会从第一阶段原样进入最终包。
- Bootstrap 必须保存成 Windows x86-64 DLL。不要重命名、签名后再改字节或加入额外 JNI 导出。

## 3. 验证并封装

```powershell
.\scripts\verify-vmprotected-native.ps1 -Session <会话目录>
.\scripts\finalize-manual-vmp.ps1 -Session <会话目录>
```

`-Session` 可传完整目录；Gradle 任务也接受唯一的 BuildId：

```powershell
..\gradlew.bat -p .. :genius_genesis:finalizeProtectedVmpJar -PvmpSession=<BuildId>
```

封装任务要求每个 Windows 输出 DLL 与输入不同，验证 PE x86-64、Bootstrap BuildId；随后更新 SHA-256、重签保护清单、静态验证 JAR，并逐字节核对 JAR 内 DLL。成功后最终文件覆盖 `build/libs/<模组>-<版本>-<edition>.jar`，`request.properties` 状态改为 `FINALIZED`，同一会话不能再次使用。

自动校验能保证最终 JAR 逐字节使用本次人工输出，并能排除未变化、架构错误、BuildId 错误或导出错误的 DLL。VMProtect 本身不提供可供构建系统验证的签名证明，因此“输出确由 VMProtect 生成”仍由人工操作记录负责；仅修改文件但不运行 VMProtect不应作为发布输入。

最终发布验收默认要求清单含 `vmp=true`。如只检查冻结的 VMP 前中间包，必须显式给 `verify-protected-release.ps1` 传入 `-AllowPreVmp`。

纯 Java UI 保护版只处理 `genesis_bootstrap.dll`，最终 JAR 会继续拒绝 `genesis_core.dll`。未保护纯 Java版没有 DLL，也不进入此流程。
