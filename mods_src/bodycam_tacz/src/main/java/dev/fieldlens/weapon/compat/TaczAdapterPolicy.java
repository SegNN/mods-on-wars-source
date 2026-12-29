package dev.fieldlens.weapon.compat;

public final class TaczAdapterPolicy {
    private TaczAdapterPolicy() {
    }

    public static boolean applies(String name, boolean modern) {
        if (name.endsWith("TaczActiveOpticViewMixin")) {
            return modern;
        } else if (name.endsWith("NativeMuzzleTuningMixin") || name.endsWith("TaczMuzzleState$Modern") || name.endsWith("ModernWaterHitMixin")) {
            return modern;
        } else if (name.endsWith("TaczLegacyScopeMixin") || name.endsWith("TaczLegacyReloadMixin") || name.endsWith("TaczLegacyLaserMixin")) {
            return !modern;
        } else {
            return !name.endsWith("TaczScopeViewMixin")
                    && !name.endsWith("TaczScopeApertureMixin")
                    && !name.endsWith("TaczDetachedOpticMixin")
                    && !name.endsWith("TaczReloadState$Modern")
                    && !name.endsWith("TaczLaserMixin")
                ? true
                : modern;
        }
    }
}
