# 离线发布签名密钥

保护版 JAR 使用 Ed25519 签署规范化载荷清单。签名覆盖随机放在 `data/genius_genesis/<随机目录>/classes.idx` 的类索引、全部保护 PNG、保护 Bootstrap和关键启动 class。运行时先验证签名，再按需验证 PNG 的长度与 SHA-256。

## 当前密钥位置

- 私钥：`C:\Users\Administrator\.genius-genesis\release-signing-key.pk8`
- 公钥备份：`C:\Users\Administrator\.genius-genesis\release-signing-public.x509`
- JAR 内信任锚：`ProtectionTrustAnchor`

私钥是 PKCS#8 Ed25519 格式，只允许当前 Windows 用户读取。必须离线备份这两个文件；丢失私钥后无法继续生成与当前客户端信任锚兼容的保护版本。

默认构建会读取上述用户目录。需要从其他安全位置读取时使用：

```powershell
..\gradlew.bat -p .. :genius_genesis:protectedPureJavaJar -PprotectionBuildInput=true '-PprotectionSigningKey=E:\secure\genesis-release.pk8'
```

构建器拒绝仓库目录内的私钥，也不会把私钥、原始密钥字节或私钥路径写入 JAR。轮换密钥时必须同时更新 `ProtectionTrustAnchor` 和构建期验收器中的公钥，并重新发布所有保护版本。
