package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import software.bernie.geckolib.event.GeoRenderEvent;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3d;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

public final class WreckBursts {
    private static final int WAIT = 3;
    private static final List<WreckBursts.Burst> waiting = new ArrayList<>();
    private static long ticks;

    private WreckBursts() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((GeoRenderEvent.Entity.Post event) -> drawn(event.getEntity(), event.getModel()));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
    }

    static void queue(Entity vehicle, SimpleParticleType type, String locator) {
        waiting.add(new WreckBursts.Burst(vehicle, type, locator, ticks));
    }

    private static void drawn(Entity entity, BakedGeoModel model) {
        if (!waiting.isEmpty()) {
            Iterator<WreckBursts.Burst> it = waiting.iterator();

            while (it.hasNext()) {
                WreckBursts.Burst b = it.next();
                if (b.vehicle() == entity) {
                    it.remove();
                    GeoBone bone = (GeoBone)model.getBone(b.locator()).orElse(null);
                    Vec3 at = over(entity);
                    if (bone != null && bone.getWorldPosition().lengthSquared() > 0.0) {
                        Vector3d w = bone.getWorldPosition();
                        at = new Vec3(w.x, w.y, w.z);
                    }

                    spawn(entity, b.type(), at);
                }
            }
        }
    }

    private static void tick() {
        if (!Minecraft.getInstance().isPaused()) {
            ticks++;
            Iterator<WreckBursts.Burst> it = waiting.iterator();

            while (it.hasNext()) {
                WreckBursts.Burst b = it.next();
                if (b.vehicle().isRemoved() || ticks - b.since() > 3L) {
                    it.remove();
                    if (Minecraft.getInstance().level != null && b.vehicle().level() == Minecraft.getInstance().level) {
                        spawn(b.vehicle(), b.type(), over(b.vehicle()));
                    }
                }
            }
        }
    }

    static Vec3 over(Entity vehicle) {
        return vehicle.position().add(0.0, 2.0, 0.0);
    }

    static void spawn(Entity vehicle, SimpleParticleType type, Vec3 at) {
        vehicle.level().addAlwaysVisibleParticle(type, true, at.x, at.y, at.z, 0.0, 0.04, 0.0);
    }

    private record Burst(Entity vehicle, SimpleParticleType type, String locator, long since) {
    }
}
