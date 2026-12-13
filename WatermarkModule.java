package com.prorok.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;

import java.util.ArrayList;
import java.util.List;

/** Плашка-ватермарк в углу экрана: название мода, ник, FPS и пинг. */
public class WatermarkModule extends Module {
    public final BoolSetting showName = add(new BoolSetting("Name", true));
    public final BoolSetting showFps = add(new BoolSetting("FPS", true));
    public final BoolSetting showPing = add(new BoolSetting("Ping", true));
    public final NumberSetting posX = add(new NumberSetting("Position X, %", 0, 0, 100, 1));
    public final NumberSetting posY = add(new NumberSetting("Position Y, %", 0, 0, 100, 1));

    private static final String TITLE = "Prorok Visuals";
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GRAY = 0xFF969696;
    private static final int DOT = 0xFFB4B4C8;
    private static final int NAME = 0xFFA0A0B4;
    private static final int ICON = 0xFFE1E1FF;
    private static final int PAD = 5;
    private static final int HEIGHT = 15;

    private static class Part {
        final String text;
        final int color;

        Part(String text, int color) {
            this.text = text;
            this.color = color;
        }
    }

    public WatermarkModule() {
        super("Watermark", Category.VISUALS, true);
    }

    public void render(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!isEnabled() || client.player == null || client.world == null || client.options.hudHidden) return;

        List<Part> parts = new ArrayList<>();
        parts.add(new Part("✦", ICON));
        parts.add(new Part(" • ", DOT));
        parts.add(new Part(TITLE, WHITE));
        if (showName.value) {
            parts.add(new Part(" [" + client.player.getName().getString() + "]", NAME));
        }
        if (showFps.value) {
            parts.add(new Part(" • ", DOT));
            parts.add(new Part(String.valueOf(client.getCurrentFps()), WHITE));
            parts.add(new Part(" fps", GRAY));
        }
        if (showPing.value) {
            parts.add(new Part(" • ", DOT));
            parts.add(new Part(String.valueOf(ping(client)), WHITE));
            parts.add(new Part(" ms", GRAY));
        }

        int textWidth = 0;
        for (Part p : parts) textWidth += Fonts.width(client.textRenderer, p.text);
        int width = PAD * 2 + textWidth;

        int screenW = ctx.getScaledWindowWidth();
        int screenH = ctx.getScaledWindowHeight();
        int x = 4 + (int) ((screenW - width - 8) * posX.value / 100.0);
        int y = 4 + (int) ((screenH - HEIGHT - 8) * posY.value / 100.0);

        rrect(ctx, x, y, x + width, y + HEIGHT, 3, 0x80404046);
        rrect(ctx, x + 1, y + 1, x + width - 1, y + HEIGHT - 1, 2, 0xCC19191C);

        int cx = x + PAD;
        int ty = y + (HEIGHT - 8) / 2;
        for (Part p : parts) {
            Fonts.draw(ctx, client.textRenderer, p.text, cx, ty, p.color);
            cx += Fonts.width(client.textRenderer, p.text);
        }
    }

    private static int ping(MinecraftClient client) {
        if (client.getNetworkHandler() != null && client.player != null) {
            PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
            if (entry != null) return entry.getLatency();
        }
        return 0;
    }

    /** Скруглённый прямоугольник (радиус до 5). */
    private static void rrect(DrawContext c, int x1, int y1, int x2, int y2, int r, int color) {
        r = Math.min(r, Math.min((x2 - x1) / 2, (y2 - y1) / 2));
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(r * r - dy * dy));
            c.fill(x1 + inset, y1 + i, x2 - inset, y1 + i + 1, color);
            c.fill(x1 + inset, y2 - i - 1, x2 - inset, y2 - i, color);
        }
        c.fill(x1, y1 + r, x2, y2 - r, color);
    }
}
