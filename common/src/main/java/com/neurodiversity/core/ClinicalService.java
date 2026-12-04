package com.neurodiversity.core;

import com.neurodiversity.data.NeuroSavedData;
import com.neurodiversity.data.PlayerProfile;
import com.neurodiversity.item.PrescriptionItem;
import com.neurodiversity.menu.NeuroMenu;
import com.neurodiversity.registry.ModItems;
import com.neurodiversity.util.Stacks;
import com.neurodiversity.util.Texts;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ClinicalService {
    private ClinicalService() {
    }

    public static long day(ServerPlayer player) {
        return Math.max(0L, player.serverLevel().getDayTime() / 24000L);
    }

    public static long timeOfDay(ServerPlayer player) {
        long time = player.serverLevel().getDayTime() % 24000L;
        return time < 0 ? time + 24000L : time;
    }

    public static void openSelection(ServerPlayer player) {
        PlayerProfile profile = NeuroSavedData.get(player.server).profile(player);
        if (profile.isDiagnosed()) {
            openMenu(player, NeuroMenu.Mode.PROFILE);
            return;
        }
        openMenu(player, NeuroMenu.Mode.SELECT);
    }

    public static void openMenu(ServerPlayer player, NeuroMenu.Mode mode) {
        Component title = switch (mode) {
            case SELECT -> Component.literal("神经多样性 · 初始诊断");
            case PROFILE -> Component.literal("我的神经多样性档案");
            case PSYCHIATRIST -> Component.literal("社区卫生中心 · 精神科诊室");
            case PHARMACIST -> Component.literal("社区卫生中心 · 药房");
        };
        player.openMenu(new SimpleMenuProvider(
                (id, inventory, p) -> new NeuroMenu(id, inventory, mode), title));
    }

    public static void completeDiagnosis(ServerPlayer player, PlayerProfile profile, Diagnosis choice) {
        if (profile.isDiagnosed()) {
            Texts.chat(player, "§e你已经完成诊断。若需重新评估，请联系管理员使用 /neuro reset。");
            return;
        }
        NeuroSavedData data = NeuroSavedData.get(player.server);
        profile.assign(choice, player.getRandom());
        profile.setFirstJoinDay(day(player));
        data.mark();
        NeuroEngine.onDiagnosisAssigned(player);
        Texts.title(player, "§f诊断完成", "§7" + choice.label());
        Texts.chat(player, "");
        Texts.chat(player, "§8§m                                                  ");
        Texts.chat(player, "§b          社区卫生中心 · 诊断结果");
        Texts.chat(player, "§f你的选择：§l" + choice.color() + choice.label());
        if (profile.hasAdhd()) {
            Texts.chat(player, "§6ADHD 表现型（系统随机，三种各 1/3）：§l"
                    + profile.adhdType().label());
        }
        if (profile.hasAsd() && profile.asdProfile() != null) {
            for (String line : profile.asdProfile().describe()) {
                Texts.chat(player, line);
            }
        }
        Texts.chat(player, "§8§m                                                  ");
        Texts.chat(player, "§a社区卫生中心已经在出生点附近生成。");
        Texts.chat(player, "§7医师与药师会一直留在诊所里；使用 §e/neuro clinic§7 查看坐标。");
        if (!profile.starterGiven()) {
            profile.setStarterGiven(true);
            profile.setGuideGiven(true);
            Texts.give(player, guideBook());
            Texts.give(player, new ItemStack(Items.EMERALD, 3));
            data.mark();
            Texts.chat(player, "§a你获得了《神经多样性生活指南》和 3 个绿宝石（医疗补助）。");
            Texts.chat(player, "§7先找医师购买 ADHD 量表，再决定下一步。");
        }
        Texts.chat(player, "§7随时输入 §e/neuro§7 打开档案，或 §e/neuro guide§7 重新领取指南。");
    }

    public static void sendFullDiagnosis(ServerPlayer player, PlayerProfile profile) {
        if (!profile.isDiagnosed()) {
            Texts.chat(player, "§e你还没有完成诊断。使用 /neuro 打开选择界面。");
            return;
        }
        Texts.chat(player, "");
        Texts.chat(player, "§8§m                                                  ");
        Texts.chat(player, "§b          神经多样性档案");
        for (String line : profile.displayLines()) {
            Texts.chat(player, line);
        }
        if (profile.hasAdhd()) {
            Texts.chat(player, "§6【ADHD 核心症状："
                    + (profile.adhdType() == null ? "未记录" : profile.adhdType().label()) + "】");
            for (String line : adhdSymptoms(profile.adhdType())) {
                Texts.chat(player, line);
            }
        }
        if (profile.hasAsd() && profile.asdProfile() != null) {
            for (String line : profile.asdProfile().describe()) {
                Texts.chat(player, line);
            }
        }
        Texts.chat(player, "§8§m                                                  ");
        Texts.chat(player, "§8说明：本模组是体验性模拟，不是真实医疗诊断，也不能替代专业帮助。");
    }

    public static List<String> adhdSymptoms(AdhdType type) {
        List<String> lines = new ArrayList<>();
        if (type == null) {
            return lines;
        }
        if (type.hasInattention()) {
            lines.add("§e【注意力缺陷】");
            lines.add("§7· 专注与细节：难以持续注意细节，常犯粗心错误；对话或阅读时容易走神。");
            lines.add("§7· 执行与条理：难以遵循指令完成任务，缺乏规划，时间管理差，经常丢失必需品。");
            lines.add("§7· 回避与拖延：逃避需要持续脑力投入的任务，日常活动健忘。");
        }
        if (type.hasHyperactivity()) {
            lines.add("§c【多动/冲动】");
            lines.add("§7· 活动过度：坐立不安、扭动或离座；在不合适场合跑动攀爬；难以安静参与活动。");
            lines.add("§7· 冲动控制差：抢答、插话、难以排队等待；行动前欠考虑，可能忽略安全规则。");
            lines.add("§7· 话多与喧闹：言语过多，常像“被马达驱动”般停不下来。");
        }
        if (type == AdhdType.COMBINED) {
            lines.add("§6混合型同时满足以上两组诊断阈值，是临床中最常见的表现。");
        }
        return lines;
    }

    public static void sendMedicationRecord(ServerPlayer player, PlayerProfile profile) {
        Texts.chat(player, "");
        Texts.chat(player, "§8§m                                                  ");
        Texts.chat(player, "§d          用药与复诊记录");
        for (String line : profile.displayLines()) {
            Texts.chat(player, line);
        }
        List<String> effects = profile.allSideEffects();
        if (!effects.isEmpty()) {
            List<String> labels = new ArrayList<>();
            for (String effect : effects) {
                labels.add(MedicationManager.effectLabel(effect));
            }
            Texts.chat(player, "§7最近一次记录的副作用：§c" + String.join("、", labels));
        }
        long day = day(player);
        if (profile.courseActive(day)) {
            Texts.chat(player, "§7本疗程已进行到第 §e" + (profile.courseDay(day) + 1) + "§7/7 天。");
        }
        if (profile.concertaDrowsy()) {
            Texts.chat(player, "§c你现在仍被专注达的傍晚困倦影响；睡觉是唯一可靠的缓解方式。");
        }
        Texts.chat(player, "§7每天最多服药一次；第 7 天后需重新复诊。");
        Texts.chat(player, "§8§m                                                  ");
    }

    public static void purchaseScale(ServerPlayer player, PlayerProfile profile) {
        if (!profile.isDiagnosed()) {
            Texts.chat(player, "§e请先完成诊断选择。");
            return;
        }
        if (!consumeEmerald(player)) {
            Texts.chat(player, "§c你至少需要 1 个绿宝石才能购买量表。");
            return;
        }
        Texts.give(player, new ItemStack(ModItems.ADHD_SCALE));
        Texts.chat(player, "§a医师递给你一张 ADHD 量表。");
        Texts.chat(player, "§7把它拿在手中右键，仔细阅读自己的诊断。");
        player.playNotifySound(net.minecraft.sounds.SoundEvents.VILLAGER_YES,
                net.minecraft.sounds.SoundSource.NEUTRAL, 0.7F, 1.1F);
    }

    public static void prescribe(ServerPlayer player, PlayerProfile profile, boolean wantRed) {
        long day = day(player);
        if (!profile.hasAdhd()) {
            Texts.chat(player, "§c医师：你目前没有 ADHD 诊断，这类药物不适用于你。");
            return;
        }
        if (!profile.scaleUsed()) {
            Texts.chat(player, "§c医师：请先购买并使用 ADHD 量表，我们才能讨论处方。");
            return;
        }
        if (profile.hasPendingPrescription()) {
            if (findPrescription(player, profile) != null) {
                Texts.chat(player, "§e医师：你手上还有一张未取的处方，先去药师那里取药。");
                return;
            }
            ItemStack reissued = PrescriptionItem.create(profile.pendingColor(), profile.pendingMed(),
                    profile.pendingDay(), player.getUUID());
            Texts.give(player, reissued);
            Texts.chat(player, "§a医师看了档案，为你补发了一张同样的处方。");
            Texts.chat(player, "§7请尽快去药师处取药。");
            return;
        }
        if (!profile.canBookAppointment(day)) {
            long wait = profile.nextAppointmentDay() - day;
            Texts.chat(player, "§e医师：根据疗程安排，你还需要等待 §6" + Math.max(1, wait)
                    + " §e个游戏日才能再次开方。");
            Texts.chat(player, "§7下次可复诊：第 " + profile.nextAppointmentDay() + " 天（今天是第 " + day + " 天）。");
            return;
        }
        if (wantRed && !profile.redUnlocked(day)) {
            Texts.chat(player, "§c医师：红色处方（专注达）需要完成第一个 7 天治疗周期后才能评估。");
            if (profile.firstPrescriptionDay() >= 0) {
                Texts.chat(player, "§7首次开方：第 " + profile.firstPrescriptionDay() + " 天；红色处方将在第 "
                        + (profile.firstPrescriptionDay() + PlayerProfile.COURSE_DAYS) + " 天后开放。");
            }
            return;
        }
        String color = wantRed ? PlayerProfile.RX_RED : PlayerProfile.RX_WHITE;
        String med = wantRed ? PlayerProfile.MED_CONCERTA : PlayerProfile.MED_ATOMOXETINE;
        profile.issuePrescription(color, med, day);
        NeuroSavedData.get(player.server).mark();
        ItemStack rx = PrescriptionItem.create(color, med, day, player.getUUID());
        Texts.give(player, rx);
        if (wantRed) {
            Texts.chat(player, "§c医师为你开具了红色处方：专注达。");
            Texts.chat(player, "§7取药后每日一次；前 3 天可能出现恶心、心悸、焦躁、食欲下降。");
            Texts.chat(player, "§7傍晚会明显困倦，只有睡觉才能缓解。");
        } else {
            Texts.chat(player, "§f医师为你开具了白色处方：托莫西汀。");
            Texts.chat(player, "§7取药后每日一次；前 3 天副作用明显，之后逐渐减轻。");
        }
        Texts.chat(player, "§7请携带处方到药房取药。下一次复诊：第 " + profile.nextAppointmentDay() + " 天。");
        player.playNotifySound(net.minecraft.sounds.SoundEvents.VILLAGER_YES,
                net.minecraft.sounds.SoundSource.NEUTRAL, 0.7F, 1.0F);
    }

    public static void dispense(ServerPlayer player, PlayerProfile profile) {
        if (!profile.hasPendingPrescription()) {
            Texts.chat(player, "§7药师：你目前没有待取药的处方。");
            return;
        }
        ItemStack rx = findPrescription(player, profile);
        if (rx == null) {
            Texts.chat(player, "§c药师：请把医师开具的处方带在身上再来。");
            return;
        }
        String med = profile.pendingMed();
        long cycle = profile.pendingDay();
        rx.shrink(1);
        profile.clearPendingPrescription();
        NeuroSavedData.get(player.server).mark();

        net.minecraft.world.item.Item pillItem = PlayerProfile.MED_CONCERTA.equals(med)
                ? ModItems.CONCERTA : ModItems.ATOMOXETINE;
        ItemStack pills = new ItemStack(pillItem, PlayerProfile.COURSE_DAYS);
        CompoundTag tag = pills.getOrCreateTag();
        tag.putLong(MedicationManager.TAG_CYCLE_DAY, cycle);
        Texts.give(player, pills);
        Texts.chat(player, "§a药师核对处方后，递给你 7 次用量。");
        Texts.chat(player, "§7服药规则：每天最多 1 次，一个疗程 7 天；处方的取药周期从开方日算起。");
        Texts.chat(player, "§7如出现明显不适，请休息或睡觉，不要连续加量。");
        player.playNotifySound(net.minecraft.sounds.SoundEvents.VILLAGER_YES,
                net.minecraft.sounds.SoundSource.NEUTRAL, 0.7F, 1.2F);
    }

    public static void giveGuide(ServerPlayer player) {
        PlayerProfile profile = NeuroSavedData.get(player.server).profile(player);
        profile.setGuideGiven(true);
        NeuroSavedData.get(player.server).mark();
        Texts.give(player, guideBook());
        Texts.chat(player, "§a你拿到了《神经多样性生活指南》。");
    }

    public static void setPace(ServerPlayer player, PlayerProfile profile, SymptomPace pace) {
        SymptomPace previous = profile.symptomPace();
        profile.setSymptomPace(pace);
        NeuroSavedData.get(player.server).mark();
        NeuroEngine.onPaceChanged(player);
        Texts.chat(player, "§b症状模拟节奏已切换：§7" + previous.label() + " §8→ §e" + pace.label());
        Texts.chat(player, "§7" + pace.description() + "；下一次被动症状事件将按新节奏安排。");
        Texts.chat(player, "§8药物副作用、疗程和复诊规则不受节奏设置影响。");
    }

    public static void sendClinicDirections(ServerPlayer player) {
        NeuroSavedData data = NeuroSavedData.get(player.server);
        if (!data.clinicBuilt()) {
            Texts.chat(player, "§e诊所还没有生成。请稍候或联系管理员。");
            return;
        }
        var center = data.clinicPos();
        var playerPos = player.blockPosition();
        String direction = "附近";
        int dx = center.getX() - playerPos.getX();
        int dz = center.getZ() - playerPos.getZ();
        if (Math.abs(dz) >= Math.abs(dx)) {
            direction = dz >= 0 ? "南边" : "北边";
        } else {
            direction = dx >= 0 ? "东边" : "西边";
        }
        Texts.chat(player, "§a社区卫生中心坐标：§f" + center.getX() + ", " + center.getY() + ", " + center.getZ());
        Texts.chat(player, "§7它在你的§e" + direction + "§7，直线距离约 §f"
                + (int) Math.sqrt(dx * dx + dz * dz) + "§7 格。");
        Texts.chat(player, "§7精神科医师与药师都在里面，蓝色名牌。");
    }

    public static ItemStack guideBook() {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        CompoundTag tag = book.getOrCreateTag();
        tag.putString("title", "神经多样性生活指南");
        tag.putString("author", "社区卫生中心");
        tag.putInt("generation", 0);
        tag.putBoolean("resolved", true);
        ListTag pages = new ListTag();
        String[] texts = new String[]{
                "神经多样性生活指南\n\n你已做出诊断选择。\n这不是简单的疾病标签，而是一种神经发展差异。\n\n本模组尝试模拟部分日常体验，不替代真实医疗。\n\n输入 /neuro 打开档案。",
                "社区卫生中心\n\n出生点附近已经生成一座小诊所。\n里面有精神科医师和药师。\n\n找不到？输入 /neuro clinic 查看坐标与方向。\n\n首次诊断会获得 3 个绿宝石作为医疗补助。",
                "第一步：量表\n\n与精神科医师互动，用 1 个绿宝石购买 ADHD 量表。\n\n将量表拿在手中右键，就能看到诊断结果和随机特质。\n\nASD 玩家的量表只显示 ASD；共病会显示两部分。",
                "第二步：处方与取药\n\n只有 ADHD 或共病玩家可以开药。先使用量表，再找医师开方。\n\n第一次只能开白色处方（托莫西汀）。带处方去药师处取 7 天药量。\n\n每 7 个游戏日可以复诊一次。",
                "用药规则\n\n每天最多服 1 次，一个疗程 7 天。\n\n托莫西汀：前 3 天 100% 出现副作用，后 4 天 20%；可能恶心、嗜睡、疲劳、心悸。\n\n专注达：第 7 天后可开红色处方；前 3 天副作用明显，傍晚必困，只有睡觉能缓解。",
                "如何应对\n\n· 副作用发作时，停下来休息或睡觉。\n· 傍晚困倦时，找一张床睡到早晨。\n· ADHD 症状会在服药后减轻；ASD 的社交与感官特质不会因 ADHD 药物消失。\n· 本模组不替代专业帮助。",
                "命令与安全\n\n/neuro 打开档案\n/neuro clinic 查看诊所坐标\n/neuro guide 领取指南\n/neuro symptoms on|off 暂停/开启症状模拟\n/neuro reset 管理员重置\n\n愿你在方块世界里被理解，也能找到自己的节奏。"
        };
        for (String page : texts) {
            String json = Component.Serializer.toJson(
                    Component.literal(page).withStyle(style -> style.withItalic(false)));
            pages.add(StringTag.valueOf(json));
        }
        tag.put("pages", pages);
        return book;
    }

    public static String medLabel(String med) {
        return PlayerProfile.MED_CONCERTA.equals(med) ? "专注达（哌甲酯缓释）" : "托莫西汀";
    }

    private static boolean consumeEmerald(ServerPlayer player) {
        var inventory = player.getInventory();
        for (int i = 0; i < 36; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(Items.EMERALD)) {
                stack.shrink(1);
                inventory.setChanged();
                return true;
            }
        }
        return false;
    }

    public static ItemStack findPrescription(ServerPlayer player, PlayerProfile profile) {
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            ItemStack stack = player.getInventory().items.get(i);
            if (stack.getItem() instanceof PrescriptionItem && PrescriptionItem.belongsTo(stack, player.getUUID())) {
                if (profile.hasPendingPrescription()) {
                    if (PrescriptionItem.colorOf(stack).equals(profile.pendingColor())
                            && PrescriptionItem.medOf(stack).equals(profile.pendingMed())
                            && PrescriptionItem.dayOf(stack) == profile.pendingDay()) {
                        return stack;
                    }
                } else {
                    return stack;
                }
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (stack.getItem() instanceof PrescriptionItem && PrescriptionItem.belongsTo(stack, player.getUUID())) {
                if (profile.hasPendingPrescription()) {
                    if (PrescriptionItem.colorOf(stack).equals(profile.pendingColor())
                            && PrescriptionItem.medOf(stack).equals(profile.pendingMed())
                            && PrescriptionItem.dayOf(stack) == profile.pendingDay()) {
                        return stack;
                    }
                } else {
                    return stack;
                }
            }
        }
        return null;
    }

    public static int countPrescriptions(ServerPlayer player) {
        int count = 0;
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            if (player.getInventory().items.get(i).getItem() instanceof PrescriptionItem) {
                count++;
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (stack.getItem() instanceof PrescriptionItem) {
                count++;
            }
        }
        return count;
    }
}
