package com.prorok.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

import java.util.List;

/** Свой прицел вместо стандартного. */
public class CrosshairModule extends Module {
    public final ModeSetting style = add(new ModeSetting("Стиль", List.of("Плюс", "Точка", "Круг", "Квадрат"), 0));
    public final ModeSetting color = add(new ModeSetting("Цвет", List.of("Белый", "Красный", "Зелёный", "Фиолет", "Голубой", "Радуга"), 0));
    public final NumberSetting size = add(new NumberSetting("Размер", 4, 1, 10, 1));
    public final NumberSetting thickness = add(new NumberSetting("Толщина", 1, 1, 4, 1));
    public final NumberSetting gap = add(new NumberSetting("Зазор", 2, 0, 8, 1));

    private static final int[] RGB = {0xFFFFFF, 0xFF4040, 0x55FF55, 0xAA5AFF, 0x50BEFF};

    public CrosshairModule() {
        super("Прицел", Category.RENDER, false);
    }

    private int argb() {
        if (color.index >= RGB.length) {
            float hue = (System.currentTimeMillis() % 4000L) / 4000f;
            return 0xFF000000 | MathHelper.hsvToRgb(hue, 0.8f, 1.0f);
        }
        return 0xFF000000 | RGB[color.index];
    }

    public void render(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!isEnabled() || client.options.hudHidden || client.currentScreen != null) return;
        if (!client.options.getPerspective().isFirstPerson()) return;

        int cx = ctx.getScaledWindowWidth() / 2;
        int cy = ctx.getScaledWindowHeight() / 2;
        int col = argb();
        int t = (int) thickness.value;
        int s = (int) size.value;
        int g = (int) gap.value;
        int half = t / 2;

        switch (style.index) {
            case 1 -> {
                int d = Math.max(2, s / 2);
                ctx.fill(cx - d / 2, cy - d / 2, cx - d / 2 + d, cy - d / 2 + d, col);
            }
            case 2 -> {
                double r = g + s;
                for (int deg = 0; deg < 360; deg += 8) {
                    double a = Math.toRadians(deg);
                    int px = cx + (int) Math.round(Math.cos(a) * r) - half;
                    int py = cy + (int) Math.round(Math.sin(a) * r) - half;
                    ctx.fill(px, py, px + t, py + t, col);
                }
            }
            case 3 -> {
                int r = g + s;
                ctx.fill(cx - r, cy - r, cx + r, cy - r + t, col);
                ctx.fill(cx - r, cy + r - t, cx + r, cy + r, col);
                ctx.fill(cx - r, cy - r, cx - r + t, cy + r, col);
                ctx.fill(cx + r - t, cy - r, cx + r, cy + r, col);
            }
            default -> {
                ctx.fill(cx - g - s, cy - half, cx - g, cy - half + t, col);
                ctx.fill(cx + g, cy - half, cx + g + s, cy - half + t, col);
                ctx.fill(cx - half, cy - g - s, cx - half + t, cy - g, col);
                ctx.fill(cx - half, cy + g, cx - half + t, cy + g + s, col);
            }
        }
    }
}
