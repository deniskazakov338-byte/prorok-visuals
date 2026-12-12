package com.prorok.visuals;

/** Базовый класс функции (модуля). Функции будут добавляться позже. */
public class Module {
    public final String name;
    public final Category category;
    private boolean enabled;

    public Module(String name, Category category) {
        this.name = name;
        this.category = category;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void toggle() {
        enabled = !enabled;
        if (enabled) onEnable(); else onDisable();
    }

    protected void onEnable() {}

    protected void onDisable() {}
}
