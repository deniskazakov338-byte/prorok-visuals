package com.prorok.visuals;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Погодная атмосфера вокруг тебя: снег, дождь, осень, лето, солнце.
 * Рисуется только у тебя на экране, настоящую погоду и время суток не меняет.
 */
public class AtmosphereModule extends Module {
    public final ModeSetting weather = add(new ModeSetting("Weather",
            List.of("Snow", "Rain", "Autumn", "Summer", "Sunny"), 0));
    public final NumberSetting density = add(new NumberSetting("Density", 150, 30, 400, 10));
    public final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.5, 2.0, 0.1));
    public final NumberSetting wind = add(new NumberSetting("Wind", 1.0, 0.0, 3.0, 0.5));
    public final BoolSetting tint = add(new BoolSetting("Screen tint", true));

    private static final int SNOW = 0, RAIN = 1, AUTUMN = 2, SUMMER = 3, SUNNY = 4;
    private static final int[] TINTS = {0x12DDEEFF, 0x1A203848, 0x14C86A1E, 0x0E6BFF8A, 0x16FFD060};
    private static final int[][] LEAVES = {{230, 120, 30}, {190, 50, 30}, {230, 180, 40}, {140, 80, 30}};
    private static final int[][] SUMMER_COLORS = {{200, 255, 120}, {255, 240, 140}, {170, 255, 170}};
    private static final int[][] SUN_COLORS = {{255, 225, 140}, {255, 245, 200}, {255, 210, 100}};

    private static class Part {
        double x, y, z;
        float vy, sway, phase, size, spin, spinSpeed, life;
        int r, g, b;
        float age;
    }

    private final List<Part> parts = new ArrayList<>();
    private final Random rng = new Random();
    private long lastMs;

    public AtmosphereModule() {
        super("Atmosphere", Category.RENDER, false);
    }

    private boolean fromSky() {
        return weather.index <= AUTUMN;
    }

    // ---------------------------------------------------------------- лёгкий оттенок экрана

    public void renderTint(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!isEnabled() || !tint.value || client.world == null || client.currentScreen != null) return;
        ctx.fill(0, 0, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight(), TINTS[weather.index]);
    }

    // ---------------------------------------------------------------- частицы погоды

    public void renderWorld(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!isEnabled() || client.world == null || client.player == null) {
            parts.clear();
            lastMs = 0;
            return;
        }
        MatrixStack ms = context.matrixStack();
        if (ms == null) return;

        long now = System.currentTimeMillis();
        float dt = lastMs == 0 ? 0f : Math.min(0.1f, (now - lastMs) / 1000f);
        lastMs = now;

        Vec3d cam = context.camera().getPos();
        double px = client.player.getX();
        double py = client.player.getY();
        double pz = client.player.getZ();
        int mode = weather.index;
        double time = now / 1000.0;

        // Ветер: постоянное направление, сила из настройки
        float windStrength = (float) wind.value * (mode == RAIN ? 1.2f : 0.6f);
        float windX = windStrength * 0.8f;
        float windZ = windStrength * 0.6f;

        // Спавн
        int target = (int) density.value;
        int toSpawn = Math.min(target - parts.size(), Math.max(1, (int) (target * dt * 0.8f)));
        for (int i = 0; i < toSpawn; i++) {
            Part p = spawn(client, px, py, pz, mode);
            if (p != null) parts.add(p);
        }

        // Обновление
        float spd = (float) speed.value;
        for (int i = parts.size() - 1; i >= 0; i--) {
            Part p = parts.get(i);
            p.age += dt;
            boolean remove = p.age > p.life;

            if (fromSky()) {
                p.y -= p.vy * spd * dt;
                p.x += (windX + Math.sin(time * 1.3 + p.phase) * p.sway) * dt;
                p.z += (windZ + Math.sin(time * 1.1 + p.phase * 1.7) * p.sway) * dt;
                p.spin += p.spinSpeed * dt;
                if (p.y < py - 12) remove = true;
            } else {
                p.x += (Math.sin(time * 0.7 + p.phase) * p.sway + windX * 0.15f) * dt;
                p.z += (Math.cos(time * 0.6 + p.phase) * p.sway + windZ * 0.15f) * dt;
                p.y += p.vy * spd * dt + Math.sin(time * 0.9 + p.phase) * 0.12 * dt;
            }
            if (Math.abs(p.x - px) > 20 || Math.abs(p.z - pz) > 20) remove = true;
            if (!remove && !client.world.getBlockState(BlockPos.ofFloored(p.x, p.y, p.z)).isAir()) remove = true;

            if (remove) parts.remove(i);
        }
        if (parts.isEmpty()) return;

        // Рисование
        Quaternionf rot = context.camera().getRotation();
        Vector3f right = new Vector3f(1f, 0f, 0f).rotate(rot);
        Vector3f up = new Vector3f(0f, 1f, 0f).rotate(rot);
        Matrix4f mat = ms.peek().getPositionMatrix();

        RenderSystem.enableBlend();
        if (fromSky()) {
            RenderSystem.defaultBlendFunc();
        } else {
            RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        }
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        if (mode == RAIN) {
            RenderSystem.lineWidth(1.4f);
            BufferBuilder lines = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
            for (Part p : parts) {
                float a = alphaOf(p, 0.55f);
                float x = (float) (p.x - cam.x), y = (float) (p.y - cam.y), z = (float) (p.z - cam.z);
                lines.vertex(mat, x, y, z).color(p.r, p.g, p.b, (int) (255 * a));
                lines.vertex(mat, x - windX * 0.04f, y + 0.55f, z - windZ * 0.04f).color(p.r, p.g, p.b, 0);
            }
            BufferRenderer.drawWithGlobalProgram(lines.end());
        } else {
            BufferBuilder quads = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
            for (Part p : parts) {
                float base = fromSky() ? 0.9f : 0.8f * (0.55f + 0.45f * (float) Math.sin(time * 3.0 + p.phase * 3.0));
                float a = alphaOf(p, base);
                quad(quads, mat, (float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z),
                        right, up, p.size, p.spin, p.r, p.g, p.b, MathHelper.clamp((int) (255 * a), 0, 255));
            }
            BufferRenderer.drawWithGlobalProgram(quads.end());
        }

        RenderSystem.lineWidth(1.0f);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
    }

    /** Плавное появление и исчезновение. */
    private static float alphaOf(Part p, float base) {
        float fadeIn = Math.min(1f, p.age / 0.5f);
        float fadeOut = Math.min(1f, (p.life - p.age) / 0.8f);
        return base * Math.max(0f, Math.min(fadeIn, fadeOut));
    }

    private Part spawn(MinecraftClient client, double px, double py, double pz, int mode) {
        double angle = rng.nextDouble() * Math.PI * 2;
        double radius = Math.sqrt(rng.nextDouble()) * (fromSky() ? 16.0 : 10.0);
        Part p = new Part();
        p.x = px + Math.cos(angle) * radius;
        p.z = pz + Math.sin(angle) * radius;
        p.phase = rng.nextFloat() * 6.2832f;

        if (fromSky()) {
            p.y = py + 8 + rng.nextDouble() * 8;
            // Не создаём там, где над точкой закрыто небо (крыши, пещеры)
            if (!client.world.isSkyVisible(BlockPos.ofFloored(p.x, p.y, p.z))) return null;
            p.life = 30f;
        } else {
            p.y = py - 0.5 + rng.nextDouble() * 4.0;
            p.life = 6f + rng.nextFloat() * 6f;
        }

        switch (mode) {
            case SNOW -> {
                p.size = 0.035f + rng.nextFloat() * 0.035f;
                p.vy = 1.0f + rng.nextFloat() * 0.8f;
                p.sway = 0.35f;
                p.spinSpeed = 0f;
                int c = 235 + rng.nextInt(21);
                p.r = c;
                p.g = c;
                p.b = 255;
            }
            case RAIN -> {
                p.vy = 11f + rng.nextFloat() * 4f;
                p.sway = 0f;
                p.r = 170;
                p.g = 200;
                p.b = 255;
            }
            case AUTUMN -> {
                p.size = 0.07f + rng.nextFloat() * 0.05f;
                p.vy = 0.8f + rng.nextFloat() * 0.6f;
                p.sway = 1.2f;
                p.spinSpeed = (rng.nextFloat() - 0.5f) * 6f;
                int[] c = LEAVES[rng.nextInt(LEAVES.length)];
                p.r = c[0];
                p.g = c[1];
                p.b = c[2];
            }
            case SUMMER -> {
                p.size = 0.03f + rng.nextFloat() * 0.02f;
                p.vy = (rng.nextFloat() - 0.5f) * 0.3f;
                p.sway = 0.3f;
                int[] c = SUMMER_COLORS[rng.nextInt(SUMMER_COLORS.length)];
                p.r = c[0];
                p.g = c[1];
                p.b = c[2];
            }
            default -> {
                p.size = 0.03f + rng.nextFloat() * 0.03f;
                p.vy = 0.1f + rng.nextFloat() * 0.2f;
                p.sway = 0.25f;
                int[] c = SUN_COLORS[rng.nextInt(SUN_COLORS.length)];
                p.r = c[0];
                p.g = c[1];
                p.b = c[2];
            }
        }
        return p;
    }

    /** Квадрат, повёрнутый лицом к камере. */
    private static void quad(BufferBuilder b, Matrix4f mat, float cx, float cy, float cz,
                             Vector3f r, Vector3f u, float s, float spin, int R, int G, int B, int A) {
        float cs = (float) Math.cos(spin);
        float sn = (float) Math.sin(spin);
        float rx = (r.x * cs + u.x * sn) * s, ry = (r.y * cs + u.y * sn) * s, rz = (r.z * cs + u.z * sn) * s;
        float ux = (-r.x * sn + u.x * cs) * s, uy = (-r.y * sn + u.y * cs) * s, uz = (-r.z * sn + u.z * cs) * s;
        b.vertex(mat, cx - rx - ux, cy - ry - uy, cz - rz - uz).color(R, G, B, A);
        b.vertex(mat, cx + rx - ux, cy + ry - uy, cz + rz - uz).color(R, G, B, A);
        b.vertex(mat, cx + rx + ux, cy + ry + uy, cz + rz + uz).color(R, G, B, A);
        b.vertex(mat, cx - rx + ux, cy - ry + uy, cz - rz + uz).color(R, G, B, A);
    }
}
