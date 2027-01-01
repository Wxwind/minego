# 滚动、列表与表格

选择控件时先看行高和数据量。普通内容可用滚动容器，大量数据可用定高或变高虚拟列表。组合示例见[搜索和虚拟列表](../lists.md)。

[组件总览与导入](../components.md) · [节点通用配置](../nodes.md)

## 滚动容器 · scrollView {#scrollview}

`ScrollView scrollView()`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `children` | `Runnable` | 空 | 按列构建滚动内容 |
| `scrollbar` | `boolean` | false | 控制滚动条显隐 |
| `scrollbars` | `boolean` | 由组件决定 | 控制滚动条的显示，不改变可滚动方向 |
| `scrollbarAxes` | `boolean, boolean` | 双轴 | 分别启用横向和纵向滚动条 |
| `scrollbarInsets` | `Insets` | 四边为 0 | 为滚动条预留边距 |
| `scrollbarStyle` | `ScrollbarStyle` | 组件默认样式 | 指定轨道、滑块及颜色 |
| `keepScrollbars` | `boolean` | true | 控制滚动条是否保持显示 |
| `scrollAxes` | `boolean, boolean` | 仅纵向 | 依次启用横向和纵向滚动 |
| `trackScroll` | `ScrollState` | 未绑定 | 记录位置、滚动上限与目标，支持重新挂载 |
| `scrollSnap` | `ScrollView.Snap` | NONE | 根据子项的 snapAlign 设置吸附规则 |
| `scrollTo` | `float 或 float, float` | 按需调用 | 传纵向偏移或双轴偏移，可追加动画 |
| `followEnd()` | 无参数 | 关闭 | 位于末尾时跟随新增内容 |
| `followAnimation` | `Animation` | 立即定位 | 指定跟随末尾时的动画 |
| `holdPlace()` | 无参数 | 按需调用 | 暂停下一次布局自动跟随 |
| `reveal` | `Node` | 按需调用 | 滚动到指定子节点可见 |

默认纵向布局，给视口设置有限高度。`scrollTo(y)` 指定纵向偏移，`reveal(node)` 让子项可见，`followEnd()` 用于跟随末尾。`trackScroll` 绑定外部位置对象，同一个对象同时只能绑定一个活动视图。

```java
var state = new ScrollState();
Ui.scrollView().trackScroll(state).scrollbars(true)
    .style(S.size(160, 80)).children(() -> {
        for (int i = 1; i <= 20; i++) Ui.text("第 " + i + " 行");
    });
```

