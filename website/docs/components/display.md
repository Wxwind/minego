# 文本、图像与绘制

动态文本通过回调读取状态。颜色使用 `0xAARRGGBB`，尺寸使用 GUI 像素。

[组件总览与导入](../components.md) · [节点通用配置](../nodes.md)

## 文本 · text {#text}

`Text text(String value)`

`Text text(Component value)`

`Text text(Supplier<Component> value)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `String / Component / Supplier<Component>` | 必填 | 显示字符串、聊天组件或响应式文字 |
| `S.fontSize` | `float` | 继承字号 | 设置 GUI 像素字号 |
| `S.textColor` | `int` | 继承文字色 | 设置默认 ARGB 前景色 |
| `S.textBackground` | `int` | 透明 | 绘制每行文字的背景 |
| `S.textAlign` | `Align` | START | 按行指定起始、居中或末尾对齐 |
| `S.bold / S.italic` | `boolean` | 继承 | 设置粗体或斜体 |
| `S.underline / S.strikethrough` | `boolean` | 继承 | 添加下划线或删除线 |
| `S.lineHeight` | `float` | 1 | 按字号倍数设置行高 |
| `S.fixedLineHeight` | `float` | 未指定 | 固定行高，优先于倍数 |
| `S.letterSpacing` | `float` | 0 | 设置相邻字素的间距 |
| `S.baselineShift` | `float` | 0 | 正值向上移动文字 |
| `S.tabSize` | `int` | 4 | 设置每个制表符的空格数 |
| `S.noWrap` | `boolean` | false | 禁止软换行 |
| `S.breakAll` | `boolean` | false | 在字素边界换行，适合无空格长文本 |
| `S.maxLines` | `int` | 不限制 | 限制显示行数。在横向布局中，自动宽度会为最宽的单词留出空间，汉字和假名可逐字折行 |
| `S.singleLine` | `boolean` | false | 只显示一行，允许缩至比单词更窄，超出时显示省略标记 |
| `S.ellipsis` | `String` | … | 自定义截断标记 |
| `preserveSpaces()` | 无参数 | 忽略行尾空白 | 测量时保留行尾空白 |
| `truncateStart()` | 无参数 | 关闭 | 从开头省略 |
| `truncateMiddle()` | 无参数 | 关闭 | 从中间省略 |
| `truncateEnd()` | 无参数 | 关闭 | 从末尾省略 |
| `contentTransition` | `ContentTransition` | 无 | 动态内容变化时交叉淡化 |
| `selectable()` | 无参数 | 关闭 | 允许拖选和复制 |
| `copyData` | `Function<List<TextSelection.Part>,String>` | 用换行符连接 | 将选中片段转换为剪贴板文字 |
| `tooltipTruncated()` | 无参数 | 关闭 | 截断时显示全文提示 |

静态内容用字符串或 `Component`，动态内容用供应函数。`preserveSpaces()` 保留末尾空格，`truncateStart()` 和 `truncateMiddle()` 改变内容被截断的位置。`displayedText()` 查看显示结果，`value()` 读取源文本。

```java
Ui.text("assets/example/textures/gui/icon.png").truncateMiddle()
    .style(S.maxWidth(100)).tooltipTruncated();
