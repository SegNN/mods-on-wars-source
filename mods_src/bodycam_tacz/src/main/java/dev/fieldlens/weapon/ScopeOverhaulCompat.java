package dev.fieldlens.weapon;

import dev.fieldlens.ScopePassBridge;

public final class ScopeOverhaulCompat {
    private ScopeOverhaulCompat() {
    }

    public static boolean installed() {
        return ScopePassBridge.installed();
    }

    public static boolean ownsOptics() {
        return ScopePassBridge.ownsOptics();
    }

    public static boolean secondary() {
        return ScopePassBridge.secondary();
    }
}
