# 关键帧、时间轴与逐帧回调

在快速开始的导入之外添加 `java.util.List` 和 `top.wxwind.minego.motion.*`。下面三种对象都由创建时的作用域管理。

## 关键帧 {#keyframes}

`Ui.keyframes(frames, repeat, alternate)` 接受非空列表，按时间排序。`repeat` 控制是否重复，`alternate` 使重复时奇数轮倒放。以下示例用 800 毫秒从低透明度过渡到完全不透明，再沿原路返回。

```java
var pulse = Ui.keyframes(List.of(
    Keyframe.atMillis(0, 0.35f),
    Keyframe.atMillis(800, 1f, Easings.EASE_IN_OUT)
), true, true);
Ui.text("等待玩家加入").style(() -> S.of(S.opacity(pulse.get())));
```

建议从 0 毫秒开始，时间点严格递增。每段采用终点帧指定的缓动。最后一帧的时间决定周期。`get()` 订阅当前值，`peek()` 仅取样。

## 时间轴 {#timeline}

`Ui.newTimeline()` 创建共享播放位置的时间轴。下面先淡入标题，再将文字上移。每条轨道返回一个可读取的浮点值。

```java
var line = Ui.newTimeline();
var alpha = line.tween(Tween.of(0f, 1f, 200));
var offset = line.tween(Tween.of(8f, 0f, 300, Easings.EASE_IN_OUT));
Ui.column().style(S.gap(10)).children(() -> {
    Ui.text("任务完成").style(() -> S.of(S.opacity(alpha.get()), S.y(offset.get())));
    Ui.row().style(S.gap(4)).children(() -> {
        Ui.button("重播").onClick(line::restart);
        Ui.button("暂停").onClick(line::pause);
        Ui.button("继续").onClick(line::play);
        Ui.button("倒放").onClick(line::reverse);
    });
});
```

| 方法 | 行为 |
| --- | --- |
| `Tween.of(from, to, millis)` | 用毫秒指定时长，默认 `EASE_OUT` |
| `line.tween(tween)` | 从上一条轨道的结束时间开始 |
| `line.tween(tween, startNanos)` | 显式指定起点，单位为纳秒。传 `0L` 可与第一条并行 |
| `seekProgress(0.5f)` | 定位到一半并暂停，输入限制在 0 到 1 |
| `play()`、`reverse()` | 从当前进度向前或向后播放 |
| `restart()`、`pause()` | 从头正放、暂停 |
| `durationNanos()`、`playing()` | 查询总时长与播放状态 |

## 逐帧回调

`Ui.onFrame` 创建后即开始运行。回调返回 `true` 继续，返回 `false` 停止。`Frame.nowNanos()` 是当前纳秒时间，`deltaSeconds()` 是距上次回调的秒数。用时间差计算变化量，避免高帧率下动画更快。

```java
var elapsed = Ui.newSignal(0f);
var loop = Ui.onFrame(frame -> {
    elapsed.update(t -> Math.min(1f, t + frame.deltaSeconds()));
    return elapsed.peek() < 1f;
});
Ui.column().children(() -> {
    Ui.progressBar(elapsed::get).style(S.width(140));
    Ui.button("再来一次").onClick(() -> {
        elapsed.set(0f);
        loop.start();
    });
});
```

`stop()` 暂停回调，`start()` 可再次启动，`running()` 查询状态。需要跟随玩家减少动画设置时，优先用[数值动画](./motion.md)或时间轴。
