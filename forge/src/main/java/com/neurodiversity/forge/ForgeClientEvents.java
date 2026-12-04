package com.neurodiversity.forge;

import com.neurodiversity.Neurodiversity;
import com.neurodiversity.client.DaydreamOverlayController;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Neurodiversity.MOD_ID, value = Dist.CLIENT)
public final class ForgeClientEvents {
    private ForgeClientEvents() {
    }

    @SubscribeEvent
    public static void renderOverlay(RenderGuiEvent.Post event) {
        DaydreamOverlayController.render(event.getGuiGraphics());
    }
}
