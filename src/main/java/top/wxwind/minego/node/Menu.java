package top.wxwind.minego.node;

import java.util.*;
import java.util.function.*;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.Ui;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.reactive.*;
import top.wxwind.minego.style.*;
import top.wxwind.minego.widget.*;

/** A menu specification. Each open menu owns its panels, rows and highlight bindings. */
public final class Menu {
    public record Content(top.wxwind.minego.reactive.Readable<Boolean> highlighted,boolean disabled) {}
    public static final class Item {
        private final Component title;
        private Runnable action;
        private boolean disabled, keep, radio, danger;
        private Supplier<Boolean> checked;
        private String id, subtitle, trailing, shortcut;
        private Component tip;
        private Icon.Glyph icon;
        private Integer iconColor;
        private Consumer<Boolean> highlight;
        private Consumer<Content> content;
        private Attr[] style;
        public Item style(Attr... attrs) { style=attrs.clone(); return this; }
        private Consumer<Menu> submenu;
        private Item(Component title,Runnable action) { this.title=title; this.action=action; }
        public Item onClick(Runnable fn) { action=fn; return this; }
        public Item disabled(boolean value) { disabled=value; return this; }
        public Item keepOpen() { keep=true; return this; }
        public Item checked(boolean on) { return checked(() -> on); }
        public Item checked(Supplier<Boolean> on) { checked=on; radio=false; return this; }
        public Item radio(boolean on) { return radio(() -> on); }
        public Item radio(Supplier<Boolean> on) { checked=on; radio=true; return this; }
        public Item danger() { danger=true; return this; }
        public Item id(String value) { id=value; return this; }
        public Item icon(Icon.Glyph glyph) { icon=glyph; return this; }
        public Item iconColor(int argb) { iconColor=argb; return this; }
        public Item shortcut(int mods,int key) { shortcut=new ShortcutRecorder.Shortcut(key,mods).display(); return this; }
        public Item subtitle(String value) { subtitle=value; return this; }
        public Item trailing(String value) { trailing=value; return this; }
        public Item tooltip(String value) { return tooltip(Component.literal(value)); }
        public Item tooltip(Component value) { tip=value; return this; }
        public Item onHighlight(Consumer<Boolean> fn) { highlight=fn; return this; }
        public Item content(Consumer<Content> fn) { content=fn; return this; }
    }
    private final List<Item> items = new ArrayList<>();
    private final Node anchor;
    private final Placement placement;
    private final Signal<Boolean> open;
    private float maxWidth;
    private Style panelStyle,itemStyle,separatorStyle;
    Consumer<Menu> builder;
    boolean last, keys;
    private boolean silent;
    private Panel current;
    public boolean swallowOutside() { return select || placement==null || placement.swallowOutside(); }
    public boolean initialKey(int key) {
        if (current==null) return false;
        if (key!=264 && key!=265 && key!=268 && key!=269) return current.typeAhead(key);
        boolean last=key==265 || key==269;
        for (Node row : last ? current.rows.reversed() : current.rows) {
            if (row.interactive()) { row.focus(); break; }
        }
        return true;
    }
    public boolean isSelect() { return select; }
    public boolean startsUnfocused() {
        return !keys && (current==null || !select || current.rows.stream().noneMatch(r -> r.semantics().selected()));
    }
    private Node closeLayer;
    public void close() { if (open!=null) open.set(false); else if (closeLayer!=null) closeLayer.close(); }
    public Item checkItem(String title,Signal<Boolean> value) {
        return item(title,() -> value.set(!value.peek())).checked(value::get);
    }
    public <T> Item radioItem(String title,Signal<T> value,T option) {
        return item(title,() -> value.set(option)).radio(() -> Objects.equals(option,value.get()));
    }
    public void group(String title,Consumer<Content> content) {
        item(title).disabled(true).content(content);
    }
    private boolean select,plain;
    public Menu unstyled() { plain=true; return this; }
    public Menu() { this(null,null,null); }
    Menu(Node anchor,Placement placement,Signal<Boolean> open) {
        this.anchor=anchor; this.placement=placement; this.open=open;
    }
    public Menu maxWidth(float width) { maxWidth=width; return this; }
    public Menu style(Attr... attrs) { panelStyle=S.of(attrs); return this; }
    public Menu itemStyle(Attr... attrs) { itemStyle=S.of(attrs); return this; }
    public Menu separatorStyle(Attr... attrs) { separatorStyle=S.of(attrs); return this; }
    public Menu selectOptions() { select=true; return this; }
    public Item item(String title) { return item(title,null); }
    public Item item(String title,Runnable action) { return item(Component.literal(title),action); }
    public Item item(Component title,Runnable action) {
        Item item = new Item(title,action);
        items.add(item);
        return item;
    }
    public Item submenu(String title,Consumer<Menu> build) {
        Item item=item(title);
        item.submenu=build;
        return item;
    }
    public void separator() { items.add(null); }
    public boolean empty() { return items.isEmpty(); }
    public void editItems() {
        if (anchor instanceof TextEditor<?> editor) {
            edit("undo",90,!editor.canUndo());
            edit("redo",89,!editor.canRedo());
            separator();
            edit("cut",88,editor.readOnly() || editor.selection().isEmpty());
            edit("copy",67,editor.selection().isEmpty());
            edit("paste",86,editor.readOnly());
            edit("all",65,false);
        } else if (anchor!=null && anchor.selectionOwner()!=null) {
            edit("copy",67,anchor.selectedTexts().isEmpty());
            separator();
            edit("all",65,false);
        }
    }
    private void edit(String name,int key,boolean disabled) {
        item(Component.translatable("ui.minego_ui.edit."+name),() -> {
            if (!anchor.interactive()) return;
            anchor.focus();
            if (anchor instanceof TextEditor<?> editor) editor.keyPressed(key,0,2);
            else if (anchor.selectionOwner()!=null) anchor.selectionOwner().command(key);
        }).disabled(disabled).shortcut(2,key);
    }

