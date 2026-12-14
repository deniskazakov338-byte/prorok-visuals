package com.prorok.visuals;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;

import java.util.List;

/** Меняет положение, поворот и размер рук и предметов от первого лица (только внешний вид). */
public class CustomHandsModule extends Module {
    public final ModeSetting hands = add(new ModeSetting("Hands", List.of("Both", "Main", "Off"), 0));
    public final BoolSetting mirror = add(new BoolSetting("Mirror sides", true));
    public final NumberSetting x = add(new NumberSetting("Offset X", 0.0, -1.0, 1.0, 0.05));
    public final NumberSetting y = add(new NumberSetting("Offset Y", 0.0, -1.0, 1.0, 0.05));
    public final NumberSetting z = add(new NumberSetting("Offset Z", 0.0, -1.0, 1.0, 0.05));
    public final NumberSetting rotX = add(new NumberSetting("Rotate X", 0.0, -90.0, 90.0, 5.0));
    public final NumberSetting rotY = add(new NumberSetting("Rotate Y", 0.0, -90.0, 90.0, 5.0));
    public final NumberSetting rotZ = add(new NumberSetting("Rotate Z", 0.0, -90.0, 90.0, 5.0));
    public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.5, 1.5, 0.05));

    public CustomHandsModule() {
        super("Custom Hands", Category.PLAYER, false);
    }

    /** Вызывается перед отрисовкой руки или предмета. Матрица потом сама возвращается назад. */
    public void apply(MatrixStack m, AbstractClientPlayerEntity player, Hand hand) {
        boolean main = hand == Hand.MAIN_HAND;
        if (hands.index == 1 && !main) return;
        if (hands.index == 2 && main) return;

        Arm arm = main ? player.getMainArm() : player.getMainArm().getOpposite();
        int side = arm == Arm.RIGHT ? 1 : -1;
        float mir = mirror.value ? side : 1f;

        m.translate((float) x.value * mir, (float) y.value, (float) z.value);

        // Вращаем и масштабируем вокруг обычного положения руки, а не вокруг камеры
        float px = 0.56f * side;
        m.translate(px, -0.52f, -0.72f);
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees((float) rotX.value));
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) rotY.value * mir));
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) rotZ.value * mir));
        float s = (float) scale.value;
        m.scale(s, s, s);
        m.translate(-px, 0.52f, 0.72f);
    }
}
