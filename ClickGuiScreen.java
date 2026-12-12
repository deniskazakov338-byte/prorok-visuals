package com.prorok.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Click GUI в стиле тёмных скруглённых панелей с фиолетовыми акцентами. */
public class ClickGuiScreen extends Screen {
    private static final int PANEL_W = 116;
    private static final int GAP = 6;
    private static final int MARGIN = 8;
    private static final int HEADER_H = 22;
    private static final int ROW_H = 18;

    private static final int COL_PANEL = 0xE61C1920;
    private static final int COL_ROW = 0xFF2A262F;
    private static final int COL_ROW_ON = 0xFF4B3A74;
    private static final int COL_HOVER = 0x22FFFFFF;
    private static final int COL_SETTINGS = 0x66000000;
    private static final int COL_PILL = 0x55000000;
    private static final int COL_ACCENT = 0xFFB184FF;
    private static final int COL_TEXT = 0xFFF2F0F6;
    private static final int COL_DIM = 0xFF8A8499;
    private static final int COL_GREEN = 0xFF2E8F5B;
    private static final int COL_RED = 0xFFB0413E;
    private static final int COL_TRACK = 0xFF0E0C11;

    /** Панели хранятся статически, чтобы позиции сохранялись между открытиями. */
    private static final List<Panel> PANELS = new ArrayList<>();

    private final List<Hit> hits = new ArrayList<>();
    private Hit draggingSlider;

    public ClickGuiScreen() {
        super(Text.literal("Prorok Visuals"));
    }

    @Override
    protected void init() {
        if (PANELS.isEmpty()) {
            int x = MARGIN;
            for (Category category : Category.values()) {
                PANELS.add(new Panel(category, x, 24));
                x += PANEL_W + GAP;
            }
        }
    }

    /** На маленьких экранах уменьшаем всё меню, чтобы пять панелей поместились. */
    private float scale() {
        return Math.min(1.0f, this.width / 640.0f);
    }

