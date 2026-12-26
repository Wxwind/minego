package top.wxwind.minego.render;

import com.github.weisj.jsvg.SVGDocument;
import com.github.weisj.jsvg.parser.LoaderContext;
import com.github.weisj.jsvg.parser.SVGLoader;
import com.github.weisj.jsvg.parser.resources.ResourcePolicy;
import com.github.weisj.jsvg.view.ViewBox;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import net.minecraft.resources.ResourceLocation;

/** A parsed vector graphic, or a lazy resource-pack reference. Reuse parsed SVGs across views. */
public final class Svg {
    private final SVGDocument document;
    private final ResourceLocation resource;

    private Svg(SVGDocument document, ResourceLocation resource) {
        this.document = document;
        this.resource = resource;
    }

    public static Svg parse(String xml) { return parse(xml.getBytes(StandardCharsets.UTF_8)); }
    public static Svg parse(byte[] bytes) {
        try (var in = new ByteArrayInputStream(Objects.requireNonNull(bytes))) {
            var doc = new SVGLoader().load(in, null, LoaderContext.builder()
                    .externalResourcePolicy(ResourcePolicy.DENY_ALL).build());
            if (doc == null) throw new IllegalArgumentException("Invalid SVG");
            return new Svg(doc, null);
        } catch (java.io.IOException failure) {
            throw new IllegalArgumentException("Unable to read SVG", failure);
        }
    }

    /** Resolve through Minecraft's resource manager when first drawn; honors resource-pack reloads. */
    public static Svg load(ResourceLocation id) { return new Svg(null, Objects.requireNonNull(id)); }

    Object cacheKey() { return resource == null ? this : resource; }

    /** Rasterize in the SVG's own colors, respecting its viewBox. No GL context is required for parsed data. */
    public BufferedImage rasterize(int width, int height) {
        if (width <= 0 || height <= 0) throw new IllegalArgumentException("Invalid SVG resolution");
        if (resource != null) return SvgTextures.resolve(resource).rasterize(width, height);
        var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        var graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            document.render(null, graphics, new ViewBox(width, height));
        } finally { graphics.dispose(); }
        return image;
    }

    /** Draw as an alpha mask tinted by the icon's inherited text color. */
    public void paintIcon(PaintContext context, top.wxwind.minego.layout.Rect square, int tint) {
        SvgTextures.paint(this, context, square, tint);
    }
}
