package com.neurodiversity.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;

public final class AsdProfile {
    private final Set<AsdCategory> categories = EnumSet.noneOf(AsdCategory.class);
    private final Set<AsdSubfeature> features = EnumSet.noneOf(AsdSubfeature.class);
    private SpecialInterest interest;

    public AsdProfile() {
    }

    public static AsdProfile random(RandomSource random) {
        AsdProfile profile = new AsdProfile();
        List<AsdCategory> categories = new ArrayList<>(List.of(AsdCategory.values()));
        AsdSubfeature.shuffle(categories, random);
        // Criterion B requires at least two of the four categories. The design
        // spec asks the system to randomly choose exactly two of them.
        for (int i = 0; i < 2; i++) {
            AsdCategory category = categories.get(i);
            profile.categories.add(category);
            List<AsdSubfeature> options = AsdSubfeature.of(category);
            AsdSubfeature.shuffle(options, random);
            int count = 1 + random.nextInt(options.size());
            for (int j = 0; j < count; j++) {
                profile.features.add(options.get(j));
            }
        }
        if (profile.features.contains(AsdSubfeature.SPECIAL_INTEREST)) {
            profile.interest = SpecialInterest.roll(random);
        }
        return profile;
    }

    public boolean has(AsdSubfeature feature) {
        return features.contains(feature);
    }

    public boolean hasCategory(AsdCategory category) {
        return categories.contains(category);
    }

    public Set<AsdSubfeature> features() {
        return Collections.unmodifiableSet(features);
    }

    public Set<AsdCategory> categories() {
        return Collections.unmodifiableSet(categories);
    }

    public SpecialInterest interest() {
        return interest;
    }

    public void setInterest(SpecialInterest interest) {
        this.interest = interest;
    }

    public List<String> describe() {
        List<String> lines = new ArrayList<>();
        lines.add("§b【A. 社交沟通与互动的持续缺陷】");
        lines.add("§7· 社会情感互动：难以进行自然的你来我往的对话。");
        lines.add("§7· 非语言交流：眼神、肢体语言与手势整合困难，表情较少。");
        lines.add("§7· 人际关系：难以建立、维持和理解友谊，常对同伴缺乏兴趣。");
        lines.add("§b【B. 受限、重复的行为、兴趣或活动模式】随机满足以下两类：");
        for (AsdCategory category : categories) {
            lines.add("§e" + category.label());
            for (AsdSubfeature feature : features) {
                if (feature.category() == category) {
                    String suffix = "";
                    if (feature == AsdSubfeature.SPECIAL_INTEREST && interest != null) {
                        suffix = "：§d" + interest.label() + "§7";
                    }
                    lines.add("§f  · " + feature.label() + suffix);
                    lines.add("§7    " + feature.description());
                }
            }
        }
        return lines;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag cats = new ListTag();
        for (AsdCategory category : categories) {
            cats.add(StringTag.valueOf(category.name()));
        }
        tag.put("categories", cats);
        ListTag subs = new ListTag();
        for (AsdSubfeature feature : features) {
            subs.add(StringTag.valueOf(feature.name()));
        }
        tag.put("features", subs);
        if (interest != null) {
            tag.putString("interest", interest.name());
        }
        return tag;
    }

    public static AsdProfile load(CompoundTag tag) {
        AsdProfile profile = new AsdProfile();
        ListTag cats = tag.getList("categories", Tag.TAG_STRING);
        for (int i = 0; i < cats.size(); i++) {
            try {
                profile.categories.add(AsdCategory.valueOf(cats.getString(i)));
            } catch (IllegalArgumentException ignored) {
            }
        }
        ListTag subs = tag.getList("features", Tag.TAG_STRING);
        for (int i = 0; i < subs.size(); i++) {
            AsdSubfeature feature = AsdSubfeature.byName(subs.getString(i));
            if (feature != null) {
                profile.features.add(feature);
                profile.categories.add(feature.category());
            }
        }
        if (tag.contains("interest")) {
            profile.interest = SpecialInterest.byName(tag.getString("interest"));
        }
        return profile;
    }

    public String shortSummary() {
        List<String> labels = new ArrayList<>();
        for (AsdCategory category : categories) {
            labels.add(category.label().replace("A. 受限、重复的行为模式：", ""));
        }
        return String.join("；", labels);
    }
}
