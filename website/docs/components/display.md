# 文本、图像与绘制

动态文本通过回调读取状态。颜色使用 `0xAARRGGBB`，尺寸使用 GUI 像素。

[组件总览与导入](../components.md) · [节点通用配置](../nodes.md)

## 文本 · text {#text}

`Text text(String value)`

`Text text(Component value)`

`Text text(Supplier<Component> value)`

静态内容用字符串或 `Component`，动态内容用供应函数。`preserveSpaces()` 保留末尾空格，`truncateStart()` 和 `truncateMiddle()` 改变内容被截断的位置。`displayedText()` 查看显示结果，`value()` 读取源文本。

```java
Ui.text("assets/example/textures/gui/icon.png").truncateMiddle()
    .style(S.maxWidth(100)).tooltipTruncated();
```

## 格式化文本 · textf {#textf}

`Text textf(String format, Object... values)`

`format` 遵循 Java `String.format`。参数可直接传信号或 Memo，框架会读取 `Readable`。整数用 `%d`，小数用 `%.2f`，字面百分号写 `%%`。

```java
var rate = Ui.newSignal(72.5);
Ui.textf("完成 %.1f%%", rate);
```

## 富文本 · richText {#richtext}

`Text richText(Supplier<Component> spans)`

`spans` 返回带样式的 Minecraft `Component`。与 `text` 共用文本节点，样式在组件片段上设置，节点上的 `selectable()` 允许选取文字。

```java
Ui.richText(() -> Component.literal("稀有度：")
    .append(Component.literal("史诗").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE)))
    .selectable();
```

## 徽标 · badge {#badge}

`Badge badge(Supplier<Component> value)`

标签由回调返回，适合动态数量和状态。默认圆角 6，内边距取主题间距的 0.5 倍和 1.5 倍。可调整背景与文字颜色。

```java
var unread = Ui.newSignal(3);
Ui.badge(() -> Component.literal("未读 " + unread.get()));
```

## 头像 · avatar {#avatar}

`Node avatar(String name, ResourceLocation texture, int size)`

`Node avatar(String name, int size)`

`size` 是正整数边长。省略纹理时使用去除首尾空白后的首个字符，空名显示问号。传纹理时按同样的边长读取方形图片，名称仍作为语义标签。

```java
Ui.avatar("林间旅人", 24);
```

## 纹理图片 · image {#image}

`Image image(Supplier<ResourceLocation> value, int textureWidth, int textureHeight)`

`value` 返回资源位置，后两项是源纹理的宽高。显示尺寸用 `S.size` 另设。请将示例资源替换成自己 Mod 的图片。

```java
var id = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
    "examplemod", "textures/gui/card.png");
Ui.image(() -> id, 128, 64).style(S.size(64, 32));
```

## 图标 · icon {#icon}

`Icon icon(Icon.Glyph glyph)`

`Icon icon(Supplier<Icon.Glyph> source)`

`Icon icon(ResourceLocation mask, int resolution)`

可传 `Icon.Glyph`、动态图形供应函数或方形蒙版资源与正整数分辨率。绘制回调依次接收绘制上下文、正方形区域、着色值。`S.textColor` 设置着色，`contentTransition` 控制切换。

```java
Ui.icon((ctx, square, tint) -> ctx.fill(square, tint, 2))
    .style(S.size(12, 12), S.textColor(0xFF27AE80));
```

## 自定义画布 · canvas {#canvas}

`Canvas canvas(Canvas.Painter painter)`

`painter` 接收画布节点和 `PaintContext`。用 `node.bounds()` 取得布局区域，`S.size` 指定空间。绘制时读取已有数据，避免在每帧创建子节点。

```java
Ui.canvas((node, ctx) -> ctx.fill(node.bounds(), 0xFF287B68, 4))
    .style(S.size(96, 12));
```
