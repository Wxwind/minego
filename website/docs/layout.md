# 布局与样式

布局以 Minecraft 缩放后的 GUI 像素为单位。先给最外层容器分配可用区域，再用主轴和交叉轴定位子元素。

## 做一个居中的面板

```java
Ui.column().style(S.width(Length.FILL), S.height(Length.FILL),
    S.justify(Justify.CENTER), S.align(Align.CENTER)).children(() -> {
    Ui.column().style(S.width(200), S.padding(10, 12), S.gap(8),
        S.background(0xFFF1F5F3), S.radius(6),
        S.border(1, 0xFFABC5BF)).children(() -> {
        Ui.text("图鉴").style(S.textColor(0xFF153832));
        Ui.grid().style(S.columns(2), S.gap(4)).children(() -> {
            Ui.text("已发现");
            Ui.text("12 / 30");
        });
    });
});
```

| 容器 | 主轴 `S.justify` | 交叉轴 `S.align` |
| --- | --- | --- |
| `Ui.row()` | 水平，例如 `Justify.SPACE_BETWEEN` 分散左右两端 | 垂直，例如 `Align.CENTER` 垂直居中 |
| `Ui.column()` | 垂直 | 水平 |

主轴需要有剩余空间才能看出居中或分散效果。`Length.FILL` 请求填充可用空间。`S.gap` 设置相邻元素间距，`S.padding(10, 12)` 表示上下 10、左右 12。颜色采用 `0xAARRGGBB`，最高字节 `FF` 表示不透明。

## 让样式响应状态

```java
var pinned = Ui.newSignal(false);
Ui.button("置顶").onClick(() -> pinned.update(v -> !v))
    .style(() -> S.of(
        S.background(pinned.get() ? 0xFF167660 : 0xFF334155),
        S.textColor(0xFFFFFFFF),
        S.hover(S.border(1, 0xFF70E5C1)),
        S.pressed(S.opacity(0.8f))));
```

固定样式直接传给 `style`。依赖信号时用 `style(() -> S.of(...))`。鼠标悬停、按下、焦点和禁用状态可分别用 `S.hover`、`S.pressed`、`S.focused` 和 `S.disabled`。要阻止点击，还要设置节点的 `disabled`。

## 选择容器

