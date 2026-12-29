package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import com.irondrone.IronDrone;
import com.irondrone.entity.CannonAirDefence;
import com.irondrone.entity.DerivatsiyaEntity;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.GunnerMissiles;
import com.irondrone.entity.Su24mEntity;
import com.irondrone.entity.TechnicalEntity;
import com.irondrone.network.StrelaCommandPayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

public final class GepardSight {
    private static final int MISSILE = -1;
    private static final double OTHERS_RANGE = 2000.0;
    private static final double OTHERS_CONE = 32.0;
    private static final int OTHERS_MOST = 6;
    private static boolean triggerSent;
    private static boolean useHeld;

    private GepardSight() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.CROSSHAIR, IronDrone.id("gepard_sight"), GepardSight::render));
        NeoForge.EVENT_BUS
            .addListener(
                (RenderGuiLayerEvent.Pre event) -> {
                    if (seat() != null
                        && (
                            event.getName().equals(VanillaGuiLayers.CROSSHAIR)
                                || event.getName().equals(VanillaGuiLayers.OVERLAY_MESSAGE)
                                || M2Scope.ads() <= 0.3F && BandSight.hides(event.getName())
                        )) {
                        event.setCanceled(true);
                    }
                }
            );
        NeoForge.EVENT_BUS.addListener((RenderHandEvent event) -> {
            if (seat() != null) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered event) -> {
            CannonAirDefence gun = seat();
            if (gun != null && (event.isAttack() || event.isUseItem() && gun instanceof GunnerMissiles)) {
                event.setCanceled(true);
                event.setSwingHand(false);
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> trigger());
    }

    @Nullable
    static CannonAirDefence seat() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.getVehicle() instanceof CannonAirDefence g && !g.isWreck() && g.operator() == player ? g : null;
    }

    private static void trigger() {
        Minecraft mc = Minecraft.getInstance();
        CannonAirDefence gepard = seat();
        boolean down = gepard != null && mc.screen == null && mc.options.keyAttack.isDown();
        if (down != triggerSent) {
            triggerSent = down;
            if (gepard != null) {
                PacketDistributor.sendToServer(new StrelaCommandPayload(gepard.entity().getId(), (byte)3, (byte)(down ? 1 : 0)), new CustomPacketPayload[0]);
            }
        }

        boolean use = gepard instanceof GunnerMissiles && mc.screen == null && mc.options.keyUse.isDown();
        if (use && !useHeld) {
            PacketDistributor.sendToServer(new StrelaCommandPayload(gepard.entity().getId(), (byte)9, (byte)0), new CustomPacketPayload[0]);
        }

        useHeld = use;
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        CannonAirDefence gepard = seat();
        if (gepard != null && !mc.options.hideGui && !(M2Scope.ads() > 0.3F)) {
            Font font = mc.font;
            float pt = delta.getGameTimeDeltaPartialTick(true);
            int cx = g.guiWidth() / 2;
            int cy = g.guiHeight() / 2;
            Camera camera = mc.gameRenderer.getMainCamera();
            Vec3 laid = FireControlSight.laid(gepard, camera);
            GuidedMunition target = gepard.currentTarget();
            if (target != null) {
                mark(g, font, camera, gepard, target, pt, laid, true);
            }

            othersLed(g, mc, camera, gepard, target, pt, laid);
            if (gepard instanceof GunnerMissiles launcher) {
                missiles(g, mc, camera, gepard, launcher, pt);
            }

            BandSight.cross(g, cx, cy, StrelaSight.project(camera, g, laid));
            Vec3 aim = gepard.gunDirection();
            SightPlate.start();
            SightPlate.angles(MinimalSight.bearing(gepard.bearing()), Math.toDegrees(Math.asin(Mth.clamp(aim.y / Math.max(1.0E-6, aim.length()), -1.0, 1.0))));
            if (!(gepard instanceof TechnicalEntity)) {
                SightPlate.radar(gepard.radarOn(), target != null);
                SightPlate.tape(gepard, gepard.radarOn(), gepard.radarSweep(pt));
            }

            SightPlate.load(gepard);
            SightPlate.draw(g, mc, pt);
        }
    }

    private static void mark(GuiGraphics g, Font font, Camera camera, CannonAirDefence gun, Entity m, float pt, Vec3 laid, boolean main) {
        Vec3 at = m.getPosition(pt).add(0.0, m.getBbHeight() / 2.0F, 0.0);
        int[] lead = LeadMark.ring(g, camera, m, pt, gun.trunnion(), roundSpeed(gun), laid, reach(gun), main);
        int[] p = StrelaSight.project(camera, g, at.subtract(camera.getPosition()));
        if (p != null) {
            CornerSight.corners(g, p[0], p[1], main ? 6 : 5, main ? 3 : 2, main ? -1 : 1946157055);
            if (main) {
                boolean left = lead != null && lead[0] > p[0];
                CornerSight.text(g, font, CornerSight.km(at.distanceTo(gun.trunnion())), left ? p[0] - 10 : p[0] + 11, p[1] - 3, -6381922, left ? 1.0F : 0.0F);
            }
        }
    }

    private static void missiles(GuiGraphics g, Minecraft mc, Camera camera, CannonAirDefence gun, GunnerMissiles launcher, float pt) {
        List<Entity> seen = new ArrayList<>(FarDrones.drones());

        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof GuidedMunition || e instanceof Su24mEntity) {
                seen.add(e);
            }
        }

        Entity target = launcher.missilesUp() && launcher.missiles() > 0 ? launcher.sightTarget(seen) : null;
        if (target != null) {
            Vec3 at = target.getPosition(pt).add(0.0, target.getBbHeight() / 2.0F, 0.0);
            int[] p = StrelaSight.project(camera, g, at.subtract(camera.getPosition()));
            if (p != null) {
                MinimalSight.diamond(g, p[0] + 0.5F, p[1] + 0.5F, 11.0F, -1);
                CornerSight.text(g, mc.font, CornerSight.km(at.distanceTo(gun.trunnion())), p[0] + 15, p[1] - 3, -1, 0.0F);
            }
        }
    }

    static double roundSpeed(CannonAirDefence gun) {
        return gun instanceof DerivatsiyaEntity ? 50.0 : (gun instanceof TechnicalEntity ? 44.0 : 58.0);
    }

    private static double reach(CannonAirDefence gun) {
        return gun instanceof DerivatsiyaEntity ? 1200.0 : (gun instanceof TechnicalEntity ? 900.0 : 1000.0);
    }

    private static void othersLed(GuiGraphics g, Minecraft mc, Camera camera, CannonAirDefence gun, @Nullable GuidedMunition target, float pt, Vec3 laid) {
        Vec3 eye = camera.getPosition();
        Vec3 look = Vec3.directionFromRotation(camera.getXRot(), camera.getYRot());
        double cone = Math.cos(0.55850536F);
        List<GuidedMunition> seen = new ArrayList<>();
        List<GuidedMunition> all = new ArrayList<>(FarDrones.drones());

        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof GuidedMunition m) {
                all.add(m);
            }
        }

        for (GuidedMunition m : all) {
            if (m != target && m.isFlying() && m.getState() != GuidedMunition.State.FALLING) {
                Vec3 to = m.getPosition(pt).subtract(eye);
                double range = to.length();
                if (range > 4.0 && range < 2000.0 && to.dot(look) / range > cone) {
                    seen.add(m);
                }
            }
        }

        seen.sort(Comparator.comparingDouble(mx -> -mx.getPosition(pt).subtract(eye).normalize().dot(look)));

        for (int i = 0; i < Math.min(6, seen.size()); i++) {
            mark(g, mc.font, camera, gun, seen.get(i), pt, laid, i == 0 && target == null);
        }
    }
}
