# 测试策略

测试分 **L1 单元测试 / L2 GameTest / L3 客户端测试** 三层。
凡是需要真实 `ItemStack`、世界或玩家才能验证的行为一律下沉到 L2，L1 只放纯逻辑与组件。

## 分层

| 层                | 位置                                        | 内容                                                                                | 运行方式                                                     |
|-------------------|-------------------------------------------|-----------------------------------------------------------------------------------|----------------------------------------------------------|
| L1 单元测试       | `src/test/java/feca/test/**`              | 纯逻辑与组件：选项枚举、配置 codec、分页、维度容器、表达式解析、AABB 表、库存持久化等                                | `./gradlew test`，fabric-loader-junit 启动 Knot，无需世界        |
| L2 GameTest       | `src/gametest/java/feca/test/gametest/**` | 规则实现的世界行为：桶交互、击杀掉落、骨粉催熟、海龟蛋孵化、冻结区判定、`ItemStack` 与配方表相关组件                    | `./gradlew runGameTest`（`check` / `build` 已包含）             |
| L3 客户端          | `src/clientTest/**`                       | 客户端渲染器、客户端网络入口、Litematica 兼容层                                                   | 尚未建立，见文末「已知限制 / 待补」                                  |

L2 由 loom 的 `fabricApi.configureTests { }` 自动创建测试源集与运行任务（测试 mod id `feca-test`，
入口点 `fabric-gametest`，声明在 [src/gametest/resources/fabric.mod.json](../../src/gametest/resources/fabric.mod.json)）。
GameTest 使用 Fabric 自带的 8×8×8 空结构，坐标为相对坐标；
断言失败抛 `helper.assertionException(...)`，成功调用 `helper.succeed()`。

> 每次运行报告的用例数 = FeCA 的 `@GameTest` 数 + 1，多的那个是原版的
> `minecraft:always_pass`（`BuiltinTestFunctions.ALWAYS_PASS`），用于验证测试框架本身可用。

## 测试环境

`./gradlew test` 由 **fabric-loader-junit** 启动 Knot：测试 JVM 里有真实 `FabricLoader`，
因此构造期依赖 loader 的类（`FeCA`、`CommandObserverFreezeAreas`、`InfinityInventory`、`RuleTranslator`）
也能在 L1 直接初始化。L1 使用 Minecraft 类时还需引导内置注册表：

```java
@BeforeAll
static void bootstrap() {
    GameBootstrap.ensure();   // SharedConstants.tryDetectVersion() + Bootstrap.bootStrap()
}
```

> 26.2 起物品组件在**世界加载**时才绑定（`DataComponentInitializers`），
> 因此 `new ItemStack(...)` 在 L1 会抛 `Components not bound yet`。
> 组件层要么只测纯 NBT（如 `LargeBucket` 的 `CompoundTag` 版本），要么放到 L2。

### 规则开关的临时改写

规则字段是可变的 carpet 静态字段，测试需要临时改值再还原。**不要按规则名反射**：
一律直接写 `Rules.<分组>.<规则>`，字段被改名或换分组时编译期就会报错。
两个源集不共享类路径，因此各有一份工具：

| 源集  | 工具                                                       | 用法                                                                              |
|------|----------------------------------------------------------|---------------------------------------------------------------------------------|
| L1   | `feca.test.support.RuleSwap`                              | `try (var ignored = RuleSwap.of(() -> Rules.Block.hardTurtleEgg, v -> Rules.Block.hardTurtleEgg = v, true))` |
| L2   | `feca.test.gametest.common.RuleSwap` / `common.TestRules`  | `try (var ignored = TestRules.LARGE_BUCKET.apply(true))`                          |

`TestRules` 集中登记了 GameTest 用到的全部规则读写函数对，改的是哪条规则在那一处一眼可见。

## 用例清单

### L1：146 个用例 / 24 个测试类

| 分类            | 测试类                                                                                                                          |
|----------------|--------------------------------------------------------------------------------------------------------------------------------|
| 命令行参数       | `IntegerExpressionParserTest`                                                                                                   |
| 规则实现         | `InfinityInventoryCraftRecursionDepthTest`、`LargeBucketContentTest`（内容量 NBT）                                                |
| 规则选项         | `CommandPermissionOptionsTest`（持久化字符串）、`UndyingEntityOptionsTest`（伤害白名单语义）                                              |
| 无限库存         | `InfinityInventoryStorageTest`、`InfinityInventoryItemSequenceTest`、`PlayerSyncStateTest`、`SyncRevisionTrackerTest`              |
| 冻结区域         | `NameableAABBMapTest`、`OverlayShapeDeltaTest`、`OverlayEdgesTest`                                                               |
| 配方             | `FeCARecipeManagerTest`（注册 / 启停幂等）、`ReverseWoolCraftingTest`（16 色配方齐全）                                                |
| 通用工具         | `ConfigCodecsTest`、`DimensionMapTest`、`DimensionMapVersionedEntryTest`、`ChatPaginatorTest`、`CompareUtilsTest`、`PhysUtilsTest`、`ColorCollectionUtilsTest`、`GameTimeTest`、`EndServerTickTaskQueueTest`、`LazyTest` |

