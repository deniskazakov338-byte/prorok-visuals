package com.prorok.visuals;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Красивый эффект на месте существа, которое ты только что убил (чисто визуальный). */
public class KillEffectModule extends Module {
    public final ModeSetting style = add(new ModeSetting("Style", List.of("Portal", "Burst", "Rings", "Drone"), 0));
    public final ModeSetting color = add(new ModeSetting("Color", List.of("Purple", "Blue", "White", "Red"), 0));
    public final NumberSetting size = add(new NumberSetting("Size", 1.5, 0.5, 4.0, 0.5));
    public final NumberSetting duration = add(new NumberSetting("Duration", 1.5, 0.8, 3.0, 0.1));
    public final BoolSetting playersOnly = add(new BoolSetting("Players only", false));

    private static final int[][] COLORS = {
            {170, 90, 255}, {80, 190, 255}, {235, 235, 255}, {255, 70, 70}
    };

    private static class Effect {
        final double x, y, z;
        final float height;
        final long start;
        final long seed;

        Effect(double x, double y, double z, float height, long start) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.height = height;
            this.start = start;
            this.seed = start ^ Double.doubleToLongBits(x * 31 + z);
        }
    }

    private final List<Effect> effects = new ArrayList<>();
    private LivingEntity tracked;
    private long trackedMs;

    public KillEffectModule() {
        super("Kill Effect", Category.VISUALS, false);
    }

    /** Вызывается, когда игрок бьёт существо. */
    public void onAttack(Entity entity) {
        if (isEnabled() && entity instanceof LivingEntity living) {
            tracked = living;
            trackedMs = System.currentTimeMillis();
        }
    }

    public void tick(MinecraftClient client) {
        if (!isEnabled() || client.player == null) {
            effects.clear();
            tracked = null;
            return;
        }
        if (tracked == null) return;

        long now = System.currentTimeMillis();
        if (now - trackedMs > 4000L) {
            tracked = null;
            return;
        }
        if (tracked.isDead()) {
            if (!playersOnly.value || tracked instanceof PlayerEntity) {
                effects.add(new Effect(tracked.getX(), tracked.getY(), tracked.getZ(), tracked.getHeight(), now));
            }
            tracked = null;
        }
    }

    public void renderWorld(WorldRenderContext context) {
        if (!isEnabled() || effects.isEmpty()) return;
        MatrixStack ms = context.matrixStack();
        if (ms == null) return;

        long now = System.currentTimeMillis();
        long lifeMs = lifeMs();
        effects.removeIf(e -> now - e.start > lifeMs);
        if (effects.isEmpty()) return;

        Vec3d cam = context.camera().getPos();
        int[] base = COLORS[color.index];
        int lr = Math.min(255, base[0] + (255 - base[0]) * 2 / 3);
        int lg = Math.min(255, base[1] + (255 - base[1]) * 2 / 3);
        int lb = Math.min(255, base[2] + (255 - base[2]) * 2 / 3);

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        for (Effect e : effects) {
            float t = MathHelper.clamp((now - e.start) / (float) lifeMs, 0f, 1f);
            float alpha = Math.min(1f, t * 8f) * (1f - t) * (1f - t * 0.3f);

            ms.push();
            ms.translate(e.x - cam.x, e.y - cam.y, e.z - cam.z);
            Matrix4f mat = ms.peek().getPositionMatrix();

            switch (style.index) {
                case 1 -> drawBurst(mat, e, t, alpha, base, lr, lg, lb);
                case 2 -> drawRings(mat, e, t, alpha, base, lr, lg, lb);
                case 3 -> drawDrone(mat, e, t, now);
                default -> drawPortal(mat, e, t, alpha, now, base, lr, lg, lb);
            }
            ms.pop();
        }

        RenderSystem.lineWidth(1.0f);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
    }

    private static float ease(float t) {
        float inv = 1f - MathHelper.clamp(t, 0f, 1f);
        return 1f - inv * inv * inv;
    }

    /** Воронка-портал: три закрученные спирали и расширяющееся кольцо на земле. */
    private void drawPortal(Matrix4f mat, Effect e, float t, float alpha, long now,
                            int[] base, int lr, int lg, int lb) {
        double time = now / 1000.0;
        float open = ease(t * 3f);
        float maxR = (float) size.value * 0.9f * open;
        float h = e.height * 1.6f + 0.4f;

        List<List<float[]>> arms = new ArrayList<>();
        for (int arm = 0; arm < 3; arm++) {
            List<float[]> pts = new ArrayList<>();
            for (int j = 0; j <= 28; j++) {
                float s = j / 28f;
                float r = maxR * (1f - s * 0.85f);
                double ang = time * 3.0 + s * Math.PI * 3.0 + arm * (Math.PI * 2 / 3);
                pts.add(new float[]{(float) (Math.cos(ang) * r), s * h * open, (float) (Math.sin(ang) * r),
                        alpha * (0.3f + 0.7f * (1f - s))});
            }
            arms.add(pts);
        }

        List<float[]> ring = new ArrayList<>();
        float ringR = (float) size.value * 1.2f * ease(t);
        for (int k = 0; k <= 48; k++) {
            double a = k * (Math.PI * 2 / 48);
            ring.add(new float[]{(float) (Math.cos(a) * ringR), 0.02f, (float) (Math.sin(a) * ringR), alpha * (1f - t)});
        }

        RenderSystem.lineWidth(3.0f);
        for (List<float[]> arm : arms) strip(mat, arm, base[0], base[1], base[2]);
        strip(mat, ring, base[0], base[1], base[2]);
        RenderSystem.lineWidth(1.5f);
        for (List<float[]> arm : arms) strip(mat, arm, lr, lg, lb);
        strip(mat, ring, lr, lg, lb);
    }

    /** Лучи, разлетающиеся во все стороны из центра. */
    private void drawBurst(Matrix4f mat, Effect e, float t, float alpha, int[] base, int lr, int lg, int lb) {
        Random rng = new Random(e.seed);
        float len = (float) size.value * 1.6f * ease(t);
        float cy = e.height * 0.5f;

        RenderSystem.lineWidth(2.5f);
        BufferBuilder lines = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        for (int i = 0; i < 16; i++) {
            double a = rng.nextDouble() * Math.PI * 2;
            double el = (rng.nextDouble() - 0.3) * Math.PI * 0.8;
            float dx = (float) (Math.cos(a) * Math.cos(el));
            float dy = (float) Math.sin(el);
            float dz = (float) (Math.sin(a) * Math.cos(el));
            float l = len * (0.6f + 0.4f * rng.nextFloat());
            float sag = 0.6f * t * t;

            lines.vertex(mat, dx * l * 0.25f, cy + dy * l * 0.25f, dz * l * 0.25f)
                    .color(lr, lg, lb, MathHelper.clamp((int) (255f * alpha), 0, 255));
            lines.vertex(mat, dx * l, cy + dy * l - sag, dz * l)
                    .color(base[0], base[1], base[2], 0);
        }
        BufferRenderer.drawWithGlobalProgram(lines.end());
    }

    /** Несколько колец, поднимающихся и расходящихся друг за другом. */
    private void drawRings(Matrix4f mat, Effect e, float t, float alpha, int[] base, int lr, int lg, int lb) {
        for (int k = 0; k < 3; k++) {
            float tt = MathHelper.clamp(t * 1.5f - k * 0.2f, 0f, 1f);
            if (tt <= 0f) continue;
            float r = (float) size.value * 0.8f * ease(tt);
            float y = e.height * (0.1f + 0.35f * k) + tt * 0.3f;
            float a = alpha * (1f - tt);

            List<float[]> ring = new ArrayList<>();
            for (int i = 0; i <= 40; i++) {
                double ang = i * (Math.PI * 2 / 40);
                ring.add(new float[]{(float) (Math.cos(ang) * r), y, (float) (Math.sin(ang) * r), a});
            }
            RenderSystem.lineWidth(3.0f);
            strip(mat, ring, base[0], base[1], base[2]);
            RenderSystem.lineWidth(1.5f);
            strip(mat, ring, lr, lg, lb);
        }
    }


    /** Дрону нужно больше времени на пролёт и взрыв. */
    private long lifeMs() {
        long base = (long) (duration.value * 1000.0);
        return style.index == 3 ? Math.max(base, 2200L) : base;
    }

    private static float[] xf(float[] o, float[] r, float[] u, float[] f, float lx, float ly, float lz, float s) {
        lx *= s;
        ly *= s;
        lz *= s;
        return new float[]{
                o[0] + r[0] * lx + u[0] * ly + f[0] * lz,
                o[1] + r[1] * lx + u[1] * ly + f[1] * lz,
                o[2] + r[2] * lx + u[2] * ly + f[2] * lz, 1f};
    }

    private static float[] pt(float[] p, float a) {
        return new float[]{p[0], p[1], p[2], a};
    }

    /** Дрон-«летающее крыло» прилетает издалека, падает на цель и взрывается. */
    private void drawDrone(Matrix4f mat, Effect e, float t, long now) {
        final float flightEnd = 0.55f;
        float scale = (float) size.value;
        float cy = e.height * 0.5f;

        double ang = Math.floorMod(e.seed, 360L) * Math.PI / 180.0;
        float dx = (float) Math.cos(ang);
        float dz = (float) Math.sin(ang);
        float sx = -dx * 16f, sy = cy + 9f, sz = -dz * 16f;

        if (t < flightEnd) {
            float p = t / flightEnd;
            float k = p * p * 0.35f + p * 0.65f;
            float[] pos = {sx * (1 - k), cy + (sy - cy) * (1 - k), sz * (1 - k)};

            float fx = -sx, fy = cy - sy, fz = -sz;
            float fl = (float) Math.sqrt(fx * fx + fy * fy + fz * fz);
            float[] f = {fx / fl, fy / fl, fz / fl};
            float rx = f[2], rz = -f[0];
            float rl = (float) Math.sqrt(rx * rx + rz * rz);
            float[] r = {rx / rl, 0f, rz / rl};
            float[] u = {
                    f[1] * r[2] - f[2] * r[1],
                    f[2] * r[0] - f[0] * r[2],
                    f[0] * r[1] - f[1] * r[0]};

            float s = 0.45f * scale;
            List<float[]> wing = new ArrayList<>();
            wing.add(xf(pos, r, u, f, 0f, 0f, 1.0f, s));
            wing.add(xf(pos, r, u, f, -1.0f, 0f, -0.8f, s));
            wing.add(xf(pos, r, u, f, 1.0f, 0f, -0.8f, s));
            wing.add(xf(pos, r, u, f, 0f, 0f, 1.0f, s));
            List<float[]> spine = List.of(
                    xf(pos, r, u, f, 0f, 0f, 1.0f, s), xf(pos, r, u, f, 0f, 0f, -0.8f, s));
            List<float[]> finL = List.of(
                    xf(pos, r, u, f, -1.0f, 0f, -0.8f, s), xf(pos, r, u, f, -1.0f, 0.3f, -0.95f, s));
            List<float[]> finR = List.of(
                    xf(pos, r, u, f, 1.0f, 0f, -0.8f, s), xf(pos, r, u, f, 1.0f, 0.3f, -0.95f, s));

            double w = now / 1000.0 * 40.0;
            float px = (float) Math.cos(w) * 0.25f, py = (float) Math.sin(w) * 0.25f;
            List<float[]> prop = List.of(
                    xf(pos, r, u, f, px, py, -0.9f, s), xf(pos, r, u, f, -px, -py, -0.9f, s));

            // Дымный след позади
            List<float[]> trail = new ArrayList<>();
            for (int i = 0; i <= 14; i++) {
                float back = i * 0.35f * scale;
                trail.add(new float[]{pos[0] - f[0] * back, pos[1] - f[1] * back, pos[2] - f[2] * back,
                        0.9f * (1f - i / 14f)});
            }

            wing.replaceAll(a -> pt(a, 1f));
            spine = mapAlpha(spine, 1f);
            finL = mapAlpha(finL, 1f);
            finR = mapAlpha(finR, 1f);
            prop = mapAlpha(prop, 0.8f);

            RenderSystem.lineWidth(3.5f);
            strip(mat, trail, 255, 140, 40);
            RenderSystem.lineWidth(3.0f);
            strip(mat, wing, 170, 170, 185);
            strip(mat, spine, 170, 170, 185);
            strip(mat, finL, 170, 170, 185);
            strip(mat, finR, 170, 170, 185);
            RenderSystem.lineWidth(1.6f);
            strip(mat, trail, 255, 230, 170);
            strip(mat, wing, 240, 240, 250);
            strip(mat, spine, 240, 240, 250);
            strip(mat, finL, 240, 240, 250);
            strip(mat, finR, 240, 240, 250);
            strip(mat, prop, 255, 255, 255);
            return;
        }

        // Взрыв
        float q = (t - flightEnd) / (1f - flightEnd);
        float fade = (float) Math.pow(1f - q, 1.2);
        float radius = scale * 2.4f * ease(q);

        List<List<float[]>> rings = new ArrayList<>();
        for (int plane = 0; plane < 3; plane++) {
            List<float[]> ring = new ArrayList<>();
            for (int i = 0; i <= 40; i++) {
                double a = i * (Math.PI * 2 / 40);
                float c = (float) Math.cos(a) * radius, sn = (float) Math.sin(a) * radius;
                switch (plane) {
                    case 0 -> ring.add(new float[]{c, cy, sn, fade});
                    case 1 -> ring.add(new float[]{c, cy + sn, 0f, fade});
                    default -> ring.add(new float[]{0f, cy + sn, c, fade});
                }
            }
            rings.add(ring);
        }
        RenderSystem.lineWidth(3.5f);
        for (List<float[]> ring : rings) strip(mat, ring, 255, 120, 30);
        RenderSystem.lineWidth(1.8f);
        for (List<float[]> ring : rings) strip(mat, ring, 255, 225, 150);

        // Искры во все стороны
        Random rng = new Random(e.seed);
        RenderSystem.lineWidth(2.2f);
        BufferBuilder lines = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        for (int i = 0; i < 22; i++) {
            double a = rng.nextDouble() * Math.PI * 2;
            double el = (rng.nextDouble() - 0.3) * Math.PI * 0.9;
            float ddx = (float) (Math.cos(a) * Math.cos(el));
            float ddy = (float) Math.sin(el);
            float ddz = (float) (Math.sin(a) * Math.cos(el));
            float l = radius * (0.7f + 0.5f * rng.nextFloat());
            float sag = 0.8f * q * q;
            lines.vertex(mat, ddx * l * 0.5f, cy + ddy * l * 0.5f - sag * 0.5f, ddz * l * 0.5f)
                    .color(255, 225, 150, MathHelper.clamp((int) (255f * fade), 0, 255));
            lines.vertex(mat, ddx * l, cy + ddy * l - sag, ddz * l)
                    .color(255, 120, 30, 0);
        }
        BufferRenderer.drawWithGlobalProgram(lines.end());
    }

    private static List<float[]> mapAlpha(List<float[]> pts, float a) {
        List<float[]> out = new ArrayList<>();
        for (float[] p : pts) out.add(pt(p, a));
        return out;
    }

    private static void strip(Matrix4f mat, List<float[]> pts, int r, int g, int b) {
        if (pts.size() < 2) return;
        BufferBuilder line = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);
        for (float[] p : pts) {
            int a = MathHelper.clamp((int) (255f * p[3]), 0, 255);
            line.vertex(mat, p[0], p[1], p[2]).color(r, g, b, a);
        }
        BufferRenderer.drawWithGlobalProgram(line.end());
    }
}
