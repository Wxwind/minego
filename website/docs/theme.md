# 主题配置

从 `Theme.light()` 或 `Theme.dark()` 开始。每次设置都返回新主题，原主题保持不变。颜色使用 `0xAARRGGBB`，尺寸使用 Minecraft GUI 像素。

```java
import top.wxwind.minego.Ui;
import top.wxwind.minego.style.Theme;
import top.wxwind.minego.style.ScrollbarStyle;
import java.time.Duration;

// 在视图构建方法中
Theme page = Theme.dark()
    .withAccent(0xFFFFCC00)
    .radius(4)
    .spacing(5)
    .tooltipDelay(Duration.ofMillis(300));
var current = Ui.newSignal(page);
Ui.themed(current::get).children(() -> {
    Ui.primaryButton("切换浅色").onClick(() -> current.set(Theme.light()));
    Ui.button("恢复").onClick(() -> current.set(page));
});
```

将 `Ui.themed` 放在根部即可统一界面。放在子树时只影响内部组件。单个节点可以使用 `node.themeScope(() -> page)`。构建时用 `Ui.theme()` 读取当前主题，响应式绑定中用 `node.observeTheme()` 跟踪后续变化。

## 迁移已有主题

旧的公开构造方法、预设常量和 `metrics` 已移除。原先按顺序传入一组颜色的代码可以按字段名改写。以下示例保留自定义主色上的文字颜色。

```java
Theme palette = Theme.dark()
    .background(0xFF18181B).surface(0xFF27272A)
    .surfaceHover(0xFF323236).surfacePressed(0xFF3C3C41)
    .text(0xFFF4F4F5).textMuted(0xFFA1A1AA).border(0xFF3F3F46)
    .withAccent(0xFFFFCC00).accentText(0xFF18181B)
    .fontSize(9).spacing(4);
```

原来的 `hover`、`pressed`、`muted`、`onAccent` 分别对应 `surfaceHover`、`surfacePressed`、`textMuted`、`accentText`。除深色标志外，去掉参数即可读取配置。深色标志用 `isDark()` 读取，`dark(boolean)` 仅修改标志，切换整套颜色请使用工厂方法。

## 颜色与交互

| 配置 | 用途 |
| --- | --- |
| `background`、`surface`、`surfaceHover`、`surfacePressed` | 主题容器背景、控件表面及悬停、按下状态 |
| `text`、`textMuted`、`border` | 正文、次要文字、边框 |
| `borderStrong` | 复选框和单选项的强边框，未设置时从边框色向文字色混合 25% |
| `accent`、`accentHover`、`accentPressed`、`accentText` | 主色、悬停色、按下色、主色上的文字 |
| `inactiveAccent` | 窗口失焦时的主色，同时影响悬停、按下和选区。设为 0 保留原色 |
| `danger`、`warning`、`success` | 错误、警告和成功状态的语义颜色，供控件和自绘使用 |
| `selection`、`focus` | 文本选区和键盘焦点环 |
| `inverse`、`inverseText` | Tooltip 和 Toast 的背景与文字。省略时分别跟随 text 和 background |
| `disableAutoDimming`、`disabledOpacity` | 默认禁用时乘以 0.5，有效范围 (0, 1]，越界回退到 0.5。关闭自动变暗不恢复交互 |

`accent(argb)` 只改一个字段。`withAccent(argb)` 会将主色设为不透明，按深浅模式推导悬停色、按下色、选区和焦点色，根据亮度选择主色上的文字。单独覆盖某一项时请放在 `withAccent` 之后。可通过 `theme.resolve(Theme.Color.BORDER_STRONG)` 解析调色板颜色。

`theme.withPreferences(new Theme.Preferences(null, true, 1.25f))` 保留主色，开启高对比度并将字号放大到 125%。三个参数分别为可选主色、高对比度、文字缩放倍数，由 Mod 提供。重复应用不会累乘。传入 `new Theme.Preferences(null, false, 1)` 可撤回偏好，同时保留之后手动修改的值。

## 尺寸和时间

| 配置 | 默认行为 |
| --- | --- |
| `radius` | 默认 6，分段子项比它小 2，菜单比它大 2，最低为 0。显式的 `S.radius` 优先 |
| `spacing`、`space(n)` | 间距单位默认 4，非正数回退到 4。space 返回 n 倍单位。baseStyle 的间距和大于 1 的固定尺寸随之缩放，style 的显式值保持不变 |
| `fontSize`、`rem(n)` | 默认和非正数回退值为原生字号 9，rem 返回 n 倍字号 |
| `font` | 空字符串使用原生字体，资源 ID 如 `minecraft:uniform` 用于 Text 和 Tooltip。原生编辑器仍由 Minecraft 排版 |
| `focusRingWidth`、`focusRingOffset` | 宽度默认 2，偏移默认 1，零偏移贴边、负值向内。节点的 focusRingColor 和 focusRingOffset 优先 |
| `tooltipDelay`、`tooltipWarm` | 使用 Duration，默认等待 600 ms，连续悬停窗口为延迟的 2/3。详见[提示时间](./nodes.md#悬停延迟与连续提示) |

## 滚动条

`scrollbar` 设置滑块颜色，`scrollbarWidth` 设置滑块宽度，默认 6。`scrollbarStyle` 设置详细样式，滚动视图可再覆盖个别字段。当前 ScrollView 仅纵向滚动。

```java
var bars = ScrollbarStyle.defaults()
    .trackWidth(10).thumbWidth(4).minLength(16).maxLengthRatio(.5f)
    .track(0x22000000).hover(0xCCFFFFFF).active(0xFFFFFFFF);
Ui.themed(Theme.dark().scrollbarStyle(bars)).children(() -> {
    Ui.scrollView().scrollbars(true)
        .scrollbarStyle(ScrollbarStyle.defaults().square(true).flush(true))
        .children(() -> Ui.text("内容"));
});
```

- `trackWidth` 默认比 `thumbWidth` 多 6，滑块居中，宽度不超过轨道。轨道也是点击区域。
- `radius` 默认为滑块宽度的一半，`square(true)` 使用直角，显式正半径优先。`flush(true)` 去掉两端各 2 像素的间距。
- `minLength` 默认 24，受可用长度限制。`maxLengthRatio` 默认不限制，设为 1 可取消上层比例限制，最小长度优先。
- `track` 默认透明。`thumb` 默认继承主题的 scrollbar，`hover` 和 `active` 默认继承滑块颜色。
