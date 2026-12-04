package com.neurodiversity.core;

public enum AsdCategory {
    STEREOTYPY("A. 受限、重复的行为模式：刻板动作或言语"),
    SAMENESS("A. 受限、重复的行为模式：坚持同一性"),
    INTERESTS("A. 受限、重复的行为模式：高度受限的兴趣"),
    SENSORY("A. 受限、重复的行为模式：感觉异常");

    private final String label;

    AsdCategory(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
