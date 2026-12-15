package com.prorok.visuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.util.ActionResult;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class ProrokVisualsClient implements ClientModInitializer {
    public static final String MOD_ID = "prorokvisuals";

    // Старые функции отключены (не регистрируются в меню). Классы оставлены как заготовки.
    public static final FpsCounterModule FPS = new FpsCounterModule();
    public static final GraphicsPresetModule GRAPHICS = new GraphicsPresetModule();
    public static final DynamicDistanceModule DYNAMIC = new DynamicDistanceModule();

    // Render
    public static final ZoomModule ZOOM = new ZoomModule();
    public static final CrosshairModule CROSSHAIR = new CrosshairModule();
    public static final TargetEffectsModule TARGET = new TargetEffectsModule();
    public static final AtmosphereModule ATMOSPHERE = new AtmosphereModule();
    public static final FullbrightModule FULLBRIGHT = new FullbrightModule();
    // Visual
    public static final SwingAnimationModule SWING = new SwingAnimationModule();
    public static final JumpCircleModule JUMP = new JumpCircleModule();
    public static final WatermarkModule WATERMARK = new WatermarkModule();
    public static final KillEffectModule KILL = new KillEffectModule();
    public static final TrailsModule TRAILS = new TrailsModule();
    public static final HatModule HAT = new HatModule();
    // Player
    public static final CustomHandsModule HANDS = new CustomHandsModule();

    private static KeyBinding guiKey;
    private static KeyBinding zoomKey;

    @Override
    public void onInitializeClient() {
        ModuleManager.register(ZOOM);
        ModuleManager.register(CROSSHAIR);
        ModuleManager.register(TARGET);
        ModuleManager.register(ATMOSPHERE);
        ModuleManager.register(FULLBRIGHT);
        ModuleManager.register(SWING);
        ModuleManager.register(JUMP);
        ModuleManager.register(WATERMARK);
        ModuleManager.register(KILL);
        ModuleManager.register(TRAILS);
        ModuleManager.register(HAT);
        ModuleManager.register(HANDS);

        guiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.prorokvisuals.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.prorokvisuals"));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.prorokvisuals.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "category.prorokvisuals"));

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(ZOOM::restore);
        ClientLifecycleEvents.CLIENT_STOPPING.register(FULLBRIGHT::restore);
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient) KILL.onAttack(entity);
            return ActionResult.PASS;
        });
        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            ATMOSPHERE.renderTint(context);
            CROSSHAIR.render(context);
            WATERMARK.render(context);
        });
        WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> {
            TARGET.renderWorld(context);
            ATMOSPHERE.renderWorld(context);
            JUMP.renderWorld(context);
            KILL.renderWorld(context);
            TRAILS.renderWorld(context);
            HAT.renderWorld(context);
        });
    }

    private void onTick(MinecraftClient client) {
        if (client.player == null) {
            ZOOM.restore(client);
            FULLBRIGHT.restore(client);
            return;
        }

        while (guiKey.wasPressed()) {
            client.setScreen(new ClickGuiScreen());
        }

        ZOOM.tick(client, zoomKey.isPressed());
        FULLBRIGHT.tick(client);
        TARGET.tick(client);
        JUMP.tick(client);
        KILL.tick(client);
    }
}
