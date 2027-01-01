package top.wxwind.minego.widget;

import java.util.function.*;
import net.minecraft.network.chat.Component;

import top.wxwind.minego.Ui;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.reactive.Binding;
import top.wxwind.minego.style.*;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** A draft may be incomplete. Valid edits update the model immediately without replacing the draft. */
public final class NumberField extends Container {
    private final BigDecimal min,max,step;
    private final Supplier<String> read;
    private final Consumer<BigDecimal> write;
    private final Signal<String> draft = new Signal<>("");
    private final boolean fixed;
    private TextInput input;
    private boolean keep;
    private String shown;
    private final int scale;

    public NumberField keepPrecision(boolean value) {
        if (fixed) throw new IllegalStateException("DecimalInput always uses exact precision");
        keep = value;
        restore();
        return this;
    }

    public NumberField(Supplier<String> read, Consumer<BigDecimal> write, BigDecimal min,
                       BigDecimal max, BigDecimal step, boolean fixed) {
        super(Flow.ROW);
        if ((min != null && max != null && min.compareTo(max)>0) || step.signum()<=0)
            throw new IllegalArgumentException("Invalid number range");
        this.read=read; this.write=write; this.min=min; this.max=max; this.step=step; this.fixed=fixed;
        scale = fixed ? Math.max(0,step.scale()) : Math.max(0,step.stripTrailingZeros().scale());
        if (fixed) {
            if (min != null) min.setScale(scale, RoundingMode.UNNECESSARY);
            if (max != null) max.setScale(scale, RoundingMode.UNNECESSARY);
        }
        new Binding<>(owner(),read, s -> {
            if (!s.equals(shown)) draft.set(display(shown = s));
        });
        children(() -> {
            input = Ui.textInput(draft);
            if (fixed) input.validateWith(this::decimalError);
            input.style(S.width(72)).step(step.doubleValue()).onChange(this::typed)
                    .onKey(e -> {
                        if (e.modifiers() != 0) return false;
                        switch (e.key()) {
                            case 257,335 -> { finish(); return false; }
                            case 256 -> restore();
                            case 265 -> commit(1);
                            case 264 -> commit(-1);
                            default -> { return false; }
                        }
                        return true;
                    }).onFocus(on -> { if (!on) finish(); });
            Ui.button("−").keepFocus().tabStop(false).disabled(() -> at(min,-1)).onClick(() -> commit(-1));
            Ui.button("+").keepFocus().tabStop(false).disabled(() -> at(max,1)).onClick(() -> commit(1));
        });
    }
    public TextInput input() { return input; }

    private void restore() { draft.set(display(Ui.untrack(read))); }
    private void finish() {
        if (!fixed || draft.peek().isBlank() || parse(draft.peek()) != null) restore();
    }
    private boolean at(BigDecimal limit,int delta) {
        BigDecimal n = parse(read.get());
        return limit != null && n != null && fit(n.add(step.multiply(BigDecimal.valueOf(delta)))).compareTo(n)==0;
    }
    private static final java.util.regex.Pattern DECIMAL = java.util.regex.Pattern.compile(
            "[+-]?(?:(?:[0-9]+|[0-9]{1,3}(?:,[0-9]{3})+)(?:[.][0-9]*)?|[.][0-9]+)");
    private BigDecimal decimal(String s) {
        if (!DECIMAL.matcher(s).matches()) throw new NumberFormatException();
        return new BigDecimal(s.replace(",", "")).setScale(scale, RoundingMode.UNNECESSARY);
    }
    private Component decimalError() {
        String s = draft.get().strip();
        if (s.isEmpty()) return null;
        try {
            BigDecimal n = decimal(s);
            if (min!=null && n.compareTo(min)<0)
                return Component.translatable("ui.minego_ui.decimal.min",min.setScale(scale).toPlainString());
            if (max!=null && n.compareTo(max)>0)
                return Component.translatable("ui.minego_ui.decimal.max",max.setScale(scale).toPlainString());
            return null;
        } catch (NumberFormatException ex) {
            return Component.translatable("ui.minego_ui.decimal.invalid");
        } catch (ArithmeticException ex) {
            return Component.translatable("ui.minego_ui.decimal.precision",scale);
        }
    }
    private BigDecimal parse(String raw) {
        String s = raw.strip();
        try {
            BigDecimal n = fixed ? decimal(s) : BigDecimal.valueOf(Double.parseDouble(s));
            if (min!=null && n.compareTo(min)<0 || max!=null && n.compareTo(max)>0) return null;
            return n;
        } catch (ArithmeticException | NumberFormatException ex) { return null; }
    }
    private BigDecimal fit(BigDecimal n) {
        if (min!=null) n = n.max(min);
        if (max!=null) n = n.min(max);
        if (keep) return n;
        n = n.setScale(scale,RoundingMode.HALF_UP);
        if (max!=null && n.compareTo(max)>0) n = max.setScale(scale,RoundingMode.FLOOR);
        if (min!=null && n.compareTo(min)<0) n = min.setScale(scale,RoundingMode.CEILING);
        return n;
    }
    private String display(String s) {
        BigDecimal n = fixed ? parse(s) : new BigDecimal(s);
        if (n == null) return s;
        int places = keep ? Math.max(scale,n.stripTrailingZeros().scale()) : scale;
        return n.setScale(places,RoundingMode.HALF_EVEN).toPlainString();
    }
    private void typed() {
        BigDecimal n = parse(draft.peek());
        if (n != null) apply(fit(n));
    }
    private void apply(BigDecimal next) {
        BigDecimal previous = parse(Ui.untrack(read));
        if (previous != null && next.compareTo(previous)==0) return;
        shown = fixed ? next.toPlainString() : BigDecimal.valueOf(next.doubleValue()).toPlainString();
        write.accept(next);
        setChanged();
    }
    private void commit(int delta) {
        BigDecimal n = parse(Ui.untrack(read));
        if (n == null) n = BigDecimal.ZERO;
        apply(fit(n.add(step.multiply(BigDecimal.valueOf(delta)))));
        restore();
    }
}
