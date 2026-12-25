package top.wxwind.minego.widget;

import java.util.*;

import net.minecraft.network.chat.Component;
import top.wxwind.minego.Ui;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.style.*;

import top.wxwind.minego.motion.FrameLoop;
import top.wxwind.minego.runtime.UiRuntime;

public final class ToastViewport extends Container {
    private record Toast(long id, Component message, long until, String label, Runnable action) {}
    private final Signal<List<Toast>> entries = new Signal<>(List.of());
    private final UiRuntime runtime = Ui.current();
    private final FrameLoop timer;
    private long serial;
    public ToastViewport() {
        super(Flow.COLUMN);
        baseStyle(S.gap(3), S.align(Align.END));
        children(() -> Ui.forEach(entries::get, Toast::id, item -> Ui.row()
                .themedStyle(t -> S.of(S.background(t.surface()), S.textColor(t.text()), S.padding(t.spacing()),
                        S.gap(t.spacing()), S.radius(4), S.align(Align.CENTER))).children(() -> {
                    Ui.text(item.message);
                    if (item.action != null) Ui.button(item.label).onClick(() -> {
                        dismiss(item.id); item.action.run();
                    });
                    Ui.button("×").onClick(() -> dismiss(item.id));
                })));
        timer = owner().own(top.wxwind.minego.motion.AnimationEngine.current().onFrame(frame -> {
            entries.update(old -> old.stream().filter(t -> t.until > frame.nowNanos()).toList());
            return !entries.peek().isEmpty();
        }));
        timer.stop();
    }
    public long show(String message) { return show(Component.literal(message), 3000, null, null); }
    public long show(Component message, long millis, String label, Runnable action) {
        if (!valid() || millis <= 0) throw new IllegalArgumentException("Invalid toast lifetime");
        long id = ++serial;
        List<Toast> next = new ArrayList<>(entries.peek());
        next.add(new Toast(id, message, runtime.now() + Math.multiplyExact(millis, 1_000_000L), label, action));
        entries.set(List.copyOf(next));
        timer.start();
        return id;
    }
    public void dismiss(long id) {
        entries.update(old -> old.stream().filter(t -> t.id != id).toList());
        if (entries.peek().isEmpty()) timer.stop();
    }
}
