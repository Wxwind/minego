# 导航与折叠

标签页和侧栏负责选择，展示哪个内容区域由共享信号决定。

[组件总览与导入](../components.md) · [节点通用配置](../nodes.md)

## 工具栏 · toolbar {#toolbar}

`Node toolbar(Runnable content)`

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

`path` 从根到当前页依次排列，最后一项为当前页文本。点击前面的按钮会把从 0 开始的下标传给 `choose`。路径改变时用 `dynamicOn` 重建。

```java
var index = Ui.newSignal(2);
Ui.breadcrumbs(List.of("图鉴", "植物", "橡树"), index::set);
```

## 标签栏 · tabs {#tabs}

`Node tabs(Signal<Integer> index, String... labels)`

`index` 是从 0 开始的选中下标。标签按传参顺序显示，点击或键盘聚焦可切换。与 `tabPanels` 使用同一信号。

```java
var tab = Ui.newSignal(0);
Ui.tabs(tab, "说明", "配方");
```

## 标签面板 · tabPanels {#tabpanels}

`Node tabPanels(Signal<Integer> index, Runnable... panels)`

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

必须建在 `sidebar` 内，`id` 写入所属侧栏的选中信号，`label` 是可见名称。同一侧栏中使用不同 ID。

```java
Ui.sidebar(Ui.newSignal("map"), () -> Ui.sidebarItem("map", "地图"));
```

## 侧栏分组 · sidebarSection {#sidebarsection}

`Node sidebarSection(String title, Signal<Boolean> open, Runnable content)`

`title` 为分组名，`open` 决定初始展开状态。`content` 在展开时创建，内部仍可使用 `sidebarItem`。

```java
Ui.sidebar(Ui.newSignal("oak"), () ->
    Ui.sidebarSection("植物", Ui.newSignal(true), () -> Ui.sidebarItem("oak", "橡树")));
```

## 折叠区 · collapsible {#collapsible}

`Node collapsible(String title, Signal<Boolean> open, Runnable content)`

`title` 显示在按钮上，`open` 双向控制展开状态。折叠时移除内容分支，重新展开会再次执行 `content`。

```java
Ui.collapsible("高级设置", Ui.newSignal(false), () -> Ui.text("调试选项"));
```

## 手风琴容器 · accordion {#accordion}

`Node accordion(Runnable content)`

`content` 创建纵向焦点组，默认间距 2。每个子项独立控制开合，可同时展开多个。

```java
Ui.accordion(() -> {
    Ui.accordionItem("装备", Ui.newSignal(true), () -> Ui.text("头盔"));
    Ui.accordionItem("材料", Ui.newSignal(false), () -> Ui.text("铁锭"));
});
```

## 手风琴条目 · accordionItem {#accordionitem}

`Node accordionItem(String title, Signal<Boolean> open, Runnable content)`

配置标题、开关信号与内容回调。内部使用 `collapsible`，可从外部对 `open` 调用 `set(false)` 收起。

```java
var open = Ui.newSignal(true);
Ui.accordion(() -> Ui.accordionItem("奖励", open, () -> Ui.text("经验 +10")));
```
