# 节点通用配置与交互

[组件总览](./components.md)中返回 `Node` 或其子类的组件都可以使用节点配置。`dialog` 等返回 `void` 的入口需要在内容回调里配置具体节点。

## 样式和可用状态

| 配置 | 用法 |
| --- | --- |
| `style(S.width(120), S.padding(4))` | 直接指定[样式与尺寸](./layout.md) |
| `style(() -> S.of(...))` | 依赖信号重新计算样式 |
| `themedStyle(t -> S.of(...))` | 从当前主题取得颜色和间距 |
| `disabled(true)` 或 `disabled(条件)` | 禁止用户操作，保留可见内容 |
| `hidden(true)` 或 `visible(条件)` | 保留节点，控制是否可见。需要销毁分支时使用 [`Ui.show`](./flow.md#show) |
| `invalid(条件)`、`errorMessage(节点)` | 标记无效并关联错误说明，配合 `form.submit()` |
| `label(Component)`、`description(Component)` | 补充可访问名称和说明 |
| `autoFocus()`、`tabStop(false)` | 请求自动焦点或从 Tab 顺序中移除 |
| `focusRingColor(argb)`、`focusRingOffset(offset)` | 设置焦点环颜色和偏移 |

## 事件

`onClick` 响应激活，`onChange` 接收控件发出的值变化通知。若要观察所有信号写入造成的变化，包括程序更新，请使用 [Ui.watch](./reactivity.md)。

| 回调 | 参数和返回值 |
| --- | --- |
| `onFocus`、`onHover`、`onPress` | 接收是否聚焦、悬停、按下的布尔值 |
| `onPointerMove` | 接收两个浮点坐标 |
| `onPointer` | 接收指针事件，可检查 `kind()` 与 `button()` |
| `onKey`、`onKeyUp`、`onScroll` | 接收事件，返回 `true` 表示消费 |
| `onShortcut(modifiers, key, action)` | 依次传修饰位、键码和动作 |

## 工具提示

`tooltip` 接收文本组件或返回组件的函数。默认位于节点上方、居中、间距 6。`tooltipPlacement` 的三项依次是方位、对齐和偏移。`tooltipAtPointer()` 在指针位置显示，`tooltipFollowsPointer()` 持续跟随指针。

```java
Ui.button("提交").disabled(true)
    .tooltip(Component.literal("请先选择角色"))
    .tooltipPlacement(top.wxwind.minego.node.Tooltip.Side.BOTTOM, Align.CENTER, 4);
```

文字过长时用 `tooltipTruncated()` 限制为仅截断时提示。`selectable()` 允许选取文字，`highlightText` 接受单个关键词或提供关键词列表的函数。

```java
Ui.text("北方森林中的橡树").truncateMiddle().style(S.maxWidth(48))
    .selectable().highlightText("森林").tooltipTruncated();
```

## 上下文菜单与菜单按钮

`contextMenu` 注册上下文菜单，`popoverMenu` 是它的别名。`popoverMenuButton` 把点击动作设为在按钮下方打开菜单。`item` 接受标题和操作，`separator()` 分隔条目。单项可设 `disabled(true)` 或 `keepOpen()`。

```java
var pinned = Ui.newSignal(false);
Ui.column().children(() -> {
    Ui.text("笔记").contextMenu(menu -> {
        menu.item("置顶", () -> pinned.set(true)).disabled(pinned.peek());
        menu.separator();
        menu.item("取消置顶", () -> pinned.set(false)).disabled(!pinned.peek());
    });
    Ui.button("更多").popoverMenuButton(menu ->
        menu.item("切换置顶", () -> pinned.update(v -> !v)).keepOpen());
    Ui.show(pinned::get, () -> Ui.text("已置顶"));
});
```

## 拖动与数据投放

`draggable(offset)` 将拖动位移写入 `Signal<Point>`，默认双轴。完整重载可指定方向、限制矩形和吸附函数。数据投放使用 `drag(value)` 或 `dragFrom(supplier)`，接收端按类型注册 `onDrop`，参数为数据和落点。

```java
var picked = Ui.newSignal("尚未选择");
Ui.row().style(S.gap(8)).children(() -> {
    Ui.text("橡树").drag("橡树");
    Ui.box().style(S.size(100, 32), S.background(0xFF334155))
        .onDrop(String.class, (name, point) -> picked.set(name))
        .children(() -> Ui.textf("%s", picked));
});
```
