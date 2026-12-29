package com.irondrone.entity;

import net.minecraft.world.item.ItemStack;

public interface LaunchRail {
    void fire(GuidedMunition var1);

    boolean hasRoom();

    boolean loadNew(MunitionTypes var1);

    static boolean fits(MunitionTypes type) {
        return type == MunitionTypes.GERAN2
            || type == MunitionTypes.GERAN4
            || type == MunitionTypes.GERAN5
            || type == MunitionTypes.FP2
            || type == MunitionTypes.FP1
            || type == MunitionTypes.HORNET
            || type == MunitionTypes.LANCET;
    }

    static boolean fitsRamp(MunitionTypes type) {
        return fits(type) || type == MunitionTypes.FP5 || type == MunitionTypes.BANDEROL;
    }

    static boolean fits(GuidedMunition munition) {
        return fits(MunitionTypes.of(munition));
    }

    static boolean fits(ItemStack stack) {
        MunitionTypes type = MunitionTypes.ofItem(stack);
        return type != null && fits(type);
    }
}
