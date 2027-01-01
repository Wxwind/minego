# 选项、滑块与颜色

候选项忽略大小写，前缀匹配排在其他包含匹配之前，并按原顺序去重。`input()` 可访问建议控件的内部输入框。

[组件总览与导入](../components.md) · [节点通用配置](../nodes.md)

## 下拉选择 · select {#select}

`Node select(Signal<String> value, List<String> options)`

`Node select(Signal<String> value, Supplier<List<String>> options)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<String>` | 必填 | 绑定当前选项文字 |
| `options` | `List<String> / Supplier<List<String>>` | 必填 | 固定或响应式选项列表，顺序即菜单顺序 |

`value` 是当前字符串，`options` 可传固定列表或动态供应函数。按钮显示当前值，选择菜单项后写回，初始值由调用方指定。

```java
Ui.select(Ui.newSignal("中文"), List.of("中文", "English"));
```

`selectNamed` 将保存的值与显示名分开。触发按钮和选项共用同一个映射函数。

```java
var unit = Ui.newSignal("km");
Ui.selectNamed(unit, List.of("km", "mi"), v -> v.equals("km") ? "千米" : "英里");
```

## 可搜索选择 · combobox {#combobox}

`Suggestions combobox(Signal<String> value, Supplier<List<String>> options)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<String>` | 必填 | 绑定最终选择的候选值 |
| `options` | `Supplier<List<String>>` | 必填 | 提供可筛选的候选项 |
| `placeholder` | `Component / Supplier<Component>` | 空 | 设置内部输入框提示 |
| `openOnClick` | `boolean` | true | 点击输入框时打开候选项 |
| `inline` | `boolean` | false | 在布局内持续显示候选区域 |
| `empty` | `Runnable` | 不显示 | 没有匹配项时创建的内容 |
| `setOpen` | `boolean` | 按交互变化 | 手动控制候选区 |
| `input()` | 无参数 | 内部输入框 | 设置编辑选项或请求焦点 |
| `autoFocus` | `boolean` | 不自动聚焦 | 自动聚焦输入框，true 表示阻止自动滚动 |

`value` 保存已确认的候选项，键入只改变搜索草稿。`options` 提供候选列表，失焦时恢复已选择的值。用 `open()`、`filtering()`、`filter()`、`highlighted()` 读取状态，`setOpen(true)` 展示全部选项，`suggest()` 按输入筛选，`close()` 收起。`inline(true)` 保持展开，`empty(fn)` 定制空结果内容。

```java
var biome = Ui.newSignal("森林");
Ui.combobox(biome, () -> List.of("森林", "平原", "沙漠"));
```

## 自动补全 · autocomplete {#autocomplete}

`Suggestions autocomplete(Signal<String> value, Supplier<List<String>> options)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<String>` | 必填 | 绑定可自由编辑的文字 |
| `options` | `Supplier<List<String>>` | 必填 | 提供可筛选的候选项 |
| `placeholder` | `Component / Supplier<Component>` | 空 | 设置内部输入框提示 |
| `openOnClick` | `boolean` | false | 点击输入框时打开候选项 |
| `inline` | `boolean` | false | 在布局内持续显示候选区域 |
| `empty` | `Runnable` | 不显示 | 没有匹配项时创建的内容 |
| `setOpen` | `boolean` | 按交互变化 | 手动控制候选区 |
| `input()` | 无参数 | 内部输入框 | 设置编辑选项或请求焦点 |
| `autoFocus` | `boolean` | 不自动聚焦 | 自动聚焦输入框，true 表示阻止自动滚动 |

`value` 随输入实时变化，允许保留候选以外的文字。`options` 提供建议，排除与输入完全相同的建议。上下键高亮后按 Enter 接受，未高亮时保留原文并执行输入框提交。`openOnClick(true)` 支持点击展开全部建议。

```java
var name = Ui.newSignal("");
Ui.autocomplete(name, () -> List.of("橡树", "云杉")).input()
    .placeholder(Component.literal("输入或选择名称"));
```

## 标签输入 · tokenField {#tokenfield}

`Suggestions tokenField(Signal<List<String>> value, Supplier<List<String>> options)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<List<String>>` | 必填 | 绑定已添加的标签列表 |
| `options` | `Supplier<List<String>>` | 必填 | 提供可筛选的候选项 |
| `placeholder` | `Component / Supplier<Component>` | 空 | 设置内部输入框提示 |
| `openOnClick` | `boolean` | false | 点击输入框时打开候选项 |
| `inline` | `boolean` | false | 在布局内持续显示候选区域 |
| `empty` | `Runnable` | 不显示 | 没有匹配项时创建的内容 |
| `query` | `Signal<String>` | 内部查询值 | 仅可绑定一次。外部提供候选项时保留原顺序并排除已选项 |
| `setOpen` | `boolean` | 按交互变化 | 手动控制候选区 |
| `input()` | 无参数 | 内部输入框 | 设置编辑选项或请求焦点 |
| `autoFocus` | `boolean` | 不自动聚焦 | 自动聚焦输入框，true 表示阻止自动滚动 |

`value` 保存字符串列表。已选值从候选中过滤，点击标签可移除。逗号分隔或按 Enter 添加标签，空输入时退格删除最后一个。上下键高亮后按 Enter 选择建议。`query(signal)` 双向绑定查询词，外部候选按原顺序展示，仅排除已选项。

```java
var tags = Ui.newSignal(List.of("陆生"));
Ui.tokenField(tags, () -> List.of("陆生", "水生", "夜行"));
```

## 多选列表 · multiSelect {#multiselect}

