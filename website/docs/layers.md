# 弹窗与消息

在当前 Screen 上确认操作、解释按钮或显示短消息时，保留原来的界面树。用信号控制弹窗开关，让按钮回调只修改状态。

## 确认后重置

```java
var count = Ui.newSignal(12);
var open = Ui.newSignal(false);
var notices = Ui.toastViewport();
Ui.column().style(S.gap(6)).children(() -> {
    Ui.textf("计数 %d", count);
    Ui.button("重置").onClick(() -> open.set(true));
});
Ui.alertDialog(open, "重置计数", "确定要清零吗？", () -> {
    count.set(0);
    notices.show("计数已重置");
});
```

取消只关闭弹窗。确认会先把 `open` 设为 `false`，再执行回调。`toastViewport` 建在弹窗外，关闭弹窗后仍能显示消息。`show(String)` 默认显示 4 秒，返回的 ID 可交给 `dismiss(id)` 提前关闭。

## 在按钮旁展开说明

```java
var open = Ui.newSignal(false);
var anchor = Ui.button("帮助").onClick(() -> open.update(v -> !v));
Ui.popover(anchor, open, () -> {
    Ui.text("按名称筛选条目");
    Ui.button("知道了").onClick(() -> open.set(false));
});
```

| 需求 | 选择 |
| --- | --- |
| 悬停显示一句提示 | 节点的 `tooltip(Component)` |
| 依附触发按钮显示更多内容 | `Ui.popover(anchor, open, content)` |
| 自定义输入和操作区 | `Ui.dialog(open, content)`，由自己的按钮关闭 |
| 自行定位浮层 | `Ui.overlay(content)`，按根窗口布局，生命周期归声明它的作用域 |

如果页面切换时提示也消失，检查它是否创建在一个已经退出的 `show` 或 `dynamicOn` 分支里。
