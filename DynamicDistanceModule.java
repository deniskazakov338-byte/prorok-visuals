package com.prorok.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;

/** Подстраивает дальность прорисовки под целевой FPS. */
public class DynamicDistanceModule extends Module {
    private static final int COOLDOWN_TICKS = 100;

    public final NumberSetting targetFps = add(new NumberSetting("Целевой FPS", 60, 30, 144, 5));
    private int cooldown;

    public DynamicDistanceModule() {
        super("Авто-дальность", Category.VISUALS, false);
        this.keyHint = "L";
    }

    @Override
    public void onEnable() {
        cooldown = COOLDOWN_TICKS;
    }

    public void tick(MinecraftClient client) {
        if (!isEnabled()) return;
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        GameOptions options = client.options;
        int fps = client.getCurrentFps();
        int view = options.getViewDistance().getValue();
        int goal = (int) targetFps.value;
        Preset preset = ProrokVisualsClient.GRAPHICS.preset();

        if (fps < goal - 10 && view > preset.minView) {
            Preset.set(options.getViewDistance(), view - 1);
            cooldown = COOLDOWN_TICKS;
        } else if (fps > goal + 30 && view < preset.maxView) {
            Preset.set(options.getViewDistance(), view + 1);
            cooldown = COOLDOWN_TICKS;
        }
    }
}