- 小型等列面板用 `Ui.grid()`，大量固定尺寸条目用 [gridView](./lists.md)。
- 内容可能超高时用 `Ui.scrollView()`，给它明确的高度，让内部内容有滚动空间。
- 在同一区域叠放图像和标记用 `Ui.zStack()`。需要覆盖整个窗口时用 [overlay](./layers.md)。
- [主题配置](./theme.md)支持无参工厂和链式设置。局部统一主题用 `Ui.themed(theme).children(...)`，在子树内通过 `Ui.theme()` 获取当前主题。主题还支持设置[悬停延迟与连续提示](./nodes.md#悬停延迟与连续提示)。

## 为整个界面设置提示时间

将所有内容放在根主题下。下面的按钮首次悬停等待 300 ms，提示消失后 500 ms 内进入另一按钮会立即显示。

```java
import java.time.Duration;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.Ui;
import top.wxwind.minego.style.Theme;

// 在视图构建方法中调用
Theme page = Theme.dark().tooltipDelay(Duration.ofMillis(300))
    .tooltipWarm(Duration.ofMillis(500));
Ui.themed(page).children(() -> {
    Ui.button("保存").tooltip(Component.literal("保存本页"));
    Ui.button("重置").tooltip(Component.literal("恢复默认设置"));
});
```

只想改变一组组件时，把 `Ui.themed` 放在对应子树。对单个问号使用 [themeScope 示例](./nodes.md#悬停延迟与连续提示)，不会额外创建布局容器。两项都传 `Duration.ZERO` 时恢复默认的 600 ms 和 400 ms。

## 轨道、跨度和伸缩

```java
Ui.grid().style(S.width(240), S.tracks(Length.px(60), Length.fr(1)),
        S.gapX(8), S.gapY(4), S.align(Align.STRETCH)).children(() -> {
    Ui.text("玩家资料").style(S.columnSpan(2));
    Ui.text("昵称");
    Ui.text("Alex");
});
```

`S.repeat(3, Length.fr(1))` 定义三个等分列。轨道支持固定、百分比、自动和剩余空间分配。`S.rowSpan` 和 `S.columnSpan` 设置子项跨度。网格按行寻找下一块空位，RTL 从右侧开始。分轴间距优先于 `S.gap`。

行和列中，`S.grow(n)` 按权重分配剩余空间，`S.shrink(n)` 在空间不足时按权重与原尺寸的乘积收缩，受最小和最大尺寸约束。`S.noShrink(true)` 禁止收缩。

## 换行、定位和溢出

行和列用 `S.wrap(true)` 换行，`S.alignContent(Justify.CENTER)` 控制多行在交叉轴上的位置。`S.order(n)` 调整排列顺序，同序号保持构建顺序。`S.reverse(true)` 反转排列，`S.basis(Length.px(80))` 设置单行伸缩前的主轴尺寸。

`S.position(Style.Position.ABSOLUTE)` 让子项退出普通布局，用 `S.left`、`S.right`、`S.top`、`S.bottom` 相对父级内容区定位。留空宽度并同时指定左右距离可以拉伸。只设一边尺寸时可用 `S.aspectRatio(16f / 9)` 约束宽高比。`S.hitSlop(4)` 向外扩大点击范围。

普通容器支持 `S.overflow(Style.Overflow.HIDDEN)` 裁剪，也可以用 `SCROLL_X`、`SCROLL_Y`、`SCROLL` 开启单轴或双轴滚轮滚动。普通行、列和盒子也可以在调用 `style` 前用 `trackScroll(state)` 绑定滚动位置。支持键盘、Shift 加滚轮横移，以及子项调用 `scrollIntoView` 平滑定位。需要滚动条、吸附或跟随末尾时请用 ScrollView。

## 自适应网格

```java
Ui.grid().style(S.width(320), S.gap(8),
    S.repeatAutoFit(Length.fr(1).min(88)),
    S.autoRows(Length.px(24)),
    S.autoFlow(Style.GridFlow.ROW_DENSE)).children(() -> {
        Ui.text("标题").style(S.columnStart(1), S.rowStart(1), S.columnSpan(2));
        Ui.text("说明");
    });
```

`repeatAutoFill` 保留空列，`repeatAutoFit` 会收起多余列。`S.rows(...)` 定义显式行，`S.autoColumns(...)` 和 `S.autoRows(...)` 循环定义新增轨道。行列从 1 开始。自动放置支持按行、按列及各自的密集填空模式。使用 `S.justifyItems` 控制水平对齐。

## 单边间距与层叠顺序

```java
Ui.row().style(S.padding(4), S.paddingStart(12), S.marginY(2)).children(() -> {
    Ui.button("帮助").style(S.hitSlopX(4), S.hitSlopTop(2));
});
```

`padding`、`margin` 和 `hitSlop` 都支持 Top、Right、Bottom、Left、X、Y、Start、End 后缀。单边设置保留其余边。Start 和 End 根据书写方向决定左右，定位可用 `S.insetStart` 和 `S.insetEnd`。扩大后的点击范围受父级裁剪限制。相邻按钮的扩展区域重叠时优先使用距离较近的按钮。

`S.wrapReverse(true)` 从交叉轴另一端开始排布多行。`S.zIndex(2)` 让节点覆盖层级较低的兄弟，绘制、鼠标命中和拖放使用相同顺序，Tab 键顺序不变。`S.invisible(true)` 保留占位并停用绘制、输入和朗读。移除占位可使用节点的 `hidden(true)`。

`S.when(condition, ...)` 按布尔值应用一组样式。需要动态变化时，在响应式样式函数里读取信号。
