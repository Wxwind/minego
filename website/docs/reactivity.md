# 响应式状态

`view()` 建树时读取的普通 Java 值是当时的快照。需要跟着状态变化的内容，要在受追踪的回调里读取，或传递信号本身。以下片段均可放入快速开始的 `view()` 中。

## 保存和派生数据

```java
var amount = Ui.newSignal(1);
var cost = Ui.newMemo(() -> amount.get() * 5);
Ui.column().style(S.gap(6)).children(() -> {
    Ui.textf("数量 %d，合计 %d 绿宝石", amount, cost);
    Ui.button("增加").onClick(() -> amount.update(n -> n + 1));
    Ui.button("减少").onClick(() -> amount.update(n -> n - 1))
        .disabled(() -> amount.get() <= 1);
});
```

`set(value)` 直接赋值，`update(fn)` 根据旧值计算新值。`newMemo` 适合能从其他数据推导出的值，例如总价或筛选结果。计算时避免写入它依赖的信号。

| 写法 | 结果 |
| --- | --- |
| `Ui.text("数量 " + amount.get())` | 建树时拼接一次 |
| `Ui.textf("数量 %d", amount)` | 格式化时读取信号 |
| `Ui.text(() -> Component.literal("数量 " + amount.get()))` | 回调读取依赖，可返回带样式或翻译的组件 |
| `amount.peek()` | 读取当前值，不登记依赖 |

默认用 `Objects.equals` 忽略相等的写入。列表更新请生成新集合，参见[结构与列表](./flow.md)。

## 观察变化与清理

```java
var query = Ui.newSignal("");
var changes = Ui.newSignal(0);
Ui.watch(query::get, (next, previous) -> {
    if (previous != null) changes.update(n -> n + 1);
});
Ui.column().children(() -> {
    Ui.textInput(query).style(S.width(160), S.height(20));
    Ui.textf("已修改 %d 次", changes);
});
```

`Ui.watch` 注册时立即执行一次，参数依次是新值和旧值，首次旧值为 `null`。这里的查询始终为非空引用，因而可以用旧值判断首次调用。只有读取函数被追踪，在回调中修改计数不会再次触发该观察器。

`Ui.effect` 会跟踪执行期间读取的依赖，适合同时与多个信号同步的外部操作。只想在点击「保存」时提交，就直接写在 `onClick` 里，避免初始化时提交。

每个作用域由 `Owner` 管理。创建外部订阅后，在同一作用域调用 `Ui.onCleanup(subscription::close)`（假设 `close` 不抛受检异常）。在 effect 或 watch 的回调里注册的清理函数，会在下次执行前或作用域销毁时运行。不要让后台任务长期持有已关闭的控件。

## 从后台更新

`Signal.set` 要求在 Minecraft 客户端线程执行。网络或异步任务返回后，用 `Minecraft.getInstance().execute(() -> amount.set(receivedAmount))` 切回客户端线程。若结果只属于某个界面，在写入前检查界面仍然有效，并丢弃过期请求。
