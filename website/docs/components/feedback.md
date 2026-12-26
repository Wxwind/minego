# 浮层与状态反馈

同一个 Screen 可以包含多个浮层。确认操作和锚点定位的完整流程见[弹窗与消息](../layers.md)。

[组件总览与导入](../components.md) · [节点通用配置](../nodes.md)

## 根级浮层 · overlay {#overlay}

`Container overlay(Runnable content)`

`content` 构建浮层内容，布局相对于窗口根节点，释放跟随声明它的作用域。用返回的容器设置尺寸和对齐。

```java
Ui.overlay(() -> Ui.badge(() -> Component.literal("录制中")))
    .style(S.width(Length.FILL), S.align(Align.END), S.padding(6));
```

## 对话框 · dialog {#dialog}

`void dialog(Signal<Boolean> open, Runnable content)`

`open` 决定是否打开，`content` 创建居中的模态内容。Esc 会关闭，建议提供可见的关闭按钮。返回值为 `void`，在内容内配置尺寸。

```java
var open = Ui.newSignal(true);
Ui.dialog(open, () -> Ui.button("关闭").onClick(() -> open.set(false)));
```

## 锚点浮窗 · popover {#popover}

`void popover(Node anchor, Signal<Boolean> open, Runnable content)`

`anchor` 必须是当前视图中的节点。`open` 控制显隐，`content` 构建浮窗，点击外部或按 Esc 可以关闭。

```java
var open = Ui.newSignal(false);
var anchor = Ui.button("详情").onClick(() -> open.set(true));
Ui.popover(anchor, open, () -> Ui.text("需要 3 个材料"));
```

## 确认对话框 · alertDialog {#alertdialog}

`void alertDialog(Signal<Boolean> open, String title, String message, Runnable confirm)`

`open` 控制显隐，`title` 与 `message` 为固定字符串。确认先关闭再执行 `confirm`，取消只关闭。

```java
var open = Ui.newSignal(true);
var name = Ui.newSignal("草稿");
Ui.alertDialog(open, "清空", "清空名称？", () -> name.set(""));
```

## 短消息 · toastViewport {#toastviewport}

`ToastViewport toastViewport()`

在稳定的外层创建消息容器。`show(String)` 默认 3000 毫秒，完整重载接受消息、正毫秒数、操作标签和回调。保存返回的 ID 后可调用 `dismiss(id)` 提前移除。

```java
var notices = Ui.toastViewport();
var archived = Ui.newSignal(false);
Ui.button("归档").onClick(() -> {
    archived.set(true);
    notices.show(Component.literal("已归档"), 5000, "撤销", () -> archived.set(false));
});
```

## 进度条 · progressBar {#progressbar}

`Meter progressBar(Supplier<? extends Number> value)`

`value` 返回 0 到 1 的进度，超出范围时截到边界。用 `S.width` 设置长度，`fraction()` 读取当前比例。

```java
var progress = Ui.newSignal(0.65);
Ui.progressBar(progress::get).style(S.width(160));
```

## 数值指示器 · meter {#meter}

`Meter meter(Supplier<? extends Number> value, double lo, double hi)`

`lo` 和 `hi` 指定有限递增范围。`levels` 根据截到范围内的实际数值返回 ARGB 颜色，默认用主题强调色。`fraction()` 返回归一化结果。

```java
var hp = Ui.newSignal(12);
Ui.meter(hp::get, 0, 20).levels(v -> v < 6 ? 0xFFE05252 : 0xFF34A582)
    .style(S.width(120));
```

## 加载指示器 · spinner {#spinner}

`Spinner spinner()`

无需传值，默认尺寸为 14 × 14。用于未知进度的等待过程，用 `show` 控制出现和移除，在旁边标明正在进行的任务。

```java
var loading = Ui.newSignal(true);
Ui.show(loading::get, () -> Ui.row().style(S.gap(4)).children(() -> {
    Ui.spinner(); Ui.text("正在加载图鉴");
}));
```
