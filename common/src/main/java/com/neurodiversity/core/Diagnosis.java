package com.neurodiversity.core;

import net.minecraft.ChatFormatting;

public enum Diagnosis {
    NONE("未诊断", ChatFormatting.GRAY),
    ADHD("注意缺陷多动障碍（ADHD）", ChatFormatting.GOLD),
    ASD("孤独症谱系障碍（ASD）", ChatFormatting.AQUA),
    BOTH("ADHD 与 ASD 共病", ChatFormatting.LIGHT_PURPLE);

    private final String label;
    private final ChatFormatting color;

    Diagnosis(String label, ChatFormatting color) {
        this.label = label;
        this.color = color;
    }

    public String label() {
        return label;
    }

    public ChatFormatting color() {
        return color;
    }

    public boolean hasAdhd() {
        return this == ADHD || this == BOTH;
    }

    public boolean hasAsd() {
        return this == ASD || this == BOTH;
    }

    public static Diagnosis byName(String name) {
        for (Diagnosis d : values()) {
            if (d.name().equalsIgnoreCase(name)) {
                return d;
            }
        }
        return NONE;
    }
}
