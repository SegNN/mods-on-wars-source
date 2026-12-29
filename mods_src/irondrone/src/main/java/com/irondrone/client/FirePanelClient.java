package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import com.irondrone.entity.Artillery;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

public final class FirePanelClient {
    private FirePanelClient() {
    }

    static void register(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> FirePanelScreen.forget());
    }

    @Nullable
    static Entity seat() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getVehicle() instanceof Artillery a && !a.isWreck() ? mc.player.getVehicle() : null;
    }
}
