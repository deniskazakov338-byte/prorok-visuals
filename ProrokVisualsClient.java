package com.prorok.visuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class ProrokVisualsClient implements ClientModInitializer {
    public static final String MOD_ID = "prorokvisuals";

    public static final FpsCounterModule FPS = new FpsCounterModule();
    public static final GraphicsPresetModule GRAPHICS = new GraphicsPresetModule();
    public static final DynamicDistanceModule DYNAMIC = new DynamicDistanceModule();

    private static KeyBinding guiKey;
    private static KeyBinding presetKey;
    private static KeyBinding dynamicKey;
    private static KeyBinding hudKey;

    @Override
    public void onInitializeClient() {
        ModuleManager.register(FPS);
        ModuleManager.register(GRAPHICS);
        ModuleManager.register(DYNAMIC);

        guiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.prorokvisuals.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.prorokvisuals"));
        presetKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.prorokvisuals.preset", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "category.prorokvisuals"));
        dynamicKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.prorokvisuals.dynamic", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_L, "category.prorokvisuals"));
        hudKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.prorokvisuals.hud", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, "category.prorokvisuals"));

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
        HudRenderCallback.EVENT.register(this::renderHud);
    }

    private void onTick(MinecraftClient client) {
        if (client.player == null) return;

        while (guiKey.wasPressed()) {
            client.setScreen(new ClickGuiScreen());
        }
        while (presetKey.wasPressed()) {
            GRAPHICS.mode.index = (GRAPHICS.mode.index + 1) % GRAPHICS.mode.modes.size();
            if (GRAPHICS.isEnabled()) {
                GRAPHICS.apply();
            } else {
                GRAPHICS.setEnabled(true);
            }
            message(client, "Пресет: " + GRAPHICS.preset().title);
        }
        while (dynamicKey.wasPressed()) {
            DYNAMIC.toggle();
            message(client, "Авто-дальность: " + (DYNAMIC.isEnabled() ? "вкл" : "выкл"));
        }
        while (hudKey.wasPressed()) {
            FPS.toggle();
        }

        DYNAMIC.tick(client);
    }

    private void renderHud(net.minecraft.client.gui.DrawContext context,
                           net.minecraft.client.render.RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!FPS.isEnabled() || client.options.hudHidden || client.getDebugHud().shouldShowDebugHud()) return;

        int fps = client.getCurrentFps();
        int color = fps >= 60 ? 0x55FF55 : fps >= 30 ? 0xFFFF55 : 0xFF5555;
        context.drawTextWithShadow(client.textRenderer, "FPS: " + fps, 4, 4, color);

        if (FPS.showPreset.value) {
            int view = client.options.getViewDistance().getValue();
            context.drawTextWithShadow(client.textRenderer,
                    GRAPHICS.preset().title + " | прорисовка: " + view + (DYNAMIC.isEnabled() ? " (авто)" : ""),
                    4, 15, 0xAAAAAA);
        }
    }

    private static void message(MinecraftClient client, String text) {
        if (client.player != null) {
            client.player.sendMessage(Text.literal("[Prorok Visuals] " + text), true);
        }
    }
}
