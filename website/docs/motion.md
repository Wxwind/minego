# 数值动画与曲线

本章示例在[快速开始](./getting-started.md)的基础上导入 `top.wxwind.minego.motion.*`，使用列表时再导入 `java.util.List`。

| 想实现的效果 | 使用方式 |
| --- | --- |
| 进度、坐标等单个数值平滑改变 | `Ui.newAnimated` |
| 悬停变色、展开淡入、排序移动 | [样式过渡](./transitions.md) |
| 不换节点，只替换文字或图标 | [内容过渡](./transitions.md#content) |
| 周期闪烁或旋转 | [关键帧](./timeline.md#keyframes) |
| 编排多个阶段，暂停、定位或倒放 | [时间轴](./timeline.md#timeline) |

## 进度条平滑更新

```java
var progress = Ui.newAnimated(0f, Animations.SMOOTH);
Ui.column().style(S.gap(6)).children(() -> {
    Ui.progressBar(progress::get).style(S.width(150));
    Ui.button("完成一半").onClick(() -> progress.set(0.5f));
    Ui.button("立即清空").onClick(() -> progress.jump(0f));
});
```

`set` 改变目标，`get` 读取当前动画值，`jump` 立即到达指定值。`progressBar` 使用 0 到 1，其他范围可用 `Ui.meter(value, min, max)`。不要让动画中间值决定实际任务是否结束。


## 控制数值

`Ui.newAnimated(初值, 动画)` 返回 `AnimatedFloat`，由当前作用域管理。初值与目标值应为有限浮点数。

| 方法 | 用途 |
| --- | --- |
| `set(target)` | 按创建时的动画向目标移动 |
| `animate(target, animation)` | 给这次变化单独指定动画 |
| `jump(value)` | 立即定位到指定值 |
| `stop()` | 停在当前位置 |
| `get()`、`peek()` | 读取当前值，后者不订阅变化 |
| `target()`、`velocity()` | 查询目标值、速度 |
| `settled().get()` | 订阅是否已经稳定 |

## 固定时长与缓动

`Animation.curve(毫秒, 缓动)` 创建时长明确的动画，`delay(毫秒)` 返回带延迟的配置。时长和延迟均不能为负数。

```java
var curve = Animation.curve(240, Easings.EASE_OUT).delay(60);
var opacity = Ui.newAnimated(1f, curve);
Ui.column().children(() -> {
    Ui.text("提示信息").style(() -> S.of(S.opacity(opacity.get())));
    Ui.button("淡出").onClick(() -> opacity.set(0f));
    Ui.button("恢复").onClick(() -> opacity.jump(1f));
});
```

`LINEAR` 匀速，`EASE_IN` 慢起，`EASE_OUT` 慢停，`EASE_IN_OUT` 两端较慢。需要自定义曲线时用 `Easings.cubicBezier(x1, y1, x2, y2)`。

## 弹簧参数

| 预设 | 质量 | 刚度 | 阻尼 | 精度 |
| --- | ---: | ---: | ---: | ---: |
| `Animations.SMOOTH` | 1 | 170 | 26 | 0.001 |
| `Animations.SNAPPY` | 1 | 260 | 22 | 0.001 |
| `Animations.BOUNCY` | 1 | 210 | 14 | 0.001 |

自定义时使用 `Animation.spring(new SpringOptions(1f, 200f, 20f, 0.001f))`。参数顺序与表格一致。各项必须有限且非负，传 0 时该项回退到平滑预设的对应值。其他参数相同时，提高刚度会加快回弹，提高阻尼会减弱振荡。

## 尊重玩家设置

可以在构建界面时调用 `Ui.motionPreference(MotionPreference.REDUCED)` 或 `DISABLED`，正常模式是 `FULL`。用按钮文字、图标或状态提示同时表达结果，确保关闭动画仍能看懂变化。
