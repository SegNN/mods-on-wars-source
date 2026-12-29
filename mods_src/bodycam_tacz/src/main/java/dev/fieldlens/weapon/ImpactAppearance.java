package dev.fieldlens.weapon;

import java.util.Locale;
import java.util.regex.Matcher;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;

public final class ImpactAppearance {
    private static final java.util.regex.Pattern BORE = java.util.regex.Pattern.compile("(\\d+(?:\\.\\d+)?)(?:x|mm)");

    private ImpactAppearance() {
    }

    public static double caliber(String ammo) {
        if (ammo == null) {
            return 7.62;
        } else {
            String id = ammo.substring(ammo.indexOf(58) + 1).toLowerCase(Locale.ROOT).replace('_', '.');
            if (id.equals("22wmr")) {
                return 5.69;
            } else if (id.equals("300blk") || id.equals("30.06")) {
                return 7.82;
            } else if (id.equals("45.70")) {
                return 11.63;
            } else if (id.equals("500mag")) {
                return 12.7;
            } else if (id.startsWith("58x")) {
                return 5.8;
            } else if (id.equals("338") || id.contains("338lapua") || id.contains("338.lapua")) {
                return 8.59;
            } else if (id.equals("308") || id.contains("308win")) {
                return 7.82;
            } else if (id.equals("300") || id.contains("300win") || id.contains("300.win")) {
                return 7.82;
            } else if (id.equals("357") || id.contains("357mag")) {
                return 9.07;
            } else if (id.equals("50ae") || id.equals("50.ae")) {
                return 12.7;
            } else if (id.equals("762x54") || id.equals("762x54r")) {
                return 7.62;
            } else if (id.contains("12g") || id.contains("12.ga")) {
                return 18.5;
            } else if (id.contains("50bmg") || id.contains("50.bmg")) {
                return 12.7;
            } else if (id.contains("45acp") || id.contains("45.acp")) {
                return 11.43;
            } else if (id.contains("22lr") || id.contains("22.lr")) {
                return 5.6;
            } else if (id.contains("57x28")) {
                return 5.7;
            } else if (id.contains("46x30")) {
                return 4.6;
            } else {
                Matcher m = BORE.matcher(id);
                if (m.find()) {
                    try {
                        double mm = Double.parseDouble(m.group(1));
                        if (mm > 100.0) {
                            mm /= 100.0;
                        }

                        return mm >= 3.0 && mm <= 20.0 ? mm : 7.62;
                    } catch (NumberFormatException var5) {
                    }
                }

                return 7.62;
            }
        }
    }

    public static ImpactAppearance.Material material(BlockState state) {
        SoundType type = state.getSoundType();
        return state.is(BlockTags.LOGS)
                || state.is(BlockTags.PLANKS)
                || type == SoundType.WOOD
                || type == SoundType.BAMBOO_WOOD
                || type == SoundType.CHERRY_WOOD
            ? ImpactAppearance.Material.WOOD
            : (
                type == SoundType.METAL || type == SoundType.ANVIL
                    ? ImpactAppearance.Material.METAL
                    : (
                        state.is(BlockTags.ICE)
                            ? ImpactAppearance.Material.ICE
                            : (
                                type == SoundType.GLASS
                                    ? ImpactAppearance.Material.GLASS
                                    : (
                                        type == SoundType.SAND
                                            ? ImpactAppearance.Material.SAND
                                            : (
                                                type != SoundType.SNOW && type != SoundType.POWDER_SNOW
                                                    ? (
                                                        !state.is(BlockTags.DIRT) && type != SoundType.GRAVEL && type != SoundType.MUD
                                                            ? ImpactAppearance.Material.STONE
                                                            : ImpactAppearance.Material.SOIL
                                                    )
                                                    : ImpactAppearance.Material.SNOW
                                            )
                                    )
                            )
                    )
            );
    }

    public static double projectileDiameter(String ammo, int projectiles) {
        double bore = caliber(ammo);
        String name = ammo == null ? "" : ammo.toLowerCase(Locale.ROOT);
        if (name.contains("slug")) {
            return bore;
        } else if (name.contains("birdshot") || name.contains("small_shot")) {
            return 2.6;
        } else if (name.contains("000buck")) {
            return 9.14;
        } else if (name.contains("00buck")) {
            return 8.38;
        } else if (name.contains("buckshot") && projectiles <= 1) {
            return 8.0;
        } else if (projectiles <= 1) {
            return bore;
        } else {
            return bore >= 15.0
                ? Math.max(2.0, Math.min(8.5, bore * 0.42 * Math.cbrt(9.0 / Math.max(9, projectiles))))
                : Math.max(1.8, bore / Math.cbrt(projectiles));
        }
    }

