package com.prorok.visuals;

import java.util.List;

/** Список режимов (выбирается один). */
public class ModeSetting extends Setting {
    public final List<String> modes;
    public int index;

    public ModeSetting(String name, List<String> modes, int index) {
        super(name);
        this.modes = modes;
        this.index = index;
    }

    public String current() {
        return modes.get(index);
    }
}
