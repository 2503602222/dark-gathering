# 动作、战斗与动画工作流

## 工具边界

Blockbench 为离线制作工具，GeckoLib Forge 4.7.4 为双端运行依赖。主工程已初始化 GeckoLib，Graduate 继承 GeoEntity；当前没有模型、角色渲染器或技能实现。动画库降低多骨骼制作成本，代价是两端需要相同前置与资源格式验证。

1. 为每个经批准样本确定稳定动作键、骨骼名、旋转中心、单位、面向和锚点。记录 Blockbench 与 GeckoLib 导出插件版本及素材授权。源工程与运行资源分开放置。
2. 在 src/main/resources/assets/dark_gathering 下导出 geo/<key>.geo.json、animations/<key>.animation.json、textures/entity/<key>.png。大小写与资源键完全一致。首个测试先使用自制单骨骼夹具，不把测试体注册进正式内容。
3. 在客户端注册 GeoModel 与 GeoEntityRenderer，公共实体实现独立缓存及控制器。移动层与动作层明确骨骼覆盖次序，复杂动作允许全身接管。真实位置由服务器控制，动画根位移不重复移动实体。
4. 检查资源重载、多个实体并行、动作中断、模型比例、贴图、锚点、视锥边缘和狭窄空间。碰撞箱、攻击体积和渲染剔除范围分别标定。体型比例变化需调锚点，拓扑变化通常需重做动作。

## 服务端战斗设计

- AI 提交意图，服务端校验许可、目标、冷却和动作占用。每次动作有独立序号。准备、有效、收招是可选阶段，技能可有独立条件、延迟和多段效果。ActionSnapshot 只描述有时长的公开阶段，空闲时不持有快照。
- 按服务端游戏 tick 推进，时间窗口左闭右开。先局部选取候选，再按具体动作检查范围、遮挡和关系。以部署代次、动作序号、判定窗口、目标与周期去重。区别命中尝试、实际生效、免疫和其他模组取消。优先使用原版 DamageType、MobEffect 与 Forge 事件。
- 中断先撤销判定和旧回调，再同步新修订。客户端按当前阶段和服务器时钟估算姿态，仅用关键帧播放音效与特效。4.7.4 支持 triggerAnim 与 stopTriggeredAnimation，映射同一意图只用一条触发路径。晚加入不能重播已过去的效果或用过期停止包打断新动作。
- 使用两名客户端，在低帧率、延迟、换维度及重新追踪条件下对比服务器命中日志。若无法定位动画的中间帧，验证分阶段恢复的视觉误差后再决定适配方式。实际角色能力、时长、伤害及状态交互取自已审批原作材料。

参考 [GeckoLib 4.7.4](https://modrinth.com/mod/geckolib/version/DGATwRuj)、[Forge 实体同步](https://docs.minecraftforge.net/en/1.20.1/networking/entities/)。
