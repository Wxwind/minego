package top.wxwind.minego.motion;

import top.wxwind.minego.reactive.Readable;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.runtime.Disposable;

/** A single animation clock interpolates premultiplied ARGB endpoints. */
public final class AnimatedColor implements Readable<Integer>, Disposable {
    private final AnimatedFloat progress;
    private final Animation animation;
    private final Signal<Integer> revision=new Signal<>(0);
    private int from,to;
    private boolean oklab;
    public AnimatedColor(int value,Animation animation) {
        from=to=value;
        this.animation=animation;
        progress=new AnimatedFloat(1,animation);
    }
    public Integer get() { revision.get(); return at(progress.get()); }
    public Integer peek() { return at(progress.peek()); }
    public int target() { return to; }
    public boolean settled() { return progress.settled().get(); }
    public void set(int color) { animate(color,animation); }
    public void animate(int color,Animation motion) { animate(color,motion,false); }
    public void animate(int color,Animation motion,boolean oklab) {
        if (color==to || progress.closed()) return;
        from=peek();
        to=color;
        this.oklab=oklab;
        progress.settle(0);
        progress.animate(1,new Animation(motion.durationNanos(),motion.delayNanos(),motion.easing(),motion.spring(),true));
        revision.update(i -> i+1);
    }
    public void jump(int color) {
        if (progress.closed()) return;
        from=to=color;
        progress.settle(1);
        revision.update(i -> i+1);
    }
    public void stop() { jump(peek()); }
    public void close() { progress.close(); }
    private int at(float p) {
        if (p>=1 || from==to) return to;
        if (p<=0) return from;
        double a=(from>>>24)*(1d-p),b=(to>>>24)*(double)p;
        if (a+b==0) return 0;
        double[] first=channels(from),second=channels(to);
        for (int i=0;i<3;i++) first[i]=(first[i]*a+second[i]*b)/(a+b);
        if (oklab) {
            double l=cube(first[0]+.3963377774*first[1]+.2158037573*first[2]);
            double m=cube(first[0]-.1055613458*first[1]-.0638541728*first[2]);
            double s=cube(first[0]-.0894841775*first[1]-1.291485548*first[2]);
            first[0]=srgb(4.0767416621*l-3.3077115913*m+.2309699292*s);
            first[1]=srgb(-1.2684380046*l+2.6097574011*m-.3413193965*s);
            first[2]=srgb(-.0041960863*l-.7034186147*m+1.707614701*s);
        }
        int result=(int)Math.round(a+b);
        for (double channel:first) result=result<<8 | Math.clamp(Math.round(channel*255),0,255);
        return result;
    }
    private double[] channels(int color) {
        double r=((color>>>16)&255)/255d,g=((color>>>8)&255)/255d,b=(color&255)/255d;
        if (!oklab) return new double[]{r,g,b};
        r=linear(r); g=linear(g); b=linear(b);
        double l=Math.cbrt(.4122214708*r+.5363325363*g+.0514459929*b);
        double m=Math.cbrt(.2119034982*r+.6806995451*g+.1073969566*b);
        double s=Math.cbrt(.0883024619*r+.2817188376*g+.6299787005*b);
        return new double[]{.2104542553*l+.793617785*m-.0040720468*s,
                1.9779984951*l-2.428592205*m+.4505937099*s,.0259040371*l+.7827717662*m-.808675766*s};
    }
    private static double cube(double x) { return x*x*x; }
    private static double linear(double c) { return c<=.04045?c/12.92:Math.pow((c+.055)/1.055,2.4); }
    private static double srgb(double c) { return c<=.0031308?12.92*c:1.055*Math.pow(c,1/2.4)-.055; }
}
