package com.flpv.inbound.entity.flight;

import com.flpv.inbound.compat.VehicleCombat;
import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.entity.StrikeProjectile;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class ProximityFuse {
   public static final double ARM_DISTANCE = 96.0;

   private ProximityFuse() {
   }

   public static boolean armed(FlightPhase var0, Vec3 var1, @Nullable Vec3 var2) {
      return var0.ordinal() >= FlightPhase.CRUISE.ordinal() ? true : var2 == null || var1.distanceToSqr(var2) > 9216.0;
   }

   @Nullable
   public static Entity victim(ServerLevel var0, Entity var1, Vec3 var2, Vec3 var3, double var4, @Nullable UUID var6, @Nullable UUID var7) {
      double var8 = var4 / 8.0 + 1.8;
      AABB var10 = new AABB(var2, var3).inflate(var8 + 1.0);
      Entity var11 = null;
      double var12 = Double.MAX_VALUE;

      for (Entity var15 : var0.getEntities(var1, var10, var2x -> isTarget(var2x, var6, var7))) {
         if (VehicleCombat.isVehicle(var15)) {
            Optional<Vec3> var16 = var15.getBoundingBox().inflate(0.15).clip(var2, var3);
            if (!var16.isEmpty() || var15.getBoundingBox().contains(var2)) {
               double var17 = var16.orElse(var2).distanceToSqr(var2);
               if (var17 < var12) {
                  var12 = var17;
                  var11 = var15;
               }
            }
         } else {
            Vec3 var22 = var15.getBoundingBox().getCenter();
            Vec3 var23 = closestOnSegment(var2, var3, var22);
            double var18 = var8 + var15.getBbWidth() * 0.5;
            if (var23.distanceToSqr(var22) <= var18 * var18) {
               double var20 = var23.distanceToSqr(var2);
               if (var20 < var12) {
                  var12 = var20;
                  var11 = var15;
               }
            }
         }
      }

      return var11;
   }

   private static boolean isTarget(Entity var0, @Nullable UUID var1, @Nullable UUID var2) {
      if (var0.isAlive() && !var0.isSpectator() && !(var0 instanceof StrikeProjectile)) {
         if (var0.getUUID().equals(var1)) {
            return true;
         } else {
            return VehicleCombat.isVehicle(var0)
               ? var0.getPassengers().stream().noneMatch(var1x -> var1x.getUUID().equals(var2))
               : var0 instanceof Player && !var0.getUUID().equals(var2) && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(var0);
         }
      } else {
         return false;
      }
   }

   public static Vec3 closestOnSegment(Vec3 var0, Vec3 var1, Vec3 var2) {
      Vec3 var3 = var1.subtract(var0);
      double var4 = var3.lengthSqr();
      if (var4 < 1.0E-9) {
         return var0;
      } else {
         double var6 = Math.max(0.0, Math.min(1.0, var2.subtract(var0).dot(var3) / var4));
         return var0.add(var3.scale(var6));
      }
   }
}