`MultiSelect multiSelect(Signal<List<String>> value, Supplier<List<String>> options)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `selected` | `Signal<List<String>>` | 必填 | 绑定已选文字列表 |
| `options` | `Supplier<List<String>>` | 必填 | 提供可选项 |
| `placeholder` | `String / Component / Supplier<Component>` | 组件提示 | 没有选择时显示的文字 |

`options` 返回所有选项，以选项字符串为键，建议保持唯一。点击或按空格、Enter 切换单项，弹出列表保持打开。结果按候选项顺序去重，列表外的已有值排在最后。Esc 关闭并返回触发按钮，Tab 关闭并移向下一个控件。点击列表外部只关闭列表，不触发下层按钮。收起时按当前语言显示已选项摘要，空列表显示 `placeholder`。`label(Component)` 单独设置旁白名称。

```java
var picked = Ui.newSignal(List.<String>of());
Ui.multiSelect(picked, () -> List.of("工具", "方块", "食物")).placeholder("任意类型");
```

## 连续滑块 · slider {#slider}

`Slider slider(Signal<Double> value, double lo, double hi)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<Double>` | 必填 | 绑定当前数值 |
| `lo` | `double` | 必填 | 有限下界 |
| `hi` | `double` | 必填 | 大于下界的有限上界 |
| `largeStep` | `double` | 范围的 20% | 设置 Page Up 和 Page Down 的变化量，默认按步长取整 |
| `range` | `DoubleSupplier, DoubleSupplier` | 构造时的上下限 | 响应式更新范围，影响指针和键盘操作 |
| `onChange` | `Runnable` | 无 | 响应用户修改 |

`value` 保存当前值，`lo` 必须小于 `hi` 且跨度有限。默认连续拖动。方向键调整跨度的 5%，PageUp 和 PageDown 调整 20%。用 `S.width` 设置轨道宽度，Home 和 End 可跳至边界。

```java
Ui.slider(Ui.newSignal(0.5), 0, 1).style(S.width(160));
```

需要纵向滑块时，使用 [sliderBase](../components.md#sliderbase) 并设置 `orientation(Node.Orientation.VERTICAL)`。

## 步长滑块 · stepSlider {#stepslider}

`Slider stepSlider(Signal<Double> value, double lo, double hi, double step)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<Double>` | 必填 | 绑定当前数值 |
| `lo` | `double` | 必填 | 有限下界 |
| `hi` | `double` | 必填 | 大于下界的有限上界 |
| `step` | `double` | 必填 | 从下界起算，正值按步长对齐，0 表示连续 |
| `largeStep` | `double` | 范围的 20% | 设置 Page Up 和 Page Down 的变化量，默认按步长取整 |
| `range` | `DoubleSupplier, DoubleSupplier` | 构造时的上下限 | 响应式更新范围，影响指针和键盘操作 |
| `onChange` | `Runnable` | 无 | 响应用户修改 |

`lo`、`hi` 给出有限的递增范围，`step` 为非负有限数。正步长从下界开始对齐，包括 End 键。范围 0 到 10 且步长为 3 时，最后一格为 9。最多绘制 61 个刻度，更多时隐藏刻度。0 表示连续变化。

```java
Ui.stepSlider(Ui.newSignal(50.0), 0, 100, 5).style(S.width(160));
```

## 双端范围滑块 · rangeSlider {#rangeslider}

`Slider rangeSlider(Signal<Double> a, Signal<Double> b, double lo, double hi, double step)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `a` | `Signal<Double>` | 必填 | 绑定第一端的值 |
| `b` | `Signal<Double>` | 必填 | 绑定第二端的值 |
| `lo` | `double` | 必填 | 有限下界 |
| `hi` | `double` | 必填 | 大于下界的有限上界 |
| `step` | `double` | 必填 | 从下界起算，正值按步长对齐，0 表示连续 |
| `range` | `DoubleSupplier, DoubleSupplier` | 构造时的上下限 | 响应式更新范围，影响指针和键盘操作 |
| `onChange` | `Runnable` | 无 | 响应用户修改 |

`a` 与 `b` 分别绑定下界和上界，初始化时保持有序。`lo`、`hi` 限制总范围，`step` 控制间隔，0 表示连续。Tab 分别聚焦两个手柄，连续模式下方向键移动跨度的 1%，交互时两端不能交叉。

```java
var low = Ui.newSignal(20.0);
var high = Ui.newSignal(80.0);
Ui.rangeSlider(low, high, 0, 100, 5).style(S.width(180));
```

## 颜色选择器 · colorPicker {#colorpicker}

`ColorPicker colorPicker(Signal<Integer> value)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<Integer>` | 必填 | 绑定 ARGB 整数，四个通道的范围都是 0 到 255 |

`value` 是 ARGB 整数，四条滑块依次编辑红、绿、蓝和透明度，每个通道 0 到 255。初始值的最高字节写 `FF` 表示不透明。

```java
var color = Ui.newSignal(0xFF168A75);
Ui.colorPicker(color);
```

## 颜色按钮 · colorWell {#colorwell}

`Node colorWell(Signal<Integer> value)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Signal<Integer>` | 必填 | 绑定 ARGB 整数，点击色块打开调色浮窗 |

绑定和 `colorPicker` 相同的 ARGB 信号，按钮以色框和十六进制文字预览。点击后在浮层中编辑，`onChange` 监听用户调整。

```java
var color = Ui.newSignal(0xFF3178C6);
Ui.colorWell(color).tooltip(Component.literal("修改标记颜色"));
```
