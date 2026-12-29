package dev.fieldlens.weapon;

public final class LaserVisibility {
    private LaserVisibility() {
    }

    public static boolean showLaser(FlashlightMode mode, double amount, boolean module) {
        return !module || mode == FlashlightMode.OFF || mode == FlashlightMode.AUTO && amount <= 0.01;
    }
}
