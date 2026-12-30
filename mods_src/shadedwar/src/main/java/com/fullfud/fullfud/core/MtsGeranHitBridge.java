package com.fullfud.fullfud.core;

import com.fullfud.fullfud.client.Fp5GhostClientHandler;
import com.fullfud.fullfud.common.entity.Fp5FlamingoEntity;
import com.fullfud.fullfud.common.entity.Geran5Entity;
import com.fullfud.fullfud.common.entity.Geran5HitGeometry;
import com.fullfud.fullfud.common.entity.Geran5RayTrace;
import com.fullfud.fullfud.mixin.compat.MtsEntityAccessor;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import mcinterface1201.WrapperEntity;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.baseclasses.Damage;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.instances.EntityBullet;
import minecrafttransportsimulator.entities.instances.PartGun;
import minecrafttransportsimulator.jsondefs.JSONBullet;
import minecrafttransportsimulator.mcinterface.IWrapperEntity;
import minecrafttransportsimulator.systems.ConfigSystem;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public final class MtsGeranHitBridge {
   private static final ThreadLocal<EntityBullet> BULLET = new ThreadLocal<>();
   private static final ThreadLocal<MtsGeranHitBridge.Reported> REPORTED = new ThreadLocal<>();

   private MtsGeranHitBridge() {
   }

   public static void begin(EntityBullet bullet) {
      BULLET.set(bullet);
   }

   public static void end() {
      BULLET.remove();
   }

   public static Entity unwrap(IWrapperEntity wrapper) {
      return wrapper instanceof MtsEntityAccessor accessor ? accessor.fullfud$getEntity() : null;
   }

   public static Vec3 vector(Point3D point) {
      return new Vec3(point.x, point.y, point.z);
   }

   public static List<Geran5Entity> ghostCandidates(Level level, AABB area) {
      if (!level.isClientSide) {
         return List.of();
      } else {
         Set<UUID> loaded = new HashSet<>();

         for (Fp5FlamingoEntity entity : DroneEntityIndex.flamingos(level)) {
            loaded.add(entity.getUUID());
         }

         List<Geran5Entity> ghosts = (List<Geran5Entity>)DistExecutor.unsafeCallWhenOn(
            Dist.CLIENT, () -> () -> Fp5GhostClientHandler.collisionGerans(area, loaded)
         );
         return ghosts == null ? List.of() : ghosts;
      }
   }

   public static Geran5RayTrace trace(IWrapperEntity target) {
      EntityBullet bullet = BULLET.get();
      if (bullet != null && unwrap(target) instanceof Geran5Entity geran) {
         Vec3 var4 = vector(bullet.position);
         return new Geran5RayTrace(var4, var4.add(vector(bullet.motion)), Geran5RayTrace.Pose.of(geran), bullet.bulletNumber);
      } else {
         return null;
      }
   }

   public static BoundingBox collisionBounds(IWrapperEntity target, EntityBullet bullet) {
      if (unwrap(target) instanceof Geran5Entity geran) {
         Vec3 start = vector(bullet.position);
         Geran5HitGeometry.Hit hit = Geran5HitGeometry.clipMts(geran, start, start.add(vector(bullet.motion)));
         if (hit != null) {
            return new BoundingBox(new Point3D(hit.position().x, hit.position().y, hit.position().z), 1.0E-7);
         }
      }

      return target.getBounds();
   }

   public static Point3D collisionPosition(IWrapperEntity target, EntityBullet bullet) {
      if (unwrap(target) instanceof Geran5Entity geran) {
         Vec3 start = vector(bullet.position);
         Geran5HitGeometry.Hit hit = Geran5HitGeometry.clipMts(geran, start, start.add(vector(bullet.motion)));
         if (hit != null) {
            return new Point3D(hit.position().x, hit.position().y, hit.position().z);
         }
      }

      return target.getPosition();
   }

   public static boolean hurt(Entity target, DamageSource source, float amount, Damage damage) {
      if (target instanceof Geran5Entity geran) {
         MtsGeranHitBridge.Reported reported = REPORTED.get();
         if (reported != null && reported.entity == geran) {
            return geran.hurtFromVerifiedMtsRay(source, amount, reported.shot, reported.trace);
         } else {
            EntityBullet bullet = BULLET.get();
            if (bullet != null && bullet.gun == damage.damgeSource && damage.box == bullet.boundingBox) {
               Vec3 start = vector(bullet.position);
               Geran5RayTrace trace = new Geran5RayTrace(start, start.add(vector(bullet.motion)), Geran5RayTrace.Pose.of(geran), bullet.bulletNumber);
               return geran.hurtFromMtsRay(source, amount, trace.shotId(bullet.gun.uniqueUUID), trace.start(), trace.end());
            } else {
               return geran.hurt(source, amount);
            }
         }
      } else {
         return target.hurt(source, amount);
      }
   }

   public static void attackReported(Geran5Entity geran, PartGun gun, double amount, Geran5RayTrace trace) {
      if (trace != null && gun != null && gun.isValid && Double.isFinite(amount) && !(amount <= 0.0)) {
         double maxAllowed = 5000.0;
         if (gun.lastLoadedBullet != null) {
            maxAllowed = Math.max(
               10.0,
               ((JSONBullet)gun.lastLoadedBullet.definition).bullet.damage * 6.0 * Math.max(1.0, (Double)ConfigSystem.settings.damage.bulletDamageFactor.value)
            );
         }

         MtsGeranHitBridge.Reported previous = REPORTED.get();
         REPORTED.set(new MtsGeranHitBridge.Reported(geran, trace, trace.shotId(gun.uniqueUUID)));

         try {
            WrapperEntity wrapper = WrapperEntity.getWrapperFor(geran);
            wrapper.attack(new Damage(gun, wrapper.getBounds(), Math.min(amount, maxAllowed)));
         } finally {
            if (previous == null) {
               REPORTED.remove();
            } else {
               REPORTED.set(previous);
            }
         }
      }
   }

   private record Reported(Geran5Entity entity, Geran5RayTrace trace, UUID shot) {
   }
}
