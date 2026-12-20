# 工程边界与数据流

## 当前实现

单一内容 JAR、Java 17、官方 1.20.1 映射。版本写在 gradle.properties，入口为 io.github._2503602222.darkgathering.DarkGathering。包中数字账户名前加下划线以符合 Java 标识符要求。模组 ID 为 dark_gathering。注册名与持久化键发布后变更需提供迁移。

|位置|职责与限制|
|---|---|
|DarkGathering / registry.ModRegistries|初始化 GeckoLib，绑定实体与物品 DeferredRegister。注册僧正、黑手、玩偶和封印笼|
|spirit.Graduate|组合 GeoEntity，提供稳定身份与可选的当前动作。没有强制的移动基类或默认攻击|
|spirit.SpiritIdentity / HoldingKey|个体 UUID 与种类键分离；存档内以规范种类为唯一键|
|seal.SealReference / SealLedger|引用格式与只读查询接口。Bindings 在主世界存档统一管理凭据，Projection 负责临时出战及回流|
|combat.SkillTargets|默认沿用原有目标，技能可在共同资格筛选后独立排除玩家。黑手在锁定和命中阶段使用同一过滤器|
|combat.ActionSnapshot|展示当前动作、序号、阶段、起始 tick 与持续时长，不执行命中|
|src/main/resources|Forge 描述、pack.mcmeta、双语语言表与空的 graduates 实体标签。标签用于内容分组，不能作为所有权依据|
|src/test / src/gameTest|独立 JUnit 与专服加载检查。只打包 main|

## 规划的执行边界

后续按实际需要增加包。bootstrap 由现有入口承担。实体选择合适的 Mob 或 PathfinderMob，角色自己的 Goal 与 targetSelector 负责调度，策略接收附近感知快照并提交意图。移动、朝向和目标锁互斥。封印中、失去许可和未核准的恢复对象不得执行新意图。普通实体移除事件不能一律视作战败。

逻辑服务端的 combat 负责动作序号、窗口与效果；seal 下的生命周期服务统一写入持有槽、形态记录与容器，persistence 负责序列化。client.render 与 client.animation 才能引用物理客户端类型，使用客户端模组事件注册渲染器。独立策略和特殊规则置于 content.<key>，不从核心反向依赖角色。仅在确有外部模组适配需求时增加 compat。

## 网络设计 · 尚未接线

- 优先复用原版物品交互。自有实体的少量连续状态使用 SynchedEntityData；生成后不变的附加字段可用 IEntityAdditionalSpawnData。
- 需要额外操作时用版本化 SimpleChannel。C2S 只接受意图、请求编号、目标、手或槽、预期修订。限制方向、尺寸与频率，enqueueWork 后按实际发送者重新检查物品、维度、距离、已加载区块、权限、状态及代次。禁止客户端声明任意 NBT、召唤位置、封印成功或命中结果。
- S2C 公开动作快照只发追踪者。外层带实体 UUID、部署代次和修订，内层为 ActionSnapshot。开始追踪、重连与阶段变化发送当前快照，丢弃旧包。私有操作结果仅给操作者，不广播完整账本。尚未需要消息的空模组不预建空通道。

## 新增一位毕业生

1. 完成 [证据表](PROJECT.md)，确定稳定种类键。形态或皮肤变化不应占用另一个名额。
2. 在对应角色包添加独立实体与行为策略，使用已有注册入口，在 EntityAttributeCreationEvent 注册属性。角色本身负责 GeckoLib 实例缓存与控制器。
3. 接入 [资源与动作](ANIMATION.md) 及经批准的 [封印规则](SEALING.md)。可配置参数及标签放 data，独特行为用 Java。服务端配置与客户端画面选项分开，重载时验证引用及时间窗，进行中的动作保留原定义。
4. 补行为正反例、存档升级和多人回归。只有实测重复的职责才下沉到通用层，避免提前建立脚本框架或跨加载器抽象。

