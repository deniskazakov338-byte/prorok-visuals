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
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Красивые эффекты вокруг существа, на которое наведён прицел.
 * Рисуются напрямую (не зависят от настроек частиц), работают только для
 * видимой цели под прицелом: не просвечивают стены и не показывают невидимых.
 */
public class TargetEffectsModule extends Module {
    public final ModeSetting style = add(new ModeSetting("Стиль", List.of("Кольцо", "Спираль", "Искры", "Молния"), 0));
    public final ModeSetting color = add(new ModeSetting("Цвет", List.of("Фиолет", "Голубой", "Белый", "Красный"), 0));
    public final NumberSetting speed = add(new NumberSetting("Скорость", 2, 1, 5, 1));
    public final NumberSetting amount = add(new NumberSetting("Количество", 3, 1, 8, 1));
    public final BoolSetting playersOnly = add(new BoolSetting("Только игроки", false));

    private static final int[][] COLORS = {
            {170, 90, 255}, {80, 190, 255}, {235, 235, 255}, {255, 70, 70}
    };
    private static final long STRIKE_INTERVAL_MS = 500L;
    private static final float FADE_SECONDS = 0.28f;
    private static final int TRAIL = 18;

    private LivingEntity lastTarget;
    private boolean targetActive;
    private float fade;
    private long lastFrameMs;
    private long strikeMs;
    private final List<List<Vec3d>> bolts = new ArrayList<>();

    public TargetEffectsModule() {
        super("Эффекты цели", Category.RENDER, false);
    }

    /** Существо под прицелом, если оно видимо и подходит под настройки. */
    private LivingEntity findTarget(MinecraftClient client) {
        if (!isEnabled() || client.world == null || client.player == null) return null;
        if (!(client.crosshairTarget instanceof EntityHitResult hit)) return null;

        Entity entity = hit.getEntity();
        if (!(entity instanceof LivingEntity target) || target == client.player) return null;
        if (playersOnly.value && !(target instanceof PlayerEntity)) return null;
        if (target.isInvisibleTo(client.player)) return null;
        return target;
    }

    public void tick(MinecraftClient client) {
        LivingEntity target = findTarget(client);
        targetActive = target != null;
        if (target != null) lastTarget = target;
    }

    // ---------------------------------------------------------------- рендер мира

    public void renderWorld(WorldRenderContext context) {
        long now = System.currentTimeMillis();
        float dt = lastFrameMs == 0 ? 0f : (now - lastFrameMs) / 1000f;
        lastFrameMs = now;

        boolean active = isEnabled() && targetActive;
        fade = MathHelper.clamp(fade + (active ? dt : -dt) / FADE_SECONDS, 0f, 1f);

        if (fade <= 0.01f || lastTarget == null || lastTarget.isRemoved()) {
            if (!active) {
                lastTarget = null;
                bolts.clear();
                strikeMs = 0L;
            }
            return;
        }
        MatrixStack ms = context.matrixStack();
        if (ms == null) return;

        LivingEntity target = lastTarget;
        float p = context.tickCounter().getTickDelta(false);
        Vec3d cam = context.camera().getPos();
        double tx = MathHelper.lerp(p, target.lastRenderX, target.getX());
        double ty = MathHelper.lerp(p, target.lastRenderY, target.getY());
        double tz = MathHelper.lerp(p, target.lastRenderZ, target.getZ());

        int[] base = COLORS[color.index];
        int lr = Math.min(255, base[0] + (255 - base[0]) * 2 / 3);
        int lg = Math.min(255, base[1] + (255 - base[1]) * 2 / 3);
        int lb = Math.min(255, base[2] + (255 - base[2]) * 2 / 3);

        ms.push();
        ms.translate(tx - cam.x, ty - cam.y, tz - cam.z);
        Matrix4f mat = ms.peek().getPositionMatrix();

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        double timeSec = now / 1000.0;
        float width = target.getWidth();
        float height = target.getHeight();

        switch (style.index) {
            case 0 -> drawOrbiters(mat, timeSec, width, height, false, base, lr, lg, lb);
            case 1 -> drawOrbiters(mat, timeSec, width, height, true, base, lr, lg, lb);
            case 2 -> drawSparks(mat, now, width, height, target.getId(), lr, lg, lb);
            default -> drawLightning(mat, now, width, height, target.getId(), base, lr, lg, lb);
        }

        RenderSystem.lineWidth(1.0f);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        ms.pop();
    }