### L2：44 个 `@GameTest` / 11 个测试类

| 测试类                                       | 用例数 | 覆盖                                                                                    |
|--------------------------------------------|------|----------------------------------------------------------------------------------------|
| `InfinityInventoryGameTests`               | 16   | `push(ItemStack)`、增量推送、潜影盒拆包、轻松放置取物、拾取入库存的容器纯度判定、网络 payload、变体条目、菜单渲染与取出  |
| `InfinityInventoryCraftRecursionGameTests`  | 8    | 递归估算吃到中间产物、递归次数截断、环状配方不死循环、递归执行先补中间产物、潜影盒槽递归、规则注册护栏           |
| `RecipeRemainderGameTests`                 | 6    | 有序 / 无序配方的合成剩余物、催化剂归配方实例所有、自定义 `Remainder`                                    |
| `ObserverFreezeAreasOverlayGameTests`      | 3    | RRK 形状注册 / 隐藏后移除 / 订阅门控                                                              |
| `LargeBucketGameTests`                     | 2    | `ItemStack` 上的内容量往返、真实放水一次内容量 2→1 且规则关闭时不接管                                  |
| `ObserverFreezeAreasGameTests`             | 2    | 区域内冻结 / 移除后不冻结、规则关闭不生效                                                              |
| `RipenableCactusGameTests`                 | 2    | 可催熟 + 长高一格、到顶不可催熟                                                                 |
| `RipenableSugarcaneGameTests`              | 2    | 同上                                                                                     |
| `CollectibleSpawnEggGameTests`             | 1    | 精准采集击杀掉刷怪蛋、规则关闭不掉                                                                    |
| `ForceTurtleEggHatchingGameTests`          | 1    | 金胡萝卜右键海龟蛋孵化并消耗 1 个                                                                  |
| `FeCARecipeGameTests`                      | 1    | 真实 `RecipeManager` 配方表：注册即可匹配、禁用后不可匹配、重新启用后恢复                                  |

## 编写约定

- **不按规则名反射**，规则字段一律直接引用 `Rules.<分组>.<规则>`。
- **不测三方库**：包装性质的转发方法（如 `ColorCollectionUtils.iterable` 之于 `ColorCollection`、
  `GameTime.add` 之于 `addTicks`）不再单独设用例，其正确性由原版 / 上游负责。
- **不写既定行为测试**：改值后断言"值确实变了"、`Arrays.asList(A, B, C) == values()` 这类复述实现的用例直接不写。
  只保留真正的契约：持久化字符串、跨版本数据格式、缓存失效语义、白名单边界等。
- `@DisplayName` 用中文短句，说明"这条用例守住什么"；断言消息写清失败时的实际值。

## 已知限制 / 待补

- L3 客户端测试（`src/clientTest/**`）尚未建立：`InfinityInventoryClientNetworking`、
  Litematica 兼容层（`LitematicaCompat` / `LitematicaStorageCache` / `mixin/*`）目前只能人工验证。
- 需要**真实玩家连接**的规则只能人工验证或后续接客户端 GameTest：`activeMending`（经验修补按刻结算）、
  `commandHome`（传送倒计时）、`commandVillagerTradableItem`（需真实村民交易流程）。
  （`infinityInventoryMenu` 已用 mock 玩家覆盖「构建菜单 → 渲染条目（含组件变体） → 取出保留组件」，
  见 `menuRendersAndTakesComponentVariants`。）
- `undyingFakePlayer` 依赖 carpet 假人（需先 `/player <name> spawn`，且涉及玩家档案网络请求），CI 上不稳定，暂不纳入。
- `fakeBrittleIce` 依赖 Fabric `FluidFlowEvents` 的真实水流事件，需要用流水 + 刻延迟模拟（暂未覆盖）。
- `hardTurtleEgg` 的核心在 `TurtleEggBlock#destroyEgg`（protected），需要踩踏实体触发（暂未覆盖）。
- 世界配置持久化（`FeCA.CONFIG`）自 API 改为 `load(MinecraftServer)` / `save(MinecraftServer)` 后，
  文件落点由服务端世界根目录决定，L1 无法直接驱动，暂由人工验证；如需覆盖应新增 L2 用例。
- `ItemStack` 组件在 L1 仍不可构造（世界加载期才绑定），相关逻辑一律走 L2。

## CI

`.github/workflows/build.yml` 在 push / PR 上分三个 job：

- `build`（`./gradlew assemble`，只编译打包）先串行跑；
- 通过后 `test`（`./gradlew test`，L1 单元测试）与 `gametest`（`./gradlew runGameTest`，L2 GameTest）并行执行，
  二者均 `needs: build`。编译不过时两个测试 job 直接不启动，节省 runner；
- 各自上传构建产物 / 测试报告 / GameTest 日志。
