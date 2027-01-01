package top.wxwind.minego.widget;

import java.util.*;
import net.minecraft.network.chat.Component;
import java.util.function.*;

import top.wxwind.minego.Ui;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.reactive.Binding;
import top.wxwind.minego.reactive.Memo;
import top.wxwind.minego.style.S;

/** Free input, constrained selection and removable tokens share the same suggestion list. */
public final class Suggestions extends Container {
    private final Signal<String> query;
    private final Signal<Boolean> open = new Signal<>(false);
    private final Signal<Integer> index = new Signal<>(0);
    private final Supplier<List<String>> options;
    private final Signal<List<String>> tokens;
    private final Signal<String> selection;
    private TextInput input;
    private final Memo<List<String>> filtered;
    private final Memo<Optional<String>> highlight;
    private final Signal<Boolean> typed = new Signal<>(false);
    private final Signal<Boolean> inline = new Signal<>(false);
    private final Signal<Boolean> external = new Signal<>(false);
    private final Signal<Runnable> empty = new Signal<>(null);
    private boolean openOnClick;
    public Suggestions(Signal<String> value, Supplier<List<String>> options, boolean constrained,
                       Signal<List<String>> tokens) {
        this(value,options,constrained,tokens,null);
    }
    public Suggestions(Signal<String> value,Supplier<List<String>> options,boolean constrained,
                       Signal<List<String>> tokens,BiConsumer<Node,String> renderer) {
        super(Flow.COLUMN);
        this.options = options;
        this.tokens = tokens;
        selection = constrained ? value : null;
        query = constrained ? new Signal<>(value.peek()) : value;
        openOnClick = constrained;
        filtered = Ui.newMemo(this::matching);
        highlight = Ui.newMemo(this::currentHighlight);
        children(() -> {
            if (tokens != null) Ui.forEach(tokens::get, s -> s, token ->
                    Ui.button(token+" ×").keepFocus().onClick(() -> remove(token)));
            input = renderer==null ? Ui.textInput(query) : Ui.textInputBase(query);
            input.expanded(() -> open() && (!matches().isEmpty() || empty.get()!=null)).onChange(() -> {
                suggest();
                if (!constrained && tokens == null) setChanged();
            }).onKey(this::handle).onFocus(on -> {
                if (!on) close();
                else if (constrained) input.setTextSelection(0,Integer.MAX_VALUE);
            }).onPress(on -> { if (on && openOnClick) setOpen(true); });
            Ui.show(this::open, () -> {
                Ui.show(() -> matches().isEmpty() && empty.get()!=null, () -> empty.peek().run());
                Ui.scrollView().style(S.maxHeight(144)).children(() -> Ui.forEach(this::matches,s -> s,item -> {
                    Node option = (renderer==null ? Ui.button(item) : Ui.buttonBase().label(Component.literal(item))).keepFocus().tabStop(false).onClick(() -> accept(item));
                    Supplier<Boolean> selected = () -> highlighted().filter(item::equals).isPresent();
                    option.selected(selected);
                    if (renderer!=null) option.children(() -> renderer.accept(option,item));
                    new Binding<>(option.owner(), selected, active -> {
                        if (active) {
                            input.activeDescendant(option);
                            option.scrollIntoView(null,true);
                        } else if (input.activeDescendant()==option) input.activeDescendant(null);
                    });
                }));
            });
        });
        if (constrained) new Binding<>(owner(),value::get,s -> {
            if (!input.focused() || !typed.peek()) query.set(s);
        });
        if (tokens != null) new Binding<>(owner(),query::get,s -> {
            if (!s.contains(",")) return;
            String[] parts = s.split(",",-1);
            for (int i=0;i<parts.length-1;i++) add(parts[i].strip());
            query.set(parts[parts.length-1]);
        });
    }
    @Override public void focus(boolean preventScroll) { input.focus(preventScroll); }
    @Override public Suggestions autoFocus(boolean preventScroll) { input.autoFocus(preventScroll); return this; }
    @Override public Suggestions label(Component name) { input.label(name); return this; }
    @Override public Suggestions label(Supplier<Component> name) { input.label(name); return this; }
    public TextInput input() { return input; }
    public Suggestions placeholder(Component hint) { input.placeholder(hint); return this; }
    public Suggestions placeholder(Supplier<Component> hint) { input.placeholder(hint); return this; }
    public Suggestions openOnClick(boolean enabled) { openOnClick = enabled; return this; }
    public Suggestions inline(boolean enabled) { inline.set(enabled); return this; }
    public Suggestions empty(Runnable content) { empty.set(content); return this; }
    public Suggestions query(Signal<String> source) {
        if (tokens == null || external.peek()) throw new IllegalStateException("Expected an unbound token field");
        external.set(true);
        new Binding<>(owner(),source::get,query::set);
        new Binding<>(owner(),query::get,source::set);
        return this;
    }
    public boolean open() { return inline.get() || open.get(); }
    public boolean filtering() { return typed.get(); }
    public String filter() { return filtering() ? query.get() : ""; }
    public Optional<String> highlighted() { return highlight.get(); }
    private Optional<String> currentHighlight() {
        int i = index.get();
        if (!open() || i<0) return Optional.empty();
        List<String> values = matches();
        return i<values.size() ? Optional.of(values.get(i)) : Optional.empty();
    }
    public void setOpen(boolean value) {
        if (!value) { close(); return; }
        typed.set(false);
        index.set(selection == null ? -1 : Math.max(0,Ui.untrack(this::matches).indexOf(selection.peek())));
        open.set(true);
    }
    public void suggest() {
        typed.set(true);
        index.set(selection == null ? -1 : 0);
        open.set(selection != null || !query.peek().isBlank() || openOnClick);
    }
    public void close() {
        input.activeDescendant(null);
        open.set(false);
        typed.set(false);
        index.set(-1);
        if (selection != null) query.set(selection.peek());
    }
    private List<String> matches() { return filtered.get(); }
    private List<String> matching() {
        String term = filter().strip().toLowerCase(Locale.ROOT);
        if (term.isEmpty() && selection == null && !openOnClick && !inline.get()) return List.of();
        Set<String> unique = new LinkedHashSet<>(options.get());
        if (tokens != null) unique.removeAll(tokens.get());
        if (external.get()) return List.copyOf(unique);
        List<String> first = new ArrayList<>(), rest = new ArrayList<>();
        for (String s : unique) {
            String candidate = s.toLowerCase(Locale.ROOT);
            if (tokens == null && selection == null && !term.isEmpty() && candidate.equals(term)) continue;
            if (candidate.startsWith(term)) first.add(s);
            else if (candidate.contains(term)) rest.add(s);
        }
        first.addAll(rest);
        return first;
    }
    private boolean handle(KeyEvent e) {
        if (e.modifiers()!=0) return false;
        if (e.key()==259 && tokens!=null && query.peek().isEmpty()) {
            if (!tokens.peek().isEmpty()) remove(tokens.peek().getLast());
            return true;
        }
        if (e.key()==256 && open.peek() && !inline.peek()) { close(); return true; }
        if (e.key()==264 || e.key()==265) {
            int count = Ui.untrack(this::matches).size();
            if (count == 0) return false;
            int i = open.peek() || inline.peek() ? index.peek() : -1;
            index.set(i < 0 ? (e.key()==264 ? 0 : count-1) : Math.floorMod(i+(e.key()==264?1:-1),count));
            open.set(true);
            return true;
        }
        if (e.key()!=257 && e.key()!=335) return false;
        Optional<String> choice = Ui.untrack(this::highlighted);
        if (choice.isPresent()) accept(choice.get());
        else if (tokens!=null && !query.peek().isBlank()) accept(query.peek().strip());
        else return false;
        return true;
    }
    private void remove(String s) {
        tokens.update(old -> old.stream().filter(t -> !t.equals(s)).toList());
        setChanged();
    }
    private void add(String s) {
        if (s.isEmpty() || tokens.peek().contains(s)) return;
        List<String> next = new ArrayList<>(tokens.peek());
        next.add(s);
        tokens.set(List.copyOf(next));
        setChanged();
    }
    private void accept(String s) {
        if (tokens != null) {
            add(s);
            query.set("");
        } else {
            Signal<String> destination = selection == null ? query : selection;
            if (!Objects.equals(destination.peek(),s)) { destination.set(s); setChanged(); }
        }
        close();
        input.focus(true);
    }
}
