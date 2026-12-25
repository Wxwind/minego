package top.wxwind.minego.runtime;

/** Framework lifecycle contract; ownership determines when it closes. */
@FunctionalInterface
public interface Disposable {
    void close();
}
