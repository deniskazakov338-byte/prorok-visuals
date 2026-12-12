package com.prorok.visuals;

import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.GraphicsMode;
import net.minecraft.client.option.SimpleOption;

/** Пресеты графики. Меняют только локальные настройки клиента. */
public enum Preset {
    PERFORMANCE("Производительность", 8, 6, 10, GraphicsMode.FAST, CloudRenderMode.OFF,
            "DECREASED", false, 1, 0.6),
    BALANCED("Баланс", 12, 8, 16, GraphicsMode.FANCY, CloudRenderMode.FAST,
            "ALL", true, 2, 0.85),
    QUALITY("Качество", 18, 12, 24, GraphicsMode.FANCY, CloudRenderMode.FANCY,
            "ALL", true, 5, 1.0);

    public final String title;
    public final int viewDistance;
    /** Границы для динамической дальности прорисовки. */
    public final int minView;
    public final int maxView;
    private final GraphicsMode graphics;
    private final CloudRenderMode clouds;
    private final String particles;
    private final boolean smoothLighting;
    private final int biomeBlend;
    private final double entityDistance;

    Preset(String title, int viewDistance, int minView, int maxView, GraphicsMode graphics,
           CloudRenderMode clouds, String particles, boolean smoothLighting,
           int biomeBlend, double entityDistance) {
        this.title = title;
        this.viewDistance = viewDistance;
        this.minView = minView;
        this.maxView = maxView;
        this.graphics = graphics;
        this.clouds = clouds;
        this.particles = particles;
        this.smoothLighting = smoothLighting;
        this.biomeBlend = biomeBlend;
        this.entityDistance = entityDistance;
    }

    public Preset next() {
        Preset[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    public void apply(GameOptions o) {
        set(o.getViewDistance(), viewDistance);
        set(o.getGraphicsMode(), graphics);
        set(o.getCloudRenderMode(), clouds);
        setEnumByName(o.getParticles(), particles);
        set(o.getAo(), smoothLighting);
        set(o.getBiomeBlendRadius(), biomeBlend);
        set(o.getEntityDistanceScaling(), entityDistance);
        o.write();
    }

    /** Ставим значение только если оно отличается, чтобы не вызывать лишних перезагрузок. */
    public static <T> void set(SimpleOption<T> option, T value) {
        if (!option.getValue().equals(value)) {
            option.setValue(value);
        }
    }

    /** Ставит значение enum-настройки по имени константы (ALL, DECREASED, MINIMAL). */
    private static <E extends Enum<E>> void setEnumByName(SimpleOption<E> option, String name) {
        for (E constant : option.getValue().getDeclaringClass().getEnumConstants()) {
            if (constant.name().equals(name)) {
                set(option, constant);
                return;
            }
        }
    }
}