    public static boolean pellets(String ammo, int projectiles) {
        String name = ammo == null ? "" : ammo.toLowerCase(Locale.ROOT);
        return !name.contains("slug") && (projectiles > 1 || name.contains("birdshot") || name.contains("small_shot") || name.contains("buckshot"));
    }

    public static float radius(ImpactAppearance.Material material, String ammo) {
        return radius(material, ammo, 1);
    }

    public static float radius(ImpactAppearance.Material material, String ammo, int projectiles) {
        return pellets(ammo, projectiles) ? (float)(0.014 * projectileDiameter(ammo, projectiles) / 7.62) : (float)cartridgeRadius(ammo);
    }

    private static double cartridgeRadius(String ammo) {
        String id = ammo == null ? "" : ammo.substring(ammo.indexOf(58) + 1).toLowerCase(Locale.ROOT).replace("_", "").replace(".", "").replace("-", "");
        if (id.contains("slug")) {
            return 0.034 * projectileDiameter(ammo, 1) / 7.62;
        } else if (id.startsWith("50bmg") || id.startsWith("127x99") || id.startsWith("127x108")) {
            return 0.05666666666666667;
        } else if (id.startsWith("338")) {
            return 0.044;
        } else if (id.startsWith("300win") || id.equals("300")) {
            return 0.042;
        } else if (id.startsWith("308") || id.startsWith("762x51")) {
            return 0.039;
        } else if (id.startsWith("762x54") || id.startsWith("3006")) {
            return 0.04;
        } else if (id.startsWith("300blk")) {
            return 0.032;
        } else if (id.startsWith("762x39") || id.startsWith("50ae")) {
            return 0.034;
        } else if (id.startsWith("556x") || id.startsWith("223")) {
            return 0.029;
        } else if (id.startsWith("545x")) {
            return 0.028;
        } else if (id.startsWith("58x")) {
            return 0.03;
        } else if (id.startsWith("22lr") || id.startsWith("22wmr")) {
            return 0.017;
        } else if (id.startsWith("46x30")) {
            return 0.019;
        } else if (id.startsWith("57x28")) {
            return 0.02;
        } else if (id.startsWith("9mm") || id.startsWith("9x19") || id.startsWith("9x18")) {
            return 0.022;
        } else if (id.startsWith("45acp")) {
            return 0.025;
        } else if (id.startsWith("357")) {
            return 0.028;
        } else if (id.startsWith("10mm") || id.startsWith("10x25")) {
            return 0.026;
        } else {
            return id.startsWith("44mag") ? 0.031 : 0.034 * projectileDiameter(ammo, 1) / 7.62;
        }
    }

    public static double loadResponse(double damage, boolean pellet) {
        return Math.max(0.85, Math.min(1.5, Math.pow(damage / (pellet ? 5 : 25), 0.22)));
    }

    public static double speedResponse(double speed, boolean pellet) {
        return pellet ? 1.0 : Math.max(0.9, Math.min(1.4, Math.pow(speed / 150.0, 0.24)));
    }

    public static double ownershipRadius(float radius) {
        return radius * 0.5;
    }

    public static double profile(double x, double y, double radius, double seed, ImpactAppearance.Material material) {
        return new ImpactAppearance.Pattern(seed).profile(x, y, radius, material);
    }

    static boolean isLooseGround(ImpactAppearance.Material material) {
        return material == ImpactAppearance.Material.SOIL || material == ImpactAppearance.Material.SAND;
    }

    private static double unit(double seed, int salt) {
        double v = Math.sin(seed * 12.9898 + salt * 78.233) * 43758.5453;
        return v - Math.floor(v);
    }

    public static boolean merges(double distanceSquared, float radius, float otherRadius) {
        double threshold = Math.min(radius, otherRadius) / 3.0;
        return distanceSquared < threshold * threshold;
    }

    public static enum Material {
        STONE(0.033F, 0.63F, 0.61F, 0.57F),
        WOOD(0.04F, 0.57F, 0.42F, 0.27F),
        METAL(0.023F, 0.52F, 0.54F, 0.56F),
        GLASS(0.03F, 0.78F, 0.83F, 0.84F),
        ICE(0.036F, 0.69F, 0.83F, 0.91F),
        SOIL(0.05F, 0.42F, 0.32F, 0.22F),
        SAND(0.052F, 0.75F, 0.65F, 0.43F),
        SNOW(0.03F, 0.87F, 0.91F, 0.94F);

