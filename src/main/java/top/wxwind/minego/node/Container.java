package top.wxwind.minego.node;

import top.wxwind.minego.layout.*;
import top.wxwind.minego.style.*;
import top.wxwind.minego.motion.Animation;
import top.wxwind.minego.motion.AnimatedFloat;
import top.wxwind.minego.reactive.Binding;
import top.wxwind.minego.widget.ScrollState;

import java.util.ArrayList;
import java.util.List;

public class Container extends Node {
    private final Flow flow;
    private float offsetX,offsetY,maxX,maxY;
    private float linkedWidth,linkedOffset;
    /** Move only the content, keeping the header's clipping viewport stationary. */
    public void syncHorizontalContent(float width,float offset) {
        if (linkedWidth==width && linkedOffset==offset) return;
        linkedWidth=width;
        linkedOffset=offset;
        relayout();
    }
    protected ScrollState tracked;
    private boolean observingScroll;
    private ScrollState.Target pending;
    private Animation pendingMotion;
    private AnimatedFloat horizontalMotion,verticalMotion;
    private Rect scrollViewport=Rect.ZERO;
    public Rect viewport() { return scrollViewport; }
    public float maxOffsetX() { return maxX; }
    public float maxOffset() { return maxY; }
    public float offsetX() { return offsetX; }
    public float offset() { return offsetY; }
    public float targetX() { return scrolling()?horizontalMotion.target():offsetX; }
    public float target() { return scrolling()?verticalMotion.target():offsetY; }
    public boolean scrolling() {
        return horizontalMotion!=null && (!horizontalMotion.settled().peek() || !verticalMotion.settled().peek());
    }
    public boolean inTransit() { return pending!=null || scrolling(); }
    public Container trackScroll(ScrollState next) {
        if (tracked==next) return this;
        if (next!=null) next.bind(this);
        if (tracked!=null) tracked.unbind(this);
        tracked=next;
        if (!observingScroll) {
            observingScroll=true;
            watchLayout(() -> { if (tracked!=null) tracked.publish(this); });
            owner().cleanup(() -> { if (tracked!=null) tracked.unbind(this); });
        }
        if (next!=null) next.restore(this);
        return this;
    }
    public void scrollTo(float y) { scrollTo(y,null); }
    public void scrollTo(float y,Animation motion) { scrollTo(pending==null?targetX():pending.x(),y,motion); }
    public void scrollTo(float x,float y) { scrollTo(x,y,null); }
    public void scrollTo(float x,float y,Animation motion) {
        if (!valid() || !Float.isFinite(x) || !Float.isFinite(y)) return;
        if (tracked!=null) tracked.request(x,y,motion);
        if ((dirty()&Dirty.MEASURE)!=0 || scrollViewport==Rect.ZERO) {
            pending=new ScrollState.Target(x,y);
            pendingMotion=motion;
            mark(Dirty.LAYOUT);
        } else goTo(x,y,motion);
    }
    private void goTo(float x,float y,Animation motion) {
        float nx=Math.clamp(x,0,maxX),ny=Math.clamp(y,0,maxY);
        pending=null;
        pendingMotion=null;
        if (motion==null) {
            if (horizontalMotion!=null) {
                horizontalMotion.stop();
                verticalMotion.stop();
            }
            updateOffsets(nx,ny);
            return;
        }
        if (horizontalMotion==null) inViewScope(() -> {
            horizontalMotion=owner().own(new AnimatedFloat(offsetX,motion));
            verticalMotion=owner().own(new AnimatedFloat(offsetY,motion));
            new Binding<>(owner(),() -> new Point(horizontalMotion.get(),verticalMotion.get()),
                    p -> updateOffsets(Math.clamp(p.x(),0,maxX),Math.clamp(p.y(),0,maxY)));
        });
        if (!scrolling()) {
            horizontalMotion.jump(offsetX);
            verticalMotion.jump(offsetY);
        }
        horizontalMotion.animate(nx,motion);
        verticalMotion.animate(ny,motion);
    }
    private void updateOffsets(float x,float y) {
        if (x==offsetX && y==offsetY) return;
        offsetX=x;
        offsetY=y;
        mark(Dirty.LAYOUT | Dirty.PAINT | Dirty.INPUT);
    }
    private boolean moveOverflow(float dx,float dy) {
        float nx=Math.clamp(offsetX+dx,0,maxX),ny=Math.clamp(offsetY+dy,0,maxY);
        if (nx==offsetX && ny==offsetY) return false;
        goTo(nx,ny,null);
        return true;
    }
    @Override public boolean acceptsScroll() { return maxX>0 || maxY>0; }
    @Override public boolean scroll(double x,double y,double sx,double sy) {
        if (sx==0 && maxX>0 && (maxY==0 || (inputModifiers()&1)!=0)) {
            sx=-sy;
            sy=0;
        }
        return moveOverflow((float)sx*(rtl()?-18:18),-(float)sy*18);
    }
    @Override public boolean keyPressed(int key,int scan,int modifiers) {
        if (!acceptsScroll()) return false;
        float page=Math.max(viewport().height()-18,viewport().height()/2);
        if (key==32 && modifiers==1) return moveOverflow(0,-page);
        if (modifiers!=0) return false;
        return switch (key) {
            case 262 -> moveOverflow(rtl()?-18:18,0);
            case 263 -> moveOverflow(rtl()?18:-18,0);
            case 265 -> moveOverflow(0,-18);
            case 264 -> moveOverflow(0,18);
            case 266 -> moveOverflow(0,-page);
            case 267,32 -> moveOverflow(0,page);
            case 268 -> moveOverflow(0,-maxY);
            case 269 -> moveOverflow(0,maxY);
            default -> false;
        };
    }
    public Rect revealRect(Rect r,Align align,Animation motion) {
        Rect viewport=viewport();
        float offsetX=offsetX(),offset=offset(),maxX=maxOffsetX(),maxOffset=maxOffset();
        float dx=align==Align.CENTER ? r.x()-viewport.x()+(r.width()-viewport.width())/2 :
                align!=null ? (align==Align.START != rtl() ? r.x()-viewport.x() : r.right()-viewport.right()) :
                r.x()<viewport.x()?r.x()-viewport.x():Math.max(0,Math.min(r.right()-viewport.right(),r.x()-viewport.x()));
        float dy=0;
        if (align==Align.CENTER) dy=r.y()-viewport.y()+(r.height()-viewport.height())/2;
        else if (align==Align.END) dy=r.bottom()-viewport.bottom();
        else if (align==Align.START || r.y()<viewport.y()) dy=r.y()-viewport.y();
        else if (r.bottom()>viewport.bottom()) dy=Math.min(r.bottom()-viewport.bottom(),r.y()-viewport.y());
        float nextX=Math.clamp(offsetX+(rtl()?-dx:dx),0,maxX);
        float nextY=Math.clamp(offset+dy,0,maxOffset);
        Rect result=new Rect(r.x()+(rtl()?1:-1)*(nextX-offsetX),r.y()-(nextY-offset),r.width(),r.height());
        if (nextX!=offsetX || nextY!=offset) scrollTo(nextX,nextY,motion);
        return result;
    }
    private float dividerWidth;
    private int dividerColor;
    public Container dividers(float width, int color) {
        dividerWidth = width;
        dividerColor = color;
        repaint();
        return this;
    }
    @Override protected void paintSelf(top.wxwind.minego.render.PaintContext context) {
        super.paintSelf(context);
        if (dividerWidth <= 0 || flow != Flow.ROW && flow != Flow.COLUMN) return;
        Rect last = null;
        for (Node child : children()) {
            if (!child.visible()) continue;
            Rect r = child.bounds();
            if (last != null) {
                Rect line = flow == Flow.ROW
                        ? new Rect((last.right() + r.x() - dividerWidth) / 2, bounds().y(), dividerWidth, bounds().height())
                        : new Rect(bounds().x(), (last.bottom() + r.y() - dividerWidth) / 2, bounds().width(), dividerWidth);
                if (line.x() >= bounds().x() && line.y() >= bounds().y()
                        && line.right() <= bounds().right() && line.bottom() <= bounds().bottom())
                    context.fill(line, dividerColor, 0);
            }
            last = r;
        }
    }
    public Flow flow() { return flow; }
    public Container(Flow flow) {
        this.flow = flow;
    }
    @Override
    protected Size measureContent(Constraints c) {
        var items = flowItems();
        if (flow==Flow.BOX) {
            float width=0,height=0;
            for (Node child:items) {
                Size size=child.measureOuter(c);
                width=Math.max(width,size.width());
                height=Math.max(height,size.height());
            }
            return new Size(width,height);
        }
        if (flow!=Flow.GRID && Boolean.TRUE.equals(style().wrap()))
            return wrapped(items,c.maxWidth(),c.maxHeight(),null);
        float gap = gap(flow==Flow.ROW);
        float w = 0, h = 0;
        if (flow == Flow.GRID) return grid(items,c.maxWidth(),c.maxHeight(),null);
        float ascent = 0, descent = 0;
        for (Node child : items) {
            Size s = measureItem(child,c);
            if (flow == Flow.ROW) {
                w += s.width();
                h = Math.max(h, s.height());
                if (style().align() == Align.BASELINE) {
                    float y = child.outerBaseline(s.height());
                    ascent = Math.max(ascent, y);
                    descent = Math.max(descent, s.height() - y);
                    h = Math.max(h, ascent + descent);
                }
            } else {
                h += s.height();
                w = Math.max(w, s.width());
            }
        }
        if (items.size() > 1) {
            if (flow == Flow.ROW)
                w += gap * (items.size() - 1);
            else
                h += gap * (items.size() - 1);
        }
        return new Size(w, h);
    }
    @Override
    protected void arrangeChildren(Rect value) {
        var items = flowItems();
        Insets p = style().padding() == null ? Insets.ZERO : style().padding();
        Rect in = new Rect(value.x() + p.left(), value.y() + p.top(), Math.max(0, value.width() - p.horizontal()),
                Math.max(0, value.height() - p.vertical()));
        if (linkedWidth>in.width()) {
            float extra=linkedWidth-in.width();
            in=new Rect(in.x()-(rtl()?extra-linkedOffset:linkedOffset),in.y(),linkedWidth,in.height());
        }
        var overflow=style().overflow();
        boolean horizontal=overflow==Style.Overflow.SCROLL_X || overflow==Style.Overflow.SCROLL;
        boolean vertical=overflow==Style.Overflow.SCROLL_Y || overflow==Style.Overflow.SCROLL;
        scrollViewport=in;
        maxX=maxY=0;
        if (horizontal || vertical) {
            Size size=measureContent(Constraints.loose(horizontal?Float.POSITIVE_INFINITY:in.width(),
                    vertical?Float.POSITIVE_INFINITY:in.height()));
            if (horizontal && Float.isFinite(size.width())) maxX=Math.max(0,size.width()-in.width());
            if (vertical && Float.isFinite(size.height())) maxY=Math.max(0,size.height()-in.height());
            offsetX=Math.min(maxX,offsetX);
            offsetY=Math.min(maxY,offsetY);
            if (pending!=null) goTo(pending.x(),pending.y(),pendingMotion);
            in=new Rect(in.x()-(rtl()?maxX-offsetX:offsetX),in.y()-offsetY,in.width()+maxX,in.height()+maxY);
        } else if (tracked!=null || pending!=null || offsetX!=0 || offsetY!=0) goTo(0,0,null);
        for (Node child:children()) if (child.visible() && child.style().position()==Style.Position.ABSOLUTE)
            position(child,in);
        if (flow!=Flow.BOX && flow!=Flow.GRID && Boolean.TRUE.equals(style().wrap())) {
            wrapped(items,in.width(),in.height(),in);
            return;
        }
        if (flow == Flow.BOX) {
            for (Node child : items) {
                Size s = child.measureOuter(Constraints.loose(in.width(), in.height()));
                child.arrangeOuter(aligned(child, in, s));
            }
            return;
        }
        float gap = gap(flow==Flow.ROW);
        if (flow == Flow.GRID) { grid(items,in.width(),in.height(),in); return; }
        boolean row = flow == Flow.ROW;
        float available = row ? in.width() : in.height(), cursor = row ? in.x() : in.y();
        float spare = available - Math.max(0, items.size() - 1) * gap;
        List<Size> sizes = new ArrayList<>(items.size());
        float[] mainSizes = new float[items.size()];
        float[] weights = null;
        for (int i = 0; i < items.size(); i++) {
            Node child = items.get(i);
            Size s = measureItem(child,Constraints.loose(in.width(), in.height()));
            sizes.add(s);
            Length main = child.style().basis()!=null?child.style().basis():row ? child.style().width() : child.style().height();
            if (main == null && child.flexibleSpace()) main = Length.FILL;
            if (main != null && (main.unit() == Length.Unit.FILL || main.unit() == Length.Unit.FR)) {
                if (weights == null)
                    weights = new float[items.size()];
                weights[i] = main.unit() == Length.Unit.FR ? Math.max(0, main.value()) : 1;
                mainSizes[i] = weights[i] > 0 ? margin(child, row) : limit(child, row, 0);
            } else {
                mainSizes[i] = row ? s.width() : s.height();
                if (child.style().basis()!=null) {
                    if (main.unit()==Length.Unit.PX) mainSizes[i]=limit(child,row,main.value());
                    if (main.unit()==Length.Unit.PERCENT) mainSizes[i]=limit(child,row,available*main.value());
                }
            }
            spare -= mainSizes[i];
        }
        if (weights != null)
            spare = resolveFlexible(items, row, weights, mainSizes, spare);
        if (spare!=0) spare=distribute(items,row,mainSizes,spare);
        if (spare > 0) {
            Justify justify = style().justify() == null ? Justify.START : style().justify();
            if (justify == Justify.CENTER)
                cursor += spare / 2;
            else if (justify == Justify.END)
                cursor += spare;
            else if (justify == Justify.SPACE_BETWEEN && items.size() > 1)
                gap += spare / (items.size() - 1);
            else if (justify == Justify.SPACE_AROUND && !items.isEmpty()) {
                gap += spare / items.size();
                cursor += spare / items.size() / 2;
            } else if (justify == Justify.SPACE_EVENLY && !items.isEmpty()) {
                gap += spare / (items.size() + 1);
                cursor += spare / (items.size() + 1);
            }
        }
        float baseline = 0;
        if (row && style().align() == Align.BASELINE)
            for (int i = 0; i < items.size(); i++)
                baseline = Math.max(baseline, items.get(i).outerBaseline(sizes.get(i).height()));
        for (int i = 0; i < items.size(); i++) {
            Node child = items.get(i);
            Size s = sizes.get(i);
            float mainSize = mainSizes[i];
            Align align = child.alignSelf() == null ? style().align() : child.alignSelf();
            if (flow == Flow.ROW) {
                float h = align == Align.STRETCH ? limit(child, false, in.height()) : s.height();
                float y = align == Align.BASELINE
                        ? in.y() + baseline - child.outerBaseline(h) : cross(in.y(), in.height(), h, align);
                float x = rtl() ? in.right() - (cursor - in.x()) - mainSize : cursor;
                child.arrangeOuter(new Rect(x, y, mainSize, h));
            } else {
                float w = align == Align.STRETCH ? limit(child, true, in.width()) : s.width();
                float x = cross(in.x(), in.width(), w, align);
                if (rtl()) x = in.right() - w - (x - in.x());
                child.arrangeOuter(new Rect(x, cursor, w, mainSize));
            }
            cursor += mainSize + gap;
        }
    }
    private List<Node> flowItems() {
        var items=new ArrayList<Node>();
        boolean sort=false;
        for (Node child:children()) if (child.visible() && child.style().position()!=Style.Position.ABSOLUTE) {
            items.add(child);
            sort|=child.style().order()!=null;
        }
        if (sort) items.sort(java.util.Comparator.comparingInt(n -> n.style().order()==null?0:n.style().order()));
        return Boolean.TRUE.equals(style().reverse())?items.reversed():items;
    }
    private void position(Node child,Rect in) {
        Style s=child.style();
        Size size=child.measureOuter(Constraints.loose(in.width(),in.height()));
        float w=s.left()!=null && s.right()!=null && s.width()==null?Math.max(0,in.width()-s.left()-s.right()):size.width();
        float h=s.top()!=null && s.bottom()!=null && s.height()==null?Math.max(0,in.height()-s.top()-s.bottom()):size.height();
        float x=s.left()!=null?in.x()+s.left():s.right()!=null?in.right()-s.right()-w:in.x();
        float y=s.top()!=null?in.y()+s.top():s.bottom()!=null?in.bottom()-s.bottom()-h:in.y();
        child.arrangeOuter(new Rect(x,y,w,h));
    }
    private record Line(int start,int end,float main,float cross) {}
    private Size wrapped(List<Node> items,float width,float height,Rect area) {
        boolean row=flow==Flow.ROW;
        float limit=row?width:height,g=gap(row),between=gap(!row),main=0,cross=0,longest=0,total=0;
        List<Line> lines=new ArrayList<>();
        List<Size> sizes=new ArrayList<>();
        int start=0;
        for (int i=0;i<items.size();i++) {
            Size size=items.get(i).measureOuter(Constraints.loose(width,height));
            sizes.add(size);
            float length=row?size.width():size.height();
            if (i>start && main+g+length>limit) {
                lines.add(new Line(start,i,main,cross));
                total+=cross+between;
                longest=Math.max(longest,main);
                start=i; main=cross=0;
            }
            main+=length+(i==start?0:g);
            cross=Math.max(cross,row?size.height():size.width());
        }
        if (!items.isEmpty()) lines.add(new Line(start,items.size(),main,cross));
        total+=cross;
        longest=Math.max(longest,main);
        if (area!=null) {
            float spare=Math.max(0,(row?height:width)-total);
            Justify align=style().alignContent();
            float pos=align==Justify.END?spare:align==Justify.CENTER?spare/2:0;
            if (align==Justify.SPACE_BETWEEN && lines.size()>1) between+=spare/(lines.size()-1);
            for (Line line:lines) {
                float free=Math.max(0,limit-line.main),dist=g;
                float at=style().justify()==Justify.END?free:style().justify()==Justify.CENTER?free/2:0;
                if (style().justify()==Justify.SPACE_BETWEEN && line.end-line.start>1) dist+=free/(line.end-line.start-1);
                for (int i=line.start;i<line.end;i++) {
                    Size size=sizes.get(i);
                    Node child=items.get(i);
                    float lineAt=Boolean.TRUE.equals(style().wrapReverse())?
                            (row?height:width)-pos-line.cross:pos;
                    float x=row?at:lineAt,y=row?lineAt:at;
                    float w=row?size.width():line.cross,h=row?line.cross:size.height();
                    Rect cell=new Rect(rtl()?area.right()-x-w:area.x()+x,area.y()+y,w,h);
                    child.arrangeOuter(aligned(child,cell,size));
                    at+=(row?w:h)+dist;
                }
                pos+=line.cross+between;
            }
        }
        return row?new Size(longest,total):new Size(total,longest);
    }
    private static float margin(Node child, boolean horizontal) {
        Insets m = child.style().margin();
        return m == null ? 0 : horizontal ? m.horizontal() : m.vertical();
    }
    private Size measureItem(Node child, Constraints c) {
        Style s=child.style();
        // Auto-sized row labels keep their widest word unless explicitly allowed to shrink.
        if (flow==Flow.ROW && child instanceof top.wxwind.minego.widget.Text text
                && s.width()==null && s.basis()==null && s.minWidth()==null && s.shrink()==null
                && !Boolean.TRUE.equals(s.singleLine()) && Float.isFinite(c.maxWidth())) {
            float room=c.maxWidth()-margin(child,true)-(s.padding()==null?0:s.padding().horizontal());
            if (text.needsWordWidth(room)) {
                float extra=text.minContentWidth()-room;
                if (extra>0) c=Constraints.loose(c.maxWidth()+extra,c.maxHeight());
            }
        }
        return child.measureOuter(c);
    }
    private static float limit(Node child, boolean horizontal, float outer) {
        Style s = child.style();
        Float min = horizontal ? s.minWidth() : s.minHeight();
        Float max = horizontal ? s.maxWidth() : s.maxHeight();
        float margin = margin(child, horizontal);
        float value = Math.max(0, outer - margin);
        if (min != null)
            value = Math.max(value, min);
        if (max != null)
            value = Math.min(value, max);
        return value + margin;
    }
    // MyGo ui/layout_flex.go resolveFlexible, for the zero-basis FILL/FR subset.
    // Freeze only limits in the direction of the net violation, then redistribute.
    private static float resolveFlexible(
            List<Node> items, boolean row, float[] weights, float[] sizes, float space) {
        while (true) {
            double sum = 0;
            for (float weight : weights) sum += weight;
            if (sum <= 0)
                return space;
            double unit = Math.max(0, space) / sum;
            float violation = 0, used = 0;
            for (int i = 0; i < weights.length; i++) {
                if (weights[i] <= 0)
                    continue;
                Node child = items.get(i);
                float margin = margin(child, row);
                float proposed = margin + (float) (unit * weights[i]);
                sizes[i] = limit(child, row, proposed);
                violation += sizes[i] - proposed;
                used += sizes[i] - margin;
            }
            if (Math.abs(violation) < 0.0001f)
                return space - used;
            for (int i = 0; i < weights.length; i++) {
                if (weights[i] <= 0)
                    continue;
                float margin = margin(items.get(i), row);
                float proposed = margin + (float) (unit * weights[i]);
                if (violation > 0 ? sizes[i] > proposed : sizes[i] < proposed) {
                    weights[i] = 0;
                    space -= sizes[i] - margin;
                }
            }
        }
    }
    private Rect aligned(Node child, Rect in, Size s) {
        Align x=child.justifySelf()!=null?child.justifySelf():style().justifyItems()!=null?style().justifyItems():style().align();
        Align y=child.alignSelf()==null?style().align():child.alignSelf();
        float w=x==Align.STRETCH?limit(child,true,in.width()):s.width();
        float h=y==Align.STRETCH?limit(child,false,in.height()):s.height();
        float left=cross(in.x(),in.width(),w,x);
        return new Rect(rtl()?in.right()-w-(left-in.x()):left,cross(in.y(),in.height(),h,y),w,h);
    }
    private float horizontal(Rect in, float w) {
        float x = cross(in.x(), in.width(), w);
        return rtl() ? in.right() - w - (x - in.x()) : x;
    }
    private float cross(float start, float available, float size) {
        return cross(start, available, size, style().align());
    }
    private float cross(float start, float available, float size, Align align) {
        return switch (align == null ? Align.START : align) {
            case START, STRETCH, BASELINE -> start;
            case CENTER -> start + (available - size) / 2;
            case END -> start + available - size;
        };
    }

