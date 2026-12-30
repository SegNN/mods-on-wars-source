package com.flpv.vehicledmg;

import com.flpv.vehicledmg.model.ClassProfile;
import com.flpv.vehicledmg.model.FaceResolver;
import com.flpv.vehicledmg.model.ModelOverride;
import com.flpv.vehicledmg.model.Surface;
import com.flpv.vehicledmg.model.ZoneSpec;
import com.flpv.vehicledmg.model.ZoneType;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.baseclasses.BoundingBoxHitResult;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.components.AEntityF_Multipart;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.entities.instances.PartEngine;
import minecrafttransportsimulator.entities.instances.PartGroundDevice;
import minecrafttransportsimulator.entities.instances.PartGroundDeviceFake;
import minecrafttransportsimulator.entities.instances.PartGun;
import minecrafttransportsimulator.entities.instances.PartInteractable;
import minecrafttransportsimulator.entities.instances.PartSeat;
import minecrafttransportsimulator.jsondefs.AJSONPartProvider;
import minecrafttransportsimulator.jsondefs.JSONCollisionGroup;
import minecrafttransportsimulator.jsondefs.JSONPart;

public final class ZoneResolver {
   private static Field fakeMasterField;
   private static boolean fakeFieldResolved;

   private ZoneResolver() {
   }

   public static PartGroundDevice realDevice(PartGroundDevice var0) {
      if (!(var0 instanceof PartGroundDeviceFake)) {
         return var0;
      } else {
         if (!fakeFieldResolved) {
            fakeFieldResolved = true;

            try {
               fakeMasterField = PartGroundDeviceFake.class.getDeclaredField("masterPart");
               fakeMasterField.setAccessible(true);
            } catch (Throwable var3) {
               fakeMasterField = null;
            }
         }

         if (fakeMasterField != null) {
            try {
               Object var1 = fakeMasterField.get(var0);
               if (var1 instanceof PartGroundDevice) {
                  return (PartGroundDevice)var1;
               }
            } catch (Throwable var2) {
            }
         }

         return var0;
      }
   }

   public static List<ZoneResolver.Resolved> resolve(EntityVehicleF_Physics var0, Collection<BoundingBoxHitResult> var1, Point3D var2, VehicleState var3) {
      ArrayList var4 = new ArrayList();
      if (var1 == null) {
         return var4;
      } else {
         ClassProfile var5 = VehicleProfiles.profile(var0);
         VehicleProfiles.HullExtents var6 = VehicleProfiles.extents(var0);
         ModelOverride var7 = VehicleDamageSettings.get().override(VehicleProfiles.packId(var0), VehicleProfiles.systemName(var0));
         Point3D var8 = var2 == null ? new Point3D(0.0, 0.0, -1.0) : var2.copy().reOrigin(var0.orientation);

         for (BoundingBoxHitResult var10 : var1) {
            if (var10 != null && var10.box != null) {
               ZoneResolver.Resolved var11 = resolveOne(var0, var10, var8, var2, var5, var6, var7, var3);
               var11.surface = rebuildIndex(var11.surface, var4.size());
               var4.add(var11);
            }
         }

         return var4;
      }
   }

   private static Surface rebuildIndex(Surface var0, int var1) {
      return new Surface(var0.zone, var0.material, var0.thicknessMm, var0.hullFactor, var0.chip, var0.cosIncidence, var0.passThrough, var1, var0.label);
   }

   private static ZoneResolver.Resolved resolveOne(
      EntityVehicleF_Physics var0,
      BoundingBoxHitResult var1,
      Point3D var2,
      Point3D var3,
      ClassProfile var4,
      VehicleProfiles.HullExtents var5,
      ModelOverride var6,
      VehicleState var7
   ) {
      ZoneResolver.Resolved var8 = new ZoneResolver.Resolved();
      var8.box = var1.box;
      var8.hit = var1.position;
      Object var9 = var0.getPartWithBox(var1.box);
      if (var9 instanceof PartGroundDevice) {
         var9 = realDevice((PartGroundDevice)var9);
      }

      var8.part = (APart)var9;
      var8.owner = (AEntityF_Multipart<?>)(var9 != null ? var9 : var0);
      JSONCollisionGroup var10 = var1.box.groupDef;
      int var11 = 0;
      if (var10 != null) {
         try {
            var11 = ((AJSONPartProvider)var8.owner.definition).collisionGroups.indexOf(var10) + 1;
         } catch (Throwable var22) {
         }
      }

      var8.groupIdx = Math.max(0, var11);
      var8.ownerKey = VehicleState.ownerKey((APart)var9);
      Point3D var12 = var1.position.copy().subtract(var0.position).reOrigin(var0.orientation);
      FaceResolver.Face var13 = FaceResolver.resolve(var12.x, var12.y, var12.z, var5.cx, var5.cy, var5.cz, var5.hx, var5.hy, var5.hz);
      ModelOverride.GroupOverride var15 = var9 == null && var6 != null ? var6.groupsOrEmpty().get(var8.groupIdx) : null;
      ZoneType var14;
      if (var15 != null && var15.zone != null) {
         var14 = var15.zone;
      } else {
         var14 = classify(var0, (APart)var9, var10, var4, var13, var12, var5);
      }

      if (var4.panelAsArmor && (var14 == ZoneType.PANEL || var14 == ZoneType.HULL && var10 != null) && (var15 == null || var15.zone == null)) {
         var14 = var13.zone;
      }

      boolean var16 = var14.isArmor() && var14 != ZoneType.TURRET;
      double var17;
      if (var16) {
         if (var14 != var13.zone && (var15 == null || var15.zone == null)) {
            var14 = var13.zone;
         }

         var17 = FaceResolver.cosIncidence(var13, var2.x, var2.y, var2.z);
      } else if (var14 != ZoneType.GLASS && var14 != ZoneType.PANEL && var14 != ZoneType.DOOR) {
         var17 = axisCos(var1, var3);
      } else {
         var17 = FaceResolver.cosIncidence(var13, var2.x, var2.y, var2.z);
      }

      ZoneSpec var19 = var4.zone(var14).copy();
      if (var15 != null) {
         var15.asZoneOverride().applyTo(var19);
      }

      double var20 = var8.groupKey() != null ? var7.group(var8.groupKey()) : 0.0;
      var8.zone = var14;
      var8.label = labelOf((APart)var9, var10, var8.groupIdx);
      var8.surface = Surface.of(var14, var19, var20, var17, -1, var8.label);
      if (var14 == ZoneType.DOOR && isTotaled(var8)) {
         var8.surface = new Surface(var14, var19.material, 0.0, var19.hullFactor, var19.chip, var17, true, -1, var8.label + " (разрушена)");
      }

      return var8;
   }

