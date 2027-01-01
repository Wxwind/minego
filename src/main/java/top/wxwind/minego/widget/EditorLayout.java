package top.wxwind.minego.widget;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.node.Node;
import top.wxwind.minego.style.Style;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.reactive.Readable;
import top.wxwind.minego.render.PaintContext;

/** Hit testing, caret motion and drawing share the same wrapped rows. */
abstract class EditorLayout extends Node {
    final boolean multi;
    String content = "";
    int anchor, cursor, minLines, maxLines;
    boolean password, shadow;
    List<TextRange> ranges = List.of();
    private record Ink(int color, boolean bold, TextRange box) {}
    private record Row(int start, int end, int line, int column, float length,boolean rtl) {}
    private final List<Row> rows = new ArrayList<>();
    private float[] x;
    private Ink[] ink;
    private float width = -1, scrollX, scrollY;
    private boolean reveal = true;
    private Signal<TextLines> tracker;
    private int lineHeight=10,tabSize=4;
    private boolean noWrap,breakAll,draggingBar;
    private static final java.util.regex.Pattern GRAPHEME = java.util.regex.Pattern.compile("\\X");
    private final BitSet boundaries = new BitSet();

    void setContent(String value) {
        content = value;
        boundaries.clear();
        boundaries.set(0);
        var matcher = GRAPHEME.matcher(value);
        while (matcher.find()) boundaries.set(matcher.end());
    }
    int adjacent(int pos,int dir) {
        return dir < 0 ? boundaries.previousSetBit(pos-1) : boundaries.nextSetBit(pos+1);
    }
    private float maxScrollX,barGrab,lastCaretWidth;
    private boolean lastBold,lastRtl;
    private String lastFont;
    private float rowOffset(Row row) {
        if (noWrap && rtl() && row.length+caretWidth()>width) return width-row.length-caretWidth();
        return textOffset(width,Math.min(width,row.length));
    }
    private float minX() { return noWrap && rtl()?-maxScrollX:0; }
    private float maxX() { return noWrap && rtl()?0:maxScrollX; }
    private float caretAt(Row row,int index) {
        float distance=edge(row,index);
        return row.rtl?row.length-distance:distance;
    }
    private Row row(int start,int end,int line,int column,float length) {
        boolean reverse=false;
        if (rtl() && start<end) {
            reverse=!new java.text.Bidi(content.substring(start,end),java.text.Bidi.DIRECTION_DEFAULT_RIGHT_TO_LEFT)
                    .baseIsLeftToRight();
        }
        return new Row(start,end,line,column,length,reverse);
    }
    private final top.wxwind.minego.runtime.UiRuntime runtime=top.wxwind.minego.Ui.current();
    private float caretWidth() { return Math.max(0,inherited(Style::caretWidth,1f)); }
    private float maxScrollY() { return Math.max(0,rows.size()*lineHeight-viewport().height()); }
    private static final Ink PLAIN = new Ink(0,false,null);

