package com.neurodiversity.forge;

import com.neurodiversity.Neurodiversity;
import com.neurodiversity.menu.NeuroMenu;
import com.neurodiversity.registry.ModEffects;
import com.neurodiversity.registry.ModItems;
import com.neurodiversity.registry.ModMenus;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(Neurodiversity.MOD_ID)
public final class NeurodiversityForge {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, Neurodiversity.MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, Neurodiversity.MOD_ID);
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, Neurodiversity.MOD_ID);

    public static final RegistryObject<Item> ADHD_SCALE = ITEMS.register("adhd_scale", () -> {
        Item item = ModItems.newScale();
        ModItems.ADHD_SCALE = item;
        return item;
    });
    public static final RegistryObject<Item> WHITE_PRESCRIPTION = ITEMS.register("white_prescription", () -> {
        Item item = ModItems.newWhitePrescription();
        ModItems.WHITE_PRESCRIPTION = item;
        return item;
    });
    public static final RegistryObject<Item> RED_PRESCRIPTION = ITEMS.register("red_prescription", () -> {
        Item item = ModItems.newRedPrescription();
        ModItems.RED_PRESCRIPTION = item;
        return item;
    });
    public static final RegistryObject<Item> ATOMOXETINE = ITEMS.register("atomoxetine", () -> {
        Item item = ModItems.newAtomoxetine();
        ModItems.ATOMOXETINE = item;
        return item;
    });
    public static final RegistryObject<Item> CONCERTA = ITEMS.register("concerta", () -> {
        Item item = ModItems.newConcerta();
        ModItems.CONCERTA = item;
        return item;
    });
    public static final RegistryObject<MobEffect> DAYDREAM = MOB_EFFECTS.register("daydream", () -> {
        MobEffect effect = ModEffects.newDaydream();
        ModEffects.DAYDREAM = effect;
        return effect;
    });
    public static final RegistryObject<MenuType<NeuroMenu>> NEURO_MENU = MENUS.register("neuro_menu", () -> {
        MenuType<NeuroMenu> type = IForgeMenuType.create((id, inventory, buffer) -> new NeuroMenu(id, inventory));
        ModMenus.NEURO_MENU = type;
        return type;
    });

    public NeurodiversityForge() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        MENUS.register(bus);
        MOB_EFFECTS.register(bus);
    }
}
