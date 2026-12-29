package com.raiiiden.ragdollifiedpr.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class DragArmPose {
    private static final float BLEND_TICKS = 8.0F;
    private static final double SHOULDER_HEIGHT = 1.35;
    private static final float ARM_SPREAD = 0.16F;
    private static final float MIN_ARM_PITCH = -1.92F;
    private static final float MAX_ARM_PITCH = -0.42F;
    private static final float MAX_ARM_YAW = 0.8F;
    private static final float ARM_ROLL = 0.14F;
    private static final float GRIP_X = 0.74F;
    private static final float GRIP_Y = -0.34F;
    private static final float GRIP_Z = -0.9F;
    private static final float VANILLA_ARM_X = 0.64F;
    private static final float VANILLA_ARM_Y = -0.6F;
    private static final float VANILLA_ARM_Z = -0.72F;
    private static final float VANILLA_ARM_SPLAY = 45.0F;
    private static final Map<UUID, DragArmPose.Grab> GRABS = new HashMap<>();
    private static boolean renderingFirstPerson;

    private DragArmPose() {
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            GRABS.clear();
        } else {
            float step = 0.125F;

            for (Player player : mc.level.players()) {
                Vec3 grip = DragDriver.gripOf(player.getUUID());
                if (grip != null) {
                    DragArmPose.Grab current = GRABS.get(player.getUUID());
                    float blend = current == null ? step : Math.min(1.0F, current.blend() + step);
                    GRABS.put(player.getUUID(), new DragArmPose.Grab(blend, current == null ? 0.0F : current.blend(), grip));
                }
            }

            Iterator<Entry<UUID, DragArmPose.Grab>> it = GRABS.entrySet().iterator();

            while (it.hasNext()) {
                Entry<UUID, DragArmPose.Grab> entry = it.next();
                DragArmPose.Grab grab = entry.getValue();
                if (grab.grip() == null || DragDriver.gripOf(entry.getKey()) == null) {
                    float decayed = grab.blend() - step;
                    if (decayed <= 0.0F) {
                        it.remove();
                    } else {
                        entry.setValue(new DragArmPose.Grab(decayed, grab.blend(), null));
                    }
                }
            }
        }
    }

    public static void clear() {
        GRABS.clear();
    }

    public static void applyThirdPerson(HumanoidModel<?> model, LivingEntity entity) {
        if (!renderingFirstPerson && !GRABS.isEmpty() && entity instanceof Player player) {
            DragArmPose.Grab grab = GRABS.get(player.getUUID());
            if (grab != null) {
                float blend = grab.blend();
                Vec3 target = grab.grip() != null ? grab.grip() : restingGrip(player);
                double dx = target.x - player.getX();
                double dz = target.z - player.getZ();
                double horizontal = Math.sqrt(dx * dx + dz * dz);
                double dy = player.getY() + 1.35 - target.y;
                float pitch = Mth.clamp((float)(Math.atan2(dy, horizontal) - (Math.PI / 2)), -1.92F, -0.42F);
                float bodyYaw = (float)Math.toRadians(Mth.wrapDegrees(player.yBodyRot));
                float targetYaw = (float)Math.atan2(-dx, dz);
                float yaw = Mth.clamp(wrapRadians(targetYaw - bodyYaw), -0.8F, 0.8F);
                blendArm(model.rightArm, pitch, yaw - 0.16F, 0.14F, blend);
                blendArm(model.leftArm, pitch, yaw + 0.16F, -0.14F, blend);
            }
        }
    }

    private static Vec3 restingGrip(Player player) {
        float yaw = (float)Math.toRadians(player.yBodyRot);
        return player.position().add(-Math.sin(yaw) * 0.8, DragDriver.holdHeight(), Math.cos(yaw) * 0.8);
    }

    private static float wrapRadians(float angle) {
        float wrapped = angle % (float) (Math.PI * 2);
        if (wrapped >= (float) Math.PI) {
            wrapped -= (float) (Math.PI * 2);
        }

        if (wrapped < (float) -Math.PI) {
            wrapped += (float) (Math.PI * 2);
        }

        return wrapped;
    }

    private static void blendArm(ModelPart arm, float pitch, float yaw, float roll, float blend) {
        arm.xRot = Mth.lerp(blend, arm.xRot, pitch);
        arm.yRot = Mth.lerp(blend, arm.yRot, yaw);
        arm.zRot = Mth.lerp(blend, arm.zRot, roll);
    }

    public static boolean renderFirstPerson(PoseStack poseStack, MultiBufferSource buffer, LocalPlayer player, int light, float partialTick) {
        if (player != null && !GRABS.isEmpty()) {
            DragArmPose.Grab grab = GRABS.get(player.getUUID());
            if (grab != null && !(grab.blend() <= 0.0F)) {
                if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer) {
                    float raw = Mth.clamp(Mth.lerp(partialTick, grab.previousBlend(), grab.blend()), 0.0F, 1.0F);
                    float blend = raw * raw * (3.0F - 2.0F * raw);
                    renderingFirstPerson = true;

                    try {
                        renderGripArm(poseStack, buffer, light, player, renderer, HumanoidArm.RIGHT, blend);
                        renderGripArm(poseStack, buffer, light, player, renderer, HumanoidArm.LEFT, blend);
                    } finally {
                        renderingFirstPerson = false;
                    }

                    return true;
                } else {
                    return false;
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private static void renderGripArm(
        PoseStack poseStack, MultiBufferSource buffer, int light, LocalPlayer player, PlayerRenderer renderer, HumanoidArm arm, float blend
    ) {
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        poseStack.pushPose();
        poseStack.translate(side * Mth.lerp(blend, 0.64F, 0.74F), Mth.lerp(blend, -0.6F, -0.34F), Mth.lerp(blend, -0.72F, -0.9F));
        poseStack.mulPose(Axis.YP.rotationDegrees(side * 45.0F));
        poseStack.translate(side * -1.0F, 3.6F, 3.5F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * 120.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(200.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(side * -135.0F));
        poseStack.translate(side * 5.6F, 0.0F, 0.0F);
        if (arm == HumanoidArm.RIGHT) {
            renderer.renderRightHand(poseStack, buffer, light, player);
        } else {
            renderer.renderLeftHand(poseStack, buffer, light, player);
        }

        poseStack.popPose();
    }

    private record Grab(float blend, float previousBlend, Vec3 grip) {
    }
}
