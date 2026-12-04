package com.neurodiversity.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.neurodiversity.core.ClinicalService;
import com.neurodiversity.core.Diagnosis;
import com.neurodiversity.core.NeuroEngine;
import com.neurodiversity.core.SymptomPace;
import com.neurodiversity.data.NeuroSavedData;
import com.neurodiversity.data.PlayerProfile;
import com.neurodiversity.util.Texts;
import com.neurodiversity.world.ClinicBuilder;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.server.level.ServerPlayer;

public final class NeuroCommand {
    private NeuroCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("neuro")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    NeuroEngine.openProfile(player);
                    return 1;
                })
                .then(Commands.literal("status").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    PlayerProfile profile = NeuroSavedData.get(player.server).profile(player);
                    ClinicalService.sendFullDiagnosis(player, profile);
                    return 1;
                }))
                .then(Commands.literal("guide").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    ClinicalService.giveGuide(player);
                    return 1;
                }))
                .then(Commands.literal("clinic")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            ClinicalService.sendClinicDirections(player);
                            return 1;
                        })
                        .then(Commands.literal("rebuild")
                                .requires(source -> source.hasPermission(2))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    ClinicBuilder.rebuild(player);
                                    return 1;
                                })))
                .then(Commands.literal("symptoms")
                        .then(Commands.literal("on").executes(ctx -> setSymptoms(ctx.getSource(), true)))
                        .then(Commands.literal("off").executes(ctx -> setSymptoms(ctx.getSource(), false))))
                .then(Commands.literal("pace")
                        .executes(ctx -> showPace(ctx.getSource()))
                        .then(Commands.argument("pace", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        SymptomPace.commandNames(), builder))
                                .executes(ctx -> setPace(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "pace")))))
                .then(Commands.literal("choose")
                        .then(Commands.argument("type", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        List.of("adhd", "asd", "both"), builder))
                                .executes(ctx -> choose(ctx.getSource(), StringArgumentType.getString(ctx, "type")))))
                .then(Commands.literal("reset")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            PlayerProfile profile = NeuroSavedData.get(player.server).profile(player);
                            profile.reset();
                            NeuroSavedData.get(player.server).mark();
                            Texts.chat(player, "§e诊断与用药记录已重置。请重新选择。");
                            ClinicalService.openSelection(player);
                            return 1;
                        }))
                .then(Commands.literal("help").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    Texts.chat(player, "§b/neuro §7- 打开诊断档案");
                    Texts.chat(player, "§b/neuro status §7- 在聊天栏显示完整诊断");
                    Texts.chat(player, "§b/neuro guide §7- 领取《神经多样性生活指南》");
                    Texts.chat(player, "§b/neuro clinic §7- 查看社区卫生中心坐标");
                    Texts.chat(player, "§b/neuro symptoms on|off §7- 开启/暂停症状模拟");
                    Texts.chat(player, "§b/neuro pace <slow|normal|fast> §7- 设置症状模拟节奏");
                    Texts.chat(player, "§b/neuro choose <adhd|asd|both> §7- 完成尚未做出的选择");
                    Texts.chat(player, "§b/neuro reset §7- 管理员重置诊断");
                    return 1;
                })));
    }

    private static int setSymptoms(CommandSourceStack source, boolean enabled) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PlayerProfile profile = NeuroSavedData.get(player.server).profile(player);
        profile.setSymptomsEnabled(enabled);
        NeuroSavedData.get(player.server).mark();
        Texts.chat(player, enabled ? "§a症状模拟已开启。" : "§7症状模拟已暂停；存档仍保留你的诊断与用药。");
        return 1;
    }

    private static int showPace(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PlayerProfile profile = NeuroSavedData.get(player.server).profile(player);
        Texts.chat(player, "§b当前症状模拟节奏：§e" + profile.symptomPace().label());
        Texts.chat(player, "§7" + profile.symptomPace().description());
        Texts.chat(player, "§7可用：§eslow §7(慢) / §enormal §7(标准) / §efast §7(快)");
        return 1;
    }

    private static int setPace(CommandSourceStack source, String rawPace) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PlayerProfile profile = NeuroSavedData.get(player.server).profile(player);
        SymptomPace pace = SymptomPace.byCommandName(rawPace);
        if (pace == null) {
            Texts.chat(player, "§c未知节奏。请使用 slow、normal 或 fast。");
            return 0;
        }
        ClinicalService.setPace(player, profile, pace);
        return 1;
    }

    private static int choose(CommandSourceStack source, String type) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PlayerProfile profile = NeuroSavedData.get(player.server).profile(player);
        if (profile.isDiagnosed() && !source.hasPermission(2)) {
            Texts.chat(player, "§c你已经完成诊断。若需重新选择，请让管理员使用 /neuro reset。");
            return 0;
        }
        Diagnosis choice = switch (type.toLowerCase()) {
            case "adhd" -> Diagnosis.ADHD;
            case "asd" -> Diagnosis.ASD;
            case "both", "comorbid", "adhd_asd" -> Diagnosis.BOTH;
            default -> null;
        };
        if (choice == null) {
            Texts.chat(player, "§c未知类型。请使用 adhd、asd 或 both。");
            return 0;
        }
        if (profile.isDiagnosed()) {
            profile.reset();
        }
        ClinicalService.completeDiagnosis(player, profile, choice);
        return 1;
    }
}
