package com.flpv.kpz;

import com.flpv.FLPV;
import java.util.ArrayList;
import java.util.List;
import mcinterface1201.WrapperEntity;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.entities.components.AEntityB_Existing;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.entities.instances.PartSeat;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class FLPVKpzIv {
   private FLPVKpzIv() {
   }

   static AABB box(EntityVehicleF_Physics var0) {
      BoundingBox var1 = var0.encompassingBox;
      return new AABB(
         var1.globalCenter.x - var1.widthRadius,
         var1.globalCenter.y - var1.heightRadius,
         var1.globalCenter.z - var1.depthRadius,
         var1.globalCenter.x + var1.widthRadius,
         var1.globalCenter.y + var1.heightRadius,
         var1.globalCenter.z + var1.depthRadius
      );
   }

   static AABB boxOf(Object var0) {
      return box((EntityVehicleF_Physics)var0);
   }

   static double distanceOf(Object var0, Vec3 var1) {
      return distance((EntityVehicleF_Physics)var0, var1);
   }

   static String loadInto(Object var0, ServerPlayer var1) {
      return load((EntityVehicleF_Physics)var0, var1);
   }

   static String nameOf(Object var0) {
      try {
         EntityVehicleF_Physics var1 = (EntityVehicleF_Physics)var0;
         return var1.definition != null && ((JSONVehicle)var1.definition).general != null && ((JSONVehicle)var1.definition).general.name != null
            ? ((JSONVehicle)var1.definition).general.name
            : "";
      } catch (Throwable var2) {
         return "";
      }
   }

   static EntityVehicleF_Physics nearest(Level var0, Vec3 var1, double var2) {
      try {
         WrapperWorld var4 = WrapperWorld.getWrapperFor(var0);
         if (var4 == null) {
            return null;
         } else {
            EntityVehicleF_Physics var5 = null;
            double var6 = var2;

            for (EntityVehicleF_Physics var9 : new ArrayList<EntityVehicleF_Physics>(var4.getEntitiesOfType(EntityVehicleF_Physics.class))) {
               if (var9 != null && var9.isValid && !var9.outOfHealth && var9.encompassingBox != null) {
                  double var10 = FLPVKpzVehicles.distanceToBox(box(var9), var1);
                  if (var10 <= var6) {
                     var6 = var10;
                     var5 = var9;
                  }
               }
            }

            return var5;
         }
      } catch (Throwable var12) {
         return null;
      }
   }

   static double distance(EntityVehicleF_Physics var0, Vec3 var1) {
      return FLPVKpzVehicles.distanceToBox(box(var0), var1);
   }

   static EntityVehicleF_Physics vehicleOf(Entity var0) {
      try {
         AEntityB_Existing var1 = WrapperEntity.getWrapperFor(var0).getEntityRiding();
         if (var1 instanceof APart var4) {
            return var4.vehicleOn;
         } else {
            return var1 instanceof EntityVehicleF_Physics var2 ? var2 : null;
         }
      } catch (Throwable var3) {
         return null;
      }
   }

   private static List<PartSeat> seats(EntityVehicleF_Physics var0) {
      ArrayList var1 = new ArrayList();

      for (APart var3 : var0.allParts) {
         if (var3 instanceof PartSeat var4) {
            var1.add(var4);
         }
      }

      return var1;
   }

   static int seatNumber(Entity var0) {
      try {
         if (WrapperEntity.getWrapperFor(var0).getEntityRiding() instanceof PartSeat var2 && var2.vehicleOn != null) {
            int var3 = seats(var2.vehicleOn).indexOf(var2);
            return var3 < 0 ? -1 : var3 + 1;
         } else {
            return -1;
         }
      } catch (Throwable var4) {
         return -1;
      }
   }

   static String load(EntityVehicleF_Physics var0, ServerPlayer var1) {
      try {
         if (var0.lockedVar != null && var0.lockedVar.isActive) {
            return "Техника заперта.";
         } else {
            for (PartSeat var3 : seats(var0)) {
               if (var3.isValid
                  && !var3.outOfHealth
                  && var3.rider == null
                  && (var3.isActiveVar == null || var3.isActiveVar.isActive)
                  && (var3.placementDefinition == null || !var3.placementDefinition.isController)
                  && !var3.canControlGuns
                  && var3.setRider(WrapperEntity.getWrapperFor(var1), true)
                  && var1.isPassenger()) {
                  return null;
               }
            }

            return "В технике нет свободного места пассажира.";
         }
      } catch (Throwable var4) {
         FLPV.LOGGER.warn("KPZ: cannot seat {} in an IV vehicle: {}", var1.getGameProfile().getName(), var4.toString());
         return "Не удалось посадить в технику.";
      }
   }

   static boolean unload(Entity var0) {
      try {
         AEntityB_Existing var1 = WrapperEntity.getWrapperFor(var0).getEntityRiding();
         if (var1 == null) {
            return false;
         } else {
            var1.removeRider();
            return true;
         }
      } catch (Throwable var2) {
         return false;
      }
   }
}