    EditorLayout(boolean multi) { this.multi = multi; }
    abstract Component placeholderText();
    int left() { return Math.min(anchor,cursor); }
    int right() { return Math.max(anchor,cursor); }
    void invalidateRows() { width = -1; reveal = true; relayout(); repaint(); }
    private Rect viewport() {
        Rect b = bounds();
        Insets p = style().padding() == null ? Insets.ZERO : style().padding();
        return new Rect(b.x()+p.left()+3,b.y()+p.top()+2,
                Math.max(1,b.width()-p.horizontal()-6),Math.max(1,b.height()-p.vertical()-4));
    }
    private Ink styleAt(int pos) {
        if (password || ranges.isEmpty()) return PLAIN;
        int color = 0;
        boolean bold = false;
        TextRange box = null;
        for (TextRange r : ranges) if (pos >= r.start() && pos < r.end()) {
            if (r.color()!=0) color = r.color();
            if (r.bold()!=null) bold = r.bold();
            if (r.boxed()) box = r;
        }
        return new Ink(color,bold,box);
    }
    private Component span(int a,int b,boolean bold) {
        String s = password ? "•".repeat(content.codePointCount(a,b)) : content.substring(a,b);
        if (s.indexOf('\t')>=0) s=s.replace("\t"," ".repeat(tabSize));
        Component run=Component.literal(s);
        if (bold) run=run.copy().withStyle(style -> style.withBold(true));
        return theme().applyFont(styledText(run));
    }
    private void layout(float available) {
        boolean anywhere=multi && inherited(Style::breakAll,false);
        boolean unwrapped=multi && inherited(Style::noWrap,false);
        int height=Math.clamp(Math.round(inherited(Style::fixedLineHeight,inherited(Style::lineHeight,10f/9)*9)),1,65535);
        int tabs=Math.clamp(inherited(Style::tabSize,4),0,256);
        boolean bold=inherited(Style::bold,false);
        String font=theme().font();
        if (breakAll==anywhere && width==available && lastRtl==rtl() && unwrapped==noWrap && lineHeight==height && tabSize==tabs &&
                lastCaretWidth==caretWidth() && bold==lastBold && font.equals(lastFont)) return;
        lastCaretWidth=caretWidth();
        lastBold=bold;
        lastRtl=rtl();
        lastFont=font;
        reveal=true;
        lineHeight=height;
        tabSize=tabs;
        noWrap=unwrapped;
        breakAll=anywhere;
        width = available;
        rows.clear();
        int n = content.length();
        x = new float[n+1];
        ink = new Ink[n+1];
        var mc = Minecraft.getInstance();
        int start = 0, line = 0, point = 0, lineStart = 0, column = 0;
        float dx = 0;
        var breaks = multi && !noWrap && !breakAll ? java.text.BreakIterator.getLineInstance(Locale.ROOT) : null;
        if (breaks != null) breaks.setText(content);
        int opportunity = breaks == null ? n : breaks.next();
        int split = 0, splitPoint = 0;
        for (int i=0; i<n;) {
            int next = adjacent(i,1);
            if (multi && (content.charAt(i)=='\n' || content.charAt(i)=='\r')) {
                x[i] = dx;
                rows.add(row(start,i,line++,column,dx));
                point += next-i;
                lineStart = point;
                column = 0;
                dx = 0;
                start = i = next;
                continue;
            }
            while (opportunity<i && opportunity!=java.text.BreakIterator.DONE) opportunity=breaks.next();
            if (opportunity==i) {
                split=i;
                splitPoint=point;
            }
            // Keep code-point styling offsets, but move the complete grapheme when wrapping.
            float advance=0;
            int firstPoint=point;
            for (int p=i; p<next; point++) {
                int end=content.offsetByCodePoints(p,1);
                Ink style = ink[p] = styleAt(point);
                x[p]=advance;
                advance += mc == null || mc.font == null ? (content.charAt(p)=='\t' && !password?6*tabSize:6)
                        : mc.font.width(span(p,end,style.bold));
                if (style.box != null) {
                    if (point == style.box.start()) advance += style.box.paddingX();
                    if (point+1 == style.box.end()) advance += style.box.paddingX();
                }
                p=end;
            }
            if (multi && !noWrap && i>start && dx+advance>width) {
                if (split>start && split<i) {
                    float prefix=x[split];
                    rows.add(row(start,split,line,column,prefix));
                    start=split;
                    column=splitPoint-lineStart;
                    for (int p=start;p<i;p++) x[p]-=prefix;
                    dx-=prefix;
                }
                if (dx+advance>width) {
                    rows.add(row(start,i,line,column,dx));
                    column=firstPoint-lineStart;
                    start=i;
                    dx=0;
                }
            }
            for (int p=i;p<next;p++) x[p]+=dx;
            dx += advance;
            i = next;
        }
        x[n] = dx;
        rows.add(row(start,n,line,column,dx));
        float longest=0;
        for (Row row:rows) longest=Math.max(longest,row.length);
        maxScrollX=multi && !noWrap?0:Math.max(0,longest+caretWidth()-width);
        scrollX=Math.clamp(scrollX,minX(),maxX());
    }
    @Override protected Size measureContent(Constraints c) {
        if (!multi) return new Size(c.width(120),c.height(18));
        float w = c.width(160);
        if (maxLines == 0) return new Size(w,c.height(64));
        layout(Math.max(1,w-6));
        return new Size(w,c.height(4+lineHeight*Math.clamp(rows.size(),minLines,maxLines)));
    }
    @Override public void arrange(Rect r) {
        boolean resized = r.width()!=bounds().width() || r.height()!=bounds().height();
        super.arrange(r);
        layout(viewport().width());
        if (resized || reveal) revealCaret();
        else publish();
    }
    private int rowIndex() {
        int lo=0, hi=rows.size();
        while (lo+1<hi) {
            int mid=(lo+hi)/2;
            if (rows.get(mid).start <= cursor) lo=mid; else hi=mid;
        }
        return lo;
    }
    void revealCaret() {
        Rect v = viewport();
        layout(v.width());
        float y = rowIndex()*lineHeight;
        scrollY = Math.clamp(scrollY,Math.max(0,y+lineHeight-v.height()),Math.max(y,y+lineHeight-v.height()));
        scrollY = Math.min(scrollY,maxScrollY());
        Row row=rows.get(rowIndex());
        float caret=caretAt(row,cursor)+rowOffset(row);
        float lower=caret+caretWidth()-v.width();
        scrollX=Math.clamp(Math.clamp(scrollX,lower,Math.max(lower,caret)),minX(),maxX());
        reveal = false;
        repaint();
        publish();
    }
    Readable<TextLines> lineTracker() {
        if (tracker == null) {
            tracker = new Signal<>(null);
            layout(viewport().width());
            publish();
        }
        return tracker;
    }
    private void publish() {
        if (tracker == null) return;
        List<Float> tops = new ArrayList<>();
        List<List<Integer>> starts = new ArrayList<>();
        for (int i=0;i<rows.size();i++) {
            Row r = rows.get(i);
            if (r.line == starts.size()) {
                tops.add((float)i*lineHeight);
                starts.add(new ArrayList<>());
            }
            starts.getLast().add(r.column);
        }
        tops.add((float)rows.size()*lineHeight);
        Rect v = viewport();
        tracker.set(new TextLines(new Point(v.x()-bounds().x(),v.y()-bounds().y()),scrollX,scrollY,
                List.copyOf(tops),starts.stream().map(List::copyOf).toList()));
    }
    private int at(Row row,float px) {
        if (row.rtl) px=row.length-px;
        for (int i=row.start;i<row.end;) {
            int next = adjacent(i,1);
            if (px < (x[i]+edge(row,next))/2) return i;
            i = next;
        }
        return row.end;
    }
    private float edge(Row r,int offset) {
        return offset == r.end ? r.length : x[offset];
    }
    int vertical(int key,boolean command) {
        layout(viewport().width());
        int row = rowIndex();
        if (key == 268) return command ? 0 : rows.get(row).start;
        if (key == 269) return command ? content.length() : rows.get(row).end;
        int delta = key >= 266 ? Math.max(1,(int)viewport().height()/lineHeight) : 1;
        int dest = row + (key == 265 || key == 266 ? -delta : delta);
        Row destination=rows.get(Math.clamp(dest,0,rows.size()-1));
        return at(destination,caretAt(rows.get(row),cursor)+rowOffset(rows.get(row))-rowOffset(destination));
    }
    private float origin(Rect r) { return multi ? r.y()-scrollY : r.y()+(r.height()-9)/2; }
    private long lastClick=-1;
    private double lastX,lastY;

