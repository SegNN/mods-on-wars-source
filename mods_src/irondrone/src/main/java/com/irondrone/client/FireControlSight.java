package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import com.irondrone.entity.Ballistics;
import com.irondrone.entity.CannonAirDefence;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.network.GunLeadPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

public final class FireControlSight {
    private static int gun = -1;
    private static int target = -1;
    private static float dYaw;
    private static float dPitch;
    private static boolean told;

    private FireControlSight() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == Stage.AFTER_ENTITIES) {
                frame(event.getCamera(), event.getPartialTick().getGameTimeDeltaPartialTick(true));
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> send());
    }

    private static CannonAirDefence sighting() {
        return GepardSight.seat();
    }

    private static void frame(Camera camera, float pt) {
        Minecraft mc = Minecraft.getInstance();
        CannonAirDefence g = sighting();
        target = -1;
        if (g != null && mc.level != null) {
            gun = g.entity().getId();
            Vec3 eye = camera.getPosition();
            Vec3 from = g.trunnion();
            Vec3 look = Vec3.directionFromRotation(camera.getXRot(), camera.getYRot());
            double speed = GepardSight.roundSpeed(g);
            double best = Math.cos(0.15707963146269321);
            List<Entity> seen = new ArrayList<>(FarDrones.drones());

            for (Entity e : mc.level.entitiesForRendering()) {
                if (e instanceof GuidedMunition) {
                    seen.add(e);
                }
            }

            for (Entity ex : seen) {
                if (ex instanceof GuidedMunition m && m.isFlying() && m.getState() != GuidedMunition.State.FALLING) {
                    Vec3 now = m.getPosition(pt).add(0.0, m.getBbHeight() / 2.0F, 0.0);
                    Vec3 velocity = m.position().subtract(m.xo, m.yo, m.zo);
                    double ticks = Ballistics.interceptTicks(from, now, velocity, speed);
                    if (!(ticks <= 0.0)) {
                        Vec3 to = now.add(velocity.scale(ticks)).subtract(eye);
                        double range = to.length();
                        double cos = range < 1.0 ? -1.0 : to.dot(look) / range;
                        if (cos > best) {
                            best = cos;
                            target = FarDrones.serverId(m);
                            float yaw = (float)(Mth.atan2(-to.x, to.z) * 180.0F / (float)Math.PI);
                            float pitch = (float)(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * 180.0F / (float)Math.PI);
                            dYaw = Mth.wrapDegrees(camera.getYRot() - yaw);
                            dPitch = -camera.getXRot() - pitch;
                        }
                    }
                }
            }

            if (target >= 0 && (Math.abs(dYaw) > 6.0F || Math.abs(dPitch) > 6.0F)) {
                target = -1;
            }
        } else {
            gun = -1;
        }
    }

    private static void send() {
        CannonAirDefence g = sighting();
        if (g != null && g.entity().getId() == gun) {
            if (target >= 0) {
                PacketDistributor.sendToServer(new GunLeadPayload(gun, target, dYaw, dPitch), new CustomPacketPayload[0]);
                told = true;
            } else if (told) {
                PacketDistributor.sendToServer(new GunLeadPayload(gun, -1, 0.0F, 0.0F), new CustomPacketPayload[0]);
                told = false;
            }
        } else {
            told = false;
        }
    }

    static Vec3 laid(CannonAirDefence g, Camera camera) {
        return target >= 0 && gun == g.entity().getId() ? Vec3.directionFromRotation(camera.getXRot(), camera.getYRot()) : g.gunDirection();
    }
}
