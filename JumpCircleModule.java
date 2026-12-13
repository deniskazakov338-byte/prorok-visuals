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

/** Расходящееся светящееся кольцо на земле в момент твоего прыжка. */
public class JumpCircleModule extends Module {
    public final ModeSetting style = add(new ModeSetting("Стиль", List.of("Волна", "Двойная"), 0));
    public final ModeSetting color = add(new ModeSetting("Цвет", List.of("Фиолет", "Голубой", "Белый", "Красный"), 0));
    public final NumberSetting size = add(new NumberSetting("Размер", 2.5, 1.0, 5.0, 0.5));
    public final NumberSetting duration = add(new NumberSetting("Длительность", 0.9, 0.5, 2.0, 0.1));

    private static final int[][] COLORS = {
            {170, 90, 255}, {80, 190, 255}, {235, 235, 255}, {255, 70, 70}
    };
    private static final int SEGMENTS = 48;

    private static class Ring {
        final double x, y, z;
        final long start;

        Ring(double x, double y, double z, long start) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.start = start;
        }
    }

    private final List<Ring> rings = new ArrayList<>();
    private boolean wasOnGround = true;

    public JumpCircleModule() {
        super("Круг прыжка", Category.VISUALS, false);
    }

    public void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (!isEnabled() || player == null) {
            rings.clear();
            return;
        }
        boolean onGround = player.isOnGround();
        if (wasOnGround && !onGround && player.getVelocity().y > 0.1) {
            rings.add(new Ring(player.getX(), player.getY() + 0.02, player.getZ(), System.currentTimeMillis()));
        }
        wasOnGround = onGround;
    }

    public void renderWorld(WorldRenderContext context) {
        if (!isEnabled() || rings.isEmpty()) return;
        MatrixStack ms = context.matrixStack();
        if (ms == null) return;

        long now = System.currentTimeMillis();
        long lifeMs = (long) (duration.value * 1000.0);
        rings.removeIf(r -> now - r.start > lifeMs);
        if (rings.isEmpty()) return;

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

        for (Ring ring : rings) {
            float t = MathHelper.clamp((now - ring.start) / (float) lifeMs, 0f, 1f);

            ms.push();
            ms.translate(ring.x - cam.x, ring.y - cam.y, ring.z - cam.z);
            Matrix4f mat = ms.peek().getPositionMatrix();

            drawCircle(mat, ease(t) * (float) size.value, (1f - t) * (1f - t), base, lr, lg, lb);
            if (style.index == 1) {
                float t2 = MathHelper.clamp((t - 0.2f) / 0.8f, 0f, 1f);
                if (t2 > 0f) {
                    drawCircle(mat, ease(t2) * (float) size.value * 0.65f, (1f - t2) * (1f - t2), base, lr, lg, lb);
                }
            }
            ms.pop();
        }

        RenderSystem.lineWidth(1.0f);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
    }

    private static float ease(float t) {
        float inv = 1f - t;
        return 1f - inv * inv * inv;
    }

    private void drawCircle(Matrix4f mat, float radius, float alpha, int[] base, int lr, int lg, int lb) {
        if (radius <= 0.02f || alpha <= 0.01f) return;

        RenderSystem.lineWidth(3.0f);
        strip(mat, radius, base[0], base[1], base[2], MathHelper.clamp((int) (200f * alpha), 0, 255));
        RenderSystem.lineWidth(1.5f);
        strip(mat, radius, lr, lg, lb, MathHelper.clamp((int) (255f * alpha), 0, 255));
    }

    private void strip(Matrix4f mat, float radius, int r, int g, int b, int a) {
        BufferBuilder line = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);
        for (int i = 0; i <= SEGMENTS; i++) {
            double ang = i * (Math.PI * 2 / SEGMENTS);
            line.vertex(mat, (float) Math.cos(ang) * radius, 0f, (float) Math.sin(ang) * radius).color(r, g, b, a);
        }
        BufferRenderer.drawWithGlobalProgram(line.end());
    }
}
