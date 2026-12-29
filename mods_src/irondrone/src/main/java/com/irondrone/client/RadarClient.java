package com.irondrone.client;

import com.irondrone.entity.RadarTruckEntity;
import com.irondrone.network.RadarContactsPayload;
import com.irondrone.network.RadarScopePayload;
import com.irondrone.network.StrelaCommandPayload;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.PacketDistributor;

public final class RadarClient {
    private static final long STALE_MILLIS = 2500L;
    private static List<RadarContactsPayload.Contact> contacts = List.of();
    private static List<RadarContactsPayload.Radar> radars = List.of();
    private static long received;
    private static RadarScopePayload scope;
    private static long scopeReceived;

    private RadarClient() {
    }

    public static void scope(RadarScopePayload payload) {
        scope = payload;
        scopeReceived = System.currentTimeMillis();
    }

    static List<RadarScopePayload.Blip> scopeOf(int radar) {
        return scope != null && scope.radar() == radar && System.currentTimeMillis() - scopeReceived < 2500L ? scope.blips() : List.of();
    }

    public static void accept(RadarContactsPayload payload) {
        contacts = payload.contacts();
        radars = payload.radars();
        received = System.currentTimeMillis();
    }

    public static List<RadarContactsPayload.Contact> contacts() {
        return fresh() ? contacts : List.of();
    }

    public static List<RadarContactsPayload.Radar> radars() {
        return fresh() ? radars : List.of();
    }

    private static boolean fresh() {
        return System.currentTimeMillis() - received < 2500L;
    }

    static void toggle(RadarTruckEntity radar) {
        RadarTruckEntity.Stance stance = radar.stance();
        if (stance == RadarTruckEntity.Stance.STOWED && Math.abs(radar.groundSpeed()) > 0.01) {
            ClientHooks.hint(Component.translatable("message.irondrone.radar.stop_first"));
        } else if (stance == RadarTruckEntity.Stance.STOWED || stance == RadarTruckEntity.Stance.UP) {
            PacketDistributor.sendToServer(
                new StrelaCommandPayload(radar.getId(), (byte)4, (byte)(stance == RadarTruckEntity.Stance.STOWED ? 1 : 0)), new CustomPacketPayload[0]
            );
        }
    }
}
