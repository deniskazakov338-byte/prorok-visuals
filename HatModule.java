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
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/** Светящаяся шляпа над головой твоего персонажа (чисто визуальная, видна только тебе). */
public class HatModule extends Module {
    public final ModeSetting style = add(new ModeSetting("Style", List.of("China Hat", "Halo"), 0));
    public final ModeSetting color = add(new ModeSetting("Color", List.of("Purple", "Blue", "White", "Red", "Rainbow"), 0));
    public final NumberSetting size = add(new NumberSetting("Size", 1.0, 0.5, 2.0, 0.1));
    public final NumberSetting beads = add(new NumberSetting("Beads", 4, 0, 8, 1));
    public final NumberSetting speed = add(new NumberSetting("Speed", 2, 1, 5, 1));
    public final BoolSetting firstPerson = add(new BoolSetting("First person", false));

    private static final int[][] COLORS = {
            {170, 90, 255}, {80, 190, 255}, {235, 235, 255}, {255, 70, 70}
    };
    private static final int SEGMENTS = 40;
    private static final int GLOW_SEGMENTS = 10;
    private static final int BEAD_TRAIL = 8;

    private final Vector3f right = new Vector3f();
    private final Vector3f up = new Vector3f();
    private Vec3d camLocal = Vec3d.ZERO;

    public HatModule() {
        super("Hat", Category.VISUALS, false);
    }

    public void renderWorld(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (!isEnabled() || player == null || client.world == null || player.isSpectator()) return;
        if (!firstPerson.value && client.options.getPerspective().isFirstPerson()) return;
        MatrixStack ms = context.matrixStack();
        if (ms == null) return;

        float pt = context.tickCounter().getTickDelta(false);
        Vec3d cam = context.camera().getPos();
        double px = MathHelper.lerp(pt, player.lastRenderX, player.getX());
        double py = MathHelper.lerp(pt, player.lastRenderY, player.getY());
        double pz = MathHelper.lerp(pt, player.lastRenderZ, player.getZ());

        camLocal = new Vec3d(cam.x - px, cam.y - py, cam.z - pz);
        Quaternionf rot = context.camera().getRotation();
        right.set(1f, 0f, 0f).rotate(rot);
        up.set(0f, 1f, 0f).rotate(rot);

        ms.push();
        ms.translate(px - cam.x, py - cam.y, pz - cam.z);
        Matrix4f mat = ms.peek().getPositionMatrix();

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        double t = System.currentTimeMillis() / 1000.0;
        float height = player.getHeight();
        float s = (float) size.value;

        double radius;
        double ringY;
        if (style.index == 0) {
            radius = 0.55 * s;
            ringY = height + 0.02 + Math.sin(t * 2.2) * 0.02;
            drawCone(mat, t, radius, ringY, 0.4f * s);
            ringRibbon(mat, radius, ringY, 0.035f * s, false, t, 190);
            ringRibbon(mat, radius, ringY, 0.012f * s, true, t, 255);
        } else {
            radius = 0.32 * s;
            ringY = height + 0.3 * s + Math.sin(t * 2.0) * 0.04;
            ringRibbon(mat, radius, ringY, 0.045f * s, false, t, 170);
            ringRibbon(mat, radius, ringY, 0.015f * s, true, t, 255);
        }
        drawBeads(mat, t, radius, ringY, s);

        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        ms.pop();
    }

    // ---------------------------------------------------------------- цвета

