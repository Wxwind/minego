package top.wxwind.minego.widget;

import net.minecraft.resources.ResourceLocation;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.node.Node;
import top.wxwind.minego.reactive.Binding;
import top.wxwind.minego.render.PaintContext;
import java.util.function.Supplier;

public final class Image extends Node {
    private ResourceLocation texture;
    private final int textureWidth, textureHeight;
    public Image(Supplier<ResourceLocation> source, int w, int h) {
        textureWidth = w;
        textureHeight = h;
        new Binding<>(owner(), source, v -> {
            texture = v;
            mark(1);
        });
    }
    @Override
    protected Size measureContent(Constraints c) {
        return new Size(c.width(textureWidth), c.height(textureHeight));
    }
    @Override
    protected void paintSelf(PaintContext c) {
        super.paintSelf(c);
        if (texture != null)
            c.image(texture, bounds(), textureWidth, textureHeight);
    }
}
