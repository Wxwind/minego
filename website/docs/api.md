# API 索引

以下按任务列出常用入口。除完整类示例外，代码块默认写在 `MineGoScreen.view()` 中，沿用[快速开始](./getting-started.md)的导入。`Ui` 位于 `top.wxwind.minego`，其余包名以下表为准，均相对于这个根包。

## 从 MyGo 迁移

| MyGo 原生 UI | MineGo UI | 关键差异 |
| --- | --- | --- |
| 窗口 View 函数 | `minecraft.MineGoScreen.view()` | Minecraft 管理窗口与帧循环 |
| `ui.Column().Children` | `Ui.column().children` | Java Lambda 构建子节点 |
| `ui.Textf` | `Ui.textf` | 使用 Java 的 `String.format`，可传信号 |
| `ui.NewSignal` | `Ui.newSignal` | 类型为 `reactive.Signal<T>`，写入限定在客户端线程 |
| `ui.For` | `Ui.forEach` | Java 函数分别提供列表、键和行内容 |
| `s.Width(s.Fill)` | `S.width(Length.FILL)` | `style.S` 和 `style.Length` 使用 GUI 尺寸 |
| `ui.LightTheme()`、`ui.DarkTheme()` | [`Theme.light()`、`Theme.dark()`](./theme.md) | 使用不可变链式配置 |
| 动画过渡 | `motion.Transition.builder()` | 用 `S.animate` 应用到节点 |

## 按任务查找

[全部组件与配置](./components.md) · [节点事件与菜单](./nodes.md) · [结构控制](./flow.md) · [动画与过渡](./motion.md)

下表的方法由 `Ui` 提供。组件的后续配置方法位于 `widget` 包的对应类或基类 `node.Node`。

| 任务 | 常用方法 | 示例 |
| --- | --- | --- |
| 读写和派生 | `newSignal`、`newMemo`、`untrack`、`newSelector` | [状态](./reactivity.md) |
| 观察和释放 | `watch`、`effect`、`onCleanup` | [作用域](./reactivity.md) |
| 切换和循环 | `show`、`dynamicOn`、`dynamic`、`forEach` | [结构控制](./flow.md) |
| 分配空间 | `box`、`row`、`column`、`spacer`、`divider`、`grid`、`zStack` | [布局](./layout.md) |
| 组织页面 | `tabs`、`tabPanels`、`sidebar`、`sidebarItem`、`breadcrumbs`、`collapsible`、`accordion` | [标签页](./widgets.md) |
| 操作和输入 | `button`、`primaryButton`、`form`、`field`、`textInput`、`select`、`checkbox` | [表单](./widgets.md) |
| 滚动和数据 | `scrollView`、`list`、`gridView`、`table`、`tree` | [虚拟列表](./lists.md) |
| 浮层反馈 | `overlay`、`dialog`、`dialogFor`、`dialogBase`、`alertDialog`、`popover`、`popoverBase`、`toastViewport`、`toastViewportBase`、`toast`、`toastAction`、`addToast`、`closeToast` | [弹窗](./layers.md) |
| 进度和动效 | `spinner`、`meter`、`progressBar`、`newAnimated`、`onFrame`、`newTimeline` | [动画](./motion.md) |

## 图片、图标与文本

```java
var texture = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
    "examplemod", "textures/gui/emblem.png");
Ui.row().style(S.gap(6), S.align(Align.CENTER)).children(() -> {
    Ui.image(() -> texture, 32, 32).style(S.width(16), S.height(16));
    Ui.text(Component.translatable("screen.examplemod.collection"));
});
```

示例使用自己的 32 × 32 像素图片，放在 `src/main/resources/assets/examplemod/textures/gui/emblem.png`，显示尺寸为 16 × 16。翻译键放在对应语言文件中。使用 `Ui.icon` 加载 [SVG 图标](./components/display.md#svg)时，只需传入资源位置或已解析的 `Svg`。自定义绘制见 [`Ui.canvas`](./components/display.md#canvas)。

## 链式调用顺序

`Node.style(...)` 通常返回基类 `Node`。先调用具体控件的方法，例如 `textInput(...).placeholder(...).style(...)`。如果后续还要调用 `scrollToIndex`，把 `Ui.list(...)` 返回值先存入变量，再单独设样式。
