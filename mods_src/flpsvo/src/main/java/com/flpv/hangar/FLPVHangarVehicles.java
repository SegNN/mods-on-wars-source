package com.flpv.hangar;

import com.flpv.ivf.IvfFleet;
import com.flpv.ivf.IvfRules;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;
import mcinterface1201.BuilderEntityExisting;
import mcinterface1201.WrapperPlayer;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.entities.instances.PartSeat;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;

public final class FLPVHangarVehicles {
   private static final String IV_DAMAGE = "ivdmg:";

   public static EntityVehicleF_Physics ivOf(FLPVHangarVehicles.Live var0) {
      if (var0.ivf()) {
         return null;
      } else {
         return var0.iv() != null ? var0.iv() : FLPVHangarIv.vehicleOf(var0.entity());
      }
   }

   private FLPVHangarVehicles() {
   }

   public static boolean isIvf(String var0) {
      return IvfRules.isIvfRegistry(var0);
   }

   public static boolean available(String var0) {
      return isIvf(var0) ? IvfFleet.available() : FLPVHangarIv.available();
   }

   public static boolean anyAvailable() {
      return FLPVHangarIv.available() || IvfFleet.available();
   }

   public static String missingText() {
      return "Ни Immersive Vehicles, ни IVF не загружены: ангар не работает.";
   }

   public static double[] size(String var0, String var1) {
      return isIvf(var0) ? IvfFleet.size(var1) : FLPVHangarIv.size(var0, var1);
   }

   public static FLPVHangarVehicles.Live spawn(
      ServerLevel var0,
      ServerPlayer var1,
      String var2,
      String var3,
      String var4,
      List<String> var5,
      String var6,
      double var7,
      double var9,
      double var11,
      float var13,
      boolean var14
   ) {
      if (var0 == null) {
         return null;
      } else if (isIvf(var2)) {
         return spawnIvf(var0, var3, var4, var5, var6, var7, var9, var11, var13, var14);
      } else {
         FLPVHangarIv.Spawned var15 = FLPVHangarIv.spawn(var0, var1, var2, var3, "", var7, var9, var11, var13, var14);
         if (var15 == null) {
            return null;
         } else {
            applyIvDamage(var15.veh(), var6);
            Entity var16 = var15.builderUuid() == null ? null : var0.getEntity(var15.builderUuid());
            if (var5 != null && !var5.isEmpty() && var1 != null) {
               FLPVHangarCustom.apply(var15.veh(), WrapperPlayer.getWrapperFor(var1), var5);
            }

            return new FLPVHangarVehicles.Live(var16, false, var15.veh());
         }
      }
   }

   public static FLPVHangarVehicles.Live spawnExhibit(
      ServerLevel var0, String var1, String var2, String var3, List<String> var4, double var5, double var7, double var9, float var11
   ) {
      if (var0 != null && isIvf(var1) && IvfFleet.canExhibit() && IvfFleet.hasModel(var2)) {
         List var12 = var4 == null ? null : IvfRules.kitIds(var4);
         Entity var13 = IvfFleet.spawnExhibit(var0, var2, var3 != null && !var3.isBlank() ? var3 : null, var12, var5, var7, var9, var11);
         return var13 == null ? null : new FLPVHangarVehicles.Live(var13, true);
      } else {
         return null;
      }
   }

   private static FLPVHangarVehicles.Live spawnIvf(
      ServerLevel var0, String var1, String var2, List<String> var3, String var4, double var5, double var7, double var9, float var11, boolean var12
   ) {
      if (IvfFleet.available() && IvfFleet.hasModel(var1)) {
         CompoundTag var13 = null;
         if (var4 != null && !var4.isBlank()) {
            try {
               var13 = TagParser.parseTag(var4);
            } catch (Exception var16) {
               LogManager.getLogger("flpv").warn("Hangar: the saved state of an IVF vehicle cannot be read, a new one is made", var16);
            }
         }

         List var14 = var3 == null ? null : IvfRules.kitIds(var3);
         Entity var15 = IvfFleet.spawn(var0, var1, var2 != null && !var2.isBlank() ? var2 : null, var14, var5, var7, var9, var11, var13);
         if (var15 == null) {
            return null;
         } else {
            if (var2 != null && !var2.isBlank() && !var2.equals(IvfFleet.paintId(var15))) {
               IvfFleet.setPaint(var15, var2);
            }

            if (var14 != null && !IvfFleet.kitIds(var15).equals(new LinkedHashSet(var14))) {
               IvfFleet.setKits(var15, var14);
            }

            if (var13 == null && var12) {
               IvfFleet.resupply(var15);
            }

            return new FLPVHangarVehicles.Live(var15, true);
         }
      } else {
         return null;
      }
   }

