package com.prorok.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Click GUI: окно с боковым списком разделов, поиском и сеткой карточек функций. */
public class ClickGuiScreen extends Screen {
    private static final int W = 520;
    private static final int H = 280;
    private static final int PAD = 6;
    private static final int SIDE_W = 112;
    private static final int BAR_H = 24;
    private static final int CARD_H = 22;
    private static final int CARD_PITCH = 27;
    private static final int GAP = 5;

    private static final int PAGE_ALL = -1;
    private static final int PAGE_CLIENT = -2;

    /** Порядок разделов в боковом списке. */
    private static final Category[] ORDER = {
            Category.MOVEMENT, Category.RENDER, Category.VISUALS, Category.PLAYER, Category.MISC
    };

    // Состояние сохраняется между открытиями меню
    private static int page = PAGE_ALL;
    private static boolean light = false;

    private final List<Hit> hits = new ArrayList<>();
    private Hit draggingSlider;
    private Module openModule;
    private String search = "";
    private boolean searchFocused;

    public ClickGuiScreen() {
        super(Text.literal("Prorok Visuals"));
    }

    private float scale() {
        return Math.min(1.0f, Math.min(this.width / 540.0f, this.height / 300.0f));
    }

    // ---------------------------------------------------------------- палитра

    private static int c(int dark, int lightColor) {
        return light ? lightColor : dark;
    }

    private static int cBg() { return c(0xF2101114, 0xF2EDEDF0); }
    private static int cSide() { return c(0xFF050506, 0xFFFFFFFF); }
    private static int cBar() { return c(0xFF0A0A0C, 0xFFFFFFFF); }
    private static int cCard() { return c(0xFF111114, 0xFFE2E2E7); }
    private static int cCardOn() { return c(0xFF1F1F25, 0xFFFFFFFF); }
    private static int cText() { return c(0xFFF2F2F5, 0xFF18181B); }
    private static int cDim() { return c(0xFF6E6E78, 0xFF8A8A94); }
    private static int cSel() { return c(0xFF1B1B1F, 0xFFE6E6EA); }
    private static int cPill() { return c(0xFF202026, 0xFFD2D2D8); }
    private static int cHover() { return c(0x18FFFFFF, 0x14000000); }

