package top.wxwind.minego.reactive;

interface ReactiveSource {
    long version();
    void subscribe(Computation computation);
    void unsubscribe(Computation computation);
}