```

## 格式化文本 · textf {#textf}

`Text textf(String format, Object... values)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `format` | `String` | 必填 | Java 格式字符串 |
| `values` | `Object...` | 必填 | 按占位符顺序传入参数，支持响应式值 |
| `S.fontSize` | `float` | 继承字号 | 设置 GUI 像素字号 |
| `S.textColor` | `int` | 继承文字色 | 设置默认 ARGB 前景色 |
| `S.textBackground` | `int` | 透明 | 绘制每行文字的背景 |
| `S.textAlign` | `Align` | START | 按行指定起始、居中或末尾对齐 |
| `S.bold / S.italic` | `boolean` | 继承 | 设置粗体或斜体 |
| `S.underline / S.strikethrough` | `boolean` | 继承 | 添加下划线或删除线 |
| `S.lineHeight` | `float` | 1 | 按字号倍数设置行高 |
| `S.fixedLineHeight` | `float` | 未指定 | 固定行高，优先于倍数 |
| `S.letterSpacing` | `float` | 0 | 设置相邻字素的间距 |
| `S.baselineShift` | `float` | 0 | 正值向上移动文字 |
| `S.tabSize` | `int` | 4 | 设置每个制表符的空格数 |
| `S.noWrap` | `boolean` | false | 禁止软换行 |
| `S.breakAll` | `boolean` | false | 在字素边界换行，适合无空格长文本 |
| `S.maxLines` | `int` | 不限制 | 限制显示行数。在横向布局中，自动宽度会为最宽的单词留出空间，汉字和假名可逐字折行 |
| `S.singleLine` | `boolean` | false | 只显示一行，允许缩至比单词更窄，超出时显示省略标记 |
| `S.ellipsis` | `String` | … | 自定义截断标记 |
| `preserveSpaces()` | 无参数 | 忽略行尾空白 | 测量时保留行尾空白 |
| `truncateStart()` | 无参数 | 关闭 | 从开头省略 |
| `truncateMiddle()` | 无参数 | 关闭 | 从中间省略 |
| `truncateEnd()` | 无参数 | 关闭 | 从末尾省略 |
| `contentTransition` | `ContentTransition` | 无 | 动态内容变化时交叉淡化 |
| `selectable()` | 无参数 | 关闭 | 允许拖选和复制 |
| `copyData` | `Function<List<TextSelection.Part>,String>` | 用换行符连接 | 将选中片段转换为剪贴板文字 |
| `tooltipTruncated()` | 无参数 | 关闭 | 截断时显示全文提示 |

`format` 遵循 Java `String.format`。参数可直接传信号或 Memo，框架会读取 `Readable`。整数用 `%d`，小数用 `%.2f`，字面百分号写 `%%`。

```java
var rate = Ui.newSignal(72.5);
Ui.textf("完成 %.1f%%", rate);
```

## 富文本 · richText {#richtext}

`Text richText(Supplier<Component> spans)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `spans` | `Supplier<Component>` | 必填 | 提供带有分段颜色、字体和字重的聊天组件 |
| `S.fontSize` | `float` | 继承字号 | 设置 GUI 像素字号 |
| `S.textColor` | `int` | 继承文字色 | 设置默认 ARGB 前景色 |
| `S.textBackground` | `int` | 透明 | 绘制每行文字的背景 |
| `S.textAlign` | `Align` | START | 按行指定起始、居中或末尾对齐 |
| `S.bold / S.italic` | `boolean` | 继承 | 设置粗体或斜体 |
| `S.underline / S.strikethrough` | `boolean` | 继承 | 添加下划线或删除线 |
| `S.lineHeight` | `float` | 1 | 按字号倍数设置行高 |
| `S.fixedLineHeight` | `float` | 未指定 | 固定行高，优先于倍数 |
| `S.letterSpacing` | `float` | 0 | 设置相邻字素的间距 |
| `S.baselineShift` | `float` | 0 | 正值向上移动文字 |
| `S.tabSize` | `int` | 4 | 设置每个制表符的空格数 |
| `S.noWrap` | `boolean` | false | 禁止软换行 |
| `S.breakAll` | `boolean` | false | 在字素边界换行，适合无空格长文本 |
| `S.maxLines` | `int` | 不限制 | 限制显示行数。在横向布局中，自动宽度会为最宽的单词留出空间，汉字和假名可逐字折行 |
| `S.singleLine` | `boolean` | false | 只显示一行，允许缩至比单词更窄，超出时显示省略标记 |
| `S.ellipsis` | `String` | … | 自定义截断标记 |
| `preserveSpaces()` | 无参数 | 忽略行尾空白 | 测量时保留行尾空白 |
| `truncateStart()` | 无参数 | 关闭 | 从开头省略 |
| `truncateMiddle()` | 无参数 | 关闭 | 从中间省略 |
| `truncateEnd()` | 无参数 | 关闭 | 从末尾省略 |
| `contentTransition` | `ContentTransition` | 无 | 动态内容变化时交叉淡化 |
| `selectable()` | 无参数 | 关闭 | 允许拖选和复制 |
| `copyData` | `Function<List<TextSelection.Part>,String>` | 用换行符连接 | 将选中片段转换为剪贴板文字 |
| `tooltipTruncated()` | 无参数 | 关闭 | 截断时显示全文提示 |

`spans` 返回带样式的 Minecraft `Component`。与 `text` 共用文本节点，样式在组件片段上设置，节点上的 `selectable()` 允许选取文字。

```java
Ui.richText(() -> Component.literal("稀有度：")
    .append(Component.literal("史诗").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE)))
    .selectable();
