package com.prorok.visuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class ProrokVisualsClient implements ClientModInitializer {
    public static final String MOD_ID = "prorokvisuals";

    // Функции отключены: они не регистрируются в меню и не работают.
    // Классы оставлены в проекте как заготовки на будущее.
    public static final FpsCounterModule FPS = new FpsCounterModule();
    public static final GraphicsPresetModule GRAPHICS = new GraphicsPresetModule();
    public static final DynamicDistanceModule DYNAMIC = new DynamicDistanceModule();

    /** Раздел Render: частицы вокруг существа под прицелом. */
    public static final TargetEffectsModule TARGET = new TargetEffectsModule();

    private static KeyBinding guiKey;

    @Override
    public void onInitializeClient() {
        ModuleManager.register(TARGET);

        guiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.prorokvisuals.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.prorokvisuals"));

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(TARGET::renderWorld);
    }

    private void onTick(MinecraftClient client) {
        if (client.player == null) return;

        while (guiKey.wasPressed()) {
            client.setScreen(new ClickGuiScreen());
        }

        TARGET.tick(client);
    }
}
