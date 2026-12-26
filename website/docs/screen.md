# 界面生命周期

从 [CounterScreen](./getting-started.md) 出发，先决定数据需要保留多久。窗口尺寸变化、切换标签和重新打开界面对状态的影响各不相同。

## 谁负责创建和释放

| 时机 | MineGoScreen 的行为 | 开发者要做的事 |
| --- | --- | --- |
| 初始化 | `init()` 关闭旧视图，通过 `UiView.create(this::view)` 创建新树 | 在 `view()` 内创建控件和绑定 |
| 每帧 | 框架渲染已有节点并处理动画 | 避免在 `render` 里重复建树 |
| 调整 GUI 缩放 | `repositionElements()` 对已有视图重新布局 | 使用可伸缩的尺寸，保留输入和选区 |
| 切换或关闭 Screen | `removed()` 关闭视图并清空引用 | 覆盖该方法时调用 `super.removed()` |

`MineGoScreen` 默认不暂停游戏。它已经转发键盘、鼠标、滚轮和字符输入。自定义按键时，把未消费的事件继续交给父类，保留文本编辑和 Esc 行为。

## 状态放在哪里

- 搜索框内容只需保留到本次关闭，在 `view()` 内调用 `Ui.newSignal("")`。
- 切换标签后仍要保留编辑内容，把信号建在 `tabPanels` 外，传给面板。
- 同一个 Screen 实例重新初始化时仍要保留计数，把 `private final Signal<Integer> count = Ui.newSignal(0);` 放到类字段，移除 `view()` 中的同名变量。
- 每次都创建新 Screen 时，将数据交给客户端模型或配置文件。服务端权威数据由网络同步，UI 只显示客户端持有的值。

## 一次显示几个界面

`Minecraft.setScreen` 替换当前 Screen。需要在背包或图鉴上加确认框时，在当前树内使用 [dialog 或 popover](./layers.md)。需要跳到独立页面时，可以保存上一个 Screen 引用，并在新页面的 `onClose()` 中调用 `minecraft.setScreen(parent)`。返回时原视图可能已经释放，按上面的规则保存草稿。

## 已经继承其他 Screen

Java 不能同时继承两个基类。可以自行持有 `top.wxwind.minego.UiView`，对照 `MineGoScreen` 逐项接入：

1. 初始化时关闭旧实例，调用 `UiView.create(this::view)`，然后 `resize(width, height)`。尺寸使用 GUI 逻辑像素。
2. 依据绘制顺序调用 `render(graphics, mouseX, mouseY, partialTick)`，在屏幕的 `tick()` 中调用 `tick()`。
3. 转发鼠标移动、按下、释放、拖拽、滚动、按键按下和释放、字符输入。对于返回布尔值的事件，已经消费就停止分发，避免底层槽位也响应点击。
4. 重排时更新尺寸，移除时调用 `close()` 并清空引用。由你决定原版控件与 MineGo UI 控件的焦点和事件优先级。
