package com.neurodiversity.registry;

import com.neurodiversity.item.DiagnosisScaleItem;
import com.neurodiversity.item.MedicationItem;
import com.neurodiversity.item.PrescriptionItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

/** Common static item handles. Each loader binds its registered objects here. */
public final class ModItems {
    public static Item ADHD_SCALE;
    public static Item WHITE_PRESCRIPTION;
    public static Item RED_PRESCRIPTION;
    public static Item ATOMOXETINE;
    public static Item CONCERTA;

    private ModItems() {
    }

    public static Item newScale() {
        return new DiagnosisScaleItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    }

    public static Item newWhitePrescription() {
        return new PrescriptionItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON),
                PrescriptionItem.RX_WHITE);
    }

    public static Item newRedPrescription() {
        return new PrescriptionItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE),
                PrescriptionItem.RX_RED);
    }

    public static Item newAtomoxetine() {
        return new MedicationItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON),
                MedicationItem.ATOMOXETINE);
    }

    public static Item newConcerta() {
        return new MedicationItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE),
                MedicationItem.CONCERTA);
    }

    public static void bind(Item scale, Item white, Item red, Item atomoxetine, Item concerta) {
        ADHD_SCALE = scale;
        WHITE_PRESCRIPTION = white;
        RED_PRESCRIPTION = red;
        ATOMOXETINE = atomoxetine;
        CONCERTA = concerta;
    }
}
