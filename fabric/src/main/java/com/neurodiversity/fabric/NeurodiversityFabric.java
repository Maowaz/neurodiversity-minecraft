package com.neurodiversity.fabric;

import com.neurodiversity.Neurodiversity;
import com.neurodiversity.command.NeuroCommand;
import com.neurodiversity.core.NeuroEngine;
import com.neurodiversity.menu.NeuroMenu;
import com.neurodiversity.registry.ModEffects;
import com.neurodiversity.registry.ModItems;
import com.neurodiversity.registry.ModMenus;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;

public final class NeurodiversityFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Item scale = registerItem("adhd_scale", ModItems.newScale());
        Item white = registerItem("white_prescription", ModItems.newWhitePrescription());
        Item red = registerItem("red_prescription", ModItems.newRedPrescription());
        Item atomoxetine = registerItem("atomoxetine", ModItems.newAtomoxetine());
        Item concerta = registerItem("concerta", ModItems.newConcerta());
        ModItems.bind(scale, white, red, atomoxetine, concerta);
        ModEffects.bind(Registry.register(BuiltInRegistries.MOB_EFFECT,
                Neurodiversity.id("daydream"), ModEffects.newDaydream()));

        ModMenus.NEURO_MENU = Registry.register(BuiltInRegistries.MENU,
                Neurodiversity.id("neuro_menu"),
                new MenuType<>(NeuroMenu::new, FeatureFlags.VANILLA_SET));

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                NeuroCommand.register(dispatcher));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                NeuroEngine.onJoin(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                NeuroEngine.onLogout(handler.player));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                NeuroEngine.tick(player);
            }
        });

        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!world.isClientSide && player instanceof ServerPlayer serverPlayer) {
                if (NeuroEngine.onEntityInteract(serverPlayer, entity)) {
                    return InteractionResult.SUCCESS;
                }
            }
            return InteractionResult.PASS;
        });

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!world.isClientSide && hand == InteractionHand.MAIN_HAND
                    && player instanceof ServerPlayer serverPlayer) {
                if (NeuroEngine.onRightClickBlock(serverPlayer, hitResult.getBlockPos(),
                        player.getItemInHand(hand))) {
                    return InteractionResult.SUCCESS;
                }
            }
            return InteractionResult.PASS;
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!world.isClientSide && player instanceof ServerPlayer serverPlayer
                    && NeuroEngine.onAttack(serverPlayer, entity)) {
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });

        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayer serverPlayer) {
                NeuroEngine.onBlockBroken(serverPlayer, state);
            }
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayer serverPlayer) {
                NeuroEngine.onDamaged(serverPlayer, source, amount);
            }
            return true;
        });

        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) ->
                NeuroEngine.onChat(sender, message.signedContent()));
    }

    private static Item registerItem(String name, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, Neurodiversity.id(name), item);
    }
}
