package com.neurodiversity.core;

import com.neurodiversity.data.NeuroSavedData;
import com.neurodiversity.data.PlayerProfile;
import com.neurodiversity.util.Texts;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;

/** Handles dosing, treatment windows, adverse effects and Concerta's evening crash. */
public final class MedicationManager {
    public static final String TAG_CYCLE_DAY = "nd_cycle_day";

    public static final String NAUSEA = "nausea";
    public static final String DROWSINESS = "drowsiness";
    public static final String FATIGUE = "fatigue";
    public static final String PALPITATIONS = "palpitations";
    public static final String IRRITABILITY = "irritability";
    public static final String APPETITE_LOSS = "appetite_loss";

    private static final List<String> ATOMOXETINE_EFFECTS =
            List.of(NAUSEA, DROWSINESS, FATIGUE, PALPITATIONS);
    private static final List<String> CONCERTA_EFFECTS =
            List.of(NAUSEA, PALPITATIONS, IRRITABILITY, APPETITE_LOSS);

    private MedicationManager() {
    }

    public static boolean takePill(ServerPlayer player, ItemStack stack) {
        if (!(stack.getItem() instanceof com.neurodiversity.item.MedicationItem medication)) {
            return false;
        }
        NeuroSavedData data = NeuroSavedData.get(player.server);
        PlayerProfile profile = data.profile(player);
        if (!profile.hasAdhd()) {
            Texts.chat(player, "§c你没有 ADHD 诊断，这类药物对你没有适应症。");
            return false;
        }
        String med = medication.type();
        long day = ClinicalService.day(player);
        CompoundTag tag = stack.getTag();
        long cycle = tag != null && tag.contains(TAG_CYCLE_DAY) ? tag.getLong(TAG_CYCLE_DAY) : -1;
        if (cycle >= 0 && day > cycle + PlayerProfile.COURSE_DAYS - 1) {
            Texts.chat(player, "§c这张处方对应的取药周期已经结束（最晚可服用到第 "
                    + (cycle + PlayerProfile.COURSE_DAYS - 1) + " 天）。请去医师处复诊。");
            return false;
        }
        if (profile.lastDoseDay() == day) {
            Texts.chat(player, "§e今天已经服过药了。");
            return false;
        }
        boolean switchToNewCycle = profile.courseActive(day)
                && cycle >= 0 && profile.cycleDay() >= 0 && cycle > profile.cycleDay();
        if (profile.courseActive(day) && !switchToNewCycle) {
            if (!med.equals(profile.medType())) {
                Texts.chat(player, "§c本疗程仍在进行中，请勿自行更换药物；如有需要请先复诊。");
                return false;
            }
        } else if (switchToNewCycle) {
            profile.startNewCourse(med, day, cycle);
            Texts.chat(player, "§7新的处方周期开始了，之前的疗程记录已归档。");
        } else {
            profile.startCourseIfNeeded(med, day, cycle);
        }

        int courseDay = Math.max(0, profile.courseDay(day));
        List<String> effects = rollSideEffects(player, med, courseDay);
        profile.recordDose(med, day, cycle, effects);
        data.mark();

        String medLabel = ClinicalService.medLabel(med);
        Texts.chat(player, "§f你服用了§d" + medLabel + "§f（本疗程第 " + (courseDay + 1) + " 天）。");
        if (effects.isEmpty()) {
            Texts.chat(player, "§7这一次没有明显的不良反应。");
        } else {
            List<String> labels = new ArrayList<>();
            for (String effect : effects) {
                labels.add(effectLabel(effect));
            }
            Texts.chat(player, "§c副作用开始出现：§f" + String.join("、", labels));
            if (effects.contains(DROWSINESS)) {
                Texts.chat(player, "§7嗜睡：行动中每次困意发作有 10% 概率突然打盹。");
            }
            if (effects.contains(PALPITATIONS)) {
                Texts.heartbeat(player);
            }
        }
        if (PlayerProfile.MED_CONCERTA.equals(med)) {
            Texts.chat(player, "§6专注达会在傍晚带来难以抵御的困倦；只有睡觉能缓解。");
        }
        return true;
    }

    private static List<String> rollSideEffects(ServerPlayer player, String med, int courseDay) {
        List<String> base = new ArrayList<>(
                PlayerProfile.MED_CONCERTA.equals(med) ? CONCERTA_EFFECTS : ATOMOXETINE_EFFECTS);
        boolean trigger;
        if (courseDay <= 2) {
            trigger = true;
        } else {
            trigger = player.getRandom().nextFloat() < 0.20F;
        }
        if (!trigger) {
            return List.of();
        }
        AsdSubfeature.shuffle(base, player.getRandom());
        int count = 1 + player.getRandom().nextInt(base.size());
        return new ArrayList<>(base.subList(0, count));
    }

