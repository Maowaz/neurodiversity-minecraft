package com.neurodiversity;

import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Shared constants for every loader. */
public final class Neurodiversity {
    public static final String MOD_ID = "neurodiversity";
    public static final String MOD_NAME = "神经多样性：ADHD 与 ASD 生活";
    public static final String VERSION = "1.0.5";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    private Neurodiversity() {
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
