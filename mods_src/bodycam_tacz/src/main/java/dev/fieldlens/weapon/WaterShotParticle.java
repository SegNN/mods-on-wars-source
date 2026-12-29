package dev.fieldlens.weapon;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.fieldlens.LensRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class WaterShotParticle extends Particle {
    private static final int LIMIT = 32;
    private final double[] px = new double[32];
    private final double[] py = new double[32];
    private final double[] pz = new double[32];
    private final int[] born = new int[32];
    private final int[] entryBorn = new int[4];
    private final double[] ex = new double[4];
    private final double[] ey = new double[4];
    private final double[] ez = new double[4];
    private int count;
    private int cursor;
    private int entries;
    private int entryCursor;
    private int last;

    public WaterShotParticle(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
        this.hasPhysics = false;
    }

    public void bubble(double x, double y, double z) {
        int i = this.cursor++ % 32;
        this.px[i] = x;
        this.py[i] = y;
        this.pz[i] = z;
        this.born[i] = this.age;
        this.count = Math.min(32, this.count + 1);
        this.last = this.age;
    }

    public void entry(double x, double y, double z) {
        int i = this.entryCursor++ % 4;
        this.ex[i] = x;
        this.ey[i] = y;
        this.ez[i] = z;
        this.entryBorn[i] = this.age;
        this.entries = Math.min(4, this.entries + 1);
        this.last = this.age;
    }

    public void tick() {
        if (++this.age - this.last > 15) {
            this.remove();
        }
    }

    public void render(VertexConsumer buffer, Camera camera, float partial) {
    }

    public void renderWorld(VertexConsumer buffer, Camera camera, float partial, Matrix4f view, boolean surface) {
        Vec3 eye = camera.getPosition();
        Vector3f right = new Vector3f(1.0F, 0.0F, 0.0F).rotate(camera.rotation());
        Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F).rotate(camera.rotation());
        int n = surface ? this.entries : this.count;

        for (int i = 0; i < n; i++) {
            double elapsed = this.age + partial - (surface ? this.entryBorn[i] : this.born[i]);
            double t = elapsed / (surface ? 14 : 10);
            if (!(t < 0.0) && !(t >= 1.0)) {
                double cx = (surface ? this.ex[i] : this.px[i]) - eye.x;
                double cy = (surface ? this.ey[i] : this.py[i]) - eye.y;
                double cz = (surface ? this.ez[i] : this.pz[i]) - eye.z;
                double pixel = 2.0
                    * Math.sqrt(cx * cx + cy * cy + cz * cz)
                    / Math.max(1.0F, Math.abs(LensRenderer.worldProjection.m11()) * Minecraft.getInstance().getWindow().getHeight());
                float alpha = (float)((surface ? 0.85 : 0.9) * (1.0 - t) * (1.0 - t));
                if (surface) {
                    disk(buffer, view, cx, cy, cz, new Vector3f(1.0F, 0.0F, 0.0F), new Vector3f(0.0F, 0.0F, 1.0F), 0.04 + 0.21 * t, 0.008, alpha, 16);
                    if (elapsed < 10.0) {
                        for (int j = 0; j < 4; j++) {
                            double a = j * 2.399 + i;
                            double reach = elapsed * 0.013;
                            disk(
                                buffer,
                                view,
                                cx + Math.cos(a) * reach,
                                cy + 0.033 * elapsed - 0.0033 * elapsed * elapsed,
                                cz + Math.sin(a) * reach,
                                right,
                                up,
                                Math.max(0.01, Math.min(0.045, pixel)),
                                0.0065,
                                alpha,
                                8
                            );
                        }
                    }
                } else {
                    double radius = Math.max(0.008 + 0.012 * t, Math.min(0.04, pixel * 0.9));
                    disk(buffer, view, cx, cy + elapsed * 0.0015, cz, right, up, radius, Math.max(0.003, Math.min(radius * 0.6, pixel * 0.45)), alpha, 8);
                }
            }
        }
    }

    private static void disk(
        VertexConsumer b, Matrix4f view, double x, double y, double z, Vector3f u, Vector3f v, double radius, double width, float alpha, int sides
    ) {
        for (int s = 0; s < sides; s++) {
            for (int j = 0; j < 4; j++) {
                double a = (s + (j < 2 ? 1 : 0)) * Math.PI * 2.0 / sides;
                double r = j != 0 && j != 3 ? radius : Math.max(0.0, radius - width);
                double du = Math.cos(a) * r;
                double dv = Math.sin(a) * r;
                b.vertex(view, (float)(x + u.x * du + v.x * dv), (float)(y + u.y * du + v.y * dv), (float)(z + u.z * du + v.z * dv))
                    .color(0.78F, 0.89F, 0.96F, alpha)
                    .endVertex();
            }
        }
    }

    public ParticleRenderType getRenderType() {
        return ParticleRenderType.CUSTOM;
    }
}
