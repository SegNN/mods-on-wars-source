package com.irondrone.client;

import com.irondrone.entity.SirenEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class SirenOutline {
    private static final AABB BOX = new AABB(-0.44, 0.0, -0.5, 0.44, 1.13, 0.5).inflate(0.002);

    private SirenOutline() {
    }

    static void draw(Entity target, Camera camera, PoseStack pose, MultiBufferSource buffers) {
        if (target instanceof SirenEntity siren) {
            Vec3 cam = camera.getPosition();
            pose.pushPose();
            pose.translate(siren.getX() - cam.x, siren.getY() - cam.y, siren.getZ() - cam.z);
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - siren.getYRot()));
            LevelRenderer.renderLineBox(pose, buffers.getBuffer(RenderType.lines()), BOX, 0.0F, 0.0F, 0.0F, 0.4F);
            pose.popPose();
        }
    }
}
