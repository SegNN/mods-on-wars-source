package com.scarasol.rummage.configuration;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;

public class CommonConfig {
    public static ForgeConfigSpec.ConfigValue<Boolean> CREATIVE_RUMMAGE;

    public static boolean isBlacklisted(ResourceLocation id) {
        return false;
    }
}
