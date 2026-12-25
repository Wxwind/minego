package top.wxwind.minego.debug;

import net.minecraft.network.chat.Component;
import top.wxwind.minego.Ui;
import top.wxwind.minego.minecraft.MineGoScreen;
import top.wxwind.minego.motion.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.style.*;

import java.util.ArrayList;
import java.util.List;

/** In-game acceptance gallery; open explicitly from development code or the debugger. */
public final class MyGoUiGalleryScreen extends MineGoScreen {
    public MyGoUiGalleryScreen() {
        super(Component.literal("MyGo UI Gallery"));
    }
    @Override
    protected void view() {
        Signal<Integer> count = Ui.newSignal(0);
        Signal<String> query = Ui.newSignal("");
        Signal<List<Integer>> rows = Ui.newSignal(new ArrayList<>(List.of(1, 2, 3)), List::equals);
        var transition = Transition.builder()
                                 .animation(Animations.SNAPPY)
                                 .colors()
                                 .opacity()
                                 .radius()
                                 .pose()
                                 .position()
                                 .build();
        Ui.column()
                .style(S.width(Length.FILL), S.height(Length.FILL), S.padding(18), S.gap(10),
                        S.background(0xFFEEE8DC), S.align(Align.CENTER))
                .children(() -> {
                    Ui.text("MyGo-aligned UI").style(S.textColor(0xFF30281E));
                    Ui.text(() -> Component.literal("Count: " + count.get()))
                            .contentTransition(ContentTransition.crossfade(Animation.curve(140, Easings.EASE_OUT)))
                            .style(S.textColor(0xFF5C5145));
                    Ui.row().style(S.gap(8), S.align(Align.CENTER)).children(() -> {
                        Ui.primaryButton("Increment")
                                .style(S.animate(transition))
                                .onClick(() -> count.update(v -> v + 1));
                        Ui.button("Toggle row").style(S.animate(transition)).onClick(() -> rows.update(old -> {
                            ArrayList<Integer> next = new ArrayList<>(old);
                            if (next.contains(4))
                                next.remove(Integer.valueOf(4));
                            else
                                next.addFirst(4);
                            return next;
                        }));
                    });
                    Ui.textInput(query)
                            .placeholder(Component.literal("Type with Minecraft IME"))
                            .style(S.width(220), S.height(18));
                    Ui.show(()
                                    -> count.get() % 2 == 0,
                            ()
                                    -> Ui.text("Even branch")
                                               .style(S.opacity(1), S.enter(S.opacity(0), S.y(6)),
                                                       S.exit(S.opacity(0), S.y(-6)), S.animate(transition)),
                            ()
                                    -> Ui.text("Odd branch")
                                               .style(S.opacity(1), S.enter(S.opacity(0), S.scale(.9f)),
                                                       S.exit(S.opacity(0)), S.animate(transition)));
                    Ui.column().style(S.gap(4)).children(
                            ()
                                    -> Ui.forEach(rows::get,
                                            value
                                            -> value,
                                            value
                                            -> Ui.text("Keyed row " + value)
                                                       .style(S.padding(3), S.background(0xFFE1D8C8), S.radius(5),
                                                               S.animate(transition))));
                });
    }
}
