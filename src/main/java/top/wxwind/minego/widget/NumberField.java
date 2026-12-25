package top.wxwind.minego.widget;

import java.util.function.*;

import top.wxwind.minego.Ui;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.reactive.Binding;
import top.wxwind.minego.style.*;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** A draft may be incomplete. Enter or blur commits, Escape restores the last value. */
public final class NumberField extends Container {
    private final BigDecimal min,max,step;
    private final Supplier<String> read;
    private final Consumer<BigDecimal> write;
    private final Signal<String> draft = new Signal<>("");
    private final boolean fixed;
    private TextInput input;

    public NumberField(Supplier<String> read, Consumer<BigDecimal> write, BigDecimal min,
                       BigDecimal max, BigDecimal step, boolean fixed) {
        super(Flow.ROW);
        if ((min != null && max != null && min.compareTo(max)>0) || step.signum()<=0)
            throw new IllegalArgumentException("Invalid number range");
        this.read=read; this.write=write; this.min=min; this.max=max; this.step=step; this.fixed=fixed;
        new Binding<>(owner(),read, s -> draft.set(display(s)));
        children(() -> {
            input = Ui.textInput(draft);
            input.style(S.width(72)).invalid(() -> !draft.get().isEmpty() && parse(draft.get()) == null)
                    .onKey(e -> {
                        switch (e.key()) {
                            case 257,335 -> commit(0);
                            case 256 -> draft.set(display(Ui.untrack(read)));
                            case 265 -> commit(1);
                            case 264 -> commit(-1);
                            default -> { return false; }
                        }
                        return true;
                    }).onFocus(on -> { if (!on) commit(0); });
            Ui.button("−").keepFocus().tabStop(false).disabled(() -> at(min)).onClick(() -> commit(-1));
            Ui.button("+").keepFocus().tabStop(false).disabled(() -> at(max)).onClick(() -> commit(1));
        });
    }
    public TextInput input() { return input; }

    private boolean at(BigDecimal limit) {
        BigDecimal n = parse(draft.get());
        return limit != null && n != null && n.compareTo(limit)==0;
    }
    private BigDecimal parse(String s) {
        if (s.length()>128 || !s.matches("[+-]?(?:[0-9]+(?:[.][0-9]*)?|[.][0-9]+)")) return null;
        BigDecimal n = new BigDecimal(s);
        if (min!=null && n.compareTo(min)<0 || max!=null && n.compareTo(max)>0) return null;
        if (!fixed) return n;
        try { return n.setScale(step.scale(), RoundingMode.UNNECESSARY); }
        catch (ArithmeticException ex) { return null; }
    }
    private String display(String s) {
        BigDecimal n = parse(s);
        return n==null ? s : fixed ? n.toPlainString() : n.stripTrailingZeros().toPlainString();
    }
    private void commit(int delta) {
        BigDecimal n = parse(draft.peek());
        BigDecimal previous = parse(Ui.untrack(read));
        if (n==null) {
            if (delta==0) return;
            n = previous==null ? BigDecimal.ZERO : previous;
        }
        BigDecimal next = n.add(step.multiply(BigDecimal.valueOf(delta)));
        if (min!=null) next = next.max(min);
        if (max!=null) next = next.min(max);
        if (previous==null || next.compareTo(previous)!=0) { write.accept(next); setChanged(); }
        draft.set(display(next.toPlainString()));
    }
}
