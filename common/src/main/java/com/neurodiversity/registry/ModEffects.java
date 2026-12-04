package com.neurodiversity.registry;

import com.neurodiversity.effect.DaydreamEffect;
import net.minecraft.world.effect.MobEffect;

public final class ModEffects {
    public static MobEffect DAYDREAM;

    private ModEffects() {
    }

    public static MobEffect newDaydream() {
        return new DaydreamEffect();
    }

    public static void bind(MobEffect effect) {
        DAYDREAM = effect;
    }
}
