package top.wxwind.minego.testing;

import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import top.wxwind.minego.Ui;
import top.wxwind.minego.motion.*;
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

    @Test void imageShowsBitmapAndSvg() {
        var svg=Svg.parse("<svg xmlns='http://www.w3.org/2000/svg' width='30' height='12'><rect width='30' height='12' fill='red'/></svg>");
        assertEquals(30,svg.size().width());
        assertEquals(12,svg.size().height());
        assertEquals(0xffff0000,svg.image(60,24).getRGB(30,12));
        try (var t=new UiTester(() -> Ui.row().children(() -> {
            Ui.image(() -> null,30,12);
            Ui.image(svg);
        }),100,40)) {
            assertNotNull(t.view());
        }
    }

    @Test void svgWithDark() {
        var svg=Svg.parse("""
            <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20">
            <style>:root { --bg: #ffffff } @media (prefers-color-scheme: dark) { :root { --bg: #0d1117 } }
            rect { fill: var(--bg) }</style><rect width="20" height="20"/></svg>
            """);
        assertEquals(0xffffffff,svg.image(20,20).getRGB(10,10));
        assertEquals(0xff0d1117,svg.forTheme(true).image(20,20).getRGB(10,10));
        assertEquals(0xffffffff,svg.withDark(false).forTheme(true).image(20,20).getRGB(10,10));
        assertEquals(0xff0d1117,svg.withDark(true).forTheme(false).image(20,20).getRGB(10,10));
    }

    @Test void imageContentTransition() {
        var red=Svg.parse("<svg xmlns='http://www.w3.org/2000/svg' width='20' height='10'><rect width='20' height='10' fill='red'/></svg>");
        var blue=Svg.parse("<svg xmlns='http://www.w3.org/2000/svg' width='40' height='10'><rect width='40' height='10' fill='blue'/></svg>");
        var src=Ui.newSignal(red);
        try (var t=new UiTester(() -> Ui.image(src::get)
                .contentTransition(ContentTransition.crossfade(Animation.curve(100,Easings.LINEAR)))
                .label(Component.literal("photo")),200,100)) {
            assertEquals(20,t.find("photo").orElseThrow().width());
            src.set(blue);
            t.advance(java.time.Duration.ofMillis(34));
            assertEquals(40,t.find("photo").orElseThrow().width());
            t.advance(java.time.Duration.ofMillis(150));
            assertEquals(10,t.find("photo").orElseThrow().height());
        }
    }
}
