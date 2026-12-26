# 选项、滑块与颜色

建议输入控件按不区分大小写的包含关系过滤，最多显示 8 个不同的建议。`input()` 可访问建议控件的内部输入框。

[组件总览与导入](../components.md) · [节点通用配置](../nodes.md)

## 下拉选择 · select {#select}

`Node select(Signal<String> value, List<String> options)`

`Node select(Signal<String> value, Supplier<List<String>> options)`

`value` 是当前字符串，`options` 可传固定列表或动态供应函数。按钮显示当前值，选择菜单项后写回，初始值由调用方指定。

```java
Ui.select(Ui.newSignal("中文"), List.of("中文", "English"));
```

## 可搜索选择 · combobox {#combobox}

`Suggestions combobox(Signal<String> value, Supplier<List<String>> options)`

`value` 保存已确认的候选项，键入只改变搜索草稿。`options` 提供候选列表，失焦时恢复已选择的值。

```java
var biome = Ui.newSignal("森林");
Ui.combobox(biome, () -> List.of("森林", "平原", "沙漠"));
```

## 自动补全 · autocomplete {#autocomplete}

`Suggestions autocomplete(Signal<String> value, Supplier<List<String>> options)`

`value` 随输入实时变化，允许保留候选以外的文字。`options` 提供建议，上下键选择，Enter 接受。

```java
var name = Ui.newSignal("");
Ui.autocomplete(name, () -> List.of("橡树", "云杉")).input()
    .placeholder(Component.literal("输入或选择名称"));
```

## 标签输入 · tokenField {#tokenfield}

`Suggestions tokenField(Signal<List<String>> value, Supplier<List<String>> options)`

`value` 保存字符串列表。已选值从候选中过滤，点击标签可移除。没有可接受的建议时按 Enter 可添加非空自定义标签。

```java
var tags = Ui.newSignal(List.of("陆生"));
Ui.tokenField(tags, () -> List.of("陆生", "水生", "夜行"));
```

## 多选列表 · multiSelect {#multiselect}

`Node multiSelect(Signal<List<String>> value, Supplier<List<String>> options)`

`options` 返回所有选项，以选项字符串为键，建议保持唯一。点击已有项移除，否则追加，写回新列表。

```java
var picked = Ui.newSignal(List.<String>of());
Ui.multiSelect(picked, () -> List.of("工具", "方块", "食物"));
```

## 连续滑块 · slider {#slider}

`Slider slider(Signal<Double> value, double lo, double hi)`

`value` 保存当前值，`lo` 必须小于 `hi` 且跨度有限。默认连续拖动。用 `S.width` 设置轨道宽度，Home 和 End 可跳至边界。

```java
Ui.slider(Ui.newSignal(0.5), 0, 1).style(S.width(160));
```

## 步长滑块 · stepSlider {#stepslider}

`Slider stepSlider(Signal<Double> value, double lo, double hi, double step)`

`lo`、`hi` 给出有限的递增范围，`step` 为非负有限数。正数将中间值对齐到步长，0 表示连续变化。

```java
Ui.stepSlider(Ui.newSignal(50.0), 0, 100, 5).style(S.width(160));
```

## 双端范围滑块 · rangeSlider {#rangeslider}

`Slider rangeSlider(Signal<Double> a, Signal<Double> b, double lo, double hi, double step)`

`a` 与 `b` 分别绑定下界和上界，初始化时保持有序。`lo`、`hi` 限制总范围，`step` 控制间隔，0 表示连续。空格切换当前手柄，交互时两端不能交叉。

```java
var low = Ui.newSignal(20.0);
var high = Ui.newSignal(80.0);
Ui.rangeSlider(low, high, 0, 100, 5).style(S.width(180));
```

## 颜色选择器 · colorPicker {#colorpicker}

`ColorPicker colorPicker(Signal<Integer> value)`

`value` 是 ARGB 整数，四条滑块依次编辑红、绿、蓝和透明度，每个通道 0 到 255。初始值的最高字节写 `FF` 表示不透明。

```java
var color = Ui.newSignal(0xFF168A75);
Ui.colorPicker(color);
```

## 颜色按钮 · colorWell {#colorwell}

`Node colorWell(Signal<Integer> value)`

绑定和 `colorPicker` 相同的 ARGB 信号，按钮以色框和十六进制文字预览。点击后在浮层中编辑，`onChange` 监听用户调整。

```java
var color = Ui.newSignal(0xFF3178C6);
Ui.colorWell(color).tooltip(Component.literal("修改标记颜色"));
```
