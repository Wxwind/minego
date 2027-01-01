# 布局与容器

布局尺寸使用 GUI 逻辑像素。对齐方式和剩余空间的关系见[布局与样式](../layout.md)。

[组件总览与导入](../components.md) · [节点通用配置](../nodes.md)

## 横向排列 · row {#row}

`Container row()`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `children` | `Runnable` | 空 | 构建子节点 |
| `S.padding` | `float / float, float` | 无内边距 | 统一设置，或依次指定纵向和横向留白 |
| `S.align` | `Align` | START | 设置交叉轴对齐 |
| `S.overflow` | `Style.Overflow` | VISIBLE | 裁剪或开启单轴、双轴滚动 |
| `trackScroll` | `ScrollState` | 未绑定 | 保存滚动位置并从外部控制滚动 |
| `S.gap` | `float` | 0 | 相邻子项的间隔 |
| `S.justify` | `Justify` | START | 分配主轴剩余空间 |
| `S.wrap` | `boolean` | false | 空间不足时换行或换列 |
| `S.wrapReverse` | `boolean` | false | 从交叉轴另一端排布多行 |
| `S.alignContent` | `Justify` | START | 分配多行之间的剩余空间 |
| `S.reverse` | `boolean` | false | 反转主轴排列顺序 |
| `dividers` | `float, int` | 不绘制 | 设置分隔线宽度与 ARGB 颜色 |

子节点从起始端横向排列。用 `S.gap` 设置间隔，`S.justify` 分配水平余量，`S.align` 控制垂直对齐。`dividers(宽度, ARGB)` 可插入分隔线。

```java
Ui.row().dividers(1, 0xFF64748B).style(S.gap(6), S.align(Align.CENTER))
    .children(() -> { Ui.text("名称"); Ui.text("数量"); });
```

## 纵向排列 · column {#column}

`Container column()`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `children` | `Runnable` | 空 | 构建子节点 |
| `S.padding` | `float / float, float` | 无内边距 | 统一设置，或依次指定纵向和横向留白 |
| `S.align` | `Align` | START | 设置交叉轴对齐 |
| `S.overflow` | `Style.Overflow` | VISIBLE | 裁剪或开启单轴、双轴滚动 |
| `trackScroll` | `ScrollState` | 未绑定 | 保存滚动位置并从外部控制滚动 |
| `S.gap` | `float` | 0 | 相邻子项的间隔 |
| `S.justify` | `Justify` | START | 分配主轴剩余空间 |
| `S.wrap` | `boolean` | false | 空间不足时换行或换列 |
| `S.wrapReverse` | `boolean` | false | 从交叉轴另一端排布多行 |
| `S.alignContent` | `Justify` | START | 分配多行之间的剩余空间 |
| `S.reverse` | `boolean` | false | 反转主轴排列顺序 |
| `dividers` | `float, int` | 不绘制 | 设置分隔线宽度与 ARGB 颜色 |

`children` 中按顺序创建各行。用 `S.justify` 分配垂直余量，`S.align` 控制水平对齐，`S.padding` 为内容留边。

```java
Ui.column().style(S.padding(8), S.gap(4)).children(() -> {
    Ui.text("图鉴");
    Ui.text("已发现 12 项");
});
```

## 基础容器 · box {#box}

`Container box()`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `children` | `Runnable` | 空 | 构建子节点 |
| `S.padding` | `float / float, float` | 无内边距 | 统一设置，或依次指定纵向和横向留白 |
| `S.align` | `Align` | START | 设置交叉轴对齐 |
| `S.overflow` | `Style.Overflow` | VISIBLE | 裁剪或开启单轴、双轴滚动 |
| `trackScroll` | `ScrollState` | 未绑定 | 保存滚动位置并从外部控制滚动 |
| `S.justifyItems` | `Align` | 沿用 align | 设置内容的水平对齐 |
| `S.size` | `float, float` | 按内容 | 指定盒子的宽度和高度 |

可作为单个内容的外框或空色块。用 `S.size` 确定宽高，`S.background`、`S.border`、`S.radius` 设置外观。

