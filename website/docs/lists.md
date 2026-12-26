# 搜索和虚拟列表

十几行且高度不一的内容可以用 `scrollView` 配合 `forEach`。图鉴、排行榜等大量固定高度的行适合 `Ui.list`。它只为可见区域和附近的缓冲行创建节点。

## 筛选图鉴条目

在 `view()` 中使用，额外导入 `java.util.List`。数据变化时，筛选结果、命中总数和列表一起更新。

```java
record Species(int id, String name) {}
var all = Ui.newSignal(List.of(
    new Species(1, "橡树"), new Species(2, "白桦"),
    new Species(3, "深色橡树"), new Species(4, "云杉")));
var query = Ui.newSignal("");
var selected = Ui.newSignal(-1);
var matches = Ui.newMemo(() -> {
    String term = query.get().strip();
    return all.get().stream().filter(s -> s.name().contains(term)).toList();
});

Ui.column().style(S.gap(6), S.width(190)).children(() -> {
    Ui.searchField(query).style(S.width(180), S.height(20));
    Ui.textf("匹配 %d 项", Ui.newMemo(() -> matches.get().size()));
    Ui.show(() -> matches.get().isEmpty(), () -> Ui.text("没有匹配的条目"));
    var list = Ui.list(matches::get, Species::id, s -> Ui.text(s.name()))
        .rowHeight(22).select(selected);
    list.style(S.width(180), S.height(66));
    Ui.watch(query::get, (next, old) -> list.scrollTo(0));
    Ui.textf("选中 ID：%d", selected);
});
```

输入「橡」后应看到两项。这里 `-1` 表示尚未选择。选中项按 ID 存在列表外，筛选后即使该项不可见也可能保留原值。如果操作只适用于当前结果，提交前重新检查选中 ID 是否仍在结果中。

## 控制滚动和尺寸

- `rowHeight(22)` 指定每行高度，`S.height(66)` 给视口留出三行空间。行内按钮、图片和内边距都要算入行高。
- `list.scrollToIndex(i)` 定位到第 i 项，`list.scrollTo(0)` 回到顶部。
- `Ui.gridView(...).cellSize(72, 56)` 用于等尺寸卡片，列数随可用宽度变化。
- `itemCount()` 是去重后的数据量，`mountedCount()` 是当前挂载量。离屏控件可能释放，使用稳定 ID 保存编辑状态。

虚拟化减少节点数量。筛选仍会遍历数据源，昂贵的数据加工应放在渲染回调之外。
