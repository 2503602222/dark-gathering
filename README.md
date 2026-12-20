# Dark Gathering · 黑暗集会

V1.0.3 实机验收候选。安装单个 dark_gathering 模组，替换旧 JAR。升级前备份完整存档。本版开放邪经文大僧正、熊头玩偶、封印笼和战斗测试。尚未开放首次遭遇与收服。

在测试存档使用 `/dg kit`。每个存档每种毕业生仅一个，玩家可以交换有效玩偶。黑手排除所有玩家，诵经仍会伤害释放者。参阅[玩法与指令](docs/DOLL_CAGE_V1.md)及[旧档迁移说明](docs/SEALING.md)。

## 本地构建

使用 JDK 17，Minecraft 1.20.1，Forge 47.3.0。Gradle Wrapper 8.8 会下载 ForgeGradle 6.0.36 和 GeckoLib Forge 4.8.6。无需全局 Gradle。首次构建需联网解析 Forge、Minecraft、Maven Central 与 GeckoLib Cloudsmith 仓库。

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

