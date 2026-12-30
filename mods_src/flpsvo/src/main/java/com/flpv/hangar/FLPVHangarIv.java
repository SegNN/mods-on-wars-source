package com.flpv.hangar;

import com.flpv.compat.MtsVehicleSpawnCompat;
import java.util.UUID;
import mcinterface1201.BuilderEntityExisting;
import mcinterface1201.InterfaceInterface;
import mcinterface1201.WrapperEntity;
import minecrafttransportsimulator.mcinterface.IWrapperNBT;
import mcinterface1201.WrapperPlayer;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.components.AEntityB_Existing;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.entities.instances.PartSeat;
import minecrafttransportsimulator.items.instances.ItemVehicle;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import minecrafttransportsimulator.packloading.PackParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import org.apache.logging.log4j.LogManager;

public final class FLPVHangarIv {
   private FLPVHangarIv() {
   }

   public static boolean available() {
      try {
         return ModList.get().isLoaded("mts");
      } catch (Throwable var1) {
         return false;
      }
   }

   public static EntityVehicleF_Physics vehicleOf(Entity var0) {
      if (var0 instanceof BuilderEntityExisting var1) {
         try {
            return InterfaceInterface.toInternal(var1) instanceof EntityVehicleF_Physics var3 ? var3 : null;
         } catch (Throwable var4) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static boolean isNonVehicle(Entity var0) {
      if (var0 instanceof BuilderEntityExisting var1) {
         try {
            AEntityB_Existing var2 = InterfaceInterface.toInternal(var1);
            return var2 != null && !(var2 instanceof EntityVehicleF_Physics);
         } catch (Throwable var3) {
            return false;
         }
      } else {
         return false;
      }
   }

   public static ItemVehicle item(String var0, String var1) {
      if (var0 == null) {
         return null;
      } else {
         String[] var2 = var0.split(":", 2);
         if (var2.length == 2 && !var2[0].isBlank() && !var2[1].isBlank()) {
            String var3 = var1 == null ? "" : var1;

            try {
               ItemVehicle var4 = (ItemVehicle)(Object)PackParser.getItem(var2[0], var2[1], var3);
               if (var4 == null && var3.equalsIgnoreCase("default")) {
                  var4 = (ItemVehicle)(Object)PackParser.getItem(var2[0], var2[1], "");
               } else if (var4 == null && var3.isEmpty()) {
                  var4 = (ItemVehicle)(Object)PackParser.getItem(var2[0], var2[1], "default");
               }

               return var4;
            } catch (Throwable var5) {
               return null;
            }
         } else {
            return null;
         }
      }
   }

   public static FLPVHangarIv.Spawned spawn(
      ServerLevel var0, ServerPlayer var1, String var2, String var3, String var4, double var5, double var7, double var9, float var11, boolean var12
   ) {
      if (available() && var0 != null) {
         try {
            ItemVehicle var13 = item(var2, var3);
            if (var13 == null) {
               return null;
            } else {
               WrapperWorld var14 = WrapperWorld.getWrapperFor(var0);
               WrapperPlayer var15 = var1 == null ? null : WrapperPlayer.getWrapperFor(var1);
               IWrapperNBT var16 = null;
               if (var4 != null && !var4.isBlank()) {
                  try {
                     CompoundTag var17 = TagParser.parseTag(var4);
                     var17.remove("uniqueUUID");
                     var17.remove("UUID");
                     var16 = InterfaceInterface.toInternal(var17);
                  } catch (Throwable var19) {
                     var16 = null;
                  }
               }

               EntityVehicleF_Physics var21 = new EntityVehicleF_Physics(var14, var15, var13, var16);
               var21.position.set(var5, var7, var9);
               var21.prevPosition.set(var21.position);
               var21.orientation.setToAngles(new Point3D(0.0, var11, 0.0));
               var21.prevOrientation.set(var21.orientation);
               var21.motion.set(0.0, 0.0, 0.0);
               var21.prevMotion.set(var21.motion);
               var14.spawnEntity(var21);
               MtsVehicleSpawnCompat.populateAllParts(var21, var15, var16);
               if (var12) {
                  MtsVehicleSpawnCompat.fillFuel(var21);
               }

               BuilderEntityExisting var18 = builderOf(var0, var21, var5, var7, var9);
               return new FLPVHangarIv.Spawned(var18 == null ? null : var18.getUUID(), var18 == null ? -1 : var18.getId(), var21);
            }
         } catch (Throwable var20) {
            LogManager.getLogger("flpv").warn("Hangar: cannot spawn {} / {}", var2, var3, var20);
            return null;
         }
      } else {
         return null;
      }
   }

   public static BuilderEntityExisting builderOf(ServerLevel var0, EntityVehicleF_Physics var1, double var2, double var4, double var6) {
      try {
         for (BuilderEntityExisting var9 : var0.getEntitiesOfClass(
            BuilderEntityExisting.class, new AABB(var2 - 6.0, var4 - 6.0, var6 - 6.0, var2 + 6.0, var4 + 8.0, var6 + 6.0)
         )) {
            if (InterfaceInterface.toInternal(var9) == var1) {
               return var9;
            }
         }
      } catch (Throwable var10) {
      }

      return null;
   }

   public static FLPVHangarIv.Spawned find(ServerLevel var0, String var1) {
      if (available() && var0 != null && var1 != null && !var1.isEmpty()) {
         try {
            Entity var2 = var0.getEntity(UUID.fromString(var1));
            if (var2 != null && !var2.isRemoved()) {
               EntityVehicleF_Physics var3 = vehicleOf(var2);
               return var3 == null ? null : new FLPVHangarIv.Spawned(var2.getUUID(), var2.getId(), var3);
            } else {
               return null;
            }
         } catch (Throwable var4) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static FLPVHangarIv.Spawned nearest(ServerLevel var0, Vec3 var1, double var2) {
      if (!available()) {
         return null;
      } else {
         try {
            FLPVHangarIv.Spawned var4 = null;
            double var5 = var2 * var2;

            for (BuilderEntityExisting var8 : var0.getEntitiesOfClass(BuilderEntityExisting.class, new AABB(var1, var1).inflate(var2 + 6.0))) {
               if (!var8.isRemoved()) {
                  EntityVehicleF_Physics var9 = vehicleOf(var8);
                  if (var9 != null && var9.isValid) {
                     double var10 = var8.position().distanceToSqr(var1);
                     if (var10 < var5) {
                        var5 = var10;
                        var4 = new FLPVHangarIv.Spawned(var8.getUUID(), var8.getId(), var9);
                     }
                  }
               }
            }

            return var4;
         } catch (Throwable var12) {
            return null;
         }
      }
   }

   public static EntityVehicleF_Physics riddenBy(ServerPlayer var0) {
      return MtsVehicleSpawnCompat.getRiddenVehicle(var0);
   }

   public static boolean drives(ServerPlayer var0) {
      try {
         EntityVehicleF_Physics var1 = riddenBy(var0);
         if (var1 == null) {
            return false;
         }

         for (APart var3 : var1.allParts) {
            if (var3 instanceof PartSeat var4
               && var4.rider != null
               && var4.placementDefinition != null
               && var4.placementDefinition.isController
               && var0.getUUID().equals(var4.rider.getID())) {
               return true;
            }
         }
      } catch (Throwable var5) {
      }

      return false;
   }

   public static String snapshot(EntityVehicleF_Physics var0) {
      try {
         IWrapperNBT var1 = InterfaceInterface.toInternal(new CompoundTag());
         var0.save(var1);
         CompoundTag var2 = MtsVehicleSpawnCompat.getCompoundTagFromNBT(var1);
         if (var2 == null) {
            return null;
         } else {
            var2.remove("uniqueUUID");
            var2.remove("UUID");
            return var2.toString();
         }
      } catch (Throwable var3) {
         LogManager.getLogger("flpv").warn("Hangar: cannot save a vehicle", var3);
         return null;
      }
   }

   public static void remove(EntityVehicleF_Physics var0) {
      try {
         var0.remove();
      } catch (Throwable var2) {
         LogManager.getLogger("flpv").warn("Hangar: cannot remove a vehicle", var2);
      }
   }

   public static void lockForDisplay(EntityVehicleF_Physics var0) {
      try {
         var0.parkingBrakeVar.setActive(true, false);
         var0.lockedVar.setActive(true, false);
      } catch (Throwable var2) {
      }
   }

   public static boolean seatDriver(EntityVehicleF_Physics var0, ServerPlayer var1) {
      try {
         WrapperEntity var2 = WrapperEntity.getWrapperFor(var1);
         AEntityB_Existing var3 = var2.getEntityRiding();
         if (var3 != null) {
            var3.removeRider();
         }

         PartSeat var4 = null;

         for (APart var6 : var0.allParts) {
            if (var6 instanceof PartSeat var7 && var7.isValid && var7.rider == null) {
               if (var7.placementDefinition != null && var7.placementDefinition.isController) {
                  return var7.setRider(var2, true);
               }

               if (var4 == null) {
                  var4 = var7;
               }
            }
         }

         return var4 != null && var4.setRider(var2, true);
      } catch (Throwable var8) {
         return false;
      }
   }

   public static boolean isDestroyed(EntityVehicleF_Physics var0) {
      try {
         return var0.outOfHealth || !var0.isValid;
      } catch (Throwable var2) {
         return false;
      }
   }

   public static float yawOf(EntityVehicleF_Physics var0) {
      Point3D var1 = new Point3D(0.0, 0.0, 1.0);
      var0.orientation.rotate(var1);
      return (float)Math.toDegrees(Math.atan2(-var1.x, var1.z));
   }

   public static double[] size(String var0, String var1) {
      ItemVehicle var2 = item(var0, var1);
      return var2 != null && var2.definition != null && ((JSONVehicle)var2.definition).general != null
         ? new double[]{
            Math.max(1.0, (double)((JSONVehicle)var2.definition).general.width),
            Math.max(1.0, (double)((JSONVehicle)var2.definition).general.height),
            Math.max(2.0, (double)((JSONVehicle)var2.definition).general.depth)
         }
         : new double[]{3.0, 3.0, 6.0};
   }

   public record Spawned(UUID builderUuid, int builderId, EntityVehicleF_Physics veh) {
   }
}