   public static FLPVHangarVehicles.Live find(ServerLevel var0, String var1) {
      if (var0 != null && var1 != null && !var1.isEmpty()) {
         try {
            UUID var2 = UUID.fromString(var1);
            Entity var3 = var0.getEntity(var2);
            if (var3 == null) {
               var3 = IvfFleet.find(var0, var2);
            }

            if (var3 == null || var3.isRemoved()) {
               return null;
            } else if (IvfFleet.isIvfVehicle(var3)) {
               return new FLPVHangarVehicles.Live(var3, true);
            } else {
               EntityVehicleF_Physics var4 = FLPVHangarIv.vehicleOf(var3);
               return var4 != null ? new FLPVHangarVehicles.Live(var3, false, var4) : null;
            }
         } catch (Throwable var5) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static FLPVHangarVehicles.Live nearest(ServerLevel var0, Vec3 var1, double var2) {
      FLPVHangarVehicles.Live var4 = null;
      double var5 = Double.MAX_VALUE;
      FLPVHangarIv.Spawned var7 = FLPVHangarIv.nearest(var0, var1, var2);
      if (var7 != null && var7.builderUuid() != null) {
         Entity var8 = var0.getEntity(var7.builderUuid());
         if (var8 != null) {
            var4 = new FLPVHangarVehicles.Live(var8, false, var7.veh());
            var5 = var8.position().distanceToSqr(var1);
         }
      }

      Entity var9 = IvfFleet.nearest(var0, var1, var2);
      if (var9 != null && var9.position().distanceToSqr(var1) < var5) {
         var4 = new FLPVHangarVehicles.Live(var9, true);
      }

      return var4;
   }

   public static FLPVHangarVehicles.Live ridden(ServerLevel var0, ServerPlayer var1) {
      Entity var2 = IvfFleet.ridden(var1);
      if (var2 != null) {
         return new FLPVHangarVehicles.Live(var2, true);
      } else {
         EntityVehicleF_Physics var3 = FLPVHangarIv.riddenBy(var1);
         if (var3 == null) {
            return null;
         } else {
            BuilderEntityExisting var4 = FLPVHangarIv.builderOf(var0, var3, var3.position.x, var3.position.y, var3.position.z);
            return var4 == null ? null : new FLPVHangarVehicles.Live(var4, false, var3);
         }
      }
   }

   public static boolean drives(ServerPlayer var0) {
      if (var0 != null && var0.getVehicle() != null) {
         try {
            Entity var1 = IvfFleet.ridden(var0);
            if (var1 != null) {
               return var1.getControllingPassenger() == var0;
            }
         } catch (Throwable var2) {
         }

         return FLPVHangarIv.drives(var0);
      } else {
         return false;
      }
   }

   public static String registryOf(FLPVHangarVehicles.Live var0) {
      if (var0.ivf()) {
         return "ivf";
      } else {
         EntityVehicleF_Physics var1 = ivOf(var0);
         return var1 != null && var1.definition != null ? ((JSONVehicle)var1.definition).packID + ":" + ((JSONVehicle)var1.definition).systemName : "";
      }
   }

   public static String subOf(FLPVHangarVehicles.Live var0) {
      if (var0.ivf()) {
         return IvfFleet.modelId(var0.entity());
      } else {
         EntityVehicleF_Physics var1 = ivOf(var0);
         return var1 != null && var1.subDefinition != null && var1.subDefinition.subName != null ? var1.subDefinition.subName : "";
      }
   }

   public static boolean isDestroyed(FLPVHangarVehicles.Live var0) {
      if (var0.ivf()) {
         return var0.entity().isRemoved() || IvfFleet.isDestroyed(var0.entity());
      } else {
         EntityVehicleF_Physics var1 = ivOf(var0);
         return var1 == null || FLPVHangarIv.isDestroyed(var1);
      }
   }

   public static Vec3 position(FLPVHangarVehicles.Live var0) {
      if (!var0.ivf()) {
         EntityVehicleF_Physics var1 = ivOf(var0);
         if (var1 != null) {
            return new Vec3(var1.position.x, var1.position.y, var1.position.z);
         }
      }

      return var0.entity().position();
   }

   public static float yawOf(FLPVHangarVehicles.Live var0) {
      if (!var0.ivf()) {
         EntityVehicleF_Physics var1 = ivOf(var0);
         if (var1 != null) {
            return FLPVHangarIv.yawOf(var1);
         }
      }

      return var0.entity().getYRot();
   }

   public static boolean otherRider(FLPVHangarVehicles.Live var0, ServerPlayer var1) {
      if (var0.ivf()) {
         return IvfFleet.hasOtherRider(var0.entity(), var1);
      } else {
         EntityVehicleF_Physics var2 = ivOf(var0);
         if (var2 == null) {
            return false;
         } else {
            try {
               for (APart var4 : var2.allParts) {
                  if (var4 instanceof PartSeat var5 && var5.rider != null && !var5.rider.getID().equals(var1.getUUID())) {
                     return true;
                  }
               }
            } catch (Throwable var6) {
            }

            return false;
         }
      }
   }

   public static String stateOf(FLPVHangarVehicles.Live var0) {
      if (!var0.ivf()) {
         return ivDamageState(var0.iv());
      } else {
         CompoundTag var1 = IvfFleet.save(var0.entity());
         return var1 == null ? null : var1.toString();
      }
   }

   static String ivDamageState(EntityVehicleF_Physics var0) {
      try {
         if (var0 != null && var0.definition != null && ((JSONVehicle)var0.definition).general != null && ((JSONVehicle)var0.definition).general.health > 0) {
            double var1 = Math.max(0.0, Math.min(1.0, var0.damageVar.currentValue / ((JSONVehicle)var0.definition).general.health));
            return var1 <= 0.0 ? "" : "ivdmg:" + var1;
         } else {
            return "";
         }
      } catch (Throwable var3) {
         return "";
      }
   }

   private static void applyIvDamage(EntityVehicleF_Physics var0, String var1) {
      if (var0 != null && var1 != null && var1.startsWith("ivdmg:")) {
         try {
            double var2 = Math.max(0.0, Math.min(0.95, Double.parseDouble(var1.substring("ivdmg:".length()))));
            var0.damageVar.setTo(var2 * ((JSONVehicle)var0.definition).general.health, false);
         } catch (Throwable var4) {
         }
      }
   }

   public static void remove(FLPVHangarVehicles.Live var0) {
      if (var0.ivf()) {
         IvfFleet.remove(var0.entity());
      } else {
         EntityVehicleF_Physics var1 = ivOf(var0);
         if (var1 != null) {
            FLPVHangarIv.remove(var1);
         }
      }
   }

   public static void lockForDisplay(FLPVHangarVehicles.Live var0) {
      if (var0.ivf()) {
         IvfFleet.setDisplayMode(var0.entity(), true);
      } else {
         EntityVehicleF_Physics var1 = ivOf(var0);
         if (var1 != null) {
            FLPVHangarIv.lockForDisplay(var1);
         }
      }
   }

   public static boolean seatDriver(FLPVHangarVehicles.Live var0, ServerPlayer var1) {
      if (var0.ivf()) {
         return IvfFleet.seatDriver(var0.entity(), var1);
      } else {
         EntityVehicleF_Physics var2 = ivOf(var0);
         return var2 != null && FLPVHangarIv.seatDriver(var2, var1);
      }
   }

   public record Live(Entity entity, boolean ivf, EntityVehicleF_Physics iv) {
      public Live(Entity var1, boolean var2) {
         this(var1, var2, null);
      }

      public UUID uuid() {
         return this.entity == null ? null : this.entity.getUUID();
      }

      public String uuidText() {
         return this.entity == null ? "" : this.entity.getUUID().toString();
      }
   }
}