    public void mount(Node layer,Point at) {
        if (open!=null) {
            new Binding<>(layer.owner(),open::get,v -> { if (!v) layer.close(); });
            layer.owner().cleanup(() -> open.set(false));
        }
        layer.onClick(layer::close).focusable(false).overlayShortcut(0,256,() -> {
            Panel p=current;
            while (p.child!=null) p=p.child;
            if (p==current) layer.close(); else p.back();
        });
        layer.placer(new Node.Placer() {
            public Size contentSize() { return Size.ZERO; }
            public void place(float w,float h) { if (current!=null) current.place(at,w,h); }
        });
        if (builder==null) mountPanel(layer,this);
        else new Binding<>(layer.owner(),() -> {
            Menu spec=new Menu(anchor,placement,open);
            spec.closeLayer=layer;
            spec.keys=keys;
            spec.last=last;
            builder.accept(spec);
            return spec;
        },spec -> mountPanel(layer,spec));
    }
    private void mountPanel(Node layer,Menu spec) {
        if (spec.empty()) { layer.close(); return; }
        select=spec.select;
        Panel prior=current;
        Panel next=spec.new Panel(layer,null,null);
        Node old=prior==null ? null : prior.highlighted;
        Object key=old==null ? null : old.key();
        next.build();
        current=next;
        if (prior!=null) {
            prior.hide();
            Node restore=null;
            if (old!=null) {
                for (Node row : next.rows) {
                    if (row.interactive() && (key!=null ? key.equals(row.key()) :
                            Objects.equals(row.semantics().label(),old.semantics().label()))) {
                        restore=row;
                        break;
                    }
                }
            }
            prior.suppress(restore!=null);
            prior.list.close();
            if (restore!=null) {
                spec.silent=true;
                try { restore.focus(); } finally { spec.silent=false; }
            }
        }
        layer.relayout();
    }
    private final class Panel {
        final Node layer, trigger;
        final Panel parent;
        final List<Node> rows = new ArrayList<>();
        ScrollView list;
        Panel child;
        Node highlighted;
        Panel(Node layer,Panel parent,Node trigger) {
            this.layer=layer; this.parent=parent; this.trigger=trigger;
        }
        void suppress(boolean on) { silent=on; }
        void build() {
            layer.children(() -> {
                list=Ui.scrollView();
                list.scrollbar(true).themedStyle(t -> S.of(S.padding(t.spacing()), S.gap(t.space(.5f)),
                        S.background(t.background()),S.border(1,t.border()),S.radius(t.radiusBy(2)),S.align(Align.STRETCH)))
                        .focusGroup(Node.Orientation.VERTICAL).onPointer(e -> {});
                if (plain) list.themedStyle(null);
                if (panelStyle!=null) list.style(panelStyle);
                list.children(() -> {
                    for (Item it : items) {
                        if (it==null) {
                            Node line=Ui.box().themedStyle(t -> S.of(S.height(1),S.background(t.border())));
                            if (separatorStyle!=null) line.style(separatorStyle);
                        } else row(it);
                    }
                });
            });
            if (parent!=null || last || select) {
                Node first = null;
                for (Node row : rows) if (row.interactive()) {
                    if (first==null || last) first=row;
                    if (select && row.semantics().selected()) { first=row; break; }
                }
                if (first!=null && (parent!=null || keys || first.semantics().selected())) first.autoFocus();
            }
        }
        void row(Item item) {
            Signal<Boolean> active=new Signal<>(false);
            Node row=Ui.row().label(item.title).role(Semantics.Role.BUTTON).themedStyle(t ->
                    S.of(S.align(Align.CENTER),S.gap(t.spacing()),S.padding(t.spacing(),2*t.spacing()),S.clip(true),
                         S.radius(t.radius()),S.background(t.surface()),S.textColor(item.danger?t.danger():t.text()),
                         S.focused(S.background(t.accent()),S.textColor(t.accentText()))));
            if (plain) row.themedStyle(null);
            rows.add(row);
            if (itemStyle!=null) row.style(itemStyle);
            if (item.style!=null) row.style(item.style);
            if (item.id!=null && !item.id.isEmpty()) row.key(item.id);
            if (item.tip!=null) row.tooltip(item.tip);
            if (item.checked!=null) row.checked(item.checked).role(item.radio ? Semantics.Role.RADIO : Semantics.Role.CHECKBOX);
            if (item.submenu!=null) row.expanded(false);
            row.onClick(() -> {
                if (item.submenu!=null) { show(row,item); return; }
                if (!item.keep) layer.close();
                if (item.action!=null) item.action.run();
            }).disabled(item.disabled).dimDisabled(true).onFocus(on -> {
                if (on) { highlighted=row; if (child!=null && child.trigger!=row) hide(); }
                else if (child==null || child.trigger!=row) highlighted=null;
                active.set(on);
                if (!silent && item.highlight!=null) item.highlight.accept(on);
            }).onPointerMove((x,y) -> {
                if (child!=null && child.trigger==row) return;
                row.focus();
                if (item.submenu!=null) show(row,item);
            }).onKey(e -> key(e,row,item));
            row.children(() -> {
                if (item.content!=null) { item.content.accept(new Content(active,item.disabled)); return; }
                if (item.checked!=null) Ui.text(() -> Component.literal(item.checked.get() ? item.radio ? "●" : "✓" : "")).style(S.width(10));
                if (item.icon!=null) {
                    Node icon=Ui.icon(item.icon).baseStyle(S.size(12,12));
                    if (item.iconColor!=null) icon.style(S.textColor(item.iconColor));
                }
                Ui.column().children(() -> {
                    Ui.text(item.title).truncateEnd();
                    if (item.subtitle!=null) muted(item.subtitle);
                });
                if (item.trailing!=null) muted(item.trailing);
                if (item.shortcut!=null) muted(item.shortcut);
                if (item.submenu!=null) Ui.text(row.rtl()?"‹":"›");
            });
        }
        void muted(String s) {
            Ui.text(s).truncateEnd().themedStyle(t -> S.of(S.textColor(t.textMuted())));
        }
        boolean key(Node.KeyEvent e,Node row,Item item) {
            if (e.modifiers()!=0) return false;
            if (e.key()==(row.rtl()?263:262) && item.submenu!=null) { show(row,item); return true; }
            if (e.key()==(row.rtl()?262:263) && parent!=null) { back(); return true; }
            return typeAhead(e.key());
        }
        private String typed="";
        private long typedAt;
        boolean typeAhead(int key) {
            if (!(key>=65 && key<=90 || key>=48 && key<=57)) return false;
            long now=Ui.current().now();
            if (now-typedAt>1_000_000_000L) typed="";
            typedAt=now;
            boolean cycle=typed.chars().allMatch(c -> c==key);
            typed+=(char)key;
            String prefix=cycle ? String.valueOf((char)key) : typed;
            int from=Math.max(0,rows.indexOf(highlighted)+(cycle ? 1 : 0));
            for (int i=0;i<rows.size();i++) {
                Node row=rows.get((from+i)%rows.size());
                if (row.interactive() && row.semantics().label().getString().regionMatches(true,0,prefix,0,prefix.length())) {
                    row.focus();
                    break;
                }
            }
            return true;
        }
        void show(Node row,Item item) {
            if (child!=null && child.trigger==row) return;
            hide();
            Menu sub=new Menu(anchor,null,null);
            sub.maxWidth=maxWidth; sub.panelStyle=panelStyle; sub.itemStyle=itemStyle; sub.separatorStyle=separatorStyle;
            item.submenu.accept(sub);
            if (sub.empty()) return;
            row.expanded(true);
            sub.plain=plain;
            child=sub.new Panel(layer,this,row);
            child.build();
            layer.relayout();
        }
        void back() { parent.hide(); trigger.focus(); }
        void hide() {
            if (child==null) return;
            Panel old=child;
            child=null;
            old.hide();
            old.trigger.expanded(false);
            old.list.close();
        }
        void place(Point at,float w,float h) {
            float max=maxWidth>0?Math.min(maxWidth,w):w;
            Size size=list.measureWithin(max,h);
            float desired=Math.min(max,Math.max(select?anchor.bounds().width():80,size.width()));
            Rect r;
            if (trigger!=null) {
                Placement side=new Placement(trigger.rtl()?Placement.Side.LEFT:Placement.Side.RIGHT,Align.START,0,4,false,true);
                r=side.fit(trigger.screenBounds(),new Size(desired,size.height()),w,h,trigger.rtl());
            } else if (placement!=null) {
                r=placement.fit(anchor.screenBounds(),new Size(desired,size.height()),w,h,anchor.rtl());
            } else {
                boolean left=anchor!=null && anchor.rtl();
                if (left ? at.x()<desired && at.x()<w/2 : w-at.x()<desired && at.x()>w/2) left=!left;
                float x=Math.clamp(left?at.x()-desired:at.x(),0,w-desired);
                float y=at.y()+size.height()>h && at.y()>h/2 ? at.y()-size.height() : at.y();
                r=new Rect(x,Math.clamp(y,0,Math.max(0,h-size.height())),desired,Math.min(h,size.height()));
            }
            list.place(r.x(),r.y(),r.width(),r.height());
            if (child!=null) child.place(at,w,h);
        }
    }
}