```

## 徽标 · badge {#badge}

`Badge badge(Supplier<Component> value)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `value` | `Supplier<Component>` | 必填 | 提供徽标文字 |
| `S.background` | `int` | 主题颜色 | 设置徽标背景色 |

标签由回调返回，适合动态数量和状态。默认圆角 6，内边距取主题间距的 0.5 倍和 1.5 倍。可调整背景与文字颜色。

```java
var unread = Ui.newSignal(3);
Ui.badge(() -> Component.literal("未读 " + unread.get()));
```

## 头像 · avatar {#avatar}

`Node avatar(String name, ResourceLocation texture, int size)`

`Node avatar(String name, int size)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `name` | `String` | 必填 | 名称，缺少纹理时显示首个字符 |
| `texture` | `ResourceLocation` | 可省略 | 头像资源位置 |
| `size` | `int` | 必填 | 正整数边长，单位为 GUI 像素 |

`size` 是正整数边长。省略纹理时使用去除首尾空白后的首个字符，空名显示问号。传纹理时按同样的边长读取方形图片，名称仍作为语义标签。

```java
Ui.avatar("林间旅人", 24);
```

## 纹理图片 · image {#image}

`Image image(Supplier<ResourceLocation> value, int textureWidth, int textureHeight)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `svg` | `Supplier<Svg> / Svg` | SVG 重载 | 图片来源，可固定或动态切换 |
| `value` | `Supplier<ResourceLocation>` | 纹理重载 | 纹理资源位置读取函数 |
| `textureWidth` | `int` | 纹理必填 | 源纹理宽度 |
| `textureHeight` | `int` | 纹理必填 | 源纹理高度 |
| `fit` | `Image.Fit` | CONTAIN | 包含、覆盖、拉伸、只缩小或保持原始大小 |
| `objectPosition` | `float, float` | 0.5，0.5 | 指定图片水平和垂直位置，0 为起点，1 为终点 |
| `tint` | `int / Supplier<Integer>` | 不变色 | 与 ARGB 颜色相乘 |
| `flipX` | `boolean` | false | 水平镜像 |
| `flipY` | `boolean` | false | 垂直镜像 |
| `grayscale` | `boolean / Supplier<Boolean>` | false | 转为灰度并保留透明度 |
| `contentTransition` | `ContentTransition` | 无 | 切换图片时交叉淡化，按新图尺寸布局 |
| `S.size` | `float, float` | 图片固有尺寸 | 设置绘制区域 |

`value` 返回资源位置，后两项是源纹理的宽高。显示尺寸用 `S.size` 另设。默认 `CONTAIN` 保持宽高比并完整显示。`COVER` 铺满并裁切，`FILL_BOX` 拉伸，`SCALE_DOWN` 仅在放不下时缩小，`NATURAL_SIZE` 保持原始尺寸。`objectPosition(x,y)` 默认居中，0 对齐左或上，1 对齐右或下。`grayscale` 接受布尔值或供应函数，灰度副本在资源重载时释放。请将示例资源替换成自己 Mod 的图片。

```java
var id = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
    "examplemod", "textures/gui/card.png");
var muted = Ui.newSignal(false);
Ui.image(() -> id, 128, 64).fit(Image.Fit.COVER).objectPosition(.5f, 0)
    .grayscale(muted::get).style(S.size(64, 64));
```

## 图标 · icon {#icon}

