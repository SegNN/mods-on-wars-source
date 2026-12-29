package com.irondrone.client.particle;


import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import com.irondrone.mixin.ParticleEngineAccessor;
import java.util.Arrays;
import java.util.Map;
import java.util.Queue;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

public final class ParticleSorting {
    private static Particle[] all = new Particle[0];
    private static long[] keys = new long[0];

    private ParticleSorting() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == Stage.AFTER_BLOCK_ENTITIES) {
                sort(event.getCamera(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
            }
        });
    }

    private static void sort(Camera camera, float partial) {
        Map<ParticleRenderType, Queue<Particle>> particles = ((ParticleEngineAccessor)Minecraft.getInstance().particleEngine).irondrone$particles();
        sort(particles.get(ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT), camera, partial);
        sort(particles.get(FireParticles.FIRE), camera, partial);
    }

    private static void sort(Queue<Particle> queue, Camera camera, float partial) {
        int n = queue == null ? 0 : queue.size();
        if (n >= 2) {
            if (all.length < n) {
                all = new Particle[n + n / 2];
                keys = new long[all.length];
            }

            Vec3 eye = camera.getPosition();
            Vector3f look = camera.getLookVector();
            int count = 0;
            float last = Float.MAX_VALUE;
            boolean sorted = true;

            for (Particle p : queue) {
                if (count == n) {
                    break;
                }

                double ahead;
                if (p instanceof PixelParticle pixel) {
                    ahead = pixel.ahead(eye, look, partial);
                } else {
                    AABB box = p.getBoundingBox();
                    ahead = ((box.minX + box.maxX) * 0.5 - eye.x) * look.x
                        + ((box.minY + box.maxY) * 0.5 - eye.y) * look.y
                        + ((box.minZ + box.maxZ) * 0.5 - eye.z) * look.z;
                }

                float d = (float)Math.max(0.0, ahead);
                sorted &= d <= last;
                last = d;
                all[count] = p;
                keys[count] = (long)Float.floatToIntBits(d) << 32 | count;
                count++;
            }

            if (!sorted) {
                Arrays.sort(keys, 0, count);
                queue.clear();

                for (int i = count - 1; i >= 0; i--) {
                    queue.add(all[(int)keys[i]]);
                }
            }

            Arrays.fill(all, 0, count, null);
        }
    }
}
