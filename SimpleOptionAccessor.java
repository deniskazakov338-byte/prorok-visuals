package com.prorok.visuals.mixin;

import net.minecraft.client.option.SimpleOption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Доступ к полю value настройки, чтобы выставить яркость выше 1.0 (обычный setValue такое не пропускает). */
@Mixin(SimpleOption.class)
public interface SimpleOptionAccessor<T> {
    @Accessor("value")
    void prorokvisuals$setValueRaw(T value);
}
