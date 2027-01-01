# 浮层与状态反馈

同一个 Screen 可以包含多个浮层。确认操作和锚点定位的完整流程见[弹窗与消息](../layers.md)。

[组件总览与导入](../components.md) · [节点通用配置](../nodes.md)

## 根级浮层 · overlay {#overlay}

`Container overlay(Runnable content)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `content` | `Runnable` | 必填 | 构建位于普通内容之上的浮层 |

`content` 构建浮层内容，布局相对于窗口根节点，释放跟随声明它的作用域。用返回的容器设置尺寸和对齐。

```java
Ui.overlay(() -> Ui.badge(() -> Component.literal("录制中")))
    .style(S.width(Length.FILL), S.align(Align.END), S.padding(6));
```

## 对话框 · dialog {#dialog}

`void dialog(Signal<Boolean> open, Runnable content)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `open` | `Signal<Boolean>` | 必填 | 绑定可见性，关闭时写回 false |
| `content` | `Runnable / Consumer<Container>` | 必填 | 构建对话框内容，也可接收面板容器设置样式 |

`open` 决定是否打开，`content` 创建居中的模态内容。Esc 或点击遮罩会关闭，建议提供可见的关闭按钮。用 `Ui.dialog(open, panel -> ...)` 设置面板尺寸。需要自行绘制遮罩、面板时，使用 `Ui.dialogBase(open, (back, panel) -> ...)`。

编辑某个对象时可用 `Ui.dialogFor(item, (value, panel) -> ...)`。信号变为非空时创建内容，切换对象会重建，关闭会把信号重置为 `null`。

```java
var open = Ui.newSignal(true);
Ui.dialog(open, () -> Ui.button("关闭").onClick(() -> open.set(false)));
```

## 锚点浮窗 · popover {#popover}

`void popover(Node anchor, Signal<Boolean> open, Runnable content)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `anchor` | `Node` | 必填 | 作为定位参考的节点 |
| `open` | `Signal<Boolean>` | 必填 | 绑定可见性 |
| `content` | `Runnable / Consumer<Container>` | 必填 | 构建浮窗内容，可接收面板容器 |
| `placement` | `Placement` | Placement.DEFAULT | 指定弹出方向与避让策略 |
| `placement.side` | `Placement.Side` | BOTTOM | 优先弹出的方向，空间不足时尝试翻转 |
| `placement.align` | `Align` | START | 沿锚点边缘对齐，支持双向布局 |
| `placement.offset` | `float` | 4 | 到锚点的距离 |
| `placement.edgeMargin` | `float` | 4 | 到窗口边缘的距离，负值允许贴边 |
| `placement.matchWidth` | `boolean` | false | 匹配锚点宽度 |
| `placement.swallowOutside` | `boolean` | false | 关闭浮窗时消费外部点击 |

`anchor` 必须是当前视图中的节点。`open` 控制显隐，`content` 构建浮窗，点击外部或按 Esc 可以关闭。

```java
var open = Ui.newSignal(false);
var anchor = Ui.button("详情").onClick(() -> open.set(true));
Ui.popover(anchor, open, () -> Ui.text("需要 3 个材料"));
```

用 `Ui.popover(anchor, open, placement, panel -> ...)` 配置位置。`popoverBase` 接受同样的参数，面板样式由调用方提供。

`Placement.DEFAULT` 等价于 `new Placement(Placement.Side.BOTTOM, Align.START, 4, 4, false, false)`。

## 确认对话框 · alertDialog {#alertdialog}

`void alertDialog(Signal<Boolean> open, String title, String message, Runnable confirm)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `open` | `Signal<Boolean>` | 必填 | 绑定对话框可见性 |
| `title` | `String / Supplier<Component>` | 必填 | 标题文字 |
| `message` | `String / Supplier<Component>` | 必填 | 正文说明 |
| `confirm` | `Runnable` | 简单重载 | 确认时执行的操作 |
| `buttons` | `AlertButton...` | 多按钮重载 | 自定义操作按钮及回调 |

`open` 控制显隐，`title` 与 `message` 为固定字符串。确认先关闭再执行 `confirm`，取消只关闭。

```java
var open = Ui.newSignal(true);
var name = Ui.newSignal("草稿");
Ui.alertDialog(open, "清空", "清空名称？", () -> name.set(""));
```

自定义按钮时，标题和说明也可传入 `Supplier<Component>`。按钮依次传入标签、是否为破坏性操作和回调。最后一个非破坏性按钮默认获得焦点，如果全部具有破坏性则焦点落在面板上。Esc 关闭，点击遮罩不会关闭。

```java
Ui.alertDialog(open, "删除草稿", "删除后无法恢复",
    new Ui.AlertButton("取消", false, null),
    new Ui.AlertButton("删除", true, () -> name.set("")));
```

