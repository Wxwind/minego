# 输入与表单

输入框绑定可写信号。若要保留离开页面后的编辑值，请将信号创建在页面分支之外。完整设置页见[表单示例](../widgets.md)。

[组件总览与导入](../components.md) · [节点通用配置](../nodes.md)

## 单行输入 · textInput {#textinput}

`TextInput textInput(Signal<String> value)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<String>` | 必填 | 双向绑定单行文字 |
| `placeholder` | `Component / Supplier<Component>` | 空 | 无内容时显示的提示 |
| `readOnly` | `boolean / Supplier<Boolean>` | false | 禁止用户修改，仍允许选择和复制 |
| `maxLength` | `int` | 不限制 | 按 UTF-16 代码单元限制用户输入，非正数不限。程序写入不截断 |
| `onPaste` | `Predicate<String>` | 无 | 粘贴前处理文本，返回 true 会阻止默认插入 |
| `onTextKey` | `Predicate<TextKey>` | 无 | 先处理编辑按键，返回 true 时拦截 |
| `onChange` | `Runnable` | 无 | 用户修改后通知 |
| `textRanges` | `List<TextRange> / Supplier<List<TextRange>>` | 空 | 为指定范围配置颜色、字重和背景框 |
| `setTextSelection` | `int, int` | 由光标决定 | 按码点指定选区起止位置。方向键、退格和删除按完整字素操作。双击选词、Ctrl 加方向键或退格时，汉字和假名各自成词 |
| `replaceText` | `int, int, String` | 按需调用 | 替换指定范围并更新光标 |
| `contextMenu` | `Consumer<Menu>` | 标准编辑菜单 | 自定义时可调用 menu.editItems() 插入编辑命令 |
| `S.textAlign` | `Align` | START | 按行对齐文字、选区和光标 |
| `S.placeholderColor` | `int` | 主题弱文字色 | 设置提示文字颜色 |
| `S.caretColor` | `int` | 当前文字色 | 设置光标颜色 |
| `S.caretWidth` | `float` | 1 | 设置光标宽度 |
| `S.selectionColor` | `int` | 主题选区色 | 设置选区背景色 |
| `password` | `boolean / Supplier<Boolean>` | false | 遮罩内容并禁用剪切、复制和明文朗读 |
| `onSubmit` | `Runnable` | 无 | 按 Enter 提交，未设置时交给表单 |
| `shadow` | `boolean` | false | 为输入文字绘制 Minecraft 字体阴影 |

`value` 保存输入字符串。`placeholder(Component)` 在空值时提示，`readOnly` 接收布尔值或条件，`shadow` 控制文字阴影。用 `select(anchor, cursor)` 设置选区、`selection()` 读取选中文字。

```java
var name = Ui.newSignal("");
Ui.textInput(name).placeholder(Component.literal("玩家名"))
    .readOnly(false).shadow(false).style(S.size(160, 20));
```

单行还支持 `password(true)` 或 `password(hidden::get)`。遮罩开启时，禁用复制和剪切，选中文字与旁白不会返回明文。绑定信号仍保存原文。

```java
var note = Ui.newSignal("");
Ui.textInput(note).maxLength(40)
    .onPaste(s -> s.contains("\n"))
    .onSubmit(() -> save(note.peek()));
```

## 多行输入 · textArea {#textarea}

