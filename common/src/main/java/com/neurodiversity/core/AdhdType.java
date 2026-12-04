package com.neurodiversity.core;

import net.minecraft.ChatFormatting;
import net.minecraft.util.RandomSource;

public enum AdhdType {
    INATTENTIVE("注意力缺陷型（以注意力维持与组织困难为主）", ChatFormatting.YELLOW),
    HYPERACTIVE("多动/冲动型（以活动水平过高与行为抑制困难为主）", ChatFormatting.RED),
    COMBINED("混合型（注意力不集中与多动/冲动叠加）", ChatFormatting.GOLD);

    private final String label;
    private final ChatFormatting color;

    AdhdType(String label, ChatFormatting color) {
        this.label = label;
        this.color = color;
    }

    public String label() {
        return label;
    }

    public ChatFormatting color() {
        return color;
    }

    public boolean hasInattention() {
        return this == INATTENTIVE || this == COMBINED;
    }

    public boolean hasHyperactivity() {
        return this == HYPERACTIVE || this == COMBINED;
    }

    /** The three presentations are assigned with equal probability. */
    public static AdhdType roll(RandomSource random) {
        AdhdType[] values = values();
        return values[random.nextInt(values.length)];
    }

    public static AdhdType byName(String name) {
        for (AdhdType t : values()) {
            if (t.name().equalsIgnoreCase(name)) {
                return t;
            }
        }
        return null;
    }
}
