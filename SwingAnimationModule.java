package com.prorok.visuals;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

import java.util.List;

/** Другие стили взмаха рукой от первого лица (только внешний вид). */
public class SwingAnimationModule extends Module {
    public final ModeSetting mode = add(new ModeSetting("Стиль", List.of("Плавная", "Взмах", "Вниз", "Вращение"), 0));
    public final NumberSetting power = add(new NumberSetting("Размах", 1.0, 0.5, 2.0, 0.1));

    public SwingAnimationModule() {
        super("Анимация взмаха", Category.VISUALS, false);
    }

    /** Заменяет стандартное смещение руки при взмахе. progress идёт от 0 до 1. */
    public void apply(MatrixStack m, Arm arm, float progress) {
        int side = arm == Arm.RIGHT ? 1 : -1;
        float k = (float) power.value;
        float e = MathHelper.sin(progress * (float) Math.PI);

        switch (mode.index) {
            case 0 -> {
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * e * 25f * k));
                m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * e * -25f * k));
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(e * -45f * k));
            }
            case 1 -> {
                m.translate(-side * 0.4f * e * k, 0.0f, 0.0f);
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * e * -60f * k));
                m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * e * 40f * k));
            }
            case 2 -> {
                m.translate(0.0f, -0.35f * e * k, -0.25f * e * k);
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(e * -75f * k));
            }
            default -> m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(progress * 360f * k));
        }
    }
}
