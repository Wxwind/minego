package top.wxwind.minego.minecraft;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import top.wxwind.minego.UiView;

public abstract class MineGoScreen extends Screen {
    private UiView ui;
    protected MineGoScreen(Component title) {
        super(title);
    }
    protected abstract void view();
    @Override
    protected void init() {
        if (ui != null)
            ui.close();
        ui = UiView.create(this::view);
        layoutView();
    }
    /** Retain native inputs and selection across a GUI scale change. */
    @Override
    protected void repositionElements() {
        if (ui == null)
            init();
        else
            layoutView();
    }
    protected void layoutView() {
        ui.resize(width, height);
    }
    protected final UiView ui() {
        return ui;
    }
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        ui.render(g, mx, my, pt);
    }
    @Override
    protected void updateNarrationState(NarrationElementOutput output) {
        super.updateNarrationState(output);
        if (ui != null) {
            Component value = ui.narration();
            if (value != null)
                output.add(NarratedElementType.TITLE, value);
        }
    }
    @Override
    public void mouseMoved(double x, double y) {
        updateModifiers();
        ui.mouseMoved(x, y);
        super.mouseMoved(x, y);
    }
    @Override
    public boolean mouseClicked(double x, double y, int b) {
        updateModifiers();
        return ui.mouseClicked(x, y, b) || super.mouseClicked(x, y, b);
    }
    @Override
    public boolean mouseReleased(double x, double y, int b) {
        updateModifiers();
        return ui.mouseReleased(x, y, b) || super.mouseReleased(x, y, b);
    }
    @Override
    public boolean mouseDragged(double x, double y, int b, double dx, double dy) {
        updateModifiers();
        return ui.mouseDragged(x, y, b, dx, dy) || super.mouseDragged(x, y, b, dx, dy);
    }
    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        updateModifiers();
        return ui.mouseScrolled(x, y, sx, sy) || super.mouseScrolled(x, y, sx, sy);
    }
    private void updateModifiers() {
        ui.modifiers((hasShiftDown() ? 1 : 0) | (hasControlDown() ? 2 : 0) | (hasAltDown() ? 4 : 0));
    }
    @Override
    public boolean keyPressed(int k, int s, int m) {
        return ui.keyPressed(k, s, m) || super.keyPressed(k, s, m);
    }
    @Override
    public boolean keyReleased(int k, int s, int m) {
        return ui.keyReleased(k, s, m) || super.keyReleased(k, s, m);
    }
    @Override
    public boolean charTyped(char c, int m) {
        return ui.charTyped(c, m) || super.charTyped(c, m);
    }
    @Override
    public void tick() {
        super.tick();
        if (ui != null)
            ui.tick();
    }
    @Override
    public void removed() {
        if (ui != null) {
            ui.close();
            ui = null;
        }
        super.removed();
    }
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
