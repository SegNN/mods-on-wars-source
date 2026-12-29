package com.irondrone.client;


import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import com.irondrone.IronDrone;
import com.irondrone.entity.GroundVehicle;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

public final class DriverView {
    private DriverView() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.CROSSHAIR, IronDrone.id("driver_panel"), DriverView::render));
        NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Pre event) -> {
            if (driving() != null && (event.getName().equals(VanillaGuiLayers.CROSSHAIR) || event.getName().equals(VanillaGuiLayers.OVERLAY_MESSAGE))) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((RenderHandEvent event) -> {
            if (driving() != null) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener(DriverView::tilt);
        NeoForge.EVENT_BUS.addListener((CalculateDetachedCameraDistanceEvent event) -> {
            if (event.getCamera().getEntity().getVehicle() instanceof GroundVehicle v) {
                event.setDistance(Math.max(event.getDistance(), (float)Math.max(11.0, v.body.front() + v.body.rear() + 3.0)));
            }
        });
    }

    @Nullable
    static GroundVehicle steering() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.getVehicle() instanceof GroundVehicle v && !v.isWreck() && v.controller() == player ? v : null;
    }

    @Nullable
    static GroundVehicle driving() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.getVehicle() instanceof GroundVehicle v && !v.isWreck() && v.driver() == player ? v : null;
    }

    private static void tilt(ComputeCameraAngles event) {
        GroundVehicle vehicle = driving();
        if (vehicle != null && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            float pt = (float)event.getPartialTick();
            float pitch = Mth.lerp(pt, vehicle.pitchO, vehicle.pitch);
            float roll = Mth.lerp(pt, vehicle.rollO, vehicle.roll);
            float look = (event.getYaw() - Mth.rotLerp(pt, vehicle.yRotO, vehicle.getYRot())) * (float) (Math.PI / 180.0);
            event.setPitch(event.getPitch() - (pitch * Mth.cos(look) + roll * Mth.sin(look)));
            event.setRoll(event.getRoll() - roll * Mth.cos(look) + pitch * Mth.sin(look));
        }
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        GroundVehicle vehicle = steering();
        if (vehicle != null && !mc.options.hideGui) {
            DriverPanel.draw(g, mc, vehicle, delta.getGameTimeDeltaPartialTick(true));
        }
    }
}
