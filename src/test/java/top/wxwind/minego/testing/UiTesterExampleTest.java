package top.wxwind.minego.testing;

import org.junit.jupiter.api.Test;
import top.wxwind.minego.Ui;
import top.wxwind.minego.reactive.Signal;

import static org.junit.jupiter.api.Assertions.*;

/** Java equivalent of the counter example in MyGo docs/ui/testing.md. */
class UiTesterExampleTest {
    @Test
    void counterCanBeDrivenWithoutAWindow() {
        Signal<Integer> count = new Signal<>(0);
        try (UiTester tester = new UiTester(()
                                                    -> Ui.column().children(() -> {
            Ui.text(() -> net.minecraft.network.chat.Component.literal(Integer.toString(count.get())));
            Ui.button("Increment").onClick(() -> count.update(value -> value + 1));
        }),
                     320, 240)) {
            tester.click("Increment");
            assertEquals(1, count.peek());
            assertTrue(tester.hasExactText("1"));
        }
    }
}
