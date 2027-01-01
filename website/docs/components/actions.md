# 按钮与选择

多个互斥选项共享一个值；允许同时选择时，每个开关各用一个布尔信号，或使用 `multiSelect`。

[组件总览与导入](../components.md) · [节点通用配置](../nodes.md)

## 按钮 · button {#button}

`Button button(String value)`

`Button button(Supplier<Component> value)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `String / Supplier<Component>` | 必填 | 按钮文字，支持动态更新 |
| `onClick` | `Runnable` | 无 | 点击或键盘激活时执行 |
| `disabled` | `boolean / Supplier<Boolean>` | false | 禁用输入，并切换到禁用样式 |
| `tooltip` | `Component / Supplier<Component>` | 无 | 悬停或键盘聚焦时显示说明 |

传固定字符串或返回 `Component` 的函数。用 `onClick` 注册操作，`disabled` 接收固定值或条件，`tooltip` 添加说明。

```java
var count = Ui.newSignal(0);
Ui.button(() -> Component.literal("次数 " + count.get()))
    .onClick(() -> count.update(n -> n + 1));
```

## 主按钮 · primaryButton {#primarybutton}

`Button primaryButton(String value)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `String` | 必填 | 主操作文字，使用主题强调色 |
| `onClick` | `Runnable` | 无 | 点击或键盘激活时执行 |
| `disabled` | `boolean / Supplier<Boolean>` | false | 禁用输入，并切换到禁用样式 |
| `tooltip` | `Component / Supplier<Component>` | 无 | 悬停或键盘聚焦时显示说明 |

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

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `label` | `String` | 必填 | 链接文字，默认带下划线 |
| `follow` | `Runnable` | 必填 | 点击后执行，跳转目标由调用方决定 |

`label` 显示为下划线文字，`follow` 是点击时执行的操作。可用于页内跳转，框架不会自动解析网址。

```java
var help = Ui.newSignal(false);
Ui.link("查看说明", () -> help.set(true));
Ui.dialog(help, () -> Ui.button("返回").onClick(() -> help.set(false)));
```

## 复选框 · checkbox {#checkbox}

`Checkbox checkbox(Signal<Boolean> value, String label)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<Boolean>` | 必填 | 双向绑定开关状态，初始值由信号提供 |
| `label` | `String` | 必填 | 显示在控件上的文字 |
| `onChange` | `Runnable` | 无 | 用户切换后执行 |
| `disabled` | `boolean / Supplier<Boolean>` | false | 禁止切换 |

第一个参数是布尔信号，第二个是固定标签。点击会反转信号，以勾选标记表示当前状态。需要响应用户操作时用 `onChange`。

```java
var enabled = Ui.newSignal(true);
Ui.checkbox(enabled, "显示坐标");
```

## 切换按钮 · toggle {#toggle}

`Node toggle(Signal<Boolean> value, String label)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<Boolean>` | 必填 | 双向绑定开关状态，初始值由信号提供 |
| `label` | `String` | 必填 | 显示在控件上的文字 |
| `onChange` | `Runnable` | 无 | 用户切换后执行 |
| `disabled` | `boolean / Supplier<Boolean>` | false | 禁止切换 |

第一个参数是布尔信号，第二个是固定标签。点击会反转信号，以按钮选中样式表示当前状态。需要响应用户操作时用 `onChange`。

```java
var enabled = Ui.newSignal(false);
Ui.toggle(enabled, "显示坐标");
```

## 开关 · switchButton {#switchbutton}

`Node switchButton(Signal<Boolean> value, String label)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<Boolean>` | 必填 | 双向绑定开关状态，初始值由信号提供 |
| `label` | `String` | 必填 | 显示在控件上的文字 |
| `onChange` | `Runnable` | 无 | 用户切换后执行 |
| `disabled` | `boolean / Supplier<Boolean>` | false | 禁止切换 |

第一个参数是布尔信号，第二个是固定标签。点击会反转信号，以开关轨道表示当前状态。需要响应用户操作时用 `onChange`。

```java
var enabled = Ui.newSignal(false);
Ui.switchButton(enabled, "显示坐标");
```