    /** Светящиеся «кометы» с хвостом: по кругу (кольцо) или вверх по винту (спираль). */
    private void drawOrbiters(Matrix4f mat, double timeSec, float width, float height, boolean helix,
                              int[] base, int lr, int lg, int lb) {
        int n = (int) amount.value;
        double radius = width * 0.7 + 0.35;
        double angSpeed = speed.value * 1.8;

        if (!helix) {
            // Тонкое кольцо-подсветка
            List<float[]> ring = new ArrayList<>();
            for (int k = 0; k <= 40; k++) {
                double a = k * (Math.PI * 2 / 40);
                ring.add(new float[]{(float) (Math.cos(a) * radius), height * 0.55f,
                        (float) (Math.sin(a) * radius), 0.22f * fade});
            }
            RenderSystem.lineWidth(1.2f);
            strip(mat, ring, base[0], base[1], base[2]);
        }

        List<List<float[]>> trails = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            List<float[]> pts = new ArrayList<>();
            double prevPhase = -1;
            for (int j = 0; j < TRAIL; j++) {
                double u = timeSec - j * 0.035;
                double a = u * angSpeed + i * (Math.PI * 2 / n);
                double y;
                if (helix) {
                    double phase = (u * 0.18 * speed.value + i / (double) n) % 1.0;
                    if (phase < 0) phase += 1.0;
                    if (prevPhase >= 0 && phase > prevPhase + 0.5) break;
                    prevPhase = phase;
                    y = phase * height;
                } else {
                    y = height * 0.55 + Math.sin(u * 2.0 + i) * height * 0.06;
                }
                float alpha = fade * (1.0f - j / (float) TRAIL);
                pts.add(new float[]{(float) (Math.cos(a) * radius), (float) y, (float) (Math.sin(a) * radius), alpha});
            }
            trails.add(pts);
        }

