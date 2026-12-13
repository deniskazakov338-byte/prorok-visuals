package com.prorok.visuals;

import net.minecraft.client.MinecraftClient;

/** Приближение по удержанию клавиши (меняет только поле зрения на время удержания). */
public class ZoomModule extends Module {
    public final NumberSetting strength = add(new NumberSetting("Strength", 3, 1.5, 6, 0.5));
    public final BoolSetting smooth = add(new BoolSetting("Smooth", true));

    private boolean zooming;
    private int original;
    private double current;

    public ZoomModule() {
        super("Zoom", Category.RENDER, true);
        this.keyHint = "C";
    }

    public void tick(MinecraftClient client, boolean keyDown) {
        if (client.options == null) return;
        var fov = client.options.getFov();
        boolean want = isEnabled() && keyDown && client.currentScreen == null;

        if (want && !zooming) {
            zooming = true;
            original = fov.getValue();
            current = original;
        }
        if (!zooming) return;

        double target = want ? Math.max(30.0, original / strength.value) : original;
        current = smooth.value ? current + (target - current) * 0.35 : target;
        Preset.set(fov, (int) Math.round(current));

        if (!want && Math.abs(current - original) < 0.6) {
            Preset.set(fov, original);
            zooming = false;
        }
    }

    /** Вернуть обычное поле зрения (при выходе из мира и закрытии игры). */
    public void restore(MinecraftClient client) {
        if (zooming && client.options != null) {
            Preset.set(client.options.getFov(), original);
        }
        zooming = false;
    }
}
