# 导航与折叠

标签页和侧栏负责选择，展示哪个内容区域由共享信号决定。

[组件总览与导入](../components.md) · [节点通用配置](../nodes.md)

## 工具栏 · toolbar {#toolbar}

`Node toolbar(Runnable content)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `content` | `Runnable` | 必填 | 构建工具栏内的操作项 |

`content` 创建横向焦点组。默认垂直居中，背景用主题表面色，内边距和间距取主题间距。

```java
var zoom = Ui.newSignal(1);
Ui.toolbar(() -> {
    Ui.button("放大").onClick(() -> zoom.update(n -> n + 1));
    Ui.button("还原").onClick(() -> zoom.set(1));
});
```

## 面包屑 · breadcrumbs {#breadcrumbs}

`Node breadcrumbs(List<String> path, IntConsumer choose)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `path` | `List<String>` | 必填 | 依次提供路径名称 |
| `choose` | `IntConsumer` | 必填 | 选择路径时接收从 0 开始的下标 |

`path` 从根到当前页依次排列，最后一项为当前页文本。点击前面的按钮会把从 0 开始的下标传给 `choose`。路径改变时用 `dynamicOn` 重建。

```java
var index = Ui.newSignal(2);
Ui.breadcrumbs(List.of("图鉴", "植物", "橡树"), index::set);
```

## 标签栏 · tabs {#tabs}

`ChoiceBar tabs(Signal<Integer> index, String... labels)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `index` | `Signal<Integer>` | 必填 | 从 0 开始的选中下标，初始值由信号提供 |
| `labels` | `String...` | 必填 | 按显示顺序给出各项文字 |
| `fillEqually()` | 无参数 | 按内容宽度 | 将可用宽度等分 |
| `choice(i)` | `int` | 越界返回 null | 获取单项节点，用于设置禁用状态和样式 |
| `item` | `String, Runnable` | 无 | 追加有名称和自定义内容的选项 |
| `bind` | `Supplier<List<K>>, Function<K,String>, Consumer<K>` | 无 | 按动态数据构建选项，提供名称和内容 |
| `onClose` | `IntConsumer` | 无 | 接收请求关闭的下标，由调用方更新数据 |
| `reorder` | `BiConsumer<Integer,Integer>` | 无 | 拖动后报告原位置和插入位置 |
| `tab` | `String, Runnable` | 按需调用 | 创建选项并返回节点，便于设置样式或禁用状态 |
| `closeButton()` | 无参数 | 在选项内容内调用 | 创建关闭按钮，配合 onClose 使用 |

`index` 是从 0 开始的选中下标。标签按传参顺序显示，点击或键盘聚焦可切换。与 `tabPanels` 使用同一信号。

```java
var tab = Ui.newSignal(0);
Ui.tabs(tab, "说明", "配方");
```

`choice(i)` 返回单个标签，`fillEqually()` 等分可用宽度。`Ui.tabsBase(tab).item(name, content)` 可自定义标签内容。需要关闭或拖动时，用 `bind` 绑定具有唯一键的列表，回调负责写回列表。保留的标签会复用原节点。

```java
var selected = Ui.newSignal(0);
var pages = Ui.newSignal(List.of("地图", "角色", "笔记"));
var tabs = Ui.tabsBase(selected);
tabs.bind(pages::get, key -> key, key -> {
        Ui.text(key);
        tabs.closeButton().children(() -> Ui.text("×"));
    })
    .onClose(i -> {
        var next = new java.util.ArrayList<>(pages.peek());
        next.remove(i);
        pages.set(List.copyOf(next));
    })
    .reorder((from, to) -> {
        var next = new java.util.ArrayList<>(pages.peek());
        var page = next.remove(from.intValue());
        next.add(to > from ? to - 1 : to, page);
        pages.set(List.copyOf(next));
    });
```

`onClose` 启用关闭按钮、Delete 和退格键。关闭选中项后优先选择右邻，最后一项关闭时回到左邻。`reorder` 的目标位置是移除前的插入位置，列表长度代表末尾。拖动完成后选中被拖动的标签。动态内容区可用 `Ui.dynamicOn` 同时读取列表和下标，处理空列表。

## 标签面板 · tabPanels {#tabpanels}

`Node tabPanels(Signal<Integer> index, Runnable... panels)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `index` | `Signal<Integer>` | 必填 | 与标签栏共享的选中下标 |
| `panels` | `Runnable...` | 必填 | 按标签顺序提供每页的内容构建函数 |

