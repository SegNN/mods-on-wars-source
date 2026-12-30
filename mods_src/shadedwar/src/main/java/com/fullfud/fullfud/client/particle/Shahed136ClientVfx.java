package com.fullfud.fullfud.client.particle;

import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class Shahed136ClientVfx {
   private static final Map<UUID, ShahedDroneEntity> TRACKED_DRONES = new ConcurrentHashMap<>();
   private static final double EXHAUST_REAR_OFFSET = 1.75;
   private static final double EXHAUST_DOWN_OFFSET = 0.125;
   private static final Set<UUID> KNOWN_LEFT_BROKEN = new HashSet<>();
   private static final Set<UUID> KNOWN_RIGHT_BROKEN = new HashSet<>();
   private static final Map<UUID, Vec3> LAST_BOOSTER_ANCHORS = new ConcurrentHashMap<>();
   private static final Set<UUID> LAUNCH_CLOUDS = ConcurrentHashMap.newKeySet();

   public static Vec3 computeWingAnchor(ShahedDroneEntity drone, float partialTick, boolean isLeft) {
      return computeWingRoot(drone, partialTick, isLeft);
   }

   public static Vec3 computeWingRoot(ShahedDroneEntity drone, float partialTick, boolean isLeft) {
      return drone == null
         ? Vec3.ZERO
         : ShahedDamageVfx.pose(drone, partialTick).point(isLeft ? RotatingSmokeEmitter.LEFT_ROOT : RotatingSmokeEmitter.RIGHT_ROOT);
   }

   public static Vec3 computeWingDebrisAnchor(ShahedDroneEntity drone, float partialTick, boolean isLeft) {
      return drone == null
         ? Vec3.ZERO
         : ShahedDamageVfx.pose(drone, partialTick).point(isLeft ? new Vec3(-0.8125, 0.125, 0.5) : new Vec3(0.8125, 0.125, 0.5));
   }

   private Shahed136ClientVfx() {
   }

   public static Vec3 computeNozzleAnchor(ShahedDroneEntity drone, float partialTick) {
      if (drone == null) {
         return Vec3.ZERO;
      } else {
         float yaw = drone.isOnLauncher() ? drone.getYRot() : Mth.rotLerp(partialTick, drone.yRotO, drone.getYRot());
         float pitch = drone.isOnLauncher() ? drone.getXRot() : Mth.rotLerp(partialTick, drone.xRotO, drone.getXRot());
         float roll = drone.isOnLauncher() ? 0.0F : drone.getVisualRoll(partialTick);
         double posX = Mth.lerp(partialTick, drone.xo, drone.getX());
         double posY = Mth.lerp(partialTick, drone.yo, drone.getY());
         double posZ = Mth.lerp(partialTick, drone.zo, drone.getZ());
         Vec3 dronePos = new Vec3(posX, posY, posZ);
         Vec3 forward = Vec3.directionFromRotation(pitch, yaw).normalize();
         Vec3 localUp = Vec3.directionFromRotation(pitch - 90.0F, yaw).normalize();
         Vec3 localRight = forward.cross(localUp).normalize();
         double rollRad = Math.toRadians(roll);
         double cosRoll = Math.cos(rollRad);
         double sinRoll = Math.sin(rollRad);
         Vec3 rolledUp = localUp.scale(cosRoll).add(localRight.scale(sinRoll));
         Vec3 rolledDown = rolledUp.scale(-1.0);
         return dronePos.subtract(forward.scale(1.75)).add(rolledDown.scale(0.125));
      }
   }

   public static Vec3 computeNozzleAnchor(ShahedDroneEntity drone) {
      return computeNozzleAnchor(drone, 1.0F);
   }

   public static void track(ShahedDroneEntity drone) {
      if (drone != null && drone.isAlive() && !drone.isRemoved()) {
         TRACKED_DRONES.put(drone.getUUID(), drone);
      }
   }

   public static void tick(ShahedDroneEntity drone) {
      if (drone != null && drone.isAlive() && !drone.isRemoved() && !drone.isOnLauncher()) {
         track(drone);
      } else {
         if (drone != null) {
            remove(drone.getUUID());
         }
      }
   }

   public static void boosterPlume(ShahedDroneEntity drone) {
      Minecraft mc = Minecraft.getInstance();
      UUID id = drone.getUUID();
      if (mc.level != null && drone.isBoosterBurning()) {
         Vec3 nozzle = computeNozzleAnchor(drone, 1.0F);
         Vec3 forward = Vec3.directionFromRotation(drone.getXRot(), drone.getYRot());
         if (LAUNCH_CLOUDS.add(id)) {
            DroneParticleManager.spawnShahedBoosterIgnition(nozzle, forward);
         }

         Vec3 previous = LAST_BOOSTER_ANCHORS.getOrDefault(id, nozzle);
         LAST_BOOSTER_ANCHORS.put(id, nozzle);
         DroneParticleManager.spawnShahedBoosterPlume(previous, nozzle, forward, 1.0F);
      } else {
         LAST_BOOSTER_ANCHORS.remove(id);
      }
   }

   public static void renderFrame(float partialTick) {
      renderFrame(partialTick, null);
   }

   public static void renderFrame(float partialTick, @Nullable Set<UUID> outProcessedIds) {
      if (!TRACKED_DRONES.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc != null && mc.level != null) {
            Iterator<Entry<UUID, ShahedDroneEntity>> it = TRACKED_DRONES.entrySet().iterator();

            while (it.hasNext()) {
               Entry<UUID, ShahedDroneEntity> entry = it.next();
               UUID id = entry.getKey();
               ShahedDroneEntity drone = entry.getValue();
               if (drone == null || !drone.isAlive() || drone.isRemoved() || drone.level() != mc.level) {
                  it.remove();
               } else if (!mc.level.hasChunkAt(drone.blockPosition())) {
                  it.remove();
               } else if (!drone.isOnLauncher()) {
                  if (drone.isLeftWingBroken() && KNOWN_LEFT_BROKEN.add(id)) {
                     Vec3 wingPos = computeWingDebrisAnchor(drone, partialTick, true);
                     DroneParticleManager.spawnWingBreakDebris(wingPos, drone.getDeltaMovement(), true);
                  }

                  if (drone.isRightWingBroken() && KNOWN_RIGHT_BROKEN.add(id)) {
                     Vec3 wingPos = computeWingDebrisAnchor(drone, partialTick, false);
                     DroneParticleManager.spawnWingBreakDebris(wingPos, drone.getDeltaMovement(), false);
                  }

                  ShahedDamageVfx.renderFrame(drone, partialTick);
                  if (outProcessedIds != null) {
                     outProcessedIds.add(id);
                  }
               }
            }
         }
      }
   }

   public static void remove(UUID id) {
      if (id != null) {
         TRACKED_DRONES.remove(id);
         LAST_BOOSTER_ANCHORS.remove(id);
         LAUNCH_CLOUDS.remove(id);
         KNOWN_LEFT_BROKEN.remove(id);
         KNOWN_RIGHT_BROKEN.remove(id);
      }
   }

   public static void forget(UUID id) {
      ShahedDamageVfx.remove(id);
      remove(id);
   }
}
