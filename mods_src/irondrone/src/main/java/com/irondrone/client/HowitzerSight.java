package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import com.irondrone.IronDrone;
import com.irondrone.entity.HowitzerEntity;
import com.irondrone.network.StrelaCommandPayload;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

public final class HowitzerSight {
    private static final double ABOVE = 0.8;
    private static final double BEHIND = 0.9;
    private static boolean triggerSent;
    @Nullable
    private static HowitzerEntity.Stance seenStance;
    private static long seenSince;

    private HowitzerSight() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.CROSSHAIR, IronDrone.id("howitzer_sight"), HowitzerSight::render));
        NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Pre event) -> {
            if (seat() != null && (event.getName().equals(VanillaGuiLayers.CROSSHAIR) || BandSight.hides(event.getName()))) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((RenderHandEvent event) -> {
            if (seat() != null) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered event) -> {
            if (seat() != null && event.isAttack()) {
                event.setCanceled(true);
                event.setSwingHand(false);
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> trigger());
    }

    @Nullable
    private static HowitzerEntity seat() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.getVehicle() instanceof HowitzerEntity h && !h.isWreck() && h.commander() == player ? h : null;
    }

    private static void trigger() {
        Minecraft mc = Minecraft.getInstance();
        HowitzerEntity h = seat();
        boolean down = h != null && mc.screen == null && mc.options.keyAttack.isDown();
        if (down != triggerSent) {
            triggerSent = down;
            if (h != null) {
                PacketDistributor.sendToServer(new StrelaCommandPayload(h.getId(), (byte)3, (byte)(down ? 1 : 0)), new CustomPacketPayload[0]);
            }
        }
    }

    public static Vec3 eye(Vec3 placed, float partialTick) {
        HowitzerEntity h = seat();
        if (h != null && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            Vec3 drawn = h.getPosition(partialTick).subtract(h.position());
            float bearing = h.getViewYRot(partialTick) + h.turretShown(partialTick);
            return h.trunnion().add(drawn).add(Vec3.directionFromRotation(0.0F, bearing).scale(-0.9)).add(0.0, 0.8, 0.0);
        } else {
            return placed;
        }
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        HowitzerEntity h = seat();
        if (h != null && !mc.options.hideGui) {
            Font font = mc.font;
            int cx = g.guiWidth() / 2;
            int cy = g.guiHeight() / 2;
            Camera camera = mc.gameRenderer.getMainCamera();
            BandSight.cross(g, cx, cy, StrelaSight.project(camera, g, h.gunDirection()));
            float elevation = h.gunPitch();
            double v = h.muzzleVelocity();
            double reach = elevation <= 0.0F ? 0.0 : v * v * Mth.sin(2.0F * elevation * (float) (Math.PI / 180.0)) / 0.2;
            String var10000;
            if (h.rounds() <= 0) {
                var10000 = "empty";
            } else {
                switch (h.stance()) {
                    case STOWED:
                        var10000 = "deploy";
                        break;
                    case DEPLOYING:
                        var10000 = "deploying";
                        break;
                    case DEPLOYED:
                        var10000 = "fire";
                        break;
                    case STOWING:
                        var10000 = "stowing";
                        break;
                    default:
                        throw new MatchException(null, null);
                }
            }

            String state = var10000;
            Component hint = Component.translatable("screen.irondrone.gun_sight." + state);
            SightPlate.start();
            SightPlate.reach(reach);
            SightPlate.angles(MinimalSight.bearing(h.bearing()), elevation);
            SightPlate.shells(h.rounds(), h.capacity());
            SightPlate.scale();
            SightPlate.draw(g, mc, delta.getGameTimeDeltaPartialTick(true));
            if (!"fire".equals(state)) {
                HowitzerEntity.Stance stance = h.stance();
                long now = mc.level.getGameTime();
                if (stance != seenStance) {
                    seenStance = stance;
                    seenSince = now;
                }

                boolean moving = stance == HowitzerEntity.Stance.DEPLOYING || stance == HowitzerEntity.Stance.STOWING;
                CornerSight.status(
                    g,
                    font,
                    "deploy".equals(state) ? Boarding.keyName(mc.options.keyAttack) : null,
                    hint,
                    "empty".equals(state) ? -6381922 : -1,
                    moving && h.rounds() > 0 ? (float)(now - seenSince) / 60.0F : -1.0F
                );
            }
        }
    }
}