按 `index` 调用对应的内容回调，越界时不创建内容。切换时替换分支，需要持久保存的信号放在外层。

```java
var tab = Ui.newSignal(0);
Ui.column().children(() -> {
    Ui.tabs(tab, "说明", "配方");
    Ui.tabPanels(tab, () -> Ui.text("物品详情"), () -> Ui.text("合成材料"));
});
```

## 侧边栏 · sidebar {#sidebar}

`Sidebar sidebar(Signal<String> selected, Runnable content)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `selected` | `Signal<String>` | 必填 | 绑定当前选中项的 ID |
| `content` | `Runnable` | 必填 | 构建侧栏项或分组 |

`selected` 是当前选项的字符串 ID。用 `content` 创建侧栏项和分组，右侧详情可用 `dynamicOn` 订阅 ID。

```java
var page = Ui.newSignal("home");
Ui.row().children(() -> {
    Ui.sidebar(page, () -> {
        Ui.sidebarItem("home", "首页");
        Ui.sidebarItem("notes", "笔记");
    });
    Ui.dynamicOn(page::get, id -> Ui.text(id.equals("home") ? "欢迎" : "我的笔记"));
});
```

## 侧栏项 · sidebarItem {#sidebaritem}

`Node sidebarItem(String id, String label)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `id` | `String` | 必填 | 与侧栏选中信号比较的唯一标识 |
| `label` | `String` | 必填 | 显示名称 |

必须建在 `sidebar` 内，`id` 写入所属侧栏的选中信号，`label` 是可见名称。同一侧栏中使用不同 ID。

```java
Ui.sidebar(Ui.newSignal("map"), () -> Ui.sidebarItem("map", "地图"));
```

## 侧栏分组 · sidebarSection {#sidebarsection}

`Node sidebarSection(String title, Signal<Boolean> open, Runnable content)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `title` | `String` | 必填 | 点击标题切换展开状态 |
| `open` | `Signal<Boolean>` | 必填 | 绑定展开状态，true 表示展开 |
| `content` | `Runnable` | 必填 | 构建展开区域的内容 |

`title` 为分组名，`open` 决定初始展开状态。`content` 在展开时创建，内部仍可使用 `sidebarItem`。

```java
Ui.sidebar(Ui.newSignal("oak"), () ->
    Ui.sidebarSection("植物", Ui.newSignal(true), () -> Ui.sidebarItem("oak", "橡树")));
```

## 折叠区 · collapsible {#collapsible}

`Node collapsible(String title, Signal<Boolean> open, Runnable content)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `title` | `String` | 必填 | 点击标题切换展开状态 |
| `open` | `Signal<Boolean>` | 必填 | 绑定展开状态，true 表示展开 |
| `content` | `Runnable` | 必填 | 构建展开区域的内容 |

`title` 显示在按钮上，`open` 双向控制展开状态。折叠时移除内容分支，重新展开会再次执行 `content`。

```java
Ui.collapsible("高级设置", Ui.newSignal(false), () -> Ui.text("调试选项"));
```

## 手风琴容器 · accordion {#accordion}

`Node accordion(Runnable content)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `content` | `Runnable` | 必填 | 创建折叠条目，方向键在标题间移动 |

`content` 创建纵向焦点组，默认间距 2。每个子项独立控制开合，可同时展开多个。

```java
Ui.accordion(() -> {
    Ui.accordionItem("装备", Ui.newSignal(true), () -> Ui.text("头盔"));
    Ui.accordionItem("材料", Ui.newSignal(false), () -> Ui.text("铁锭"));
});
```

## 手风琴条目 · accordionItem {#accordionitem}

`Node accordionItem(String title, Signal<Boolean> open, Runnable content)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `title` | `String` | 必填 | 点击标题切换展开状态 |
| `open` | `Signal<Boolean>` | 必填 | 绑定展开状态，true 表示展开 |
| `content` | `Runnable` | 必填 | 构建展开区域的内容 |

配置标题、开关信号与内容回调。内部使用 `collapsible`，可从外部对 `open` 调用 `set(false)` 收起。

```java
var open = Ui.newSignal(true);
Ui.accordion(() -> Ui.accordionItem("奖励", open, () -> Ui.text("经验 +10")));
```
