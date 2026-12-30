package com.fullfud.fullfud.client.particle;

import com.fullfud.fullfud.common.entity.Shahed238DroneEntity;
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
public final class Shahed238ClientVfx {
   private static final Map<UUID, Shahed238DroneEntity> TRACKED_DRONES = new ConcurrentHashMap<>();
   private static final Map<UUID, Vec3> LAST_RENDER_ANCHORS = new ConcurrentHashMap<>();
   private static final Map<UUID, Vec3> LAST_POSITIONS = new ConcurrentHashMap<>();
   private static final Map<UUID, Vec3> LAST_NOZZLE_ANCHORS = new ConcurrentHashMap<>();
   private static final double NOZZLE_REAR_OFFSET = 2.1875;
   private static final double NOZZLE_DOWN_OFFSET = 0.15625;
   private static final Set<UUID> KNOWN_LEFT_BROKEN = new HashSet<>();
   private static final Set<UUID> KNOWN_RIGHT_BROKEN = new HashSet<>();

   public static Vec3 computeWingAnchor(Shahed238DroneEntity drone, float partialTick, boolean isLeft) {
      return computeWingRoot(drone, partialTick, isLeft);
   }

   public static Vec3 computeWingRoot(Shahed238DroneEntity drone, float partialTick, boolean isLeft) {
      return drone == null
         ? Vec3.ZERO
         : ShahedDamageVfx.pose(drone, partialTick).point(isLeft ? RotatingSmokeEmitter.LEFT_ROOT : RotatingSmokeEmitter.RIGHT_ROOT);
   }

   public static Vec3 computeWingDebrisAnchor(Shahed238DroneEntity drone, float partialTick, boolean isLeft) {
      return drone == null
         ? Vec3.ZERO
         : ShahedDamageVfx.pose(drone, partialTick).point(isLeft ? new Vec3(-0.8125, 0.125, 0.5) : new Vec3(0.8125, 0.125, 0.5));
   }

   private Shahed238ClientVfx() {
   }

   public static Vec3 computeNozzleAnchor(Shahed238DroneEntity drone, float partialTick) {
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
         return dronePos.subtract(forward.scale(2.1875)).add(rolledDown.scale(0.15625));
      }
   }

   public static Vec3 computeNozzleAnchor(Shahed238DroneEntity drone) {
      return computeNozzleAnchor(drone, 1.0F);
   }

   public static void track(Shahed238DroneEntity drone) {
      if (drone != null && drone.isAlive() && !drone.isRemoved()) {
         TRACKED_DRONES.put(drone.getUUID(), drone);
      }
   }

   public static void tick(Shahed238DroneEntity drone) {
      if (drone != null && drone.isAlive() && !drone.isRemoved() && !drone.isOnLauncher()) {
         track(drone);
      } else {
         if (drone != null) {
            remove(drone.getUUID());
         }
      }
   }

   public static void emitExhaust(UUID id, Vec3 currAnchor, Vec3 forward, float speed) {
      if (id != null && currAnchor != null && forward != null) {
         Vec3 prevAnchor = LAST_RENDER_ANCHORS.get(id);
         LAST_RENDER_ANCHORS.put(id, currAnchor);
         if (prevAnchor != null) {
            double dist = prevAnchor.distanceTo(currAnchor);
            if (!(dist > 64.0) && !(dist < 0.005)) {
               DroneParticleManager.spawnShahed238JetExhaust(prevAnchor, currAnchor, forward, speed);
            }
         }
      }
   }

   public static void renderFrame(float partialTick) {
      renderFrame(partialTick, null);
   }

   public static void renderFrame(float partialTick, @Nullable Set<UUID> outProcessedIds) {
      if (!TRACKED_DRONES.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc != null && mc.level != null) {
            Iterator<Entry<UUID, Shahed238DroneEntity>> it = TRACKED_DRONES.entrySet().iterator();

            while (it.hasNext()) {
               Entry<UUID, Shahed238DroneEntity> entry = it.next();
               UUID id = entry.getKey();
               Shahed238DroneEntity drone = entry.getValue();
               if (drone == null || !drone.isAlive() || drone.isRemoved() || drone.level() != mc.level) {
                  it.remove();
               } else if (!mc.level.hasChunkAt(drone.blockPosition())) {
                  it.remove();
               } else if (drone.isOnLauncher()) {
                  LAST_RENDER_ANCHORS.remove(id);
               } else {
                  Vec3 currAnchor = computeNozzleAnchor(drone, partialTick);
                  float yaw = Mth.rotLerp(partialTick, drone.yRotO, drone.getYRot());
                  float pitch = Mth.rotLerp(partialTick, drone.xRotO, drone.getXRot());
                  Vec3 forward = Vec3.directionFromRotation(pitch, yaw).normalize();
                  float speed = drone.isTestHover() ? 2.5F : (float)drone.getDeltaMovement().length();
                  emitExhaust(id, currAnchor, forward, speed);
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
         LAST_POSITIONS.remove(id);
         LAST_NOZZLE_ANCHORS.remove(id);
         KNOWN_LEFT_BROKEN.remove(id);
         KNOWN_RIGHT_BROKEN.remove(id);
      }
   }

   public static void forget(UUID id) {
      ShahedDamageVfx.remove(id);
      remove(id);
      if (id != null) {
         LAST_RENDER_ANCHORS.remove(id);
      }
   }

   public static void clear() {
      TRACKED_DRONES.clear();
      LAST_RENDER_ANCHORS.clear();
      LAST_POSITIONS.clear();
      LAST_NOZZLE_ANCHORS.clear();
   }
}
