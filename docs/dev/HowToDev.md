# How To Dev

本文档简单解释如何进行开发及部分项目规范。  
本文档假设读者具有 java 和 fabric mod 开发经验。

## 添加新规则

FeCA 是规则驱动的模组，任何功能都需要启用对应的规则来激活。
在默认情况下，规则逻辑是被禁用的(即不修改原版行为)。

想要添加规则，需要在 [Rules](../../src/main/java/feca/rule/Rules.java) 的对应分组添加一个 static 字段。
字段的类型就是规则的选项类型，字段名也会被 carpet 解析为规则名(详见 carpet)。  
如果需要字段被当作规则名，则需要为其添加 `Rule` 注解，carpet 只将使用此注解的字段当作规则解析。  

FeCA 为了处理 java 的类懒初始化问题，设计了 `RuleImpl` 机制：  
对于需要 static 行为(或规则与实现类映射)的规则，可以使用 `RuleImplBy` 注解。

### RuleImpl

`RuleImplBy` 注解需要为规则指定实现类，
在 FeCA 约定中，规则的实现类**必须**与规则同名(规则为`小驼峰命名法`，实现类为`大驼峰命名法`)。  
如，规则 `newRule` 的实现类必须名为 `NewRule`。

对于规则实现类，还有如下约定：

- 位于 [function](../../src/main/java/feca/function) 的对应分组包下
- 实现了接口 [RuleImpl](../../src/main/java/feca/rule/util/RuleImpl.java) (这只是一个契约接口，无实际内容)

对于规则实现类，会在模组初始化时被强制加载，所以它的 static 字段被保证初始化。

### 规则配件

#### i18n

添加一条新的规则后，模组还不能正常允许，需要前往 [lang](../../src/main/resources/assets/feca/lang) 添加规则的 i18n 字段。  
必须的字段分别为:

- `carpet.rule.{RULE_NAME}.name`: 规则名
- `carpet.rule.{RULE_NAME}.desc`: 规则简要解释

还可以存在 `carpet.rule.{RULE_NAME}.extra.{LINE_NUMBER}` 字段，
这是规则的详细解释 *(LINE_NUMBER 是从 1 开始的整数行号)*。

#### 文档

添加一条规则后，好的习惯是在 [Rules](../Rules.md) 添加对应文档。

## Mixin 规范

FeCA 追求尽可能少的在 mixin 内添加内容，
所以大部分代码内容都会实现在 RuleImpl 类内，mixin 类仅进行调用。

对于必须在 mixin 内完成的内容(如添加字段等)，一般按服务规则进行分块。

对于 Mixin 类的命名，FeCA 要求必须采用 `{TARGET_CLASS}Mixin`；  
对于明确服务于某一规则的 Mixin，要求采用 `{RULE_NAME}_{TARGET_CLASS}Mixin`，并放在对应规则分组的子包下。

### Mixin方法命名

FeCA 不鼓励社区常用的 `{MOD_ID}${FUNCTION_NAME}` 命名:

- 对于 `@Inject` 等，其名称永远不会与其它模组冲突。
- 对于 `@Shadow` / 自定义字段 等，使用 `@Unique` 是更优的方案。

所以，除非必须(鸭子类型接口等)，不要使用此类命名。

## Util 类

FeCA 有多个 util 包，其分类遵循以下规则：

- 对于可能被复用的工具类，存放在 [根util包](../../src/main/java/feca/util) 内。
- 对于不会被跨包复用的工具类，存放在**使用它的包的util子包**下，如 [command-util](../../src/main/java/feca/command/util) 和 [function-util](../../src/main/java/feca/function/util)。

## git

FeCA 使用 **约定式提交规范**。  
FeCA **推荐**相对频繁的提交，并要求每次提交都为单一事件 (如新功能/修改文档等)。
