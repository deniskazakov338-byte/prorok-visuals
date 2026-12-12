package com.prorok.visuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class ProrokVisualsClient implements ClientModInitializer {
    public static final String MOD_ID = "prorokvisuals";

    /** Целевой FPS для динамической дальности прорисовки. */
    private static final int TARGET_FPS = 60;
    /** Пауза между изменениями дальности, в тиках (100 тиков = 5 секунд). */
    private static final int ADJUST_COOLDOWN = 100;

    private static Preset preset = Preset.BALANCED;
    private static boolean dynamicView = false;
    private static boolean showHud = true;
    private static int cooldown = 0;

    private static KeyBinding presetKey;
    private static KeyBinding dynamicKey;
    private static KeyBinding hudKey;
    private static KeyBinding guiKey;

    @Override
    public void onInitializeClient() {
        presetKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.prorokvisuals.preset", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "category.prorokvisuals"));
        dynamicKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.prorokvisuals.dynamic", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_L, "category.prorokvisuals"));
        hudKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.prorokvisuals.hud", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, "category.prorokvisuals"));

        guiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.prorokvisuals.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.prorokvisuals"));

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
        HudRenderCallback.EVENT.register(this::renderHud);
    }

    private void onTick(MinecraftClient client) {
        if (client.player == null) return;

        while (guiKey.wasPressed()) {
            client.setScreen(new ClickGuiScreen());
        }
        while (presetKey.wasPressed()) {
            preset = preset.next();
            preset.apply(client.options);
            message(client, "Пресет: " + preset.title);
        }
        while (dynamicKey.wasPressed()) {
            dynamicView = !dynamicView;
            cooldown = ADJUST_COOLDOWN;
            message(client, "Динамическая прорисовка: " + (dynamicView ? "вкл" : "выкл"));
        }
        while (hudKey.wasPressed()) {
            showHud = !showHud;
        }

        if (dynamicView) adjustViewDistance(client);
    }

    /** Плавно подстраивает дальность прорисовки под текущий FPS. */
    private void adjustViewDistance(MinecraftClient client) {
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        GameOptions options = client.options;
        int fps = client.getCurrentFps();
        int view = options.getViewDistance().getValue();

        if (fps < TARGET_FPS - 10 && view > preset.minView) {
            Preset.set(options.getViewDistance(), view - 1);
            cooldown = ADJUST_COOLDOWN;
        } else if (fps > TARGET_FPS + 30 && view < preset.maxView) {
            Preset.set(options.getViewDistance(), view + 1);
            cooldown = ADJUST_COOLDOWN;
        }
    }

    private void renderHud(net.minecraft.client.gui.DrawContext context,
                           net.minecraft.client.render.RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!showHud || client.options.hudHidden || client.getDebugHud().shouldShowDebugHud()) return;

        int fps = client.getCurrentFps();
        int color = fps >= 60 ? 0x55FF55 : fps >= 30 ? 0xFFFF55 : 0xFF5555;
        int view = client.options.getViewDistance().getValue();

        context.drawTextWithShadow(client.textRenderer, "FPS: " + fps, 4, 4, color);
        context.drawTextWithShadow(client.textRenderer,
                preset.title + " | прорисовка: " + view + (dynamicView ? " (авто)" : ""),
                4, 15, 0xAAAAAA);
    }

    private static void message(MinecraftClient client, String text) {
        if (client.player != null) {
            client.player.sendMessage(Text.literal("[Prorok Visuals] " + text), true);
        }
    }
}