`TextArea textArea(Signal<String> text)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `text` | `Signal<String>` | 必填 | 双向绑定包含换行符的全文 |
| `placeholder` | `Component / Supplier<Component>` | 空 | 无内容时显示的提示 |
| `readOnly` | `boolean / Supplier<Boolean>` | false | 禁止用户修改，仍允许选择和复制 |
| `maxLength` | `int` | 不限制 | 按 UTF-16 代码单元限制用户输入，非正数不限。程序写入不截断 |
| `onPaste` | `Predicate<String>` | 无 | 粘贴前处理文本，返回 true 会阻止默认插入 |
| `onTextKey` | `Predicate<TextKey>` | 无 | 先处理编辑按键，返回 true 时拦截 |
| `onChange` | `Runnable` | 无 | 用户修改后通知 |
| `textRanges` | `List<TextRange> / Supplier<List<TextRange>>` | 空 | 为指定范围配置颜色、字重和背景框 |
| `setTextSelection` | `int, int` | 由光标决定 | 按码点指定选区起止位置。方向键、退格和删除按完整字素操作。双击选词、Ctrl 加方向键或退格时，汉字和假名各自成词 |
| `replaceText` | `int, int, String` | 按需调用 | 替换指定范围并更新光标 |
| `contextMenu` | `Consumer<Menu>` | 标准编辑菜单 | 自定义时可调用 menu.editItems() 插入编辑命令 |
| `S.textAlign` | `Align` | START | 按行对齐文字、选区和光标 |
| `S.placeholderColor` | `int` | 主题弱文字色 | 设置提示文字颜色 |
| `S.caretColor` | `int` | 当前文字色 | 设置光标颜色 |
| `S.caretWidth` | `float` | 1 | 设置光标宽度 |
| `S.selectionColor` | `int` | 主题选区色 | 设置选区背景色 |
| `S.breakAll` | `boolean` | false | 默认优先在单词之间换行。开启后可在任意完整字素之间换行，支持从父节点继承。开启 `S.noWrap` 后不折行 |
| `lines` | `int, int` | 固定默认高度 | 指定最少和最多显示行数，最大值为 0 恢复默认 |
| `S.noWrap` | `boolean` | false | 关闭自动折行，长行可横向滚动 |
| `S.tabSize` | `int` | 4 | 每个制表符的显示空格数 |
| `S.fixedLineHeight` | `float` | 默认行高 10 | 固定各行高度，优先于行高倍数 |
| `onSubmit` | `Runnable` | 无 | 按 Ctrl 或 Cmd 加 Enter 提交 |
| `trackLines()` | 无参数 | 按需跟踪 | 读取逻辑行、折行位置和滚动偏移 |

`text` 保存包含换行符的全文，`placeholder` 设置空白提示。用 `S.size` 给编辑器预留多行空间，Enter 插入换行。使用 `lines(1, 6)` 根据换行和自动折行调整高度，超过六行后滚动，最大行数设为 0 恢复固定默认高度。显式设置高度仍优先。`trackLines().get()` 返回最近布局的逻辑行位置，可通过 `count()`、`top(i)`、`height()`、`at(y)`、`rows(i)` 查询行数、纵坐标和折行起点。

```java
Ui.textArea(Ui.newSignal("")).placeholder(Component.literal("写下笔记"))
    .style(S.size(180, 72));
```

## 行内编辑 · editableText {#editabletext}

`EditableText editableText(Signal<String> text)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `text` | `Signal<String>` | 必填 | 双向绑定显示值和编辑内容 |
| `begin()` | 无参数 | 显示文本 | 主动进入行内编辑状态 |

默认显示文本，点击或调用 `begin()` 进入编辑。Enter 提交草稿，Esc 取消；失焦时通过校验才提交。

```java
var title = Ui.newSignal("未命名");
Ui.editableText(title).tooltip(Component.literal("点击重命名"));
```

## 搜索框 · searchField {#searchfield}

`SearchField searchField(Signal<String> query)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `query` | `Signal<String>` | 必填 | 双向绑定搜索词 |
| `placeholder` | `Component / Supplier<Component>` | 组件提示 | 设置空查询时的提示 |
| `onSubmit` | `Consumer<String>` | 无 | 按 Enter 提交当前搜索词 |
| `input()` | 无参数 | 内部输入框 | 获取输入框并配置焦点、长度等选项 |

`query` 随输入更新。`placeholder` 设置提示，`onSubmit` 接收按 Enter 时的查询文字，`input()` 返回内部输入框。Esc 在有内容时清空查询。

```java
var query = Ui.newSignal("");
var submitted = Ui.newSignal("");
Ui.searchField(query).placeholder(Component.literal("搜索图鉴"))
    .onSubmit(submitted::set).style(S.width(180));
