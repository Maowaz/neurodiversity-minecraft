package com.neurodiversity.util;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

public final class Texts {
    private Texts() {
    }

    public static Component c(String text) {
        return Component.literal(text);
    }

    public static void chat(ServerPlayer player, String text) {
        player.sendSystemMessage(Component.literal(text));
    }

    public static void lines(ServerPlayer player, List<String> lines) {
        for (String line : lines) {
            player.sendSystemMessage(Component.literal(line));
        }
    }

    public static void action(ServerPlayer player, String text) {
        player.displayClientMessage(Component.literal(text), true);
    }

    public static void title(ServerPlayer player, String title, String subtitle) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 20));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.literal(title)));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(subtitle)));
    }

    public static void softChime(ServerPlayer player, float pitch) {
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(),
                SoundSource.PLAYERS, 0.35F, pitch);
    }

    public static void heartbeat(ServerPlayer player) {
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASEDRUM.value(),
                SoundSource.PLAYERS, 0.35F, 0.7F);
    }

    public static void give(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (!player.getInventory().add(stack)) {
            ItemEntity entity = player.drop(stack, false);
            if (entity != null) {
                entity.setNoPickUpDelay();
            }
        }
        player.containerMenu.broadcastChanges();
    }
}
