package dev.fieldlens.weapon;

import java.util.Locale;

public enum WeaponHandlingProfile {
    RIFLE(0.17F, -0.34F, -0.08F, 1.0, 0.22F),
    COMPACT(0.16F, -0.35F, -0.14F, 0.95, 0.22F),
    PISTOL(0.13F, -0.37F, -0.72F, 0.84, 0.19F),
    SNIPER(0.24F, -0.34F, -0.06F, 1.0, 0.22F),
    DMR(0.21F, -0.35F, -0.06F, 1.0, 0.23F),
    SHOTGUN(0.18F, -0.36F, -0.08F, 0.96, 0.24F),
    MACHINE_GUN(0.2F, -0.39F, -0.03F, 0.9, 0.26F),
    LAUNCHER(0.25F, -0.32F, -0.12F, 0.8, 0.22F);

    public final float x;
    public final float y;
    public final float z;
    public final float lowering;
    public final double reach;

    private WeaponHandlingProfile(float x, float y, float z, double reach, float lowering) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.reach = reach;
        this.lowering = lowering;
    }

    public static WeaponHandlingProfile fromType(String type) {
        if (type == null) {
            return RIFLE;
        } else {
            String var1 = type.toLowerCase(Locale.ROOT);

            return switch (var1) {
                case "pistol", "handgun", "revolver" -> PISTOL;
                case "smg", "pdw" -> COMPACT;
                case "sniper", "sniper_rifle" -> SNIPER;
                case "dmr", "marksman" -> DMR;
                case "shotgun" -> SHOTGUN;
                case "mg", "lmg", "hmg", "machinegun", "machine_gun" -> MACHINE_GUN;
                case "rpg", "launcher", "rocket_launcher", "grenade_launcher" -> LAUNCHER;
                default -> RIFLE;
            };
        }
    }
}
