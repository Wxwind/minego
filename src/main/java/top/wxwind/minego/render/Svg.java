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
    private final SVGDocument night;
    private final Boolean override;
    private static final java.util.regex.Pattern STYLE=java.util.regex.Pattern.compile(
            "(?is)(<style\\b[^>]*>)(.*?)(</style\\s*>)");
    private static final java.util.regex.Pattern SCHEME=java.util.regex.Pattern.compile(
            "(?i)@media\\s*\\(\\s*prefers-color-scheme\\s*:\\s*(dark|light)\\s*\\)\\s*\\{");
    private static final java.util.regex.Pattern ROOT=java.util.regex.Pattern.compile(":root\\s*\\{([^{}]*)}");
    private static final java.util.regex.Pattern VARIABLE=java.util.regex.Pattern.compile(
            "(--[\\w-]+)\\s*:\\s*([^;{}]+)");
    private static final java.util.regex.Pattern USE=java.util.regex.Pattern.compile(
            "var\\(\\s*(--[\\w-]+)\\s*(?:,\\s*([^()]+))?\\)");
    private final ResourceLocation resource;

    private Svg(SVGDocument day,SVGDocument night,ResourceLocation resource,Boolean override) {
        this.document=day;
        this.night=night;
        this.resource=resource;
        this.override=override;
    }
    public Svg withDark(boolean dark) {
        if (resource==null && document==night || Objects.equals(override,dark)) return this;
        return new Svg(document,night,resource,dark);
    }
    public Svg forTheme(boolean dark) {
        Svg source=resource==null?this:SvgTextures.resolve(resource);
        return source.withDark(override==null?dark:override);
    }
    private SVGDocument selected() { return Boolean.TRUE.equals(override)?night:document; }

    // JSVG 2 parses ordinary rules. Resolve embedded scheme blocks and root variables first.
    private static String schemeCss(String css,boolean dark) {
        StringBuilder active=new StringBuilder();
        var block=SCHEME.matcher(css);
        int pos=0;
        while (block.find(pos)) {
            int level=1,end=block.end();
            while (end<css.length() && level>0) {
                char c=css.charAt(end++);
                if (c=='{') level++;
                else if (c=='}') level--;
            }
            if (level!=0) break;
            active.append(css,pos,block.start());
            if ("dark".equalsIgnoreCase(block.group(1))==dark) active.append(css,block.end(),end-1);
            pos=end;
        }
        active.append(css,pos,css.length());
        var values=new java.util.HashMap<String,String>();
        String rules=ROOT.matcher(active).replaceAll(root -> {
            var vars=VARIABLE.matcher(root.group(1));
            while (vars.find()) values.put(vars.group(1),vars.group(2).strip());
            return java.util.regex.Matcher.quoteReplacement(root.group().replaceAll("--[\\w-]+\\s*:[^;{}]+;?","")
                    .replaceAll(":root\\s*\\{\\s*}",""));
        });
        return USE.matcher(rules).replaceAll(v -> java.util.regex.Matcher.quoteReplacement(
                values.getOrDefault(v.group(1),v.group(2)==null?v.group():v.group(2))));
    }
    private static String scheme(String xml,boolean dark) {
        return STYLE.matcher(xml).replaceAll(m -> java.util.regex.Matcher.quoteReplacement(
                m.group(1)+schemeCss(m.group(2),dark)+m.group(3)));
    }
    public static Svg parse(String xml) { return parse(xml.getBytes(StandardCharsets.UTF_8)); }
    public static Svg parse(byte[] bytes) {
        String xml=new String(bytes,StandardCharsets.UTF_8);
        if (SCHEME.matcher(xml).find() || xml.contains("var(--")) {
            String light=scheme(xml,false),dark=scheme(xml,true);
            SVGDocument day=loadDocument(light.getBytes(StandardCharsets.UTF_8));
            return new Svg(day,dark.equals(light)?day:loadDocument(dark.getBytes(StandardCharsets.UTF_8)),null,null);
        }
        SVGDocument doc=loadDocument(bytes);
        return new Svg(doc,doc,null,null);
    }
    private static SVGDocument loadDocument(byte[] bytes) {
        try (var in = new ByteArrayInputStream(Objects.requireNonNull(bytes))) {
            var doc = new SVGLoader().load(in, null, LoaderContext.builder()
                    .externalResourcePolicy(ResourcePolicy.DENY_ALL).build());
            if (doc == null) throw new IllegalArgumentException("Invalid SVG");
            return doc;
        } catch (java.io.IOException failure) {
            throw new IllegalArgumentException("Unable to read SVG", failure);
        }
    }

    /** Resolve through Minecraft's resource manager when first drawn; honors resource-pack reloads. */
    public static Svg load(ResourceLocation id) { return new Svg(null,null,Objects.requireNonNull(id),null); }

    public top.wxwind.minego.layout.Size size() {
        if (resource!=null) return SvgTextures.resolve(resource).size();
        var size=document.size();
        return new top.wxwind.minego.layout.Size(size.width,size.height);
    }
    public BufferedImage image(int width,int height) { return rasterize(width,height); }
    public void paintImage(PaintContext context,top.wxwind.minego.layout.Rect area,int tint,boolean gray) {
        SvgTextures.paint(this,context,area,tint,false,gray);
    }
    Object cacheKey() { return resource==null?selected():forTheme(false).selected(); }

    /** Rasterize in the SVG's own colors, respecting its viewBox. No GL context is required for parsed data. */
    public BufferedImage rasterize(int width, int height) {
        if (width <= 0 || height <= 0) throw new IllegalArgumentException("Invalid SVG resolution");
        if (resource != null) return forTheme(false).rasterize(width, height);
        var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        var graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            selected().render(null, graphics, new ViewBox(width, height));
        } finally { graphics.dispose(); }
        return image;
    }

    /** Draw as an alpha mask tinted by the icon's inherited text color. */
    public void paintIcon(PaintContext context, top.wxwind.minego.layout.Rect square, int tint) {
        SvgTextures.paint(this, context, square, tint,true,false);
    }
}
