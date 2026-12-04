package com.neurodiversity.item;

import com.neurodiversity.data.PlayerProfile;
import com.neurodiversity.util.Texts;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class PrescriptionItem extends Item {
    public static final String RX_WHITE = "white";
    public static final String RX_RED = "red";
    public static final String TAG_OWNER = "nd_rx_owner";
    public static final String TAG_COLOR = "nd_rx_color";
    public static final String TAG_MED = "nd_rx_med";
    public static final String TAG_DAY = "nd_rx_day";

    private final String color;

    public PrescriptionItem(Properties properties, String color) {
        super(properties);
        this.color = color;
    }

    public String color() {
        return color;
    }

    public static ItemStack create(String color, String med, long day, UUID owner) {
        Item item = RX_RED.equals(color) ? com.neurodiversity.registry.ModItems.RED_PRESCRIPTION
                : com.neurodiversity.registry.ModItems.WHITE_PRESCRIPTION;
        ItemStack stack = new ItemStack(item);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(TAG_COLOR, color);
        tag.putString(TAG_MED, med);
        tag.putLong(TAG_DAY, day);
        tag.putUUID(TAG_OWNER, owner);
        return stack;
    }

    public static boolean belongsTo(ItemStack stack, UUID owner) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.hasUUID(TAG_OWNER) && owner.equals(tag.getUUID(TAG_OWNER));
    }

    public static String colorOf(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? "" : tag.getString(TAG_COLOR);
    }

    public static String medOf(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return "";
        }
        String med = tag.getString(TAG_MED);
        if (med.isEmpty()) {
            med = RX_RED.equals(tag.getString(TAG_COLOR)) ? PlayerProfile.MED_CONCERTA : PlayerProfile.MED_ATOMOXETINE;
        }
        return med;
    }

    public static long dayOf(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? -1 : tag.getLong(TAG_DAY);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            String color = colorOf(stack);
            String med = medOf(stack);
            long day = dayOf(stack);
            Texts.chat(serverPlayer, "§8§m                                                  ");
            Texts.chat(serverPlayer, "§f处方笺：§l" + (RX_RED.equals(color) ? "§c红色处方" : "§f白色处方"));
            Texts.chat(serverPlayer, "§7药物：§d" + (PlayerProfile.MED_CONCERTA.equals(med)
                    ? "专注达（哌甲酯缓释制剂）" : "托莫西汀"));
            Texts.chat(serverPlayer, "§7开具日期：§e第 " + day + " 个游戏日");
            Texts.chat(serverPlayer, "§7请携带此处方到社区卫生中心的§a药师§7处取药。");
            Texts.chat(serverPlayer, "§8处方仅限本人使用。");
            Texts.chat(serverPlayer, "§8§m                                                  ");
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        long day = dayOf(stack);
        String med = medOf(stack);
        tooltip.add(Component.literal("§7药物：" + (PlayerProfile.MED_CONCERTA.equals(med) ? "专注达" : "托莫西汀"))
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("§7开具：第 " + day + " 个游戏日").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("§8右键查看详情；交给药师取药").withStyle(ChatFormatting.DARK_GRAY));
        if (RX_RED.equals(color)) {
            tooltip.add(Component.literal("§c红色处方需要每 7 天复诊。").withStyle(ChatFormatting.RED));
        }
    }
}
