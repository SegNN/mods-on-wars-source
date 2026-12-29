package com.irondrone.client;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.Builder;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

public final class ClientConfig {
    private static final Builder BUILDER = new Builder();
    private static final BooleanValue OWN_BLASTS = BUILDER.comment(
            new String[]{
                "Iron Drone's own explosion effects: fireball, smoke, dust, earth, scraps.",
                "Turn off when another mod (e.g. Explosions Overhaul) draws its own effect over every blast."
            }
        )
        .translation("irondrone.configuration.ownBlastEffects")
        .define("ownBlastEffects", true);
    private static final IntValue FIRE_STYLE = BUILDER.comment(
            new String[]{
                "How fire, fireballs and blasts look, all in the mod's 1/16-block pixels:",
                "1 lumps (like the smoke's puffs), 2 tongues (like the game's own fire), 3 magma (crust with glowing cracks),",
                "4 glow (fire in a soft glow of its own light)."
            }
        )
        .translation("irondrone.configuration.fireStyle")
        .defineInRange("fireStyle", 1, 1, 4);
    public static final ModConfigSpec SPEC = BUILDER.build();

    private ClientConfig() {
    }

    public static int fireStyle() {
        return SPEC.isLoaded() ? (Integer)FIRE_STYLE.get() : 1;
    }

    public static boolean ownBlasts() {
        return !SPEC.isLoaded() || (Boolean)OWN_BLASTS.get();
    }
}
