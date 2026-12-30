package com.fullfud.fullfud.core;

import com.fullfud.fullfud.client.QmpManpadClientCompat;
import com.fullfud.fullfud.client.ShahedClientHandler;
import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import com.fullfud.fullfud.core.network.FullfudNetwork;
import com.fullfud.fullfud.core.network.packet.QmpManpadStatePacket;
import com.fullfud.fullfud.mixin.compat.MtsWorldAccessor;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;
import mcinterface1201.WrapperEntity;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.blocks.components.ABlockBase.Axis;
import minecrafttransportsimulator.entities.instances.EntityBullet;
import minecrafttransportsimulator.entities.instances.EntityPlayerGun;
import minecrafttransportsimulator.entities.instances.PartGun;
import minecrafttransportsimulator.entities.instances.EntityBullet.HitType;
import minecrafttransportsimulator.jsondefs.JSONBullet;
import minecrafttransportsimulator.jsondefs.JSONPart;
import minecrafttransportsimulator.mcinterface.IWrapperEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;

public final class QmpManpadCompat {
   private static final double FUSE_RADIUS = 2.5;
   private static final Map<EntityBullet, UUID> LOCKS = Collections.synchronizedMap(new WeakHashMap<>());
   private static final Map<EntityBullet, Vec3> AIMS = Collections.synchronizedMap(new WeakHashMap<>());
   private static final Map<EntityBullet, Boolean> IMPACT_SENT = Collections.synchronizedMap(new WeakHashMap<>());

   private QmpManpadCompat() {
   }

   public static void updateLauncherLock(PartGun gun, IWrapperEntity controller) {
      if (QmpManpadAmmo.isLauncher(((JSONPart)gun.definition).packID, ((JSONPart)gun.definition).systemName)
         && gun.engineTarget == null
         && gun.entityTarget == null
         && controller != null
         && gun.lastLoadedBullet != null
         && MtsVehicleAccess.loadedBulletCount(gun) > 0) {
         Level level = level(gun.world);
         if (level != null) {
            boolean handheld = gun.entityOn instanceof EntityPlayerGun;
            Vec3 origin = vec(handheld ? controller.getEyePosition() : gun.position);
            Vec3 forward = vec(handheld ? controller.getLineOfSight(1.0) : new Point3D(0.0, 0.0, 1.0).rotate(gun.orientation));
            ShahedDroneEntity target = findTarget(level, origin, forward, ((JSONPart)gun.definition).gun.lockRange, ((JSONPart)gun.definition).gun.lockMaxAngle);
            if (target != null) {
               gun.entityTarget = WrapperEntity.getWrapperFor(target);
            }
         }
      }
   }