```java
Ui.box().style(S.size(24, 24), S.background(0xFF167660), S.radius(4));
```

## 网格 · grid {#grid}

`Container grid()`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `children` | `Runnable` | 空 | 构建子节点 |
| `S.padding` | `float / float, float` | 无内边距 | 统一设置，或依次指定纵向和横向留白 |
| `S.align` | `Align` | START | 设置交叉轴对齐 |
| `S.overflow` | `Style.Overflow` | VISIBLE | 裁剪或开启单轴、双轴滚动 |
| `trackScroll` | `ScrollState` | 未绑定 | 保存滚动位置并从外部控制滚动 |
| `S.columns` | `int` | 1 | 设置等宽列数 |
| `S.tracks` | `Length...` | 按列数等分 | 逐列声明固定、比例或弹性宽度 |
| `S.rows` | `Length...` | 按内容 | 指定显式行高 |
| `S.autoRows` | `Length...` | 按内容 | 循环填充新增行的高度 |
| `S.autoColumns` | `Length...` | 填充 | 循环填充新增列的宽度 |
| `S.autoFlow` | `Style.GridFlow` | ROW | 按行或列自动放置，可选密集填空模式 |
| `S.repeatAutoFit` | `Length` | 关闭 | 按最小宽度计算列数并收起多余列 |
| `S.repeatAutoFill` | `Length` | 关闭 | 按最小宽度计算列数并保留空列 |
| `S.gapX / S.gapY` | `float` | 沿用 gap | 分别控制列间距和行间距 |
| `S.justifyItems` | `Align` | 沿用 align | 设置单元格内的水平对齐 |
| `子项 S.rowStart / S.columnStart` | `int` | 自动放置 | 从 1 开始指定起始行或列 |
| `子项 S.rowSpan / S.columnSpan` | `int` | 1 | 指定跨越的行数或列数 |

`S.columns(n)` 指定列数，低于 1 会按 1 处理。`S.gap` 控制间距。所有子项都会构建，大量条目可选 `gridView`。

```java
Ui.grid().style(S.columns(2), S.gap(4)).children(() -> {
    for (int i = 1; i <= 6; i++) Ui.text("槽位 " + i);
});
```

## 层叠容器 · zStack {#zstack}

`ZStack zStack()`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `children` | `Runnable` | 空 | 按构建顺序叠放子项 |
| `子项 justifySelf` | `Align` | CENTER | 覆盖水平对齐 |
| `子项 alignSelf` | `Align` | CENTER | 覆盖垂直对齐 |
| `子项 S.zIndex` | `int` | 0 | 较大值画在上层并优先接收点击 |

默认水平和垂直居中，后声明的子项绘制在前面内容之上。子节点可用 `justifySelf`、`alignSelf` 分别覆盖水平、垂直位置。

```java
Ui.zStack().style(S.size(64, 48)).children(() -> {
    Ui.avatar("林", 32);
    Ui.badge(() -> Component.literal("3")).justifySelf(Align.END).alignSelf(Align.START);
});
```

## 弹性空白 · spacer {#spacer}

`Node spacer()`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `S.grow` | `float` | 自动占用余量 | 与其他伸缩子项分配主轴剩余空间 |

无需参数。在有剩余空间的行或列里插入，把相邻内容推向两端。固定间距直接用父元素的 `S.gap`。

```java
Ui.row().style(S.width(180)).children(() -> {
    Ui.text("物品"); Ui.spacer(); Ui.text("× 16");
});
```

## 分隔线 · divider {#divider}

`Node divider()`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `S.width / S.height` | `float / Length` | 最小 1 | 设置分隔线宽度或高度 |
| `S.background` | `int` | 主题边框色 | 设置 ARGB 颜色 |

默认沿交叉轴拉伸，最小宽高为 1，颜色取主题边框色。可用 `S.background` 和宽高覆盖外观。

```java
Ui.column().style(S.width(150)).children(() -> {
    Ui.text("基本信息"); Ui.divider(); Ui.text("高级设置");
});
```

## 局部主题 · themed {#themed}

`Container themed(Theme theme)`

