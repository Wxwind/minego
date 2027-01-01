package top.wxwind.minego;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.motion.*;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.*;
import top.wxwind.minego.render.Svg;
import top.wxwind.minego.runtime.UiRuntime;
import top.wxwind.minego.style.Attr;
import top.wxwind.minego.style.S;
import top.wxwind.minego.style.Theme;
import top.wxwind.minego.style.Align;
import top.wxwind.minego.widget.*;

import java.util.List;
import java.util.function.*;

/**
 * Construction API for a retained Minecraft view. Build nodes inside a view or
 * structural callback. Use suppliers for reactive properties and callbacks for
 * input. All mutations belong on the client thread.
 */
public final class Ui {
    private Ui() {}
    public static ColorPicker colorPicker(Signal<Integer> value) { return new ColorPicker(value); }
    public static Node colorWell(Signal<Integer> value) { return ColorPicker.well(value); }
    public static ShortcutRecorder shortcutRecorder(Signal<ShortcutRecorder.Shortcut> value) {
        return new ShortcutRecorder(value);
    }
    public static Node link(String label, Runnable follow) {
        return button(() -> Component.literal(label).withStyle(net.minecraft.ChatFormatting.UNDERLINE))
                .style(S.background(0), S.padding(1)).onClick(follow);
    }
    public static Node avatar(String name, ResourceLocation texture, int size) {
        if (size <= 0) throw new IllegalArgumentException("Invalid avatar size");
        String trimmed = name.strip();
        String initial = trimmed.isEmpty() ? "?" : Character.toString(trimmed.codePointAt(0));
        return zStack().themedStyle(t -> S.of(S.size(size,size), S.background(t.accent()),
                S.textColor(t.accentText()), S.radius(size/2f), S.clip(true)))
                .role(Semantics.Role.IMAGE).label(Component.literal(name)).children(() -> {
                    if (texture == null) text(initial);
                    else image(() -> texture,size,size).style(S.size(size,size));
                });
    }
    public static Node avatar(String name, int size) { return avatar(name,null,size); }
    public static TextArea textArea(Signal<String> text) { return new TextArea(text); }
    public static EditableText editableText(Signal<String> text) { return new EditableText(text); }
    public static Text richText(Supplier<Component> spans) { return text(spans); }
    public static Form form(Runnable content) { return new Form(content); }
    public static Field field(String name, Runnable content) { return Form.field(name,content); }
    public static NumberField numberInput(Signal<Double> value, double min, double max, double step) {
        return new NumberField(() -> java.math.BigDecimal.valueOf(value.get()).toPlainString(), n -> value.set(n.doubleValue()),
                java.math.BigDecimal.valueOf(min), java.math.BigDecimal.valueOf(max), java.math.BigDecimal.valueOf(step),false);
    }
    public static NumberField decimalInput(Signal<String> value, String min, String max, String step) {
        return new NumberField(value::get, n -> value.set(n.toPlainString()),
                min.isEmpty() ? null : new java.math.BigDecimal(min),
                max.isEmpty() ? null : new java.math.BigDecimal(max), new java.math.BigDecimal(step),true);
    }
    public static Node stepper(Signal<Double> value, double min, double max, double step) {
        NumberField field = numberInput(value,min,max,step);
        field.input().hidden(true);
        field.children().stream().filter(n -> n instanceof Button).forEach(n -> n.tabStop(true));
        return field;
    }
    public static Suggestions combobox(Signal<String> value, Supplier<List<String>> options) {
        return new Suggestions(value,options,true,null);
    }
    public static Suggestions autocomplete(Signal<String> value, Supplier<List<String>> options) {
        return new Suggestions(value,options,false,null);
    }
    public static Suggestions tokenField(Signal<List<String>> value, Supplier<List<String>> options) {
        return new Suggestions(new Signal<>(""),options,false,value);
    }
    public static MultiSelect multiSelect(Signal<List<String>> selected,Supplier<List<String>> options) {
        return new MultiSelect(selected,options);
    }
    public static Node selectNamed(Signal<String> selected,List<String> options,Function<String,String> name) {
        return selectNamed(selected,() -> options,name);
    }
    public static Node selectNamed(Signal<String> selected,Supplier<List<String>> options,Function<String,String> name) {
        return Choices.selectNamed(selected,options,name);
    }
    public static <T,K> VirtualList<DataViews.Branch<T,K>,K> tree(Supplier<List<T>> roots,
            Function<T,K> key, Function<T,List<T>> children, Signal<java.util.Set<K>> expanded, Consumer<T> render) {
        return DataViews.tree(roots,key,children,expanded,render);
    }
    public static <T,K> DataViews.Table<T,K> table(Supplier<List<T>> data, Function<T,K> key,
            List<DataViews.Column<T>> columns) {
        return new DataViews.Table<>(data,key,t -> List.of(),new Signal<>(java.util.Set.of()),columns);
    }
    public static <T,K> DataViews.Table<T,K> outlineTable(Supplier<List<T>> roots, Function<T,K> key,
            Function<T,List<T>> children, Signal<java.util.Set<K>> expanded, List<DataViews.Column<T>> columns) {
        return new DataViews.Table<>(roots,key,children,expanded,columns);
    }
    public static Split split(Signal<Float> size, Runnable first, Runnable second) {
        return new Split(size,false,false,first,second);
    }
    public static Split splitVertical(Signal<Float> size, Runnable first, Runnable second) {
        return new Split(size,true,false,first,second);
    }
    public static Split splitPercent(Signal<Float> ratio, Runnable first, Runnable second) {
        return new Split(ratio,false,true,first,second);
    }
    public static Split splitVerticalPercent(Signal<Float> ratio, Runnable first, Runnable second) {
        return new Split(ratio,true,true,first,second);
    }
    public static Node toolbar(Runnable content) {
        return row().themedStyle(t -> S.of(S.align(Align.CENTER), S.gap(t.spacing()), S.padding(t.spacing()),
                S.background(t.surface()))).focusGroup(Node.Orientation.HORIZONTAL).children(content);
    }
    public static Node breadcrumbs(List<String> path, IntConsumer choose) {
        return row().style(S.align(Align.CENTER),S.gap(3)).children(() -> {
            for (int i=0;i<path.size();i++) {
                int index = i;
                if (i>0) text("›");
                if (i+1 == path.size()) text(path.get(i)).current(Node.Current.PAGE);
                else button(path.get(i)).onClick(() -> choose.accept(index));
            }
        });
    }
    public static Node buttonBase() {
        return row().baseStyle(S.align(Align.CENTER)).focusable(true).role(Semantics.Role.BUTTON).labelFromChildren();
    }
    public static Checkbox checkboxBase(Signal<Boolean> checked) { return new Checkbox(checked,null); }
    public static Checkbox checkboxStateBase(Signal<Checkbox.CheckState> state) { return Checkbox.state(state,null); }
    public static Node toggleBase(Signal<Boolean> on) {
        Node node=buttonBase().checked(on::get);
        return node.onClick(() -> { on.set(!on.peek()); node.setChanged(); });
    }
    public static Node switchBase(Signal<Boolean> on) { return toggleBase(on).role(Semantics.Role.SWITCH); }
    public static <T> Node radioBase(Signal<T> selected,T value) {
        Node node=buttonBase().role(Semantics.Role.RADIO).checked(() -> java.util.Objects.equals(selected.get(),value));
        return node.onClick(() -> {
            if (!java.util.Objects.equals(selected.peek(),value)) { selected.set(value); node.setChanged(); }
        });
    }
    public static Slider sliderBase(Signal<Double> value,DoubleSupplier lo,DoubleSupplier hi,double step) {
        return sliderBase(value,lo.getAsDouble(),hi.getAsDouble(),step).range(lo,hi);
    }
    public static Slider sliderBase(Signal<Double> value,double lo,double hi) { return sliderBase(value,lo,hi,0); }
    public static Slider sliderBase(Signal<Double> value,double lo,double hi,double step) {
        return new Slider(value,null,lo,hi,step,true);
    }
    public static TextInput textInputBase(Signal<String> value) {
        TextInput input=new TextInput(value);
        input.themedStyle(null);
        return input;
    }
    public static TextArea textAreaBase(Signal<String> value) {
        TextArea input=new TextArea(value);
        input.themedStyle(null);
        return input;
    }
    public static Suggestions comboboxBase(Signal<String> value,Supplier<List<String>> options,BiConsumer<Node,String> item) {
        return new Suggestions(value,options,true,null,item);
    }
    public static Node collapsibleBase(Signal<Boolean> open,Consumer<Node> trigger,Runnable panel) {
        return column().children(() -> {
            Node button=buttonBase().disclosure().expanded(open::get).onClick(() -> open.update(v -> !v));
            trigger.accept(button);
            show(open::get,panel);
        });
    }
    public static Node accordionBase(Runnable content) {
        return column().accordionRoot().children(content);
    }
    public static void setTooltipStyle(Attr... attrs) { current().tooltipStyle(S.of(attrs)); }
    public static Node tooltipBase(Node anchor,Supplier<Component> text,Consumer<Container> render) {
        return anchor.tooltipBase(text,render);
    }
    public static Node menuBase(Signal<Boolean> open,Consumer<Menu> build) {
        return buttonBase().popoverMenuButton(open,Placement.DEFAULT,m -> { m.unstyled(); build.accept(m); });
    }
    public static Node contextMenuBase(Node target,Signal<Boolean> open,Consumer<Menu> build) {
        return target.contextMenu(open,m -> { m.unstyled(); build.accept(m); });
    }
    public static Node contextMenuBase(Node target,Consumer<Menu> build) {
        return target.contextMenu(m -> { m.unstyled(); build.accept(m); });
    }
    public static <T> Node selectBase(Signal<T> value,Supplier<List<T>> options,Function<T,String> label,Consumer<T> render) {
        return selectBaseOpen(value,newSignal(false),options,label,render);
    }
    public static <T> Node selectBaseOpen(Signal<T> value,Signal<Boolean> open,Supplier<List<T>> options,
                                         Function<T,String> label,Consumer<T> render) {
        return selectBaseOpen(value,open,options,label,(item,v) -> item.content(c -> render.accept(v)));
    }
    public static <T> Node selectBaseOpen(Signal<T> value,Signal<Boolean> open,Supplier<List<T>> options,
                                         Function<T,String> label,BiConsumer<Menu.Item,T> configure) {
        Node trigger=buttonBase();
        return trigger.popoverMenuButton(open,Placement.DEFAULT,m -> {
            m.unstyled().selectOptions();
            for (T item : options.get()) configure.accept(m.item(label.apply(item),() -> {
                if (!java.util.Objects.equals(value.peek(),item)) { value.set(item); trigger.setChanged(); }
            }).checked(() -> java.util.Objects.equals(item,value.get())),item);
        });
    }
    public static <T> Node selectBaseMultiple(Signal<List<T>> value,Supplier<List<T>> options,
                                             Function<T,String> label,Consumer<T> render) {
        Node trigger=buttonBase();
        return trigger.popoverMenuButton(m -> {
            m.unstyled().selectOptions();
            for (T item : options.get()) m.item(label.apply(item),() -> {
                var selected=new java.util.LinkedHashSet<>(value.peek());
                if (!selected.remove(item)) selected.add(item);
                var next=new java.util.ArrayList<T>();
                for (T v : untrack(options)) if (selected.remove(v)) next.add(v);
                next.addAll(selected);
                value.set(List.copyOf(next));
                trigger.setChanged();
            }).checked(() -> value.get().contains(item)).keepOpen().content(c -> render.accept(item));
        });
    }
    public static Node collapsible(String title, Signal<Boolean> open, Runnable content) {
        return column().children(() -> {
            button(() -> Component.literal((open.get() ? "− " : "+ ") + title)).label(Component.literal(title))
                    .disclosure().expanded(open::get).onClick(() -> open.update(v -> !v));
            show(open::get, content);
        });
    }
    public static Node accordion(Runnable content) {
        return column().style(S.gap(2)).accordionRoot().children(content);
    }
    public static Node accordionItem(String title, Signal<Boolean> open, Runnable content) {
        return collapsible(title,open,content);
    }
    public static Node sidebarSection(String title, Signal<Boolean> open, Runnable content) {
        return collapsible(title,open,content);
    }
    public static Container overlay(Runnable content) { return Layers.overlay(content); }
    public static void dialog(Signal<Boolean> open, Runnable content) { Layers.popup(null,open,content); }
    public static void popover(Node anchor, Signal<Boolean> open, Runnable content) {
        Layers.popup(java.util.Objects.requireNonNull(anchor),open,content);
    }
    public static void dialog(Signal<Boolean> open, Consumer<Container> content) {
        Layers.popup(null,open,Placement.DEFAULT,true,true,(back,panel) -> content.accept(panel));
    }
    public static void dialogBase(Signal<Boolean> open,BiConsumer<Container,Container> content) {
        Layers.popup(null,open,Placement.DEFAULT,false,true,content);
    }
    public static <T> void dialogFor(Signal<T> item,BiConsumer<T,Container> content) {
        Layers.dialogFor(item,content);
    }
    public static void popover(Node anchor,Signal<Boolean> open,Placement placement,Consumer<Container> content) {
        Layers.popup(java.util.Objects.requireNonNull(anchor),open,placement,true,true,(back,panel) -> content.accept(panel));
    }
    public static void popoverBase(Node anchor,Signal<Boolean> open,Placement placement,Consumer<Container> content) {
        Layers.popup(java.util.Objects.requireNonNull(anchor),open,placement,false,true,(back,panel) -> content.accept(panel));
    }
    public record AlertButton(Component label,boolean destructive,Runnable onClick) {
        public AlertButton(String label,boolean destructive,Runnable onClick) {
            this(Component.literal(label),destructive,onClick);
        }
    }
    public static void alertDialog(Signal<Boolean> open,String title,String message,Runnable confirm) {
        alertDialog(open,title,message,new AlertButton(Component.translatable("gui.cancel"),false,null),
                new AlertButton(Component.translatable("gui.ok"),false,confirm));
    }
    public static void alertDialog(Signal<Boolean> open,String title,String message,AlertButton... buttons) {
        alertDialog(open,() -> Component.literal(title),() -> Component.literal(message),buttons);
    }
    public static void alertDialog(Signal<Boolean> open,Supplier<Component> title,Supplier<Component> message,AlertButton... buttons) {
        Layers.popup(null,open,Placement.DEFAULT,true,false,(back,panel) -> {
            panel.label(title).description(message).style(S.maxWidth(420),S.clip(true));
            text(title);
            text(message).hidden(() -> message.get().getString().isEmpty());
            new AlertActions().children(() -> {
                int def = -1;
                for (int i=0;i<buttons.length;i++) if (!buttons[i].destructive()) def=i;
                if (def<0) panel.tabStop(false).focusRing(false).autoFocus();
                for (int i=0;i<buttons.length;i++) {
                    AlertButton spec = buttons[i];
                    Button action = new Button(spec::label,i==def);
                    action.baseStyle(S.clip(true));
                    if (spec.destructive()) action.style(() -> S.of(S.textColor(action.observeTheme().danger())));
                    if (i==def) action.autoFocus();
                    action.onClick(() -> {
                        open.set(false);
                        if (spec.onClick()!=null) spec.onClick().run();
                    });
                }
            });
        });
    }
    public static ToastViewport toastViewport() { return viewport(null); }
    public static ToastViewport toastViewportBase(Consumer<ToastViewport.Parts> render) {
        return viewport(java.util.Objects.requireNonNull(render));
    }
    public static void toast(String text) { toastViewport().show(text); }
    public static void toastAction(String text,String label,Runnable action) {
        toastViewport().show(Component.literal(text),8000,label,action);
    }
    public static String addToast(ToastViewport.Toast toast) { return toastViewport().add(toast); }
    public static void closeToast(String id) {
        ToastViewport v=current().toasts();
        if (v!=null) v.dismiss(id);
    }
    private static ToastViewport viewport(Consumer<ToastViewport.Parts> render) {
        UiRuntime rt=current();
        if (rt.toasts()!=null) return rt.toasts();
        ToastViewport[] ref = new ToastViewport[1];
        Container layer = overlay(() -> ref[0] = new ToastViewport(render));
        rt.toasts(ref[0]);
        layer.style(S.width(top.wxwind.minego.style.Length.FILL),
                S.height(top.wxwind.minego.style.Length.FILL), S.align(Align.END), S.padding(6));
        return ref[0];
    }
    public static <T,K> VirtualList<T,K> list(Supplier<? extends List<T>> data, Function<T,K> key, Consumer<T> row) {
        return new VirtualList<>(data, key, row);
    }
    public static <T,K> VirtualList<T,K> gridView(Supplier<? extends List<T>> data, Function<T,K> key, Consumer<T> cell) {
        return new VirtualList<T,K>(data, key, cell).cellSize(72, 56);
    }
    public static SearchField searchField(Signal<String> query) { return new SearchField(query); }
    public static Node select(Signal<String> value, List<String> options) { return select(value, () -> options); }
    public static Node select(Signal<String> value, Supplier<List<String>> options) { return Choices.select(value, options); }
    public static ChoiceBar segmented(Signal<Integer> index, String... labels) { return Choices.bar(index, Semantics.Role.RADIO, labels); }
    public static ChoiceBar tabsBase(Signal<Integer> index) { return new ChoiceBar(index,Semantics.Role.TAB).unstyled(); }
    public static ChoiceBar segmentedBase(Signal<Integer> index) { return new ChoiceBar(index,Semantics.Role.RADIO).unstyled(); }
    public static ChoiceBar tabs(Signal<Integer> index, String... labels) { return Choices.bar(index, Semantics.Role.TAB, labels); }
    public static Node tabPanels(Signal<Integer> index, Runnable... panels) {
        return dynamicOn(index::get, i -> { if (i >= 0 && i < panels.length) panels[i].run(); });
    }
    public static Sidebar sidebar(Signal<String> selected, Runnable content) { return new Sidebar(selected, content); }
    public static Node sidebarItem(String id, String label) { return Sidebar.item(id, label); }
    public static Meter progressBar(Supplier<? extends Number> value) { return meter(value, 0, 1); }
    public static Meter meter(Supplier<? extends Number> value, double lo, double hi) { return new Meter(value, lo, hi); }
    public static Node toggle(Signal<Boolean> value, String label) { return Choices.toggle(value, label, false); }
    public static Node switchButton(Signal<Boolean> value, String label) { return Choices.toggle(value, label, true); }
    public static Node toggleGroup(Runnable content) { return row().focusGroup(Node.Orientation.HORIZONTAL).children(content); }
    public static Node radioGroup(Runnable content) { return column().focusGroup(Node.Orientation.VERTICAL).children(content); }
    public static <T> Node radio(Signal<T> value, T option, String label) {
        Node radio = Choices.choice(label, () -> java.util.Objects.equals(value.get(), option),
                () -> value.set(option), Semantics.Role.RADIO);
        return radio.onFocus(on -> {
            if (on && radio.focusVisible() && !java.util.Objects.equals(value.peek(), option)) {
                value.set(option);
                radio.setChanged();
            }
        });
    }
    public static Node checkboxGroup(String label, Runnable content) { return fieldset(label, content); }
    public static Node rating(Signal<Integer> value, int max) { return Choices.rating(value, max); }
    public static Slider slider(Signal<Double> value, double lo, double hi) { return new Slider(value, null, lo, hi, 0); }
    public static Slider stepSlider(Signal<Double> value, double lo, double hi, double step) { return new Slider(value, null, lo, hi, step); }
    public static Slider rangeSlider(Signal<Double> a, Signal<Double> b, double lo, double hi, double step) {
        return new Slider(a, b, lo, hi, step);
    }
    public static Node fieldset(String name, Runnable content) {
        return column().themedStyle(t -> S.of(S.gap(t.spacing()), S.border(1,t.border()), S.padding(t.spacing())))
                .label(Component.literal(name)).children(() -> { text(name); content.run(); });
    }
    private static top.wxwind.minego.runtime.Owner owner() {
        top.wxwind.minego.runtime.Owner active = ReactiveAccess.ownerOr(null);
        UiRuntime runtime = UiRuntime.currentOrNull();
        if (active != null && (runtime == null || !runtime.owner().descendsFrom(active)))
            return active;
        if (runtime == null)
            throw new IllegalStateException(
                    "UI-owned values may only be created while building or handling a view");
        return runtime.owner();
    }
    public static Container box() {
        return new Container(Flow.BOX);
    }
    public static Node spacer() { return box().spacer(); }
    public static Node divider() {
        return box().alignSelf(Align.STRETCH).themedStyle(t ->
                S.of(S.minHeight(1), S.minWidth(1), S.background(t.border())))
                .semantics(new Semantics(Semantics.Role.SEPARATOR, null, null, false, false));
    }
    public static ZStack zStack() { return new ZStack(); }
    public static Icon icon(Icon.Glyph glyph) { return new Icon(() -> glyph); }
    public static Icon icon(Supplier<Icon.Glyph> source) { return new Icon(source); }
    public static Icon icon(Svg svg) { return icon(Icon.svg(svg)); }
    public static Icon icon(ResourceLocation svgResource) { return icon(Svg.load(svgResource)); }
    public static Icon icon(ResourceLocation mask, int resolution) { return icon(Icon.texture(mask, resolution)); }
    public static Theme theme() {
        Node parent = UiRuntime.current().parent();
        return parent == null ? Theme.light() : parent.theme();
    }
    public static Container themed(Theme theme) { return themed(() -> theme); }
    public static Container themed(Supplier<Theme> theme) {
        Container scope = column();
        scope.themeScope(theme).themedStyle(t -> S.of(S.background(t.background()), S.textColor(t.text()),
                S.fontSize(t.fontSize())));
        return scope;
    }
    public static Container row() {
        return new Container(Flow.ROW);
    }
    public static Container column() {
        return new Container(Flow.COLUMN);
    }
    public static Container grid() {
        return new Container(Flow.GRID);
    }
    public static Text text(String value) {
        return new Text(Component.literal(value));
    }
    public static Text text(Component value) {
        return new Text(value);
    }
    public static Text text(Supplier<Component> value) {
        return new Text(value);
    }
    public static Text textf(String format, Object... values) {
        return text(()
                            -> Component.literal(String.format(format,
                                    java.util.Arrays.stream(values)
                                            .map(v
                                                    -> v
                                                                    instanceof top.wxwind.minego
                                                                                       .reactive.Readable<?> r
                                                            ? r.get()
                                                            : v)
                                            .toArray())));
    }
    public static Image image(Supplier<Svg> svg) { return new Image(svg); }
    public static Image image(Svg svg) { return new Image(svg); }
    public static Image image(Supplier<ResourceLocation> value, int textureWidth, int textureHeight) {
        return new Image(value, textureWidth, textureHeight);
    }
    public static Button button(String value) {
        return new Button(() -> Component.literal(value), false);
    }
    public static Button button(Supplier<Component> value) {
        return new Button(value, false);
    }
    public static Button primaryButton(String value) {
        return new Button(() -> Component.literal(value), true);
    }
    public static Canvas canvas(Canvas.Painter painter) {
        return new Canvas(painter);
    }
    public static ScrollView scrollView() {
        return new ScrollView();
    }
    public static TextInput textInput(Signal<String> value) {
        return new TextInput(value);
    }
    public static Badge badge(Supplier<Component> value) {
        return new Badge(value);
    }
    public static Checkbox checkboxState(Signal<Checkbox.CheckState> state,String label) {
        return Checkbox.state(state,label);
    }
    public static Checkbox checkbox(Signal<Boolean> value, String label) {
        return new Checkbox(value, label);
    }
    public static Spinner spinner() {
        return new Spinner();
    }
    public static ShowNode show(Supplier<Boolean> condition, Runnable yes, Runnable no) {
        return new ShowNode(condition, yes, no);
    }
    public static ShowNode show(Supplier<Boolean> condition, Runnable yes) {
        return show(condition, yes, null);
    }
    /** First occurrence per key wins. Equal items retain their nodes when reordered. */
    public static <T, K> ForNode<T, K> forEach(
            Supplier<? extends List<T>> source, Function<T, K> key, Consumer<T> row) {
        return new ForNode<>(source, key, row);
    }
    /** Replace on key change. Reads in the renderer do not become key dependencies. */
    public static <T> DynamicNode<T> dynamicOn(Supplier<T> key, Consumer<T> renderer) {
        return new DynamicNode<>(key, renderer);
    }
    /** Rebuild on tracked reads in the renderer, keeping the last successful tree on failure. */
    public static DynamicTrackedNode dynamic(Runnable renderer) {
        return new DynamicTrackedNode(renderer);
    }
    public static Signal<Integer> newSignal(int value) {
        return new Signal<>(value);
    }
    public static <T> Signal<T> newSignal(T value) {
        return new Signal<>(value);
    }
    public static <T> Signal<T> newSignal(T value, BiPredicate<T, T> equality) {
        return new Signal<>(value, equality);
    }
    public static <T> Memo<T> newMemo(Supplier<T> derive) {
        return new Memo<>(owner(), derive, null);
    }
    public static <T> Memo<T> newMemo(Supplier<T> derive, BiPredicate<T, T> equality) {
        return new Memo<>(owner(), derive, equality);
    }
    public static Effect effect(Runnable action) {
        return new Effect(owner(), action);
    }
    /** Apply immediately with a null previous value, then on distinct changes only. */
    public static <T> Watch<T> watch(Supplier<T> read, BiConsumer<T, T> apply) {
        return new Watch<>(owner(), read, apply, true);
    }
    public static <K> Selector<K> newSelector(top.wxwind.minego.reactive.Readable<K> value) {
        return new Selector<>(owner(), value);
    }
    public static <T> T untrack(Supplier<T> value) {
        return top.wxwind.minego.reactive.ReactiveAccess.untrack(value);
    }
    public static void flush() {
        Scheduler.current().flush();
    }
    /** Close resources with the current branch, keyed row, effect run, or view. */
    public static void onCleanup(Runnable cleanup) {
        owner().cleanup(cleanup);
    }
    public static Attr animate(Transition value) {
        return S.animate(value);
    }
    public static AnimatedFloat newAnimated(float value, Animation animation) {
        AnimatedFloat result = new AnimatedFloat(value, animation);
        owner().own(result);
        return result;
    }
    public static FrameLoop onFrame(Predicate<Frame> callback) {
        FrameLoop loop = AnimationEngine.current().onFrame(callback);
        owner().own(loop);
        return loop;
    }
    public static Keyframes keyframes(List<Keyframe> frames,Keyframes.Options options) {
        return owner().own(new Keyframes(frames,options));
    }
    public static Keyframes keyframes(List<Keyframe> frames,int repeat,boolean alternate,long delayNanos,boolean nonMotion) {
        return owner().own(new Keyframes(frames,repeat,alternate,delayNanos,nonMotion));
    }
    public static Keyframes keyframes(List<Keyframe> frames, boolean repeat, boolean alternate) {
        Keyframes value = new Keyframes(frames, repeat, alternate);
        owner().own(value);
        return value;
    }
    public static AnimatedColor newAnimatedColor(int argb,Animation animation) {
        return owner().own(new AnimatedColor(argb,animation));
    }
    public static AnimatedColor animateColorTo(Supplier<Integer> target,Animation animation) {
        AnimatedColor color=newAnimatedColor(untrack(target),animation);
        new Binding<>(owner(),target,color::set);
        return color;
    }
    public static float project(float value,float velocity) { return value+.499f*velocity; }
    public static float rubberband(float value,float low,float high,float dimension) {
        float edge=Math.clamp(value,low,high);
        if (dimension<=0 || value==edge) return edge;
        float over=value-edge;
        return edge+Math.copySign((1-1/(Math.abs(over)*.55f/dimension+1))*dimension,over);
    }
    public static Timeline newTimeline(boolean paused,boolean nonMotion) {
        Timeline timeline=newTimeline();
        if (paused) timeline.pause();
        return timeline.nonMotion(nonMotion);
    }
    public static Timeline newTimeline() {
        Timeline value = new Timeline();
        owner().own(value);
        return value;
    }
    public static void motionPreference(MotionPreference value) {
        UiRuntime.current().motionPreference(value);
    }
    public static void blur() { current().blur(); }
    public static UiRuntime current() {
        return UiRuntime.current();
    }
}
