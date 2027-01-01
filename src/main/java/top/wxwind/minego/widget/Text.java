package top.wxwind.minego.widget;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.node.Node;
import top.wxwind.minego.node.Semantics;
import top.wxwind.minego.reactive.Binding;
import top.wxwind.minego.render.PaintContext;
import top.wxwind.minego.motion.*;

import java.util.function.Supplier;
import java.util.List;
import java.util.regex.Pattern;
import top.wxwind.minego.style.Style;

public final class Text extends Node {
    private Component text = Component.empty(), previous = Component.empty();
    private ContentTransition contentTransition;
    private final AnimatedFloat progress;
    private boolean start, middle, end;
    public Text truncateEnd() { end=true; relayout(); repaint(); return this; }
    private boolean preserve;
    public Text preserveSpaces() { preserve = true; relayout(); return this; }
    private static final Pattern GRAPHEME=Pattern.compile("\\X");
    private record Row(int from,int to,Component content,float width,boolean cut) {}
    private record LayoutKey(Component source,String plain,float width,float fontSize,String font,float spacing,
                             int tabs,int limit,boolean wrap,boolean anywhere,boolean preserve,boolean bold,String suffix) {}
    private LayoutKey lastLayout;
    private List<Row> cached;
    private float innerWidth() {
        return Math.max(0,bounds().width()-(style().padding()==null?0:style().padding().horizontal()));
    }
    private String expand(String s) {
        return s.indexOf('\t')<0?s:s.replace("\t"," ".repeat(Math.clamp(inherited(Style::tabSize,4),0,256)));
    }
    // Visit resolved chat runs so wrapped lines retain sibling colors, font and weight.
    private Component slice(String plain,int from,int to) {
        if (text.getSiblings().isEmpty()) return literal(expand(plain.substring(from,to)));
        var out=Component.empty();
        int[] cursor={0};
        text.visit((style,run) -> {
            int start=cursor[0];
            cursor[0]+=run.length();
            if (start<to && cursor[0]>from)
                out.append(Component.literal(expand(run.substring(Math.max(0,from-start),Math.min(run.length(),to-start)))).withStyle(style));
            return cursor[0]>=to?java.util.Optional.of(true):java.util.Optional.empty();
        },net.minecraft.network.chat.Style.EMPTY);
        return out;
    }
    public int indexAt(float x) { return indexAt(x,0); }
    public int indexAt(float x,float y) {
        Insets pad=style().padding()==null?Insets.ZERO:style().padding();
        var rows=lines(innerWidth());
        var row=rows.get(Math.clamp((int)((y-pad.top())/Math.max(1,leading())),0,rows.size()-1));
        String plain=text.getString();
        float prev=pad.left()+textOffset(innerWidth(),row.width);
        var glyphs=GRAPHEME.matcher(plain).region(row.from,row.to);
        while (glyphs.find()) {
            float right=prev+naturalWidth(slice(plain,glyphs.start(),glyphs.end()))+(glyphs.start()==row.from?0:spacing());
            if (x<(prev+right)/2) return glyphs.start();
            prev=right;
        }
        return row.to;
    }
    public record Mark(int start, int end) {}
    public java.util.List<Mark> matches() {
        var terms = highlightTerms();
        if (terms.isEmpty()) return java.util.List.of();
        var marks = new java.util.ArrayList<Mark>();
        String s = text.getString();
        for (int i = 0; i < s.length();) {
            int end = i;
            for (String term : terms)
                if (!term.isEmpty() && s.regionMatches(true, i, term, 0, term.length())) {
                    end = i + term.length();
                    break;
                }
            if (end > i) { marks.add(new Mark(i, end)); i = end; }
            else i = s.offsetByCodePoints(i, 1);
        }
        return marks;
    }
    private void markRange(PaintContext c,Row row,float y,float scale,int from,int to,int color) {
        from=Math.max(from,row.from);
        to=Math.min(to,row.to);
        if (from>=to) return;
        String plain=text.getString();
        float left=naturalWidth(slice(plain,row.from,from))/scale;
        float right=naturalWidth(slice(plain,row.from,to))/scale;
        c.fill(new Rect(left,y,right-left,c.font().lineHeight),color,0);
    }
    public Text truncateStart() { start = true; relayout(); repaint(); return this; }
    public Text truncateMiddle() { middle = true; relayout(); repaint(); return this; }
    private float naturalWidth(Component value) {
        var mc = Minecraft.getInstance();
        var font = mc == null ? null : mc.font;
        float line = font == null ? 9 : font.lineHeight;
        float scale = inheritedFontSize() / line;
        String s = value.getString();
        float pixels=scale*(font==null?s.codePointCount(0,s.length())*6:font.width(theme().applyFont(styledText(value))));
        float gap=spacing();
        if (gap==0) return pixels;
        int count=0;
        var clusters=GRAPHEME.matcher(s);
        while (clusters.find()) count++;
        return pixels+gap*Math.max(0,count-1);
    }
    private float spacing() { return inherited(Style::letterSpacing,0f); }
    private float leading() {
        return Math.max(0,inherited(Style::fixedLineHeight,inheritedFontSize()*inherited(Style::lineHeight,1f)));
    }
    private Component literal(String value) { return Component.literal(value).withStyle(text.getStyle()); }
    public boolean needsWordWidth(float room) {
        return !start && !middle && !end && !inherited(Style::noWrap,false) && naturalWidth(text)>room;
    }
    public float minContentWidth() {
        String s=text.getString();
        boolean anywhere=inherited(Style::breakAll,false);
        var clusters=GRAPHEME.matcher(s);
        float max=0;
        int from=0;
        while (clusters.find()) {
            int cp=s.codePointAt(clusters.start());
            boolean blank=Character.isWhitespace(cp);
            if (!blank && !anywhere && !TextWords.standalone(cp)) continue;
            if (from<clusters.start()) max=Math.max(max,naturalWidth(slice(s,from,clusters.start())));
            if (!blank) max=Math.max(max,naturalWidth(slice(s,clusters.start(),clusters.end())));
            from=clusters.end();
        }
        return from<s.length()?Math.max(max,naturalWidth(slice(s,from,s.length()))):max;
    }
    private List<Row> lines(float width) {
        String s=text.getString();
        boolean single=Boolean.TRUE.equals(style().singleLine());
        String suffix=inherited(Style::ellipsis,"…");
        boolean wrap=(single || !inherited(Style::noWrap,false)) && !(start || middle || end);
        int limit=style().maxLines()==null || style().maxLines()<1?Integer.MAX_VALUE:style().maxLines();
        if (single) limit=1;
        boolean anywhere=single || inherited(Style::breakAll,false);
        LayoutKey key=new LayoutKey(text,s,width,inheritedFontSize(),theme().font(),spacing(),
                inherited(Style::tabSize,4),limit,wrap,anywhere,preserve,inherited(Style::bold,false),suffix);
        if (key.equals(lastLayout)) return cached;
        var out=new java.util.ArrayList<Row>();
        int left=0;
        var clusters=GRAPHEME.matcher(s);
        int newline=s.indexOf('\n');
        do {
            int stop=newline<0?s.length():newline;
            int pos=stop;
            Component full=left==0 && stop==s.length() && s.indexOf('\t')<0?text:null;
            if (wrap && Float.isFinite(width) && (full==null || naturalWidth(full)>width)) {
                float used=0;
                int space=-1;
                clusters.region(left,stop);
                while (clusters.find()) {
                    int i=clusters.start();
                    if (Character.isWhitespace(s.charAt(i))) space=clusters.end();
                    else if (i>left && (TextWords.standalone(s.codePointAt(i))
                            || TextWords.standalone(s.codePointBefore(i)))) space=i;
                    used+=naturalWidth(slice(s,i,clusters.end()))+(i==left?0:spacing());
                    if (used>width && i>left) {
                        pos=space==clusters.end() || !anywhere && space>left?space:i;
                        break;
                    }
                }
            }
            int right=pos;
            if (!preserve) while (right>left && Character.isWhitespace(s.charAt(right-1))) right--;
            Component line=right==stop && full!=null?full:slice(s,left,right);
            boolean cut=out.size()+1==limit && (pos<stop || newline>=0);
            if (cut) {
                var ends=new java.util.ArrayList<Integer>();
                clusters.region(left,right);
                while (clusters.find()) ends.add(clusters.start());
                line=line.copy().append(suffix);
                while (naturalWidth(line)>width && !ends.isEmpty()) {
                    right=ends.removeLast();
                    line=slice(s,left,right).copy().append(suffix);
                }
                if (naturalWidth(line)>width) line=Component.empty();
            }
            out.add(new Row(left,right,line,naturalWidth(line),cut));
            if (cut || pos==s.length()) break;
            left=pos==stop?pos+1:pos;
            if (pos==stop) newline=s.indexOf('\n',left);
        } while (left<=s.length());
        lastLayout=key;
        return cached=List.copyOf(out);
    }
    @Override protected boolean textCut() {
        float width=innerWidth();
        if (width<=0) return false;
        var rows=lines(width);
        return rows.getLast().cut || rows.stream().anyMatch(r -> r.width>width);
    }
    public Component displayedText() {
        if (!start && !middle && !end) {
            var rows=lines(innerWidth());
            if (rows.size()==1) return rows.getFirst().content;
            var result=Component.empty();
            for (int i=0;i<rows.size();i++) {
                if (i>0) result.append("\n");
                result.append(rows.get(i).content);
            }
            return result;
        }
        if (!textCut()) return text;
        String s = text.getString();
        var breaks=new java.util.ArrayList<Integer>();
        breaks.add(0);
        var clusters=GRAPHEME.matcher(s);
        while (clusters.find()) breaks.add(clusters.end());
        int count=breaks.size()-1,lo=0,hi=count-1;
        Component best = Component.empty();
        while (lo <= hi) {
            int n = (lo + hi) >>> 1;
            int prefix = start ? 0 : end ? n : n / 2;
            Component candidate=Component.empty().append(slice(s,0,breaks.get(prefix)))
                    .append(literal(inherited(Style::ellipsis,"…"))).append(slice(s,breaks.get(count-n+prefix),s.length()));
            if (naturalWidth(candidate) <= innerWidth()) {
                best = candidate;
                lo = n + 1;
            } else hi = n - 1;
        }
        return best;
    }
    public Text(Component value) {
        progress = new AnimatedFloat(1, Animations.SMOOTH);
        owner().own(progress);
        text = value;
        semantics(new Semantics(Semantics.Role.TEXT, value, null, false, false));
    }
    public Text(Supplier<Component> value) {
        progress = new AnimatedFloat(1, Animations.SMOOTH);
        owner().own(progress);
        new Binding<>(owner(), value, v -> {
            if (contentTransition != null && !text.equals(v)) {
                previous = text;
                progress.jump(0);
                progress.animate(1, contentTransition.animation());
            }
            text = v;
            semantics(new Semantics(Semantics.Role.TEXT, v, null, false, false));
            mark(7);
        });
    }
    public Text contentTransition(ContentTransition value) {
        contentTransition = value;
        return this;
    }
    public Component value() {
        return text;
    }
    @Override
    protected Size measureContent(Constraints c) {
        var rows=lines(c.maxWidth());
        float width=0;
        for (Row row:rows) width=Math.max(width,row.width);
        return new Size(c.width(width),c.height(leading()*rows.size()));
    }
    @Override protected void paintSelf(PaintContext c) {
        super.paintSelf(c);
        float scale=inheritedFontSize()/c.font().lineHeight;
        if (scale<=0) return;
        int color=inheritedTextColor();
        float p=progress.peek();
        var rows=lines(innerWidth());
        boolean ellipsis=(start || middle || end) && textCut();
        var marks=matches();
        var selected=selectedTexts();
        Insets pad=style().padding()==null?Insets.ZERO:style().padding();
        c.pose().pushPose();
        try {
            float shift=inherited(Style::baselineShift,0f);
            c.pose().translate(bounds().x()+pad.left(),bounds().y()+pad.top()+(leading()-inheritedFontSize())/2-shift,0);
            c.pose().scale(scale,scale,1);
            if (contentTransition!=null && p<1) c.text(theme().applyFont(styledText(previous)),0,0,alpha(color,1-p));
            float y=0;
            for (Row row:rows) {
                Component line=ellipsis?displayedText():row.content;
                float width=ellipsis?naturalWidth(line):row.width;
                float left=textOffset(innerWidth(),width)/scale;
                c.pose().translate(left,0,0);
                Integer bg=inherited(Style::textBackground,null);
                if (bg!=null) c.fill(new Rect(0,y,width/scale,c.font().lineHeight),bg,0);
                if (!ellipsis) {
                    for (Mark m:marks) markRange(c,row,y,scale,m.start(),m.end(),theme().warning() & 0xffffff | 0x99000000);
                    for (var part:selected) if (part.id()==id())
                        markRange(c,row,y,scale,part.start(),part.end(),inherited(Style::selectionColor,drawnTheme().selection()));
                }
                line=styledText(line);
                if (spacing()==0) c.text(theme().applyFont(line),0,y,alpha(color,p));
                else {
                    float[] x={0};
                    float top=y;
                    line.visit((style,run) -> {
                        var glyphs=GRAPHEME.matcher(run);
                        while (glyphs.find()) {
                            Component glyph=Component.literal(glyphs.group()).withStyle(style);
                            c.text(theme().applyFont(glyph),x[0],top,alpha(color,p));
                            x[0]+=(naturalWidth(glyph)+spacing())/scale;
                        }
                        return java.util.Optional.empty();
                    },net.minecraft.network.chat.Style.EMPTY);
                }
                c.pose().translate(-left,0,0);
                if (ellipsis) break;
                y+=leading()/scale;
            }
        } finally { c.pose().popPose(); }
    }
    private static int alpha(int color, float opacity) {
        return (Math.round(((color >>> 24) & 255) * opacity) << 24) | (color & 0xFFFFFF);
    }
}
