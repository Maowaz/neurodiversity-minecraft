package com.neurodiversity.client;

import com.neurodiversity.Neurodiversity;
import com.neurodiversity.menu.NeuroMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class NeuroScreen extends AbstractContainerScreen<NeuroMenu> {
    private static final ResourceLocation TEXTURE = Neurodiversity.id("textures/gui/neuro_menu.png");

    public NeuroScreen(NeuroMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.inventoryLabelY = -1000;
        this.titleLabelY = 6;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        // AbstractContainerScreen itself does not call this in 1.20.1;
        // vanilla container screens call it from their render override.
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0x3F3F46, false);
        String titleText = this.title.getString();
        String hint;
        if (titleText.contains("初始诊断")) {
            hint = "悬停查看病症 · 点击选择 · Esc 关闭";
        } else if (titleText.contains("精神科")) {
            hint = "点击卡片开方 · 每次复诊间隔 7 个游戏日";
        } else if (titleText.contains("药房")) {
            hint = "凭处方取药 · 每日最多服用一次";
        } else {
            hint = "医疗档案 · /neuro 可再次打开";
        }
        graphics.drawString(this.font, hint, 8, 142, 0x6B7280, false);
        graphics.drawString(this.font, "Neurodiversity 1.20.1", 8, 153, 0x9CA3AF, false);
    }
}