    // ---------------------------------------------------------------- рисование

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x55000000);

        float s = scale();
        int vw = (int) (width / s);
        int vh = (int) (height / s);
        int mx = (int) (mouseX / s);
        int my = (int) (mouseY / s);
        int wx = (vw - W) / 2;
        int wy = (vh - H) / 2;

        hits.clear();
        ctx.getMatrices().push();
        ctx.getMatrices().scale(s, s, 1.0f);

        rrect(ctx, wx, wy, wx + W, wy + H, 7, cBg());
        hits.add(new Hit(wx, wy, W, H));

        drawSidebar(ctx, wx + PAD, wy + PAD, SIDE_W, H - 2 * PAD, mx, my);

        int cx = wx + PAD + SIDE_W + PAD;
        int cw = W - 3 * PAD - SIDE_W;
        drawTopBar(ctx, cx, wy + PAD, cw, mx, my);

        int cy = wy + PAD + BAR_H + PAD;
        if (openModule != null) {
            drawSettingsPage(ctx, openModule, cx, cy, cw, mx, my);
        } else if (page == PAGE_CLIENT) {
            drawClientPage(ctx, cx, cy, cw);
        } else {
            drawGrid(ctx, cx, cy, cw, mx, my);
        }

        ctx.getMatrices().pop();
    }

    private void drawSidebar(DrawContext ctx, int x, int y, int w, int h, int mx, int my) {
        rrect(ctx, x, y, x + w, y + h, 6, cSide());

        ctx.drawTextWithShadow(textRenderer, "☾ Prorok Visuals", x + 10, y + 10, cText());
        ctx.drawTextWithShadow(textRenderer, "Категории", x + 10, y + 28, cDim());

        int iy = y + 42;
        drawSideItem(ctx, x, iy, w, "▣", "All", PAGE_ALL, mx, my);
        iy += 18;
        for (Category category : ORDER) {
            drawSideItem(ctx, x, iy, w, glyphOf(category), category.title, category.ordinal(), mx, my);
            iy += 18;
        }
        iy += 6;
        ctx.drawTextWithShadow(textRenderer, "Настройки", x + 10, iy, cDim());
        iy += 14;
        drawSideItem(ctx, x, iy, w, "⚙", "Client", PAGE_CLIENT, mx, my);
    }

    private void drawSideItem(DrawContext ctx, int x, int y, int w, String glyph, String title,
                              int targetPage, int mx, int my) {
        boolean selected = page == targetPage && openModule == null;
        if (selected) {
            rrect(ctx, x + 4, y, x + w - 4, y + 16, 4, cSel());
        } else if (inside(mx, my, x + 4, y, w - 8, 16)) {
            rrect(ctx, x + 4, y, x + w - 4, y + 16, 4, cHover());
        }
        int color = selected ? cText() : cDim();
        ctx.drawTextWithShadow(textRenderer, glyph, x + 10, y + 4, color);
        ctx.drawTextWithShadow(textRenderer, title, x + 24, y + 4, color);

        Hit hit = new Hit(x + 4, y, w - 8, 16);
        hit.left = () -> {
            page = targetPage;
            openModule = null;
        };
        hits.add(hit);
    }

    private void drawTopBar(DrawContext ctx, int x, int y, int w, int mx, int my) {
        rrect(ctx, x, y, x + w, y + BAR_H, 6, cBar());

        String title;
        String glyph;
        if (openModule != null) {
            title = openModule.name;
            glyph = glyphOf(openModule.category);
        } else if (page == PAGE_ALL) {
            title = "All";
            glyph = "▣";
        } else if (page == PAGE_CLIENT) {
            title = "Client";
            glyph = "⚙";
        } else {
            Category category = Category.values()[page];
            title = category.title;
            glyph = glyphOf(category);
        }
        ctx.drawTextWithShadow(textRenderer, glyph, x + 10, y + 8, cText());
        ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(title, 80), x + 24, y + 8, cText());

        // Поле поиска
        int fx = x + 112;
        int fw = 150;
        int fy = y + 4;
        rrect(ctx, fx, fy, fx + fw, fy + 16, 4, cPill());
        String shown = search.isEmpty() && !searchFocused ? "Поиск" : search + (searchFocused ? "|" : "");
        ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(shown, fw - 34), fx + 6, fy + 4,
                search.isEmpty() && !searchFocused ? cDim() : cText());
        ctx.drawTextWithShadow(textRenderer, "Tab", fx + fw - 20, fy + 4, cDim());
        Hit searchHit = new Hit(fx, fy, fw, 16);
        searchHit.left = () -> searchFocused = true;
        hits.add(searchHit);

        // Переключатель темы
        int bx = x + w - 40;
        drawThemeButton(ctx, bx, y + 4, "☀", false, mx, my);
        drawThemeButton(ctx, bx + 18, y + 4, "☾", true, mx, my);
    }

    private void drawThemeButton(DrawContext ctx, int x, int y, String glyph, boolean dark, int mx, int my) {
        boolean active = light != dark;
        rrect(ctx, x, y, x + 16, y + 16, 4, active ? cSel() : cBar());
        ctx.drawTextWithShadow(textRenderer, glyph, x + 4, y + 4, active ? cText() : cDim());
        Hit hit = new Hit(x, y, 16, 16);
        hit.left = () -> light = !dark;
        hits.add(hit);
    }

    // ---- сетка карточек

    private void drawGrid(DrawContext ctx, int cx, int cy, int cw, int mx, int my) {
        List<Module> modules = visibleModules();
        if (modules.isEmpty()) {
            ctx.drawTextWithShadow(textRenderer, "Пока пусто", cx + 4, cy + 4, cDim());
            return;
        }
        int colW = (cw - 2 * GAP) / 3;
        for (int i = 0; i < modules.size(); i++) {
            int x = cx + (i % 3) * (colW + GAP);
            int y = cy + (i / 3) * CARD_PITCH;
            drawCard(ctx, modules.get(i), x, y, colW, mx, my);
        }
    }

    private void drawCard(DrawContext ctx, Module m, int x, int y, int w, int mx, int my) {
        boolean on = m.isEnabled();
        rrect(ctx, x, y, x + w, y + CARD_H, 5, on ? cCardOn() : cCard());
        if (inside(mx, my, x, y, w, CARD_H)) {
            rrect(ctx, x, y, x + w, y + CARD_H, 5, cHover());
        }

        int textColor = on ? cText() : cDim();
        ctx.drawTextWithShadow(textRenderer, glyphOf(m.category), x + 6, y + 7, textColor);

        int switchX = x + w - 6 - 16;
        int dotsX = switchX - 3 - 14;
        boolean hasSettings = !m.settings.isEmpty() || m.keyHint != null;
        int nameMax = (hasSettings ? dotsX : switchX) - (x + 18) - 3;
        ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(m.name, nameMax), x + 18, y + 7, textColor);

        Hit card = new Hit(x, y, w, CARD_H);
        card.left = m::toggle;
        card.right = () -> openModule = m;
        hits.add(card);

        if (hasSettings) {
            rrect(ctx, dotsX, y + 6, dotsX + 14, y + CARD_H - 6, 3, cPill());
            ctx.drawTextWithShadow(textRenderer, "...", dotsX + 3, y + 5, cText());
            Hit dots = new Hit(dotsX, y + 4, 14, CARD_H - 8);
            dots.left = () -> openModule = m;
            hits.add(dots);
        }
        drawSwitch(ctx, switchX, y + 7, on);
    }

    private void drawSwitch(DrawContext ctx, int x, int y, boolean on) {
        rrect(ctx, x, y, x + 16, y + 8, 4, on ? c(0xFFF2F2F5, 0xFF18181B) : c(0xFF34343B, 0xFFC4C4CC));
        int kx = on ? x + 9 : x + 1;
        rrect(ctx, kx, y + 1, kx + 6, y + 7, 3, on ? c(0xFF101114, 0xFFFFFFFF) : c(0xFF8E8E98, 0xFFFFFFFF));
    }

    // ---- страница настроек функции

    private void drawSettingsPage(DrawContext ctx, Module m, int cx, int cy, int cw, int mx, int my) {
        rrect(ctx, cx, cy, cx + 64, cy + 16, 4, cPill());
        ctx.drawTextWithShadow(textRenderer, "< Назад", cx + 8, cy + 4, cText());
        Hit back = new Hit(cx, cy, 64, 16);
        back.left = () -> openModule = null;
        hits.add(back);

        int y = cy + 22;

        // Включение функции
        rrect(ctx, cx, y, cx + cw, y + 20, 5, cCard());
        ctx.drawTextWithShadow(textRenderer, "Включено", cx + 8, y + 6, cText());
        drawSwitch(ctx, cx + cw - 8 - 16, y + 6, m.isEnabled());
        Hit enable = new Hit(cx, y, cw, 20);
        enable.left = m::toggle;
        hits.add(enable);
        y += 24;

        for (Setting setting : m.settings) {
            y = drawSettingRow(ctx, m, setting, cx, y, cw);
        }

        if (m.keyHint != null) {
            ctx.drawTextWithShadow(textRenderer, "Клавиша быстрого доступа: " + m.keyHint, cx + 4, y + 4, cDim());
        }
    }

    private int drawSettingRow(DrawContext ctx, Module owner, Setting setting, int x, int y, int w) {
        if (setting instanceof BoolSetting b) {
            rrect(ctx, x, y, x + w, y + 20, 5, cCard());
            ctx.drawTextWithShadow(textRenderer, b.name, x + 8, y + 6, cText());
            drawSwitch(ctx, x + w - 8 - 16, y + 6, b.value);
            Hit hit = new Hit(x, y, w, 20);
            hit.left = () -> {
                b.value = !b.value;
                owner.onSettingChanged(b);
            };
            hits.add(hit);
            return y + 24;
        }

        if (setting instanceof NumberSetting n) {
            rrect(ctx, x, y, x + w, y + 32, 5, cCard());
            ctx.drawTextWithShadow(textRenderer, n.name, x + 8, y + 6, cText());
            String val = fmt(n);
            ctx.drawTextWithShadow(textRenderer, val, x + w - 8 - textRenderer.getWidth(val), y + 6, cDim());
            int tx = x + 8;
            int tw = w - 16;
            int ty = y + 21;
            rrect(ctx, tx, ty, tx + tw, ty + 4, 2, cPill());
            int filled = (int) (tw * (n.value - n.min) / (n.max - n.min));
            rrect(ctx, tx, ty, tx + Math.max(4, filled), ty + 4, 2, cText());
            rrect(ctx, tx + filled - 3, ty - 2, tx + filled + 3, ty + 6, 3, cText());
            Hit hit = new Hit(tx, y + 16, tw, 14);
            hit.slider = n;
            hit.owner = owner;
            hits.add(hit);
            return y + 36;
        }

        if (setting instanceof ModeSetting md) {
            rrect(ctx, x, y, x + w, y + 26, 5, cCard());
            ctx.drawTextWithShadow(textRenderer, md.name, x + 8, y + 9, cText());
            int total = 0;
            for (String mode : md.modes) total += textRenderer.getWidth(mode) + 12 + 3;
            int px = x + w - 8 - (total - 3);
            for (int i = 0; i < md.modes.size(); i++) {
                String mode = md.modes.get(i);
                int pw = textRenderer.getWidth(mode) + 12;
                boolean active = i == md.index;
                rrect(ctx, px, y + 5, px + pw, y + 21, 4, active ? cText() : cPill());
                ctx.drawTextWithShadow(textRenderer, mode, px + 6, y + 9, active ? cBg() : cDim());
                final int index = i;
                Hit hit = new Hit(px, y + 5, pw, 16);
                hit.left = () -> {
                    md.index = index;
                    owner.onSettingChanged(md);
                };
                hits.add(hit);
                px += pw + 3;
            }
            return y + 30;
        }
        return y;
    }

    // ---- страница Client

    private void drawClientPage(DrawContext ctx, int cx, int cy, int cw) {
        String[] lines = {
                "Prorok Visuals 1.0.0",
                "Открыть или закрыть меню: Right Shift",
                "ЛКМ по карточке: включить или выключить",
                "ПКМ по карточке или кнопка ...: настройки",
                "Поиск: клавиша Tab"
        };
        int y = cy + 4;
        for (String line : lines) {
            ctx.drawTextWithShadow(textRenderer, line, cx + 4, y, cDim());
            y += 13;
        }
    }

    // ---------------------------------------------------------------- вспомогательное

    private List<Module> visibleModules() {
        List<Module> out = new ArrayList<>();
        String q = search.toLowerCase();
        for (Module m : ModuleManager.all()) {
            if (page >= 0 && m.category != Category.values()[page]) continue;
            if (!q.isEmpty() && !m.name.toLowerCase().contains(q)) continue;
            out.add(m);
        }
        return out;
    }

    private static String fmt(NumberSetting n) {
        return n.step >= 1 ? String.valueOf((int) Math.round(n.value)) : String.format("%.1f", n.value);
    }

    private static String glyphOf(Category category) {
        return switch (category) {
            case MOVEMENT -> "»";
            case PLAYER -> "☻";
            case RENDER -> "◉";
            case MISC -> "▦";
            case VISUALS -> "✦";
        };
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Скруглённый прямоугольник (радиус до 7). */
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

    // ---------------------------------------------------------------- ввод

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float s = scale();
        double mx = mouseX / s;
        double my = mouseY / s;
        searchFocused = false;

        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!h.contains(mx, my)) continue;

            if (button == 0) {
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
        if (draggingSlider != null) {
            applySlider(draggingSlider, mouseX / scale());
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingSlider = null;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (searchFocused && chr >= 32 && search.length() < 24) {
            search += chr;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_TAB) {
            searchFocused = !searchFocused;
            return true;
        }
        if (searchFocused) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (!search.isEmpty()) search = search.substring(0, search.length() - 1);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER) {
                searchFocused = false;
                return true;
            }
        }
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

    private static class Hit {
        final int x, y, w, h;
        Runnable left;
        Runnable right;
        NumberSetting slider;
        Module owner;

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
}
