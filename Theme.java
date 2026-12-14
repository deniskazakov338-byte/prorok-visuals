package com.prorok.visuals;

/** Цветовая тема меню. Цвета в формате 0xAARRGGBB. */
public final class Theme {
    public static final int NONE = 0;
    public static final int RAIN = 1;
    public static final int SNOW = 2;
    public static final int MOUNTAINS = 3;
    public static final int STARS = 4;

    public final String name;
    public final int bg, side, bar, card, cardOn, text, dim, sel, pill, accent, hover, swOff, knobOn, knobOff;
    public final int effect;

    private Theme(String name, int bg, int side, int bar, int card, int cardOn, int text, int dim,
                  int sel, int pill, int accent, int hover, int swOff, int knobOn, int knobOff, int effect) {
        this.name = name;
        this.bg = bg;
        this.side = side;
        this.bar = bar;
        this.card = card;
        this.cardOn = cardOn;
        this.text = text;
        this.dim = dim;
        this.sel = sel;
        this.pill = pill;
        this.accent = accent;
        this.hover = hover;
        this.swOff = swOff;
        this.knobOn = knobOn;
        this.knobOff = knobOff;
        this.effect = effect;
    }

    public static final Theme[] ALL = {
            new Theme("Dark", 0xF2101114, 0xFF050506, 0xFF0A0A0C, 0xFF111114, 0xFF1F1F25, 0xFFF2F2F5, 0xFF6E6E78,
                    0xFF1B1B1F, 0xFF202026, 0xFFF2F2F5, 0x18FFFFFF, 0xFF34343B, 0xFF101114, 0xFF8E8E98, NONE),
            new Theme("Light", 0xF2EDEDF0, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFE2E2E7, 0xFFFFFFFF, 0xFF18181B, 0xFF8A8A94,
                    0xFFE6E6EA, 0xFFD2D2D8, 0xFF18181B, 0x14000000, 0xFFC4C4CC, 0xFFFFFFFF, 0xFFFFFFFF, NONE),
            new Theme("Rain", 0xF2111A24, 0xFF0A1118, 0xFF0C141C, 0xFF14202C, 0xFF1E3446, 0xFFE6F1FA, 0xFF6F8798,
                    0xFF1A2C3B, 0xFF1F3040, 0xFF5AA9E6, 0x18FFFFFF, 0xFF2A3E50, 0xFF0C141C, 0xFF7D94A6, RAIN),
            new Theme("Snow", 0xF2E8F1F8, 0xFFF7FBFF, 0xFFF2F8FD, 0xFFDCE9F3, 0xFFFFFFFF, 0xFF1B2A38, 0xFF7A8FA0,
                    0xFFD3E4F0, 0xFFC9DCE9, 0xFF4A90C8, 0x14000000, 0xFFB9CEDD, 0xFFFFFFFF, 0xFFFFFFFF, SNOW),
            new Theme("Mountains", 0xF21A2420, 0xFF0E1512, 0xFF121B17, 0xFF1B2A24, 0xFF2A4036, 0xFFE8F0EA, 0xFF7B9186,
                    0xFF22352C, 0xFF2A3F35, 0xFF7FD6A0, 0x18FFFFFF, 0xFF34483E, 0xFF0E1512, 0xFF8AA396, MOUNTAINS),
            new Theme("Sunset", 0xF2241824, 0xFF140C14, 0xFF1A101A, 0xFF2A1C2C, 0xFF43283C, 0xFFFBEFEA, 0xFF9C8090,
                    0xFF362234, 0xFF3A2638, 0xFFFF8A5B, 0x18FFFFFF, 0xFF4A3448, 0xFF140C14, 0xFFA88C9C, MOUNTAINS),
            new Theme("Ocean", 0xF20C1B2A, 0xFF07111B, 0xFF0A1622, 0xFF11263A, 0xFF1A3C58, 0xFFE4F4FA, 0xFF6B8CA0,
                    0xFF163248, 0xFF1B3850, 0xFF3DD6D0, 0x18FFFFFF, 0xFF2A4560, 0xFF07111B, 0xFF7FA0B4, NONE),
            new Theme("Aurora", 0xF20F0E1E, 0xFF080714, 0xFF0B0A18, 0xFF16142C, 0xFF251F4A, 0xFFEFEAFF, 0xFF8079A6,
                    0xFF1E1A3C, 0xFF231F44, 0xFFA06BFF, 0x18FFFFFF, 0xFF35305C, 0xFF080714, 0xFF9B94C4, STARS)
    };
}
