package dev.fieldlens.weapon;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class WaterImpactWave extends Particle {
    private final float size;

    public WaterImpactWave(ClientLevel level, double x, double y, double z, float size) {
        super(level, x, y, z);
        this.size = size;
        this.hasPhysics = false;
        this.lifetime = 15;
        this.setBoundingBox(new AABB(x - size, y - 0.02, z - size, x + size, y + 0.02, z + size));
    }

    public void tick() {
        if (++this.age >= this.lifetime) {
            this.remove();
        }
    }

    public void render(VertexConsumer buffer, Camera camera, float partial) {
        float t = (this.age + partial) / this.lifetime;
        if (!(t >= 1.0F)) {
            double radius = this.size * (0.12 + 0.88 * t);
            double width = 0.009 * (1.0F - t) + 0.002;
            Vec3 eye = camera.getPosition();
            int light = LevelRenderer.getLightColor(this.level, BlockPos.containing(this.x, this.y, this.z));
            float opacity = 0.38F * (1.0F - t) * (1.0F - t);

            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12.0;
                double b = (i + 1) * Math.PI / 12.0;

                for (int j = 0; j < 4; j++) {
                    double angle = j < 2 ? b : a;
                    double r = j != 0 && j != 3 ? radius + width : radius - width;
                    buffer.vertex(
                            (float)(this.x + Math.cos(angle) * r - eye.x),
                            (float)(this.y - eye.y),
                            (float)(this.z + Math.sin(angle) * r - eye.z)
                        )
                        .uv(DecalBatch.textureU, DecalBatch.textureV)
                        .color(0.66F, 0.82F, 0.94F, opacity)
                        .uv2(light)
                        .endVertex();
                }
            }
        }
    }

    public ParticleRenderType getRenderType() {
        return DecalBatch.TYPE;
    }
}