```

## 数字输入 · numberInput {#numberinput}

`NumberField numberInput(Signal<Double> value, double min, double max, double step)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<Double>` | 必填 | 绑定浮点数，信号给出初始值 |
| `min` | `double` | 必填 | 允许的最小值 |
| `max` | `double` | 必填 | 允许的最大值 |
| `step` | `double` | 必填 | 每次增减的幅度 |
| `keepPrecision` | `boolean` | 按默认格式 | 控制提交时是否保留小数精度 |
| `input()` | 无参数 | 内部输入框 | 设置占位文字、只读状态和编辑事件 |

`min` 和 `max` 包含端点，`step` 必须大于 0。输入合法数字立即更新绑定值，默认按步长的小数位数舍入。`keepPrecision(true)` 保留额外精度。上下键或加减按钮按步长调整，失焦、Enter 或 Esc 恢复当前绑定值的格式。`input()` 可配置内部输入框。

```java
var count = Ui.newSignal(4.0);
Ui.numberInput(count, 1, 64, 1).input().placeholder(Component.literal("数量"));
```

## 定点小数 · decimalInput {#decimalinput}

`NumberField decimalInput(Signal<String> value, String min, String max, String step)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<String>` | 必填 | 绑定十进制字符串，信号给出初始值 |
| `min` | `String` | 必填 | 允许的最小值 |
| `max` | `String` | 必填 | 允许的最大值 |
| `step` | `String` | 必填 | 每次增减的幅度 |
| `keepPrecision` | `boolean` | 按默认格式 | 控制提交时是否保留小数精度 |
| `input()` | 无参数 | 内部输入框 | 设置占位文字、只读状态和编辑事件 |

所有数字参数用十进制字符串，空字符串边界代表不限。正步长的小数位数决定精度，例如 `0.05` 允许两位小数，手输不要求是步长的整数倍。输入 `1,234.5` 可立即写回 `1234.50`。非空非法草稿失焦后保留，超出精度且需要舍入的输入无效。

```java
var price = Ui.newSignal("2.50");
Ui.decimalInput(price, "0.00", "", "0.05");
```

## 步进器 · stepper {#stepper}

`Node stepper(Signal<Double> value, double min, double max, double step)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<Double>` | 必填 | 绑定浮点数，信号给出初始值 |
| `min` | `double` | 必填 | 允许的最小值 |
| `max` | `double` | 必填 | 允许的最大值 |
| `step` | `double` | 必填 | 每次增减的幅度 |

与 `numberInput` 使用相同的上下限和正步长，隐藏文本框，只显示减号与加号。可在旁边单独显示值。

```java
var count = Ui.newSignal(1.0);
Ui.row().children(() -> {
    Ui.textf("%.0f", count);
    Ui.stepper(count, 1, 64, 1);
});
```

## 快捷键录制 · shortcutRecorder {#shortcutrecorder}

`ShortcutRecorder shortcutRecorder(Signal<ShortcutRecorder.Shortcut> value)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<ShortcutRecorder.Shortcut>` | 必填 | 绑定按键和修饰键组合 |
| `placeholder` | `Component` | 组件提示 | 设置未记录时显示的文字 |
| `validate` | `Function<Shortcut,Component>` | 无 | 检查快捷键，返回错误提示或 null |
| `onRecording` | `Consumer<Boolean>` | 无 | 监听录制状态 |
| `record()` | 无参数 | 等待交互 | 主动进入录制 |

绑定 `ShortcutRecorder.Shortcut` 或空值，记录键码与修饰位。点击、聚焦后按 Enter 或调用 `record()` 开始。无修饰键的 Esc 取消，退格或 Delete 清空。F1 至 F12 可直接录制，普通字符需配合 Ctrl、Alt 或 Super。用 `placeholder` 设置空值提示，`recording()` 读取状态，`onRecording` 监听开始与结束。`validate` 返回错误 Component 时保留录制，返回 null 表示通过。注册游戏按键和处理冲突由 Mod 负责。

```java
var key = Ui.<ShortcutRecorder.Shortcut>newSignal(null);
Ui.shortcutRecorder(key);
```

## 表单 · form {#form}

`Form form(Runnable content)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `content` | `Runnable` | 必填 | 在当前表单内构建字段 |
| `onSubmit` | `Runnable` | 无 | 验证通过后执行 |
| `submit()` | 无参数 | 按需调用 | 触发验证和提交，失败时返回 false |