    /** Основной цвет; для радужного режима зависит от положения на ободке (offset 0..1) и от времени. */
    private int[] baseColor(double offset, double t) {
        if (color.index >= COLORS.length) {
            double h = (offset + t * 0.08 * speed.value) % 1.0;
            if (h < 0) h += 1.0;
            int rgb = MathHelper.hsvToRgb((float) h, 0.7f, 1.0f);
            return new int[]{(rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255};
        }
        return COLORS[color.index];
    }

    private static int[] lighten(int[] c) {
        return new int[]{
                Math.min(255, c[0] + (255 - c[0]) * 2 / 3),
                Math.min(255, c[1] + (255 - c[1]) * 2 / 3),
                Math.min(255, c[2] + (255 - c[2]) * 2 / 3)
        };
    }

    // ---------------------------------------------------------------- геометрия

    /** Полупрозрачный конус китайской шляпы: у ободка плотнее, к вершине прозрачнее. */
    private void drawCone(Matrix4f mat, double t, double radius, double rimY, float coneHeight) {
        float apexY = (float) rimY + coneHeight;
        BufferBuilder cone = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        for (int k = 0; k < SEGMENTS; k++) {
            double a0 = k * (Math.PI * 2 / SEGMENTS);
            double a1 = (k + 1) * (Math.PI * 2 / SEGMENTS);
            int[] c0 = baseColor(k / (double) SEGMENTS, t);
            int[] c1 = baseColor((k + 1) / (double) SEGMENTS, t);
            int[] cm = lighten(baseColor((k + 0.5) / SEGMENTS, t));
            cone.vertex(mat, 0f, apexY, 0f).color(cm[0], cm[1], cm[2], 45);
            cone.vertex(mat, (float) (Math.cos(a0) * radius), (float) rimY, (float) (Math.sin(a0) * radius))
                    .color(c0[0], c0[1], c0[2], 120);
            cone.vertex(mat, (float) (Math.cos(a1) * radius), (float) rimY, (float) (Math.sin(a1) * radius))
                    .color(c1[0], c1[1], c1[2], 120);
        }
        BufferRenderer.drawWithGlobalProgram(cone.end());
    }

    /** Светящийся ободок: лента, всегда повёрнутая лицом к камере (толщина одинакова на любой видеокарте). */
    private void ringRibbon(Matrix4f mat, double radius, double y, float halfWidth, boolean core, double t, int alpha) {
        BufferBuilder strip = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
        for (int k = 0; k <= SEGMENTS; k++) {
            double ang = k * (Math.PI * 2 / SEGMENTS);
            double cs = Math.cos(ang);
            double sn = Math.sin(ang);
            double x = cs * radius;
            double z = sn * radius;

            Vec3d side = new Vec3d(-sn, 0, cs).crossProduct(camLocal.subtract(x, y, z));
            double len = side.length();
            side = len < 1e-6 ? new Vec3d(halfWidth, 0, 0) : side.multiply(halfWidth / len);

            int[] c = baseColor(k / (double) SEGMENTS, t);
            if (core) c = lighten(c);
            strip.vertex(mat, (float) (x + side.x), (float) (y + side.y), (float) (z + side.z)).color(c[0], c[1], c[2], alpha);
            strip.vertex(mat, (float) (x - side.x), (float) (y - side.y), (float) (z - side.z)).color(c[0], c[1], c[2], alpha);
        }
        BufferRenderer.drawWithGlobalProgram(strip.end());
    }

    /** Светящиеся огоньки с хвостом бегут по ободку. */
    private void drawBeads(Matrix4f mat, double t, double radius, double y, float s) {
        int n = (int) beads.value;
        if (n <= 0) return;
        BufferBuilder tris = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        double angSpeed = speed.value * 1.4;
        for (int i = 0; i < n; i++) {
            double offset = i / (double) n;
            for (int j = 0; j < BEAD_TRAIL; j++) {
                double u = t - j * 0.03;
                double a = u * angSpeed + offset * Math.PI * 2;
                float x = (float) (Math.cos(a) * radius);
                float z = (float) (Math.sin(a) * radius);
                float k = 1f - j / (float) BEAD_TRAIL;

                int[] c = baseColor(offset, t);
                int[] l = lighten(c);
                glow(tris, mat, x, (float) y, z, 0.07f * s * (0.4f + 0.6f * k), c, k * 0.35f);
                if (j == 0) {
                    glow(tris, mat, x, (float) y, z, 0.13f * s, c, 0.5f);
                    glow(tris, mat, x, (float) y, z, 0.05f * s, l, 0.95f);
                }
            }
        }
        BufferRenderer.drawWithGlobalProgram(tris.end());
    }

    /** Мягкое пятно света, повёрнутое к камере. */
    private void glow(BufferBuilder b, Matrix4f mat, float x, float y, float z, float size, int[] c, float alpha) {
        int a = MathHelper.clamp((int) (255f * alpha), 0, 255);
        if (a <= 0) return;
        float px = right.x * size, py = right.y * size, pz = right.z * size;
        for (int k = 1; k <= GLOW_SEGMENTS; k++) {
            double ang = k * (Math.PI * 2 / GLOW_SEGMENTS);
            float cx = (float) Math.cos(ang) * size, cy = (float) Math.sin(ang) * size;
            float nx = right.x * cx + up.x * cy;
            float ny = right.y * cx + up.y * cy;
            float nz = right.z * cx + up.z * cy;
            b.vertex(mat, x, y, z).color(c[0], c[1], c[2], a);
            b.vertex(mat, x + px, y + py, z + pz).color(c[0], c[1], c[2], 0);
            b.vertex(mat, x + nx, y + ny, z + nz).color(c[0], c[1], c[2], 0);
            px = nx;
            py = ny;
            pz = nz;
        }
    }
}
