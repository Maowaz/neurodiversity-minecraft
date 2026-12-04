package com.neurodiversity.core;

import java.util.List;
import java.util.Locale;

/** Player-selectable cadence for passive symptom events. */
public enum SymptomPace {
    SLOW("慢节奏", "被动症状事件间隔约为标准节奏的 1.35 倍", 1.35F),
    NORMAL("标准节奏", "使用当前默认的被动症状事件节奏", 1.0F),
    FAST("快节奏", "被动症状事件间隔约为标准节奏的 0.72 倍", 0.72F);

    private final String label;
    private final String description;
    private final float intervalScale;

    SymptomPace(String label, String description, float intervalScale) {
        this.label = label;
        this.description = description;
        this.intervalScale = intervalScale;
    }

    public String label() {
        return label;
    }

    public String description() {
        return description;
    }

    public float intervalScale() {
        return intervalScale;
    }

    public SymptomPace next() {
        SymptomPace[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public static List<String> commandNames() {
        return List.of("slow", "normal", "fast");
    }

    /** Strict parser for command arguments; returns null for unknown input. */
    public static SymptomPace byCommandName(String name) {
        if (name == null) {
            return null;
        }
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "slow" -> SLOW;
            case "normal" -> NORMAL;
            case "fast" -> FAST;
            default -> null;
        };
    }

    public static SymptomPace byName(String name) {
        if (name == null) {
            return NORMAL;
        }
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "slow", "慢", "慢节奏" -> SLOW;
            case "fast", "快", "快节奏" -> FAST;
            default -> NORMAL;
        };
    }
}
