# 按钮与选择

多个互斥选项共享一个值；允许同时选择时，每个开关各用一个布尔信号，或使用 `multiSelect`。

[组件总览与导入](../components.md) · [节点通用配置](../nodes.md)

## 按钮 · button {#button}

`Button button(String value)`

`Button button(Supplier<Component> value)`

传固定字符串或返回 `Component` 的函数。用 `onClick` 注册操作，`disabled` 接收固定值或条件，`tooltip` 添加说明。

```java
var count = Ui.newSignal(0);
Ui.button(() -> Component.literal("次数 " + count.get()))
    .onClick(() -> count.update(n -> n + 1));
```

## 主按钮 · primaryButton {#primarybutton}

`Button primaryButton(String value)`

标签为固定字符串，使用主题强调色。通过 `onClick` 绑定提交操作，用 `disabled` 防止在条件不满足时提交。

```java
var accepted = Ui.newSignal(false);
Ui.column().children(() -> {
    Ui.checkbox(accepted, "确认设置");
    Ui.primaryButton("完成").disabled(() -> !accepted.get())
        .onClick(() -> Minecraft.getInstance().setScreen(null));
});
```

## 链接 · link {#link}

`Node link(String label, Runnable follow)`

`label` 显示为下划线文字，`follow` 是点击时执行的操作。可用于页内跳转，框架不会自动解析网址。

```java
var help = Ui.newSignal(false);
Ui.link("查看说明", () -> help.set(true));
Ui.dialog(help, () -> Ui.button("返回").onClick(() -> help.set(false)));
```

## 复选框 · checkbox {#checkbox}

`Checkbox checkbox(Signal<Boolean> value, String label)`

第一个参数是布尔信号，第二个是固定标签。点击会反转信号，以勾选标记表示当前状态。需要响应用户操作时用 `onChange`。

```java
var enabled = Ui.newSignal(true);
Ui.checkbox(enabled, "显示坐标");
```

## 切换按钮 · toggle {#toggle}

`Node toggle(Signal<Boolean> value, String label)`

第一个参数是布尔信号，第二个是固定标签。点击会反转信号，以按钮选中样式表示当前状态。需要响应用户操作时用 `onChange`。

```java
var enabled = Ui.newSignal(false);
Ui.toggle(enabled, "显示坐标");
```

## 开关 · switchButton {#switchbutton}

`Node switchButton(Signal<Boolean> value, String label)`

第一个参数是布尔信号，第二个是固定标签。点击会反转信号，以开关轨道表示当前状态。需要响应用户操作时用 `onChange`。

```java
var enabled = Ui.newSignal(false);
Ui.switchButton(enabled, "显示坐标");
```

## 切换按钮组 · toggleGroup {#togglegroup}

`Node toggleGroup(Runnable content)`

`content` 构建一组横向排列、共享方向键焦点导航的按钮。每个 `toggle` 保留独立状态。

```java
Ui.toggleGroup(() -> {
    Ui.toggle(Ui.newSignal(true), "名称");
    Ui.toggle(Ui.newSignal(false), "距离");
});
```

## 复选框组 · checkboxGroup {#checkboxgroup}

`Node checkboxGroup(String label, Runnable content)`

`label` 命名整组，`content` 创建独立的复选框。组本身不聚合选中结果，按需在外部保存各信号。

```java
Ui.checkboxGroup("通知", () -> {
    Ui.checkbox(Ui.newSignal(true), "任务");
    Ui.checkbox(Ui.newSignal(false), "交易");
});
```

## 单选项 · radio {#radio}

`<T> Node radio(Signal<T> value, T option, String label)`

同组的 `value` 是同一个信号，`option` 是此项代表的值，`label` 是显示文字。点击把 `option` 写入信号。

```java
var speed = Ui.newSignal(1);
Ui.radio(speed, 2, "两倍速度");
```

## 单选组 · radioGroup {#radiogroup}

`Node radioGroup(Runnable content)`

`content` 在纵向焦点组中创建选项。互斥来自子项共享的信号，初始值决定默认选择。

```java
var mode = Ui.newSignal("day");
Ui.radioGroup(() -> {
    Ui.radio(mode, "day", "白天");
    Ui.radio(mode, "night", "夜晚");
});
```

## 分段选择 · segmented {#segmented}

`Node segmented(Signal<Integer> index, String... labels)`

信号保存从 0 开始的下标，标签按显示顺序传入。适合紧凑的互斥选项，使用键盘移动焦点也可切换选项。

```java
var mode = Ui.newSignal(0);
Ui.segmented(mode, "全部", "已解锁", "未解锁");
```

## 评分 · rating {#rating}

`Node rating(Signal<Integer> value, int max)`

`max` 是星数上限，至少为 1。可用 0 表示尚未评分，点击星标会写入 1 到上限之间的整数。

```java
Ui.rating(Ui.newSignal(0), 5);
```
