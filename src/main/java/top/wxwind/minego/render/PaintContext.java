package top.wxwind.minego.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import top.wxwind.minego.layout.Rect;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import java.util.ArrayDeque;
import java.util.Deque;

public final class PaintContext {
    private final GuiGraphics graphics;
    private final Font font;
    private final Deque<Rect> clips = new ArrayDeque<>();
    private final Deque<Float> opacities = new ArrayDeque<>();
    public PaintContext(GuiGraphics graphics, Font font) {
        this.graphics = graphics;
        this.font = font;
    }
    public GuiGraphics graphics() {
        return graphics;
    }
    public Font font() {
        return font;
    }
    public PoseStack pose() {
        return graphics.pose();
    }
    public void pushOpacity(float value) {
        opacities.push(opacity() * Math.max(0, Math.min(1, value)));
    }
    public void popOpacity() {
        if (!opacities.isEmpty())
            opacities.pop();
    }
    public float opacity() {
        return opacities.isEmpty() ? 1 : opacities.peek();
    }
    private int faded(int color) {
        int a = (color >>> 24) & 255;
        return (Math.round(a * opacity()) << 24) | (color & 0xFFFFFF);
    }
    public void fill(Rect r, int color, float radius) {
        ShapeRenderer.rounded(graphics, Math.round(r.x()), Math.round(r.y()), Math.round(r.width()),
                Math.round(r.height()), Math.round(radius), faded(color));
    }
    public void border(Rect r, int background, int border, float width, float radius) {
        if (width > 0)
            ShapeRenderer.bordered(graphics, Math.round(r.x()), Math.round(r.y()), Math.round(r.width()),
                    Math.round(r.height()), Math.round(radius), Math.max(1, Math.round(width)), faded(border),
                    faded(background));
        else
            fill(r, background, radius);
    }
    public void text(Component text, float x, float y, int color) {
        int argb = faded(color);
        if ((argb >>> 24) >= 4)
            graphics.drawString(font, text, Math.round(x), Math.round(y), argb, false);
    }
    public void image(ResourceLocation texture, Rect r, int textureWidth, int textureHeight) {
        tintedImage(texture, r, textureWidth, textureHeight, 0xffffffff);
    }
    public void tintedImage(ResourceLocation texture, Rect r, int textureWidth, int textureHeight, int tint) {
        if (opacity() <= 0 || r.width() <= 0 || r.height() <= 0)
            return;
        var shader = RenderSystem.getShader();
        int bound = RenderSystem.getShaderTexture(0);
        float[] saved = RenderSystem.getShaderColor();
        float red = saved[0], green = saved[1], blue = saved[2], alpha = saved[3];
        // Vanilla blit doesn't enable blending. Only query GL for translucent draws.
        BlendState blend = opacity() < 1 || tint != 0xffffffff ? BlendState.capture() : null;
        try {
            if (blend != null) {
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                RenderSystem.setShaderColor(red * ((tint >> 16) & 255) / 255f, green * ((tint >> 8) & 255) / 255f,
                        blue * (tint & 255) / 255f, alpha * opacity() * (tint >>> 24) / 255f);
            }
            graphics.blit(texture, Math.round(r.x()), Math.round(r.y()), Math.round(r.width()),
                    Math.round(r.height()), 0f, 0f, textureWidth, textureHeight, textureWidth, textureHeight);
        } finally {
            RenderSystem.setShader(() -> shader);
            RenderSystem.setShaderTexture(0, bound);
            if (blend != null) {
                RenderSystem.setShaderColor(red, green, blue, alpha);
                blend.restore();
            }
        }
    }
    private record BlendState(boolean enabled, int src, int dst, int srcAlpha, int dstAlpha) {
        static BlendState capture() {
            return new BlendState(GL11.glIsEnabled(GL11.GL_BLEND), GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB),
                    GL11.glGetInteger(GL14.GL_BLEND_DST_RGB), GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA),
                    GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA));
        }
        void restore() {
            RenderSystem.blendFuncSeparate(src, dst, srcAlpha, dstAlpha);
            if (!enabled)
                RenderSystem.disableBlend();
        }
    }
    public void pushClip(Rect r) {
        Rect clip = clips.isEmpty() ? r : intersection(clips.peek(), r);
        clips.push(clip);
        graphics.enableScissor(
                Math.round(clip.x()), Math.round(clip.y()), Math.round(clip.right()), Math.round(clip.bottom()));
    }
    public void popClip() {
        if (clips.isEmpty())
            return;
        clips.pop();
        graphics.disableScissor();
    }
    private static Rect intersection(Rect a, Rect b) {
        float x = Math.max(a.x(), b.x()), y = Math.max(a.y(), b.y());
        return new Rect(x, y, Math.max(0, Math.min(a.right(), b.right()) - x),
                Math.max(0, Math.min(a.bottom(), b.bottom()) - y));
    }
}
