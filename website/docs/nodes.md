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

### 悬停延迟与连续提示

通过主题配置等待时间，参数类型为 `java.time.Duration`。键盘聚焦立即显示，按 Esc 关闭当前提示。

| 配置 | 零值（默认） | 正值 | 负值 |
| --- | --- | --- | --- |
| `tooltipDelay` | 等待 600 ms | 等待指定时长 | 立即显示 |
| `tooltipWarm` | 延迟的 2/3，默认 400 ms | 指定连续提示的有效时长 | 每次都按本节点的延迟处理 |

只有实际显示过的提示才会触发连续提示。直接移到下一项，或在提示消失后不超过有效时长时移到下一项，都会立即显示。有效时长取**新目标**的主题。等待期间提前移开不会触发连续提示。每个 UiView 独立计时。禁用的组件也能显示提示。使用 `Ui.themed(signal::get)` 时，等待中的提示会按新主题重新计算延迟，起点仍为进入组件的时刻。

```java
// 放在根节点可统一配置整个界面，也可以只包住一组按钮。
Theme toolbar = Ui.theme().tooltipDelay(Duration.ofMillis(300))
    .tooltipWarm(Duration.ofMillis(500));
Ui.themed(toolbar).children(() -> {
    Ui.button("保存").tooltip(Component.literal("保存当前配置"));
    Ui.button("打开").tooltip(Component.literal("打开配置文件"));
});
```

只修改单个节点时，先取得父主题，再用 `themeScope` 应用局部配置。下例需要导入 `java.time.Duration` 和 `top.wxwind.minego.style.Theme`。

```java
Theme immediate = Ui.theme().tooltipDelay(Duration.ofMillis(-1));
// HELP 是已经加载的 Svg 问号图标
Ui.icon(HELP).style(S.size(14, 14)).themeScope(() -> immediate)
    .tooltip(Component.literal("查看规则说明"));
```

文字过长时用 `tooltipTruncated()` 限制为仅截断时提示。`selectable()` 允许选取文字，`highlightText` 接受单个关键词或提供关键词列表的函数。

```java
Ui.text("北方森林中的橡树").truncateMiddle().style(S.maxWidth(48))
    .selectable().highlightText("森林").tooltipTruncated();
```

## 上下文菜单与菜单按钮

`contextMenu` 注册上下文菜单，`popoverMenu` 是它的别名。`popoverMenuButton` 把点击动作设为在按钮下方打开菜单。`item` 接受标题和操作，`separator()` 分隔条目。单项可设 `disabled(true)` 或 `keepOpen()`。

鼠标按下时展开，移动指针高亮选项。键盘向下或向上打开时分别定位到首项或末项。连续输入字母或数字按前缀定位，间隔超过一秒重新开始，重复同一字母循环选择。左右方向键进入或返回子菜单，Esc 逐层关闭。可用 `node.popoverMenuOpen()` 读取按钮的展开状态。

```java
var open = Ui.newSignal(false);
var pinned = Ui.newSignal(false);
Ui.button("文件").popoverMenuButton(open, Placement.DEFAULT, m -> {
    m.maxWidth(180).itemStyle(S.padding(4));
    m.item("置顶").id("pin").checked(pinned::get).keepOpen()
        .onClick(() -> pinned.set(!pinned.peek()));
    m.separator();
    m.submenu("移动到", sub -> sub.item("归档", () -> Ui.toast("已归档")));
});
```

| 配置 | 用途 |
| --- | --- |
| `style`、`itemStyle`、`separatorStyle`、`maxWidth` | 设置面板、菜单行、分隔线样式和宽度上限 |
| `editItems()` | 为编辑器或可选文本添加适用的编辑命令 |
| `id`、`onHighlight`、`onClick` | 用稳定 ID 在响应式重建后恢复高亮，监听高亮变化与激活 |
| `checked`、`radio` | 传入布尔值或读取函数，显示勾选或单选状态，点击回调负责写入 |
| `icon`、`iconColor`、`danger()` | 设置图标、图标颜色与危险操作样式 |
| `subtitle`、`trailing`、`tooltip`、`shortcut(mods, key)` | 添加副标题、尾部文字、提示和快捷键说明。快捷键需另行注册 |
| `content(c -> ...)` | 自绘菜单行内容，可读取 `c.highlighted().get()` 和 `c.disabled()` |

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

## 自定义提示与菜单

`Ui.tooltipBase(anchor, textSupplier, panel -> ...)` 自行构建提示，文字为空时隐藏。`Ui.setTooltipStyle(...)` 设置当前视图的提示样式。调用 `tooltipAtPointer(Node.Orientation.HORIZONTAL)` 或 `tooltipFollowsPointer(Node.Orientation.VERTICAL)` 可让提示只在一个轴上按指针定位，另一个轴仍按控件边界定位。

`Ui.contextMenuBase(target, open, build)` 可通过信号打开、关闭上下文菜单。菜单内可用 `checkItem`、`radioItem` 绑定选项，`group` 绘制分组标题，`close()` 主动收起。菜单项支持 `style` 和 `disabled`。

使用 `node.scrollIntoView(Align.CENTER, true, Animations.SMOOTH)` 将节点平滑滚动到最近的 ScrollView 中央。第二项传 false 时也会调整更外层的 ScrollView。

## 拖动与朗读

`node.draggable(offset, options)` 接收 `Node.DraggableOptions`。设置 `axis`、`bounds` 和 `rigid` 限制方向和范围。默认允许阻尼越界，松开后回到边界内。设置 `snap` 可根据预计落点选择目标，`animation` 控制回落。用 `dragging`、`shown` 信号跟踪拖动状态和实际显示位置，`onDragEnd` 接收速度，`onSettle` 接收最终位置。

`labelledBy(node)` 引用标签，`positionInSet(2, 5)` 朗读集合中的位置，`keyShortcuts(Component.literal("Ctrl+S"))` 补充快捷键说明。`accessHidden` 隐藏子树的朗读信息。`accessDisabled`、`accessSelected` 和 `accessMixed` 指定语义状态，实际交互仍需单独配置。

## 选择、复制与失焦

`selectable()` 支持跨段拖选和 Ctrl 或 Cmd 加 A、C。右键菜单提供复制与全选。自建菜单可用 `menu.editItems()` 插入编辑命令。打开菜单时保留选区。追加文字会更新跨段选择，替换已经选中的原文会取消选择。

```java
Ui.column().selectable().copyData(parts ->
    String.join("\n\n", parts.stream().map(part -> part.text()).toList())
).children(() -> {
    Ui.text("第一段");
    Ui.text("第二段");
});
```

`part.text()` 已是选中片段。`copyText()` 返回将写入剪贴板的纯文本。调用 `Ui.blur()` 或持有视图时调用 `view.blur()` 可以清空键盘焦点并取消待执行的自动聚焦。窗口失焦会取消未完成的按键、按压和拖动。自定义组合框可用 `activeDescendant(option)` 指定当前朗读项，传 null 恢复，实际输入焦点仍然保留在编辑器。
