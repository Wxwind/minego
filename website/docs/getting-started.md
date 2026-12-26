# 快速开始

完成[依赖接入](./installation.md)后，用两个 Java 文件注册一个客户端命令。运行 `/minego_demo` 会打开计数器，不需要修改地图或安装服务端命令。

## 1. 创建界面

在 `src/main/java/example/client/CounterScreen.java` 中写入以下代码。两个文件的包名可以一起改成你自己的客户端包名。

```java
package example.client;

import net.minecraft.network.chat.Component;
import top.wxwind.minego.Ui;
import top.wxwind.minego.minecraft.MineGoScreen;
import top.wxwind.minego.style.Align;
import top.wxwind.minego.style.Justify;
import top.wxwind.minego.style.Length;
import top.wxwind.minego.style.S;

public final class CounterScreen extends MineGoScreen {
    public CounterScreen() {
        super(Component.literal("计数器"));
    }

    @Override
    protected void view() {
        var count = Ui.newSignal(0);
        Ui.column().style(
            S.width(Length.FILL), S.height(Length.FILL),
            S.align(Align.CENTER), S.justify(Justify.CENTER),
            S.background(0xFF172532), S.gap(8)
        ).children(() -> {
            Ui.textf("计数 %d", count).style(S.textColor(0xFFFFFFFF));
            Ui.row().style(S.gap(6)).children(() -> {
                Ui.primaryButton("加一").onClick(() -> count.update(n -> n + 1));
                Ui.button("重置").onClick(() -> count.set(0));
            });
        });
    }
}
```

`view()` 建立节点树。外层纵向排列，内层横向放两个按钮。把 `count` 本身交给 `textf`，它才能在点击后读到新值。

## 2. 注册客户端命令

新建 `src/main/java/example/client/DemoCommands.java`，将 `examplemod` 替换成你的 Mod ID。命令执行时聊天界面可能还没关闭，使用 `tell` 将打开操作排入客户端任务队列。

```java
package example.client;

import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

@EventBusSubscriber(modid = "examplemod", value = Dist.CLIENT)
public final class DemoCommands {
    @SubscribeEvent
    public static void register(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("minego_demo")
            .executes(context -> {
                Minecraft client = Minecraft.getInstance();
                client.tell(() -> client.setScreen(new CounterScreen()));
                return 1;
            }));
    }
}
```

如果已有客户端按钮，在它的回调中调用 `Minecraft.getInstance().setScreen(new CounterScreen())` 即可，可以省略整个命令类。

## 3. 在游戏里验证

在你的 Mod 工程中运行 `.\gradlew.bat runClient`，进入世界后执行 `/minego_demo`。

| 操作 | 预期结果 |
| --- | --- |
| 连续点两次「加一」 | 文本从「计数 0」变为「计数 2」 |
| 调整游戏窗口大小 | 内容仍居中，计数保留 |
| 点击「重置」 | 计数回到 0 |
| 再加一，按 Esc，重新执行命令 | 新界面从 0 开始 |

想在关闭后保留计数，请阅读[界面生命周期](./screen.md)。命令未出现或按钮没有更新时，查看[常见问题](./faq.md)。
