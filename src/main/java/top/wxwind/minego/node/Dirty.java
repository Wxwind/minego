package top.wxwind.minego.node;
public final class Dirty {
    private Dirty() {}
    public static final int NONE = 0, PAINT = 1, LAYOUT = 2, MEASURE = 4, INPUT = 8,
                            ALL = PAINT | LAYOUT | MEASURE | INPUT;
}
