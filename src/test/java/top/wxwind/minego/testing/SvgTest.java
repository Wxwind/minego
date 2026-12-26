package top.wxwind.minego.testing;

import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import top.wxwind.minego.Ui;
import top.wxwind.minego.UiView;
import top.wxwind.minego.render.Svg;
import top.wxwind.minego.style.S;
import static org.junit.jupiter.api.Assertions.*;

class SvgTest {
    private static final Svg VECTOR = Svg.parse("""
        <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24">
          <circle cx="12" cy="12" r="10" fill="none" stroke="#ff0000" stroke-width="2"/>
          <path fill="#00ff00" d="M10 8h4v8h-4z"/>
        </svg>
        """);

    @Test void rasterizesPathsAndStrokesAtDifferentResolutions() {
        for (int size : new int[]{24,48,96}) {
            var image = VECTOR.rasterize(size,size);
            assertEquals(0, image.getRGB(0,0) >>> 24);
            assertEquals(0xff00ff00, image.getRGB(size/2,size/2));
            assertTrue((image.getRGB(size/2,size/12) & 0x00ffffff) == 0xff0000);
        }
        assertThrows(IllegalArgumentException.class, () -> VECTOR.rasterize(0, 24));
        assertThrows(IllegalArgumentException.class, () -> Svg.parse("<not-svg/>"));
    }

    @Test void svgIconTooltipDoesNotNeedClickHandler() {
        var tip = Component.literal("Help");
        var view = UiView.manual(() -> Ui.icon(VECTOR).style(S.size(24,24)).tooltip(tip),0);
        try {
            view.resize(24,24);
            view.mouseMoved(12,12);
            view.headlessFrame();
            assertNull(view.tooltip());
            view.advanceHeadless(700_000_000L);
            assertEquals(tip,view.tooltip());
            view.mouseMoved(40,40);
            view.headlessFrame();
            assertNull(view.tooltip());
        } finally { view.close(); }
    }
}