`content` 创建表单内容，`onSubmit` 注册校验通过后的动作。主动调用 `submit()`，遇到可交互且 `invalid` 的节点时聚焦并滚动到它，返回 `false`。

```java
var name = Ui.newSignal("");
var saved = Ui.newSignal("");
Ui.column().children(() -> {
    var form = Ui.form(() -> Ui.textInput(name).invalid(() -> name.get().isBlank()))
        .onSubmit(() -> saved.set(name.get()));
    Ui.primaryButton("保存").onClick(form::submit);
});
```

## 带标签字段 · field {#field}

`Field field(String name, Runnable content)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `name` | `String` | 必填 | 字段标签 |
| `content` | `Runnable` | 必填 | 构建字段控件 |
| `control()` | 无参数 | 自动查找 | 访问关联控件 |
| `description` | `Component / Supplier<Component>` | 无 | 添加字段说明 |
| `error` | `Component / Supplier<Component>` | 无 | 显示校验错误 |
| `invalid` | `boolean / Supplier<Boolean>` | false | 手动设置无效状态 |
| `describedBy` | `Node` | 无 | 引用说明节点 |
| `errorMessage` | `Node` | 无 | 引用错误详情节点 |

`name` 用作可见标题，并赋给第一个可聚焦的子控件作为语义标签。`content` 中放输入控件及辅助说明。用 `control()` 取得关联控件。点击标题可聚焦控件或切换复选框等选择控件。`description` 和 `error` 接收 Component 或供应函数，在控件下方显示说明与错误。非空错误会阻止提交。`invalid`、`describedBy` 和 `errorMessage` 作用于关联控件。

```java
Ui.field("角色名", () -> Ui.textInput(Ui.newSignal("")).style(S.width(140)));
```

## 字段分组 · fieldset {#fieldset}

`Node fieldset(String name, Runnable content)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `name` | `String` | 必填 | 分组名称 |
| `content` | `Runnable` | 必填 | 构建同组的字段 |

`name` 作为标题和分组标签。内部纵向排列，默认边框宽 1，间距和内边距取当前主题的 `spacing`。

```java
Ui.fieldset("声音", () -> {
    Ui.checkbox(Ui.newSignal(true), "背景音乐");
    Ui.checkbox(Ui.newSignal(true), "音效");
});
```

## 编辑器配色

在输入框上使用 `S.placeholderColor`、`S.selectionColor`、`S.caretColor` 分别指定占位文字、选区背景和光标的 ARGB 颜色。`S.caretWidth(2)` 改变光标宽度。留空时使用原有主题与文字颜色。

## 长行与编辑菜单

`Ui.textArea(value).style(S.noWrap(true), S.size(240, 90))` 保留用户输入的换行，长行可用横向滚轮、Shift 加滚轮或拖动底部滑块查看。移动光标会自动显示插入点，`trackLines()` 同步报告横向和纵向偏移。可用 `S.tabSize(4)`、`S.fixedLineHeight(14)` 和 `S.textAlign(Align.END)` 控制排版。

输入框默认提供右键编辑菜单。只读状态下仍能复制，密码输入禁用复制和剪切。使用 `contextMenu` 自定义时，调用 `menu.editItems()` 可保留标准编辑命令。自动补全使用方向键移动高亮时，旁白跟随当前选项。