    private boolean wordBreak(int pos) {
        int a=content.codePointAt(adjacent(pos,-1)), b=content.codePointAt(pos);
        return a=='\n' || b=='\n' || TextWords.boundary(a,b);
    }
    int wordEdge(int pos,int dir) {
        int end=dir<0?0:content.length();
        if (password) return end;
        while (pos!=end) {
            int next=adjacent(pos,dir);
            int cp=content.codePointAt(Math.min(pos,next));
            pos=next;
            if (TextWords.word(cp)) {
                while (pos!=end && !wordBreak(pos)) pos=adjacent(pos,dir);
                break;
            }
        }
        return pos;
    }
    private void selectWord() {
        if (content.isEmpty()) return;
        if (password) {
            anchor=0;
            cursor=content.length();
        } else {
            int i=cursor==content.length()?adjacent(cursor,-1):cursor;
            anchor=i;
            cursor=adjacent(i,1);
            while (anchor>0 && !wordBreak(anchor)) anchor=adjacent(anchor,-1);
            while (cursor<content.length() && !wordBreak(cursor)) cursor=adjacent(cursor,1);
        }
        revealCaret();
    }
    private void point(double px,double py,boolean extend) {
        Point p = toLayout(px,py);
        Rect v = viewport();
        layout(v.width());
        int row = Math.clamp((int)((p.y()-origin(v))/lineHeight),0,rows.size()-1);
        cursor = at(rows.get(row),p.x()-v.x()+scrollX-rowOffset(rows.get(row)));
        if (!extend) anchor = cursor;
        revealCaret();
    }
    private Rect horizontalThumb() {
        Rect v=viewport();
        float size=Math.min(v.width(),Math.max(10,v.width()*v.width()/(v.width()+maxScrollX)));
        float thickness=Math.clamp(theme().scrollbarWidth(),2,Math.max(2,v.height()/3));
        float pos=maxScrollX>0?(scrollX-minX())/maxScrollX:0;
        return new Rect(v.x()+(v.width()-size)*pos,v.bottom()-thickness,size,thickness);
    }
    @Override public void pressed(boolean value) {
        if (!value) draggingBar=false;
        super.pressed(value);
    }
    @Override public boolean pointerPressed(double x,double y,int button) {
        if (!super.pointerPressed(x,y,button)) return false;
        if (noWrap && maxScrollX>0 && button==0) {
            var p=toLayout(x,y);
            Rect thumb=horizontalThumb();
            if (thumb.contains(p.x(),p.y())) {
                draggingBar=true;
                barGrab=p.x()-thumb.x();
                takePress();
                return true;
            }
        }
        point(x,y,false);
        long now=runtime.now();
        if (button==0 && lastClick>=0 && now-lastClick<500_000_000L && Math.hypot(x-lastX,y-lastY)<=4) {
            selectWord();
            lastClick=-1;
        } else {
            lastClick=button==0?now:-1;
            lastX=x;
            lastY=y;
        }
        return true;
    }
    @Override public boolean pointerDragged(double x,double y,int button,double dx,double dy) {
        if (button!=0) return false;
        if (draggingBar) {
            float room=viewport().width()-horizontalThumb().width();
            if (room>0) scrollX=minX()+maxScrollX*Math.clamp((toLayout(x,y).x()-barGrab-viewport().x())/room,0,1);
            repaint();
            publish();
            return true;
        }
        point(x,y,true);
        return true;
    }
    @Override public boolean acceptsScroll() { return multi; }
    @Override public boolean scroll(double x,double y,double dx,double dy) {
        if (!multi) return false;
        layout(viewport().width());
        float prev=scrollY,prevX=scrollX;
        if (noWrap && maxScrollX>0) {
            if (dx==0 && (runtime.modifiers()&1)!=0) { dx=-dy; dy=0; }
            scrollX=Math.clamp((float)(scrollX+dx*lineHeight*3),minX(),maxX());
        }
        scrollY = Math.clamp((float)(scrollY-dy*lineHeight*3),0,Math.max(0,rows.size()*lineHeight-viewport().height()));
        repaint();
        publish();
        return prev!=scrollY || prevX!=scrollX;
    }
    @Override protected void paintSelf(PaintContext c) {
        super.paintSelf(c);
        Rect v = viewport();
        layout(v.width());
        float oy=origin(v),inset=multi?(lineHeight-9)*.5f:0;
        c.pushClip(v);
        try {
            if (content.isEmpty()) {
                Component hint=theme().applyFont(styledText(placeholderText()));
                float hintX=v.x()+textOffset(v.width(),c.font().width(hint));
                c.text(hint,hintX,oy+inset,inherited(Style::placeholderColor,theme().textMuted()));
            }
            int caretRow = rowIndex();
            for (int k=(int)(scrollY/lineHeight); k<rows.size() && oy+k*lineHeight<v.bottom(); k++) {
                Row row = rows.get(k);
                float ox=v.x()-scrollX+rowOffset(row);
                float y = oy+k*lineHeight;
                for (int i=row.start;i<row.end;) {
                    Ink style = ink[i];
                    int b = content.offsetByCodePoints(i,1);
                    while (b<row.end && style.equals(ink[b])) b = content.offsetByCodePoints(b,1);
                    float start=caretAt(row,i),end=caretAt(row,b);
                    float left=ox+Math.min(start,end),right=ox+Math.max(start,end);
                    TextRange box = style.box;
                    if (box!=null) {
                        c.border(new Rect(left,y,right-left,lineHeight),box.background(),box.borderColor(),box.borderWidth(),box.radius());
                        if (content.codePointCount(0,i)==box.start()) left += box.paddingX();
                    }
                    int from = Math.max(i,left()), to = Math.min(b,right());
                    if (focused() && from < to)
                        c.fill(new Rect(ox+Math.min(caretAt(row,from),caretAt(row,to)),y,edge(row,to)-x[from],lineHeight),
                                inherited(Style::selectionColor,drawnTheme().selection()),0);
                    Component text = span(i,b,style.bold);
                    int color = style.color == 0 ? inheritedTextColor() : style.color;
                    if (shadow) c.graphics().drawString(c.font(),text,Math.round(left),Math.round(y+inset),color,true);
                    else c.text(text,left,y+inset,color);
                    i = b;
                }
                if (focused() && k==caretRow)
                    c.fill(new Rect(ox+caretAt(row,cursor),y+inset,caretWidth(),9),
                            inherited(Style::caretColor,inheritedTextColor()),0);
            }
            if (noWrap && maxScrollX>0) c.fill(horizontalThumb(),drawnTheme().scrollbar(),1);
        } finally { c.popClip(); }
    }
}
