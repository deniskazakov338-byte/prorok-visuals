package com.prorok.visuals;

/** Разделы меню. */
public enum Category {
    MOVEMENT("Movement"),
    PLAYER("Player"),
    RENDER("Render"),
    MISC("Misc"),
    VISUALS("Visuals");

    public final String title;

    Category(String title) {
        this.title = title;
    }
}
