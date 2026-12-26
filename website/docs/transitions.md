# 样式与内容过渡

在类文件的导入区添加 `top.wxwind.minego.motion.*` 对应的类。用 `Transition.builder()` 选择哪些属性参与动画，再通过 `S.animate` 应用到节点。

## 交互状态过渡

```java
var highlight = Transition.builder()
    .animation(Animation.curve(160, Easings.EASE_OUT))
    .colors().radius().build();
Ui.button("查看详情").style(
    S.background(0xFF274556), S.radius(3),
    S.hover(S.background(0xFF127869), S.radius(8)),
    S.animate(highlight));
```

默认动画是 `Animations.SMOOTH`。不指定任何属性时包含颜色、透明度、圆角、姿态和边框宽度。显式指定后只处理选中的属性，可连续调用多个选择方法。

| 配置 | 控制内容 |
| --- | --- |
| `colors()` | 背景色、边框色、文字色 |
| `opacity()` | 透明度 |
| `radius()` | 圆角半径 |
| `border()` | 边框宽度，颜色由 `colors()` 控制 |
| `pose()` | 位移、旋转、缩放等变换 |
| `position()` | 布局重排后的位置变化 |
| `size()` | 布局尺寸变化 |
| `match(key)` | 关联前后两棵子树中表示同一对象的节点，使用稳定且唯一的键 |

## 提示文字进出场

```java
var visible = Ui.newSignal(false);
var fade = Transition.builder().animation(Animations.SNAPPY)
    .opacity().pose().build();
Ui.column().style(S.gap(6)).children(() -> {
    Ui.checkbox(visible, "显示提示");
    Ui.show(visible::get, () -> Ui.text("已解锁新条目").style(
        S.opacity(1), S.y(0),
        S.enter(S.opacity(0), S.y(6)),
        S.exit(S.opacity(0), S.y(-6)),
        S.animate(fade)));
});
```

`enter` 提供入场起点，普通样式是稳定状态，`exit` 提供离场终点。`opacity()` 选择透明度，`pose()` 覆盖这里的位移。颜色变化加 `colors()`，重排位置变化加 `position()`。


## 文字与图标交叉淡化 {#content}

`Text` 和 `Icon` 支持 `contentTransition(ContentTransition.crossfade(animation))`。让原节点持续存在，修改它绑定的内容。传入 `null` 可以取消内容过渡。

```java
var online = Ui.newSignal(false);
var fade = ContentTransition.crossfade(Animation.curve(180, Easings.EASE_IN_OUT));
Ui.column().children(() -> {
    Ui.text(() -> Component.literal(online.get() ? "在线" : "离线"))
        .contentTransition(fade);
    Ui.checkbox(online, "连接");
});
```

如果整个节点都由 `Ui.show` 移除，请用进出场样式。若节点保持不变而数值需要逐帧增长，参见[数值动画](./motion.md)。
