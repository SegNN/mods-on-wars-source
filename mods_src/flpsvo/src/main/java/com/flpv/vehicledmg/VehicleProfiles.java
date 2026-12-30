package com.flpv.vehicledmg;

import com.flpv.vehicledmg.model.ClassProfile;
import com.flpv.vehicledmg.model.VehicleClass;
import com.flpv.vehicledmg.model.VehicleClassifier;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.entities.components.AEntityE_Interactable;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.entities.instances.PartGroundDevice;
import minecrafttransportsimulator.entities.instances.PartGun;
import minecrafttransportsimulator.jsondefs.AJSONInteractableEntity;
import minecrafttransportsimulator.jsondefs.JSONCollisionGroup;
import minecrafttransportsimulator.jsondefs.JSONPart;
import minecrafttransportsimulator.jsondefs.JSONVehicle;

public final class VehicleProfiles {
   private static final Map<String, VehicleClass> CLASSES = new ConcurrentHashMap<>();
   private static final Map<String, VehicleProfiles.HullExtents> EXTENTS = new ConcurrentHashMap<>();

   private VehicleProfiles() {
   }

   public static void clearCaches() {
      CLASSES.clear();
      EXTENTS.clear();
   }

   public static String modelId(EntityVehicleF_Physics var0) {
      return packId(var0) + ":" + systemName(var0);
   }

   public static String packId(EntityVehicleF_Physics var0) {
      return var0.definition != null && ((JSONVehicle)var0.definition).packID != null ? ((JSONVehicle)var0.definition).packID : "";
   }

   public static String systemName(EntityVehicleF_Physics var0) {
      return var0.definition != null && ((JSONVehicle)var0.definition).systemName != null ? ((JSONVehicle)var0.definition).systemName : "";
   }

   public static double maxHealth(AEntityE_Interactable<?> var0) {
      try {
         return ((AJSONInteractableEntity)var0.definition).general.health;
      } catch (Throwable var2) {
         return 0.0;
      }
   }

   public static VehicleClass classOf(EntityVehicleF_Physics var0) {
      String var1 = modelId(var0);
      VehicleClass var2 = CLASSES.get(var1);
      if (var2 == null) {
         var2 = detect(var0);
         CLASSES.put(var1, var2);
      }

      return VehicleDamageSettings.get().classFor(packId(var0), systemName(var0), var2);
   }

   public static ClassProfile profile(EntityVehicleF_Physics var0) {
      VehicleClass var1 = CLASSES.get(modelId(var0));
      if (var1 == null) {
         var1 = detect(var0);
         CLASSES.put(modelId(var0), var1);
      }

      return VehicleDamageSettings.get().profileFor(packId(var0), systemName(var0), var1);
   }

   private static VehicleClass detect(EntityVehicleF_Physics var0) {
      double var1 = 0.0;
      double var3 = 0.0;
      boolean var5 = false;
      boolean var6 = false;
      int var7 = 0;
      int var8 = 0;

      try {
         if (((JSONVehicle)var0.definition).motorized != null) {
            var1 = ((JSONVehicle)var0.definition).motorized.emptyMass;
            var5 = ((JSONVehicle)var0.definition).motorized.isAircraft;
         }

         if (((JSONVehicle)var0.definition).collisionGroups != null) {
            for (JSONCollisionGroup var10 : ((JSONVehicle)var0.definition).collisionGroups) {
               var3 = Math.max(var3, (double)Math.max(var10.armorThickness, 0.0F));
            }
         }

         for (APart var13 : var0.allParts) {
            if (var13 instanceof PartGroundDevice && ((JSONPart)var13.definition).ground != null) {
               if (((JSONPart)var13.definition).ground.isTread) {
                  var6 = true;
               } else {
                  var7++;
               }
            } else if (var13 instanceof PartGun && ((JSONPart)var13.definition).gun != null && !((JSONPart)var13.definition).gun.handHeld) {
               var8++;
            }
         }
      } catch (Throwable var11) {
      }

      return VehicleClassifier.classify(new VehicleClassifier.Input(packId(var0), systemName(var0), var1, var3, var5, var6, var7, var8, maxHealth(var0)));
   }

   public static VehicleProfiles.HullExtents extents(EntityVehicleF_Physics var0) {
      String var1 = modelId(var0);
      VehicleProfiles.HullExtents var2 = EXTENTS.get(var1);
      if (var2 == null) {
         var2 = computeExtents(var0);
         if (!var2.placeholder) {
            EXTENTS.put(var1, var2);
         }
      }

      return var2;
   }

   private static VehicleProfiles.HullExtents computeExtents(EntityVehicleF_Physics var0) {
      double var1 = Double.MAX_VALUE;
      double var3 = Double.MAX_VALUE;
      double var5 = Double.MAX_VALUE;
      double var7 = -Double.MAX_VALUE;
      double var9 = -Double.MAX_VALUE;
      double var11 = -Double.MAX_VALUE;
      int var13 = 0;

      try {
         for (BoundingBox var15 : var0.collisionBoxes) {
            if (var15.groupDef != null && var15.localCenter != null) {
               var1 = Math.min(var1, var15.localCenter.x - var15.widthRadius);
               var7 = Math.max(var7, var15.localCenter.x + var15.widthRadius);
               var3 = Math.min(var3, var15.localCenter.y - var15.heightRadius);
               var9 = Math.max(var9, var15.localCenter.y + var15.heightRadius);
               var5 = Math.min(var5, var15.localCenter.z - var15.depthRadius);
               var11 = Math.max(var11, var15.localCenter.z + var15.depthRadius);
               var13++;
            }
         }
      } catch (Throwable var16) {
      }

      if (var13 == 0) {
         double var17 = 1.5;
         return new VehicleProfiles.HullExtents(0.0, 1.0, 0.0, var17, var17, var17 * 2.0, true);
      } else {
         return new VehicleProfiles.HullExtents(
            (var1 + var7) / 2.0,
            (var3 + var9) / 2.0,
            (var5 + var11) / 2.0,
            Math.max(0.3, (var7 - var1) / 2.0),
            Math.max(0.3, (var9 - var3) / 2.0),
            Math.max(0.3, (var11 - var5) / 2.0)
         );
      }
   }

   public static final class HullExtents {
      public final double cx;
      public final double cy;
      public final double cz;
      public final double hx;
      public final double hy;
      public final double hz;
      public final boolean placeholder;

      HullExtents(double var1, double var3, double var5, double var7, double var9, double var11) {
         this(var1, var3, var5, var7, var9, var11, false);
      }

      HullExtents(double var1, double var3, double var5, double var7, double var9, double var11, boolean var13) {
         this.placeholder = var13;
         this.cx = var1;
         this.cy = var3;
         this.cz = var5;
         this.hx = var7;
         this.hy = var9;
         this.hz = var11;
      }
   }
}
