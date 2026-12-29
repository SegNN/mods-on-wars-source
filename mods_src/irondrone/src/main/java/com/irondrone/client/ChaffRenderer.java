package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.ChaffEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class ChaffRenderer extends EntityRenderer<ChaffEntity> {
    private static final ResourceLocation TEXTURE = IronDrone.id("textures/effect/chaff.png");
    private static final int STRIPS = 64;
    private static final float RADIUS = 3.4F;
    private static final float LENGTH = 0.17F;
    private static final float WIDTH = 0.03F;

    public ChaffRenderer(Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    public ResourceLocation getTextureLocation(ChaffEntity chaff) {
        return TEXTURE;
    }

    public void render(ChaffEntity chaff, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float fade = chaff.fade(partialTick);
        float spread = chaff.spread(partialTick);
        if (!(fade <= 0.0F)) {
            float t = chaff.tickCount + partialTick;
            VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
            Matrix4f m = pose.last().pose();
            int seed = chaff.getId() * 977;
            Vector3f along = new Vector3f();
            Vector3f across = new Vector3f();

            for (int i = 0; i < 64; i++) {
                float a = hash(seed, i, 0);
                float b = hash(seed, i, 1);
                float c = hash(seed, i, 2);
                float d = hash(seed, i, 3);
                float theta = a * (float) (Math.PI * 2);
                float z = b * 2.0F - 1.0F;
                float ring = Mth.sqrt(1.0F - z * z);
                float r = (float)Math.cbrt(c) * 3.4F * spread;
                float x = Mth.cos(theta) * ring * r;
                float y = z * r * 0.55F - t * 0.006F * d;
                float zz = Mth.sin(theta) * ring * r;
                float spin = t * (0.12F + 0.3F * d) + a * 11.0F;
                float tip = (b - 0.5F) * 2.2F + Mth.sin(t * 0.21F + c * 7.0F) * 0.7F;
                along.set(Mth.cos(spin) * Mth.cos(tip), Mth.sin(tip), Mth.sin(spin) * Mth.cos(tip)).mul(0.17F);
                across.set(-Mth.sin(spin), 0.0F, Mth.cos(spin)).mul(0.03F);
                float g = Mth.sin(t * (0.45F + d) + c * 23.0F);
                float glint = g > 0.9F ? (g - 0.9F) / 0.1F : 0.0F;
                int grey = Math.min(255, Math.round(150.0F + 60.0F * c + 60.0F * glint));
                int alpha = Math.round(235.0F * fade);
                vertex(vc, m, x - along.x - across.x, y - along.y - across.y, zz - along.z - across.z, 0.0F, 1.0F, grey, alpha, light);
                vertex(vc, m, x + along.x - across.x, y + along.y - across.y, zz + along.z - across.z, 1.0F, 1.0F, grey, alpha, light);
                vertex(vc, m, x + along.x + across.x, y + along.y + across.y, zz + along.z + across.z, 1.0F, 0.0F, grey, alpha, light);
                vertex(vc, m, x - along.x + across.x, y - along.y + across.y, zz - along.z + across.z, 0.0F, 0.0F, grey, alpha, light);
            }
        }
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, float x, float y, float z, float u, float v, int grey, int alpha, int light) {
        vc.addVertex(m, x, y, z)
            .setColor(grey, grey, Math.min(255, grey + 8), alpha)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(0.0F, 1.0F, 0.0F);
    }

    private static float hash(int seed, int i, int k) {
        int h = seed * 73856093 ^ i * 19349663 ^ k * 83492791;
        h ^= h >>> 13;
        h *= 1540483477;
        h ^= h >>> 15;
        return (h & 16777215) / 1.6777216E7F;
    }
}