`Icon icon(Icon.Glyph glyph)`

`Icon icon(Supplier<Icon.Glyph> source)`

`Icon icon(ResourceLocation mask, int resolution)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `glyph` | `Icon.Glyph` | 字形重载 | 按正方形区域和着色参数自绘图标 |
| `source` | `Supplier<Icon.Glyph>` | 动态重载 | 按当前状态返回字形 |
| `mask` | `ResourceLocation` | 纹理重载 | 作为透明度蒙版的纹理 |
| `resolution` | `int` | 纹理必填 | 正整数源纹理分辨率 |
| `S.size` | `float, float` | 随字号 | 设置图标区域，图形在内部正方形居中 |
| `S.textColor` | `int` | 继承文字色 | 指定图标的 ARGB 着色 |
| `contentTransition` | `ContentTransition` | 无 | 更换动态字形时交叉淡化 |

可传 `Icon.Glyph`、动态图形供应函数或方形蒙版资源与正整数分辨率。绘制回调依次接收绘制上下文、正方形区域、着色值。`S.textColor` 设置着色，`contentTransition` 控制切换。

```java
Ui.icon((ctx, square, tint) -> ctx.fill(square, tint, 2))
    .style(S.size(12, 12), S.textColor(0xFF27AE80));
```

## SVG 图标 · icon {#svg}

`Icon icon(Svg svg)` · `Icon icon(ResourceLocation svgResource)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `svg` | `Svg` | 对象重载 | 复用已经解析的矢量图 |
| `svgResource` | `ResourceLocation` | 资源重载 | 读取资源包中的 SVG 文件 |
| `svg.withDark` | `boolean` | 跟随主题 | 固定使用深色或浅色配色，图标仍按透明度着色 |
| `S.size` | `float, float` | 随字号 | 设置图标区域，图形在内部正方形居中 |
| `S.textColor` | `int` | 继承文字色 | 指定图标的 ARGB 着色 |
| `contentTransition` | `ContentTransition` | 无 | 更换动态字形时交叉淡化 |

MineGo 已内置 JSVG，使用打包好的 Mod 时无需另装解析库。图标按 SVG 的透明度绘制，颜色继承自文字样式，也可以用 `S.textColor` 单独指定。

### 从资源包加载问号图标

将下面的内容保存到 `src/main/resources/assets/examplemod/icons/help.svg`。把目录和 Java 代码中的 `examplemod` 一起替换成你的 Mod ID。

```xml
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24"
     fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
  <circle cx="12" cy="12" r="10"/>
  <path d="M9 9a3 3 0 1 1 4.5 2.6Q12 12.5 12 14M12 17h0.01"/>
</svg>
```

在 `view()` 中传入相对命名空间根目录的路径，保留 `.svg` 后缀。只传一个 `ResourceLocation` 即可，带分辨率的双参数重载用于纹理蒙版。

```java
Ui.icon(ResourceLocation.fromNamespaceAndPath("examplemod", "icons/help.svg"))
    .style(S.size(14, 14), S.textColor(0xFFDFB97B))
    .tooltip(Component.literal("帮助说明"));
```

鼠标悬停时会显示提示，无需绑定点击事件。首次绘制时才读取文件，资源包重载后会清空缓存。如果出现 `Unable to load SVG`，先核对文件位置与报错中的资源 ID。

### 内联 SVG 与动态切换

用 `Svg.parse(String)` 或 `Svg.parse(byte[])` 解析内容。下面的示例在创建界面时解析两个箭头，勾选后通过 `Icon.svg` 生成的图形切换方向。

```java
var expanded = Ui.newSignal(false);
var right = Icon.svg(Svg.parse("""
    <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 16 16">
      <path d="M5 3L12 8L5 13Z"/>
    </svg>
    """));
var down = Icon.svg(Svg.parse("""
    <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 16 16">
      <path d="M3 5L8 12L13 5Z"/>
    </svg>
    """));
Ui.row().children(() -> {
    Ui.checkbox(expanded, "展开");
    Ui.icon(() -> expanded.get() ? down : right).style(S.size(16, 16));
});
```

