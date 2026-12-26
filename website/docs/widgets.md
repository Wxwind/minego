# 按钮与表单

把下面的代码放进 [CounterScreen](./getting-started.md) 的 `view()`，额外导入 `java.util.List`。这个设置页让玩家填写名称、选择显示模式并预览亮度。

```java
var name = Ui.newSignal("");
var mode = Ui.newSignal("简洁");
var hints = Ui.newSignal(true);
var brightness = Ui.newSignal(0.5);
var saved = Ui.newSignal("尚未应用");
Ui.column().style(S.width(200), S.padding(8), S.gap(6)).children(() -> {
    Ui.text("方案名称");
    Ui.textInput(name).placeholder(Component.literal("输入名称"))
        .style(S.width(170), S.height(20));
    Ui.select(mode, List.of("简洁", "详细"));
    Ui.checkbox(hints, "显示提示");
    Ui.textf("亮度 %.0f%%", Ui.newMemo(() -> brightness.get() * 100));
    Ui.stepSlider(brightness, 0, 1, 0.05).style(S.width(160));
    Ui.primaryButton("应用").onClick(() -> saved.set("已应用：" + name.get().trim()))
        .disabled(() -> name.get().isBlank())
        .tooltip(Component.literal("请先填写方案名称"));
    Ui.textf("%s", saved);
});
```

输入控件直接修改绑定的信号，空白名称会禁用按钮。示例只更新本次会话的提示文字。需要保存时，在按钮回调中读取各项值，调用你自己的配置写入逻辑，成功后再提示。

## 按值类型选择控件

| 保存的值 | 适用场景 | Ui 方法 |
| --- | --- | --- |
| `String` | 单行、多行、搜索 | `textInput`、`textArea`、`searchField` |
| `String` | 固定选项、输入补全 | `select`、`combobox`、`autocomplete` |
| `List<String>` | 多选或多个标签 | `multiSelect`、`tokenField` |
| `Boolean` | 独立开关 | `checkbox`、`switchButton`、`toggle` |
| `Double` | 数量、步长、区间 | `numberInput`、`stepper`、`slider`、`rangeSlider` |
| `String` | 需要保留小数文本 | `decimalInput` |
| `Integer` | 选项下标、评分、颜色 | `segmented`、`tabs`、`rating`、`colorPicker` |

## 多个标签页

```java
var tab = Ui.newSignal(0);
var note = Ui.newSignal("");
Ui.column().style(S.gap(6)).children(() -> {
    Ui.tabs(tab, "概览", "笔记");
    Ui.tabPanels(tab,
        () -> Ui.text("当前条目：橡树"),
        () -> Ui.textArea(note).style(S.width(180), S.height(60)));
});
```

标签和面板共享从 0 开始的下标，按相同顺序声明。切回「概览」会替换面板子树，`note` 建在外层，因此再次进入「笔记」时仍能读到之前的内容。

## 文本和本地化

静态标签可传字符串。需要使用语言文件时，用 `Ui.text(Component.translatable("screen.example.title"))`。按钮支持 `Ui.button(() -> Component.translatable("gui.done"))`。为只有图标的操作补充可理解的提示，并用 Tab 和键盘实际检查焦点顺序。
