package dev.fieldlens.weapon;

public final class ImpactInk {
    private ImpactInk() {
    }

    public static ImpactInk.Ink shade(float[] base, ImpactAppearance.Material material, double q, double contrast) {
        return shade(base, material, q, contrast, false);
    }

    public static ImpactInk.Ink shade(float[] base, ImpactAppearance.Material material, double q, double contrast, boolean pellet) {
        return shade(base, material, q, contrast, pellet, 0.0);
    }

    public static ImpactInk.Ink shade(float[] base, ImpactAppearance.Material material, double q, double contrast, boolean pellet, double relief) {
        boolean stone = material == ImpactAppearance.Material.STONE;
        boolean ground = ImpactAppearance.isLooseGround(material);
        double core = 1.0 - DecalGeometry.smooth(stone ? 0.46 : (ground ? 0.23 : 0.28), ground ? 0.7 : 0.67, q);
        double halo = DecalGeometry.smooth(0.5, 0.9, q) * (1.0 - DecalGeometry.smooth(0.9, 1.65, q));

        double dark = switch (material) {
            case SNOW -> 0.19;
            case GLASS -> 0.48;
            case ICE -> 0.26;
            case SOIL, SAND -> 0.22;
            case WOOD -> 0.13;
            default -> 0.1;
        };
        if (stone) {
            dark = pellet ? 0.52 : 0.16 + 0.38 * DecalGeometry.smooth(0.12, 0.6, q);
        }

        double wall = DecalGeometry.smooth(0.12, 0.46, q) * (1.0 - DecalGeometry.smooth(0.46, 0.7, q));
        dark = Math.max(0.04, Math.min(0.85, dark + relief * wall * (!ground && (!stone || !pellet) ? 0.19 : 0.07)));
        double a = core * (stone && pellet ? 0.72 : 0.97);
        double b = halo * 0.075 * (1.0 - core);
        double total = a + b;
        if (total < 1.0E-8) {
            return new ImpactInk.Ink((float)Math.min(1.0, base[0] * 1.045), (float)Math.min(1.0, base[1] * 1.045), (float)Math.min(1.0, base[2] * 1.045), 0.0F);
        } else {
            float r = (float)((base[0] * dark * contrast * a + Math.min(1.0, base[0] * 1.045) * b) / total);
            float g = (float)((base[1] * dark * contrast * a + Math.min(1.0, base[1] * 1.045) * b) / total);
            float blue = (float)((base[2] * dark * contrast * a + Math.min(1.0, base[2] * 1.045) * b) / total);
            double transmission = material == ImpactAppearance.Material.GLASS
                ? 0.35 + 0.5 * core
                : (material == ImpactAppearance.Material.ICE ? 0.46 + 0.44 * core : 1.0);
            return new ImpactInk.Ink(r, g, blue, (float)(total * transmission));
        }
    }

    public static double visibility(double pixelRadius) {
        return DecalGeometry.smooth(0.06, 0.4, pixelRadius);
    }

    public record Ink(float r, float g, float b, float alpha) {
    }
}
