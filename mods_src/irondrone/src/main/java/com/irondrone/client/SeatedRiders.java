package com.irondrone.client;


import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import com.irondrone.entity.GroundVehicle;
import com.irondrone.entity.Su24mEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.client.event.RenderPlayerEvent.Pre;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

public final class SeatedRiders {
    private static final float NECK = 80.0F;
    private static final float JET_CREW_SCALE = 0.58F;
    private static boolean inWorld;
    private static Player turned;
    private static float bodyRot;
    private static float bodyRotO;
    private static float headRot;
    private static float headRotO;

    private SeatedRiders() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == Stage.AFTER_SKY) {
                inWorld = true;
            } else if (event.getStage() == Stage.AFTER_ENTITIES) {
                inWorld = false;
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, SeatedRiders::seat);
        NeoForge.EVENT_BUS.addListener((RenderPlayerEvent.Post event) -> {
            Player player = event.getEntity();
            if (turned == player) {
                player.yBodyRot = bodyRot;
                player.yBodyRotO = bodyRotO;
                player.yHeadRot = headRot;
                player.yHeadRotO = headRotO;
                event.getPoseStack().popPose();
                turned = null;
            }
        });
    }

    private static void seat(Pre event) {
        Player player = event.getEntity();
        boolean inWorld = SeatedRiders.inWorld || ShaderPacks.inShadowPass();
        if (inWorld && player.getVehicle() instanceof Su24mEntity jet) {
            seatInJet(event, player, jet);
        } else if (inWorld && player.getVehicle() instanceof GroundVehicle vehicle) {
            GroundVehicle.SeenSeat seat = vehicle.seenSeat(player);
            if (seat == null) {
                event.setCanceled(true);
            } else {
                Vec3 hip = vehicle.onHull(seat.hip().x, seat.hip().y, seat.hip().z);
                Vec3 carried = vehicle.getPassengerRidingPosition(player).subtract(vehicle.position()).add(0.0, 0.15, 0.0);
                Vec3 shift = hip.subtract(carried);
                PoseStack pose = event.getPoseStack();
                pose.pushPose();
                pose.translate(shift.x, shift.y, shift.z);
                double up = 0.15 + player.getVehicleAttachmentPoint(vehicle).y;
                pose.translate(0.0, up, 0.0);
                pose.mulPose(tilt(vehicle));
                if (seat.scale() != 1.0F) {
                    pose.scale(seat.scale(), seat.scale(), seat.scale());
                }

                pose.translate(0.0, -up, 0.0);
                float pt = event.getPartialTick();
                float facing = Mth.rotLerp(pt, vehicle.yRotO, vehicle.getYRot()) + seat.turn();
                float neck = Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(pt, player.yHeadRotO, player.yHeadRot) - facing), -80.0F, 80.0F);
                turned = player;
                bodyRot = player.yBodyRot;
                bodyRotO = player.yBodyRotO;
                headRot = player.yHeadRot;
                headRotO = player.yHeadRotO;
                player.yBodyRot = player.yBodyRotO = facing;
                player.yHeadRot = player.yHeadRotO = facing + neck;
            }
        }
    }

    private static void seatInJet(Pre event, Player player, Su24mEntity jet) {
        if (jet.isWreck()) {
            event.setCanceled(true);
        } else {
            float pt = event.getPartialTick();
            int seat = 0;

            for (Entity e : jet.getPassengers()) {
                if (e == player) {
                    break;
                }

                if (e instanceof Player) {
                    seat++;
                }
            }

            Vec3[] axes = jetAxes(jet, pt);
            Vec3[] hips = jet.airframe().hips();
            double axis = jet.airframe().centerY();
            Vec3 local = hips[Math.min(seat, hips.length - 1)];
            Vec3 hip = jet.getPosition(pt).add(0.0, axis, 0.0).add(axes[0].scale(local.x)).add(axes[1].scale(local.y - axis)).add(axes[2].scale(local.z));
            double up = 0.15 + player.getVehicleAttachmentPoint(jet).y;
            Vec3 shift = hip.subtract(player.getPosition(pt).add(0.0, up, 0.0));
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            pose.translate(shift.x, shift.y, shift.z);
            float facing = Mth.rotLerp(pt, jet.yRotO, jet.getYRot());
            pose.translate(0.0, up, 0.0);
            pose.mulPose(tilt(axes, facing));
            pose.scale(0.58F, 0.58F, 0.58F);
            pose.translate(0.0, -up, 0.0);
            float neck = Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(pt, player.yHeadRotO, player.yHeadRot) - facing), -80.0F, 80.0F);
            turned = player;
            bodyRot = player.yBodyRot;
            bodyRotO = player.yBodyRotO;
            headRot = player.yHeadRot;
            headRotO = player.yHeadRotO;
            player.yBodyRot = player.yBodyRotO = facing;
            player.yHeadRot = player.yHeadRotO = facing + neck;
        }
    }

    private static Vec3[] jetAxes(Su24mEntity jet, float pt) {
        float yawDeg = Mth.rotLerp(pt, jet.yRotO, jet.getYRot());
        float yaw = yawDeg * (float) (Math.PI / 180.0);
        float bank = Mth.lerp(pt, jet.rollShownO, jet.rollShown) * (float) (Math.PI / 180.0);
        Vec3 fwd = Vec3.directionFromRotation(Mth.lerp(pt, jet.xRotO, jet.getXRot()), yawDeg);
        Vec3 right0 = new Vec3(-Mth.cos(yaw), 0.0, -Mth.sin(yaw));
        Vec3 up0 = right0.cross(fwd);
        Vec3 right = right0.scale(Mth.cos(bank)).subtract(up0.scale(Mth.sin(bank)));
        Vec3 upward = up0.scale(Mth.cos(bank)).add(right0.scale(Mth.sin(bank)));
        return new Vec3[]{right, upward, fwd};
    }

    private static Quaternionf tilt(GroundVehicle vehicle) {
        Vec3 o = vehicle.onHull(0.0, 0.0, 0.0);
        Vec3[] tilted = new Vec3[]{
            vehicle.onHull(1.0, 0.0, 0.0).subtract(o), vehicle.onHull(0.0, 1.0, 0.0).subtract(o), vehicle.onHull(0.0, 0.0, 1.0).subtract(o)
        };
        return tilt(tilted, vehicle.getYRot());
    }

    private static Quaternionf tilt(Vec3[] tilted, float yaw) {
        Vec3 forward = Vec3.directionFromRotation(0.0F, yaw);
        Vec3[] level = new Vec3[]{new Vec3(-forward.z, 0.0, forward.x), new Vec3(0.0, 1.0, 0.0), forward};
        Matrix3f m = new Matrix3f();

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                double sum = 0.0;

                for (int k = 0; k < 3; k++) {
                    sum += axis(tilted[k], row) * axis(level[k], column);
                }

                m.set(column, row, (float)sum);
            }
        }

        return new Quaternionf().setFromNormalized(m);
    }

    private static double axis(Vec3 v, int i) {
        return i == 0 ? v.x : (i == 1 ? v.y : v.z);
    }
}
