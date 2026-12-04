package com.neurodiversity.core;

import java.util.Locale;
import net.minecraft.util.RandomSource;

public enum SpecialInterest {
    REDSTONE("红石与机械", "你总想弄清楚每一个红石元件如何连接。"),
    MINING("矿物与地质", "矿井、矿脉和岩石纹理让你着迷。"),
    BUILDING("建筑与对称", "你会一遍遍调整方块，直到比例完全正确。"),
    FARMING("作物与园艺", "你愿意花很久观察作物生长。"),
    ANIMALS("动物与自然", "动物的习性让你感到平静和专注。");

    private final String label;
    private final String description;

    SpecialInterest(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public String label() {
        return label;
    }

    public String description() {
        return description;
    }

    public static SpecialInterest roll(RandomSource random) {
        SpecialInterest[] values = values();
        return values[random.nextInt(values.length)];
    }

    public static SpecialInterest byName(String name) {
        for (SpecialInterest i : values()) {
            if (i.name().equalsIgnoreCase(name)) {
                return i;
            }
        }
        return REDSTONE;
    }

    public boolean matchesBlock(String blockPath) {
        String p = blockPath.toLowerCase(Locale.ROOT);
        return switch (this) {
            case REDSTONE -> p.contains("redstone") || p.contains("repeater") || p.contains("comparator")
                    || p.contains("piston") || p.contains("observer") || p.contains("dispenser")
                    || p.contains("dropper") || p.contains("hopper") || p.contains("note_block")
                    || p.contains("target") || p.contains("lever") || p.contains("button") || p.contains("pressure_plate");
            case MINING -> p.contains("ore") || p.contains("stone") || p.contains("deepslate")
                    || p.contains("granite") || p.contains("diorite") || p.contains("andesite")
                    || p.contains("tuff") || p.contains("calcite") || p.contains("amethyst")
                    || p.contains("coal") || p.contains("iron") || p.contains("copper")
                    || p.contains("gold") || p.contains("redstone") || p.contains("lapis")
                    || p.contains("diamond") || p.contains("emerald") || p.contains("quartz")
                    || p.contains("ancient_debris") || p.contains("netherrack") || p.contains("basalt");
            case BUILDING -> p.contains("planks") || p.contains("log") || p.contains("wood")
                    || p.contains("brick") || p.contains("concrete") || p.contains("terracotta")
                    || p.contains("glass") || p.contains("quarts") || p.contains("quartz")
                    || p.contains("sandstone") || p.contains("prismarine") || p.contains("purpur")
                    || p.contains("wool") || p.contains("carpet") || p.contains("stairs")
                    || p.contains("slab") || p.contains("wall") || p.contains("fence")
                    || p.contains("door") || p.contains("trapdoor") || p.contains("scaffolding");
            case FARMING -> p.contains("wheat") || p.contains("carrot") || p.contains("potato")
                    || p.contains("beetroot") || p.contains("melon") || p.contains("pumpkin")
                    || p.contains("sugar_cane") || p.contains("bamboo") || p.contains("cocoa")
                    || p.contains("berry") || p.contains("vine") || p.contains("crop")
                    || p.contains("farmland") || p.contains("composter") || p.contains("bee")
                    || p.contains("flower") || p.contains("sapling") || p.contains("mushroom");
            case ANIMALS -> p.contains("grass_block") || p.contains("moss") || p.contains("hay")
                    || p.contains("flower") || p.contains("sapling") || p.contains("bee")
                    || p.contains("honey") || p.contains("wool") || p.contains("egg");
        };
    }

    public boolean matchesItem(String itemPath) {
        String p = itemPath.toLowerCase(Locale.ROOT);
        return switch (this) {
            case REDSTONE -> p.contains("redstone") || p.contains("repeater") || p.contains("comparator")
                    || p.contains("piston") || p.contains("observer") || p.contains("dispenser")
                    || p.contains("dropper") || p.contains("hopper") || p.contains("minecart")
                    || p.contains("lever") || p.contains("button") || p.contains("pressure_plate");
            case MINING -> p.contains("pickaxe") || p.contains("shovel") || p.contains("ore")
                    || p.contains("raw_") || p.contains("coal") || p.contains("iron")
                    || p.contains("copper") || p.contains("gold") || p.contains("lapis")
                    || p.contains("diamond") || p.contains("emerald") || p.contains("quartz")
                    || p.contains("amethyst") || p.contains("torch") || p.contains("lantern");
            case BUILDING -> p.contains("planks") || p.contains("log") || p.contains("wood")
                    || p.contains("brick") || p.contains("concrete") || p.contains("terracotta")
                    || p.contains("glass") || p.contains("quartz") || p.contains("sandstone")
                    || p.contains("prismarine") || p.contains("purpur") || p.contains("wool")
                    || p.contains("carpet") || p.contains("stairs") || p.contains("slab")
                    || p.contains("wall") || p.contains("fence") || p.contains("door")
                    || p.contains("trapdoor") || p.contains("scaffolding") || p.contains("axolotl_bucket");
            case FARMING -> p.contains("wheat") || p.contains("carrot") || p.contains("potato")
                    || p.contains("beetroot") || p.contains("melon") || p.contains("pumpkin")
                    || p.contains("sugar_cane") || p.contains("bamboo") || p.contains("cocoa")
                    || p.contains("berry") || p.contains("hoe") || p.contains("seed");
            case ANIMALS -> p.contains("lead") || p.contains("carrot_on_a_stick")
                    || p.contains("wheat") || p.contains("hay") || p.contains("bucket")
                    || p.contains("egg") || p.contains("bone") || p.contains("fish")
                    || p.contains("honey") || p.contains("axolotl_bucket");
        };
    }
}
