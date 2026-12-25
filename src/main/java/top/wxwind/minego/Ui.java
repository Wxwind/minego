package top.wxwind.minego;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.motion.*;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.*;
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
                S.textColor(t.onAccent()), S.radius(size/2f), S.clip(true)))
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
    public static Node field(String name, Runnable content) { return Form.field(name,content); }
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
    public static Node multiSelect(Signal<List<String>> value, Supplier<List<String>> options) {
        return forEach(options, s -> s, s -> Choices.choice(s, () -> value.get().contains(s), () -> {
            java.util.ArrayList<String> items = new java.util.ArrayList<>(value.peek());
            if (!items.remove(s)) items.add(s);
            value.set(List.copyOf(items));
        }, Semantics.Role.CHECKBOX));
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
    public static Node collapsible(String title, Signal<Boolean> open, Runnable content) {
        return column().children(() -> {
            button(() -> Component.literal((open.get() ? "− " : "+ ") + title)).label(Component.literal(title))
                    .expanded(open::get).onClick(() -> open.update(v -> !v));
            show(open::get, content);
        });
    }
    public static Node accordion(Runnable content) {
        return column().style(S.gap(2)).focusGroup(Node.Orientation.VERTICAL).children(content);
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
    public static void alertDialog(Signal<Boolean> open, String title, String message, Runnable confirm) {
        dialog(open, () -> {
            text(title); text(message);
            row().style(S.gap(4)).children(() -> {
                button(() -> Component.translatable("gui.cancel")).onClick(() -> open.set(false));
                button(() -> Component.translatable("gui.ok")).onClick(() -> { open.set(false); confirm.run(); });
            });
        });
    }
    public static ToastViewport toastViewport() {
        ToastViewport[] ref = new ToastViewport[1];
        Container layer = overlay(() -> ref[0] = new ToastViewport());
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
    public static Node segmented(Signal<Integer> index, String... labels) { return Choices.bar(index, Semantics.Role.RADIO, labels); }
    public static Node tabs(Signal<Integer> index, String... labels) { return Choices.bar(index, Semantics.Role.TAB, labels); }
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
    public static Icon icon(ResourceLocation mask, int resolution) { return icon(Icon.texture(mask, resolution)); }
    public static Theme theme() {
        Node parent = UiRuntime.current().parent();
        return parent == null ? Theme.LIGHT : parent.theme();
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
    /** Opt-in validation for callers which require unique keys before mounting any rows. */
    public static <T,K> ForNode<T,K> forEachStrict(Supplier<? extends List<T>> source,
            Function<T,K> key, Consumer<T> row) {
        return new ForNode<>(source,key,row,true);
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
    public static Keyframes keyframes(List<Keyframe> frames, boolean repeat, boolean alternate) {
        Keyframes value = new Keyframes(frames, repeat, alternate);
        owner().own(value);
        return value;
    }
    public static Timeline newTimeline() {
        Timeline value = new Timeline();
        owner().own(value);
        return value;
    }
    public static void motionPreference(MotionPreference value) {
        UiRuntime.current().motionPreference(value);
    }
    public static UiRuntime current() {
        return UiRuntime.current();
    }
}