   public static Point3D guideMissile(EntityBullet bullet, Point3D original, IWrapperEntity nativeTarget) {
      if (supported(bullet) && bullet.lastHit == null) {
         Level level = level(bullet.world);
         if (level == null) {
            return original;
         } else {
            if (level.isClientSide()) {
               Vec3 authoritative = (Vec3)DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> () -> QmpManpadClientCompat.authoritativeAim(level, bullet));
               if (authoritative != null) {
                  return point(authoritative);
               }
            }

            UUID id = LOCKS.get(bullet);
            if (id == null && nativeTarget != null) {
               id = nativeTarget.getID();
            }

            ShahedDroneEntity target = id == null ? null : findById(level, id);
            if (target != null) {
               LOCKS.put(bullet, target.getUUID());
               double speed = Math.max(bullet.motion.length(), ((JSONBullet)bullet.definition).bullet.maxVelocity / 20.0 * 0.75);
               Vec3 aim = QmpManpadMath.intercept(vec(bullet.position), target.getBoundingBox().getCenter(), target.getDeltaMovement(), speed);
               AIMS.put(bullet, aim);
               return point(aim);
            } else if (LOCKS.remove(bullet) != null) {
               AIMS.remove(bullet);
               return null;
            } else {
               return original;
            }
         }
      } else {
         return original;
      }
   }

   public static void checkMissiles(ServerLevel level) {
      WrapperWorld world = WrapperWorld.getWrapperFor(level);
      if (world != null) {
         for (EntityBullet bullet : world.getEntitiesOfType(EntityBullet.class)) {
            if (supported(bullet)) {
               if (bullet.lastHit == null) {
                  Vec3 start = vec(bullet.prevPosition);
                  Vec3 end = vec(bullet.position);
                  AABB swept = new AABB(start, end).inflate(34.5);
                  ShahedDroneEntity hitDrone = null;
                  Vec3 hitPos = null;
                  double closest = Double.MAX_VALUE;

                  for (ShahedDroneEntity drone : DroneEntityIndex.shaheds(level)) {
                     if (drone.isAlive() && !drone.isRemoved() && swept.intersects(drone.getBoundingBox())) {
                        Vec3 movement = drone.tickCount > 1 ? drone.position().subtract(drone.xo, drone.yo, drone.zo) : Vec3.ZERO;
                        Optional<Vec3> crossing = QmpManpadMath.crossing(start, end, drone.getBoundingBox(), movement, 2.5);
                        if (!crossing.isEmpty()) {
                           double distanceSq = start.distanceToSqr(crossing.get());
                           if (distanceSq < closest) {
                              closest = distanceSq;
                              hitDrone = drone;
                              hitPos = crossing.get();
                           }
                        }
                     }
                  }

                  if (hitDrone != null && hitPos != null) {
                     HitResult obstruction = level.clip(new ClipContext(start, hitPos, Block.COLLIDER, Fluid.NONE, hitDrone));
                     if (obstruction.getType() == Type.MISS) {
                        EntityBullet.performGenericHitLogic(bullet.gun, bullet.bulletNumber, point(hitPos), Axis.NONE, HitType.ENTITY);
                        if (!hitDrone.isRemoved()) {
                           hitDrone.shootDownByManpad(hitPos);
                        }

                        LOCKS.remove(bullet);
                        AIMS.remove(bullet);
                        IMPACT_SENT.put(bullet, Boolean.TRUE);
                        sendState(level, bullet, true);
                        continue;
                     }
                  }

                  if (AIMS.containsKey(bullet) && bullet.ticksExisted % 2L == 0L) {
                     sendState(level, bullet, false);
                  }
               } else if (IMPACT_SENT.put(bullet, Boolean.TRUE) == null) {
                  sendState(level, bullet, true);
               }
            }
         }
      }
   }

   private static void sendState(ServerLevel level, EntityBullet bullet, boolean impact) {
      Vec3 aim = AIMS.getOrDefault(bullet, vec(bullet.position));
      QmpManpadStatePacket packet = new QmpManpadStatePacket(
         bullet.gun.uniqueUUID, bullet.bulletNumber, bullet.ticksExisted, vec(bullet.position), vec(bullet.motion), aim, impact
      );
      FullfudNetwork.getChannel()
         .send(PacketDistributor.NEAR.with(() -> new TargetPoint(bullet.position.x, bullet.position.y, bullet.position.z, 2048.0, level.dimension())), packet);
   }

   private static ShahedDroneEntity findTarget(Level level, Vec3 origin, Vec3 direction, double range, double angle) {
      ShahedDroneEntity closest = null;
      double best = range * range;

      for (Entity entity : targets(level)) {
         if (entity instanceof ShahedDroneEntity drone && drone.isAlive() && !drone.isRemoved() && !drone.isOnLauncher()) {
            Vec3 center = drone.getBoundingBox().getCenter();
            double distance = center.distanceToSqr(origin);
            if (!(distance >= best)
               && QmpManpadMath.withinLockCone(origin, direction, center, range, angle)
               && level.clip(new ClipContext(origin, center, Block.COLLIDER, Fluid.NONE, drone)).getType() == Type.MISS) {
               closest = drone;
               best = distance;
            }
         }
      }

      return closest;
   }

   private static ShahedDroneEntity findById(Level level, UUID id) {
      if (!(level instanceof ServerLevel server)) {
         return (ShahedDroneEntity)DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> () -> ShahedClientHandler.manpadTarget(id));
      } else {
         return server.getEntity(id) instanceof ShahedDroneEntity drone && drone.isAlive() ? drone : null;
      }
   }

   private static Iterable<? extends Entity> targets(Level level) {
      return (Iterable<? extends Entity>)(level instanceof ServerLevel server
         ? DroneEntityIndex.shaheds(server)
         : (Iterable)DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> () -> QmpManpadClientCompat.targets(level)));
   }

   private static boolean supported(EntityBullet bullet) {
      return bullet.isValid
         && bullet.gun != null
         && bullet.definition != null
         && QmpManpadAmmo.isSupported(((JSONBullet)bullet.definition).packID, ((JSONBullet)bullet.definition).systemName);
   }

   private static Level level(Object world) {
      return world instanceof MtsWorldAccessor accessor ? accessor.fullfud$getLevel() : null;
   }

   private static Vec3 vec(Point3D point) {
      return new Vec3(point.x, point.y, point.z);
   }

   private static Point3D point(Vec3 vec) {
      return new Point3D(vec.x, vec.y, vec.z);
   }
}
