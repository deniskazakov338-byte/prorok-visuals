package com.prorok.visuals;

import java.util.ArrayList;
import java.util.List;

/** Базовый класс функции (модуля). */
public class Module {
    public final String name;
    public final Category category;
    public final List<Setting> settings = new ArrayList<>();
    /** Развёрнуты ли настройки в меню. */
    public boolean expanded;
    /** Подсказка с клавишей быстрого доступа (только для показа в меню). */
    public String keyHint;
    private boolean enabled;

    public Module(String name, Category category, boolean enabledByDefault) {
        this.name = name;
        this.category = category;
        this.enabled = enabledByDefault;
    }

    public <T extends Setting> T add(T setting) {
        settings.add(setting);
        return setting;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean value) {
        if (enabled == value) return;
        enabled = value;
        if (enabled) onEnable(); else onDisable();
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    public void onEnable() {}

    public void onDisable() {}

    public void onSettingChanged(Setting setting) {}
}
