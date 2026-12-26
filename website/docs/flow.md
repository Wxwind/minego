# 结构控制

结构控制决定 UI 树中哪些节点存在、哪些节点可以复用。它不是一种可见控件，而是把已有的[组件](./components.md)组织成响应式子树。

只改变文字、颜色等属性时，优先使用[响应式绑定](./reactivity.md)；只有节点需要出现、消失或换成另一组控件时，才使用结构函数。

## 选择合适的方式

| 使用场景 | 方法 | 更新范围 |
| --- | --- | --- |
| 只改变显示的文字或样式 | `Ui.text(() -> ...)`、`style(() -> ...)` | 更新已有节点，保留状态 |
| 仅切换可见性 | `visible(条件)`、`hidden(条件)` | 保留节点，不重建分支 |
| 两个条件分支 | [`Ui.show`](#show) | 条件切换时替换分支 |
| 多行数据 | [`Ui.forEach`](#foreach) | 按稳定键匹配各行 |
| 根据一个键切换详情 | [`Ui.dynamicOn`](#dynamicon) | 键变化时重建内容 |
| 多个信号共同决定结构 | [`Ui.dynamic`](#dynamic) | 构建回调追踪的依赖变化时重建 |

## 条件分支 · show {#show}

`ShowNode show(Supplier<Boolean> condition, Runnable yes, Runnable no)`

`ShowNode show(Supplier<Boolean> condition, Runnable yes)`

`condition` 提供当前条件；`yes` 构建为真时的内容，`no` 构建为假时的内容。省略 `no` 时，条件为假就没有内容。

```java
var expanded = Ui.newSignal(false);
Ui.column().style(S.gap(6)).children(() -> {
    Ui.checkbox(expanded, "显示详情");
    Ui.show(expanded::get,
        () -> Ui.text("栖息地：森林"),
        () -> Ui.text("详情已收起"));
});
```

切换条件会替换旧分支。把需要跨分支保留的信号放到 `show` 外面；若只是暂时隐藏现有节点，使用[可见性配置](./nodes.md)。

## 按键循环 · forEach {#foreach}

`<T, K> ForNode<T, K> forEach(Supplier<? extends List<T>> source, Function<T, K> key, Consumer<T> row)`

`source` 提供列表，`key` 提取稳定键，`row` 构建每个条目。以下示例需导入 `java.util.List`。点击排序时，两行交换位置，各自的勾选状态保持不变。

```java
record Entry(int id, String name) {}
var rows = Ui.newSignal(List.of(new Entry(1, "橡树"), new Entry(2, "白桦")));
Ui.column().style(S.gap(4)).children(() -> {
    Ui.button("反向排序").onClick(() -> rows.update(old -> List.copyOf(old.reversed())));
    Ui.forEach(rows::get, Entry::id, item -> {
        var marked = Ui.newSignal(false);
        Ui.checkbox(marked, item.name());
    });
});
```

- 键相同且条目内容经 `Objects.deepEquals` 比较相等时，复用原行；相同 ID 对应内容变化时，重新构建该行。
- 重复键保留第一次出现的条目。可排序列表应使用稳定 ID，而不是行号。
- 需要跨数据刷新保留的勾选状态，应放在列表外并按 ID 保存。
- 大量数据请使用[搜索和虚拟列表](./lists.md)。

## 按键切换子树 · dynamicOn {#dynamicon}

`<T> DynamicNode<T> dynamicOn(Supplier<T> key, Consumer<T> renderer)`

`key` 提供决定分支的值；`renderer` 接收该值并构建内容。只追踪键函数读取的依赖，渲染回调中的直接读取不会成为触发重建的键依赖。

```java
var selected = Ui.newSignal("村庄");
Ui.dynamicOn(selected::get, name -> Ui.text("地点：" + name));
```

适合只有选中项、页面 ID 等变化时才需要替换的详情区。如果其他值也需要随信号变化，请在渲染回调内为具体节点设绑定。

## 追踪式子树 · dynamic {#dynamic}

`DynamicTrackedNode dynamic(Runnable renderer)`

构建函数中直接读取的依赖变化时，重新创建整个子树，适合多个信号和普通 Java 控制语句共同决定结构的场景。

```java
var advanced = Ui.newSignal(false);
Ui.dynamic(() -> {
    Ui.text("设置");
    if (advanced.get()) Ui.text("高级选项");
});
```

不要用它包装整个界面来更新文字、数值或颜色，否则无关节点也可能重建并丢失焦点或局部状态。

## 结构与生命周期

分支或行节点销毁时，其作用域拥有的绑定和清理回调随之释放。需要保持的状态应定义在外层；需要随分支释放的外部订阅使用 `Ui.onCleanup`。参见[响应式状态](./reactivity.md)、[界面生命周期](./screen.md)和[进出场过渡](./transitions.md)。
