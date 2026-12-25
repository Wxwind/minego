package top.wxwind.minego.reactive;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import top.wxwind.minego.runtime.Owner;
import static org.junit.jupiter.api.Assertions.*;

class OwnerCleanupOrderTest {
    @Test
    void closesOwnedResourcesInReverseOrderBeforeAnyLocalCleanup() {
        var order = new ArrayList<String>();
        var parent = new Owner(null);
        parent.cleanup(() -> order.add("parent-cleanup-first"));
        parent.own(() -> order.add("parent-resource-first"));
        var child = new Owner(parent);
        child.own(() -> order.add("child-resource"));
        child.cleanup(() -> order.add("child-cleanup"));
        parent.own(() -> order.add("parent-resource-last"));
        parent.cleanup(() -> order.add("parent-cleanup-last"));
        parent.close();
        parent.close();
        assertTrue(parent.closed());
        assertTrue(child.closed());
        assertEquals(List.of("parent-resource-last", "child-resource", "child-cleanup",
                "parent-resource-first", "parent-cleanup-last", "parent-cleanup-first"), order);
    }

    @Test
    void failuresNeverSkipTheRemainingResourcesOrCleanups() {
        var order = new ArrayList<String>();
        var root = new Owner(null);
        var resourceFailure = new IllegalStateException("resource");
        var callbackFailure = new IllegalArgumentException("cleanup");
        root.cleanup(() -> order.add("cleanup-first"));
        root.own(() -> order.add("resource-first"));
        root.own(() -> { order.add("resource-last"); throw resourceFailure; });
        root.cleanup(() -> { order.add("cleanup-last"); throw callbackFailure; });
        assertSame(resourceFailure, assertThrows(IllegalStateException.class, root::close));
        assertArrayEquals(new Throwable[]{callbackFailure}, resourceFailure.getSuppressed());
        assertEquals(List.of("resource-last", "resource-first", "cleanup-last", "cleanup-first"), order);
        assertTrue(root.closed());
        assertDoesNotThrow(root::close);
    }

    @Test
    void movedChildIsDisposedByItsNewParentBeforeThatParentsCallbacks() {
        var order = new ArrayList<String>();
        var root = new Owner(null);
        var oldParent = new Owner(root);
        var newParent = new Owner(root);
        var child = new Owner(oldParent);
        child.cleanup(() -> order.add("child"));
        child.moveTo(newParent);
        newParent.cleanup(() -> order.add("new-parent"));
        oldParent.close();
        assertFalse(child.closed());
        newParent.close();
        assertTrue(child.closed());
        assertEquals(List.of("child", "new-parent"), order);
        root.close();
    }
}
