# GGC v2 固定格式

GGC v2 使用大端整数。所有长度在分配内存前验证；不接受旧版本、未知 flags、重复 ClassId、重复 Nonce、截断数据或尾随数据。

## 容器头

| 字段 | 大小 | 说明 |
|---|---:|---|
| Magic | 4 | `GGCP` (`0x47474350`) |
| Version | 2 | `2` |
| Flags | 2 | 当前必须为 `0` |
| BuildId | 16 | 清单和 Native 库共同绑定的构建标识 |
| ContainerId | 16 | 每次构建随机生成 |
| EntryCount | 4 | `0..65535` |

## 类条目

| 字段 | 大小 | 说明 |
|---|---:|---|
| InternalNameLength | 2 | UTF-8 字节数 |
| InternalName | 可变 | JVM internal name |
| ClassVersion | 2 | Java 17 为 `61` |
| ClassId | 16 | 每条目随机且容器内唯一 |
| ClassSalt | 32 | HKDF-SHA256 salt |
| PlainSize | 4 | 明文 class 长度 |
| MetadataHash | 32 | SHA-256(`GGMD`, v2, modId, modVersion, internalName) |
| Nonce | 12 | AES-GCM nonce，构建密钥作用域内唯一 |
| CipherSize | 4 | 必须等于 `PlainSize + 16` |
| CiphertextAndTag | 可变 | AES-256-GCM 密文和 16 字节 tag |

## 每类密钥

每个类使用 RFC 5869 HKDF-SHA256：

```text
PRK      = HMAC-SHA256(ClassSalt, BuildSecret)
ClassKey = HMAC-SHA256(PRK, Info || 0x01)
Info     = GGKI || Version || BuildId || ContainerId || ClassId || EntryIndex
```

`ClassKey` 只用于当前类的一次 AES-GCM 操作，完成或失败后立即清零。一个类的派生密钥不能认证另一类、另一容器或另一构建的记录。

## 固定 AAD

AAD 总长 132 字节，顺序为：

```text
Magic | Version | BuildId | ContainerId | ClassId | ClassSalt |
EntryIndex | ClassVersion | PlainSize | CipherSize | MetadataHash
```

运行时根据索引和清单重新计算 MetadataHash，并要求 BuildId 同时匹配清单与 Native 库。AAD、Salt、Nonce 或任一长度字段被修改都会导致认证失败。