    private float gap(boolean horizontal) {
        Float axis=horizontal ? style().gapX() : style().gapY();
        return axis!=null ? axis : style().gap()==null?0:style().gap();
    }
    private static float distribute(List<Node> items,boolean row,float[] sizes,float free) {
        float[] weight=new float[sizes.length];
        float sum=0;
        for (int i=0;i<sizes.length;i++) {
            Style s=items.get(i).style();
            Float factor=free>0?s.grow():s.shrink();
            if (factor==null && free<0 && row && Boolean.TRUE.equals(s.singleLine())) factor=1f;
            if (factor!=null) sum+=weight[i]=factor*(free>0?1:sizes[i]);
        }
        while (sum>0 && Math.abs(free)>.001f) {
            float remaining=free, next=sum;
            for (int i=0;i<sizes.length;i++) if (weight[i]>0) {
                float proposed=sizes[i]+free*weight[i]/sum;
                float actual=limit(items.get(i),row,Math.max(0,proposed));
                remaining-=actual-sizes[i];
                sizes[i]=actual;
                if (actual!=proposed) { next-=weight[i]; weight[i]=0; }
            }
            free=remaining;
            if (next==sum) break;
            sum=next;
        }
        return free;
    }
    private record Slot(int row,int col,int rows,int cols) {}
    private static float span(float[] sizes,int start,int count,float gap) {
        float v=Math.max(0,count-1)*gap;
        for (int i=start;i<start+count;i++) v+=sizes[i];
        return v;
    }
    private static Length implicit(List<Length> tracks,int i,Length fallback) {
        return tracks==null || tracks.isEmpty()?fallback:tracks.get(i%tracks.size());
    }
    private static void distributeTracks(float[] sizes,float[] weights,float room,float total) {
        while (total>0) {
            float unit=room/total;
            boolean clamped=false;
            for (int i=0;i<sizes.length;i++) if (weights[i]>0 && sizes[i]>unit*weights[i]) {
                total-=weights[i]; room-=sizes[i]; weights[i]=0; clamped=true;
            }
            if (!clamped) {
                for (int i=0;i<sizes.length;i++) if (weights[i]>0) sizes[i]=unit*weights[i];
                break;
            }
        }
    }
    private Size grid(List<Node> items,float width,float height,Rect area) {
        List<Length> tracks=style().tracks();
        int cols=tracks!=null?tracks.size():style().columns()==null?1:style().columns();
        float gx=gap(true),gy=gap(false);
        if (style().repeatTrack()!=null) {
            Length track=style().repeatTrack();
            float min=track.unit()==Length.Unit.PX?track.value():track.minimum();
            cols=Float.isFinite(width)?Math.clamp((int)((width+gx)/Math.max(1,min+gx)),1,65536):1;
            if (Boolean.TRUE.equals(style().autoFit())) cols=Math.min(cols,Math.max(1,items.stream()
                    .mapToInt(n -> n.style().columnSpan()==null?1:n.style().columnSpan()).sum()));
            tracks=java.util.Collections.nCopies(cols,track);
        }
        int explicit=cols;
        int rows=style().rows()==null?0:style().rows().size();
        boolean down=style().autoFlow()==Style.GridFlow.COLUMN || style().autoFlow()==Style.GridFlow.COLUMN_DENSE;
        boolean dense=style().autoFlow()==Style.GridFlow.ROW_DENSE || style().autoFlow()==Style.GridFlow.COLUMN_DENSE;
        int rowLimit=Math.max(1,rows);
        for (Node item:items) {
            Style st=item.style();
            int w=st.columnSpan()==null?1:st.columnSpan(),h=st.rowSpan()==null?1:st.rowSpan();
            cols=Math.max(cols,w+(st.columnStart()==null?0:Math.max(0,st.columnStart()-1)));
            rowLimit=Math.max(rowLimit,h+(st.rowStart()==null?0:Math.max(0,st.rowStart()-1)));
        }
        List<Slot> slots=new ArrayList<>(java.util.Collections.nCopies(items.size(),null));
        java.util.Map<Integer,java.util.BitSet> occupied=new java.util.HashMap<>();
        int row=0,col=0;
        for (int pass=0;pass<2;pass++) for (int n=0;n<items.size();n++) {
            Style st=items.get(n).style();
            int cw=st.columnSpan()==null?1:st.columnSpan(),rh=st.rowSpan()==null?1:st.rowSpan();
            boolean fixedX=st.columnStart()!=null && st.columnStart()>0;
            boolean fixedY=st.rowStart()!=null && st.rowStart()>0;
            if ((fixedX && fixedY)!=(pass==0)) continue;
            if (dense || fixedX || fixedY) row=col=0;
            if (fixedX) col=st.columnStart()-1;
            if (fixedY) row=st.rowStart()-1;
            boolean vertical=fixedX || down && !fixedY;
            while (pass!=0) {
                if (vertical && !fixedX && row+rh>rowLimit) { col++; row=0; }
                if (!vertical && !fixedY && col+cw>cols) { row++; col=0; }
                boolean free=true;
                for (int r=row;r<row+rh;r++) {
                    var bits=occupied.get(r);
                    int hit=bits==null?-1:bits.nextSetBit(col);
                    if (hit>=0 && hit<col+cw) { free=false; break; }
                }
                if (free) break;
                if (vertical) row++; else col++;
            }
            for (int r=row;r<row+rh;r++) occupied.computeIfAbsent(r,k -> new java.util.BitSet()).set(col,col+cw);
            slots.set(n,new Slot(row,col,rh,cw));
            rows=Math.max(rows,row+rh);
            cols=Math.max(cols,col+cw);
            if (pass==0) row=col=0;
            else if (down) row+=rh; else col+=cw;
        }
        float[] widths=new float[cols], heights=new float[rows], weights=new float[cols];
        float total=0,free=width-gx*(cols-1);
        for (int i=0;i<cols;i++) {
            Length l=i>=explicit?implicit(style().autoColumns(),i-explicit,Length.FILL)
                    :tracks==null?Length.FILL:tracks.get(i);
            if (l.unit()==Length.Unit.PX) widths[i]=l.value();
            else if (l.unit()==Length.Unit.PERCENT && Float.isFinite(width)) widths[i]=width*l.value();
            else if ((l.unit()==Length.Unit.FILL || l.unit()==Length.Unit.FR) && Float.isFinite(width)) total+=weights[i]=Math.max(0,l.value());
            else for (int k=0;k<slots.size();k++) {
                Slot slot=slots.get(k);
                if (slot.col==i && slot.cols==1)
                    widths[i]=Math.max(widths[i],l.unit()==Length.Unit.MIN_CONTENT &&
                            items.get(k) instanceof top.wxwind.minego.widget.Text text?text.minContentWidth():
                            items.get(k).measureOuter(Constraints.loose(width,height)).width());
            }
            widths[i]=Math.max(widths[i],l.minimum());
            free-=widths[i];
        }
        if (total>0) {
            float room=free;
            for (int i=0;i<cols;i++) if (weights[i]>0) room+=widths[i];
            distributeTracks(widths,weights,room,total);
        }
        List<Size> measured=new ArrayList<>();
        for (int i=0;i<items.size();i++) {
            Slot slot=slots.get(i);
            Size size=items.get(i).measureOuter(Constraints.loose(span(widths,slot.col,slot.cols,gx),height));
            measured.add(size);
            if (slot.rows==1) heights[slot.row]=Math.max(heights[slot.row],size.height());
        }
        for (int i=0;i<items.size();i++) {
            Slot slot=slots.get(i);
            if (slot.rows<=1) continue;
            float extra=measured.get(i).height()-span(heights,slot.row,slot.rows,gy);
            if (extra>0) for (int r=slot.row;r<slot.row+slot.rows;r++) heights[r]+=extra/slot.rows;
        }
        int defined=style().rows()==null?0:style().rows().size();
        float[] rowWeights=new float[rows];
        float room=height-gy*Math.max(0,rows-1),sum=0;
        for (int i=0;i<rows;i++) {
            Length track=i<defined?style().rows().get(i):implicit(style().autoRows(),i-defined,Length.AUTO);
            if (track.unit()==Length.Unit.PX) heights[i]=track.value();
            if (track.unit()==Length.Unit.PERCENT && Float.isFinite(height)) heights[i]=height*track.value();
            if ((track.unit()==Length.Unit.FR || track.unit()==Length.Unit.FILL) && Float.isFinite(height)) {
                sum+=rowWeights[i]=track.value();
                heights[i]=track.minimum();
            } else {
                heights[i]=Math.max(track.minimum(),heights[i]);
                room-=heights[i];
            }
        }
        distributeTracks(heights,rowWeights,room,sum);
        if (area!=null) {
            float[] y=new float[rows+1];
            for (int i=0;i<rows;i++) y[i+1]=y[i]+heights[i]+gy;
            for (int i=0;i<items.size();i++) {
                Slot slot=slots.get(i);
                float x=span(widths,0,slot.col,gx)+(slot.col>0?gx:0);
                float w=span(widths,slot.col,slot.cols,gx);
                Rect cell=new Rect(rtl()?area.right()-x-w:area.x()+x,area.y()+y[slot.row],w,span(heights,slot.row,slot.rows,gy));
                items.get(i).arrangeOuter(aligned(items.get(i),cell,measured.get(i)));
            }
        }
        return new Size(Float.isFinite(width)?width:span(widths,0,cols,gx),span(heights,0,rows,gy));
    }
}
