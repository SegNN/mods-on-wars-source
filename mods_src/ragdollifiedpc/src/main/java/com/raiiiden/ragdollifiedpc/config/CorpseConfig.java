package com.raiiiden.ragdollifiedpc.config;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig.Type;

public final class CorpseConfig {
    public static final ForgeConfigSpec SPEC;
    public static final BooleanValue ENABLE_CORPSES;
    public static final IntValue CORPSE_EXPIRY_TICKS;
    public static final IntValue CORPSE_SETTLE_TIMEOUT_TICKS;
    public static final BooleanValue CORPSE_STORE_XP;
    public static final BooleanValue ENABLE_CORPSE_COMPASS;
    public static final BooleanValue RUMMAGE_OWN_BODY;
    private static volatile CorpseConfig.Values active = CorpseConfig.Values.DEFAULTS;
    private static volatile boolean synced = false;

    private CorpseConfig() {
    }

    public static void register() {
        ModLoadingContext.get().registerConfig(Type.COMMON, SPEC, "ragdollifiedpc-common.toml");
    }

    public static CorpseConfig.Values readLocal() {
        try {
            return !SPEC.isLoaded()
                ? CorpseConfig.Values.DEFAULTS
                : new CorpseConfig.Values(
                    (Boolean)ENABLE_CORPSES.get(),
                    (Integer)CORPSE_EXPIRY_TICKS.get(),
                    (Integer)CORPSE_SETTLE_TIMEOUT_TICKS.get(),
                    (Boolean)CORPSE_STORE_XP.get(),
                    (Boolean)ENABLE_CORPSE_COMPASS.get(),
                    (Boolean)RUMMAGE_OWN_BODY.get()
                );
        } catch (IllegalStateException var1) {
            return CorpseConfig.Values.DEFAULTS;
        }
    }

    public static void onLocalReload() {
        if (!synced) {
            active = readLocal();
        }
    }

    public static void applyFromServer(CorpseConfig.Values values) {
        active = values;
        synced = true;
    }

    public static void clearServerValues() {
        synced = false;
        active = readLocal();
    }

    public static CorpseConfig.Values current() {
        return active;
    }

    public static boolean isEnabled() {
        return active.enabled();
    }

    public static int getExpiryTicks() {
        return active.expiryTicks();
    }

    public static int getSettleTimeoutTicks() {
        return active.settleTimeoutTicks();
    }

    public static boolean shouldStoreXp() {
        return active.storeXp();
    }

    public static boolean isCompassEnabled() {
        return isEnabled() && active.compassEnabled();
    }

    public static boolean shouldRummageOwnBody() {
        return active.rummageOwnBody();
    }

    public static boolean isEnabledClientSide() {
        return synced && active.enabled();
    }

    static {
        Builder builder = new Builder();
        builder.comment("Corpse Settings").push("corpse");
        ENABLE_CORPSES = builder.comment(
                new String[]{
                    "When a player dies, freeze their ragdoll into a lootable corpse holding their inventory.",
                    "Requires this mod on both the server and client (or singleplayer). Ignored on vanilla servers."
                }
            )
            .define("enableCorpses", true);
        CORPSE_EXPIRY_TICKS = builder.comment(
                new String[]{"How long a corpse lasts before expiring, in ticks. On expiry it drops its remaining items.", "Default 24000 = 1 Minecraft day."}
            )
            .defineInRange("corpseExpiryTicks", 24000, 1200, 2400000);
        CORPSE_SETTLE_TIMEOUT_TICKS = builder.comment(
                new String[]{
                    "Max ticks to wait for the client to report its ragdoll settling before the corpse is",
                    "frozen flat at the death position anyway. Safety net so inventory is never stuck. Default 600 = 30s."
                }
            )
            .defineInRange("corpseSettleTimeoutTicks", 600, 20, 6000);
        CORPSE_STORE_XP = builder.comment("Store the experience that would have dropped inside the corpse and return it when looted.")
            .define("corpseStoreXp", true);
        ENABLE_CORPSE_COMPASS = builder.comment(
                new String[]{
                    "Give the player a Corpse Compass when they respawn that points to their most recent corpse.",
                    "Right-clicking it opens a locator screen. Only applies while corpses are enabled."
                }
            )
            .define("enableCorpseCompass", true);
        builder.pop();
        builder.comment("Compatibility with other mods. Each section is ignored unless that mod is installed.").push("compat");
        builder.comment(
                new String[]{
                    "Rummage. When it is installed a corpse's slots start hidden and are revealed one at a time",
                    "by hovering them; Take All and Swap stay locked until the whole corpse is identified."
                }
            )
            .push("rummage");
        RUMMAGE_OWN_BODY = builder.comment(
                new String[]{
                    "Require rummaging your own corpse. Off by default, so returning to your own body lets you",
                    "loot it straight away instead of waiting through the loot identification."
                }
            )
            .define("ownBody", false);
        builder.pop();
        builder.pop();
        SPEC = builder.build();
    }

    public record Values(boolean enabled, int expiryTicks, int settleTimeoutTicks, boolean storeXp, boolean compassEnabled, boolean rummageOwnBody) {
        public static final CorpseConfig.Values DEFAULTS = new CorpseConfig.Values(true, 24000, 600, true, true, false);

        public void encode(FriendlyByteBuf buf) {
            buf.writeBoolean(this.enabled);
            buf.writeVarInt(this.expiryTicks);
            buf.writeVarInt(this.settleTimeoutTicks);
            buf.writeBoolean(this.storeXp);
            buf.writeBoolean(this.compassEnabled);
            buf.writeBoolean(this.rummageOwnBody);
        }

        public static CorpseConfig.Values decode(FriendlyByteBuf buf) {
            return new CorpseConfig.Values(buf.readBoolean(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean());
        }
    }
}
