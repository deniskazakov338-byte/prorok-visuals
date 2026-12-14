package com.prorok.visuals;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** Светящийся след за твоим персонажем (чисто визуальный, только для тебя). */
public class TrailsModule extends Module {
    public final ModeSetting style = add(new ModeSetting("Style", List.of("Line", "Ribbon", "Helix"), 0));
    public final ModeSetting color = add(new ModeSetting("Color", List.of("Purple", "Blue", "White", "Red", "Rainbow"), 0));
    public final ModeSetting height = add(new ModeSetting("Height", List.of("Feet", "Waist", "Head"), 0));
    public final NumberSetting length = add(new NumberSetting("Length, s", 1.5, 0.5, 4.0, 0.5));
    public final NumberSetting width = add(new NumberSetting("Width", 3, 1, 6, 1));
    public final BoolSetting sprintOnly = add(new BoolSetting("Sprint only", true));

    private static final int[][] COLORS = {
            {170, 90, 255}, {80, 190, 255}, {235, 235, 255}, {255, 70, 70}
    };
    private static final double[] HEIGHTS = {0.05, 0.9, 1.7};

    private static class P {
        final double x, y, z;
        final long time;

        P(double x, double y, double z, long time) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.time = time;
        }
    }

    private final List<P> points = new ArrayList<>();

    public TrailsModule() {
        super("Trails", Category.VISUALS, false);
    }

    public void renderWorld(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (!isEnabled() || player == null) {
            points.clear();
            return;
        }
        MatrixStack ms = context.matrixStack();
        if (ms == null) return;

        long now = System.currentTimeMillis();
        long lifeMs = (long) (length.value * 1000.0);
        points.removeIf(p -> now - p.time > lifeMs);

        float pt = context.tickCounter().getTickDelta(false);
        double px = MathHelper.lerp(pt, player.lastRenderX, player.getX());
        double py = MathHelper.lerp(pt, player.lastRenderY, player.getY()) + HEIGHTS[height.index];
        double pz = MathHelper.lerp(pt, player.lastRenderZ, player.getZ());

        boolean allowed = !sprintOnly.value || player.isSprinting();
        if (allowed) {
            P last = points.isEmpty() ? null : points.get(points.size() - 1);
            if (last == null || dist(last, px, py, pz) >= 0.08) {
                points.add(new P(px, py, pz, now));
            }
        }
        if (points.size() < 2) return;

        Vec3d cam = context.camera().getPos();

        // Точки следа плюс текущая позиция игрока как «голова»
        int n = points.size() + 1;
        double[][] pos = new double[n][3];
        float[] alpha = new float[n];
        int[][] cols = new int[n][3];
        for (int i = 0; i < n; i++) {
            if (i < points.size()) {
                P p = points.get(i);
                pos[i] = new double[]{p.x, p.y, p.z};
                alpha[i] = MathHelper.clamp(1f - (now - p.time) / (float) lifeMs, 0f, 1f);
            } else {
                pos[i] = new double[]{px, py, pz};
                alpha[i] = 1f;
            }
            cols[i] = colorAt(i, now);
        }

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        Matrix4f mat = ms.peek().getPositionMatrix();

        float w = (float) width.value;
        switch (style.index) {
            case 1 -> drawRibbon(mat, cam, pos, alpha, cols, w);
            case 2 -> drawHelix(mat, cam, pos, alpha, cols, now, w);
            default -> {
                RenderSystem.lineWidth(w);
                strip(mat, cam, pos, alpha, cols, 0.0f, 0.0, 0.0, 0.0, 0.8f);
                RenderSystem.lineWidth(Math.max(1f, w * 0.5f));
                strip(mat, cam, pos, alpha, cols, 0.6f, 0.0, 0.0, 0.0, 1.0f);
            }
        }

        RenderSystem.lineWidth(1.0f);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
    }

    private static double dist(P p, double x, double y, double z) {
        double dx = p.x - x, dy = p.y - y, dz = p.z - z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private int[] colorAt(int index, long now) {
        if (color.index >= COLORS.length) {
            float hue = ((index * 0.03f) + (now % 3000L) / 3000f) % 1f;
            int rgb = MathHelper.hsvToRgb(hue, 0.75f, 1.0f);
            return new int[]{(rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255};
        }
        return COLORS[color.index];
    }

    /** Лента: вертикальная полоса вдоль пути. */
    private void drawRibbon(Matrix4f mat, Vec3d cam, double[][] pos, float[] alpha, int[][] cols, float w) {
        int n = pos.length;
        BufferBuilder band = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
        for (int i = 0; i < n; i++) {
            int a = MathHelper.clamp((int) (140f * alpha[i]), 0, 255);
            float x = (float) (pos[i][0] - cam.x);
            float y = (float) (pos[i][1] - cam.y);
            float z = (float) (pos[i][2] - cam.z);
            band.vertex(mat, x, y, z).color(cols[i][0], cols[i][1], cols[i][2], a);
            band.vertex(mat, x, y + 0.5f, z).color(cols[i][0], cols[i][1], cols[i][2], a / 3);
        }
        BufferRenderer.drawWithGlobalProgram(band.end());

        RenderSystem.lineWidth(Math.max(1f, w * 0.6f));
        strip(mat, cam, pos, alpha, cols, 0.6f, 0.0, 0.0, 0.0, 1.0f);
        strip(mat, cam, pos, alpha, cols, 0.6f, 0.0, 0.5, 0.0, 0.7f);
    }

    /** Две закрученные нити вокруг пути. */
    private void drawHelix(Matrix4f mat, Vec3d cam, double[][] pos, float[] alpha, int[][] cols, long now, float w) {
        int n = pos.length;
        double time = now / 1000.0;
        for (int strand = 0; strand < 2; strand++) {
            double[][] shifted = new double[n][3];
            for (int i = 0; i < n; i++) {
                int a = Math.max(0, i - 1);
                int b = Math.min(n - 1, i + 1);
                double dx = pos[b][0] - pos[a][0];
                double dz = pos[b][2] - pos[a][2];
                double len = Math.sqrt(dx * dx + dz * dz);
                double nx = len > 1e-6 ? -dz / len : 1.0;
                double nz = len > 1e-6 ? dx / len : 0.0;
                double phase = i * 0.55 + time * 8.0 + strand * Math.PI;
                double r = 0.22;
                shifted[i][0] = pos[i][0] + nx * Math.cos(phase) * r;
                shifted[i][1] = pos[i][1] + Math.sin(phase) * r;
                shifted[i][2] = pos[i][2] + nz * Math.cos(phase) * r;
            }
            RenderSystem.lineWidth(w);
            strip(mat, cam, shifted, alpha, cols, 0.0f, 0.0, 0.0, 0.0, 0.8f);
            RenderSystem.lineWidth(Math.max(1f, w * 0.5f));
            strip(mat, cam, shifted, alpha, cols, 0.6f, 0.0, 0.0, 0.0, 1.0f);
        }
    }

    /** Ломаная линия; whiten (0..1) подмешивает белый, alphaMul — общая прозрачность. */
    private static void strip(Matrix4f mat, Vec3d cam, double[][] pos, float[] alpha, int[][] cols,
                              float whiten, double ox, double oy, double oz, float alphaMul) {
        BufferBuilder line = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);
        for (int i = 0; i < pos.length; i++) {
            int r = (int) (cols[i][0] + (255 - cols[i][0]) * whiten);
            int g = (int) (cols[i][1] + (255 - cols[i][1]) * whiten);
            int b = (int) (cols[i][2] + (255 - cols[i][2]) * whiten);
            int a = MathHelper.clamp((int) (255f * alpha[i] * alphaMul), 0, 255);
            line.vertex(mat, (float) (pos[i][0] + ox - cam.x), (float) (pos[i][1] + oy - cam.y),
                    (float) (pos[i][2] + oz - cam.z)).color(r, g, b, a);
        }
        BufferRenderer.drawWithGlobalProgram(line.end());
    }
}