`Container themed(Supplier<Theme> theme)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `theme` | `Theme / Supplier<Theme>` | 必填 | 指定固定或响应式主题，只影响当前子树 |
| `children` | `Runnable` | 空 | 创建使用局部主题的内容 |

传入 `Theme.light()`、`Theme.dark()` 或返回主题的函数。用 `.fontSize(10).spacing(5)` 创建新主题，详见[主题配置](../theme.md)。子树中用 `Ui.theme()` 读取。

```java
var dark = Ui.newSignal(true);
Ui.themed(() -> dark.get() ? Theme.dark() : Theme.light())
    .children(() -> Ui.checkbox(dark, "深色主题"));
```

### 分栏交互

方向键每次移动 10 个 GUI 像素，横向分栏会跟随从右到左的布局。布局约束只改变显示尺寸，拖动、按键和双击重置才会写回信号。

**迁移提醒**　比例信号现在使用 0 到 100。旧写法 `0.4f` 表示的 40% 应改为 `40f`。

## 左右分栏 · split {#split}

`Split split(Signal<Float> size, Runnable first, Runnable second)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `size` | `Signal<Float>` | 必填 | 左栏宽度，单位为 GUI 像素 |
| `first` | `Runnable` | 必填 | 构建第一栏 |
| `second` | `Runnable` | 必填 | 构建第二栏 |
| `second()` | 无参数 | 第一栏受控 | 由信号控制第二栏的尺寸与折叠 |
| `collapsed` | `boolean / Supplier<Boolean>` | false | 隐藏受控栏与分隔条并保留内部状态 |
| `reset` | `float` | 未指定 | 双击恢复目标值，单位与信号相同 |
| `gap` | `float` | 1 像素分隔线 | 用指定宽度的空隙替换分隔线，0 表示紧贴 |
| `handle` | `float` | 6 | 设置拖动热区宽度，至少覆盖间隙 |
| `minima` | `float, float` | 每栏至少 40 | 分别指定两栏最小像素尺寸 |
| `limits` | `Split.Limits` | 无额外上限 | 依次设置第一栏最小、最大和第二栏最小、最大值 |
| `limitsFunc` | `Function<Float,Split.Limits>` | 无 | 根据含分隔条的总尺寸动态计算限制 |

第一个信号保存左栏宽度，单位为 GUI 像素。拖动分隔条会更新信号。两个回调分别构建左、右栏。用 `minima(a, b)` 设置两栏的最小像素尺寸，每栏至少保留 40 像素，最小值优先于最大值和剩余空间。

```java
var position = Ui.newSignal(48f);
Ui.split(position, () -> Ui.text("目录"), () -> Ui.text("正文"))
    .minima(40, 48).style(S.size(220, 130));
```

## 上下分栏 · splitVertical {#splitvertical}

`Split splitVertical(Signal<Float> size, Runnable first, Runnable second)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `size` | `Signal<Float>` | 必填 | 上栏高度，单位为 GUI 像素 |
| `first` | `Runnable` | 必填 | 构建第一栏 |
| `second` | `Runnable` | 必填 | 构建第二栏 |
| `second()` | 无参数 | 第一栏受控 | 由信号控制第二栏的尺寸与折叠 |
| `collapsed` | `boolean / Supplier<Boolean>` | false | 隐藏受控栏与分隔条并保留内部状态 |
| `reset` | `float` | 未指定 | 双击恢复目标值，单位与信号相同 |
| `gap` | `float` | 1 像素分隔线 | 用指定宽度的空隙替换分隔线，0 表示紧贴 |
| `handle` | `float` | 6 | 设置拖动热区宽度，至少覆盖间隙 |
| `minima` | `float, float` | 每栏至少 40 | 分别指定两栏最小像素尺寸 |
| `limits` | `Split.Limits` | 无额外上限 | 依次设置第一栏最小、最大和第二栏最小、最大值 |
| `limitsFunc` | `Function<Float,Split.Limits>` | 无 | 根据含分隔条的总尺寸动态计算限制 |

第一个信号保存上栏高度，单位为 GUI 像素。拖动分隔条会更新信号。两个回调分别构建上、下栏。用 `minima(a, b)` 设置两栏的最小像素尺寸，每栏至少保留 40 像素，最小值优先于最大值和剩余空间。

```java
var position = Ui.newSignal(48f);
Ui.splitVertical(position, () -> Ui.text("目录"), () -> Ui.text("正文"))
    .minima(40, 48).style(S.size(220, 130));
