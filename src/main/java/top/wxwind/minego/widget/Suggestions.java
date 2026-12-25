package top.wxwind.minego.widget;

import java.util.*;
import java.util.function.*;

import top.wxwind.minego.Ui;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.reactive.Binding;

/** Free input, constrained selection and removable tokens share the same suggestion list. */
public final class Suggestions extends Container {
    private final Signal<String> query;
    private final Signal<Boolean> open = new Signal<>(false);
    private final Signal<Integer> index = new Signal<>(0);
    private final Supplier<List<String>> options;
    private final Signal<List<String>> tokens;
    private final Signal<String> selection;
    private TextInput input;
    public Suggestions(Signal<String> value, Supplier<List<String>> options, boolean constrained,
                       Signal<List<String>> tokens) {
        super(Flow.COLUMN);
        this.options = options;
        this.tokens = tokens;
        selection = constrained ? value : null;
        query = constrained ? new Signal<>(value.peek()) : value;
        if (constrained) new Binding<>(owner(),value::get,query::set);
        children(() -> {
            if (tokens != null) Ui.forEach(tokens::get, s -> s, token ->
                    Ui.button(token+" ×").onClick(() -> {
                        tokens.update(old -> old.stream().filter(t -> !t.equals(token)).toList());
                        setChanged();
                    }));
            input = Ui.textInput(query);
            input.onChange(() -> {
                index.set(0);
                open.set(!query.peek().isBlank() || constrained);
                if (!constrained && tokens == null) setChanged();
            }).onKey(this::handle).onFocus(on -> {
                if (!on) {
                    open.set(false);
                    if (constrained) query.set(selection.peek());
                }
            });
            if (constrained) input.onPress(on -> { if (on) open.set(true); });
            Ui.show(open::get, () -> Ui.forEach(this::matches,s -> s, item ->
                    Ui.button(item).keepFocus().tabStop(false)
                            .selected(() -> matches().indexOf(item) == index.get())
                            .onClick(() -> accept(item))));
        });
    }
    public TextInput input() { return input; }
    private List<String> matches() {
        String q = query.get().toLowerCase(Locale.ROOT);
        if (selection != null && Objects.equals(query.get(),selection.get())) q = "";
        String term = q;
        return options.get().stream().distinct().filter(s -> tokens == null || !tokens.get().contains(s))
                .filter(s -> s.toLowerCase(Locale.ROOT).contains(term)).limit(8).toList();
    }
    private boolean handle(KeyEvent e) {
        if (e.key() == 256 && open.peek()) { open.set(false); return true; }
        if (e.key() != 264 && e.key() != 265 && e.key() != 257 && e.key() != 335) return false;
        List<String> values = Ui.untrack(this::matches);
        if (e.key() == 264 || e.key() == 265) {
            if (!values.isEmpty()) {
                index.set(!open.peek() ? 0 : Math.floorMod(index.peek()+(e.key()==264?1:-1),values.size()));
                open.set(true);
            }
            return true;
        }
        if (open.peek() && !values.isEmpty()) accept(values.get(Math.min(index.peek(),values.size()-1)));
        else if (tokens != null && !query.peek().isBlank()) accept(query.peek().trim());
        else return false;
        return true;
    }
    private void accept(String s) {
        if (tokens != null) {
            if (!tokens.peek().contains(s)) {
                List<String> next = new ArrayList<>(tokens.peek());
                next.add(s);
                tokens.set(List.copyOf(next));
                setChanged();
            }
            query.set("");
        } else {
            Signal<String> destination = selection == null ? query : selection;
            if (!Objects.equals(destination.peek(),s)) { destination.set(s); setChanged(); }
            query.set(s);
        }
        open.set(false);
        input.focus(true);
    }
}