        RenderSystem.lineWidth(3.0f);
        for (List<float[]> pts : trails) strip(mat, pts, base[0], base[1], base[2]);
        RenderSystem.lineWidth(1.6f);
        for (List<float[]> pts : trails) strip(mat, pts, lr, lg, lb);
    }

    /** Короткие вспыхивающие искры вокруг цели. */
    private void drawSparks(Matrix4f mat, long now, float width, float height, int seed, int lr, int lg, int lb) {
        Random rng = new Random((now / 110L) * 31L + seed);
        int count = (int) amount.value * 4;
        double radius = width * 0.7 + 0.35;

        RenderSystem.lineWidth(2.0f);
        BufferBuilder lines = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        for (int k = 0; k < count; k++) {
            double a = rng.nextDouble() * Math.PI * 2;
            double r = radius * (0.6 + 0.8 * rng.nextDouble());
            float x = (float) (Math.cos(a) * r);
            float y = (float) (rng.nextDouble() * height);
            float z = (float) (Math.sin(a) * r);
            float alpha = fade * (0.4f + 0.6f * rng.nextFloat());
            int al = MathHelper.clamp((int) (255f * alpha), 0, 255);

            double da = rng.nextDouble() * Math.PI * 2;
            double dp = (rng.nextDouble() - 0.5) * Math.PI;
            float len = 0.18f;
            float ex = x + (float) (Math.cos(da) * Math.cos(dp)) * len;
            float ey = y + (float) Math.sin(dp) * len;
            float ez = z + (float) (Math.sin(da) * Math.cos(dp)) * len;

            lines.vertex(mat, x, y, z).color(lr, lg, lb, al);
            lines.vertex(mat, ex, ey, ez).color(lr, lg, lb, al);
        }
        BufferRenderer.drawWithGlobalProgram(lines.end());
    }

    /** Зигзагообразная молния над целью. */
    private void drawLightning(Matrix4f mat, long now, float width, float height, int seed,
                               int[] base, int lr, int lg, int lb) {
        if (bolts.isEmpty() || now - strikeMs >= STRIKE_INTERVAL_MS) {
            regenerateBolts(width, height, seed);
            strikeMs = now;
        }
        float age = (now - strikeMs) / (float) STRIKE_INTERVAL_MS;
        float flash = 1.0f - MathHelper.clamp(age / 0.22f, 0f, 1f);
        flash = flash * flash;

        RenderSystem.lineWidth(2.35f);
        int outerAlpha = MathHelper.clamp((int) (220f * fade * (0.62f + 0.38f * flash)), 0, 255);
        for (List<Vec3d> bolt : bolts) {
            if (bolt.size() < 2) continue;
            BufferBuilder line = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);
            for (Vec3d pt : bolt) {
                line.vertex(mat, (float) pt.x, (float) pt.y, (float) pt.z).color(base[0], base[1], base[2], outerAlpha);
            }
            BufferRenderer.drawWithGlobalProgram(line.end());
        }

        RenderSystem.lineWidth(1.45f);
        int coreAlpha = MathHelper.clamp((int) (255f * fade * (0.75f + 0.25f * flash)), 0, 255);
        for (List<Vec3d> bolt : bolts) {
            if (bolt.size() < 2) continue;
            BufferBuilder line = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);
            for (Vec3d pt : bolt) {
                line.vertex(mat, (float) pt.x, (float) pt.y, (float) pt.z).color(lr, lg, lb, coreAlpha);
            }
            BufferRenderer.drawWithGlobalProgram(line.end());
        }
    }

    /** Рисует ломаную; у каждой точки своя прозрачность (последний элемент массива). */
    private static void strip(Matrix4f mat, List<float[]> pts, int r, int g, int b) {
        if (pts.size() < 2) return;
        BufferBuilder line = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);
        for (float[] p : pts) {
            int a = MathHelper.clamp((int) (255f * p[3]), 0, 255);
            line.vertex(mat, p[0], p[1], p[2]).color(r, g, b, a);
        }
        BufferRenderer.drawWithGlobalProgram(line.end());
    }

    private void regenerateBolts(float width, float height, int seed) {
        bolts.clear();
        Random rng = new Random(System.nanoTime() ^ ((long) seed * 97L));

        Vec3d tip = new Vec3d(
                (rng.nextDouble() - 0.5) * width * 0.15,
                height * 0.98,
                (rng.nextDouble() - 0.5) * width * 0.15);
        Vec3d sky = new Vec3d(
                (rng.nextDouble() - 0.5) * 0.8,
                height + 3.5 + rng.nextDouble() * 1.5,
                (rng.nextDouble() - 0.5) * 0.8);

        double span = sky.distanceTo(tip);
        List<Vec3d> main = new ArrayList<>();
        main.add(sky);
        displace(main, sky, tip, span * 0.18, 5, rng);
        bolts.add(main);

        int forks = 1 + rng.nextInt(2);
        for (int f = 0; f < forks && main.size() > 4; f++) {
            int idx = 2 + rng.nextInt(Math.max(1, main.size() - 4));
            Vec3d from = main.get(idx);
            Vec3d end = from.add(
                    (rng.nextDouble() * 2 - 1) * 0.8,
                    -0.3 - rng.nextDouble() * 1.0,
                    (rng.nextDouble() * 2 - 1) * 0.8);
            List<Vec3d> fork = new ArrayList<>();
            fork.add(from);
            displace(fork, from, end, span * 0.08, 3, rng);
            bolts.add(fork);
        }
    }

    /** Классический алгоритм ломаной молнии: рекурсивно смещаем середину отрезка. */
    private void displace(List<Vec3d> out, Vec3d a, Vec3d b, double amount, int depth, Random rng) {
        if (depth <= 0) {
            out.add(b);
            return;
        }
        Vec3d mid = a.add(b).multiply(0.5).add(
                (rng.nextDouble() * 2 - 1) * amount,
                (rng.nextDouble() * 2 - 1) * amount * 0.65,
                (rng.nextDouble() * 2 - 1) * amount);
        displace(out, a, mid, amount * 0.5, depth - 1, rng);
        displace(out, mid, b, amount * 0.5, depth - 1, rng);
    }
}
