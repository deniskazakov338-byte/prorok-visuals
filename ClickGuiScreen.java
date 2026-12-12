package com.prorok.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Click GUI: пять перетаскиваемых панелей по разделам. */
public class ClickGuiScreen extends Screen {
    private static final int PANEL_WIDTH = 110;
    private static final int HEADER_HEIGHT = 20;
    private static final int ROW_HEIGHT = 16;
    private static final int GAP = 10;

    private static final int COLOR_HEADER = 0xF01E1A2B;
    private static final int COLOR_BODY = 0xC0141119;
    private static final int COLOR_ROW_HOVER = 0x40FFFFFF;
    private static final int COLOR_ROW_ON = 0xB06B3FD0;
    private static final int COLOR_ACCENT = 0xFF9B5CFF;
    private static final int COLOR_TEXT = 0xFFFFFFFF;
    private static final int COLOR_TEXT_DIM = 0xFF8A8499;

    /** Панели хранятся статически, чтобы позиции сохранялись при повторном открытии. */
    private static final List<Panel> PANELS = new ArrayList<>();

    public ClickGuiScreen() {
        super(Text.literal("Prorok Visuals"));
    }

    @Override
    protected void init() {
        if (PANELS.isEmpty()) {
            int x = 20;
            for (Category category : Category.values()) {
                PANELS.add(new Panel(category, x, 30));
                x += PANEL_WIDTH + GAP;
            }
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x66000000);
        for (Panel panel : PANELS) {
            drawPanel(context, panel, mouseX, mouseY);
        }
    }

    private void drawPanel(DrawContext context, Panel panel, int mouseX, int mouseY) {
        int x = panel.x;
        int y = panel.y;

        // Заголовок
        context.fill(x, y, x + PANEL_WIDTH, y + HEADER_HEIGHT, COLOR_HEADER);
        context.fill(x, y + HEADER_HEIGHT - 2, x + PANEL_WIDTH, y + HEADER_HEIGHT, COLOR_ACCENT);
        context.drawTextWithShadow(textRenderer, panel.category.title, x + 6, y + 6, COLOR_TEXT);

        if (!panel.open) return;

        List<Module> modules = ModuleManager.byCategory(panel.category);
        int rows = Math.max(1, modules.size());
        int bodyTop = y + HEADER_HEIGHT;
        context.fill(x, bodyTop, x + PANEL_WIDTH, bodyTop + rows * ROW_HEIGHT, COLOR_BODY);

        if (modules.isEmpty()) {
            context.drawTextWithShadow(textRenderer, "Пока пусто", x + 6, bodyTop + 4, COLOR_TEXT_DIM);
            return;
        }

        for (int i = 0; i < modules.size(); i++) {
            Module module = modules.get(i);
            int rowTop = bodyTop + i * ROW_HEIGHT;
            if (module.isEnabled()) {
                context.fill(x, rowTop, x + PANEL_WIDTH, rowTop + ROW_HEIGHT, COLOR_ROW_ON);
            }
            if (inside(mouseX, mouseY, x, rowTop, PANEL_WIDTH, ROW_HEIGHT)) {
                context.fill(x, rowTop, x + PANEL_WIDTH, rowTop + ROW_HEIGHT, COLOR_ROW_HOVER);
            }
            context.drawTextWithShadow(textRenderer, module.name, x + 6, rowTop + 4, COLOR_TEXT);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = PANELS.size() - 1; i >= 0; i--) {
            Panel panel = PANELS.get(i);

            if (inside(mouseX, mouseY, panel.x, panel.y, PANEL_WIDTH, HEADER_HEIGHT)) {
                if (button == 0) {
                    panel.dragging = true;
                    panel.dragOffsetX = (int) mouseX - panel.x;
                    panel.dragOffsetY = (int) mouseY - panel.y;
                } else if (button == 1) {
                    panel.open = !panel.open;
                }
                // Поднимаем панель наверх
                PANELS.remove(i);
                PANELS.add(panel);
                return true;
            }

            if (panel.open && button == 0) {
                List<Module> modules = ModuleManager.byCategory(panel.category);
                int bodyTop = panel.y + HEADER_HEIGHT;
                for (int m = 0; m < modules.size(); m++) {
                    int rowTop = bodyTop + m * ROW_HEIGHT;
                    if (inside(mouseX, mouseY, panel.x, rowTop, PANEL_WIDTH, ROW_HEIGHT)) {
                        modules.get(m).toggle();
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        for (Panel panel : PANELS) {
            if (panel.dragging) {
                panel.x = (int) mouseX - panel.dragOffsetX;
                panel.y = (int) mouseY - panel.dragOffsetY;
                return true;
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        for (Panel panel : PANELS) {
            panel.dragging = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static class Panel {
        final Category category;
        int x;
        int y;
        boolean open = true;
        boolean dragging;
        int dragOffsetX;
        int dragOffsetY;

        Panel(Category category, int x, int y) {
            this.category = category;
            this.x = x;
            this.y = y;
        }
    }
}
