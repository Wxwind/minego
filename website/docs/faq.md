# 常见问题

## 已安装 MineGo UI，为什么没有快捷键？

MineGo UI 提供 UI 组件。要打开使用它的 Mod 的界面，请查看该 Mod 的按键设置。`/minego_demo` 仅在开发者加入[示例命令类](./getting-started.md)后可用。

## Gradle 找不到依赖怎么办？

先确认使用了[安装页](./installation.md)中的哪一种来源。Modrinth 的 `PROJECT_ID` 与 `VERSION_ID` 需要替换。使用本地 JAR 时核对文件名和路径。组合构建时，`minegoDir` 应指向包含 `settings.gradle` 的 MineGo UI 根目录。若出现重复的 `minego_ui`，检查开发实例 `run/mods` 和 Gradle 是否同时加载了它。

## 专用服务器启动时报客户端类缺失？

检查堆栈中第一个属于你 Mod 的类。避免在公共入口的静态字段、构造函数和公共事件订阅中初始化 `Minecraft` 或 `MineGoScreen`。使用 `Dist.CLIENT` 限制客户端订阅类。依赖声明的 `side` 不会自动隔离 Java 类加载。

## 命令不出现或界面立即消失？

检查 `@EventBusSubscriber` 的 `modid` 是否与自己的 Mod ID 一致，并确认在客户端进入世界后测试。命令中用 `client.tell` 排队打开 Screen。若刚打开又消失，检查后续是否有其他代码调用 `setScreen`。

## 修改值后界面不更新？

- 把 `Ui.textf("%d", count.get())` 改成 `Ui.textf("%d", count)`，保留可追踪的读取。
- 把普通 `if` 改为 `Ui.show`，让条件变化能切换节点。
- 更新集合时创建新值，检查列表键是否重复。
- 遇到 `UI signals must be mutated on the Minecraft client thread` 时，按[线程说明](./reactivity.md)切回客户端。

## 输入框失去焦点或内容重置？

检查是否在每帧重新创建视图，或用 `dynamic` 包裹了整个表单并在构建时读取输入值。把动态范围缩小到发生结构变化的部分，输入框绑定的信号保留在稳定的父作用域。

## 如何排查布局问题？

在 `MineGoScreen` 的调试断点中，等界面完成首次布局后，求值 `top.wxwind.minego.debug.UiInspector.describe(ui().root())` 查看节点树。`UiInspector.stats(ui().root())` 可查看节点总量、脏节点和动画节点数。若窗口缩小时内容被裁掉，先检查固定宽高，再检查滚动视口的高度。
