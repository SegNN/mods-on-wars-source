package com.raiiiden.ragdollifiedpr.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig.Type;

public final class ReviveConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec CLIENT_SPEC;
    public static final BooleanValue HIDE_HUD_WHEN_DOWNED;
    public static final BooleanValue CAMERA_AVOID_BLOCKS;
    public static final BooleanValue DISABLE_IN_SINGLEPLAYER;
    public static final BooleanValue BLOCK_ACTIONS_WHILE_KNOCKED;
    public static final IntValue DOWNED_SECONDS;
    public static final DoubleValue KNOCKED_HEALTH;
    public static final IntValue REVIVE_SECONDS;
    public static final IntValue REVIVE_DECAY_SECONDS;
    public static final DoubleValue REVIVE_HEARTS;
    public static final IntValue SECOND_CHANCE_COOLDOWN_SECONDS;

    private ReviveConfig() {
    }

    public static boolean hideHudWhenDowned() {
        return CLIENT_SPEC.isLoaded() && (Boolean)HIDE_HUD_WHEN_DOWNED.get();
    }

    public static boolean blockActionsWhileKnocked() {
        return !SPEC.isLoaded() || (Boolean)BLOCK_ACTIONS_WHILE_KNOCKED.get();
    }

    public static boolean cameraAvoidBlocks() {
        return !CLIENT_SPEC.isLoaded() || (Boolean)CAMERA_AVOID_BLOCKS.get();
    }

    public static void register() {
        ModLoadingContext.get().registerConfig(Type.COMMON, SPEC);
        ModLoadingContext.get().registerConfig(Type.CLIENT, CLIENT_SPEC);
    }

    static {
        Builder builder = new Builder();
        builder.comment("Player revive settings").push("revive");
        DISABLE_IN_SINGLEPLAYER = builder.comment(
                new String[]{
                    "Skip the downed state when nobody could revive you: a local world with one",
                    "player in it. Fatal damage kills normally instead of leaving you bleeding out",
                    "for the full timer with no way back up.",
                    "A local world opened to LAN still knocks players down once a second player",
                    "joins, since somebody is then there to do the reviving."
                }
            )
            .define("disableInSingleplayer", true);
        BLOCK_ACTIONS_WHILE_KNOCKED = builder.comment(
                new String[]{
                    "Refuse attacking and interacting while a player is knocked down: no hitting",
                    "mobs, using or placing items, opening blocks, or shooting. A player on the",
                    "floor waiting to be revived should not still be fighting.",
                    "Turn this off to let a downed player keep using their hands.",
                    "Holding attack to give up works either way."
                }
            )
            .define("blockActionsWhileKnocked", true);
        DOWNED_SECONDS = builder.comment("Seconds before a downed player bleeds out.").defineInRange("downedSeconds", 60, 5, 3600);
        KNOCKED_HEALTH = builder.comment("Damage a downed player can take before dying.").defineInRange("knockedHealth", 50.0, 1.0, 10000.0);
        REVIVE_SECONDS = builder.comment("Seconds of active reviving needed to reach 100%.").defineInRange("reviveSeconds", 10, 1, 300);
        REVIVE_DECAY_SECONDS = builder.comment(
                new String[]{
                    "Seconds for a full revive bar to decay back to zero after reviving stops.",
                    "Partial progress is retained while it decays and can be resumed."
                }
            )
            .defineInRange("reviveDecaySeconds", 30, 1, 3600);
        REVIVE_HEARTS = builder.comment("Health, in hearts, restored by a successful revive.").defineInRange("reviveHearts", 2.5, 0.5, 100.0);
        SECOND_CHANCE_COOLDOWN_SECONDS = builder.comment("Seconds after a revive before that player can be downed again. Use 0 to disable.")
            .defineInRange("secondChanceCooldownSeconds", 120, 0, 3600);
        builder.pop();
        SPEC = builder.build();
        Builder client = new Builder();
        client.comment("Client-side downed presentation").push("downedView");
        HIDE_HUD_WHEN_DOWNED = client.comment(
                new String[]{
                    "Hide the HUD, chat, and your first-person arm and held item while you are",
                    "knocked down, so nothing but the eyelid overlay is on screen.",
                    "Purely visual and local to you."
                }
            )
            .define("hideHudWhenDowned", true);
        CAMERA_AVOID_BLOCKS = client.comment(
                new String[]{
                    "Let Ragdollified push the downed camera out of blocks it ends up inside.",
                    "On, a head resting in the floor stops the world rendering through the edges",
                    "of the screen, but the search that finds the clear spot is redone from",
                    "scratch every frame, so a body sliding along the ground can make the view pop",
                    "between escape directions. Turn this off to trade that popping for occasional",
                    "see-through terrain."
                }
            )
            .define("cameraAvoidBlocks", true);
        client.pop();
        CLIENT_SPEC = client.build();
    }
}
