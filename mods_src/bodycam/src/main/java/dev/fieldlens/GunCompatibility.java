package dev.fieldlens;

import net.minecraft.network.chat.Component;

public final class GunCompatibility {
    public static Component flashlightKey() {
        return WeaponDynamicsBridge.lightKey();
    }

    public static boolean aiming() {
        return WeaponDynamicsBridge.aiming();
    }

    public static boolean holdingGun() {
        return WeaponDynamicsBridge.holdingGun();
    }

    public static double adsWeight() {
        return WeaponDynamicsBridge.adsWeight();
    }

    public static boolean precisionView() {
        return aiming() || adsWeight() > 0.001;
    }
}
