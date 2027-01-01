# GenesisLib 接口调整

本说明针对 R47 至 R50 的纯 Java 双包。现有本体随同更新。旧扩展若直接依赖下列类，需要调整依赖并重新编译。两个 JAR 应来自同一次构建，独立运行 Lib 不再需要铁魔法、Curios 或 L2。不要同时安装本体内嵌的 Lib 和外置的同版本 Lib。

| 用途 | 调整 |
| --- | --- |
| 伤害 | 直接通过 `GenesisDamageApi.applyPolicy(event, source, policy)` 应用规则。删除未接入的 `GenesisDamageContext` 与内部服务转发。 |
| 装备 | Lib 保留通用属性与配置快照。属性映射、默认值、Curios 查询和数据重载由调用方提供。见本体的 `GenesisDataConfigs` 和 `EquipmentStatsDefaults`。 |
| 物品渲染 | `GenesisItemShaderRegistry` 和 `GenesisItemOutlineRegistry` 支持显式注册或整批替换。显式注册优先，着色器还可注册动态解析器。配置以物品 ID 为键，数据包重载后重新解析。秘银、卷轴、陨石的资源与实现由本体维护。 |
| 提示框 | 在具体物品类上使用 `@GenesisTooltipParticles` 和 `@GenesisTooltipBackground`，不再继承三种空物品类。自定义动态配置实现 `ITooltipParticleItem`。同一物品持续悬停期间，生成频率以客户端 Tick 为准，避免高帧率下反复生成。 |
| 拖尾 | 保留三参数 `ColorProvider`。高频绘制可使用四参数 `ColorWriter`，每次写满传入数组的三个 RGB 分量，不保存该数组的引用。颜色回调按采样点执行，同一条边不重复采样。`PositionTrailBuffer.view()` 是只读实时视图，跨帧保存时使用 `snapshot()`。 |
| 客户端 | 光影状态改用 `GenesisShaderCompat.shouldDeferWorldEffects()`。斩击事件由 Forge 在客户端自动注册。不要手动再注册一份。日志使用调用方自己的 logger。 |
| 已移除 | 无调用的文本、着色器及兼容性注解，旧文本和调色板工具、数学查表、计时器、编码辅助、实体标记、旧轨迹组件、空轮廓注册器、未注册粒子与未启用的后处理链。正弦、向量插值和资源 ID 可直接使用 Minecraft 提供的 `Mth`、`Vec3` 和 `ResourceLocation`。 |

接口变动可对照 `git diff --name-status 386787b..HEAD -- src-lib/main`。更早的伤害和装备调整记录见[重写进度](../重写进度.md)。
