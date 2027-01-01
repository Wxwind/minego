package top.wxwind.minego.widget;

import net.minecraft.resources.ResourceLocation;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.node.Node;
import top.wxwind.minego.reactive.Binding;
import top.wxwind.minego.render.PaintContext;
import top.wxwind.minego.render.Svg;
import top.wxwind.minego.motion.AnimatedFloat;
import top.wxwind.minego.motion.Animations;
import top.wxwind.minego.motion.ContentTransition;
import java.util.function.Supplier;

public final class Image extends Node {
    public enum Fit { CONTAIN, COVER, FILL_BOX, SCALE_DOWN, NATURAL_SIZE }
    private Fit fit = Fit.CONTAIN;
    private float x = .5f, y = .5f;
    private boolean gray,flipX,flipY;
    private int tint=0xffffffff;
    private record Picture(ResourceLocation texture,Svg vector,int width,int height) {
        static Picture of(Svg value) {
            if (value==null) return new Picture(null,null,0,0);
            Size size=value.size();
            return new Picture(null,value,Math.round(size.width()),Math.round(size.height()));
        }
    }
    private Picture current=new Picture(null,null,0,0),previous;
    private AnimatedFloat fade;
    private ContentTransition transition;
    public Image contentTransition(ContentTransition value) {
        if (fade==null && value!=null) inViewScope(() -> fade=owner().own(new AnimatedFloat(1,Animations.SMOOTH)));
        transition=value;
        if (value==null) previous=null;
        return this;
    }
    private void change(Picture next) {
        if (next.equals(current)) return;
        if (transition!=null && (current.texture!=null || current.vector!=null)) {
            previous=current;
            fade.jump(0);
            fade.animate(1,transition.animation());
        }
        if (current.width!=next.width || current.height!=next.height) relayout();
        current=next;
        repaint();
    }
    public Image flipX(boolean value) { flipX=value; repaint(); return this; }
    public Image flipY(boolean value) { flipY=value; repaint(); return this; }
    public Image tint(int argb) { tint=argb; repaint(); return this; }
    public Image tint(Supplier<Integer> color) { new Binding<>(owner(),color,this::tint); return this; }
    public Image(Svg svg) { current=Picture.of(java.util.Objects.requireNonNull(svg)); }
    public Image(Supplier<Svg> source) {
        new Binding<>(owner(),source,value -> change(Picture.of(value)));
    }
    public Image fit(Fit mode) { fit = java.util.Objects.requireNonNull(mode); repaint(); return this; }
    public Image objectPosition(float x,float y) {
        if (!Float.isFinite(x) || !Float.isFinite(y)) throw new IllegalArgumentException("Non-finite position");
        this.x=x; this.y=y; repaint(); return this;
    }
    public Image grayscale(boolean value) { gray=value; repaint(); return this; }
    public Image grayscale(Supplier<Boolean> value) { new Binding<>(owner(),value,this::grayscale); return this; }
    public Image(Supplier<ResourceLocation> source,int w,int h) {
        new Binding<>(owner(),source,value -> change(new Picture(value,null,w,h)));
    }
    @Override protected Size measureContent(Constraints c) {
        return new Size(c.width(current.width),c.height(current.height));
    }
    @Override protected void paintSelf(PaintContext c) {
        super.paintSelf(c);
        float fraction=previous==null?1:fade.peek();
        if (fraction>=1) previous=null;
        if (previous!=null) draw(c,previous,1-fraction);
        draw(c,current,fraction);
    }
    private void draw(PaintContext c,Picture picture,float opacity) {
        if (opacity<=0 || picture.texture==null && picture.vector==null || picture.width<=0 || picture.height<=0) return;
        Rect target=fitted(bounds(),picture);
        c.pushOpacity(opacity);
        c.pushClip(bounds());
        c.pose().pushPose();
        try {
            if (flipX || flipY) {
                c.pose().translate(flipX?target.x()+target.right():0,flipY?target.y()+target.bottom():0,0);
                c.pose().scale(flipX?-1:1,flipY?-1:1,1);
            }
            if (picture.vector!=null) picture.vector.forTheme(theme().isDark()).paintImage(c,target,tint,gray);
            else c.tintedImage(gray ? top.wxwind.minego.render.GrayTextures.resolve(c,picture.texture) : picture.texture,
                    target,picture.width,picture.height,tint);
        } finally { c.pose().popPose(); c.popClip(); c.popOpacity(); }
    }
    public Rect fitted(Rect box) { return fitted(box,current); }
    private Rect fitted(Rect box,Picture picture) {
        int textureWidth=picture.width,textureHeight=picture.height;
        if (fit==Fit.FILL_BOX || textureWidth<=0 || textureHeight<=0) return box;
        float sx=box.width()/textureWidth, sy=box.height()/textureHeight;
        float scale = switch(fit) {
            case COVER -> Math.max(sx,sy);
            case CONTAIN -> Math.min(sx,sy);
            case SCALE_DOWN -> Math.min(1,Math.min(sx,sy));
            default -> 1;
        };
        float width=textureWidth*scale, height=textureHeight*scale;
        return new Rect(box.x()+(box.width()-width)*x,box.y()+(box.height()-height)*y,width,height);
    }
}
