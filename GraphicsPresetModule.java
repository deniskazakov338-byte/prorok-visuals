package com.prorok.visuals;

import net.minecraft.client.MinecraftClient;

import java.util.List;

/** Пресеты графики: Быстро / Баланс / Красиво. */
public class GraphicsPresetModule extends Module {
    public final ModeSetting mode = add(new ModeSetting("Режим", List.of("Быстро", "Баланс", "Красиво"), 1));

    public GraphicsPresetModule() {
        super("Пресет графики", Category.VISUALS, false);
        this.keyHint = "K";
    }

    public Preset preset() {
        return Preset.values()[mode.index];
    }

    public void apply() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.options != null) {
            preset().apply(client.options);
        }
    }

    @Override
    public void onEnable() {
        apply();
    }

    @Override
    public void onSettingChanged(Setting setting) {
        if (isEnabled()) apply();
    }
}
