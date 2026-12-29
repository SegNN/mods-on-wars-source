package com.irondrone.client;


import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import com.irondrone.entity.PantsirEntity;
import com.irondrone.entity.SkynexEntity;
import com.irondrone.network.StrelaCommandPayload;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

public final class SkynexPc {
    public static final KeyMapping KEY = new KeyMapping("key.irondrone.jacks", Type.KEYSYM, 71, "key.categories.irondrone");
    static final int BEZEL = 10;
    static final int FOOT = 16;
    private static final int LIT = -1;
    private static final int SOFT = -2829100;
    private static final int DIM = -11579569;
    private static final int DEEP = -16777216;
    private static final int AMBER = -1;
    private static final int RED = -1;
    private static final int BACK = -1207959552;
    private static final int MIN_ELEVATION = -10;
    private static final int MAX_ELEVATION = 85;

    private SkynexPc() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(KEY));
    }

    static void jacks(SkynexEntity skynex) {
        if (skynex.needsDeploying()) {
            SkynexEntity.Stance stance = skynex.stance();
            if (stance == SkynexEntity.Stance.STOWED && Math.abs(skynex.groundSpeed()) > 0.01) {
                ClientHooks.hint((Component)(skynex instanceof PantsirEntity ? Component.translatable("hud.irondrone.pantsir.stop_first") : tr("stop_first")));
            } else if (stance == SkynexEntity.Stance.STOWED || stance == SkynexEntity.Stance.DEPLOYED) {
                PacketDistributor.sendToServer(
                    new StrelaCommandPayload(skynex.getId(), (byte)4, (byte)(stance == SkynexEntity.Stance.STOWED ? 1 : 0)), new CustomPacketPayload[0]
                );
            }
        }
    }

    @Nullable
    static SkynexEntity seat() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.getVehicle() instanceof SkynexEntity s && !s.isWreck() && s.operator() == player ? s : null;
    }

    @Nullable
    static SkynexEntity computer() {
        SkynexEntity s = seat();
        return s instanceof PantsirEntity ? null : s;
    }

    static Component tr(String key, Object... args) {
        return Component.translatable("pc.irondrone.skynex." + key, args);
    }
}