   private static boolean isTotaled(ZoneResolver.Resolved var0) {
      try {
         if (var0.groupIdx > 0 && var0.box.groupDef != null && var0.box.groupDef.health > 0) {
            String var1 = "collision_" + var0.groupIdx + "_totaled";
            return var0.owner.containsVariable(var1) && var0.owner.getOrCreateVariable(var1).isActive;
         } else {
            return false;
         }
      } catch (Throwable var2) {
         return false;
      }
   }

   static ZoneType classify(
      EntityVehicleF_Physics var0,
      APart var1,
      JSONCollisionGroup var2,
      ClassProfile var3,
      FaceResolver.Face var4,
      Point3D var5,
      VehicleProfiles.HullExtents var6
   ) {
      if (var1 instanceof PartGroundDevice) {
         return ZoneType.WHEEL;
      } else if (var1 instanceof PartEngine) {
         return ZoneType.ENGINE;
      } else if (!(var1 instanceof PartGun)) {
         if (var1 instanceof PartInteractable || var1 instanceof PartSeat) {
            return ZoneType.INTERNAL;
         } else if (var2 == null) {
            return ZoneType.HULL;
         } else if (var2.armorThickness > 0.0F) {
            return isGlassBand(var3, var4, var5, var6) ? ZoneType.GLASS : var4.zone;
         } else if (var2.health > 0) {
            return ZoneType.DOOR;
         } else {
            return isGlassBand(var3, var4, var5, var6) ? ZoneType.GLASS : ZoneType.PANEL;
         }
      } else {
         return var2 == null || !(var2.armorThickness > 0.0F) && !(var2.heatArmorThickness > 0.0F) ? ZoneType.WEAPON : ZoneType.TURRET;
      }
   }

   private static boolean isGlassBand(ClassProfile var0, FaceResolver.Face var1, Point3D var2, VehicleProfiles.HullExtents var3) {
      double var4 = var3.hy * 2.0;
      double var6 = var3.hz * 2.0;
      double var8 = var4 > 1.0E-6 ? (var2.y - (var3.cy - var3.hy)) / var4 : 0.0;
      double var10 = var6 > 1.0E-6 ? (var2.z - (var3.cz - var3.hz)) / var6 : 0.0;
      return var0.glass.isGlass(var1.zone, var2.x, var2.y, var2.z, var8, var10);
   }

   private static double axisCos(BoundingBoxHitResult var0, Point3D var1) {
      if (var0.side != null && var1 != null) {
         double var2 = Math.sqrt(var1.x * var1.x + var1.y * var1.y + var1.z * var1.z);
         if (var2 < 1.0E-9) {
            return 1.0;
         } else {
            double var4 = (var1.x * var0.side.xOffset + var1.y * var0.side.yOffset + var1.z * var0.side.zOffset) / var2;
            double var6 = Math.sqrt(var0.side.xOffset * var0.side.xOffset + var0.side.yOffset * var0.side.yOffset + var0.side.zOffset * var0.side.zOffset);
            return var6 < 1.0E-9 ? 1.0 : Math.min(1.0, Math.abs(var4 / var6));
         }
      } else {
         return 1.0;
      }
   }

   private static String labelOf(APart var0, JSONCollisionGroup var1, int var2) {
      StringBuilder var3 = new StringBuilder();
      if (var0 != null) {
         String var4 = var0.definition != null && ((JSONPart)var0.definition).systemName != null
            ? ((JSONPart)var0.definition).systemName
            : var0.getClass().getSimpleName();
         var3.append(var4.toLowerCase(Locale.ROOT));
      }

      if (var2 > 0) {
         if (var3.length() > 0) {
            var3.append(' ');
         }

         var3.append('g').append(var2);
         if (var1 != null && var1.applyAfter != null && !var1.applyAfter.isEmpty()) {
            var3.append(':').append(var1.applyAfter);
         }
      }

      return var3.toString();
   }

   public static final class Resolved {
      public Surface surface;
      public ZoneType zone;
      public APart part;
      public AEntityF_Multipart<?> owner;
      public BoundingBox box;
      public int groupIdx;
      public String ownerKey = "v";
      public Point3D hit;
      public String label = "";

      public String groupKey() {
         return this.groupIdx > 0 ? this.ownerKey + "." + this.groupIdx : null;
      }
   }
}
