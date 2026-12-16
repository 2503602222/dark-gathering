# Dark Gathering · 黑暗集会
> 第二阶段开发中，已暂停。见 [进度、验证边界与继续步骤](docs/TESTING.md)。

基于《黑暗集会》漫画的独立 Minecraft Forge 内容模组。**当前是工程底座，尚未加入可玩的毕业生、战斗或封印物。** 项目不绑定整合包，不依赖其他大型内容模组。

首个可玩目标是让同一位毕业生走完遭遇、战斗、按原作封印、携带、释放、再次战斗和战败回容器的流程。

## 本地构建

使用 JDK 17，Minecraft 1.20.1，Forge 47.3.0。Gradle Wrapper 8.8 会下载 ForgeGradle 6.0.36 和 GeckoLib Forge 4.7.4。无需全局 Gradle。首次构建需联网解析 Forge、Minecraft、Maven Central 与 GeckoLib Cloudsmith 仓库。

```sh
java -version
./gradlew --version
./gradlew clean build
./gradlew runGameTestServer
```

Windows 使用 gradlew.bat。build 会编译测试夹具、执行 JUnit 并重混淆模组。单元测试报告位于 build/reports/tests/test/index.html。GameTest 是单独的无图形服务端加载测试，检查实际通过数。产物在 build/libs/，不包含 GeckoLib，实际使用时两端均需安装匹配的 Forge 和 GeckoLib。

开发客户端用 ./gradlew runClient。普通开发服务端用 ./gradlew runServer，启动前请由使用者自行审阅适用的 Minecraft 服务条款。开发运行目录相互隔离，不能作为正式世界使用。

## 阅读顺序

1. [产品目标与原作依据](docs/PROJECT.md)
2. [工程架构、网络与新增内容](docs/ARCHITECTURE.md)
3. [封印、持有和生命周期](docs/SEALING.md)
4. [战斗与 Blockbench / GeckoLib 工作流](docs/ANIMATION.md)
5. [里程碑与验收](docs/ROADMAP.md)

仓库尚未指定开放源代码许可。Forge 元数据暂用 All Rights Reserved。原作相关权利归各自权利人。
