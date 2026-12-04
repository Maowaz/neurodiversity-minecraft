package com.neurodiversity.item;

import com.neurodiversity.core.MedicationManager;
import com.neurodiversity.data.PlayerProfile;
import java.util.List;
import net.minecraft.ChatFormatting;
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

public class MedicationItem extends Item {
    public static final String ATOMOXETINE = PlayerProfile.MED_ATOMOXETINE;
    public static final String CONCERTA = PlayerProfile.MED_CONCERTA;

    private final String type;

    public MedicationItem(Properties properties, String type) {
        super(properties);
        this.type = type;
    }

    public String type() {
        return type;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.consume(stack);
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.fail(stack);
        }
        boolean taken = MedicationManager.takePill(serverPlayer, stack);
        if (taken) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    net.minecraft.sounds.SoundEvents.GENERIC_DRINK,
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.55F, 1.2F);
            player.getCooldowns().addCooldown(this, 30);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            return InteractionResultHolder.consume(stack);
        }
        return InteractionResultHolder.fail(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (CONCERTA.equals(type)) {
            tooltip.add(Component.literal("§7每日一次；起效快，常见恶心、心悸、焦躁、食欲下降。").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("§7傍晚会明显困倦；§c必须睡觉才能缓解。").withStyle(ChatFormatting.RED));
        } else {
            tooltip.add(Component.literal("§7每日一次；需连续服用数日才逐渐稳定。").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("§7前 3 天副作用明显：恶心、嗜睡、疲劳、心悸。").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("§8可能在大动作中突然打盹。").withStyle(ChatFormatting.DARK_GRAY));
        }
        tooltip.add(Component.literal("§8一疗程 7 天；每天最多 1 次，需凭处方领取。").withStyle(ChatFormatting.DARK_GRAY));
    }
}
