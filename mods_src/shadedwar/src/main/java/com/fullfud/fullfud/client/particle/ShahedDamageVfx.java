package com.fullfud.fullfud.client.particle;

import com.fullfud.fullfud.client.vfx.VfxRenderPipeline;
import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class ShahedDamageVfx {
   private static final Map<UUID, RotatingSmokeEmitter> EMITTERS = new HashMap<>();

   private ShahedDamageVfx() {
   }

   public static RotatingSmokeEmitter.Pose pose(ShahedDroneEntity drone, float partialTick) {
      return new RotatingSmokeEmitter.Pose(
         new Vec3(
            Mth.lerp(partialTick, drone.xo, drone.getX()),
            Mth.lerp(partialTick, drone.yo, drone.getY()),
            Mth.lerp(partialTick, drone.zo, drone.getZ())
         ),
         Mth.rotLerp(partialTick, drone.yRotO, drone.getYRot()),
         drone.getVisualPitch(partialTick),
         drone.getVisualRoll(partialTick)
      );
   }

   public static void renderFrame(ShahedDroneEntity drone, float partialTick) {
      emit(drone, pose(drone, partialTick), (double)drone.level().getGameTime() + partialTick);
   }

   public static void emit(ShahedDroneEntity drone, RotatingSmokeEmitter.Pose pose, double time) {
      if (!VfxRenderPipeline.isShaderShadowPass()) {
         int mask = (drone.isFuselageBurning() ? 1 : 0) | (drone.isLeftWingBroken() ? 2 : 0) | (drone.isRightWingBroken() ? 4 : 0);
         if (mask != 0 && !drone.isOnLauncher()) {
            RotatingSmokeEmitter emitter = EMITTERS.computeIfAbsent(drone.getUUID(), id -> new RotatingSmokeEmitter());

            for (RotatingSmokeEmitter.Emission sample : emitter.sample(pose, time, mask, drone.isCriticalSpin(), drone.getDeltaMovement())) {
               DroneParticleManager.spawnDamageFireAndSmokeWithVelocity(sample.position(), sample.velocity(), sample.intense());
            }
         } else {
            EMITTERS.remove(drone.getUUID());
         }
      }
   }

   public static void prune(double time) {
      EMITTERS.values().removeIf(emitter -> time < emitter.lastTime() || time - emitter.lastTime() > 40.0);
   }

   public static void remove(UUID id) {
      EMITTERS.remove(id);
   }

   public static void clear() {
      EMITTERS.clear();
   }
}
