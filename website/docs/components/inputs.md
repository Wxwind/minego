# 输入与表单

输入框绑定可写信号。若要保留离开页面后的编辑值，请将信号创建在页面分支之外。完整设置页见[表单示例](../widgets.md)。

[组件总览与导入](../components.md) · [节点通用配置](../nodes.md)

## 单行输入 · textInput {#textinput}

`TextInput textInput(Signal<String> value)`

`value` 保存输入字符串。`placeholder(Component)` 在空值时提示，`readOnly` 接收布尔值或条件，`shadow` 控制文字阴影。用 `select(anchor, cursor)` 设置选区、`selection()` 读取选中文字。

```java
var name = Ui.newSignal("");
Ui.textInput(name).placeholder(Component.literal("玩家名"))
    .readOnly(false).shadow(false).style(S.size(160, 20));
```

## 多行输入 · textArea {#textarea}

`TextArea textArea(Signal<String> text)`

`text` 保存包含换行符的全文，`placeholder` 设置空白提示。用 `S.size` 给编辑器预留多行空间，Enter 插入换行。

```java
Ui.textArea(Ui.newSignal("")).placeholder(Component.literal("写下笔记"))
    .style(S.size(180, 72));
```

## 行内编辑 · editableText {#editabletext}

`EditableText editableText(Signal<String> text)`

默认显示文本，点击或调用 `begin()` 进入编辑。Enter 提交草稿，Esc 取消；失焦时通过校验才提交。

```java
var title = Ui.newSignal("未命名");
Ui.editableText(title).tooltip(Component.literal("点击重命名"));
```

## 搜索框 · searchField {#searchfield}

`SearchField searchField(Signal<String> query)`

`query` 随输入更新。`placeholder` 设置提示，`onSubmit` 接收按 Enter 时的查询文字，`input()` 返回内部输入框。Esc 在有内容时清空查询。

```java
var query = Ui.newSignal("");
var submitted = Ui.newSignal("");
Ui.searchField(query).placeholder(Component.literal("搜索图鉴"))
    .onSubmit(submitted::set).style(S.width(180));
```

## 数字输入 · numberInput {#numberinput}

`NumberField numberInput(Signal<Double> value, double min, double max, double step)`

`min` 和 `max` 包含端点，`step` 必须大于 0。上下键或加减按钮按步长调整，Enter 或失焦提交，Esc 恢复。`input()` 可配置内部输入框。

```java
var count = Ui.newSignal(4.0);
Ui.numberInput(count, 1, 64, 1).input().placeholder(Component.literal("数量"));
```

## 定点小数 · decimalInput {#decimalinput}

`NumberField decimalInput(Signal<String> value, String min, String max, String step)`

所有数字参数用十进制字符串，空字符串边界代表不限。正步长的小数位数决定精度，例如 `0.05` 允许两位小数，手输不要求是步长的整数倍。超出精度且需要舍入的输入无效。

```java
var price = Ui.newSignal("2.50");
Ui.decimalInput(price, "0.00", "", "0.05");
```

## 步进器 · stepper {#stepper}

`Node stepper(Signal<Double> value, double min, double max, double step)`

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

绑定 `ShortcutRecorder.Shortcut` 或空值，记录键码与修饰位。点击开始，Esc 取消，退格或 Delete 清空，单独按修饰键不提交。注册游戏按键和处理冲突由 Mod 负责。

```java
var key = Ui.<ShortcutRecorder.Shortcut>newSignal(null);
Ui.shortcutRecorder(key);
```

## 表单 · form {#form}

`Form form(Runnable content)`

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

`Node field(String name, Runnable content)`

`name` 用作可见标题，并赋给第一个可聚焦的子控件作为语义标签。`content` 中放输入控件及辅助说明。

```java
Ui.field("角色名", () -> Ui.textInput(Ui.newSignal("")).style(S.width(140)));
```

## 字段分组 · fieldset {#fieldset}

`Node fieldset(String name, Runnable content)`

`name` 作为标题和分组标签。内部纵向排列，默认边框宽 1，间距和内边距取当前主题的 `spacing`。

```java
Ui.fieldset("声音", () -> {
    Ui.checkbox(Ui.newSignal(true), "背景音乐");
    Ui.checkbox(Ui.newSignal(true), "音效");
});
```
