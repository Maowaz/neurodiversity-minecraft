package com.neurodiversity.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Hidden marker effect used by the client to enable the daydream haze overlay. */
public final class DaydreamEffect extends MobEffect {
    public DaydreamEffect() {
        super(MobEffectCategory.NEUTRAL, 0xB8D8E8);
    }
}
