package top.wxwind.minego.debug;
import top.wxwind.minego.node.Node;

public final class UiInspector {
    private UiInspector() {}
    public static String describe(Node root) {
        StringBuilder out = new StringBuilder();
        walk(root, 0, out);
        return out.toString();
    }
    private static void walk(Node node, int depth, StringBuilder out) {
        out.append("  ".repeat(depth))
                .append(node.debugName())
                .append(' ')
                .append(node.bounds())
                .append(" dirty=")
                .append(node.dirty())
                .append('\n');
        for (Node child : node.children()) walk(child, depth + 1, out);
    }
    public static FrameStats stats(Node root) {
        int[] values = {0, 0, 0};
        count(root, values);
        return new FrameStats(values[0], values[1], values[2]);
    }
    private static void count(Node n, int[] v) {
        v[0]++;
        if (n.dirty() != 0)
            v[1]++;
        if (n.animationActive())
            v[2]++;
        for (Node c : n.children()) count(c, v);
    }
    public record FrameStats(int nodes, int dirtyNodes, int animatedNodes) {}
}