## 切换按钮组 · toggleGroup {#togglegroup}

`Node toggleGroup(Runnable content)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `content` | `Runnable` | 必填 | 创建横向按钮组，各按钮独立绑定状态 |
| `S.gap` | `float` | 使用组件样式 | 调整相邻按钮的间隔 |

`content` 构建一组横向排列、共享方向键焦点导航的按钮。每个 `toggle` 保留独立状态。

```java
Ui.toggleGroup(() -> {
    Ui.toggle(Ui.newSignal(true), "名称");
    Ui.toggle(Ui.newSignal(false), "距离");
});
```

## 三态复选框 · checkboxState {#checkboxstate}

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `state` | `Signal<Checkbox.CheckState>` | 必填 | 三态信号，混合态点击后进入选中态 |
| `label` | `String` | 必填 | 复选框的显示文字 |
| `onChange` | `Runnable` | 无 | 用户切换后执行 |

`Ui.checkboxState(state, label)` 接收 `Signal<Checkbox.CheckState>`。状态为 `OFF`、`ON`、`MIXED`。混合态表示部分选中，点击或按空格进入全选，再次操作取消全选。`mixed()` 读取混合态。

```java
var all = Ui.newSignal(Checkbox.CheckState.MIXED);
Ui.checkboxState(all, "全部选中");
```

## 复选框组 · checkboxGroup {#checkboxgroup}

`Node checkboxGroup(String label, Runnable content)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `label` | `String` | 必填 | 整组的名称 |
| `content` | `Runnable` | 必填 | 创建独立绑定的复选框 |

`label` 命名整组，`content` 创建独立的复选框。组本身不聚合选中结果，按需在外部保存各信号。

```java
Ui.checkboxGroup("通知", () -> {
    Ui.checkbox(Ui.newSignal(true), "任务");
    Ui.checkbox(Ui.newSignal(false), "交易");
});
```

## 单选项 · radio {#radio}

`<T> Node radio(Signal<T> value, T option, String label)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<T>` | 必填 | 同组共享的选中值 |
| `option` | `T` | 必填 | 选中此项后写入的值 |
| `label` | `String` | 必填 | 选项文字 |
| `onChange` | `Runnable` | 无 | 用户选择此项后执行 |

同组的 `value` 是同一个信号，`option` 是此项代表的值，`label` 是显示文字。点击把 `option` 写入信号。

```java
var speed = Ui.newSignal(1);
Ui.radio(speed, 2, "两倍速度");
```

## 单选组 · radioGroup {#radiogroup}

`Node radioGroup(Runnable content)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `content` | `Runnable` | 必填 | 构建单选项，方向键在纵向焦点组内移动 |

`content` 在纵向焦点组中创建选项。互斥来自子项共享的信号，初始值决定默认选择。

```java
var mode = Ui.newSignal("day");
Ui.radioGroup(() -> {
    Ui.radio(mode, "day", "白天");
    Ui.radio(mode, "night", "夜晚");
});
```

## 分段选择 · segmented {#segmented}

`ChoiceBar segmented(Signal<Integer> index, String... labels)`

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

信号保存从 0 开始的下标，标签按显示顺序传入。适合紧凑的互斥选项，使用键盘移动焦点也可切换选项。

```java
var mode = Ui.newSignal(0);
var bar = Ui.segmented(mode, "全部", "已解锁", "未解锁").fillEqually();
bar.choice(2).disabled(true);
```

`fillEqually()` 占满可用宽度并等分。用 `choice(i)` 配置某一项，越界返回 null。自定义内容可用 `Ui.segmentedBase(mode).item("全部", () -> Ui.text("全部"))`。方向键跳过禁用项。

## 评分 · rating {#rating}

`Node rating(Signal<Integer> value, int max)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<Integer>` | 必填 | 当前评分，0 表示未评分 |
| `max` | `int` | 必填 | 星数上限，至少为 1 |

`max` 是星数上限，至少为 1。可用 0 表示尚未评分，点击星标会写入 1 到上限之间的整数。

```java
Ui.rating(Ui.newSignal(0), 5);
```
