package com.prorok.visuals;

/** Слайдер с числом. */
public class NumberSetting extends Setting {
    public double value;
    public final double min;
    public final double max;
    public final double step;

    public NumberSetting(String name, double value, double min, double max, double step) {
        super(name);
        this.min = min;
        this.max = max;
        this.step = step;
        set(value);
    }

    public void set(double v) {
        v = Math.round((v - min) / step) * step + min;
        this.value = Math.max(min, Math.min(max, v));
    }
}
