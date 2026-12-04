package com.neurodiversity.menu;

import com.neurodiversity.core.ClinicalService;
import com.neurodiversity.core.Diagnosis;
import com.neurodiversity.data.NeuroSavedData;
import com.neurodiversity.data.PlayerProfile;
import com.neurodiversity.registry.ModItems;
import com.neurodiversity.registry.ModMenus;
import com.neurodiversity.util.Stacks;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class NeuroMenu extends AbstractContainerMenu {
    public enum Mode {
        SELECT, PROFILE, PSYCHIATRIST, PHARMACIST
    }

    private static final int ROWS = 3;
    private static final int COLS = 9;

    private final SimpleContainer display = new SimpleContainer(ROWS * COLS);
    private final Mode mode;
    private final Inventory playerInventory;
    private final Player owner;

    public NeuroMenu(int id, Inventory inventory) {
        this(id, inventory, Mode.PROFILE);
    }

    public NeuroMenu(int id, Inventory inventory, Mode mode) {
        super(ModMenus.NEURO_MENU, id);
        this.mode = mode;
        this.playerInventory = inventory;
        this.owner = inventory.player;
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                int index = col + row * COLS;
                this.addSlot(new Slot(display, index, 8 + col * 18, 18 + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return false;
                    }

                    @Override
                    public boolean mayPickup(Player player) {
                        return true;
                    }
                });
            }
        }
        if (!owner.level().isClientSide && owner instanceof ServerPlayer serverPlayer) {
            refresh(serverPlayer);
        }
    }

    public Mode mode() {
        return mode;
    }

    private void set(int index, ItemStack stack) {
        if (index >= 0 && index < display.getContainerSize()) {
            display.setItem(index, stack);
        }
    }

    public void refresh(ServerPlayer player) {
        for (int i = 0; i < display.getContainerSize(); i++) {
            set(i, ItemStack.EMPTY);
        }
        PlayerProfile profile = NeuroSavedData.get(player.server).profile(player);
        switch (mode) {
            case SELECT -> populateSelect(profile);
            case PROFILE -> populateProfile(profile);
            case PSYCHIATRIST -> populatePsychiatrist(player, profile);
            case PHARMACIST -> populatePharmacist(player, profile);
        }
        broadcastChanges();
    }

    private void populateSelect(PlayerProfile profile) {
        set(4, Stacks.named(Items.BOOK, "§6神经多样性诊断选择",
                "§7第一次进入世界时，你可以自由选择。",
                "§8将鼠标悬停在下方图标上查看对应病症。",
                "§7· ADHD（随机分配三种表现型之一）",
                "§7· ASD（随机抽取两类重复/受限模式）",
                "§7· 两者共病",
                "§8选择后不可自行更改。"));
        if (profile.isDiagnosed()) {
            set(10, Stacks.named(Items.BARRIER, "§c已经完成诊断"));
            return;
        }
        set(10, Stacks.named(Items.BOOK, "§6ADHD · 注意缺陷多动障碍",
                "§7核心表现：注意力维持困难、组织条理差、",
                "§7多动与冲动控制困难。",
                "§8系统随机分配表现型（各 1/3）：",
                "§e· 注意力缺陷型",
                "§e· 多动/冲动型",
                "§e· 混合型",
                "§7游戏中可能出现走神、粗心、丢东西、",
                "§7坐立不安、冲动和等待困难。",
                "§6点击选择 ADHD"));
        set(13, Stacks.named(Items.SPYGLASS, "§bASD · 孤独症谱系障碍",
                "§7A. 以下三方面社交沟通缺陷均存在：",
                "§8· 社会情感互动",
                "§8· 非语言交流",
                "§8· 人际关系",
                "§7B. 从四类中随机两类（每类 1+ 小项）：",
                "§8· 刻板动作/言语 · 坚持同一性",
                "§8· 高度受限兴趣 · 感觉异常",
                "§7会影响村民交易、同伴互动和感官体验。",
                "§b点击选择 ASD"));
        set(16, Stacks.named(Items.NETHER_STAR, "§dADHD + ASD · 共病",
                "§7同时具有 ADHD 与 ASD 的核心特征。",
                "§6ADHD 部分：随机 1/3 表现型",
                "§bASD 部分：三项社交缺陷 + 随机两类 B 组特质",
                "§7社交、感官与执行功能挑战会叠加；",
                "§7药物只能针对 ADHD 部分。",
                "§d点击选择共病"));
        set(22, Stacks.named(Items.PAPER, "§7说明",
                "§7把鼠标移到图标上可以查看病症说明。",
                "§7本模组用于体验神经多样性，",
                "§7不构成医疗建议，也不替代真实诊断。"));
    }

    private void populateProfile(PlayerProfile profile) {
        if (!profile.isDiagnosed()) {
            populateSelect(profile);
            return;
        }
        set(4, Stacks.named(Items.WRITTEN_BOOK, "§f诊断档案",
                "§7持有者：§f" + owner.getGameProfile().getName(),
                "§7诊断：§l" + profile.diagnosis().color() + profile.diagnosis().label()));
        set(10, Stacks.named(Items.PAPER, "§e查看完整诊断",
                "§7在聊天栏显示所有核心症状与随机特质。"));
        set(12, Stacks.named(Items.BREWING_STAND, "§d查看用药记录",
                "§7查看处方、疗程、副作用与复诊时间。"));
        set(14, Stacks.named(Items.CLOCK, "§e症状模拟节奏：" + profile.symptomPace().label(),
                "§7" + profile.symptomPace().description(),
                "§7点击切换：慢节奏 → 标准 → 快节奏",
                "§8只影响被动症状事件；药物副作用与疗程不受影响。"));
        set(18, Stacks.named(Items.EMERALD, "§a医疗补助说明",
                "§7首次诊断会获得 3 个绿宝石。",
                "§71 个绿宝石可在精神科医师处购买量表。"));
        set(16, Stacks.named(Items.WRITTEN_BOOK, "§f领取生活指南",
                "§7再次领取《神经多样性生活指南》。"));
        set(22, Stacks.named(Items.BARRIER, "§7关闭"));
    }

    private void populatePsychiatrist(ServerPlayer player, PlayerProfile profile) {
        long day = player.serverLevel().getDayTime() / 24000L;
        set(4, Stacks.named(Items.WRITTEN_BOOK, "§6精神科诊室",
                "§7医师：林医生",
                "§7请先购买并填写量表，再讨论用药。"));
        set(10, Stacks.named(ModItems.ADHD_SCALE, "§a购买 ADHD 量表",
                "§7价格：§e1 个绿宝石",
                "§7持在手中右键查看诊断。"));
        boolean canBook = profile.hasAdhd() && profile.scaleUsed() && profile.canBookAppointment(day);
        String blocked = "";
        if (!profile.hasAdhd()) {
            blocked = "§c你没有被诊断为 ADHD，无法开具此类药物。";
        } else if (!profile.scaleUsed()) {
            blocked = "§c请先使用 ADHD 量表完成评估。";
        } else if (profile.hasPendingPrescription()) {
            blocked = ClinicalService.findPrescription(player, profile) != null
                    ? "§c请先到药师处取走上一张处方。"
                    : "§7处方丢失？点击对应处方卡片可以补发。";
        } else if (!profile.canBookAppointment(day)) {
            blocked = "§7下一次复诊：§e第 " + profile.nextAppointmentDay() + " 天";
        }
        set(12, Stacks.named(ModItems.WHITE_PRESCRIPTION, "§f开具白色处方：托莫西汀",
                "§7适合长期使用；前 3 天副作用明显。",
                canBook ? "§a点击开方" : blocked));
        boolean red = canBook && profile.redUnlocked(day);
        set(14, Stacks.named(profile.redUnlocked(day) ? ModItems.RED_PRESCRIPTION : Items.GRAY_DYE,
                red ? "§c开具红色处方：专注达" : "§7红色处方：尚未开放",
                red ? "§7起效快，但傍晚会明显困倦。" : "§8首次开方满 7 天后开放。",
                canBook ? (red ? "§a点击开方" : "§8需要完成第一个 7 天周期") : blocked));
        set(16, Stacks.named(Items.WRITTEN_BOOK, "§f复诊档案",
                "§7查看当前诊断与用药状态。"));
        set(22, Stacks.named(Items.BARRIER, "§7结束问诊"));
    }

    private void populatePharmacist(ServerPlayer player, PlayerProfile profile) {
        set(4, Stacks.named(Items.BREWING_STAND, "§a社区卫生中心 · 药房",
                "§7药师：陈药师",
                "§7凭医师处方取药。"));
        if (profile.hasPendingPrescription()) {
            boolean red = PlayerProfile.RX_RED.equals(profile.pendingColor());
            ItemStack icon = new ItemStack(red ? ModItems.CONCERTA : ModItems.ATOMOXETINE, 7);
            set(13, Stacks.named(icon, "§a取药：7 天用量",
                    "§7处方：§l" + (red ? "§c红色（专注达）" : "§f白色（托莫西汀）"),
                    "§7请将处方带在身上。",
                    "§e点击取药"));
        } else {
            set(13, Stacks.named(Items.GRAY_DYE, "§7没有待取药处方",
                    "§7请先到精神科医师处开方。"));
        }
        set(15, Stacks.named(Items.WRITTEN_BOOK, "§f诊断档案"));
        set(22, Stacks.named(Items.BARRIER, "§7离开药房"));
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (!(player instanceof ServerPlayer serverPlayer) || player.level().isClientSide) {
            return;
        }
        if (slotId < 0 || slotId >= display.getContainerSize()) {
            if (slotId == -999) {
                serverPlayer.closeContainer();
            }
            return;
        }
        PlayerProfile profile = NeuroSavedData.get(serverPlayer.server).profile(serverPlayer);
        boolean changed = false;
        switch (mode) {
            case SELECT -> {
                Diagnosis choice = switch (slotId) {
                    case 10 -> Diagnosis.ADHD;
                    case 13 -> Diagnosis.ASD;
                    case 16 -> Diagnosis.BOTH;
                    default -> null;
                };
                if (choice != null && !profile.isDiagnosed()) {
                    ClinicalService.completeDiagnosis(serverPlayer, profile, choice);
                    serverPlayer.closeContainer();
                    return;
                }
            }
            case PROFILE -> {
                switch (slotId) {
                    case 10 -> {
                        ClinicalService.sendFullDiagnosis(serverPlayer, profile);
                        serverPlayer.closeContainer();
                    }
                    case 12 -> {
                        ClinicalService.sendMedicationRecord(serverPlayer, profile);
                        serverPlayer.closeContainer();
                    }
                    case 14 -> {
                        ClinicalService.setPace(serverPlayer, profile, profile.symptomPace().next());
                        changed = true;
                    }
                    case 16 -> {
                        ClinicalService.giveGuide(serverPlayer);
                        serverPlayer.closeContainer();
                    }
                    case 22 -> serverPlayer.closeContainer();
                    default -> {
                    }
                }
            }
            case PSYCHIATRIST -> {
                switch (slotId) {
                    case 10 -> {
                        ClinicalService.purchaseScale(serverPlayer, profile);
                        changed = true;
                    }
                    case 12 -> {
                        ClinicalService.prescribe(serverPlayer, profile, false);
                        changed = true;
                    }
                    case 14 -> {
                        ClinicalService.prescribe(serverPlayer, profile, true);
                        changed = true;
                    }
                    case 16 -> {
                        ClinicalService.sendFullDiagnosis(serverPlayer, profile);
                        changed = true;
                    }
                    case 22 -> serverPlayer.closeContainer();
                    default -> {
                    }
                }
            }
            case PHARMACIST -> {
                switch (slotId) {
                    case 13 -> {
                        ClinicalService.dispense(serverPlayer, profile);
                        changed = true;
                    }
                    case 15 -> {
                        ClinicalService.sendFullDiagnosis(serverPlayer, profile);
                        changed = true;
                    }
                    case 22 -> serverPlayer.closeContainer();
                    default -> {
                    }
                }
            }
        }
        if (changed && serverPlayer.containerMenu == this) {
            refresh(serverPlayer);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
