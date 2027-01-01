# 组件总览

按用途浏览 MineGo UI 的全部 UI 组件。每个组件都列出配置项、类型、默认值或使用条件，以及使用示例。表格中标为“必填”的项目是工厂方法参数，其余项目可按需设置。组件通用配置见[节点与交互](./nodes.md)；条件、循环和动态子树见[结构控制](./flow.md)；动效见[动画与过渡](./motion.md)。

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

[按钮 `button`](./components/actions.md#button) · [主按钮 `primaryButton`](./components/actions.md#primarybutton) · [链接 `link`](./components/actions.md#link) · [复选框 `checkbox`](./components/actions.md#checkbox) · [三态复选框 `checkboxState`](./components/actions.md#checkboxstate) · [切换按钮 `toggle`](./components/actions.md#toggle) · [开关 `switchButton`](./components/actions.md#switchbutton) · [切换按钮组 `toggleGroup`](./components/actions.md#togglegroup) · [复选框组 `checkboxGroup`](./components/actions.md#checkboxgroup) · [单选项 `radio`](./components/actions.md#radio) · [单选组 `radioGroup`](./components/actions.md#radiogroup) · [分段选择 `segmented`](./components/actions.md#segmented) · [评分 `rating`](./components/actions.md#rating)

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

## 自定义控件外观

Base 接口保留行为和状态绑定，调用方负责添加文字、图标和样式。只有图标的按钮请设置 `label`。

```java
var enabled = Ui.newSignal(false);
Ui.switchBase(enabled).label(Component.literal("显示坐标"))
    .style(S.padding(4), S.checked(S.background(0xff327755)))
    .children(() -> Ui.text("显示坐标"));
```

### buttonBase

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `children` | `Runnable` | 空 | 构建按钮文字、图标或选中标记 |

### checkboxBase

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `checked` | `Signal<Boolean>` | 必填 | 绑定勾选状态 |
| `children` | `Runnable` | 空 | 构建按钮文字、图标或选中标记 |

### checkboxStateBase

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `state` | `Signal<Checkbox.CheckState>` | 必填 | 绑定未选、选中或混合状态 |
| `children` | `Runnable` | 空 | 构建按钮文字、图标或选中标记 |

### toggleBase

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `on` | `Signal<Boolean>` | 必填 | 绑定切换按钮的选中状态 |
| `children` | `Runnable` | 空 | 构建按钮文字、图标或选中标记 |

### switchBase

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `on` | `Signal<Boolean>` | 必填 | 绑定开关状态 |
| `children` | `Runnable` | 空 | 构建按钮文字、图标或选中标记 |

### radioBase

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `selected` | `Signal<T>` | 必填 | 绑定整组的当前选项 |
| `value` | `T` | 必填 | 单选按钮代表的值 |
| `children` | `Runnable` | 空 | 构建按钮文字、图标或选中标记 |

### sliderBase

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<Double>` | 必填 | 双向绑定滑块数值 |
| `lo` | `DoubleSupplier / double` | 必填 | 下界，可动态读取 |
| `hi` | `DoubleSupplier / double` | 必填 | 上界，可动态读取 |
| `step` | `double` | 0 | 正值按步长对齐，0 为连续滑动 |
| `orientation` | `Node.Orientation` | HORIZONTAL | 设置水平或垂直方向 |
| `largeStep` | `double` | 范围的 10% | 设置 Page Up 和 Page Down 的变化量，默认按步长取整 |
| `range` | `DoubleSupplier, DoubleSupplier` | 构造时的上下限 | 响应式更新范围，影响指针和键盘操作 |
| `onChange` | `Runnable` | 无 | 响应用户修改 |

### textInputBase

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<String>` | 必填 | 绑定单行内容，自行设置边框、文字和背景 |
| `placeholder` | `Component / Supplier<Component>` | 空 | 无内容时显示的提示 |
| `readOnly` | `boolean / Supplier<Boolean>` | false | 禁止用户修改，仍允许选择和复制 |
| `maxLength` | `int` | 不限制 | 按 UTF-16 代码单元限制用户输入，非正数不限。程序写入不截断 |
| `onPaste` | `Predicate<String>` | 无 | 粘贴前处理文本，返回 true 会阻止默认插入 |
| `onTextKey` | `Predicate<TextKey>` | 无 | 先处理编辑按键，返回 true 时拦截 |
| `onChange` | `Runnable` | 无 | 用户修改后通知 |
| `textRanges` | `List<TextRange> / Supplier<List<TextRange>>` | 空 | 为指定范围配置颜色、字重和背景框 |
| `setTextSelection` | `int, int` | 由光标决定 | 按码点指定选区起止位置。方向键、退格和删除按完整字素操作 |
| `replaceText` | `int, int, String` | 按需调用 | 替换指定范围并更新光标 |
| `contextMenu` | `Consumer<Menu>` | 标准编辑菜单 | 自定义时可调用 menu.editItems() 插入编辑命令 |
| `password` | `boolean / Supplier<Boolean>` | false | 遮罩内容并禁用剪切、复制和明文朗读 |
| `onSubmit` | `Runnable` | 无 | 按 Enter 提交，未设置时交给表单 |
| `shadow` | `boolean` | false | 为输入文字绘制 Minecraft 字体阴影 |

### textAreaBase

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<String>` | 必填 | 绑定多行内容，自行设置编辑区样式 |
| `placeholder` | `Component / Supplier<Component>` | 空 | 无内容时显示的提示 |
| `readOnly` | `boolean / Supplier<Boolean>` | false | 禁止用户修改，仍允许选择和复制 |
| `maxLength` | `int` | 不限制 | 按 UTF-16 代码单元限制用户输入，非正数不限。程序写入不截断 |
| `onPaste` | `Predicate<String>` | 无 | 粘贴前处理文本，返回 true 会阻止默认插入 |
| `onTextKey` | `Predicate<TextKey>` | 无 | 先处理编辑按键，返回 true 时拦截 |
| `onChange` | `Runnable` | 无 | 用户修改后通知 |
| `textRanges` | `List<TextRange> / Supplier<List<TextRange>>` | 空 | 为指定范围配置颜色、字重和背景框 |
| `setTextSelection` | `int, int` | 由光标决定 | 按码点指定选区起止位置。方向键、退格和删除按完整字素操作 |
| `replaceText` | `int, int, String` | 按需调用 | 替换指定范围并更新光标 |
| `contextMenu` | `Consumer<Menu>` | 标准编辑菜单 | 自定义时可调用 menu.editItems() 插入编辑命令 |
| `S.breakAll` | `boolean` | false | 默认优先在单词之间换行。开启后可在任意完整字素之间换行，支持从父节点继承。开启 `S.noWrap` 后不折行 |
| `lines` | `int, int` | 固定默认高度 | 指定最少和最多显示行数，最大值为 0 恢复默认 |
| `onSubmit` | `Runnable` | 无 | 按 Ctrl 或 Cmd 加 Enter 提交 |
| `trackLines()` | 无参数 | 按需跟踪 | 读取逻辑行、折行位置和滚动偏移 |

### comboboxBase

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<String>` | 必填 | 绑定输入内容 |
| `options` | `Supplier<List<String>>` | 必填 | 提供可筛选的候选字符串 |
| `item` | `BiConsumer<Node,String>` | 必填 | 接收候选节点和文字并自定义显示 |
| `placeholder` | `Component / Supplier<Component>` | 空 | 设置内部输入框提示 |
| `openOnClick` | `boolean` | true | 点击输入框时打开候选项 |
| `inline` | `boolean` | false | 在布局内持续显示候选区域 |
| `empty` | `Runnable` | 不显示 | 没有匹配项时创建的内容 |
| `setOpen` | `boolean` | 按交互变化 | 手动控制候选区 |
| `input()` | 无参数 | 内部输入框 | 设置编辑选项或请求焦点 |
| `autoFocus` | `boolean` | 不自动聚焦 | 自动聚焦输入框，true 表示阻止自动滚动 |

### collapsibleBase

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `open` | `Signal<Boolean>` | 必填 | 控制面板展开 |
| `trigger` | `Consumer<Node>` | 必填 | 配置触发按钮节点 |
| `panel` | `Runnable` | 必填 | 展开时构建面板 |

### accordionBase

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `content` | `Runnable` | 必填 | 在垂直焦点组内构建折叠项 |

### tooltipBase

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `anchor` | `Node` | 必填 | 触发提示的目标节点 |
| `text` | `Supplier<Component>` | 必填 | 动态提供提示文字 |
| `render` | `Consumer<Container>` | 必填 | 构建提示容器的内容 |

### menuBase

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `open` | `Signal<Boolean>` | 必填 | 绑定菜单开关 |
| `build` | `Consumer<Menu>` | 必填 | 通过菜单项构建内容，返回的按钮可自定义 |

### contextMenuBase

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `target` | `Node` | 必填 | 右键触发菜单的节点 |
| `open` | `Signal<Boolean>` | 可省略，由组件管理 | 外部控制打开状态 |
| `build` | `Consumer<Menu>` | 必填 | 自定义菜单项和样式 |

### selectBase

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<T>` | 必填 | 绑定所选值 |
| `options` | `Supplier<List<T>>` | 必填 | 提供有序选项 |
| `label` | `Function<T,String>` | 必填 | 提供选项文字 |
| `render` | `Consumer<T>` | 必填 | 构建每一项的内容 |

### selectBaseOpen

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<T>` | 必填 | 绑定所选值 |
| `open` | `Signal<Boolean>` | 必填 | 绑定菜单展开状态 |
| `options` | `Supplier<List<T>>` | 必填 | 提供有序选项 |
| `label` | `Function<T,String>` | 必填 | 提供选项文字 |
| `render` | `Consumer<T>` | 内容重载 | 构建选项内容 |
| `configure` | `BiConsumer<Menu.Item,T>` | 菜单项重载 | 接收菜单项和值，配置禁用状态、样式和内容 |

### selectBaseMultiple

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<List<T>>` | 必填 | 绑定已选列表 |
| `options` | `Supplier<List<T>>` | 必填 | 提供有序选项 |
| `label` | `Function<T,String>` | 必填 | 提供选项文字 |
| `render` | `Consumer<T>` | 必填 | 构建每一项的内容 |

### dialogBase

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `open` | `Signal<Boolean>` | 必填 | 绑定可见状态 |
| `content` | `BiConsumer<Container,Container>` | 必填 | 配置遮罩和对话框面板 |

### popoverBase

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `anchor` | `Node` | 必填 | 定位所用的锚点节点 |
| `open` | `Signal<Boolean>` | 必填 | 绑定显示状态 |
| `placement` | `Placement` | 必填 | 设置弹出方向、对齐和避让 |
| `content` | `Consumer<Container>` | 必填 | 构建浮窗面板 |

### toastViewportBase

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `render` | `Consumer<ToastViewport.Parts>` | 必填 | 使用 Parts 访问消息、根节点和操作按钮 |

### tabsBase

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `index` | `Signal<Integer>` | 必填 | 绑定当前页签下标，从 0 开始 |
| `fillEqually()` | 无参数 | 按内容宽度 | 将可用宽度等分 |
| `choice(i)` | `int` | 越界返回 null | 获取单项节点，用于设置禁用状态和样式 |
| `item` | `String, Runnable` | 无 | 追加有名称和自定义内容的选项 |
| `bind` | `Supplier<List<K>>, Function<K,String>, Consumer<K>` | 无 | 按动态数据构建选项，提供名称和内容 |
| `onClose` | `IntConsumer` | 无 | 接收请求关闭的下标，由调用方更新数据 |
| `reorder` | `BiConsumer<Integer,Integer>` | 无 | 拖动后报告原位置和插入位置 |
| `tab` | `String, Runnable` | 按需调用 | 创建选项并返回节点，便于设置样式或禁用状态 |
| `closeButton()` | 无参数 | 在选项内容内调用 | 创建关闭按钮，配合 onClose 使用 |

### segmentedBase

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `index` | `Signal<Integer>` | 必填 | 绑定所选分段下标，从 0 开始 |
| `fillEqually()` | 无参数 | 按内容宽度 | 将可用宽度等分 |
| `choice(i)` | `int` | 越界返回 null | 获取单项节点，用于设置禁用状态和样式 |
| `item` | `String, Runnable` | 无 | 追加有名称和自定义内容的选项 |
| `bind` | `Supplier<List<K>>, Function<K,String>, Consumer<K>` | 无 | 按动态数据构建选项，提供名称和内容 |
| `onClose` | `IntConsumer` | 无 | 接收请求关闭的下标，由调用方更新数据 |
| `reorder` | `BiConsumer<Integer,Integer>` | 无 | 拖动后报告原位置和插入位置 |
| `tab` | `String, Runnable` | 按需调用 | 创建选项并返回节点，便于设置样式或禁用状态 |
| `closeButton()` | 无参数 | 在选项内容内调用 | 创建关闭按钮，配合 onClose 使用 |
