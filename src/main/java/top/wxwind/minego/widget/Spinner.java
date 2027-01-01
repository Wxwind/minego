package top.wxwind.minego.widget;
import top.wxwind.minego.Ui;
import top.wxwind.minego.motion.*;
import top.wxwind.minego.style.*;
public final class Spinner extends Canvas {
    public Spinner() {
        super((node, c) -> {
            var r = node.bounds();
            float cx = r.x() + r.width() / 2;
            c.fill(new top.wxwind.minego.layout.Rect(cx - 1, r.y(), 2, 5), node.drawnTheme().accent(), 1);
            c.fill(new top.wxwind.minego.layout.Rect(cx - 1, r.bottom() - 3, 2, 3), node.drawnTheme().accent() & 0xffffff | 0x55000000,
                    1);
        });
        var spin = Ui.keyframes(
                java.util.List.of(Keyframe.atMillis(0, 0), Keyframe.atMillis(1000, 360, Easings.LINEAR)), true,
                false);
        style(() -> S.of(S.size(14, 14), S.rotate(spin.get())));
    }
}
