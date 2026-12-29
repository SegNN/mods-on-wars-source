package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.FlareEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;

public class FlareRenderer extends EntityRenderer<FlareEntity> {
    private static final ResourceLocation TEXTURE = IronDrone.id("textures/effect/flare.png");
    private static final RenderType GLOW = RenderType.eyes(TEXTURE);
    private static final float CORE = 0.42F;
    private static final float HALO = 2.6F;

    public FlareRenderer(Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    public ResourceLocation getTextureLocation(FlareEntity flare) {
        return TEXTURE;
    }

    public void render(FlareEntity flare, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float b = flare.brightness(partialTick);
        Minecraft mc = Minecraft.getInstance();
        if (!(b <= 0.0F) && mc.level != null) {
            float t = flare.tickCount + partialTick + flare.getId() * 7.3F;
            float flicker = 0.86F + 0.09F * Mth.sin(t * 2.7F) + 0.05F * Mth.sin(t * 7.9F);
            float night = Mth.clamp((1.0F - mc.level.getSkyDarken(partialTick)) / 0.75F, 0.0F, 1.0F);
            double far = Math.sqrt(this.entityRenderDispatcher.distanceToSqr(flare));
            float least = (float)far * 0.0045F;
            pose.pushPose();
            pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
            Matrix4f m = pose.last().pose();
            VertexConsumer vc = buffers.getBuffer(GLOW);
            float halo = Math.max(2.6F * (0.55F + 0.45F * night), least * 3.0F) * flicker * (0.6F + 0.4F * b);
            quad(vc, m, halo, 0.5F, 1.0F, Math.round(255.0F * b * (0.4F + 0.6F * night)));
            float core = Math.max(0.42F, least) * (0.92F + 0.16F * flicker) * (0.5F + 0.5F * b);
            quad(vc, m, core, 0.0F, 0.5F, Math.round(255.0F * b));
            quad(vc, m, core * 0.55F, 0.0F, 0.5F, Math.round(255.0F * b));
            pose.popPose();
        }
    }

    private static void quad(VertexConsumer vc, Matrix4f m, float r, float u0, float u1, int c) {
        vertex(vc, m, -r, -r, u0, 1.0F, c);
        vertex(vc, m, r, -r, u1, 1.0F, c);
        vertex(vc, m, r, r, u1, 0.0F, c);
        vertex(vc, m, -r, r, u0, 0.0F, c);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, float x, float y, float u, float v, int c) {
        vc.addVertex(m, x, y, 0.0F).setColor(c, c, c, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(0.0F, 1.0F, 0.0F);
    }

    static void tick(FlareEntity flare) {
        if (flare.burning()) {
            SmokeTrails.feed(flare, SmokeTrails.Style.FLARE, 0, 0.0, 0.0, 0.0, 0.3, 0.0, 0.7 * flare.brightness(0.0F) + 0.15);
            RandomSource random = flare.level().random;
            if (random.nextFloat() < 0.3F) {
                flare.level()
                    .addParticle(
                        ParticleTypes.FIREWORK,
                        flare.getX(),
                        flare.getY(),
                        flare.getZ(),
                        (random.nextFloat() - 0.5) * 0.08,
                        -0.04 - random.nextFloat() * 0.06,
                        (random.nextFloat() - 0.5) * 0.08
                    );
            }
        }
    }
}
