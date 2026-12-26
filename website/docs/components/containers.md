# 布局与容器

布局尺寸使用 GUI 逻辑像素。对齐方式和剩余空间的关系见[布局与样式](../layout.md)。

[组件总览与导入](../components.md) · [节点通用配置](../nodes.md)

## 横向排列 · row {#row}

`Container row()`

子节点从起始端横向排列。用 `S.gap` 设置间隔，`S.justify` 分配水平余量，`S.align` 控制垂直对齐。`dividers(宽度, ARGB)` 可插入分隔线。

```java
Ui.row().dividers(1, 0xFF64748B).style(S.gap(6), S.align(Align.CENTER))
    .children(() -> { Ui.text("名称"); Ui.text("数量"); });
```

## 纵向排列 · column {#column}

`Container column()`

`children` 中按顺序创建各行。用 `S.justify` 分配垂直余量，`S.align` 控制水平对齐，`S.padding` 为内容留边。

```java
Ui.column().style(S.padding(8), S.gap(4)).children(() -> {
    Ui.text("图鉴");
    Ui.text("已发现 12 项");
});
```

## 基础容器 · box {#box}

`Container box()`

可作为单个内容的外框或空色块。用 `S.size` 确定宽高，`S.background`、`S.border`、`S.radius` 设置外观。

```java
Ui.box().style(S.size(24, 24), S.background(0xFF167660), S.radius(4));
```

## 网格 · grid {#grid}

`Container grid()`

`S.columns(n)` 指定列数，低于 1 会按 1 处理。`S.gap` 控制间距。所有子项都会构建，大量条目可选 `gridView`。

```java
Ui.grid().style(S.columns(2), S.gap(4)).children(() -> {
    for (int i = 1; i <= 6; i++) Ui.text("槽位 " + i);
});
```

## 层叠容器 · zStack {#zstack}

`ZStack zStack()`

默认水平和垂直居中，后声明的子项绘制在前面内容之上。子节点可用 `justifySelf`、`alignSelf` 分别覆盖水平、垂直位置。

```java
Ui.zStack().style(S.size(64, 48)).children(() -> {
    Ui.avatar("林", 32);
    Ui.badge(() -> Component.literal("3")).justifySelf(Align.END).alignSelf(Align.START);
});
```

## 弹性空白 · spacer {#spacer}

`Node spacer()`

无需参数。在有剩余空间的行或列里插入，把相邻内容推向两端。固定间距直接用父元素的 `S.gap`。

```java
Ui.row().style(S.width(180)).children(() -> {
    Ui.text("物品"); Ui.spacer(); Ui.text("× 16");
});
```

## 分隔线 · divider {#divider}

`Node divider()`

默认沿交叉轴拉伸，最小宽高为 1，颜色取主题边框色。可用 `S.background` 和宽高覆盖外观。

```java
Ui.column().style(S.width(150)).children(() -> {
    Ui.text("基本信息"); Ui.divider(); Ui.text("高级设置");
});
```

## 局部主题 · themed {#themed}

`Container themed(Theme theme)`

`Container themed(Supplier<Theme> theme)`

传入 `Theme.LIGHT`、`Theme.DARK` 或返回主题的函数。`metrics(字号, 间距)` 返回新主题，字号须为正，间距非负。子树中用 `Ui.theme()` 读取。

```java
var dark = Ui.newSignal(true);
Ui.themed(() -> dark.get() ? Theme.DARK : Theme.LIGHT)
    .children(() -> Ui.checkbox(dark, "深色主题"));
```

## 左右分栏 · split {#split}

`Split split(Signal<Float> size, Runnable first, Runnable second)`

第一个信号保存左栏宽度，单位为 GUI 像素。拖动分隔条会更新信号。两个回调分别构建左、右栏。用 `minima(a, b)` 设置两栏的最小像素尺寸，默认均为 0，空间不足时按两者比例分配。

```java
var position = Ui.newSignal(48f);
Ui.split(position, () -> Ui.text("目录"), () -> Ui.text("正文"))
    .minima(32, 48).style(S.size(220, 130));
```

## 上下分栏 · splitVertical {#splitvertical}

`Split splitVertical(Signal<Float> size, Runnable first, Runnable second)`

第一个信号保存上栏高度，单位为 GUI 像素。拖动分隔条会更新信号。两个回调分别构建上、下栏。用 `minima(a, b)` 设置两栏的最小像素尺寸，默认均为 0，空间不足时按两者比例分配。

```java
var position = Ui.newSignal(48f);
Ui.splitVertical(position, () -> Ui.text("目录"), () -> Ui.text("正文"))
    .minima(32, 48).style(S.size(220, 130));
```

## 左右比例分栏 · splitPercent {#splitpercent}

`Split splitPercent(Signal<Float> ratio, Runnable first, Runnable second)`

第一个信号保存左栏宽度占可分配空间的比例，使用 0 到 1 的小数。拖动分隔条会更新信号。两个回调分别构建左、右栏。用 `minima(a, b)` 设置两栏的最小像素尺寸，默认均为 0，空间不足时按两者比例分配。

```java
var position = Ui.newSignal(0.4f);
Ui.splitPercent(position, () -> Ui.text("目录"), () -> Ui.text("正文"))
    .minima(32, 48).style(S.size(220, 130));
```

## 上下比例分栏 · splitVerticalPercent {#splitverticalpercent}

`Split splitVerticalPercent(Signal<Float> ratio, Runnable first, Runnable second)`

第一个信号保存上栏高度占可分配空间的比例，使用 0 到 1 的小数。拖动分隔条会更新信号。两个回调分别构建上、下栏。用 `minima(a, b)` 设置两栏的最小像素尺寸，默认均为 0，空间不足时按两者比例分配。

```java
var position = Ui.newSignal(0.4f);
Ui.splitVerticalPercent(position, () -> Ui.text("目录"), () -> Ui.text("正文"))
    .minima(32, 48).style(S.size(220, 130));
```
