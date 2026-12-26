# 滚动、列表与表格

选择控件时先看行高和数据量。小型变高列表用滚动容器，大量定高行用虚拟列表。组合示例见[搜索和虚拟列表](../lists.md)。

[组件总览与导入](../components.md) · [节点通用配置](../nodes.md)

## 滚动容器 · scrollView {#scrollview}

`ScrollView scrollView()`

默认纵向布局，给视口设置有限高度。`scrollTo(y)` 指定纵向偏移，`reveal(node)` 让子项可见，`followEnd()` 用于跟随末尾。`trackScroll` 绑定外部位置对象，同一个对象同时只能绑定一个活动视图。

```java
var state = new ScrollState();
Ui.scrollView().trackScroll(state).scrollbars(true)
    .style(S.size(160, 80)).children(() -> {
        for (int i = 1; i <= 20; i++) Ui.text("第 " + i + " 行");
    });
```

`scrollbarStyle(宽度, 最小长度, 颜色)` 默认 `2, 4, 0x99757575`。`scrollbarInsets` 调整边距，`keepScrollbars` 默认开启。`scrollbarAxes` 当前只使用纵向参数。`scrollSnap` 默认为 `NONE`，还可选 `MANDATORY`、`PROXIMITY`、`PAGED`，子项用 `snapAlign` 指定对齐。

## 虚拟列表 · list {#list}

`<T, K> VirtualList<T, K> list(Supplier<? extends List<T>> data, Function<T, K> key, Consumer<T> row)`

`data` 提供列表，`key` 提取唯一键，`row` 构建行。默认行高 20，`rowHeight` 设为有限正数。`select` 绑定键值，`scrollToIndex` 定位到从 0 开始的下标。

```java
var items = List.of("橡树", "白桦", "云杉");
Ui.list(() -> items, s -> s, s -> Ui.text(s)).rowHeight(22)
    .select(Ui.newSignal("橡树")).style(S.size(160, 44));
```

`itemCount()` 查看去重后的数量，`mountedCount()` 查看当前挂载数，`mounted(key)` 查找挂载节点，离屏时可能返回 `null`。

## 虚拟网格 · gridView {#gridview}

`<T, K> VirtualList<T, K> gridView(Supplier<? extends List<T>> data, Function<T, K> key, Consumer<T> cell)`

`data` 和 `key` 控制数据与身份，`cell` 构建每格。默认格宽 72、高 56，`cellSize(w, h)` 修改尺寸，`columnCount()` 读取布局后的列数。可用 `select` 绑定选择。

```java
Ui.gridView(() -> List.of("林", "海", "山"), s -> s, s -> Ui.avatar(s, 24))
    .cellSize(36, 36).style(S.size(120, 72));
```

## 树形列表 · tree {#tree}

`<T, K> VirtualList<DataViews.Branch<T, K>, K> tree(Supplier<List<T>> roots, Function<T, K> key, Function<T, List<T>> children, Signal<Set<K>> expanded, Consumer<T> render)`

`roots` 提供根列表，`key` 在整棵树中唯一，`children` 为叶子返回空列表。`expanded` 保存展开键的集合，`render` 绘制节点内容。可继续设置行高和选中键。

```java
record Item(String name, List<Item> children) {}
var root = new Item("植物", List.of(new Item("橡树", List.of())));
var expanded = Ui.newSignal(java.util.Set.of("植物"));
Ui.tree(() -> List.of(root), Item::name, Item::children, expanded,
    item -> Ui.text(item.name())).rowHeight(22).style(S.size(170, 100));
```

## 数据表格 · table {#table}

`<T, K> DataViews.Table<T, K> table(Supplier<List<T>> data, Function<T, K> key, List<DataViews.Column<T>> columns)`

`data` 提供行，`key` 提取行键，`columns` 至少包含一列。默认宽度为各列之和，高 140。`sortBy(列下标, 降序)` 控制排序，`select` 绑定行键，`body()` 访问虚拟列表。

```java
record Row(int id, String name) {}
var rows = List.of(new Row(1, "Oak"), new Row(2, "Birch"));
var name = DataViews.Column.text("名称", 120, Row::name);
var table = Ui.table(() -> rows, Row::id, List.of(name));
table.sortBy(0, false);
```

`DataViews.Column.text` 按字符串排序，忽略大小写。自定义列用 `new DataViews.Column<>(标题, 宽度, 绘制回调, 比较器)`，宽度必须是有限正数，比较器传 `null` 禁用该列排序。

## 树形表格 · outlineTable {#outlinetable}

`<T, K> DataViews.Table<T, K> outlineTable(Supplier<List<T>> roots, Function<T, K> key, Function<T, List<T>> children, Signal<Set<K>> expanded, List<DataViews.Column<T>> columns)`

前三个参数分别提供根数据、唯一键和子列表。`expanded` 保存展开键，`columns` 控制各列。首列要为缩进与展开按钮预留宽度。

```java
record Item(String name, List<Item> children) {}
var root = new Item("植物", List.of(new Item("橡树", List.of())));
var expanded = Ui.newSignal(java.util.Set.of("植物"));
var column = DataViews.Column.text("分类", 170, Item::name);
Ui.outlineTable(() -> List.of(root), Item::name, Item::children,
    expanded, List.of(column));
```
