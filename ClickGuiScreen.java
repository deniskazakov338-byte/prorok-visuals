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
    private static final int PAGE_THEME = -3;
    private static final int PAGE_COSMETICS = -4;
    private static final int PAGE_CONFIG = -5;

    /** Порядок разделов в боковом списке. */
    private static final Category[] ORDER = {
            Category.MOVEMENT, Category.RENDER, Category.VISUALS, Category.PLAYER, Category.MISC
    };

    // Состояние сохраняется между открытиями меню
    private static int page = PAGE_ALL;
    private static int themeIndex = GuiConfig.loadTheme();

    private final List<Hit> hits = new ArrayList<>();
    private Hit draggingSlider;
    private Module openModule;
    private String search = "";
    private boolean searchFocused;
    private String cfgInput = "";
    private boolean cfgFocused;
    private static int cosmeticTab = 0;

    public ClickGuiScreen() {
        super(Text.literal("Prorok Visuals"));
    }

    private float scale() {
        return Math.min(1.0f, Math.min(this.width / 540.0f, this.height / 300.0f));
    }

    // ---------------------------------------------------------------- палитра

    private static Theme th() { return Theme.ALL[themeIndex]; }
    private static int cBg() { return th().bg; }
    private static int cSide() { return th().side; }
    private static int cBar() { return th().bar; }
    private static int cCard() { return th().card; }
    private static int cCardOn() { return th().cardOn; }
    private static int cText() { return th().text; }
    private static int cDim() { return th().dim; }
    private static int cSel() { return th().sel; }
    private static int cPill() { return th().pill; }
    private static int cHover() { return th().hover; }
    private static int cAccent() { return th().accent; }

    private static void setTheme(int index) {
        themeIndex = index;
        GuiConfig.saveTheme(index);
    }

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
        drawEffect(ctx, wx, wy);

        drawSidebar(ctx, wx + PAD, wy + PAD, SIDE_W, H - 2 * PAD, mx, my);

        int cx = wx + PAD + SIDE_W + PAD;
        int cw = W - 3 * PAD - SIDE_W;
        drawTopBar(ctx, cx, wy + PAD, cw, mx, my);

        int cy = wy + PAD + BAR_H + PAD;
        if (openModule != null) {
            drawSettingsPage(ctx, openModule, cx, cy, cw, mx, my);
        } else if (page == PAGE_CLIENT) {
            drawClientPage(ctx, cx, cy, cw);
        } else if (page == PAGE_THEME) {
            drawThemePage(ctx, cx, cy, cw, mx, my);
        } else if (page == PAGE_COSMETICS) {
            drawCosmeticsPage(ctx, cx, cy, cw, mx, my);
        } else if (page == PAGE_CONFIG) {
            drawConfigPage(ctx, cx, cy, cw, mx, my);
        } else {
            drawGrid(ctx, cx, cy, cw, mx, my);
        }

        ctx.getMatrices().pop();
    }

    private void drawSidebar(DrawContext ctx, int x, int y, int w, int h, int mx, int my) {
        rrect(ctx, x, y, x + w, y + h, 6, cSide());

        Fonts.draw(ctx, textRenderer, "☾ Prorok Visuals", x + 10, y + 10, cText());
        Fonts.draw(ctx, textRenderer, "Categories", x + 10, y + 28, cDim());

        int iy = y + 42;
        drawSideItem(ctx, x, iy, w, "▣", "All", PAGE_ALL, mx, my);
        iy += 18;
        for (Category category : ORDER) {
            drawSideItem(ctx, x, iy, w, glyphOf(category), category.title, category.ordinal(), mx, my);
            iy += 18;
        }
        iy += 6;
        Fonts.draw(ctx, textRenderer, "Settings", x + 10, iy, cDim());
        iy += 14;
        drawSideItem(ctx, x, iy, w, "⚙", "Client", PAGE_CLIENT, mx, my);
        iy += 18;
        drawSideItem(ctx, x, iy, w, "◐", "Theme", PAGE_THEME, mx, my);
        iy += 18;
        drawSideItem(ctx, x, iy, w, "♛", "Cosmetics", PAGE_COSMETICS, mx, my);
        iy += 18;
        drawSideItem(ctx, x, iy, w, "▤", "Config", PAGE_CONFIG, mx, my);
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
        Fonts.draw(ctx, textRenderer, glyph, x + 10, y + 4, color);
        Fonts.draw(ctx, textRenderer, title, x + 24, y + 4, color);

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
        } else if (page == PAGE_THEME) {
            title = "Theme";
            glyph = "◐";
        } else if (page == PAGE_COSMETICS) {
            title = "Cosmetics";
            glyph = "♛";
        } else if (page == PAGE_CONFIG) {
            title = "Config";
            glyph = "▤";
        } else {
            Category category = Category.values()[page];
            title = category.title;
            glyph = glyphOf(category);
        }
        Fonts.draw(ctx, textRenderer, glyph, x + 10, y + 8, cText());
        Fonts.draw(ctx, textRenderer, Fonts.trim(textRenderer, title, 80), x + 24, y + 8, cText());

        // Поле поиска
        int fx = x + 112;
        int fw = 150;
        int fy = y + 4;
        rrect(ctx, fx, fy, fx + fw, fy + 16, 4, cPill());
        String shown = search.isEmpty() && !searchFocused ? "Search" : search + (searchFocused ? "|" : "");
        Fonts.draw(ctx, textRenderer, Fonts.trim(textRenderer, shown, fw - 34), fx + 6, fy + 4,
                search.isEmpty() && !searchFocused ? cDim() : cText());
        Fonts.draw(ctx, textRenderer, "Tab", fx + fw - 20, fy + 4, cDim());
        Hit searchHit = new Hit(fx, fy, fw, 16);
        searchHit.left = () -> searchFocused = true;
        hits.add(searchHit);

        // Переключатель темы
        int bx = x + w - 40;
        drawThemeButton(ctx, bx, y + 4, "☀", false, mx, my);
        drawThemeButton(ctx, bx + 18, y + 4, "☾", true, mx, my);
    }

    private void drawThemeButton(DrawContext ctx, int x, int y, String glyph, boolean dark, int mx, int my) {
        boolean active = themeIndex == (dark ? 0 : 1);
        rrect(ctx, x, y, x + 16, y + 16, 4, active ? cSel() : cBar());
        Fonts.draw(ctx, textRenderer, glyph, x + 4, y + 4, active ? cText() : cDim());
        Hit hit = new Hit(x, y, 16, 16);
        hit.left = () -> setTheme(dark ? 0 : 1);
        hits.add(hit);
    }

    // ---- сетка карточек

    private void drawGrid(DrawContext ctx, int cx, int cy, int cw, int mx, int my) {
        List<Module> modules = visibleModules();
        if (modules.isEmpty()) {
            Fonts.draw(ctx, textRenderer, "Nothing here yet", cx + 4, cy + 4, cDim());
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
        Fonts.draw(ctx, textRenderer, glyphOf(m.category), x + 6, y + 7, textColor);

        int switchX = x + w - 6 - 16;
        int dotsX = switchX - 3 - 14;
        boolean hasSettings = !m.settings.isEmpty() || m.keyHint != null;
        int nameMax = (hasSettings ? dotsX : switchX) - (x + 18) - 3;
        Fonts.draw(ctx, textRenderer, Fonts.trim(textRenderer, m.name, nameMax), x + 18, y + 7, textColor);

        Hit card = new Hit(x, y, w, CARD_H);
        card.left = m::toggle;
        card.right = () -> openModule = m;
        hits.add(card);

        if (hasSettings) {
            rrect(ctx, dotsX, y + 6, dotsX + 14, y + CARD_H - 6, 3, cPill());
            Fonts.draw(ctx, textRenderer, "...", dotsX + 3, y + 5, cText());
            Hit dots = new Hit(dotsX, y + 4, 14, CARD_H - 8);
            dots.left = () -> openModule = m;
            hits.add(dots);
        }
        drawSwitch(ctx, switchX, y + 7, on);
    }

    private void drawSwitch(DrawContext ctx, int x, int y, boolean on) {
        rrect(ctx, x, y, x + 16, y + 8, 4, on ? cAccent() : th().swOff);
        int kx = on ? x + 9 : x + 1;
        rrect(ctx, kx, y + 1, kx + 6, y + 7, 3, on ? th().knobOn : th().knobOff);
    }

    // ---- страница настроек функции

    private void drawSettingsPage(DrawContext ctx, Module m, int cx, int cy, int cw, int mx, int my) {
        rrect(ctx, cx, cy, cx + 64, cy + 16, 4, cPill());
        Fonts.draw(ctx, textRenderer, "< Back", cx + 8, cy + 4, cText());
        Hit back = new Hit(cx, cy, 64, 16);
        back.left = () -> openModule = null;
        hits.add(back);

        int y = cy + 22;

        // Включение функции
        rrect(ctx, cx, y, cx + cw, y + 20, 5, cCard());
        Fonts.draw(ctx, textRenderer, "Enabled", cx + 8, y + 6, cText());
        drawSwitch(ctx, cx + cw - 8 - 16, y + 6, m.isEnabled());
        Hit enable = new Hit(cx, y, cw, 20);
        enable.left = m::toggle;
        hits.add(enable);
        y += 24;

        for (Setting setting : m.settings) {
            y = drawSettingRow(ctx, m, setting, cx, y, cw);
        }

        if (m.keyHint != null) {
            Fonts.draw(ctx, textRenderer, "Hotkey: " + m.keyHint, cx + 4, y + 4, cDim());
        }
    }

    private int drawSettingRow(DrawContext ctx, Module owner, Setting setting, int x, int y, int w) {
        if (setting instanceof BoolSetting b) {
            rrect(ctx, x, y, x + w, y + 20, 5, cCard());
            Fonts.draw(ctx, textRenderer, b.name, x + 8, y + 6, cText());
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
            Fonts.draw(ctx, textRenderer, n.name, x + 8, y + 6, cText());
            String val = fmt(n);
            Fonts.draw(ctx, textRenderer, val, x + w - 8 - Fonts.width(textRenderer, val), y + 6, cDim());
            int tx = x + 8;
            int tw = w - 16;
            int ty = y + 21;
            rrect(ctx, tx, ty, tx + tw, ty + 4, 2, cPill());
            int filled = (int) (tw * (n.value - n.min) / (n.max - n.min));
            rrect(ctx, tx, ty, tx + Math.max(4, filled), ty + 4, 2, cAccent());
            rrect(ctx, tx + filled - 3, ty - 2, tx + filled + 3, ty + 6, 3, cAccent());
            Hit hit = new Hit(tx, y + 16, tw, 14);
            hit.slider = n;
            hit.owner = owner;
            hits.add(hit);
            return y + 36;
        }

        if (setting instanceof ModeSetting md) {
            rrect(ctx, x, y, x + w, y + 26, 5, cCard());
            Fonts.draw(ctx, textRenderer, md.name, x + 8, y + 9, cText());
            int total = 0;
            for (String mode : md.modes) total += Fonts.width(textRenderer, mode) + 12 + 3;
            int px = x + w - 8 - (total - 3);
            for (int i = 0; i < md.modes.size(); i++) {
                String mode = md.modes.get(i);
                int pw = Fonts.width(textRenderer, mode) + 12;
                boolean active = i == md.index;
                rrect(ctx, px, y + 5, px + pw, y + 21, 4, active ? cAccent() : cPill());
                Fonts.draw(ctx, textRenderer, mode, px + 6, y + 9, active ? cBg() : cDim());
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
                "Open or close menu: Right Shift",
                "Left click a card: toggle",
                "Right click or ... : settings",
                "Search: Tab key",
                "Colors and weather: Settings > Theme"
        };
        int y = cy + 4;
        for (String line : lines) {
            Fonts.draw(ctx, textRenderer, line, cx + 4, y, cDim());
            y += 13;
        }
    }

    // ---- страница тем

    private void drawThemePage(DrawContext ctx, int cx, int cy, int cw, int mx, int my) {
        Fonts.draw(ctx, textRenderer, "Pick a color theme", cx + 4, cy + 2, cDim());
        int colW = (cw - 2 * GAP) / 3;
        for (int i = 0; i < Theme.ALL.length; i++) {
            Theme t = Theme.ALL[i];
            int x = cx + (i % 3) * (colW + GAP);
            int y = cy + 16 + (i / 3) * 44;
            boolean active = i == themeIndex;
            if (active) {
                rrect(ctx, x - 1, y - 1, x + colW + 1, y + 39, 6, cAccent());
            }
            rrect(ctx, x, y, x + colW, y + 38, 5, cCard());
            if (inside(mx, my, x, y, colW, 38)) {
                rrect(ctx, x, y, x + colW, y + 38, 5, cHover());
            }
            Fonts.draw(ctx, textRenderer, t.name, x + 8, y + 6, cText());

            int sx = x + 8;
            int[] swatches = {t.bg, t.card, t.cardOn, t.accent};
            for (int col : swatches) {
                rrect(ctx, sx, y + 21, sx + 14, y + 33, 3, col | 0xFF000000);
                sx += 18;
            }
            final int index = i;
            Hit hit = new Hit(x, y, colW, 38);
            hit.left = () -> setTheme(index);
            hits.add(hit);
        }
    }

    // ---- фоновая анимация темы (дождь, снег, горы, звёзды)

    private static float rnd(int i, int k) {
        double v = Math.sin(i * 12.9898 + k * 78.233) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    private void drawEffect(DrawContext ctx, int wx, int wy) {
        Theme t = th();
        if (t.effect == Theme.NONE) return;

        double sec = System.currentTimeMillis() / 1000.0;
        int left = wx + 8;
        int right = wx + W - 8;
        int top = wy + 8;
        int bottom = wy + H - 8;
        int span = bottom - top;
        int ac = t.accent & 0x00FFFFFF;

        switch (t.effect) {
            case Theme.RAIN -> {
                int col = 0x70000000 | ac;
                for (int i = 0; i < 60; i++) {
                    float speed = 90f + 90f * rnd(i, 1);
                    int x = left + (int) (rnd(i, 2) * (right - left));
                    int y = top + (int) ((sec * speed + rnd(i, 3) * span) % span);
                    ctx.fill(x, y, x + 1, Math.min(bottom, y + 6), col);
                }
            }
            case Theme.SNOW -> {
                int col = 0xB0000000 | ac;
                for (int i = 0; i < 45; i++) {
                    float speed = 18f + 28f * rnd(i, 1);
                    int x = left + (int) (rnd(i, 2) * (right - left) + Math.sin(sec * 1.2 + i) * 6);
                    int y = top + (int) ((sec * speed + rnd(i, 3) * span) % span);
                    int size = rnd(i, 4) > 0.6f ? 3 : 2;
                    ctx.fill(x, y, x + size, Math.min(bottom, y + size), col);
                }
            }
            case Theme.MOUNTAINS -> {
                for (int layer = 0; layer < 2; layer++) {
                    int col = (layer == 0 ? 0x26000000 : 0x42000000) | ac;
                    for (int x = left; x < right; x += 2) {
                        double h = 26 + 18 * Math.sin(x * 0.018 + layer * 2.1)
                                + 12 * Math.sin(x * 0.047 + layer * 0.7)
                                + 6 * Math.sin(x * 0.11 + layer);
                        int height = Math.max(4, (int) (layer == 0 ? h * 1.3 : h * 0.8));
                        ctx.fill(x, bottom - height, x + 2, bottom, col);
                    }
                }
            }
            case Theme.STARS -> {
                for (int i = 0; i < 45; i++) {
                    int x = left + (int) (rnd(i, 2) * (right - left));
                    int y = top + (int) (rnd(i, 3) * span);
                    double tw = 0.5 + 0.5 * Math.sin(sec * 2 + i * 1.7);
                    int a = (int) (255 * (0.2 + 0.7 * tw));
                    ctx.fill(x, y, x + 1, y + 1, (a << 24) | 0x00FFFFFF);
                }
            }
            default -> {
            }
        }
    }

    // ---- косметика: плащи, костюмы, скины мечей

    private void drawCosmeticsPage(DrawContext ctx, int cx, int cy, int cw, int mx, int my) {
        String[] tabs = {"Capes", "Costumes", "Swords"};
        int tx = cx;
        for (int i = 0; i < tabs.length; i++) {
            int tw = Fonts.width(textRenderer, tabs[i]) + 16;
            boolean act = cosmeticTab == i;
            rrect(ctx, tx, cy, tx + tw, cy + 16, 4, act ? cSel() : cPill());
            Fonts.draw(ctx, textRenderer, tabs[i], tx + 8, cy + 4, act ? cText() : cDim());
            final int index = i;
            Hit hit = new Hit(tx, cy, tw, 16);
            hit.left = () -> cosmeticTab = index;
            hits.add(hit);
            tx += tw + 4;
        }

        Cosmetics.Item[] items = cosmeticTab == 0 ? Cosmetics.CAPES : cosmeticTab == 1 ? Cosmetics.COSTUMES : Cosmetics.SWORDS;
        boolean hasNone = cosmeticTab < 2;
        int total = items.length + (hasNone ? 1 : 0);
        int colW = (cw - 2 * GAP) / 3;
        int gy = cy + 24;

        for (int i = 0; i < total; i++) {
            boolean none = hasNone && i == 0;
            int itemIndex = hasNone ? i - 1 : i;
            Cosmetics.Item it = none ? null : items[itemIndex];

            int x = cx + (i % 3) * (colW + GAP);
            int y = gy + (i / 3) * 43;
            boolean active = cosmeticTab == 0 ? Cosmetics.capeIndex() == itemIndex
                    : cosmeticTab == 1 && Cosmetics.costumeIndex() == itemIndex;

            if (active) rrect(ctx, x - 1, y - 1, x + colW + 1, y + 39, 6, cAccent());
            rrect(ctx, x, y, x + colW, y + 38, 5, cCard());
            if (inside(mx, my, x, y, colW, 38)) rrect(ctx, x, y, x + colW, y + 38, 5, cHover());

            Fonts.draw(ctx, textRenderer, none ? "None" : it.name, x + 8, y + 6, cText());
            if (!none) {
                Fonts.draw(ctx, textRenderer, cosmeticTab == 2 ? "Resource pack" : active ? "Selected" : "Click to wear",
                        x + 8, y + 22, cDim());
                drawPreview(ctx, cosmeticTab, it, x + colW - 26, y + 7);
            } else {
                Fonts.draw(ctx, textRenderer, "Remove", x + 8, y + 22, cDim());
            }

            if (cosmeticTab < 2) {
                Hit hit = new Hit(x, y, colW, 38);
                hit.left = () -> {
                    if (cosmeticTab == 0) {
                        Cosmetics.setCape(active || none ? -1 : itemIndex);
                    } else {
                        Cosmetics.setCostume(active || none ? -1 : itemIndex);
                    }
                };
                hits.add(hit);
            }
        }

        int rows = (total + 2) / 3;
        int ny = gy + rows * 43 + 4;
        if (cosmeticTab == 2) {
            Fonts.draw(ctx, textRenderer, "Sword skins are resource packs.", cx + 4, ny, cDim());
            Fonts.draw(ctx, textRenderer, "Options > Resource Packs > enable \"Prorok Swords\".", cx + 4, ny + 12, cDim());
        } else {
            Fonts.draw(ctx, textRenderer, cosmeticTab == 0
                    ? "Capes show in third person (F5). Only you see them."
                    : "Costumes replace your skin. Only you see them.", cx + 4, ny, cDim());
        }
    }

    private void drawPreview(DrawContext ctx, int tab, Cosmetics.Item it, int x, int y) {
        int a = it.colors[0] | 0xFF000000;
        int b = it.colors[1] | 0xFF000000;
        int c = it.colors[2] | 0xFF000000;
        if (tab == 0) { // плащ
            ctx.fill(x + 3, y, x + 17, y + 12, a);
            ctx.fill(x + 3, y + 12, x + 17, y + 24, b);
            ctx.fill(x + 8, y + 9, x + 12, y + 13, c);
        } else if (tab == 1) { // костюм
            ctx.fill(x + 6, y, x + 14, y + 8, a);
            ctx.fill(x + 4, y + 9, x + 16, y + 21, b);
            ctx.fill(x + 4, y + 15, x + 16, y + 17, c);
        } else { // меч
            for (int k = 0; k < 5; k++) {
                ctx.fill(x + 3 + k * 3, y + 14 - k * 3, x + 6 + k * 3, y + 17 - k * 3, k < 2 ? c : (k < 4 ? b : a));
            }
            ctx.fill(x + 1, y + 19, x + 5, y + 23, c);
        }
    }

    // ---- конфиги

    private void button(DrawContext ctx, int x, int y, int w, String label, int mx, int my, Runnable action) {
        boolean hover = inside(mx, my, x, y, w, 16);
        rrect(ctx, x, y, x + w, y + 16, 4, hover ? cSel() : cPill());
        int tw = Fonts.width(textRenderer, label);
        Fonts.draw(ctx, textRenderer, label, x + (w - tw) / 2, y + 4, cText());
        Hit hit = new Hit(x, y, w, 16);
        hit.left = action;
        hits.add(hit);
    }

    private void drawConfigPage(DrawContext ctx, int cx, int cy, int cw, int mx, int my) {
        Fonts.draw(ctx, textRenderer, "Config name or share code", cx + 4, cy + 2, cDim());

        int fy = cy + 14;
        rrect(ctx, cx, fy, cx + cw, fy + 16, 4, cPill());
        boolean empty = cfgInput.isEmpty() && !cfgFocused;
        String shown = empty ? "Type a name or a share code..." : cfgInput + (cfgFocused ? "|" : "");
        Fonts.draw(ctx, textRenderer, Fonts.trim(textRenderer, shown, cw - 12), cx + 6, fy + 4, empty ? cDim() : cText());
        Hit field = new Hit(cx, fy, cw, 16);
        field.left = () -> cfgFocused = true;
        hits.add(field);

        int by = fy + 22;
        int bw = (cw - 4 * 4) / 5;
        String[] labels = {"Save", "Copy code", "Paste", "Publish", "Get code"};
        Runnable[] actions = {
                () -> ConfigManager.save(cfgInput),
                ConfigManager::copyToClipboard,
                ConfigManager::applyClipboard,
                ConfigManager::publish,
                () -> ConfigManager.download(cfgInput)
        };
        for (int i = 0; i < 5; i++) {
            button(ctx, cx + i * (bw + 4), by, bw, labels[i], mx, my, actions[i]);
        }

        String status = ConfigManager.status();
        Fonts.draw(ctx, textRenderer, Fonts.trim(textRenderer, status.isEmpty()
                ? "Publish uploads your config to a public service and gives a share code." : status, cw - 8),
                cx + 4, by + 22, status.isEmpty() ? cDim() : cAccent());

        Fonts.draw(ctx, textRenderer, "Saved configs (click: load, right click: delete)", cx + 4, by + 38, cDim());
        List<String> names = ConfigManager.listNames();
        int colW = (cw - 2 * GAP) / 3;
        int gy = by + 52;
        if (names.isEmpty()) {
            Fonts.draw(ctx, textRenderer, "No saved configs yet", cx + 4, gy + 2, cDim());
        }
        for (int i = 0; i < names.size() && i < 12; i++) {
            String name = names.get(i);
            int x = cx + (i % 3) * (colW + GAP);
            int y = gy + (i / 3) * 27;
            rrect(ctx, x, y, x + colW, y + 22, 5, cCard());
            if (inside(mx, my, x, y, colW, 22)) rrect(ctx, x, y, x + colW, y + 22, 5, cHover());
            Fonts.draw(ctx, textRenderer, Fonts.trim(textRenderer, name, colW - 16), x + 8, y + 7, cText());
            Hit hit = new Hit(x, y, colW, 22);
            hit.left = () -> ConfigManager.load(name);
            hit.right = () -> ConfigManager.delete(name);
            hits.add(hit);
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
        cfgFocused = false;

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
        if (cfgFocused && chr >= 32 && cfgInput.length() < 40) {
            cfgInput += chr;
            return true;
        }
        if (searchFocused && chr >= 32 && search.length() < 24) {
            search += chr;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (cfgFocused) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (!cfgInput.isEmpty()) cfgInput = cfgInput.substring(0, cfgInput.length() - 1);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_V && hasControlDown()) {
                String clip = client == null ? "" : client.keyboard.getClipboard();
                if (clip != null) {
                    String t = clip.trim();
                    cfgInput = t.length() > 40 ? t.substring(0, 40) : t;
                }
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER) {
                cfgFocused = false;
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) return true;
        }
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
    public void removed() {
        ConfigManager.saveLast();
        super.removed();
    }

    public static String themeName() {
        return Theme.ALL[themeIndex].name;
    }

    public static void applyThemeName(String name) {
        for (int i = 0; i < Theme.ALL.length; i++) {
            if (Theme.ALL[i].name.equalsIgnoreCase(name)) {
                setTheme(i);
                return;
            }
        }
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
