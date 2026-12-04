package com.neurodiversity.fabric;

import com.neurodiversity.client.NeuroScreen;
import com.neurodiversity.registry.ModMenus;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;

public final class NeurodiversityFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MenuScreens.register(ModMenus.NEURO_MENU, NeuroScreen::new);
    }
}