        public final float radius;
        public final float red;
        public final float green;
        public final float blue;

        private Material(float radius, float red, float green, float blue) {
            this.radius = radius;
            this.red = red;
            this.green = green;
            this.blue = blue;
        }
    }

    public static final class Pattern {
        private final double phase;
        private final double variant;
        private final double stretch;
        private final double c;
        private final double s;
        private final double tear;
        private final int sides;
        private final double[] chips;

        public Pattern(double seed) {
            this(seed, false);
        }

        public Pattern(double seed, boolean pellet) {
            this.phase = ImpactAppearance.unit(seed, 1) * Math.PI * 2.0;
            this.variant = ImpactAppearance.unit(seed, 2);
            this.stretch = ImpactAppearance.unit(seed, 3);
            this.tear = pellet ? 0.35 + 0.5 * ImpactAppearance.unit(seed, 5) : 0.0;
            this.c = Math.cos(this.phase);
            this.s = Math.sin(this.phase);
            this.sides = 8 + (int)(this.variant * 4.0);
            this.chips = new double[this.sides];

            for (int i = 0; i < this.sides; i++) {
                this.chips[i] = 0.8 + 0.42 * ImpactAppearance.unit(seed, 20 + i);
            }
        }

        public double profile(double x, double y, double radius, ImpactAppearance.Material material) {
            x /= radius;
            y /= radius;
            if (material == ImpactAppearance.Material.WOOD) {
                x *= 1.0 + this.variant * (0.09 + 0.16 * this.tear);
                y /= 1.0 + this.stretch * (0.12 + 0.26 * this.tear);
                x += (0.055 + 0.14 * this.tear) * Math.sin(y * 3.0 + this.phase) * Math.min(1.0, Math.abs(y));
            } else if (material != ImpactAppearance.Material.SNOW) {
                double rotated = x * this.c - y * this.s;
                y = x * this.s + y * this.c;
                x = rotated * (ImpactAppearance.isLooseGround(material) ? 0.92 + this.variant * 0.17 : 0.86 + this.variant * 0.3);
            }

            double a = Math.atan2(y, x);
            double r = Math.hypot(x, y);

            double shape = switch (material) {
                case WOOD -> 1.0
                    + (0.13 + 0.12 * this.tear) * Math.sin(a * 3.0 + this.phase)
                    + (0.09 + 0.09 * this.tear) * Math.sin(a * 7.0 - this.phase)
                    + (0.17 + this.variant * 0.05 + 0.2 * this.tear) * Math.pow(Math.abs(Math.sin(a)), 12.0);
                case STONE -> this.chipped(a);
                case METAL -> 0.94 + 0.12 * Math.sin(a * 3.0 + this.phase) + 0.075 * Math.sin(a * 7.0 - this.phase);
                case GLASS, ICE -> 1.0
                    + (0.75 + this.variant * 0.55)
                        * Math.pow(Math.max(0.0, Math.cos(a * (5 + (int)(this.variant * 4.0)) + this.phase)), 18.0)
                        * (0.75 + 0.25 * Math.sin(a * 3.0 + this.phase));
                case SNOW -> 1.0 + 0.018 * Math.sin(a * 3.0 + this.phase) + 0.012 * Math.sin(a * 5.0 - this.phase);
                case SOIL, SAND -> 0.98 + 0.055 * Math.sin(a * 2.0 + this.phase) + 0.035 * Math.sin(a * 3.0 - this.phase);
            };
            return r / shape;
        }

        private double chipped(double angle) {
            double t = (angle / (Math.PI * 2) + 0.5) * this.sides;
            int i = (int)Math.floor(t);
            double f = t - i;
            double a = this.chips[Math.floorMod(i, this.sides)];
            double b = this.chips[Math.floorMod(i + 1, this.sides)];
            double step = (Math.PI * 2) / this.sides;
            return a * b * Math.sin(step) / (b * Math.sin((1.0 - f) * step) + a * Math.sin(f * step));
        }

        public double detail(double x, double y, double radius, ImpactAppearance.Material material) {
            x /= radius;
            y /= radius;

            return switch (material) {
                case WOOD -> 0.94 + 0.06 * Math.sin(x * 29.0 + this.phase) * Math.cos(y * 4.0 - this.phase);
                case STONE, SOIL, SAND -> 0.92 + 0.08 * Math.sin(x * 13.0 + this.phase) * Math.cos(y * 17.0 - this.phase);
                case METAL -> 0.97 + 0.03 * Math.sin(x * 19.0 + y * 7.0 + this.phase);
                default -> 1.0;
            };
        }
    }
}
