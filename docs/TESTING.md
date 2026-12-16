# 第二阶段进度与交接 · 暂停开发

基线 044b976，工程版本 0.1.0-SNAPSHOT。本次存档供继续开发，尚未完成第二阶段验收。没有新增正式毕业生、技能、伤害或封印玩法。

## 已写入仓库

- src/devTest 为独立的 dark_gathering_dev 模组，开发运行配置接入客户端、服务端与 GameTest。正式注册表不注册人偶。客户端渲染器只在 Dist.CLIENT 注册。
- 原创测试实体 Relay 使用自身 UUID、Graduate、独立缓存及单一 GeckoLib 控制器。服务端同步移动标记、动作序号与起始 tick；signal 持续 60 tick，停止需匹配序号。动作优先，结束后根据移动状态选择 walk 或 idle。重追踪时尝试用游戏时间恢复播放位置，效果仍待实机核对。
- 通过 Chromium 中的 Blockbench Web 5.2.4 编辑器接口与 GeckoLib Models & Animations 4.2.5 插件自动创建、导出。源文件为 dev-assets/blockbench/relay.bbmodel，运行资源在 src/devTest/resources/assets/dark_gathering_dev。7 根骨骼、22 个立方体、128×128 PNG，idle 和 walk 循环，signal 单次展开双臂。已核对源文件内嵌贴图与 PNG 字节一致。
- ActionSnapshot 增加非负起始时间检查。已编写时间边界、资源一致性、实体动作生命周期测试及 verifyMainJar 检查任务。

## 已观察到的结果

开发源集曾编译通过。首次客户端因 TextureManagerMixin 的 SRG 名称无法解析而退出，加入 ForgeGradle 生成的 refmap 映射配置后，实际客户端进入主菜单。首次启动曾提示 devTest 缺少资源包元数据，已补 pack.mcmeta，尚未复测修复效果。独立开发服曾启动到 Done，未观察到客户端类导致的启动崩溃。该测试使用仅监听本机的离线开发身份，不验证在线认证。运行目录、EULA 和测试服配置均未入库。

## 尚未验收及恢复顺序

1. 最新提交未跑完整构建。先用 JDK 17 执行 ./gradlew --no-daemon clean build 和 ./gradlew --no-daemon runGameTestServer，记录 JUnit 与 GameTest 实际结果。用 jar tf build/libs/dark-gathering-0.1.0-SNAPSHOT.jar 和解压后的 mods.toml 复核没有开发入口、渲染器、资源、测试类或反向依赖。
2. 重新运行 ./gradlew runServer 与 ./gradlew runClient。可分别设置 -PdevPlayer=RelayA 和 -PdevPlayer=RelayB 隔离运行目录，用 -PdevServer=主机:端口 请求直连；若停留在菜单则手动连接。不得将离线测试服暴露到公网。
3. 在测试世界用有权限的账号执行下列命令。stop 的数字改为 status 返回的当前序号。另测旧序号不能取消新动作。

       /summon dark_gathering_dev:relay ~ ~ ~
       /relay @e[type=dark_gathering_dev:relay,limit=1,sort=nearest] status
       /relay @e[type=dark_gathering_dev:relay,limit=1,sort=nearest] roam
       /relay @e[type=dark_gathering_dev:relay,limit=1,sort=nearest] stay
       /relay @e[type=dark_gathering_dev:relay,limit=1,sort=nearest] come
       /relay @e[type=dark_gathering_dev:relay,limit=1,sort=nearest] signal
       /relay @e[type=dark_gathering_dev:relay,limit=1,sort=nearest] stop 1

4. 未完成世界内生成、实际贴图与朝向、行走与停止切换、动作自然结束与中断恢复、双客户端一致性、晚加入、重新追踪、重连及卸载恢复。需保存实机画面和对应服务器状态。当前没有可作为人偶渲染验收依据的截图或录像。
