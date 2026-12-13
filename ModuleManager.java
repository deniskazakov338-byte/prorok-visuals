package com.prorok.visuals;

import java.util.ArrayList;
import java.util.List;

/** Список всех функций. Сейчас пустой: функции добавим позже через register(). */
public final class ModuleManager {
    private static final List<Module> MODULES = new ArrayList<>();

    private ModuleManager() {}

    public static void register(Module module) {
        MODULES.add(module);
    }

    public static List<Module> all() {
        return MODULES;
    }

    public static List<Module> byCategory(Category category) {
        List<Module> result = new ArrayList<>();
        for (Module m : MODULES) {
            if (m.category == category) result.add(m);
        }
        return result;
    }
}
