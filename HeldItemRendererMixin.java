package com.prorok.visuals.mixin;

import com.prorok.visuals.ProrokVisualsClient;
import com.prorok.visuals.SwingAnimationModule;

import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Подменяет смещение руки при взмахе, если включена «Анимация взмаха». */
@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    @Inject(method = "applySwingOffset", at = @At("HEAD"), cancellable = true, require = 0)
    private void prorokvisuals$swing(MatrixStack matrices, Arm arm, float swingProgress, CallbackInfo ci) {
        SwingAnimationModule swing = ProrokVisualsClient.SWING;
        if (swing.isEnabled()) {
            swing.apply(matrices, arm, swingProgress);
            ci.cancel();
        }
    }
}
