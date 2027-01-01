package top.wxwind.minego.widget;

import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.reactive.Readable;

public final class TextArea extends TextEditor<TextArea> {
    public TextArea(Signal<String> value) { super(value,true); }
    @Override TextArea self() { return this; }
    public TextArea lines(int min,int max) {
        minLines = max <= 0 ? 0 : Math.clamp(min,1,max);
        maxLines = Math.max(0,max);
        relayout();
        return this;
    }
    public Readable<TextLines> trackLines() { return lineTracker(); }
}
