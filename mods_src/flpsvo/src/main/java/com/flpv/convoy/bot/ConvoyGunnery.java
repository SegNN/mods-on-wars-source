package com.flpv.convoy.bot;

import com.flpv.convoy.ConvoyProtection;
import com.flpv.convoy.ConvoyRuntime;
import com.flpv.convoy.ConvoySide;
import com.flpv.data.FLPVTeam;
import com.flpv.ivf.IvfFleet;
import com.flpv.keys.FLPVVehicleKeys;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ConvoyGunnery {
   public static final double RANGE = 65.0;
   public static final double RETURN_RANGE = 120.0;
   private static final int RETARGET_TICKS = 10;
   private static final double MAX_LEAD = 6.0;
   private static final double LATENCY = 0.125;
   private static final double BULLET_SPEED = 600.0;
   private static final Map<UUID, ConvoyGunnery.State> STATES = new HashMap<>();
   private static final Map<ResourceKey<Level>, ConvoyGunnery.Scan> SCANS = new HashMap<>();
   private static final Logger LOG = LogManager.getLogger("flpv");

   private ConvoyGunnery() {
   }

   public static void tick(ServerLevel var0, Entity var1, ConvoyBotEntity var2, ConvoySide var3, Predicate<LivingEntity> var4) {
      if (var1 != null && !var1.isRemoved() && var2 != null && var2.isAlive() && var2.getVehicle() == var1) {
         long var5 = var0.getGameTime();
         ConvoyGunnery.State var7 = STATES.computeIfAbsent(var1.getUUID(), var0x -> new ConvoyGunnery.State());
         var7.touched = var5;
         if (STATES.size() > 24) {
            purge(var5);
         }

         if (!var7.trackedKnown) {
            var7.trackedKnown = true;
            String var8 = IvfFleet.modelId(var1);
            var7.tracked = var8 != null && !var8.isEmpty() && IvfFleet.isTrackedModel(var8);
         }

         UUID var15 = ConvoyProtection.lastAttacker(var1.getUUID(), var5);
         boolean var9 = var15 != null
            && !var7.returning
            && !var15.equals(var7.triedHitter)
            && !var15.equals(var7.footTarget)
            && (var7.vehicleTarget == null || !riddenBy(var0.getEntity(var7.vehicleTarget), var15));
         if (var5 >= var7.retargetAt || var9 || !valid(var0, var7, var1)) {
            var7.retargetAt = var5 + 10L;
            pick(var0, var1, var2, var3, var4, var7);
         }

         Entity var10 = var7.vehicleTarget == null ? null : var0.getEntity(var7.vehicleTarget);
         LivingEntity var11 = var7.footTarget != null && var0.getEntity(var7.footTarget) instanceof LivingEntity var12 ? var12 : null;
         Vec3 var17 = aimPoint(var1, var7, var5, var10, var11);
         if (var17 != null && !fireLineClear(var0, var1, var2, var17, var10)) {
            var7.retargetAt = var5 + 10L;
            pick(var0, var1, var2, var3, var4, var7);
            var10 = var7.vehicleTarget == null ? null : var0.getEntity(var7.vehicleTarget);
            var11 = var7.footTarget != null && var0.getEntity(var7.footTarget) instanceof LivingEntity var18 ? var18 : null;
            var17 = aimPoint(var1, var7, var5, var10, var11);
            if (var17 != null && !fireLineClear(var0, var1, var2, var17, var10)) {
               var17 = null;
            }
         }

         if (var17 == null) {
            if (var7.firing) {
               var7.firing = false;
               Vec3 var20 = var2.getEyePosition();
               IvfFleet.botFire(var1, var2, var20.x, var20.y, var20.z, 0, false);
            }
         } else {
            int var19 = !var7.tracked ? 0 : (var10 != null ? 2 : 1);
            boolean var21 = IvfFleet.botFire(var1, var2, var17.x, var17.y, var17.z, var19, true);
            if (!var21 && var19 != 0) {
               var21 = IvfFleet.botFire(var1, var2, var17.x, var17.y, var17.z, 0, true);
            }

            var7.firing = var21;
            if (var21) {
               var7.refused = 0;
            } else if (++var7.refused == 20) {
               LOG.warn(
                  "[Конвой] стрелок {} не стреляет: IVF отказывает (нет оружия вида {}, оно разбито или нет оператора), цель {}",
                  ConvoyRuntime.shortId(var1.getUUID()),
                  var19,
                  var10 != null ? "машина" : "человек"
               );
            }
         }
      }
   }

   private static boolean fireLineClear(ServerLevel var0, Entity var1, ConvoyBotEntity var2, Vec3 var3, Entity var4) {
      Vec3 var5 = var2.getEyePosition();
      return ConvoyLineOfFire.blocksClear(var0, var2, var5, var3) && !ConvoyLineOfFire.vehicleOnRay(var0, var5, var3, var1, var4);
   }

   public static void forget(UUID var0) {
      STATES.remove(var0);
   }

   private static void purge(long var0) {
      STATES.values().removeIf(var2 -> var0 - var2.touched > 600L);
   }

   private static boolean valid(ServerLevel var0, ConvoyGunnery.State var1, Entity var2) {
      double var3 = var1.returning ? 120.0 : 65.0;
      if (var1.vehicleTarget != null) {
         Entity var6 = var0.getEntity(var1.vehicleTarget);
         return var6 != null
            && !var6.isRemoved()
            && var6.isAlive()
            && var6.distanceToSqr(var2) <= var3 * var3
            && !IvfFleet.isWreck(var6)
            && !IvfFleet.isDestroyed(var6);
      } else if (var1.footTarget == null) {
         return true;
      } else {
         Entity var5 = var0.getEntity(var1.footTarget);
         return var5 != null && !var5.isRemoved() && var5.isAlive() && var5.getVehicle() == null && var5.distanceToSqr(var2) <= var3 * var3;
      }
   }

   private static boolean riddenBy(Entity var0, UUID var1) {
      if (var0 == null) {
         return false;
      } else if (var1.equals(var0.getUUID())) {
         return true;
      } else {
         for (Entity var3 : var0.getPassengers()) {
            if (var1.equals(var3.getUUID())) {
               return true;
            }
         }

         return false;
      }
   }

   private static boolean pickHitter(
      ServerLevel var0, Entity var1, ConvoyBotEntity var2, ConvoySide var3, Predicate<LivingEntity> var4, ConvoyGunnery.State var5, Vec3 var6
   ) {
      UUID var7 = ConvoyProtection.lastAttacker(var1.getUUID(), var0.getGameTime());
      var5.triedHitter = var7;
      if (var7 != null && var0.getEntity(var7) instanceof LivingEntity var8 && var8.isAlive() && var4.test(var8)) {
         Entity var11 = var8.getRootVehicle();
         if (var11 != var8) {
            if (!IvfFleet.isIvfVehicle(var11) || var11 == var1 || IvfFleet.isWreck(var11) || var11.distanceToSqr(var1) > 14400.0 || !enemyVehicle(var11, var3, var4)
               )
             {
               return false;
            }

            Vec3 var10 = new Vec3(var11.getX(), var11.getY() + heightOf(var11) * 0.45, var11.getZ());
            if (!ConvoyLineOfFire.blocksClear(var0, var2, var6, var10) || ConvoyLineOfFire.vehicleOnRay(var0, var6, var10, var1, var11)) {
               return false;
            }

            var5.vehicleTarget = var11.getUUID();
         } else {
            if (var8.distanceToSqr(var1) > 14400.0) {
               return false;
            }

            Vec3 var12 = new Vec3(var8.getX(), var8.getY() + var8.getBbHeight() * 0.55, var8.getZ());
            if (!ConvoyLineOfFire.blocksClear(var0, var2, var6, var12) || ConvoyLineOfFire.vehicleOnRay(var0, var6, var12, var1, null)) {
               return false;
            }

            var5.footTarget = var8.getUUID();
         }

         var5.returning = true;
         return true;
      } else {
         return false;
      }
   }

   private static double heightOf(Entity var0) {
      String var1 = IvfFleet.modelId(var0);
      return var1 != null && !var1.isEmpty() ? IvfFleet.size(var1)[1] : 2.0;
   }

   private static Vec3 aimPoint(Entity var0, ConvoyGunnery.State var1, long var2, Entity var4, LivingEntity var5) {
      Entity var6 = var4 != null ? var4 : var5;
      if (var6 == null) {
         return null;
      } else {
         Vec3 var7 = var4 != null
            ? new Vec3(var4.getX(), var4.getY() + heightOf(var4) * 0.45, var4.getZ())
            : new Vec3(var5.getX(), var5.getY() + var5.getBbHeight() * 0.55, var5.getZ());
         if (var1.lastId == null || !var1.lastId.equals(var6.getUUID()) || var1.lastPos == null || var2 - var1.lastAt > 30L) {
            var1.vx = 0.0;
            var1.vz = 0.0;
         } else if (var2 - var1.lastAt >= 3L) {
            double var8 = (var2 - var1.lastAt) / 20.0;
            var1.vx = 0.5 * var1.vx + 0.5 * Math.max(-40.0, Math.min(40.0, (var7.x - var1.lastPos.x) / var8));
            var1.vz = 0.5 * var1.vz + 0.5 * Math.max(-40.0, Math.min(40.0, (var7.z - var1.lastPos.z) / var8));
         }

         if (var1.lastId == null || !var1.lastId.equals(var6.getUUID()) || var2 - var1.lastAt >= 3L) {
            var1.lastId = var6.getUUID();
            var1.lastPos = var7;
            var1.lastAt = var2;
         }

         return lead(var7, var1.vx, var1.vz, Math.sqrt(var0.distanceToSqr(var7.x, var7.y, var7.z)));
      }
   }

   public static Vec3 lead(Vec3 var0, double var1, double var3, double var5) {
      double var7 = Math.hypot(var1, var3);
      if (var7 < 0.5) {
         return var0;
      } else {
         double var9 = Math.min(6.0, var7 * (0.125 + var5 / 600.0));
         return new Vec3(var0.x + var1 / var7 * var9, var0.y, var0.z + var3 / var7 * var9);
      }
   }

   private static List<Entity> vehiclesOf(ServerLevel var0) {
      long var1 = var0.getGameTime();
      ConvoyGunnery.Scan var3 = SCANS.get(var0.dimension());
      if (var3 != null && var1 - var3.at < 20L) {
         return var3.vehicles;
      } else {
         ArrayList var4 = new ArrayList();

         for (Entity var6 : var0.getAllEntities()) {
            if (!var6.isRemoved()
               && !(var6 instanceof ItemEntity)
               && !(var6 instanceof Projectile)
               && !(var6 instanceof ExperienceOrb)
               && IvfFleet.isIvfVehicle(var6)) {
               var4.add(var6);
            }
         }

         SCANS.put(var0.dimension(), new ConvoyGunnery.Scan(var1, var4));
         return var4;
      }
   }

   private static void pick(ServerLevel var0, Entity var1, ConvoyBotEntity var2, ConvoySide var3, Predicate<LivingEntity> var4, ConvoyGunnery.State var5) {
      var5.vehicleTarget = null;
      var5.footTarget = null;
      var5.returning = false;
      Vec3 var6 = var2.getEyePosition();
      if (!pickHitter(var0, var1, var2, var3, var4, var5, var6)) {
         double var7 = 4225.0;
         List var9 = vehiclesOf(var0);

         for (int var10 = 0; var10 < var9.size(); var10++) {
            Entity var11 = (Entity)var9.get(var10);
            if (var11 != var1 && !var11.isRemoved() && var11.isAlive()) {
               double var12 = var11.distanceToSqr(var1);
               if (!(var12 >= var7) && !IvfFleet.isWreck(var11) && enemyVehicle(var11, var3, var4)) {
                  Vec3 var14 = new Vec3(var11.getX(), var11.getY() + heightOf(var11) * 0.45, var11.getZ());
                  if (ConvoyLineOfFire.blocksClear(var0, var2, var6, var14) && !ConvoyLineOfFire.vehicleOnRay(var0, var6, var14, var1, var11)) {
                     var7 = var12;
                     var5.vehicleTarget = var11.getUUID();
                  }
               }
            }
         }

         if (var5.vehicleTarget == null) {
            AABB var18 = new AABB(
               var1.getX() - 65.0, var1.getY() - 20.0, var1.getZ() - 65.0, var1.getX() + 65.0, var1.getY() + 30.0, var1.getZ() + 65.0
            );
            List var19 = var0.getEntitiesOfClass(LivingEntity.class, var18, var1x -> var1x.isAlive() && var1x.getVehicle() == null && var4.test(var1x));
            var7 = 4225.0;

            for (int var20 = 0; var20 < var19.size(); var20++) {
               LivingEntity var13 = (LivingEntity)var19.get(var20);
               double var21 = var13.distanceToSqr(var1);
               if (!(var21 >= var7)) {
                  Vec3 var16 = new Vec3(var13.getX(), var13.getY() + var13.getBbHeight() * 0.55, var13.getZ());
                  if (ConvoyLineOfFire.blocksClear(var0, var2, var6, var16) && !ConvoyLineOfFire.vehicleOnRay(var0, var6, var16, var1, null)) {
                     var7 = var21;
                     var5.footTarget = var13.getUUID();
                  }
               }
            }
         }
      }
   }

   public static boolean enemyVehicle(Entity var0, ConvoySide var1, Predicate<LivingEntity> var2) {
      List var3 = var0.getPassengers();
      boolean var4 = false;

      for (int var5 = 0; var5 < var3.size(); var5++) {
         if (var3.get(var5) instanceof LivingEntity var6 && var6.isAlive()) {
            if (var2.test(var6)) {
               return true;
            }

            var4 = true;
         }
      }

      if (var4) {
         return false;
      } else {
         ConvoySide var9 = ConvoyRuntime.sideOfVehicle(var0);
         if (var9 != null) {
            return var9 != var1;
         } else {
            FLPVVehicleKeys.Rec var10 = FLPVVehicleKeys.record(var0.getUUID());
            if (var10 == null) {
               return false;
            } else {
               FLPVTeam var11 = var10.team();
               FLPVTeam var8 = ConvoyProtection.teamOf(var1) == FLPVTeam.BLUE ? FLPVTeam.RED : FLPVTeam.BLUE;
               return var11 == var8;
            }
         }
      }
   }

   private record Scan(long at, List<Entity> vehicles) {
   }

   private static final class State {
      UUID vehicleTarget;
      UUID footTarget;
      long retargetAt;
      long touched;
      boolean firing;
      boolean tracked;
      boolean trackedKnown;
      UUID lastId;
      Vec3 lastPos;
      long lastAt;
      double vx;
      double vz;
      int refused;
      boolean returning;
      UUID triedHitter;
   }
}
