package dev.fieldlens.weapon;

public final class ImpactDust {
    private ImpactDust() {
    }

    public static double amount(ImpactAppearance.Material material, boolean pellets, double strength) {
        double base = switch (material) {
            case SAND -> 0.45;
            case SOIL -> 0.32;
            case SNOW -> 0.22;
            case STONE -> 0.14;
            case WOOD -> 0.07;
            default -> 0.0;
        };
        return Math.min(2.0, Math.max(0.0, strength) * base * (pellets ? 0.22 : 1.0));
    }

    public static float opacity(ImpactAppearance.Material material) {
        return switch (material) {
            case SAND, SOIL -> 0.085F;
            case SNOW -> 0.065F;
            case STONE -> 0.055F;
            default -> 0.04F;
        };
    }

    public static float size(ImpactAppearance.Material material) {
        return switch (material) {
            case SAND -> 0.032F;
            case SOIL -> 0.027F;
            case SNOW -> 0.035F;
            default -> 0.022F;
            case WOOD -> 0.018F;
        };
    }
}
