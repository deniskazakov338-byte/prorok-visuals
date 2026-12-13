package com.prorok.visuals;

/** Счётчик FPS в углу экрана. */
public class FpsCounterModule extends Module {
    public final BoolSetting showPreset = add(new BoolSetting("Preset", true));

    public FpsCounterModule() {
        super("FPS Counter", Category.VISUALS, true);
        this.keyHint = "J";
    }
}