## 短消息 · toastViewport {#toastviewport}

`ToastViewport toastViewport()`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `show` | `String` | 按需调用 | 显示一条持续 4 秒的消息并返回编号 |
| `show(message, millis, label, action)` | `Component, long, String, Runnable` | 按需调用 | 指定内容、毫秒时长、操作文字和回调 |
| `add` | `ToastViewport.Toast` | 按需调用 | 提交带 ID、标题、描述和操作的消息 |
| `toast.timeout` | `long` | 0 对应 4 秒 | 负数保留至手动关闭，正数为毫秒 |
| `dismiss` | `long / String` | 按需调用 | 通过编号或 ID 移除消息 |

在稳定的外层创建消息容器。`show(String)` 默认 4000 毫秒，完整重载接受消息、毫秒数、操作标签和回调。0 使用默认时长，负数常驻。仅显示最近三条。`show` 以消息正文为 ID，相同 ID 在原位置更新并重新计时。悬停或焦点位于消息内时暂停计时。保存返回的 ID 后可调用 `dismiss(id)` 提前移除。

```java
var notices = Ui.toastViewport();
var archived = Ui.newSignal(false);
Ui.button("归档").onClick(() -> {
    archived.set(true);
    notices.show(Component.literal("已归档"), 5000, "撤销", () -> archived.set(false));
});
```

也可在事件中调用 `Ui.toast("已保存")` 或 `Ui.toastAction("已归档", "撤销", undo)`，后者默认显示 8 秒。需要单独控制更新时使用稳定的字符串 ID。

```java
Ui.addToast(new ToastViewport.Toast("sync", "正在同步"));
Ui.addToast(new ToastViewport.Toast("sync", Component.literal("已完成"),
    Component.literal("3 个文件"), "success", 4000, null, null, null));
```

完整构造参数依次为 ID、标题、说明、类型、毫秒数、操作标签、操作回调和关闭回调。`Ui.closeToast(id)` 移除指定消息，空字符串移除全部。点击操作按钮先关闭再执行操作，原位更新不会触发旧消息的关闭回调。

每个视图复用首次创建的容器。自定义外观时，先调用 `Ui.toastViewportBase(parts -> ...)`，通过 `parts.root()` 配置行样式，`id()` 和 `toast()` 读取内容，`actionButton()` 和 `closeButton()` 创建已绑定行为的按钮，`dismiss()` 主动关闭。

## 进度条 · progressBar {#progressbar}

`Meter progressBar(Supplier<? extends Number> value)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Supplier<? extends Number>` | 必填 | 持续读取当前进度，按 0 到 1 显示 |
| `levels` | `DoubleFunction<Integer>` | 主题配色 | 按数值返回 ARGB 颜色 |
| `fraction()` | 无参数 | 只读 | 读取换算后的进度比例 |

`value` 返回 0 到 1 的进度，超出范围时截到边界。用 `S.width` 设置长度，`fraction()` 读取当前比例。

```java
var progress = Ui.newSignal(0.65);
Ui.progressBar(progress::get).style(S.width(160));
```

## 数值指示器 · meter {#meter}

`Meter meter(Supplier<? extends Number> value, double lo, double hi)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Supplier<? extends Number>` | 必填 | 持续读取当前数值 |
| `lo` | `double` | 必填 | 范围下界 |
| `hi` | `double` | 必填 | 范围上界 |
| `levels` | `DoubleFunction<Integer>` | 主题配色 | 按数值返回 ARGB 颜色 |
| `fraction()` | 无参数 | 只读 | 读取换算后的进度比例 |

`lo` 和 `hi` 指定有限递增范围。`levels` 根据截到范围内的实际数值返回 ARGB 颜色，默认用主题强调色。`fraction()` 返回归一化结果。

```java
var hp = Ui.newSignal(12);
Ui.meter(hp::get, 0, 20).levels(v -> v < 6 ? 0xFFE05252 : 0xFF34A582)
    .style(S.width(120));
```

## 加载指示器 · spinner {#spinner}

`Spinner spinner()`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `S.size` | `float, float` | 组件尺寸 | 指定加载指示器的布局区域 |
| `Ui.show` | `Supplier<Boolean>, Runnable` | 直接显示 | 按加载状态创建或移除指示器 |

无需传值，默认尺寸为 14 × 14。用于未知进度的等待过程，用 `show` 控制出现和移除，在旁边标明正在进行的任务。

```java
var loading = Ui.newSignal(true);
Ui.show(loading::get, () -> Ui.row().style(S.gap(4)).children(() -> {
    Ui.spinner(); Ui.text("正在加载图鉴");
}));
```
