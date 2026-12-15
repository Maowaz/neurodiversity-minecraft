package com.neurodiversity.core;

import com.neurodiversity.data.NeuroSavedData;
import com.neurodiversity.data.PlayerProfile;
import com.neurodiversity.menu.NeuroMenu;
import com.neurodiversity.registry.ModEffects;
import com.neurodiversity.registry.ModItems;
import com.neurodiversity.util.Texts;
import com.neurodiversity.world.ClinicBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundPlayerLookAtPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Server-side simulation of ADHD and ASD experiences. */
public final class NeuroEngine {
    /**
     * Baseline 1.0.1 tuning. Each player's {@link SymptomPace} multiplies this
     * interval; 0.72 makes standard pace about 28% faster than the pre-1.0.1
     * balance while leaving medication safety rules untouched.
     */
    private static final double BASE_SYMPTOM_INTERVAL_SCALE = 0.72D;
    private static final double RUSH_DASH_SPEED = 0.65D;

    private static final Map<UUID, RuntimeState> STATES = new HashMap<>();

    private NeuroEngine() {
    }

    public static RuntimeState state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), RuntimeState::new);
    }

    public static void onJoin(ServerPlayer player) {
        NeuroSavedData data = NeuroSavedData.get(player.server);
        PlayerProfile profile = data.profile(player);
        profile.setFirstJoinDay(ClinicalService.day(player));
        data.mark();
        RuntimeState rt = state(player);
        rt.lastDimension = player.level().dimension();
        rt.lastDay = ClinicalService.day(player);
        rt.wasRaining = player.serverLevel().isRaining();
        try {
            ClinicBuilder.ensure(player);
        } catch (RuntimeException exception) {
            com.neurodiversity.Neurodiversity.LOGGER.error("Could not create the community clinic", exception);
            Texts.chat(player, "§c社区卫生中心生成失败，请联系管理员查看日志。");
        }
        if (!profile.isDiagnosed()) {
            rt.pendingSelectionAt = player.serverLevel().getGameTime() + 30;
            Texts.chat(player, "§b欢迎来到神经多样性世界。");
            Texts.chat(player, "§7请在弹出的界面中选择你的神经类型。若界面没有出现，输入 §e/neuro§7。");
        } else {
            rt.pendingSelectionAt = -1;
            if (!profile.starterGiven()) {
                // Recover older/partially-created profiles without recreating the choice.
                profile.setStarterGiven(true);
                profile.setGuideGiven(true);
                Texts.give(player, ClinicalService.guideBook());
                Texts.give(player, new ItemStack(net.minecraft.world.item.Items.EMERALD, 3));
                data.mark();
            }
        }
    }

    public static void onDiagnosisAssigned(ServerPlayer player) {
        RuntimeState rt = state(player);
        rt.nextAttention = 0;
        rt.nextHyperactivity = 0;
        rt.nextStim = 0;
        rt.pendingSelectionAt = -1;
    }

    public static void onLogout(ServerPlayer player) {
        STATES.remove(player.getUUID());
    }

    public static void onRespawn(ServerPlayer player) {
        RuntimeState rt = state(player);
        rt.wasSleeping = false;
        rt.distractionTicks = 0;
        clearDaydreamEffect(player);
        rt.lastDimension = player.level().dimension();
        PlayerProfile profile = NeuroSavedData.get(player.server).profile(player);
        if (profile.hasAsd() && profile.symptomsEnabled()) {
            routineStress(player, profile, rt, "死亡与重生打断了你的存在方式");
        }
        rt.lastDay = ClinicalService.day(player);
    }

    public static void tick(ServerPlayer player) {
        if (player.isDeadOrDying() || player.isSpectator()) {
            return;
        }
        RuntimeState rt = state(player);
        PlayerProfile profile = NeuroSavedData.get(player.server).profile(player);
        long now = player.serverLevel().getGameTime();
        long day = ClinicalService.day(player);

        if (!profile.isDiagnosed()) {
            if (rt.pendingSelectionAt > 0 && now >= rt.pendingSelectionAt) {
                rt.pendingSelectionAt = -1;
                ClinicalService.openSelection(player);
            }
            return;
        }

        boolean sleeping = player.isSleeping();
        if (sleeping && !rt.wasSleeping) {
            MedicationManager.onSleep(player);
        }
        rt.wasSleeping = sleeping;

        if (player.tickCount % 20 == 0) {
            MedicationManager.tick(player);
        }

        if (day != rt.lastDay) {
            rt.lastDay = day;
            if (!profile.medType().isEmpty() && profile.courseStartDay() >= 0
                    && day > profile.courseStartDay() + PlayerProfile.COURSE_DAYS - 1
                    && rt.lastCourseEndNotified != profile.courseStartDay()) {
                rt.lastCourseEndNotified = profile.courseStartDay();
                Texts.chat(player, "§7本次 7 天用药疗程已经结束。若仍需药物治疗，请去医师处复诊。");
            }
        }

        if (!profile.symptomsEnabled()) {
            rt.distractionTicks = 0;
            clearDaydreamEffect(player);
            return;
        }

        if (rt.lastDimension != null && !rt.lastDimension.equals(player.level().dimension())) {
            rt.lastDimension = player.level().dimension();
            routineStress(player, profile, rt, "你进入了另一个维度，环境变化太快了");
        }
        boolean raining = player.serverLevel().isRaining();
        if (raining != rt.wasRaining) {
            rt.wasRaining = raining;
            if (raining && player.getRandom().nextFloat() < 0.35F) {
                routineStress(player, profile, rt, "天气突然变了，原定的安排被打乱了");
            }
        }

        if (rt.pendingTradeClose > 0 && now >= rt.pendingTradeClose) {
            rt.pendingTradeClose = -1;
            if (player.containerMenu instanceof MerchantMenu) {
                player.closeContainer();
                Texts.chat(player, "§e你听着村民说话，注意力却飘走了，交易界面自动关上了。");
            }
        }

        tickDistraction(player, rt);

        if (profile.hasAdhd()) {
            ensureAdhdTimers(player, profile, rt);
            tickAdhd(player, profile, rt, now);
        }
        if (profile.hasAsd() && profile.asdProfile() != null) {
            ensureAsdTimers(player, profile, rt);
            tickAsd(player, profile, rt, now);
        }

        if (profile.hasAdhd() && profile.adhdType() != null && profile.adhdType().hasHyperactivity()) {
            if (player.containerMenu != player.inventoryMenu && !(player.containerMenu instanceof NeuroMenu)) {
                rt.openContainerTicks++;
                if (rt.openContainerTicks > 500 && rt.openContainerTicks % 100 == 0
                        && player.getRandom().nextFloat() < 0.25F) {
                    player.closeContainer();
                    Texts.chat(player, "§e你等不下去了，猛地关上了界面。");
                }
            } else {
                rt.openContainerTicks = 0;
            }
        }
    }

    private static void ensureAdhdTimers(ServerPlayer player, PlayerProfile profile, RuntimeState rt) {
        long now = player.serverLevel().getGameTime();
        if (rt.nextAttention <= 0) {
            rt.nextAttention = now + scaleInterval(profile, 900 + player.getRandom().nextInt(1800));
        }
        if (rt.nextHyperactivity <= 0) {
            rt.nextHyperactivity = now + scaleInterval(profile, 900 + player.getRandom().nextInt(1800));
        }
    }

    private static void ensureAsdTimers(ServerPlayer player, PlayerProfile profile, RuntimeState rt) {
        long now = player.serverLevel().getGameTime();
        if (rt.nextStim <= 0) {
            rt.nextStim = now + scaleInterval(profile, 1800 + player.getRandom().nextInt(3000));
        }
        if (rt.nextSocialHint <= 0) {
            rt.nextSocialHint = now + 600;
        }
        if (rt.nextThunderCheck <= 0) {
            rt.nextThunderCheck = now + 600;
        }
    }

    /**
     * Three seconds of slow, involuntary gaze drift. This is server-driven
     * with vanilla player look-at packets so it works on Forge and Fabric
     * without a custom client channel. The camera is moved in small steps
     * rather than snapped around rapidly.
     */
    private static void startDistraction(ServerPlayer player, RuntimeState rt) {
        rt.distractionTicks = 60;
        rt.distractionStepCooldown = 0;
        rt.distractionYaw = player.getYRot();
        rt.distractionPitch = player.getXRot();
        if (ModEffects.DAYDREAM != null) {
            player.addEffect(new MobEffectInstance(ModEffects.DAYDREAM, 65, 0, false, false, false));
        }
    }

    private static void clearDaydreamEffect(ServerPlayer player) {
        if (ModEffects.DAYDREAM != null) {
            player.removeEffect(ModEffects.DAYDREAM);
        }
    }

    private static void tickDistraction(ServerPlayer player, RuntimeState rt) {
        if (rt.distractionTicks <= 0) {
            return;
        }
        if (player.isSleeping()) {
            rt.distractionTicks = 0;
            clearDaydreamEffect(player);
            return;
        }
        rt.distractionTicks--;
        if (rt.distractionTicks == 0) {
            clearDaydreamEffect(player);
            Texts.action(player, "§7你慢慢回过神来。");
            return;
        }
        if (rt.distractionStepCooldown-- > 0) {
            return;
        }
        // Small offsets every 0.4-0.6 seconds: visible drift, not a fast spin.
        rt.distractionStepCooldown = 8 + player.getRandom().nextInt(5);
        rt.distractionYaw = Mth.wrapDegrees(rt.distractionYaw
                + (player.getRandom().nextFloat() - 0.5F) * 10.0F);
        rt.distractionPitch = Mth.clamp(rt.distractionPitch
                + (player.getRandom().nextFloat() - 0.5F) * 6.0F, -65.0F, 65.0F);
        Vec3 eye = player.getEyePosition();
        Vec3 look = Vec3.directionFromRotation(rt.distractionPitch, rt.distractionYaw);
        Vec3 target = eye.add(look.scale(24.0D));
        player.connection.send(new ClientboundPlayerLookAtPacket(
                EntityAnchorArgument.Anchor.EYES, target.x, target.y, target.z));
        // Keep server-side rotation close to the forced client view as well.
        player.setYRot(rt.distractionYaw);
        player.setXRot(rt.distractionPitch);
        player.setYHeadRot(rt.distractionYaw);
    }

    private static long scaleInterval(PlayerProfile profile, long ticks) {
        double paceScale = profile.symptomPace().intervalScale();
        return Math.max(20L, Math.round(ticks * BASE_SYMPTOM_INTERVAL_SCALE * paceScale));
    }

    /** Re-schedule passive events immediately after the player changes pace. */
    public static void onPaceChanged(ServerPlayer player) {
        RuntimeState rt = state(player);
        rt.nextAttention = 0;
        rt.nextHyperactivity = 0;
        rt.nextStim = 0;
    }

    private static void tickAdhd(ServerPlayer player, PlayerProfile profile, RuntimeState rt, long now) {
        AdhdType type = profile.adhdType();
        if (type == null) {
            return;
        }
        float factor = profile.medicationSymptomFactor(ClinicalService.day(player));
        if (type.hasInattention() && now >= rt.nextAttention) {
            rt.nextAttention = now + (long) (scaleInterval(profile, 1400 + player.getRandom().nextInt(2600))
                    * (0.72F + factor * 0.7F));
            if (player.getRandom().nextFloat() <= factor) {
                inattentionEvent(player, profile, rt);
            }
        }
        if (type.hasHyperactivity() && now >= rt.nextHyperactivity) {
            rt.nextHyperactivity = now + (long) (scaleInterval(profile, 1200 + player.getRandom().nextInt(2400))
                    * (0.72F + factor * 0.7F));
            if (player.getRandom().nextFloat() <= factor) {
                hyperactivityEvent(player, profile, rt);
            }
        }
    }

    private static void inattentionEvent(ServerPlayer player, PlayerProfile profile, RuntimeState rt) {
        int roll = player.getRandom().nextInt(4);
        switch (roll) {
            case 0 -> {
                startDistraction(player, rt);
                Texts.action(player, "§e你走神了，视线不由自主地飘向别处……");
            }
            case 1 -> {
                ItemStack held = player.getMainHandItem();
                if (held.isDamageableItem() && !player.isCreative()) {
                    held.hurtAndBreak(1, player, ignored -> {
                    });
                    Texts.action(player, "§e你心不在焉地用了工具，耐久又掉了一点。");
                } else {
                    Texts.action(player, "§e你数了三次还是数错了，只好从头再来。");
                }
            }
            case 2 -> loseOrMisplaceItem(player, profile, rt);
            default -> {
                if (player.getRandom().nextBoolean()) {
                    Texts.action(player, "§e你突然想不起来自己刚才要做什么。");
                } else {
                    Texts.action(player, "§e时间不知不觉溜走了，你还没开始原本的计划。");
                }
            }
        }
    }

    private static void loseOrMisplaceItem(ServerPlayer player, PlayerProfile profile, RuntimeState rt) {
        if (player.getRandom().nextFloat() < 0.5F) {
            // Distracted misplacement: move one stack to a random empty slot.
            List<Integer> filled = new ArrayList<>();
            for (int i = 0; i < 36; i++) {
                if (!player.getInventory().getItem(i).isEmpty()) {
                    filled.add(i);
                }
            }
            if (filled.isEmpty()) {
                Texts.action(player, "§e你翻遍了口袋，也没有找到想找的东西。");
                return;
            }
            int from = filled.get(player.getRandom().nextInt(filled.size()));
            List<Integer> empty = new ArrayList<>();
            for (int i = 0; i < 36; i++) {
                if (player.getInventory().getItem(i).isEmpty()) {
                    empty.add(i);
                }
            }
            if (!empty.isEmpty()) {
                int to = empty.get(player.getRandom().nextInt(empty.size()));
                ItemStack stack = player.getInventory().removeItem(from, player.getInventory().getItem(from).getCount());
                player.getInventory().setItem(to, stack);
                player.inventoryMenu.broadcastChanges();
                Texts.action(player, "§e你一走神，东西被随手放到了别的格子里。");
                if (profile.hasAsd() && profile.asdProfile() != null
                        && profile.asdProfile().has(AsdSubfeature.OBJECT_PLACEMENT)) {
                    routineStress(player, profile, rt, "物品没有待在它固定的位置");
                }
            }
            return;
        }
        if (player.isCreative()) {
            Texts.action(player, "§e你突然找不到刚才拿在手里的东西了。");
            return;
        }
        List<Integer> filled = new ArrayList<>();
        for (int i = 0; i < 36; i++) {
            if (!player.getInventory().getItem(i).isEmpty()) {
                filled.add(i);
            }
        }
        if (filled.isEmpty()) {
            return;
        }
        int slot = filled.get(player.getRandom().nextInt(filled.size()));
        ItemStack source = player.getInventory().getItem(slot);
        int amount = source.getCount() > 1 ? 1 : source.getCount();
        ItemStack dropped = source.split(amount);
        if (source.isEmpty()) {
            player.getInventory().setItem(slot, ItemStack.EMPTY);
        }
        player.inventoryMenu.broadcastChanges();
        ItemEntity entity = player.drop(dropped, false);
        if (entity != null) {
            entity.setPickUpDelay(80);
            entity.setDeltaMovement(player.getRandom().nextGaussian() * 0.08D, 0.12D,
                    player.getRandom().nextGaussian() * 0.08D);
        }
        Texts.action(player, "§e你一走神，有东西从背包里滑落到了地上。");
        if (profile.hasAsd() && profile.asdProfile() != null
                && profile.asdProfile().has(AsdSubfeature.OBJECT_PLACEMENT)) {
            routineStress(player, profile, rt, "你固定的物品离开了原来的位置");
        }
    }

    private static void hyperactivityEvent(ServerPlayer player, PlayerProfile profile, RuntimeState rt) {
        int roll = player.getRandom().nextInt(5);
        switch (roll) {
            case 0 -> {
                if (player.onGround()) {
                    player.push(0.0D, 0.42D, 0.0D);
                    player.hurtMarked = true;
                }
                player.swing(InteractionHand.MAIN_HAND);
                int slot = player.getRandom().nextInt(9);
                player.getInventory().selected = slot;
                player.connection.send(new ClientboundSetCarriedItemPacket(slot));
                Texts.action(player, "§c你坐立不安，忍不住跳了一下、换了换手里的东西。");
            }
            case 1 -> {
                player.swing(InteractionHand.MAIN_HAND);
                player.playNotifySound(SoundEvents.NOTE_BLOCK_SNARE.value(), SoundSource.PLAYERS, 0.3F, 1.6F);
                Texts.action(player, "§c冲动先于思考：你突然动了一下，才意识到自己在做什么。");
            }
            case 2 -> {
                if (player.onGround()) {
                    player.push(0.0D, 0.42D, 0.0D);
                    player.hurtMarked = true;
                }
                Texts.action(player, "§c身体像被马达驱动着，你很难安静地站着。");
                if (player.getRandom().nextBoolean()) {
                    talkNearby(player, "§7" + player.getGameProfile().getName() + " 突然插了一句：『等一下，我刚刚想到——』");
                }
            }
            case 3 -> rushOutEvent(player);
            default -> {
                talkNearby(player, "§7" + player.getGameProfile().getName() + " 的话匣子突然打开了，停不下来。");
                Texts.action(player, "§c你忍不住说了很多话，语速越来越快。");
            }
        }
    }

    private static void rushOutEvent(ServerPlayer player) {
        // Keep the existing speed/jump effects, but hide their HUD icons so the
        // involuntary behavior is not announced through a status-effect prompt.
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 0, false, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.JUMP, 60, 0, false, false, false));
        if (!canRushForward(player)) {
            return;
        }
        Vec3 forward = Vec3.directionFromRotation(0.0F, player.getYRot());
        player.push(forward.x * RUSH_DASH_SPEED, 0.0D, forward.z * RUSH_DASH_SPEED);
        player.setSprinting(true);
        // Server-side velocity changes are not automatically mirrored to the
        // owning client for player entities. Send the vanilla motion packet
        // explicitly so the dash is visible in singleplayer and multiplayer.
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
        player.hurtMarked = false;
    }

    private static boolean canRushForward(ServerPlayer player) {
        return player.hurtTime <= 0
                && player.invulnerableTime <= 0
                && player.getFoodData().getFoodLevel() >= 3;
    }

    private static void talkNearby(ServerPlayer player, String message) {
        for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
            if (other != player && other.distanceToSqr(player) <= 12.0D * 12.0D) {
                other.sendSystemMessage(net.minecraft.network.chat.Component.literal(message));
            }
        }
    }

    private static void tickAsd(ServerPlayer player, PlayerProfile profile, RuntimeState rt, long now) {
        AsdProfile asd = profile.asdProfile();
        if (asd == null) {
            return;
        }
        if (now >= rt.nextStim) {
            rt.nextStim = now + scaleInterval(profile, 2200 + player.getRandom().nextInt(3600));
            List<AsdSubfeature> stereos = new ArrayList<>();
            for (AsdSubfeature feature : asd.features()) {
                if (feature.category() == AsdCategory.STEREOTYPY) {
                    stereos.add(feature);
                }
            }
            if (!stereos.isEmpty()) {
                AsdSubfeature chosen = stereos.get(player.getRandom().nextInt(stereos.size()));
                switch (chosen) {
                    case MOTOR_STIMMING -> {
                        player.swing(InteractionHand.MAIN_HAND);
                        Texts.action(player, "§b你重复地摆了摆手，身体慢慢放松下来。");
                    }
                    case ARRANGING -> {
                        arrangeHotbar(player);
                        Texts.action(player, "§b你忍不住把物品按固定顺序重新排了一遍。");
                    }
                    case ECHOLALIA -> Texts.action(player, "§b你不由自主地重复了一句刚听到的话。");
                    default -> {
                    }
                }
            }
        }

        if (now >= rt.nextSocialHint) {
            rt.nextSocialHint = now + 100 + player.getRandom().nextInt(200);
            int nearbyPlayers = 0;
            for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
                if (other != player && other.distanceToSqr(player) <= 12.0D * 12.0D) {
                    nearbyPlayers++;
                }
            }
            if (nearbyPlayers > 0) {
                rt.socialLoad = Math.min(110.0D, rt.socialLoad + 0.8D * nearbyPlayers);
                if (rt.socialLoad > 100.0D) {
                    socialOverload(player, rt, "§c周围有太多社交信息了，你的大脑处理不过来。");
                } else if (rt.socialLoad > 65.0D && player.tickCount % 200 == 0) {
                    Texts.action(player, "§7社交负荷偏高：你很难同时处理目光、语气和话语内容。");
                }
            } else {
                rt.socialLoad = Math.max(0.0D, rt.socialLoad - 0.35D);
            }
        }

        if (now >= rt.nextThunderCheck) {
            rt.nextThunderCheck = now + 200;
            if (asd.has(AsdSubfeature.SOUND_SENSITIVITY)
                    && player.serverLevel().isThundering()
                    && player.serverLevel().canSeeSky(player.blockPosition())
                    && player.getRandom().nextFloat() < 0.02F) {
                sensoryOverload(player, rt, "§c雷声太响了，你被感官过载淹没。");
            }
        }

        if (asd.has(AsdSubfeature.SPECIAL_INTEREST) && asd.interest() != null
                && player.tickCount % 4000 == 0) {
            Texts.action(player, "§d你的思绪又飘向了自己真正着迷的东西：§f" + asd.interest().label());
        }
    }

    private static void arrangeHotbar(ServerPlayer player) {
        List<Integer> filled = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            if (!player.getInventory().getItem(i).isEmpty()) {
                filled.add(i);
            }
        }
        if (filled.size() < 2) {
            return;
        }
        int first = filled.get(0);
        int last = filled.get(filled.size() - 1);
        ItemStack a = player.getInventory().getItem(first);
        ItemStack b = player.getInventory().getItem(last);
        player.getInventory().setItem(first, b);
        player.getInventory().setItem(last, a);
        player.inventoryMenu.broadcastChanges();
    }

    public static boolean onEntityInteract(ServerPlayer player, Entity target) {
        PlayerProfile profile = NeuroSavedData.get(player.server).profile(player);
        RuntimeState rt = state(player);
        long now = player.serverLevel().getGameTime();
        if (target instanceof Villager villager) {
            if (ClinicBuilder.isStaff(villager)) {
                if (!profile.isDiagnosed()) {
                    Texts.chat(player, "§e医师：你还没有完成诊断选择。先决定自己的神经类型吧。");
                    ClinicalService.openSelection(player);
                    return true;
                }
                if (ClinicBuilder.isPsychiatrist(villager)) {
                    ClinicalService.openMenu(player, NeuroMenu.Mode.PSYCHIATRIST);
                } else {
                    ClinicalService.openMenu(player, NeuroMenu.Mode.PHARMACIST);
                }
                return true;
            }
            if (!profile.isDiagnosed()) {
                return false;
            }
            if (profile.hasAsd()) {
                if (now < rt.socialLockoutUntil) {
                    Texts.chat(player, "§c你还没从刚才的社交过载里缓过来，暂时不想和任何人说话。");
                    return true;
                }
                rt.socialLoad = Math.min(115.0D, rt.socialLoad + 13.0D);
                if (rt.socialLoad >= 100.0D) {
                    socialOverload(player, rt, "§c你刚想开口，社交与感官信息就一起过载了。");
                    return true;
                }
                if (player.getRandom().nextFloat() < 0.30F) {
                    rt.villagerFailures++;
                    rt.socialLoad = Math.min(115.0D, rt.socialLoad + 5.0D);
                    failVillager(player, rt, now);
                    return true;
                }
                rt.villagerFailures = Math.max(0, rt.villagerFailures - 1);
                if (profile.asdProfile() != null && profile.asdProfile().has(AsdSubfeature.ECHOLALIA)
                        && player.getRandom().nextFloat() < 0.35F) {
                    Texts.action(player, "§b你不由自主地模仿了村民的语调：『嗯……嗯。』");
                } else if (player.getRandom().nextFloat() < 0.35F) {
                    Texts.action(player, "§7你努力维持对话，但目光很快移开了。");
                }
            }
            if (profile.hasAdhd() && profile.adhdType() != null
                    && profile.adhdType().hasInattention()) {
                if (player.getRandom().nextFloat() < 0.16F) {
                    Texts.chat(player, "§e你听着听着就走神了，没听清村民在说什么。");
                    player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 0.6F, 1.0F);
                    return true;
                }
                if (player.getRandom().nextFloat() < 0.14F) {
                    rt.pendingTradeClose = now + 100;
                }
            }
            return false;
        }
        if (target instanceof ServerPlayer other && !other.equals(player) && profile.hasAsd()) {
            if (now < rt.socialLockoutUntil) {
                Texts.chat(player, "§c你还没有准备好再进行一次社交接触。");
                return true;
            }
            if (now - rt.lastGreeting < 100) {
                return true;
            }
            rt.lastGreeting = now;
            rt.socialLoad = Math.min(115.0D, rt.socialLoad + 8.0D);
            if (player.getRandom().nextFloat() < 0.40F) {
                TextPair.of(player, "你试着向 " + other.getGameProfile().getName() + " 打招呼，但话到嘴边又吞了回去。",
                        other, player.getGameProfile().getName() + " 似乎想说什么，最后什么也没说。");
                rt.villagerFailures++;
                if (rt.villagerFailures >= 3) {
                    rt.villagerFailures = 0;
                    rt.socialLockoutUntil = now + 2400;
                    Texts.chat(player, "§c连续几次尴尬的互动让你筋疲力尽。你需要独处一会儿。");
                }
            } else {
                TextPair.of(player, "你笨拙地朝 " + other.getGameProfile().getName() + " 挥了挥手，眼神只接触了一瞬。",
                        other, player.getGameProfile().getName() + " 朝你挥了挥手，很快移开了目光。");
            }
            return true;
        }
        if (target instanceof Animal && profile.hasAsd() && profile.asdProfile() != null
                && profile.asdProfile().has(AsdSubfeature.SPECIAL_INTEREST)
                && profile.asdProfile().interest() == SpecialInterest.ANIMALS) {
            rewardInterest(player, rt, "你蹲下来观察动物，进入了自己的节奏。");
        }
        return false;
    }

    private static void failVillager(ServerPlayer player, RuntimeState rt, long now) {
        String[] lines = new String[]{
                "§c你张开嘴，却没能组织出一句合适的开场白。村民困惑地看着你。",
                "§c你没能理解村民语气里的暗示，对话很快冷了下来。",
                "§c你避开了村民的目光，错过了开始交谈的时机。",
                "§c你不知道该如何让对话自然地来来回回，只能沉默。"
        };
        Texts.chat(player, lines[player.getRandom().nextInt(lines.length)]);
        player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 0.6F, 1.0F);
        if (rt.villagerFailures >= 3) {
            rt.villagerFailures = 0;
            rt.socialLockoutUntil = now + 2400;
            Texts.chat(player, "§c连续几次社交失败让你耗尽了力气。接下来一段时间，你无法再和村民交易。");
        }
    }

    public static boolean onRightClickBlock(ServerPlayer player, BlockPos pos, ItemStack held) {
        PlayerProfile profile = NeuroSavedData.get(player.server).profile(player);
        RuntimeState rt = state(player);
        long now = player.serverLevel().getGameTime();
        if (!profile.isDiagnosed()) {
            return false;
        }
        BlockState state = player.serverLevel().getBlockState(pos);
        ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        String blockPath = blockId.getPath();
        if (profile.hasAsd() && profile.asdProfile() != null
                && profile.asdProfile().has(AsdSubfeature.TEXTURE_SENSITIVITY)
                && now >= rt.lastTextureRecoil
                && isTextureTrigger(blockPath)
                && player.getRandom().nextFloat() < 0.45F) {
            rt.lastTextureRecoil = now + 1600;
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0, false, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 0, false, false, true));
            Texts.action(player, "§c这个质地让你浑身不舒服，你立刻缩回了手。");
            player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.5F, 1.4F);
            return true;
        }
        if (profile.hasAdhd() && profile.adhdType() != null && profile.adhdType().hasInattention()
                && now >= rt.lastAvoidance && isEffortfulBlock(blockPath)
                && player.getRandom().nextFloat() < 0.28F) {
            rt.lastAvoidance = now + 1200;
            Texts.chat(player, "§e面对需要持续投入的任务，你突然提不起劲，转身走开了。");
            return true;
        }
        if (profile.hasAsd() && profile.asdProfile() != null
                && profile.asdProfile().has(AsdSubfeature.SPECIAL_INTEREST)
                && profile.asdProfile().interest() != null && held.getItem() instanceof BlockItem) {
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(held.getItem());
            if (profile.asdProfile().interest().matchesItem(itemId.getPath())) {
                rewardInterest(player, rt, "你在自己的特殊兴趣里越做越投入。");
            }
        }
        return false;
    }

    private static boolean isTextureTrigger(String path) {
        return path.contains("wool") || path.contains("slime_block") || path.contains("honey_block")
                || path.contains("soul_sand") || path.contains("magma_block") || path.contains("sculk");
    }

    private static boolean isEffortfulBlock(String path) {
        return path.equals("enchanting_table") || path.contains("anvil") || path.equals("lectern")
                || path.equals("beacon") || path.equals("cartography_table") || path.equals("smithing_table");
    }

    public static boolean onAttack(ServerPlayer player, Entity target) {
        PlayerProfile profile = NeuroSavedData.get(player.server).profile(player);
        RuntimeState rt = state(player);
        long now = player.serverLevel().getGameTime();
        if (profile.hasAsd() && profile.asdProfile() != null
                && profile.asdProfile().has(AsdSubfeature.SPECIAL_INTEREST)
                && profile.asdProfile().interest() == SpecialInterest.ANIMALS && target instanceof Animal) {
            rewardInterest(player, rt, "你靠近动物，感到一种专注和平静。");
        }
        if (profile.hasAdhd() && profile.adhdType() != null && profile.adhdType().hasInattention()
                && player.getRandom().nextFloat() < 0.10F) {
            player.playNotifySound(SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.4F, 0.8F);
            Texts.action(player, "§e你手一滑，攻击落空了。");
            return true;
        }
        return false;
    }

    public static void onBlockBroken(ServerPlayer player, BlockState state) {
        PlayerProfile profile = NeuroSavedData.get(player.server).profile(player);
        RuntimeState rt = state(player);
        long now = player.serverLevel().getGameTime();
        if (!profile.isDiagnosed() || !profile.symptomsEnabled()) {
            return;
        }
        if (profile.hasAsd() && profile.asdProfile() != null
                && profile.asdProfile().has(AsdSubfeature.SPECIAL_INTEREST)
                && profile.asdProfile().interest() != null) {
            ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            if (profile.asdProfile().interest().matchesBlock(blockId.getPath())) {
                rewardInterest(player, rt, "你沉浸在自己的特殊兴趣里，周围的声音都退远了。");
            }
        }
        if (profile.hasAdhd() && profile.adhdType() != null && profile.adhdType().hasInattention()
                && now >= rt.lastCarelessWear && !player.isCreative()) {
            ItemStack tool = player.getMainHandItem();
            if (tool.isDamageableItem() && player.getRandom().nextFloat() < 0.07F) {
                rt.lastCarelessWear = now + 600;
                tool.hurtAndBreak(1, player, ignored -> {
                });
                Texts.action(player, "§e你漫不经心地挥动工具，耐久多掉了一点。");
            }
        }
    }

    public static void onDamaged(ServerPlayer player, net.minecraft.world.damagesource.DamageSource source, float amount) {
        PlayerProfile profile = NeuroSavedData.get(player.server).profile(player);
        RuntimeState rt = state(player);
        if (!profile.isDiagnosed() || !profile.symptomsEnabled()) {
            return;
        }
        if (profile.hasAsd() && profile.asdProfile() != null
                && profile.asdProfile().has(AsdSubfeature.SOUND_SENSITIVITY)
                && (source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_LIGHTNING))) {
            sensoryOverload(player, rt, "§c巨大的声响击穿了你的感官边界。");
        }
        if (profile.hasAsd() && profile.asdProfile() != null
                && profile.asdProfile().has(AsdSubfeature.PAIN_INSENSITIVITY)
                && amount > 0.0F && player.getRandom().nextFloat() < 0.30F) {
            Texts.action(player, "§7疼痛过了一拍才传来，你总是后知后觉地发现伤口。");
        }
    }

    public static void onChat(ServerPlayer player, String message) {
        PlayerProfile profile = NeuroSavedData.get(player.server).profile(player);
        RuntimeState rt = state(player);
        if (!profile.isDiagnosed() || !profile.symptomsEnabled() || !profile.hasAsd()) {
            return;
        }
        int nearby = 0;
        for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
            if (other != player && other.distanceToSqr(player) <= 16.0D * 16.0D) {
                nearby++;
            }
        }
        if (nearby > 0) {
            rt.socialLoad = Math.min(110.0D, rt.socialLoad + 2.5D * nearby);
            if (player.getRandom().nextFloat() < 0.20F) {
                Texts.action(player, "§7你反复删改想说的话，最后只发出了短短一句。");
            }
            if (rt.socialLoad >= 100.0D) {
                socialOverload(player, rt, "§c聊天信息的节奏让你难以跟上，感官开始过载。");
            }
        }
    }

    private static void socialOverload(ServerPlayer player, RuntimeState rt, String message) {
        long now = player.serverLevel().getGameTime();
        if (now < rt.lastOverload + 1200) {
            return;
        }
        rt.lastOverload = now;
        rt.socialLoad = 45.0D;
        rt.socialLockoutUntil = now + 2400;
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 160, 1, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0, false, false, true));
        Texts.title(player, "§c社交/感官过载", "§7你需要离开人群，安静一会儿");
        Texts.chat(player, message);
        player.playNotifySound(SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 0.5F, 0.6F);
    }

    private static void sensoryOverload(ServerPlayer player, RuntimeState rt, String message) {
        long now = player.serverLevel().getGameTime();
        if (now < rt.lastOverload + 1200) {
            return;
        }
        rt.lastOverload = now;
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 180, 0, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 0, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, false, false, true));
        Texts.title(player, "§c感官过载", "§7声音/触感太强烈了");
        Texts.chat(player, message);
    }

    private static void routineStress(ServerPlayer player, PlayerProfile profile, RuntimeState rt, String reason) {
        if (!profile.hasAsd() || profile.asdProfile() == null) {
            return;
        }
        AsdProfile asd = profile.asdProfile();
        boolean relevant = asd.has(AsdSubfeature.ROUTINE_RIGIDITY) || asd.has(AsdSubfeature.PLAN_CHANGE)
                || asd.has(AsdSubfeature.OBJECT_PLACEMENT);
        if (!relevant) {
            return;
        }
        long now = player.serverLevel().getGameTime();
        if (now < rt.lastRoutineStress + 1800) {
            return;
        }
        rt.lastRoutineStress = now;
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 0, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0, false, false, true));
        Texts.title(player, "§6一切都不对劲", "§7" + reason);
        Texts.chat(player, "§6" + reason + "。你感到强烈的不安，需要一点时间恢复。");
    }

    private static void rewardInterest(ServerPlayer player, RuntimeState rt, String message) {
        long now = player.serverLevel().getGameTime();
        if (now < rt.lastInterestReward + 600) {
            return;
        }
        rt.lastInterestReward = now;
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 300, 0, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 0, false, false, true));
        Texts.action(player, "§d" + message + "（心流）");
        Texts.softChime(player, 1.8F);
    }

    public static void openProfile(ServerPlayer player) {
        PlayerProfile profile = NeuroSavedData.get(player.server).profile(player);
        if (!profile.isDiagnosed()) {
            ClinicalService.openSelection(player);
        } else {
            ClinicalService.openMenu(player, NeuroMenu.Mode.PROFILE);
        }
    }

    private static final class TextPair {
        static void of(ServerPlayer player, String playerMessage, ServerPlayer other, String otherMessage) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(playerMessage));
            other.sendSystemMessage(net.minecraft.network.chat.Component.literal(otherMessage));
        }
    }
}
