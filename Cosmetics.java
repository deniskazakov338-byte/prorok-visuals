package com.prorok.visuals;

import net.minecraft.util.Identifier;

/** Плащи, костюмы и скины мечей. Плащи и костюмы видишь только ты (на экране у других они не меняются). */
public final class Cosmetics {
    private Cosmetics() {}

    public static final class Item {
        public final String name;
        public final String file;
        /** Цвета для картинки-превью в меню (0xRRGGBB). */
        public final int[] colors;

        Item(String name, String file, int... colors) {
            this.name = name;
            this.file = file;
            this.colors = colors;
        }
    }

    public static final Item[] CAPES = {
            new Item("Purple Night", "purple_night", 0x46197D, 0x0C0528, 0xFFFFFF),
            new Item("Frost", "frost", 0xD7F0FF, 0x5F9BD7, 0xFFFFFF),
            new Item("Inferno", "inferno", 0xFFD232, 0xBE190A, 0xFF7A1E),
            new Item("Emerald", "emerald", 0x19824B, 0x0A3C28, 0xE6BE3C),
            new Item("Royal", "royal", 0x233796, 0x0F1950, 0xEBC346),
            new Item("Sunset", "sunset", 0xFF963C, 0x6E32AA, 0xFF6496),
            new Item("Void", "void", 0x0A0514, 0x0A0514, 0xBE5AFF),
            new Item("Cherry", "cherry", 0xFFC3DC, 0xE1739F, 0xFFFFFF),
            new Item("Golden", "golden", 0xFFE16E, 0xCD961E, 0xFFF0A0),
            new Item("Rainbow", "rainbow", 0xE63232, 0x3CBE46, 0x3282E6),
    };

    public static final Item[] COSTUMES = {
            new Item("Frog", "frog", 0x55BE46, 0x55BE46, 0xC8EB82),
            new Item("Knight", "knight", 0xAAAFBC, 0xAAAFBC, 0x325FD2),
            new Item("Robot", "robot", 0x373C48, 0x69708C, 0x46E6FF),
            new Item("Ninja", "ninja", 0x1C1C22, 0x1C1C22, 0xCD2323),
            new Item("Pumpkin", "pumpkin", 0xEB8219, 0xC35F12, 0xFFEB5A),
            new Item("Ghost", "ghost", 0xF0F2FC, 0xF0F2FC, 0x141420),
    };

    /** Скины мечей: это ресурспаки, они включаются в настройках игры. */
    public static final Item[] SWORDS = {
            new Item("Frost", "frost", 0xE1F8FF, 0x82CDF0, 0x5A4638),
            new Item("Inferno", "inferno", 0xFFE178, 0xFF781E, 0x46281E),
            new Item("Void", "void", 0xD796FF, 0x823CC8, 0x231946),
            new Item("Emerald", "emerald", 0xBEFFD2, 0x46C878, 0x503C28),
            new Item("Golden", "golden", 0xFFF5AA, 0xF0C33C, 0x5A3C23),
    };

    private static int cape = -1;
    private static int costume = -1;

    public static int capeIndex() { return cape; }
    public static int costumeIndex() { return costume; }

    public static void setCape(int index) {
        cape = index >= 0 && index < CAPES.length ? index : -1;
    }

    public static void setCostume(int index) {
        costume = index >= 0 && index < COSTUMES.length ? index : -1;
    }

    public static Identifier capeTexture() {
        return cape < 0 ? null : Identifier.of("prorokvisuals", "textures/cape/" + CAPES[cape].file + ".png");
    }

    public static Identifier costumeTexture() {
        return costume < 0 ? null : Identifier.of("prorokvisuals", "textures/costume/" + COSTUMES[costume].file + ".png");
    }

    // Для сохранения в конфиге: по имени
    public static String capeName() { return cape < 0 ? "" : CAPES[cape].name; }
    public static String costumeName() { return costume < 0 ? "" : COSTUMES[costume].name; }

    public static void setCapeByName(String name) { setCape(indexOf(CAPES, name)); }
    public static void setCostumeByName(String name) { setCostume(indexOf(COSTUMES, name)); }

    private static int indexOf(Item[] items, String name) {
        for (int i = 0; i < items.length; i++) {
            if (items[i].name.equalsIgnoreCase(name)) return i;
        }
        return -1;
    }
}
