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
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Красивые эффекты вокруг существа, на которое наведён прицел.
 * Работает только для видимой цели под прицелом: не просвечивает стены
 * и не показывает невидимых существ.
 */
public class TargetEffectsModule extends Module {
    public final ModeSetting style = add(new ModeSetting("Стиль", List.of("Кольцо", "Спираль", "Искры", "Молния"), 0));
    public final ModeSetting particle = add(new ModeSetting("Частицы", List.of("Звёзды", "Магия", "Души"), 0));
    public final ModeSetting color = add(new ModeSetting("Цвет молнии", List.of("Фиолет", "Голубой", "Белый", "Красный"), 0));
    public final NumberSetting speed = add(new NumberSetting("Скорость", 2, 1, 5, 1));
    public final NumberSetting amount = add(new NumberSetting("Количество", 3, 1, 8, 1));
    public final BoolSetting playersOnly = add(new BoolSetting("Только игроки", false));

    private static final int[][] COLORS = {
            {170, 90, 255}, {80, 190, 255}, {235, 235, 255}, {255, 70, 70}
    };
    private static final long STRIKE_INTERVAL_MS = 500L;
    private static final float FADE_SECONDS = 0.28f;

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

    // ---------------------------------------------------------------- частицы (тик)

    public void tick(MinecraftClient client) {
        LivingEntity target = findTarget(client);
        targetActive = target != null;
        if (target != null) lastTarget = target;
        if (target == null || style.index == 3) return;

        ParticleEffect effect;
        switch (particle.index) {
            case 1 -> effect = ParticleTypes.ENCHANT;
            case 2 -> effect = ParticleTypes.SOUL_FIRE_FLAME;
            default -> effect = ParticleTypes.END_ROD;
        }

        double t = client.world.getTime() * 0.12 * speed.value;
        int n = (int) amount.value;
        double radius = target.getWidth() * 0.7 + 0.35;
        double height = target.getHeight();

        for (int i = 0; i < n; i++) {
            double angle = t + i * (Math.PI * 2 / n);
            double py;
            switch (style.index) {
                case 1 -> {
                    double phase = (t * 0.15 + i * 0.3) % 1.0;
                    py = target.getY() + phase * height;
                }
                case 2 -> {
                    angle = client.world.random.nextDouble() * Math.PI * 2;
                    py = target.getY() + client.world.random.nextDouble() * height;
                }
                default -> py = target.getY() + height * 0.55;
            }
            double px = target.getX() + Math.cos(angle) * radius;
            double pz = target.getZ() + Math.sin(angle) * radius;
            client.world.addParticle(effect, px, py, pz, 0.0, 0.0, 0.0);
        }
    }

    // ---------------------------------------------------------------- молния (рендер мира)

    public void renderWorld(WorldRenderContext context) {
        long now = System.currentTimeMillis();
        float dt = lastFrameMs == 0 ? 0f : (now - lastFrameMs) / 1000f;
        lastFrameMs = now;

        boolean active = isEnabled() && style.index == 3 && targetActive;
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

        if (bolts.isEmpty() || now - strikeMs >= STRIKE_INTERVAL_MS) {
            regenerateBolts(target.getWidth(), target.getHeight(), target.getId());
            strikeMs = now;
        }

        float age = (now - strikeMs) / (float) STRIKE_INTERVAL_MS;
        float flash = 1.0f - MathHelper.clamp(age / 0.22f, 0f, 1f);
        flash = flash * flash;

        int[] base = COLORS[color.index];
        int cr = Math.min(255, base[0] + (255 - base[0]) * 2 / 3);
        int cg = Math.min(255, base[1] + (255 - base[1]) * 2 / 3);
        int cb = Math.min(255, base[2] + (255 - base[2]) * 2 / 3);

        ms.push();
        ms.translate(tx - cam.x, ty - cam.y, tz - cam.z);
        var mat = ms.peek().getPositionMatrix();

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        // Внешнее свечение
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

        // Яркая сердцевина
        RenderSystem.lineWidth(1.45f);
        int coreAlpha = MathHelper.clamp((int) (255f * fade * (0.75f + 0.25f * flash)), 0, 255);
        for (List<Vec3d> bolt : bolts) {
            if (bolt.size() < 2) continue;
            BufferBuilder line = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);
            for (Vec3d pt : bolt) {
                line.vertex(mat, (float) pt.x, (float) pt.y, (float) pt.z).color(cr, cg, cb, coreAlpha);
            }
            BufferRenderer.drawWithGlobalProgram(line.end());
        }

        RenderSystem.lineWidth(1.0f);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        ms.pop();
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
