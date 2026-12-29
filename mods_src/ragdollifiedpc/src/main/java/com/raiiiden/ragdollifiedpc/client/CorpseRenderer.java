package com.raiiiden.ragdollifiedpc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.raiiiden.ragdollified.RagdollPart;
import com.raiiiden.ragdollified.RagdollTransform;
import com.raiiiden.ragdollified.api.RagdollRenderApi;
import com.raiiiden.ragdollifiedpc.entity.CorpseEntity;
import java.util.UUID;
import javax.vecmath.AxisAngle4f;
import javax.vecmath.Quat4f;
import javax.vecmath.Vector3f;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public class CorpseRenderer extends EntityRenderer<CorpseEntity> {
    private static final float GROUND_LIFT = 0.2F;

    public CorpseRenderer(Context context) {
        super(context);
    }

    public void render(CorpseEntity corpse, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (corpse.isPosed()) {
            RagdollTransform[] pose = corpse.getCorpsePose();
            boolean usesFallbackPose = pose == null;
            if (usesFallbackPose) {
                pose = buildDefaultPose();
            }

            UUID owner = corpse.getOwnerUUID();
            ItemStack helmet = corpse.getArmor("Helmet");
            ItemStack chest = corpse.getArmor("Chest");
            ItemStack legs = corpse.getArmor("Legs");
            ItemStack boots = corpse.getArmor("Boots");
            poseStack.pushPose();
            if (usesFallbackPose) {
                poseStack.translate(0.0, 0.2F, 0.0);
            }

            RagdollRenderApi.renderPlayerBody(
                poseStack, buffer, packedLight, pose, owner, helmet, chest, legs, boots, corpse.getUUID(), corpse.getWornCurios()
            );
            poseStack.popPose();
            super.render(corpse, entityYaw, partialTick, poseStack, buffer, packedLight);
        }
    }

    private static RagdollTransform[] buildDefaultPose() {
        Quat4f lie = new Quat4f();
        lie.set(new AxisAngle4f(1.0F, 0.0F, 0.0F, (float) (-Math.PI / 2)));
        RagdollTransform[] p = new RagdollTransform[10];
        p[RagdollPart.TORSO.index] = lyingPart(RagdollPart.TORSO.index, 0.0F, 0.0F, 0.0F, lie);
        p[RagdollPart.HEAD.index] = lyingPart(RagdollPart.HEAD.index, 0.0F, 0.55F, 0.0F, lie);
        p[RagdollPart.LEFT_ARM.index] = lyingPart(RagdollPart.LEFT_ARM.index, -0.35F, -0.13F, 0.0F, lie);
        p[RagdollPart.RIGHT_ARM.index] = lyingPart(RagdollPart.RIGHT_ARM.index, 0.35F, -0.13F, 0.0F, lie);
        p[RagdollPart.LEFT_LEG.index] = lyingPart(RagdollPart.LEFT_LEG.index, -0.1F, -0.75F, 0.0F, lie);
        p[RagdollPart.RIGHT_LEG.index] = lyingPart(RagdollPart.RIGHT_LEG.index, 0.1F, -0.75F, 0.0F, lie);
        return p;
    }

    private static RagdollTransform lyingPart(int index, float x, float y, float z, Quat4f lie) {
        return new RagdollTransform(index, rotate(lie, x, y, z), new Quat4f(lie));
    }

    private static Vector3f rotate(Quat4f q, float x, float y, float z) {
        float ux = q.x;
        float uy = q.y;
        float uz = q.z;
        float w = q.w;
        float tx = 2.0F * (uy * z - uz * y);
        float ty = 2.0F * (uz * x - ux * z);
        float tz = 2.0F * (ux * y - uy * x);
        float rx = x + w * tx + (uy * tz - uz * ty);
        float ry = y + w * ty + (uz * tx - ux * tz);
        float rz = z + w * tz + (ux * ty - uy * tx);
        return new Vector3f(rx, ry, rz);
    }

    public ResourceLocation getTextureLocation(CorpseEntity entity) {
        return DefaultPlayerSkin.getDefaultSkin();
    }
}
