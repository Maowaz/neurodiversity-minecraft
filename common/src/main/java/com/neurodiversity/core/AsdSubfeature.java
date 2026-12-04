package com.neurodiversity.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.util.RandomSource;

public enum AsdSubfeature {
    MOTOR_STIMMING(AsdCategory.STEREOTYPY, "重复肢体动作",
            "会不自主地重复挥手、摇晃、转圈或轻敲，用来调节情绪。"),
    ARRANGING(AsdCategory.STEREOTYPY, "排列物品",
            "会忍不住把物品按固定顺序排好；顺序被打乱会很不舒服。"),
    ECHOLALIA(AsdCategory.STEREOTYPY, "仿说",
            "会重复刚听到的词句，或在对话中复述对方的尾音。"),
    ROUTINE_RIGIDITY(AsdCategory.SAMENESS, "固定常规",
            "极度依恋固定的日常路线与作息；微小改变也可能引发强烈痛苦。"),
    OBJECT_PLACEMENT(AsdCategory.SAMENESS, "物品固定位置",
            "每样东西都有固定的位置，被挪动后会反复确认。"),
    PLAN_CHANGE(AsdCategory.SAMENESS, "计划改变",
            "临时变动会带来明显焦虑，需要更长时间才能恢复。"),
    SPECIAL_INTEREST(AsdCategory.INTERESTS, "高度受限的兴趣",
            "存在强度或专注点异常的固定兴趣，能带来深度投入与心流。"),
    SOUND_SENSITIVITY(AsdCategory.SENSORY, "声音过敏",
            "雷声、爆炸或嘈杂环境可能造成感官过载。"),
    TEXTURE_SENSITIVITY(AsdCategory.SENSORY, "触觉过敏",
            "某些材质（羊毛、黏液、灵魂沙等）会让皮肤极度不适。"),
    PAIN_INSENSITIVITY(AsdCategory.SENSORY, "痛觉/温度迟钝",
            "对疼痛、寒冷或炎热的反应迟钝，常常事后才注意到受伤。");

    private final AsdCategory category;
    private final String label;
    private final String description;

    AsdSubfeature(AsdCategory category, String label, String description) {
        this.category = category;
        this.label = label;
        this.description = description;
    }

    public AsdCategory category() {
        return category;
    }

    public String label() {
        return label;
    }

    public String description() {
        return description;
    }

    public static List<AsdSubfeature> of(AsdCategory category) {
        List<AsdSubfeature> result = new ArrayList<>();
        for (AsdSubfeature feature : values()) {
            if (feature.category == category) {
                result.add(feature);
            }
        }
        return result;
    }

    public static AsdSubfeature byName(String name) {
        for (AsdSubfeature feature : values()) {
            if (feature.name().equalsIgnoreCase(name)) {
                return feature;
            }
        }
        return null;
    }

    public static <T> void shuffle(List<T> list, RandomSource random) {
        for (int i = list.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            Collections.swap(list, i, j);
        }
    }
}