    public static void tick(ServerPlayer player) {
        NeuroSavedData data = NeuroSavedData.get(player.server);
        PlayerProfile profile = data.profile(player);
        long day = ClinicalService.day(player);
        if (profile.concertaDrowsy() && !profile.courseActive(day)) {
            profile.clearConcertaDrowsy();
            data.mark();
        }
        if (!profile.hasAdhd() || profile.medType().isEmpty()) {
            return;
        }
        if (!profile.symptomsEnabled()) {
            return;
        }
        if (!profile.courseActive(day)) {
            return;
        }
        long countdown = player.tickCount;
        if (profile.tookDoseOn(day)) {
            List<String> effects = profile.sideEffectsFor(day);
            if (!effects.isEmpty() && countdown % 600 == 0) {
                String chosen = effects.get(player.getRandom().nextInt(effects.size()));
                applyEffect(player, chosen);
            }
            // Atomoxetine's drowsiness has a 10% chance per minute of an
            // involuntary microsleep while the player is doing something.
            if (effects.contains(DROWSINESS) && countdown % 1200 == 0
                    && player.getRandom().nextFloat() < 0.10F) {
                microsleep(player, "§8你在行动中睡着了……", "§7手里的动作停了下来");
            }
        }
        if (PlayerProfile.MED_CONCERTA.equals(profile.medType())) {
            long time = ClinicalService.timeOfDay(player);
            if (!profile.concertaDrowsy() && profile.lastDrowsyDay() != day
                    && time >= 11500 && time < 14000 && !player.isSleeping()) {
                profile.triggerConcertaDrowsy(day);
                data.mark();
                Texts.title(player, "§7昏昏欲睡……", "§7专注达的药效正在消退，你只想躺下");
                Texts.chat(player, "§6一阵强烈的困意袭来。你必须在床上睡一觉，才能摆脱这种感觉。");
                player.playNotifySound(net.minecraft.sounds.SoundEvents.PLAYER_BREATH,
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.6F, 0.65F);
            }
            if (profile.concertaDrowsy() && !player.isSleeping()) {
                if (countdown % 80 == 0) {
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1, false, false, true));
                    player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 100, 0, false, false, true));
                }
                if (countdown % 1200 == 0) {
                    Texts.action(player, "§7眼皮越来越沉……去睡觉吧");
                }
                if (countdown % 600 == 0 && player.getRandom().nextFloat() < 0.08F) {
                    microsleep(player, "§6你靠着墙就睡着了", "§7几秒后才猛地惊醒");
                }
            }
        }
    }

    public static void onSleep(ServerPlayer player) {
        PlayerProfile profile = NeuroSavedData.get(player.server).profile(player);
        if (profile.concertaDrowsy()) {
            profile.clearConcertaDrowsy();
            NeuroSavedData.get(player.server).mark();
            Texts.chat(player, "§a你睡了一觉，专注达带来的傍晚困倦消散了。");
        }
    }

    private static void applyEffect(ServerPlayer player, String effect) {
        switch (effect) {
            case NAUSEA -> {
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 180, 0, false, false, true));
                Texts.action(player, "§7胃里一阵翻江倒海……");
            }
            case DROWSINESS -> {
                if (player.getRandom().nextFloat() < 0.10F) {
                    microsleep(player, "§8你在行动中睡着了……", "§7手里的动作停了下来");
                } else {
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 0, false, false, true));
                    Texts.action(player, "§7困意涌上来，你的动作变慢了");
                }
            }
            case FATIGUE -> {
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 300, 1, false, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0, false, false, true));
                Texts.action(player, "§7疲劳感压着你，手脚发沉");
            }
            case PALPITATIONS -> {
                Texts.heartbeat(player);
                Texts.action(player, "§c心悸：你能清楚地听见自己的心跳");
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 40, 0, false, false, true));
            }
            case IRRITABILITY -> {
                player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                Texts.action(player, "§c焦躁不安：你忍不住用力挥了一下手");
                player.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BASS.value(),
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.4F, 0.6F);
            }
            case APPETITE_LOSS -> {
                player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 400, 1, false, false, true));
                Texts.action(player, "§7毫无食欲，你并不想吃东西");
            }
            default -> {
            }
        }
    }

    private static void microsleep(ServerPlayer player, String title, String subtitle) {
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 7, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 80, 7, false, false, true));
        player.setSprinting(false);
        Texts.title(player, title, subtitle);
        player.playNotifySound(net.minecraft.sounds.SoundEvents.PLAYER_HURT,
                net.minecraft.sounds.SoundSource.PLAYERS, 0.35F, 0.5F);
    }

    public static String effectLabel(String effect) {
        return switch (effect) {
            case NAUSEA -> "恶心";
            case DROWSINESS -> "嗜睡";
            case FATIGUE -> "疲劳";
            case PALPITATIONS -> "心悸";
            case IRRITABILITY -> "焦躁";
            case APPETITE_LOSS -> "无食欲";
            default -> effect;
        };
    }
}
