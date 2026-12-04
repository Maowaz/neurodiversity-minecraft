package com.neurodiversity.util;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class Stacks {
    private Stacks() {
    }

    public static ItemStack named(Item item, String name, String... lore) {
        return named(new ItemStack(item), name, lore);
    }

    public static ItemStack named(ItemStack stack, String name, String... lore) {
        stack.setHoverName(Component.literal(name).withStyle(style -> style.withItalic(false)));
        if (lore.length > 0) {
            CompoundTag display = stack.getOrCreateTagElement("display");
            ListTag list = new ListTag();
            for (String line : lore) {
                list.add(StringTag.valueOf(Component.Serializer.toJson(
                        Component.literal(line).withStyle(style -> style.withItalic(false)))));
            }
            display.put("Lore", list);
        }
        return stack;
    }

    public static ItemStack named(ItemStack stack, String name, List<String> lore) {
        return named(stack, name, lore.toArray(new String[0]));
    }
}
