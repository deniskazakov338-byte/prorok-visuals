package com.prorok.visuals;

/** Счётчик FPS в углу экрана. */
public class FpsCounterModule extends Module {
    public final BoolSetting showPreset = add(new BoolSetting("Пресет", true));

    public FpsCounterModule() {
        super("FPS-счётчик", Category.VISUALS, true);
        this.keyHint = "J";
    }
}
