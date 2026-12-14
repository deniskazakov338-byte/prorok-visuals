package com.prorok.visuals;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

import java.util.List;

/** Другие стили взмаха рукой от первого лица (только внешний вид, на игру не влияет). */
public class SwingAnimationModule extends Module {
    public final ModeSetting style = add(new ModeSetting("Style", List.of(
            "Smooth", "Swipe", "Slam", "Spin", "Chop", "Stab", "Poke", "Whip",
            "Flip", "Wave", "Bounce", "Sweep", "Snap", "Hammer", "Orbit", "Lazy"), 0));
    public final ModeSetting easing = add(new ModeSetting("Easing", List.of("Vanilla", "Soft", "Snappy"), 0));
    public final NumberSetting power = add(new NumberSetting("Power", 1.0, 0.5, 2.0, 0.1));

    private static final float PI = (float) Math.PI;

    public SwingAnimationModule() {
        super("Swing Animation", Category.VISUALS, false);
    }

    /** Меняет скорость хода анимации (форму кривой), начало и конец остаются на месте. */
    private float curve(float t) {
        return switch (easing.index) {
            case 1 -> t * t * (3f - 2f * t);
            case 2 -> 1f - (1f - t) * (1f - t) * (1f - t);
            default -> t;
        };
    }

    private static void rx(MatrixStack m, float deg) {
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(deg));
    }

    private static void ry(MatrixStack m, float deg) {
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(deg));
    }

    private static void rz(MatrixStack m, float deg) {
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(deg));
    }

    /**
     * Заменяет стандартное смещение руки при взмахе. progress идёт от 0 до 1.
     * Каждый стиль в начале и в конце даёт нулевое смещение, чтобы рука не «прыгала».
     */
    public void apply(MatrixStack m, Arm arm, float progress) {
        int side = arm == Arm.RIGHT ? 1 : -1;
        float k = (float) power.value;
        float p = curve(progress);
        float e = MathHelper.sin(p * PI);         // 0 -> 1 -> 0
        float e2 = MathHelper.sin(p * PI * 2f);   // вверх, потом вниз
        float turns = Math.max(1, Math.round(k)); // целое число оборотов, чтобы рука вернулась на место

        switch (style.index) {
            case 0 -> { // Smooth
                ry(m, side * e * 25f * k);
                rz(m, side * e * -25f * k);
                rx(m, e * -45f * k);
            }
            case 1 -> { // Swipe
                m.translate(-side * 0.4f * e * k, 0.0f, 0.0f);
                ry(m, side * e * -60f * k);
                rz(m, side * e * 40f * k);
            }
            case 2 -> { // Slam
                m.translate(0.0f, -0.35f * e * k, -0.25f * e * k);
                rx(m, e * -75f * k);
            }
            case 3 -> rz(m, p * 360f * turns); // Spin
            case 4 -> { // Chop: замах назад и удар вниз
                m.translate(0.0f, -0.1f * e * k, -0.1f * e * k);
                rx(m, e2 * 45f * k);
            }
            case 5 -> { // Stab: выпад вперёд
                m.translate(0.0f, 0.0f, -0.7f * e * k);
                rx(m, e * -10f * k);
            }
            case 6 -> { // Poke: короткий резкий тычок
                float sharp = e * e * e;
                m.translate(0.0f, -0.1f * e, -0.9f * sharp * k);
            }
            case 7 -> { // Whip: хлёсткий взмах вбок
                rz(m, side * e * -70f * k);
                ry(m, side * e2 * 30f * k);
            }
            case 8 -> rx(m, p * -360f * turns); // Flip: кувырок
            case 9 -> { // Wave: рука качается из стороны в сторону
                float w = MathHelper.sin(p * PI * 4f) * e;
                m.translate(side * 0.15f * w * k, 0.0f, 0.0f);
                rz(m, side * w * 25f * k);
            }
            case 10 -> { // Bounce: подпрыгивает и затухает
                float b = Math.abs(MathHelper.sin(p * PI * 3f)) * (1f - p);
                m.translate(0.0f, -0.25f * b * k, 0.0f);
                rx(m, b * -20f * k);
            }
            case 11 -> { // Sweep: широкая дуга
                m.translate(side * 0.45f * e2 * k, 0.0f, 0.0f);
                ry(m, -side * e2 * 40f * k);
            }
            case 12 -> { // Snap: резкий щелчок кистью в конце
                float s = e * e * e * e;
                rx(m, s * -70f * k);
                rz(m, side * s * 20f * k);
            }
            case 13 -> { // Hammer: тяжёлый удар сверху
                float h = e * e;
                m.translate(0.0f, -0.2f * h * k, -0.3f * h * k);
                rx(m, h * -90f * k);
            }
            case 14 -> { // Orbit: рука описывает круг
                float a = p * PI * 2f;
                m.translate(0.3f * MathHelper.sin(a) * k, -0.2f * (1f - MathHelper.cos(a)) * k, 0.0f);
                rz(m, side * MathHelper.sin(a) * 15f * k);
            }
            default -> { // Lazy: ленивое покачивание
                m.translate(0.0f, -0.1f * e * k, 0.0f);
                rz(m, side * e * 15f * k);
                rx(m, e * -20f * k);
            }
        }
    }
}
