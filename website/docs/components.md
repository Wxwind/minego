# 组件总览

按用途浏览 MineGo UI 的全部 UI 组件。点击名称可查看方法签名、配置和独立示例，重载合并在同一条目中。组件通用配置见[节点与交互](./nodes.md)；条件、循环和动态子树见[结构控制](./flow.md)；动效见[动画与过渡](./motion.md)。

## 使用示例前

将代码放入[第一个界面](./getting-started.md)的 `view()`，替换原来的方法体。以下是组件示例使用的导入，按需保留。

```java
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import top.wxwind.minego.Ui;
import top.wxwind.minego.render.Svg;
import top.wxwind.minego.style.*;
import top.wxwind.minego.widget.*;
```

- `Signal<T>` 是可写状态，初始值决定组件打开时的显示。用 `Ui.newSignal(...)` 创建。
- `Supplier<T>` 读取最新值，`Consumer<T>` 接收一个参数，`Runnable` 是无参数回调。
- 先调用控件专属方法，再调用 `style` 等通用方法。后者经常返回基类 `Node`。

## [布局与容器](./components/containers.md)

[横向排列 `row`](./components/containers.md#row) · [纵向排列 `column`](./components/containers.md#column) · [基础容器 `box`](./components/containers.md#box) · [网格 `grid`](./components/containers.md#grid) · [层叠容器 `zStack`](./components/containers.md#zstack) · [弹性空白 `spacer`](./components/containers.md#spacer) · [分隔线 `divider`](./components/containers.md#divider) · [局部主题 `themed`](./components/containers.md#themed) · [左右分栏 `split`](./components/containers.md#split) · [上下分栏 `splitVertical`](./components/containers.md#splitvertical) · [左右比例分栏 `splitPercent`](./components/containers.md#splitpercent) · [上下比例分栏 `splitVerticalPercent`](./components/containers.md#splitverticalpercent)

## [文本、图像与绘制](./components/display.md)

[文本 `text`](./components/display.md#text) · [格式化文本 `textf`](./components/display.md#textf) · [富文本 `richText`](./components/display.md#richtext) · [徽标 `badge`](./components/display.md#badge) · [头像 `avatar`](./components/display.md#avatar) · [纹理图片 `image`](./components/display.md#image) · [图标 `icon`](./components/display.md#icon) · [SVG 图标](./components/display.md#svg) · [自定义画布 `canvas`](./components/display.md#canvas)

## [按钮与选择](./components/actions.md)

[按钮 `button`](./components/actions.md#button) · [主按钮 `primaryButton`](./components/actions.md#primarybutton) · [链接 `link`](./components/actions.md#link) · [复选框 `checkbox`](./components/actions.md#checkbox) · [切换按钮 `toggle`](./components/actions.md#toggle) · [开关 `switchButton`](./components/actions.md#switchbutton) · [切换按钮组 `toggleGroup`](./components/actions.md#togglegroup) · [复选框组 `checkboxGroup`](./components/actions.md#checkboxgroup) · [单选项 `radio`](./components/actions.md#radio) · [单选组 `radioGroup`](./components/actions.md#radiogroup) · [分段选择 `segmented`](./components/actions.md#segmented) · [评分 `rating`](./components/actions.md#rating)

## [输入与表单](./components/inputs.md)

[单行输入 `textInput`](./components/inputs.md#textinput) · [多行输入 `textArea`](./components/inputs.md#textarea) · [行内编辑 `editableText`](./components/inputs.md#editabletext) · [搜索框 `searchField`](./components/inputs.md#searchfield) · [数字输入 `numberInput`](./components/inputs.md#numberinput) · [定点小数 `decimalInput`](./components/inputs.md#decimalinput) · [步进器 `stepper`](./components/inputs.md#stepper) · [快捷键录制 `shortcutRecorder`](./components/inputs.md#shortcutrecorder) · [表单 `form`](./components/inputs.md#form) · [带标签字段 `field`](./components/inputs.md#field) · [字段分组 `fieldset`](./components/inputs.md#fieldset)

## [选项、滑块与颜色](./components/pickers.md)

[下拉选择 `select`](./components/pickers.md#select) · [可搜索选择 `combobox`](./components/pickers.md#combobox) · [自动补全 `autocomplete`](./components/pickers.md#autocomplete) · [标签输入 `tokenField`](./components/pickers.md#tokenfield) · [多选列表 `multiSelect`](./components/pickers.md#multiselect) · [连续滑块 `slider`](./components/pickers.md#slider) · [步长滑块 `stepSlider`](./components/pickers.md#stepslider) · [双端范围滑块 `rangeSlider`](./components/pickers.md#rangeslider) · [颜色选择器 `colorPicker`](./components/pickers.md#colorpicker) · [颜色按钮 `colorWell`](./components/pickers.md#colorwell)

## [导航与折叠](./components/navigation.md)

[工具栏 `toolbar`](./components/navigation.md#toolbar) · [面包屑 `breadcrumbs`](./components/navigation.md#breadcrumbs) · [标签栏 `tabs`](./components/navigation.md#tabs) · [标签面板 `tabPanels`](./components/navigation.md#tabpanels) · [侧边栏 `sidebar`](./components/navigation.md#sidebar) · [侧栏项 `sidebarItem`](./components/navigation.md#sidebaritem) · [侧栏分组 `sidebarSection`](./components/navigation.md#sidebarsection) · [折叠区 `collapsible`](./components/navigation.md#collapsible) · [手风琴容器 `accordion`](./components/navigation.md#accordion) · [手风琴条目 `accordionItem`](./components/navigation.md#accordionitem)

## [滚动、列表与表格](./components/data.md)

[滚动容器 `scrollView`](./components/data.md#scrollview) · [虚拟列表 `list`](./components/data.md#list) · [虚拟网格 `gridView`](./components/data.md#gridview) · [树形列表 `tree`](./components/data.md#tree) · [数据表格 `table`](./components/data.md#table) · [树形表格 `outlineTable`](./components/data.md#outlinetable)

## [浮层与状态反馈](./components/feedback.md)

[根级浮层 `overlay`](./components/feedback.md#overlay) · [对话框 `dialog`](./components/feedback.md#dialog) · [锚点浮窗 `popover`](./components/feedback.md#popover) · [确认对话框 `alertDialog`](./components/feedback.md#alertdialog) · [短消息 `toastViewport`](./components/feedback.md#toastviewport) · [进度条 `progressBar`](./components/feedback.md#progressbar) · [数值指示器 `meter`](./components/feedback.md#meter) · [加载指示器 `spinner`](./components/feedback.md#spinner)