```

## 左右比例分栏 · splitPercent {#splitpercent}

`Split splitPercent(Signal<Float> ratio, Runnable first, Runnable second)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `ratio` | `Signal<Float>` | 必填 | 左栏宽度比例，单位为百分数 0 到 100 |
| `first` | `Runnable` | 必填 | 构建第一栏 |
| `second` | `Runnable` | 必填 | 构建第二栏 |
| `second()` | 无参数 | 第一栏受控 | 由信号控制第二栏的尺寸与折叠 |
| `collapsed` | `boolean / Supplier<Boolean>` | false | 隐藏受控栏与分隔条并保留内部状态 |
| `reset` | `float` | 未指定 | 双击恢复目标值，单位与信号相同 |
| `gap` | `float` | 1 像素分隔线 | 用指定宽度的空隙替换分隔线，0 表示紧贴 |
| `handle` | `float` | 6 | 设置拖动热区宽度，至少覆盖间隙 |
| `minima` | `float, float` | 每栏至少 40 | 分别指定两栏最小像素尺寸 |
| `limits` | `Split.Limits` | 无额外上限 | 依次设置第一栏最小、最大和第二栏最小、最大值 |
| `limitsFunc` | `Function<Float,Split.Limits>` | 无 | 根据含分隔条的总尺寸动态计算限制 |

第一个信号保存左栏宽度占可分配空间的比例，使用 0 到 100 的百分数。拖动分隔条会更新信号。两个回调分别构建左、右栏。用 `minima(a, b)` 设置两栏的最小像素尺寸，每栏至少保留 40 像素，最小值优先于最大值和剩余空间。

```java
var position = Ui.newSignal(40f);
Ui.splitPercent(position, () -> Ui.text("目录"), () -> Ui.text("正文"))
    .minima(40, 48).style(S.size(220, 130));
```

## 上下比例分栏 · splitVerticalPercent {#splitverticalpercent}

`Split splitVerticalPercent(Signal<Float> ratio, Runnable first, Runnable second)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `ratio` | `Signal<Float>` | 必填 | 上栏高度比例，单位为百分数 0 到 100 |
| `first` | `Runnable` | 必填 | 构建第一栏 |
| `second` | `Runnable` | 必填 | 构建第二栏 |
| `second()` | 无参数 | 第一栏受控 | 由信号控制第二栏的尺寸与折叠 |
| `collapsed` | `boolean / Supplier<Boolean>` | false | 隐藏受控栏与分隔条并保留内部状态 |
| `reset` | `float` | 未指定 | 双击恢复目标值，单位与信号相同 |
| `gap` | `float` | 1 像素分隔线 | 用指定宽度的空隙替换分隔线，0 表示紧贴 |
| `handle` | `float` | 6 | 设置拖动热区宽度，至少覆盖间隙 |
| `minima` | `float, float` | 每栏至少 40 | 分别指定两栏最小像素尺寸 |
| `limits` | `Split.Limits` | 无额外上限 | 依次设置第一栏最小、最大和第二栏最小、最大值 |
| `limitsFunc` | `Function<Float,Split.Limits>` | 无 | 根据含分隔条的总尺寸动态计算限制 |

第一个信号保存上栏高度占可分配空间的比例，使用 0 到 100 的百分数。拖动分隔条会更新信号。两个回调分别构建上、下栏。用 `minima(a, b)` 设置两栏的最小像素尺寸，每栏至少保留 40 像素，最小值优先于最大值和剩余空间。

```java
var position = Ui.newSignal(40f);
Ui.splitVerticalPercent(position, () -> Ui.text("目录"), () -> Ui.text("正文"))
    .minima(40, 48).style(S.size(220, 130));
```
