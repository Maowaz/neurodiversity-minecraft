package com.neurodiversity.item;

import com.neurodiversity.core.AsdProfile;
import com.neurodiversity.data.NeuroSavedData;
import com.neurodiversity.data.PlayerProfile;
import com.neurodiversity.util.Texts;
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

public class DiagnosisScaleItem extends Item {
    public DiagnosisScaleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.fail(stack);
        }
        PlayerProfile profile = NeuroSavedData.get(serverPlayer.server).profile(serverPlayer);
        if (!profile.isDiagnosed()) {
            Texts.chat(serverPlayer, "§e量表上什么也没有。请先完成诊断选择（/neuro）。");
            return InteractionResultHolder.fail(stack);
        }
        profile.setScaleUsed(true);
        NeuroSavedData.get(serverPlayer.server).mark();

        Texts.chat(serverPlayer, "§8§m                                                  ");
        Texts.chat(serverPlayer, "§b          神经多样性评估量表（自评）");
        Texts.chat(serverPlayer, "§7受评者：§f" + serverPlayer.getGameProfile().getName());
        Texts.chat(serverPlayer, "§7结果：§l" + profile.diagnosis().color() + profile.diagnosis().label());
        if (profile.hasAdhd()) {
            Texts.chat(serverPlayer, "§6ADHD 表现型：§l"
                    + (profile.adhdType() == null ? "未记录" : profile.adhdType().label()));
            Texts.chat(serverPlayer, "§7说明：本量表依据核心症状进行模拟，不构成真实医疗诊断。");
        }
        if (profile.hasAsd() && profile.asdProfile() != null) {
            AsdProfile asd = profile.asdProfile();
            for (String line : asd.describe()) {
                Texts.chat(serverPlayer, line);
            }
        }
        if (profile.diagnosis() == com.neurodiversity.core.Diagnosis.ASD) {
            Texts.chat(serverPlayer, "§7量表只显示 ASD 相关信息；如需 ADHD 评估，请到精神科医师处。");
        }
        Texts.chat(serverPlayer, "§8§m                                                  ");
        serverPlayer.getCooldowns().addCooldown(this, 20);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7持在手中右键：查看自己的诊断结果").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("§8可在精神科医师处以 1 个绿宝石购买").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("§8注意：这是游戏内的模拟量表，不是现实医疗工具。").withStyle(ChatFormatting.DARK_GRAY));
    }
}
