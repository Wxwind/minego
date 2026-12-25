package top.wxwind.minego.node;
public final class Ref<T extends Node> {
    private T value;
    public T get() {
        return value;
    }
    void set(T value) {
        this.value = value;
    }
}