固定图标可直接用 `Ui.icon(svg)`。动态切换资源包图标时，用 `Svg.load(id)` 代替示例中的 `Svg.parse(...)`，也可以添加[交叉淡化](../transitions.md#content)。

### 尺寸与颜色

- 图标默认跟随字号。在矩形区域内，图标以短边为边长居中绘制。MineGo 按图标尺寸和 GUI 缩放缓存纹理，单边最多 256 像素。
- 如果图标变成实心方块，检查 SVG 是否带有不透明背景。白色背景也会被着色，镂空区域应保持透明。
- 如需保留原色，可调用 `svg.rasterize(32, 32)` 获取 `BufferedImage`，宽高必须为正整数。SVG 禁止加载外部资源，请将图形直接写在文件中。

## 自定义画布 · canvas {#canvas}

`Canvas canvas(Canvas.Painter painter)`

| 配置项 | 类型或参数 | 默认值或使用条件 | 说明 |
| --- | --- | --- | --- |
| `painter` | `Canvas.Painter` | 必填 | 绘制回调，接收画布节点和绘制上下文 |
| `S.size` | `float, float` | 由布局决定 | 指定画布可用宽高 |

`painter` 接收画布节点和 `PaintContext`。用 `node.bounds()` 取得布局区域，`S.size` 指定空间。绘制时读取已有数据，避免在每帧创建子节点。

```java
Ui.canvas((node, ctx) -> ctx.fill(node.bounds(), 0xFF287B68, 4))
    .style(S.size(96, 12));
```

## 多行文字与原色图片

`Ui.text("一段说明").style(S.noWrap(false), S.maxLines(3), S.fixedLineHeight(14))` 按可用宽度换行，超出行数时省略。也可用 `S.lineHeight(1.5f)` 按字号设置行高。固定行高优先。支持显式换行、`S.tabSize`、`S.breakAll`、`S.letterSpacing` 和 `S.baselineShift`。文本默认按可用宽度换行。带颜色和字重的 Minecraft `Component` 在换行后保留各段样式。组合重音、旗帜和家庭表情按一个字素处理。

`Ui.image(svg).flipX(true).tint(0xFFFFFFFF)` 按原色显示 SVG。纹理和 SVG 图片均可用 `flipX`、`flipY`、`grayscale` 和 ARGB 乘色 `tint`。`svg.size()` 返回固有尺寸，资源包图片在读取尺寸时会解析资源。`svg.image(w,h)` 返回指定大小的原色位图。

### 文字样式与截断

`S.singleLine(true)` 在一行内省略过长内容，也允许文字在横向布局中收缩。`S.maxLines(n)` 限制行数，`S.ellipsis(" →")` 自定义末尾提示，`S.noWrap(true)` 关闭软换行。需要悬停查看全文时，可在节点上调用 `tooltipTruncated()`。

`S.textAlign(Align.CENTER)` 居中每行文字，`START` 和 `END` 随书写方向变化。可以在父节点设置 `S.bold(true)`、`S.italic(true)`、`S.underline(true)`、`S.strikethrough(true)` 和 `S.textBackground(0x80303030)`，富文本片段本身指定的样式优先。

### SVG 主题与动态图片

`Ui.image(svg)` 和 `Ui.icon(svg)` 跟随当前主题。内嵌的 style 块支持 `@media (prefers-color-scheme: dark)` 和 light 分支，以及同一块内的 `:root` 变量和 `var(--name)` 引用。此功能只解析常见的配色规则。图标仍然按蒙版着色。用 `svg.withDark(true)` 或 `svg.withDark(false)` 固定配色。

```java
var picture = Ui.newSignal(Svg.load(ResourceLocation.fromNamespaceAndPath("examplemod", "icons/map.svg")));
Ui.image(picture::get)
    .contentTransition(ContentTransition.crossfade(Animation.curve(150, Easings.LINEAR)));
```

信号改变时，布局立即采用新图的固有尺寸，新旧图片在该区域内交叉淡化。纹理图片也可以使用 `contentTransition`。
