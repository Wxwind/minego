# 布局与样式

布局以 Minecraft 缩放后的 GUI 像素为单位。先给最外层容器分配可用区域，再用主轴和交叉轴定位子元素。

## 做一个居中的面板

```java
Ui.column().style(S.width(Length.FILL), S.height(Length.FILL),
    S.justify(Justify.CENTER), S.align(Align.CENTER)).children(() -> {
    Ui.column().style(S.width(200), S.padding(10, 12), S.gap(8),
        S.background(0xFFF1F5F3), S.radius(6),
        S.border(1, 0xFFABC5BF)).children(() -> {
        Ui.text("图鉴").style(S.textColor(0xFF153832));
        Ui.grid().style(S.columns(2), S.gap(4)).children(() -> {
            Ui.text("已发现");
            Ui.text("12 / 30");
        });
    });
});
```

| 容器 | 主轴 `S.justify` | 交叉轴 `S.align` |
| --- | --- | --- |
| `Ui.row()` | 水平，例如 `Justify.SPACE_BETWEEN` 分散左右两端 | 垂直，例如 `Align.CENTER` 垂直居中 |
| `Ui.column()` | 垂直 | 水平 |

主轴需要有剩余空间才能看出居中或分散效果。`Length.FILL` 请求填充可用空间。`S.gap` 设置相邻元素间距，`S.padding(10, 12)` 表示上下 10、左右 12。颜色采用 `0xAARRGGBB`，最高字节 `FF` 表示不透明。

## 让样式响应状态

```java
var pinned = Ui.newSignal(false);
Ui.button("置顶").onClick(() -> pinned.update(v -> !v))
    .style(() -> S.of(
        S.background(pinned.get() ? 0xFF167660 : 0xFF334155),
        S.textColor(0xFFFFFFFF),
        S.hover(S.border(1, 0xFF70E5C1)),
        S.pressed(S.opacity(0.8f))));
```

固定样式直接传给 `style`。依赖信号时用 `style(() -> S.of(...))`。鼠标悬停、按下、焦点和禁用状态可分别用 `S.hover`、`S.pressed`、`S.focused` 和 `S.disabled`。要阻止点击，还要设置节点的 `disabled`。

## 选择容器

- 小型等列面板用 `Ui.grid()`，大量固定尺寸条目用 [gridView](./lists.md)。
- 内容可能超高时用 `Ui.scrollView()`，给它明确的高度，让内部内容有滚动空间。
- 在同一区域叠放图像和标记用 `Ui.zStack()`。需要覆盖整个窗口时用 [overlay](./layers.md)。
- 局部统一主题用 `Ui.themed(theme).children(...)`，在子树内通过 `Ui.theme()` 获取当前主题。
