package com.flpv.vehicledmg;

import com.flpv.vehicledmg.model.BlastGeometry;
import com.flpv.vehicledmg.model.VehicleDamageConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import mcinterface1201.InterfaceInterface;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.mcinterface.AWrapperWorld;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.fml.ModList;

public final class VehicleBlastPolicy {
   private static Boolean ivLoaded;
   public static volatile int intercepted;

   private VehicleBlastPolicy() {
   }

   static boolean ivLoaded() {
      if (ivLoaded == null) {
         try {
            ivLoaded = ModList.get().isLoaded("mts");
         } catch (Throwable var1) {
            ivLoaded = false;
         }
      }

      return ivLoaded;
   }

   static List<EntityVehicleF_Physics> vehiclesOf(ServerLevel var0) {
      try {
         WrapperWorld var1 = WrapperWorld.getWrapperFor(var0);
         if (var1 == null) {
            return List.of();
         } else {
            ConcurrentLinkedQueue<EntityVehicleF_Physics> var2 = var1.getEntitiesOfType(EntityVehicleF_Physics.class);
            return (List<EntityVehicleF_Physics>)(var2 != null && !var2.isEmpty() ? new ArrayList<>(var2) : List.of());
         }
      } catch (Throwable var3) {
         return List.of();
      }
   }

   public static double distanceToHull(EntityVehicleF_Physics var0, double var1, double var3, double var5) {
      BoundingBox var19 = var0.encompassingBox;
      double var7;
      double var9;
      double var11;
      double var13;
      double var15;
      double var17;
      if (var19 != null && var19.globalCenter != null && var19.widthRadius > 0.05 && var19.heightRadius > 0.05 && var19.depthRadius > 0.05) {
         var7 = var19.globalCenter.x;
         var9 = var19.globalCenter.y;
         var11 = var19.globalCenter.z;
         var13 = var19.widthRadius;
         var15 = var19.heightRadius;
         var17 = var19.depthRadius;
      } else {
         var7 = var0.position.x;
         var9 = var0.position.y + 1.0;
         var11 = var0.position.z;
         var17 = 2.5;
         var13 = 2.5;
         var15 = 1.5;
      }

      return BlastGeometry.distanceToBox(var1, var3, var5, var7, var9, var11, var13, var15, var17);
   }

   public static EntityVehicleF_Physics nearestVehicle(ServerLevel var0, double var1, double var3, double var5, double var7) {
      EntityVehicleF_Physics var9 = null;
      double var10 = var7;

      for (EntityVehicleF_Physics var13 : vehiclesOf(var0)) {
         if (var13 != null && var13.isValid) {
            double var14 = distanceToHull(var13, var1, var3, var5);
            if (var14 <= var10) {
               var10 = var14;
               var9 = var13;
            }
         }
      }

      return var9;
   }

   public static boolean terrainProtectedAt(ServerLevel var0, double var1, double var3, double var5) {
      return VehicleDamageSettings.enabled() && !VehicleDamageSettings.get().blocks.vehicleBlastsBreakBlocks && isNearVehicle(var0, var1, var3, var5);
   }

   public static boolean isNearVehicle(ServerLevel var0, double var1, double var3, double var5) {
      return !ivLoaded() ? false : nearestVehicle(var0, var1, var3, var5, VehicleDamageSettings.get().blocks.nearVehicleMargin) != null;
   }

   static EntityVehicleF_Physics recentlyDestroyedNear(ServerLevel var0, double var1, double var3, double var5, double var7, long var9, long var11) {
      EntityVehicleF_Physics var13 = null;
      double var14 = var7;

      for (EntityVehicleF_Physics var17 : vehiclesOf(var0)) {
         if (var17 != null && var17.isValid) {
            double var18 = distanceToHull(var17, var1, var3, var5);
            if (!(var18 > var14)) {
               VehicleState var20 = VehicleState.of(var17);
               if (var20.isDestroyed() && var9 - var20.destroyedAt() <= var11 && var9 >= var20.destroyedAt() - 1000L) {
                  var14 = var18;
                  var13 = var17;
               }
            }
         }
      }

      return var13;
   }

   public static boolean interceptIvExplosion(ServerLevel var0, double var1, double var3, double var5, double var7) {
      if (ivLoaded() && VehicleDamageSettings.enabled()) {
         VehicleDamageConfig var9 = VehicleDamageSettings.get();
         EntityVehicleF_Physics var10 = recentlyDestroyedNear(
            var0, var1, var3, var5, var9.blocks.nearVehicleMargin + 1.0, VehicleLifecycle.now(), var9.blocks.sameDestructionMs
         );
         if (var10 == null) {
            return false;
         } else {
            intercepted++;
            if (var7 > 0.05) {
               VehicleLifecycle.WreckBlast var11 = new VehicleLifecycle.WreckBlast(var10, VehicleProfiles.profile(var10).explosion);
               VehicleBlast.perform(var0, var1, var3, var5, (float)var7, false, var11, true);
            }

            return true;
         }
      } else {
         return false;
      }
   }

   public static boolean keepTerrainAt(AWrapperWorld var0, Point3D var1) {
      if (!ivLoaded() || !VehicleDamageSettings.enabled() || VehicleDamageSettings.get().blocks.vehicleBlastsBreakBlocks) {
         return false;
      } else {
         return var0 instanceof WrapperWorld && !var0.isClient()
            ? InterfaceInterface.toExternal((WrapperWorld)var0) instanceof ServerLevel var3 && isNearVehicle(var3, var1.x, var1.y, var1.z)
            : false;
      }
   }
}
