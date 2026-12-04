package com.neurodiversity.client;

import com.neurodiversity.registry.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * A soft frosted-glass haze for the daydream state. It uses only translucent
 * GUI bands, so it cannot black out the world or leave stale shader state on
 * any renderer.
 */
public final class DaydreamOverlayController {
    private DaydreamOverlayController() {
    }

    public static void render(GuiGraphics graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || ModEffects.DAYDREAM == null) {
            return;
        }
        MobEffectInstance effect = minecraft.player.getEffect(ModEffects.DAYDREAM);
        if (effect == null) {
            return;
        }
        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();
        // Very light overall haze, with slightly stronger mist toward the top
        // and bottom edges for a frosted/condensation feel.
        graphics.fill(0, 0, width, height, 0x2AE8F3F5);
        graphics.fillGradient(0, 0, width, height / 2, 0x22F4FBFC, 0x00F4FBFC);
        graphics.fillGradient(0, height / 2, width, height, 0x00F4FBFC, 0x22F4FBFC);
    }
}
