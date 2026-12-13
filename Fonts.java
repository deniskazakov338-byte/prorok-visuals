package com.prorok.visuals;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Шрифт интерфейса мода (Poppins). Значки, которых нет в Poppins, берутся из стандартного шрифта. */
public final class Fonts {
    public static final Identifier UI = Identifier.of("prorokvisuals", "ui");
    private static final Style STYLE = Style.EMPTY.withFont(UI);

    private Fonts() {}

    public static Text t(String s) {
        return Text.literal(s).setStyle(STYLE);
    }

    public static int width(TextRenderer r, String s) {
        return r.getWidth(t(s));
    }

    public static void draw(DrawContext c, TextRenderer r, String s, int x, int y, int color) {
        c.drawText(r, t(s), x, y, color, false);
    }

    /** Обрезает строку, чтобы она поместилась в заданную ширину. */
    public static String trim(TextRenderer r, String s, int max) {
        while (!s.isEmpty() && width(r, s) > max) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }
}