滚动条默认继承[主题样式](../theme.md#滚动条)，滑块宽 6，最短 24。用 `scrollbarStyle(ScrollbarStyle)` 覆盖单项。简写 `scrollbarStyle(宽度, 最小长度, 颜色)` 将轨道和滑块设为同宽，并取消两端留白。`scrollbarInsets` 调整边距，`keepScrollbars` 默认开启。`scrollbarAxes(x, y)` 分别控制横向和纵向滚动条显隐。`scrollSnap` 默认为 `NONE`，还可选 `MANDATORY`、`PROXIMITY`、`PAGED`，子项用 `snapAlign` 指定对齐。

用 `scrollAxes(true, false)` 仅开启横向滚动，`scrollAxes(true, true)` 开启双轴。容器仍按列排列子项，横向排列时在内部使用 `Ui.row()`。滚动条显隐与可滚动方向独立。左右键、水平滚轮和拖动滑块可横移，只有横向溢出时也可使用普通滚轮。

```java
var position = new ScrollState();
Ui.scrollView().scrollAxes(true, true).scrollbars(true).trackScroll(position)
    .style(S.size(180, 100)).children(() -> Ui.box().style(S.size(420, 300)));
position.scrollTo(120, 40);
```

`ScrollState` 在布局后发布 `x()`、`y()`、`maxX()`、`maxY()`。横向位置从起始边计算，RTL 从右边开始。`scrollTo(x, y, animation)` 支持双轴动画，用 `scrolling()`、`targetX()` 和 `targetY()` 读取状态。未挂载时调用定位会保留目标，当前位置不变。`pendingTarget()` 在等待布局或动画期间返回请求坐标，到达后返回 null。`hasTarget()` 判断是否还在等待。

## 虚拟列表 · list {#list}

`<T, K> VirtualList<T, K> list(Supplier<? extends List<T>> data, Function<T, K> key, Consumer<T> row)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `data` | `Supplier<? extends List<T>>` | 必填 | 提供有序数据 |
| `key` | `Function<T,K>` | 必填 | 提取稳定且唯一的键 |
| `row` | `Consumer<T>` | 必填 | 为每个已挂载项构建行 |
| `rowHeight` | `float` | 按实测高度 | 切换为固定行高 |
| `select` | `Signal<K>` | 未绑定 | 按唯一键绑定单选状态 |
| `selectMany` | `Signal<Set<K>>` | 未绑定 | 按唯一键集合绑定多选状态 |
| `toggles()` | 无参数 | 关闭 | 单击切换选中状态 |
| `toggleAt` | `BiPredicate<T,Point>` | 未设置 | 按项目与点击位置决定是否切换 |
| `dragSelect()` | 无参数 | 关闭 | 拖动指针批量选择 |
| `menuKeepsSelection()` | 无参数 | 关闭 | 打开右键菜单时保留原选择 |
| `rowLabel` | `Function<T,String>` | 未设置 | 提供行名称与键盘搜索文字 |
| `onActivate` | `Consumer<T>` | 无 | 双击或按 Enter 激活项目 |
| `header` | `Predicate<T>` | 无 | 标记吸顶分组标题，标题不参与选择 |
| `keepOffset` | `boolean` | false | 数据前插时维持像素偏移，关闭时以顶部项目为锚点 |
| `reorder` | `BiConsumer<List<Integer>,Integer>` | 关闭 | 接收移动的下标列表与插入位置，和 dragRows 互斥 |
| `dragRows` | `Function<List<Integer>,Object>` | 关闭 | 生成向外拖动的数据，返回 null 时取消 |
| `dragLabel` | `Function<List<Integer>,String>` | 无 | 自定义拖动预览文字 |
| `typeToEdit()` | 无参数 | 关闭 | 键入字符时进入所选行的编辑器 |
| `editChosen()` | 无参数 | 按需调用 | 尝试编辑当前选中行 |
| `estimatedRowHeight` | `float` | 20 | 估算尚未挂载行的高度，挂载后使用实测值 |
| `rowWidth` | `float` | 视口宽度 | 指定最小内容宽度，允许横向滚动 |
| `scrollWith` | `Node` | 无 | 让外部表头容器跟随横向偏移 |
| `overscan` | `int` | 2 | 上下额外预加载的行数 |
| `keep` | `Supplier<List<Integer>>` | 无 | 指定离屏后仍需保留的下标 |
| `madeWhileShown` | `Predicate<T>` | 未设置 | 只在靠近可见区域时创建指定项目 |
| `holdRow` | `Supplier<Hold>` | 未绑定 | 调整布局时保持指定行内的参考位置 |
| `keepFocus()` | 无参数 | 关闭 | 点击行时保留输入焦点 |
| `keepAccent()` | 无参数 | 关闭 | 失去焦点后继续使用选中强调色 |
| `onWidth` | `Consumer<Float>` | 无 | 首次布局和视口宽度改变时通知 |
| `rowStyle` | `Attr...` | 默认行样式 | 设置行的外观 |
| `selectionColor` | `int` | 主题色 | 指定选中背景的 ARGB 颜色 |
| `selectionTextColor` | `int` | 主题色 | 指定选中文字的 ARGB 颜色 |
| `itemLabel` | `Function<T,String>` | 未指定 | 与 rowLabel 共用同一读取函数，后设置的生效 |
| `moveAnimation` | `Animation` | 无 | 指定重新排列项目时的动画 |
| `nearEnd` | `int` | 0 | 设置距离末尾多少行时提醒加载 |
| `endReached` | `IntConsumer` | 无 | 用户滚动接近末尾时报告最后可见下标 |
| `scrollToIndex` | `int, Align, Animation` | 按起点立即定位 | 定位到指定下标，对齐和动画可省略 |
| `scrollBy` | `float` | 按需调用 | 按纵向增量滚动 |
| `scrollToEnd()` | 无参数 | 按需调用 | 定位到末尾 |
| `reveal` | `int, float, float` | 按需调用 | 传入行下标、行内偏移和高度，使指定区域可见 |
| `scrollAxes` | `boolean, boolean` | 仅纵向 | 依次启用横向和纵向滚动 |
| `trackScroll` | `ScrollState` | 未绑定 | 记录位置、滚动上限与目标，支持重新挂载 |
| `scrollSnap` | `ScrollView.Snap` | NONE | 根据子项的 snapAlign 设置吸附规则 |
| `scrollTo` | `float 或 float, float` | 按需调用 | 传纵向偏移或双轴偏移，可追加动画 |
| `followEnd()` | 无参数 | 关闭 | 位于末尾时跟随新增内容 |
| `followAnimation` | `Animation` | 立即定位 | 指定跟随末尾时的动画 |
| `holdPlace()` | 无参数 | 按需调用 | 暂停下一次布局自动跟随 |
| `scrollbars` | `boolean` | 由组件决定 | 控制滚动条的显示，不改变可滚动方向 |
| `scrollbarAxes` | `boolean, boolean` | 双轴 | 分别启用横向和纵向滚动条 |
| `scrollbarInsets` | `Insets` | 四边为 0 | 为滚动条预留边距 |
| `scrollbarStyle` | `ScrollbarStyle` | 组件默认样式 | 指定轨道、滑块及颜色 |
| `keepScrollbars` | `boolean` | true | 控制滚动条是否保持显示 |

`data` 提供列表，`key` 提取唯一键，`row` 构建行。可通过 `rowWidth(600).scrollWith(header)` 让独立表头跟随横向滚动。表头使用行容器并设置 `S.overflow(Style.Overflow.HIDDEN)`。默认测量实际行高，未测量时按 20 估算。大量等高行建议显式设置 `rowHeight(20)`。`select` 绑定键值，`scrollToIndex` 定位到从 0 开始的下标。

```java
var items = List.of("橡树", "白桦", "云杉");
Ui.list(() -> items, s -> s, s -> Ui.text(s)).rowHeight(22)
    .select(Ui.newSignal("橡树")).style(S.size(160, 44));
```

`itemCount()` 查看去重后的数量，`mountedCount()` 查看当前挂载数，`mounted(key)` 查找挂载节点，离屏时可能返回 `null`。

### 可见范围与交互

```java
var chosen = Ui.newSignal(java.util.Set.<String>of());
Ui.list(() -> List.of("橡树", "白桦", "云杉"), s -> s, Ui::text)
    .selectMany(chosen).dragSelect().overscan(2)
    .onActivate(name -> Ui.toast(name)).style(S.size(160, 48));
```

默认单击替换选区，Ctrl 单击增减，Shift 扩选，Ctrl+A 全选。Ctrl 加方向键仅移动光标，Ctrl+空格切换光标所在行。`toggles()` 允许直接点选增减，`toggleAt((item, point) -> ...)` 限定切换区域。`menuKeepsSelection()` 保留右键菜单打开前的选区。启用 `reorder((indices, slot) -> ...)` 后由应用写回新顺序，插入位置按移除前的列表计算，重排优先于拖选。

`madeWhileShown(item -> ...)` 返回 true 时，该行只在外层裁剪区域附近创建，适用于放在整页滚动容器内的昂贵行。旧的创建通知回调需要改成布尔条件。`holdRow(() -> new VirtualList.Hold(index, y))` 在变高行重新测量时尽量保持指定行内的点不动。

`dragRows(indices -> payload)` 定义向其他区域拖出的数据，返回 null 时该行不发起拖动。它与 `reorder` 互斥。`dragLabel(indices -> text)` 提供拖动提示。网格重排按格子的左右半区选择插入位置，RTL 镜像处理。

## 虚拟网格 · gridView {#gridview}

`<T, K> VirtualList<T, K> gridView(Supplier<? extends List<T>> data, Function<T, K> key, Consumer<T> cell)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `data` | `Supplier<? extends List<T>>` | 必填 | 提供有序数据 |
| `key` | `Function<T,K>` | 必填 | 提取稳定且唯一的键 |
| `cell` | `Consumer<T>` | 必填 | 构建单元格内容 |
| `cellSize` | `float, float` | 72 × 56 | 按宽度和高度确定单元格尺寸及每行列数 |
| `select` | `Signal<K>` | 未绑定 | 按唯一键绑定单选状态 |
| `selectMany` | `Signal<Set<K>>` | 未绑定 | 按唯一键集合绑定多选状态 |
| `toggles()` | 无参数 | 关闭 | 单击切换选中状态 |
| `toggleAt` | `BiPredicate<T,Point>` | 未设置 | 按项目与点击位置决定是否切换 |
| `dragSelect()` | 无参数 | 关闭 | 拖动指针批量选择 |
| `menuKeepsSelection()` | 无参数 | 关闭 | 打开右键菜单时保留原选择 |
| `rowLabel` | `Function<T,String>` | 未设置 | 提供行名称与键盘搜索文字 |
| `onActivate` | `Consumer<T>` | 无 | 双击或按 Enter 激活项目 |
| `header` | `Predicate<T>` | 无 | 标记吸顶分组标题，标题不参与选择 |
| `keepOffset` | `boolean` | false | 数据前插时维持像素偏移，关闭时以顶部项目为锚点 |
| `reorder` | `BiConsumer<List<Integer>,Integer>` | 关闭 | 接收移动的下标列表与插入位置，和 dragRows 互斥 |
| `dragRows` | `Function<List<Integer>,Object>` | 关闭 | 生成向外拖动的数据，返回 null 时取消 |
| `dragLabel` | `Function<List<Integer>,String>` | 无 | 自定义拖动预览文字 |
| `typeToEdit()` | 无参数 | 关闭 | 键入字符时进入所选行的编辑器 |
| `editChosen()` | 无参数 | 按需调用 | 尝试编辑当前选中行 |
| `estimatedRowHeight` | `float` | 20 | 估算尚未挂载行的高度，挂载后使用实测值 |
| `rowWidth` | `float` | 视口宽度 | 指定最小内容宽度，允许横向滚动 |
| `scrollWith` | `Node` | 无 | 让外部表头容器跟随横向偏移 |
| `overscan` | `int` | 2 | 上下额外预加载的行数 |
| `keep` | `Supplier<List<Integer>>` | 无 | 指定离屏后仍需保留的下标 |
| `madeWhileShown` | `Predicate<T>` | 未设置 | 只在靠近可见区域时创建指定项目 |
| `holdRow` | `Supplier<Hold>` | 未绑定 | 调整布局时保持指定行内的参考位置 |
| `keepFocus()` | 无参数 | 关闭 | 点击行时保留输入焦点 |
| `keepAccent()` | 无参数 | 关闭 | 失去焦点后继续使用选中强调色 |
| `onWidth` | `Consumer<Float>` | 无 | 首次布局和视口宽度改变时通知 |
| `rowStyle` | `Attr...` | 默认行样式 | 设置行的外观 |
| `selectionColor` | `int` | 主题色 | 指定选中背景的 ARGB 颜色 |
| `selectionTextColor` | `int` | 主题色 | 指定选中文字的 ARGB 颜色 |
| `itemLabel` | `Function<T,String>` | 未指定 | 与 rowLabel 共用同一读取函数，后设置的生效 |
| `moveAnimation` | `Animation` | 无 | 指定重新排列项目时的动画 |
| `nearEnd` | `int` | 0 | 设置距离末尾多少行时提醒加载 |
| `endReached` | `IntConsumer` | 无 | 用户滚动接近末尾时报告最后可见下标 |
| `scrollToIndex` | `int, Align, Animation` | 按起点立即定位 | 定位到指定下标，对齐和动画可省略 |
| `scrollBy` | `float` | 按需调用 | 按纵向增量滚动 |
| `scrollToEnd()` | 无参数 | 按需调用 | 定位到末尾 |
| `reveal` | `int, float, float` | 按需调用 | 传入行下标、行内偏移和高度，使指定区域可见 |
| `scrollAxes` | `boolean, boolean` | 仅纵向 | 依次启用横向和纵向滚动 |
| `trackScroll` | `ScrollState` | 未绑定 | 记录位置、滚动上限与目标，支持重新挂载 |
| `scrollSnap` | `ScrollView.Snap` | NONE | 根据子项的 snapAlign 设置吸附规则 |
| `scrollTo` | `float 或 float, float` | 按需调用 | 传纵向偏移或双轴偏移，可追加动画 |
| `followEnd()` | 无参数 | 关闭 | 位于末尾时跟随新增内容 |
| `followAnimation` | `Animation` | 立即定位 | 指定跟随末尾时的动画 |
| `holdPlace()` | 无参数 | 按需调用 | 暂停下一次布局自动跟随 |
| `scrollbars` | `boolean` | 由组件决定 | 控制滚动条的显示，不改变可滚动方向 |
| `scrollbarAxes` | `boolean, boolean` | 双轴 | 分别启用横向和纵向滚动条 |
| `scrollbarInsets` | `Insets` | 四边为 0 | 为滚动条预留边距 |
| `scrollbarStyle` | `ScrollbarStyle` | 组件默认样式 | 指定轨道、滑块及颜色 |
| `keepScrollbars` | `boolean` | true | 控制滚动条是否保持显示 |

`data` 和 `key` 控制数据与身份，`cell` 构建每格。默认格宽 72、高 56，`cellSize(w, h)` 修改尺寸，`columnCount()` 读取布局后的列数。可用 `select` 绑定选择。

```java
Ui.gridView(() -> List.of("林", "海", "山"), s -> s, s -> Ui.avatar(s, 24))
    .cellSize(36, 36).style(S.size(120, 72));
```

## 树形列表 · tree {#tree}

`<T, K> VirtualList<DataViews.Branch<T, K>, K> tree(Supplier<List<T>> roots, Function<T, K> key, Function<T, List<T>> children, Signal<Set<K>> expanded, Consumer<T> render)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `roots` | `Supplier<List<T>>` | 必填 | 提供根节点列表 |
| `key` | `Function<T,K>` | 必填 | 提取树内唯一的键 |
| `children` | `Function<T,List<T>>` | 必填 | 读取指定节点的子节点 |
| `expanded` | `Signal<java.util.Set<K>>` | 必填 | 绑定当前展开键的集合 |
| `render` | `Consumer<T>` | 必填 | 构建每个树节点的内容 |
| `indent` | `float` | 16 | 设置每层缩进的 GUI 像素值 |
| `prefix` | `Consumer<Branch<T,K>>` | 无 | 在节点内容前绘制图标或其他标记 |
| `rowHeight` | `float` | 按实测高度 | 切换为固定行高 |
| `select` | `Signal<K>` | 未绑定 | 按唯一键绑定单选状态 |
| `selectMany` | `Signal<Set<K>>` | 未绑定 | 按唯一键集合绑定多选状态 |
| `toggles()` | 无参数 | 关闭 | 单击切换选中状态 |
| `toggleAt` | `BiPredicate<Branch<T,K>,Point>` | 未设置 | 按项目与点击位置决定是否切换 |
| `dragSelect()` | 无参数 | 关闭 | 拖动指针批量选择 |
| `menuKeepsSelection()` | 无参数 | 关闭 | 打开右键菜单时保留原选择 |
| `rowLabel` | `Function<Branch<T,K>,String>` | 未设置 | 提供行名称与键盘搜索文字 |
| `onActivate` | `Consumer<Branch<T,K>>` | 无 | 双击或按 Enter 激活项目 |
| `header` | `Predicate<Branch<T,K>>` | 无 | 标记吸顶分组标题，标题不参与选择 |
| `keepOffset` | `boolean` | false | 数据前插时维持像素偏移，关闭时以顶部项目为锚点 |
| `reorder` | `BiConsumer<List<Integer>,Integer>` | 关闭 | 接收移动的下标列表与插入位置，和 dragRows 互斥 |
| `dragRows` | `Function<List<Integer>,Object>` | 关闭 | 生成向外拖动的数据，返回 null 时取消 |
| `dragLabel` | `Function<List<Integer>,String>` | 无 | 自定义拖动预览文字 |
| `typeToEdit()` | 无参数 | 关闭 | 键入字符时进入所选行的编辑器 |
| `editChosen()` | 无参数 | 按需调用 | 尝试编辑当前选中行 |
| `estimatedRowHeight` | `float` | 20 | 估算尚未挂载行的高度，挂载后使用实测值 |
| `rowWidth` | `float` | 视口宽度 | 指定最小内容宽度，允许横向滚动 |
| `scrollWith` | `Node` | 无 | 让外部表头容器跟随横向偏移 |
| `overscan` | `int` | 2 | 上下额外预加载的行数 |
| `keep` | `Supplier<List<Integer>>` | 无 | 指定离屏后仍需保留的下标 |
| `madeWhileShown` | `Predicate<Branch<T,K>>` | 未设置 | 只在靠近可见区域时创建指定项目 |
| `holdRow` | `Supplier<Hold>` | 未绑定 | 调整布局时保持指定行内的参考位置 |
| `keepFocus()` | 无参数 | 关闭 | 点击行时保留输入焦点 |
| `keepAccent()` | 无参数 | 关闭 | 失去焦点后继续使用选中强调色 |
| `onWidth` | `Consumer<Float>` | 无 | 首次布局和视口宽度改变时通知 |
| `rowStyle` | `Attr...` | 默认行样式 | 设置行的外观 |
| `selectionColor` | `int` | 主题色 | 指定选中背景的 ARGB 颜色 |
| `selectionTextColor` | `int` | 主题色 | 指定选中文字的 ARGB 颜色 |
| `itemLabel` | `Function<Branch<T,K>,String>` | 未指定 | 与 rowLabel 共用同一读取函数，后设置的生效 |
| `moveAnimation` | `Animation` | 无 | 指定重新排列项目时的动画 |
| `nearEnd` | `int` | 0 | 设置距离末尾多少行时提醒加载 |
| `endReached` | `IntConsumer` | 无 | 用户滚动接近末尾时报告最后可见下标 |
| `scrollToIndex` | `int, Align, Animation` | 按起点立即定位 | 定位到指定下标，对齐和动画可省略 |
| `scrollBy` | `float` | 按需调用 | 按纵向增量滚动 |
| `scrollToEnd()` | 无参数 | 按需调用 | 定位到末尾 |
| `reveal` | `int, float, float` | 按需调用 | 传入行下标、行内偏移和高度，使指定区域可见 |
| `scrollAxes` | `boolean, boolean` | 仅纵向 | 依次启用横向和纵向滚动 |
| `trackScroll` | `ScrollState` | 未绑定 | 记录位置、滚动上限与目标，支持重新挂载 |
| `scrollSnap` | `ScrollView.Snap` | NONE | 根据子项的 snapAlign 设置吸附规则 |
| `scrollTo` | `float 或 float, float` | 按需调用 | 传纵向偏移或双轴偏移，可追加动画 |
| `followEnd()` | 无参数 | 关闭 | 位于末尾时跟随新增内容 |
| `followAnimation` | `Animation` | 立即定位 | 指定跟随末尾时的动画 |
| `holdPlace()` | 无参数 | 按需调用 | 暂停下一次布局自动跟随 |
| `scrollbars` | `boolean` | 由组件决定 | 控制滚动条的显示，不改变可滚动方向 |
| `scrollbarAxes` | `boolean, boolean` | 双轴 | 分别启用横向和纵向滚动条 |
| `scrollbarInsets` | `Insets` | 四边为 0 | 为滚动条预留边距 |
| `scrollbarStyle` | `ScrollbarStyle` | 组件默认样式 | 指定轨道、滑块及颜色 |
| `keepScrollbars` | `boolean` | true | 控制滚动条是否保持显示 |

`roots` 提供根列表，`key` 在整棵树中唯一，`children` 为叶子返回空列表。`expanded` 保存展开键的集合，`render` 绘制节点内容。可继续设置行高和选中键。默认每层缩进 16，`indent(px)` 调整缩进，`prefix(branch -> ...)` 替换缩进和展开按钮。方向键向右展开或进入子项，向左收起或回到父项，RTL 反向。

```java
record Item(String name, List<Item> children) {}
var root = new Item("植物", List.of(new Item("橡树", List.of())));
var expanded = Ui.newSignal(java.util.Set.of("植物"));
Ui.tree(() -> List.of(root), Item::name, Item::children, expanded,
    item -> Ui.text(item.name())).rowHeight(22).style(S.size(170, 100));
```

## 数据表格 · table {#table}

`<T, K> DataViews.Table<T, K> table(Supplier<List<T>> data, Function<T, K> key, List<DataViews.Column<T>> columns)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `data` | `Supplier<List<T>>` | 必填 | 提供表格行 |
| `key` | `Function<T,K>` | 必填 | 提取稳定且唯一的行键 |
| `columns` | `List<DataViews.Column<T>>` | 必填 | 按显示顺序给出列定义，至少一列 |
| `select` | `Signal<K>` | 未绑定 | 按唯一键绑定单选状态 |
| `selectMany` | `Signal<Set<K>>` | 未绑定 | 按唯一键集合绑定多选状态 |
| `toggles()` | 无参数 | 关闭 | 单击切换选中状态 |
| `toggleAt` | `BiPredicate<T,Point>` | 未设置 | 按项目与点击位置决定是否切换 |
| `dragSelect()` | 无参数 | 关闭 | 拖动指针批量选择 |
| `menuKeepsSelection()` | 无参数 | 关闭 | 打开右键菜单时保留原选择 |
| `rowLabel` | `Function<T,String>` | 未设置 | 提供行名称与键盘搜索文字 |
| `onActivate` | `Consumer<T>` | 无 | 双击或按 Enter 激活项目 |
| `header` | `Predicate<T>` | 无 | 标记吸顶分组标题，标题不参与选择 |
| `keepOffset` | `boolean` | false | 数据前插时维持像素偏移，关闭时以顶部项目为锚点 |
| `reorder` | `BiConsumer<List<Integer>,Integer>` | 关闭 | 接收移动的下标列表与插入位置，和 dragRows 互斥 |
| `dragRows` | `Function<List<Integer>,Object>` | 关闭 | 生成向外拖动的数据，返回 null 时取消 |
| `dragLabel` | `Function<List<Integer>,String>` | 无 | 自定义拖动预览文字 |
| `typeToEdit()` | 无参数 | 关闭 | 键入字符时进入所选行的编辑器 |
| `editChosen()` | 无参数 | 按需调用 | 尝试编辑当前选中行 |
| `scrollbars` | `boolean` | 由组件决定 | 控制滚动条的显示，不改变可滚动方向 |
| `scrollbarAxes` | `boolean, boolean` | 双轴 | 分别启用横向和纵向滚动条 |
| `scrollbarInsets` | `Insets` | 四边为 0 | 为滚动条预留边距 |
| `scrollbarStyle` | `ScrollbarStyle` | 组件默认样式 | 指定轨道、滑块及颜色 |
| `keepScrollbars` | `boolean` | true | 控制滚动条是否保持显示 |
| `rowHeight` | `float` | 20 | 指定数据行高度 |
| `roundRows()` | 无参数 | 关闭 | 启用圆角行样式 |
| `columns` | `Signal<TableLayout>` | 未绑定 | 按列 ID 保存排列顺序和宽度 |
| `sort` | `Signal<SortOrder>` | 未绑定 | 绑定单列排序状态 |
| `sortBy` | `Signal<List<SortOrder>>` | 未绑定 | 绑定按优先级排列的多列排序条件 |
| `sortBy(index, descending)` | `int, boolean` | 按需调用 | 按原始列下标排序，true 表示降序 |
| `virtualColumns()` | 无参数 | 关闭 | 只构建视口附近的列 |
| `frozenColumns` | `int` | 按列定义 | 指定冻结的前缀列数 |
| `headerCell` | `BiConsumer<Node,Integer>` | 默认表头 | 按列下标设置表头节点 |
| `headerMenu` | `BiConsumer<Menu,Integer>` | 无 | 按列设置表头菜单 |
| `cellMenu` | `CellMenu<T>` | 无 | 按行列设置右键菜单 |
| `cellSelect` | `Signal<ColumnRange>` | 未绑定 | 结合行选择绑定单元格选区 |
| `cellsStyle` | `CellsStyle` | 默认样式 | 设置单元格选区外观 |
| `selectColumns` | `String, String` | 按需调用 | 用起止列 ID 指定范围 |
| `moveColumn` | `int, int` | 按需调用 | 将指定列移动到插入位置 |
| `resizeColumn` | `int, float` | 按需调用 | 调整列宽，受宽度限制约束 |
| `fitColumn` | `int` | 按需调用 | 按已挂载内容计算合适宽度 |
| `列 id` | `String` | 标题 | 列布局持久化所用的唯一键 |
| `列 minWidth` | `float` | 0 | 设置最小列宽 |
| `列 maxWidth` | `float` | 不限制 | 设置最大列宽，非正值解除上限 |
| `列 align` | `Align` | START | 设置单元格内容对齐 |
| `列 sortable` | `boolean` | 取决于比较器 | 控制是否允许交互排序 |
| `列 fixed` | `boolean` | false | 禁止移动和调整列宽 |
| `列 frozen` | `boolean` | false | 固定开头连续的列 |
| `列 rowHeader` | `boolean` | false | 将此列标为行标题 |

`data` 提供行，`key` 提取行键，`columns` 至少包含一列。默认宽度为各列之和，高 140。`sortBy(列下标, 降序)` 控制排序，`select` 绑定行键，`body()` 访问虚拟列表。

```java
record Row(int id, String name) {}
var rows = List.of(new Row(1, "Oak"), new Row(2, "Birch"));
var name = DataViews.Column.text("名称", 120, Row::name);
var table = Ui.table(() -> rows, Row::id, List.of(name));
table.sortBy(0, false);
```

`DataViews.Column.text` 按字符串排序，忽略大小写。自定义列用 `new DataViews.Column<>(标题, 宽度, 绘制回调, 比较器)`，宽度为 0 的列共享剩余空间，比较器传 `null` 时默认禁用排序。创建表格前，可在列上链式调用 `id`、`minWidth`、`maxWidth`、`align`、`sortable`、`fixed`、`rowHeader`、`frozen`。`fixed(true)` 锁定拖动与调整宽度，`frozen(true)` 固定连续前缀列。双击列边缘按已挂载内容适配宽度。

### 表格列与单元格

- `virtualColumns()` 只挂载视口内的列，`frozenColumns(n)` 固定前 n 列。表头与表体同步横向移动。
- 拖动表头可调整顺序，拖动末端可调宽。用 `columns(signal)` 绑定 `DataViews.TableLayout`，按列 ID 保存顺序和宽度，ID 默认使用标题。也可以调用 `moveColumn(from, slot)`、`resizeColumn(i, width)`。
- `sort(signal)` 绑定一个 `DataViews.SortOrder`，`sortBy(signal)` 绑定排序列表，Shift 或 Ctrl 单击依次追加、反转、移除排序条件，多列排序时表头显示优先级。同时绑定单列时它跟随首个条件。排序下标对应原始列定义。
- `headerCell((node, i) -> ...)` 自定义表头，`headerMenu((menu, i) -> ...)` 与 `cellMenu((menu, item, i) -> ...)` 配置右键菜单。
- `selectMany(rows).cellSelect(range)` 将行选区与列范围组合成矩形。范围信号保存 `DataViews.ColumnRange`，起止值为列标题。`selectColumns(from, to)`、`selectedColumns()`、`cellSelected(key, i)` 设置和查询选区。可用 `cellsStyle(new DataViews.CellsStyle(cell, cellText, row, stripe))` 配色。
- 行或单元格中已有文本编辑器时，`editChosen()` 或 F2 将焦点移入编辑器。`typeToEdit()` 允许从表格直接输入首字符替换原文。

## 树形表格 · outlineTable {#outlinetable}

`<T, K> DataViews.Table<T, K> outlineTable(Supplier<List<T>> roots, Function<T, K> key, Function<T, List<T>> children, Signal<Set<K>> expanded, List<DataViews.Column<T>> columns)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `roots` | `Supplier<List<T>>` | 必填 | 提供根行 |
| `key` | `Function<T,K>` | 必填 | 提取树内唯一的行键 |
| `children` | `Function<T,List<T>>` | 必填 | 读取子行 |
| `expanded` | `Signal<java.util.Set<K>>` | 必填 | 绑定展开键集合 |
| `columns` | `List<DataViews.Column<T>>` | 必填 | 列定义，首列为缩进和展开按钮预留空间 |
| `indent` | `float` | 16 | 指定每一层的缩进 |
| `prefix` | `Consumer<Branch<T,K>>` | 无 | 在树节点前添加自定义内容 |
| `select` | `Signal<K>` | 未绑定 | 按唯一键绑定单选状态 |
| `selectMany` | `Signal<Set<K>>` | 未绑定 | 按唯一键集合绑定多选状态 |
| `toggles()` | 无参数 | 关闭 | 单击切换选中状态 |
| `toggleAt` | `BiPredicate<T,Point>` | 未设置 | 按项目与点击位置决定是否切换 |
| `dragSelect()` | 无参数 | 关闭 | 拖动指针批量选择 |
| `menuKeepsSelection()` | 无参数 | 关闭 | 打开右键菜单时保留原选择 |
| `rowLabel` | `Function<T,String>` | 未设置 | 提供行名称与键盘搜索文字 |
| `onActivate` | `Consumer<T>` | 无 | 双击或按 Enter 激活项目 |
| `header` | `Predicate<T>` | 无 | 标记吸顶分组标题，标题不参与选择 |
| `keepOffset` | `boolean` | false | 数据前插时维持像素偏移，关闭时以顶部项目为锚点 |
| `reorder` | `BiConsumer<List<Integer>,Integer>` | 关闭 | 接收移动的下标列表与插入位置，和 dragRows 互斥 |
| `dragRows` | `Function<List<Integer>,Object>` | 关闭 | 生成向外拖动的数据，返回 null 时取消 |
| `dragLabel` | `Function<List<Integer>,String>` | 无 | 自定义拖动预览文字 |
| `typeToEdit()` | 无参数 | 关闭 | 键入字符时进入所选行的编辑器 |
| `editChosen()` | 无参数 | 按需调用 | 尝试编辑当前选中行 |
| `scrollbars` | `boolean` | 由组件决定 | 控制滚动条的显示，不改变可滚动方向 |
| `scrollbarAxes` | `boolean, boolean` | 双轴 | 分别启用横向和纵向滚动条 |
| `scrollbarInsets` | `Insets` | 四边为 0 | 为滚动条预留边距 |
| `scrollbarStyle` | `ScrollbarStyle` | 组件默认样式 | 指定轨道、滑块及颜色 |
| `keepScrollbars` | `boolean` | true | 控制滚动条是否保持显示 |
| `rowHeight` | `float` | 20 | 指定数据行高度 |
| `roundRows()` | 无参数 | 关闭 | 启用圆角行样式 |
| `columns` | `Signal<TableLayout>` | 未绑定 | 按列 ID 保存排列顺序和宽度 |
| `sort` | `Signal<SortOrder>` | 未绑定 | 绑定单列排序状态 |
| `sortBy` | `Signal<List<SortOrder>>` | 未绑定 | 绑定按优先级排列的多列排序条件 |
| `sortBy(index, descending)` | `int, boolean` | 按需调用 | 按原始列下标排序，true 表示降序 |
| `virtualColumns()` | 无参数 | 关闭 | 只构建视口附近的列 |
| `frozenColumns` | `int` | 按列定义 | 指定冻结的前缀列数 |
| `headerCell` | `BiConsumer<Node,Integer>` | 默认表头 | 按列下标设置表头节点 |
| `headerMenu` | `BiConsumer<Menu,Integer>` | 无 | 按列设置表头菜单 |
| `cellMenu` | `CellMenu<T>` | 无 | 按行列设置右键菜单 |
| `cellSelect` | `Signal<ColumnRange>` | 未绑定 | 结合行选择绑定单元格选区 |
| `cellsStyle` | `CellsStyle` | 默认样式 | 设置单元格选区外观 |
| `selectColumns` | `String, String` | 按需调用 | 用起止列 ID 指定范围 |
| `moveColumn` | `int, int` | 按需调用 | 将指定列移动到插入位置 |
| `resizeColumn` | `int, float` | 按需调用 | 调整列宽，受宽度限制约束 |
| `fitColumn` | `int` | 按需调用 | 按已挂载内容计算合适宽度 |
| `列 id` | `String` | 标题 | 列布局持久化所用的唯一键 |
| `列 minWidth` | `float` | 0 | 设置最小列宽 |
| `列 maxWidth` | `float` | 不限制 | 设置最大列宽，非正值解除上限 |
| `列 align` | `Align` | START | 设置单元格内容对齐 |
| `列 sortable` | `boolean` | 取决于比较器 | 控制是否允许交互排序 |
| `列 fixed` | `boolean` | false | 禁止移动和调整列宽 |
| `列 frozen` | `boolean` | false | 固定开头连续的列 |
| `列 rowHeader` | `boolean` | false | 将此列标为行标题 |

前三个参数分别提供根数据、唯一键和子列表。`expanded` 保存展开键，`columns` 控制各列。首列要为缩进与展开按钮预留宽度。

```java
record Item(String name, List<Item> children) {}
var root = new Item("植物", List.of(new Item("橡树", List.of())));
var expanded = Ui.newSignal(java.util.Set.of("植物"));
var column = DataViews.Column.text("分类", 170, Item::name);
Ui.outlineTable(() -> List.of(root), Item::name, Item::children,
    expanded, List.of(column));
```