    // ---------------------------------------------------------------- рисование

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x66000000);

        float s = scale();
        int vw = (int) (width / s);
        int vh = (int) (height / s);
        int mx = (int) (mouseX / s);
        int my = (int) (mouseY / s);

        hits.clear();
        context.getMatrices().push();
        context.getMatrices().scale(s, s, 1.0f);
        for (Panel panel : PANELS) {
            panel.x = Math.max(0, Math.min(panel.x, vw - PANEL_W));
            panel.y = Math.max(0, Math.min(panel.y, vh - HEADER_H));
            drawPanel(context, panel, mx, my);
        }
        context.getMatrices().pop();
    }

    private void drawPanel(DrawContext ctx, Panel panel, int mx, int my) {
        int x = panel.x;
        int y = panel.y;
        List<Module> modules = ModuleManager.byCategory(panel.category);

        int bodyH = 0;
        if (panel.open) {
            if (modules.isEmpty()) {
                bodyH = 16;
            } else {
                for (Module m : modules) bodyH += moduleHeight(m);
            }
        }
        int totalH = HEADER_H + bodyH + 4;

        rrect(ctx, x, y, x + PANEL_W, y + totalH, 5, COL_PANEL);
        hits.add(new Hit(x, y, PANEL_W, totalH));

        ctx.drawTextWithShadow(textRenderer, panel.category.title, x + 8, y + 7, COL_TEXT);
        String glyph = glyphOf(panel.category);
        ctx.drawTextWithShadow(textRenderer, glyph, x + PANEL_W - 8 - textRenderer.getWidth(glyph), y + 7, COL_TEXT);

        Hit header = new Hit(x, y, PANEL_W, HEADER_H);
        header.dragPanel = panel;
        header.right = () -> panel.open = !panel.open;
        hits.add(header);

        if (!panel.open) return;

        int cy = y + HEADER_H;
        if (modules.isEmpty()) {
            ctx.drawTextWithShadow(textRenderer, "Пока пусто", x + 8, cy + 3, COL_DIM);
            return;
        }
        for (Module m : modules) {
            cy = drawModule(ctx, m, x + 4, cy, PANEL_W - 8, mx, my);
        }
    }

    private int drawModule(DrawContext ctx, Module m, int x, int y, int w, int mx, int my) {
        boolean hasSettings = !m.settings.isEmpty();

        rrect(ctx, x, y, x + w, y + ROW_H, 4, m.isEnabled() ? COL_ROW_ON : COL_ROW);
        if (mx >= x && mx < x + w && my >= y && my < y + ROW_H) {
            rrect(ctx, x, y, x + w, y + ROW_H, 4, COL_HOVER);
        }

        int textMax = w - 10 - (hasSettings ? 22 : 0);
        ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(m.name, textMax), x + 6, y + 5, COL_TEXT);

        Hit row = new Hit(x, y, w, ROW_H);
        row.left = m::toggle;
        row.right = () -> m.expanded = !m.expanded;
        hits.add(row);

        if (hasSettings) {
            int px = x + w - 19;
            rrect(ctx, px, y + 3, px + 16, y + ROW_H - 3, 3, COL_PILL);
            ctx.drawTextWithShadow(textRenderer, "...", px + 3, y + 4, COL_TEXT);
            Hit pill = new Hit(px, y + 3, 16, ROW_H - 6);
            pill.left = () -> m.expanded = !m.expanded;
            hits.add(pill);
        }

        int cy = y + ROW_H;
        if (m.expanded && hasSettings) {
            int sh = settingsHeight(m);
            rrect(ctx, x, cy + 1, x + w, cy + 1 + sh, 4, COL_SETTINGS);
            int sx = x + 5;
            int sw = w - 10;
            int sy = cy + 1 + 5;
            for (Setting s : m.settings) {
                sy = drawSetting(ctx, m, s, sx, sy, sw);
            }
            cy += 1 + sh;
        }
        return cy + 3;
    }

    private int drawSetting(DrawContext ctx, Module owner, Setting setting, int sx, int sy, int sw) {
        if (setting instanceof BoolSetting b) {
            ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(b.name, sw - 14), sx, sy + 1, COL_TEXT);
            int bx = sx + sw - 10;
            rrect(ctx, bx, sy, bx + 10, sy + 10, 3, b.value ? COL_GREEN : COL_RED);
            if (b.value) {
                ctx.fill(bx + 3, sy + 3, bx + 7, sy + 7, 0xFFFFFFFF);
            }
            Hit hit = new Hit(sx, sy - 1, sw, 12);
            hit.left = () -> {
                b.value = !b.value;
                owner.onSettingChanged(b);
            };
            hits.add(hit);
            return sy + 14;
        }

        if (setting instanceof NumberSetting n) {
            ctx.drawTextWithShadow(textRenderer, n.name, sx, sy, COL_DIM);
            String val = fmt(n);
            ctx.drawTextWithShadow(textRenderer, val, sx + sw - textRenderer.getWidth(val), sy, COL_TEXT);
            int ty = sy + 13;
            ctx.fill(sx, ty, sx + sw, ty + 3, COL_TRACK);
            int filled = (int) (sw * (n.value - n.min) / (n.max - n.min));
            ctx.fill(sx, ty, sx + filled, ty + 3, COL_ACCENT);
            ctx.fill(sx + filled - 2, ty - 2, sx + filled + 2, ty + 5, 0xFFFFFFFF);
            Hit hit = new Hit(sx, sy + 9, sw, 12);
            hit.slider = n;
            hit.owner = owner;
            hits.add(hit);
            return sy + 26;
        }

        if (setting instanceof ModeSetting md) {
            ctx.drawTextWithShadow(textRenderer, md.name, sx, sy, COL_DIM);
            sy += 12;
            for (int i = 0; i < md.modes.size(); i++) {
                boolean active = i == md.index;
                ctx.drawTextWithShadow(textRenderer, md.modes.get(i), sx + 2, sy, active ? COL_TEXT : COL_DIM);
                if (active) {
                    rrect(ctx, sx + sw - 7, sy + 1, sx + sw - 1, sy + 7, 3, COL_ACCENT);
                }
                final int index = i;
                Hit hit = new Hit(sx, sy - 1, sw, 11);
                hit.left = () -> {
                    md.index = index;
                    owner.onSettingChanged(md);
                };
                hits.add(hit);
                sy += 11;
            }
            return sy + 2;
        }
        return sy;
    }

    // ---------------------------------------------------------------- размеры

    private static int moduleHeight(Module m) {
        int h = ROW_H + 3;
        if (m.expanded && !m.settings.isEmpty()) h += 1 + settingsHeight(m);
        return h;
    }

    private static int settingsHeight(Module m) {
        int h = 5 + 4;
        for (Setting s : m.settings) {
            if (s instanceof BoolSetting) h += 14;
            else if (s instanceof NumberSetting) h += 26;
            else if (s instanceof ModeSetting md) h += 12 + 11 * md.modes.size() + 2;
        }
        return h;
    }

    private static String fmt(NumberSetting n) {
        return n.step >= 1 ? String.valueOf((int) Math.round(n.value)) : String.format("%.1f", n.value);
    }

    private static String glyphOf(Category category) {
        return switch (category) {
            case MOVEMENT -> "»";
            case PLAYER -> "☻";
            case RENDER -> "◉";
            case MISC -> "⚙";
            case VISUALS -> "✦";
        };
    }

    /** Скруглённый прямоугольник (радиус до 5). */
    private static void rrect(DrawContext c, int x1, int y1, int x2, int y2, int r, int color) {
        r = Math.min(r, Math.min((x2 - x1) / 2, (y2 - y1) / 2));
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(r * r - dy * dy));
            c.fill(x1 + inset, y1 + i, x2 - inset, y1 + i + 1, color);
            c.fill(x1 + inset, y2 - i - 1, x2 - inset, y2 - i, color);
        }
        c.fill(x1, y1 + r, x2, y2 - r, color);
    }

    // ---------------------------------------------------------------- мышь и клавиши

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float s = scale();
        double mx = mouseX / s;
        double my = mouseY / s;

        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!h.contains(mx, my)) continue;

            if (button == 0) {
                if (h.dragPanel != null) {
                    h.dragPanel.dragging = true;
                    h.dragPanel.dragOffsetX = (int) mx - h.dragPanel.x;
                    h.dragPanel.dragOffsetY = (int) my - h.dragPanel.y;
                    PANELS.remove(h.dragPanel);
                    PANELS.add(h.dragPanel);
                }
                if (h.slider != null) {
                    draggingSlider = h;
                    applySlider(h, mx);
                }
                if (h.left != null) h.left.run();
            } else if (button == 1 && h.right != null) {
                h.right.run();
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void applySlider(Hit h, double mx) {
        double t = Math.max(0, Math.min(1, (mx - h.x) / h.w));
        h.slider.set(h.slider.min + t * (h.slider.max - h.slider.min));
        if (h.owner != null) h.owner.onSettingChanged(h.slider);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        float s = scale();
        double mx = mouseX / s;
        double my = mouseY / s;

        if (draggingSlider != null) {
            applySlider(draggingSlider, mx);
            return true;
        }
        for (Panel panel : PANELS) {
            if (panel.dragging) {
                panel.x = (int) mx - panel.dragOffsetX;
                panel.y = (int) my - panel.dragOffsetY;
                return true;
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingSlider = null;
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

    // ---------------------------------------------------------------- вспомогательные классы

    private static class Hit {
        final int x, y, w, h;
        Runnable left;
        Runnable right;
        NumberSetting slider;
        Module owner;
        Panel dragPanel;

        Hit(int x, int y, int w, int h) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }

        boolean contains(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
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
