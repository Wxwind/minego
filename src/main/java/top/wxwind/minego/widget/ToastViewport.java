package top.wxwind.minego.widget;

import java.util.*;
import java.util.function.*;

import net.minecraft.network.chat.Component;
import top.wxwind.minego.Ui;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.style.*;

import top.wxwind.minego.motion.FrameLoop;
import top.wxwind.minego.runtime.UiRuntime;

public final class ToastViewport extends Container {
    public record Toast(String id,Component title,Component description,String type,long timeout,
                        String action,Runnable onAction,Runnable onClose) {
        public Toast { Objects.requireNonNull(title); }
        public Toast(String id,String title) { this(id,Component.literal(title),null,"",0,null,null,null); }
    }
    private record Entry(long serial,String id,Toast toast,long until) {}
    private final Signal<List<Entry>> entries = new Signal<>(List.of());
    private final UiRuntime runtime = Ui.current();
    private final FrameLoop timer;
    private long serial, pausedAt = -1;
    public final class Parts {
        private final Entry entry;
        private final Container root;
        private Parts(Entry entry,Container root) { this.entry=entry; this.root=root; }
        public Toast toast() { return entry.toast; }
        public String id() { return entry.id; }
        public Container root() { return root; }
        public void dismiss() { ToastViewport.this.dismiss(entry.serial); }
        public Node actionButton() {
            return Ui.box().role(Semantics.Role.BUTTON).label(Component.literal(Objects.toString(toast().action,"")))
                    .onClick(this::act);
        }
        public Node closeButton() { return Ui.box().role(Semantics.Role.BUTTON).onClick(this::dismiss); }
        private void act() {
            dismiss();
            if (toast().onAction!=null) toast().onAction.run();
        }
    }
    private List<Entry> visibleEntries() {
        List<Entry> all=entries.get();
        return all.subList(Math.max(0,all.size()-3),all.size());
    }
    public ToastViewport() { this(null); }
    public ToastViewport(Consumer<Parts> render) {
        super(Flow.COLUMN);
        group();
        if (render==null) baseStyle(S.gap(3), S.align(Align.END));
        children(() -> Ui.forEach(this::visibleEntries,Entry::serial,item -> {
            Container root=Ui.row();
            Parts parts=new Parts(item,root);
            root.label(item.toast.title).onKey(e -> {
                if (e.key()!=256 || e.modifiers()!=0) return false;
                parts.dismiss();
                return true;
            }).children(() -> {
                if (render==null) standard(parts);
                else render.accept(parts);
            });
        }));
        timer=owner().own(top.wxwind.minego.motion.AnimationEngine.current().onFrame(frame -> tickEntries(frame.nowNanos())));
        timer.stop();
    }
    private void standard(Parts parts) {
        Toast item=parts.toast();
        parts.root.themedStyle(t -> S.of(S.background("error".equals(item.type)?t.danger():t.inverse()),
                S.textColor(t.inverseText()),S.padding(t.spacing()),S.gap(t.spacing()),S.radius(t.radius()),S.align(Align.CENTER)));
        Ui.column().children(() -> {
            Ui.text(item.title);
            if (item.description!=null && !item.description.getString().isEmpty()) Ui.text(item.description);
        });
        if (item.action!=null && !item.action.isEmpty()) Ui.button(item.action).onClick(parts::act);
        Ui.button("×").onClick(parts::dismiss);
    }
    private boolean tickEntries(long now) {
        if (hovered() || focusWithin()) {
            if (pausedAt<0) pausedAt=now;
            return true;
        }
        if (pausedAt>=0) {
            long shift=now-pausedAt;
            pausedAt=-1;
            entries.update(old -> old.stream().map(e -> e.until==Long.MAX_VALUE ? e :
                    new Entry(e.serial,e.id,e.toast,e.until+shift)).toList());
        }
        if (entries.peek().stream().anyMatch(e -> e.until<=now)) remove(e -> e.until<=now);
        return hasTimeout();
    }
    private boolean hasTimeout() {
        return entries.peek().stream().anyMatch(e -> e.until!=Long.MAX_VALUE);
    }
    private void syncTimer() {
        if (hasTimeout()) timer.start();
        else { timer.stop(); pausedAt=-1; }
    }
    public long show(String message) { return show(Component.literal(message),4000,null,null); }
    public long show(Component message,long millis,String label,Runnable action) {
        return insert(new Toast(message.getString(),message,null,"",millis,label,action,null)).serial;
    }
    public String add(Toast toast) { return insert(toast).id; }
    private Entry insert(Toast toast) {
        if (!valid()) throw new IllegalStateException("Toast viewport is not mounted");
        long number=++serial;
        String id=toast.id==null || toast.id.isEmpty() ? "toast-"+number : toast.id;
        long now=pausedAt<0 ? runtime.now() : pausedAt;
        long until=toast.timeout<0 ? Long.MAX_VALUE :
                Math.addExact(now,Math.multiplyExact(toast.timeout==0?4000:toast.timeout,1_000_000L));
        Entry entry=new Entry(number,id,toast,until);
        List<Entry> next=new ArrayList<>(entries.peek());
        int at=0;
        while (at<next.size() && !next.get(at).id.equals(id)) at++;
        if (at<next.size()) next.set(at,entry); else next.add(entry);
        entries.set(List.copyOf(next));
        syncTimer();
        return entry;
    }
    public void dismiss(long id) { remove(e -> e.serial==id); }
    public void dismiss(String id) { remove(e -> id.isEmpty() || e.id.equals(id)); }
    private void remove(Predicate<Entry> matches) {
        List<Entry> before=entries.peek();
        entries.set(before.stream().filter(matches.negate()).toList());
        syncTimer();
        for (Entry e : before) if (matches.test(e) && e.toast.onClose!=null) e.toast.onClose.run();
    }
}
