package top.wxwind.minego.minecraft;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import top.wxwind.minego.widget.ScrollView;
import top.wxwind.minego.MineGo;
import top.wxwind.minego.Ui;
import top.wxwind.minego.UiView;
import top.wxwind.minego.style.S;
import top.wxwind.minego.render.PaintContext;
import top.wxwind.minego.layout.Rect;

/** Isolated client fixture. Only loaded by runClientTest. */
@EventBusSubscriber(modid = MineGo.MOD_ID, value = net.neoforged.api.distmarker.Dist.CLIENT)
public final class MineGoClientTest {
    private static int scale, frames, ticks;
    private static MineGoScreen screen;

    private static void check(boolean ok, String message) {
        if (!ok)
            throw new AssertionError(message);
    }
    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) throws Exception {
        if (!Boolean.getBoolean("uiSmoke"))
            return;
        Minecraft mc = Minecraft.getInstance();
        check(++ticks < 1800, "Client test timeout");
        if (mc.getOverlay() != null)
            return;
        if (scale == 0) {
            if (!(mc.screen instanceof TitleScreen
                        || mc.screen instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen))
                return;
            ScrollView[] scroller = {null};
            var editorView = UiView.create(() -> {
                scroller[0] = Ui.scrollView();
                scroller[0].style(S.size(120, 40)).children(() -> {
                    Ui.textInput(Ui.newSignal("")).style(S.size(100, 18));
                    Ui.box().style(S.size(100, 150));
                });
            });
            try {
                editorView.resize(120, 40);
                editorView.headlessFrame();
                check(scroller[0].maxOffset() > 0, "Scrollable editor fixture");
                check(editorView.mouseClicked(5, 5, 0), "Editor hit");
                editorView.mouseReleased(5, 5, 0);
                editorView.keyPressed(267, 0, 0);
                editorView.keyPressed(32, 0, 0);
                check(scroller[0].offset() == 0, "Editor keys scrolled parent");
            } finally {
                editorView.close();
            }
            screen = new MineGoScreen(net.minecraft.network.chat.Component.literal("MineGo")) {
                @Override protected void view() {
                    Ui.column().children(() -> {
                        Ui.text("MineGo");
                        Ui.icon(top.wxwind.minego.render.Svg.parse("""
                            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24">
                              <circle cx="12" cy="12" r="10" fill="none" stroke="currentColor" stroke-width="2"/>
                              <path d="M10 8h4v8h-4z" fill="currentColor"/>
                            </svg>
                            """)).style(S.size(24,24), S.textColor(0xff27ae80));
                    });
                }
            };
            mc.setScreen(screen);
        } else if (frames < 3)
            return;
        if (++scale > 4) {
            mc.setScreen(null);
            check(screen.ui() == null, "Screen was not disposed");
            System.out.println("MINEGO_CLIENT_PASS");
            java.nio.file.Files.writeString(mc.gameDirectory.toPath().resolve("passed.txt"), "OK");
            mc.stop();
            return;
        }
        frames = 0;
        var window = mc.getWindow();
        window.setGuiScale(scale);
        var before = screen.ui();
        screen.resize(mc, window.getGuiScaledWidth(), window.getGuiScaledHeight());
        check(before != null && before == screen.ui(), "View replaced on resize");
    }

    @SubscribeEvent
    public static void draw(ScreenEvent.Render.Post event) throws Exception {
        if (screen == null || event.getScreen() != screen || ++frames != 2)
            return;
        Minecraft mc = Minecraft.getInstance();
        var g = event.getGuiGraphics();
        g.flush();
        PaintContext c = new PaintContext(g, mc.font);
        float[] color = RenderSystem.getShaderColor().clone();
        c.pushClip(new Rect(0, 0, 20, 20));
        c.pushClip(new Rect(1, 1, 3, 3));
        var shader = RenderSystem.getShader();
        int bound = RenderSystem.getShaderTexture(0);
        boolean blend = org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_BLEND);
        c.pushOpacity(.5f);
        for (int i = 0; i < 8; i++) c.image(ResourceLocation.withDefaultNamespace("textures/block/stone.png"), new Rect(0, 0, 12, 12), 32, 16);
        c.popOpacity();
        check(shader == RenderSystem.getShader() && bound == RenderSystem.getShaderTexture(0),
                "Shader or texture leak");
        check(blend == org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_BLEND), "Blend state leak");
        c.popClip();
        check(g.containsPointInScissor(10, 10), "Parent scissor lost");
        c.popClip();
        check(g.containsPointInScissor(25, 25), "Leaked scissor");
        check(Arrays.equals(color, RenderSystem.getShaderColor()), "Shader color leak");
        if (scale == 3) checkExtensions(g, mc);
    }
    private static void checkExtensions(net.minecraft.client.gui.GuiGraphics g, Minecraft mc) throws Exception {
        // MyGo disabled_cascade_test.go: local and explicit opacity multiply at paint time.
        var palette = Ui.newSignal(top.wxwind.minego.style.Theme.light().disabledOpacity(.64f));
        float[] alpha = new float[2];
        try (var t = new top.wxwind.minego.testing.UiTester(() -> Ui.themed(palette::get).children(() -> {
            Ui.box().style(S.size(20, 20), S.opacity(.5f)).disabled(true).draw((c, r) -> alpha[0] = c.opacity());
            Ui.themed(top.wxwind.minego.style.Theme.light().disabledOpacity(.2f)).children(() ->
                    Ui.box().style(S.size(20, 20)).disabled(true).draw((c, r) -> alpha[1] = c.opacity()));
        }), 100, 100)) {
            t.view().render(g, 0, 0, 0);
            check(alpha[0] == .32f && alpha[1] == .2f, "Disabled opacity");
            palette.set(palette.peek().disableAutoDimming(true));
            t.view().render(g, 0, 0, 0);
            check(alpha[0] == .5f && alpha[1] == .2f, "DisableAutoDimming scope");
        }
        var help = top.wxwind.minego.render.Svg.parse("""
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <circle cx="12" cy="12" r="10"/>
                  <path d="M9 9a3 3 0 1 1 4 3q-1 0-1 2M12 16v2"/>
                </svg>
                """);
        try (var t = new top.wxwind.minego.testing.UiTester(() -> {
            var immediate = Ui.theme().tooltipDelay(java.time.Duration.ofMillis(-1));
            Ui.icon(help).themeScope(() -> immediate).style(S.size(24, 24))
                    .tooltip(net.minecraft.network.chat.Component.literal("Help"));
        }, 160, 60)) {
            t.view().render(g, 12, 12, 0);
            g.flush();
            check(t.view().tooltip() != null && "Help".equals(t.view().tooltip().getString()),
                    "SVG help tooltip on first hover frame");
        }
        // MyGo TestImageFitsAndGray checks the rendered image as well as the layout.
        var texture = new net.minecraft.client.renderer.texture.DynamicTexture(1, 1, false);
        var source = mc.getTextureManager().register("minego_test_color", texture);
        try (var t = new top.wxwind.minego.testing.UiTester(() ->
                Ui.image(() -> source, 1, 1).grayscale(true).style(S.size(24, 24)), 100, 100)) {
            int previous = 0;
            for (int pixel : new int[]{0xff0000ff, 0xff00ff00}) {
                texture.getPixels().setPixelRGBA(0, 0, pixel);
                texture.upload();
                t.view().render(g, 0, 0, 0);
                g.flush();
                try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                    int center = (int)(12 * mc.getWindow().getGuiScale());
                    int color = image.getPixelRGBA(center, center);
                    int gray = color & 255;
                    check(gray > previous && gray < 255 && (color & 0xffffff) == gray * 0x010101, "Grayscale image");
                    previous = gray;
                }
            }
        } finally {
            mc.getTextureManager().release(source);
        }
        boolean[] chosen = {false};
        try (var t = new top.wxwind.minego.testing.UiTester(() -> {
            Ui.column().style(S.size(200, 128), S.padding(12), S.gap(8), S.background(0xff27241e))
                    .children(() -> {
                        Ui.text("Forest journal").highlightText("Forest").selectable().key("title");
                        Ui.button("Actions").popoverMenuButton(menu -> {
                            menu.item("Unavailable", () -> {}).disabled(true);
                            menu.item("Open", () -> chosen[0] = true);
                        });
                    });
        }, 200, 128)) {
            t.drag(48, 15, 98, 15);
            check(!t.findKey("title").orElseThrow().selectedTexts().isEmpty(), "Label selection");
            t.view().render(g, 98, 15, 0);
            g.flush();
            t.click("Actions");
            check(!t.focused("Open"), "Pointer opening should not highlight an item");
            t.hover("Open");
            check(t.focused("Open"), "Menu item focus on hover");
            t.view().render(g, 150, 90, 0);
            g.flush();
            try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                image.writeToFile(mc.gameDirectory.toPath().resolve("extensions.png"));
            }
            t.click("Open");
            check(chosen[0] && t.focused("Actions"), "Menu action and focus return");
        }
        var notes = Ui.newSignal("");
        var color = Ui.newSignal(0xff56b09a);
        try (var t = new top.wxwind.minego.testing.UiTester(() ->
                Ui.themed(top.wxwind.minego.style.Theme.dark())
                        .style(S.size(420,312),S.padding(14),S.gap(10)).children(() -> {
                            Ui.row().style(S.gap(8)).children(() -> {
                                Ui.avatar("Field",20);
                                Ui.tabs(Ui.newSignal(1),"Journal","Notes","Photos");
                            });
                            Ui.divider();
                            Ui.row().style(S.gap(18)).children(() -> {
                                Ui.column().style(S.gap(8)).children(() -> {
                                    Ui.field("Observation",() -> Ui.textArea(notes));
                                    Ui.switchButton(Ui.newSignal(true),"Show location");
                                    Ui.progressBar(() -> 0.65);
                                });
                                Ui.column().style(S.gap(8)).children(() -> {
                                    Ui.colorPicker(color);
                                    Ui.colorWell(color);
                                    Ui.rating(Ui.newSignal(3),5);
                                });
                            });
                        }),420,312)) {
            t.focus("Observation");
            t.type("Forest edge");
            t.key(257,0,0);
            t.type("Oak");
            check(notes.peek().equals("Forest edge\nOak"), "Native multiline input");
            t.view().render(g, 0, 0, 0);
            g.flush();
            try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                image.writeToFile(mc.gameDirectory.toPath().resolve("components.png"));
            }
        }
    }
}
