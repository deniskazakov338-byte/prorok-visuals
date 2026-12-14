package com.prorok.visuals;

import com.prorok.visuals.mixin.SimpleOptionAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;

import java.util.List;

/**
 * Убирает темноту (только у тебя на экране).
 * Gamma: поднимает яркость выше обычного максимума.
 * Night Vision: включает ночное зрение на стороне клиента, сервер об этом не знает.
 */
public class FullbrightModule extends Module {
    public final ModeSetting mode = add(new ModeSetting("Mode", List.of("Gamma", "Night Vision"), 0));
    public final NumberSetting gamma = add(new NumberSetting("Gamma", 12, 2, 16, 1));

    /** Настоящая яркость игрока, пока мы её перекрываем (null, если не перекрываем). */
    private Double savedGamma;
    /** Мы сами добавили клиентский эффект ночного зрения. */
    private boolean nightVisionAdded;

    public FullbrightModule() {
        super("Fullbright", Category.RENDER, false);
    }

    public void tick(MinecraftClient client) {
        if (client.options == null) return;
        ClientPlayerEntity player = client.player;
        boolean on = isEnabled() && player != null;
        // Пока открыт любой экран (кроме нашего меню), возвращаем настоящую яркость,
        // чтобы значение 12+ не попало в options.txt при сохранении настроек.
        boolean screenOk = client.currentScreen == null || client.currentScreen instanceof ClickGuiScreen;

        setGamma(client, on && screenOk && mode.index == 0);
        setNightVision(player, on && mode.index == 1);
    }

    private void setGamma(MinecraftClient client, boolean want) {
        SimpleOption<Double> option = client.options.getGamma();
        if (want) {
            if (savedGamma == null) savedGamma = option.getValue();
            double target = gamma.value;
            if (Math.abs(option.getValue() - target) > 1e-6) raw(option, target);
        } else if (savedGamma != null) {
            raw(option, savedGamma);
            savedGamma = null;
        }
    }

    private void setNightVision(ClientPlayerEntity player, boolean want) {
        if (want) {
            if (!player.hasStatusEffect(StatusEffects.NIGHT_VISION)) {
                player.addStatusEffect(new StatusEffectInstance(
                        StatusEffects.NIGHT_VISION, StatusEffectInstance.INFINITE, 0, false, false, false));
                nightVisionAdded = true;
            }
        } else if (nightVisionAdded) {
            nightVisionAdded = false;
            removeOurNightVision(player);
        }
    }

    private static void removeOurNightVision(ClientPlayerEntity player) {
        if (player == null) return;
        StatusEffectInstance e = player.getStatusEffect(StatusEffects.NIGHT_VISION);
        // Бесконечный эффект - наш. Настоящий эффект от сервера не трогаем.
        if (e != null && e.isInfinite()) player.removeStatusEffect(StatusEffects.NIGHT_VISION);
    }

    /** Вернуть всё как было (выход из мира, закрытие игры). */
    public void restore(MinecraftClient client) {
        if (client.options != null && savedGamma != null) {
            raw(client.options.getGamma(), savedGamma);
            savedGamma = null;
        }
        if (nightVisionAdded) removeOurNightVision(client.player);
        nightVisionAdded = false;
    }

    /** Ставит значение в обход проверки диапазона 0..1. */
    @SuppressWarnings("unchecked")
    private static void raw(SimpleOption<Double> option, double value) {
        ((SimpleOptionAccessor<Double>) (Object) option).prorokvisuals$setValueRaw(value);
    }
}
