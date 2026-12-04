package com.neurodiversity.fabric;

import com.neurodiversity.client.DaydreamOverlayController;
import com.neurodiversity.client.NeuroScreen;
import com.neurodiversity.registry.ModMenus;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.gui.screens.MenuScreens;

public final class NeurodiversityFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MenuScreens.register(ModMenus.NEURO_MENU, NeuroScreen::new);
        HudRenderCallback.EVENT.register((graphics, tickDelta) ->
                DaydreamOverlayController.render(graphics));
    }
}
