package com.flpv.haul;

import com.flpv.data.FLPVTeam;
import com.flpv.ivf.IvfFleet;
import com.flpv.server.FLPVServerEvents;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Predicate;
import mcinterface1201.BuilderEntityExisting;
import mcinterface1201.InterfaceInterface;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.baseclasses.RotationMatrix;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.jsondefs.JSONPart;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import org.joml.Matrix3d;
import org.joml.Quaterniond;

public final class FLPVHaulVehicles {
   private static final Map<Integer, WeakReference<Entity>> IVF_SEEN = new HashMap<>();
   private static final Map<Integer, Integer> CARGO_SENT = new HashMap<>();

   private FLPVHaulVehicles() {
   }

   private static boolean available() {
      try {
         return ModList.get().isLoaded("mts");
      } catch (Throwable var1) {
         return false;
      }
   }

   private static boolean isCargo(EntityVehicleF_Physics var0) {
      if (var0 != null && var0.definition != null) {
         String var1 = (((JSONVehicle)var0.definition).systemName + " " + (var0.subDefinition != null ? var0.subDefinition.name : "")).toLowerCase(Locale.ROOT);

         for (String var3 : FLPVHaul.config().cargoVehicleKeys) {
            if (var3 != null && !var3.isBlank() && var1.contains(var3.toLowerCase(Locale.ROOT))) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static EntityVehicleF_Physics vehicleOf(Entity var0) {
      if (var0 instanceof BuilderEntityExisting var1) {
         return InterfaceInterface.toInternal(var1) instanceof EntityVehicleF_Physics var3 ? var3 : null;
      } else {
         return null;
      }
   }

   private static double[] ivfBed(Entity var0) {
      if (var0 != null && !var0.isRemoved() && IvfFleet.available()) {
         double[] var1 = IvfFleet.cargoBed(var0);
         return var1 != null && var1.length >= 4 ? var1 : null;
      } else {
         return null;
      }
   }

   public static FLPVHaulVehicles.Truck find(ServerLevel var0, int var1) {
      try {
         Entity var2 = var0.getEntity(var1);
         if (var2 == null || var2.isRemoved()) {
            return null;
         } else if (ivfBed(var2) != null) {
            IVF_SEEN.put(var1, new WeakReference<>(var2));
            return new FLPVHaulVehicles.Truck(var1, var2, null, true);
         } else if (!available()) {
            return null;
         } else {
            EntityVehicleF_Physics var3 = vehicleOf(var2);
            return var3 == null ? null : new FLPVHaulVehicles.Truck(var1, var2, var3, false);
         }
      } catch (Throwable var4) {
         return null;
      }
   }

   public static FLPVHaulVehicles.State state(ServerLevel var0, int var1) {
      try {
         FLPVHaulVehicles.Truck var2 = find(var0, var1);
         if (var2 == null) {
            WeakReference var3 = IVF_SEEN.get(var1);
            Entity var4 = var3 == null ? null : (Entity)var3.get();
            return var4 != null && IvfFleet.isWreck(var4) ? FLPVHaulVehicles.State.WRECKED : FLPVHaulVehicles.State.GONE;
         } else if (var2.ivf()) {
            return IvfFleet.isDestroyed(var2.builder()) ? FLPVHaulVehicles.State.WRECKED : FLPVHaulVehicles.State.ALIVE;
         } else if (var2.veh().outOfHealth) {
            return FLPVHaulVehicles.State.WRECKED;
         } else {
            return hasBody(var2) ? FLPVHaulVehicles.State.ALIVE : FLPVHaulVehicles.State.NO_BODY;
         }
      } catch (Throwable var5) {
         return FLPVHaulVehicles.State.GONE;
      }
   }

   public static FLPVHaulVehicles.Truck nearest(ServerLevel var0, Vec3 var1, double var2) {
      return nearest(var0, var1, var2, null);
   }

   public static FLPVHaulVehicles.Truck nearest(ServerLevel var0, Vec3 var1, double var2, Predicate<FLPVHaulVehicles.Truck> var4) {
      try {
         FLPVHaul.Config var5 = FLPVHaul.config();
         FLPVHaulVehicles.Truck var6 = null;
         double var7 = var2 * var2;
         if (available()) {
            for (BuilderEntityExisting var10 : var0.getEntitiesOfClass(BuilderEntityExisting.class, new AABB(var1, var1).inflate(var2 + 8.0))) {
               if (!var10.isRemoved()) {
                  EntityVehicleF_Physics var11 = vehicleOf(var10);
                  if (var11 != null && !var11.outOfHealth && isCargo(var11)) {
                     FLPVHaulVehicles.Truck var12 = new FLPVHaulVehicles.Truck(var10.getId(), var10, var11, false);
                     if (var4 == null || var4.test(var12)) {
                        Vec3 var13 = bedPoint(var12, 0.0, var5.bedY, (var5.bedFront + var5.bedBack) / 2.0);
                        double var14 = var13.distanceToSqr(var1);
                        if (var14 < var7) {
                           var7 = var14;
                           var6 = var12;
                        }
                     }
                  }
               }
            }
         }

         if (IvfFleet.available()) {
            for (Entity var18 : var0.getEntitiesOfClass(Entity.class, new AABB(var1, var1).inflate(var2 + 8.0), var0x -> !var0x.isRemoved())) {
               double[] var19 = ivfBed(var18);
               if (var19 != null && !IvfFleet.isDestroyed(var18)) {
                  FLPVHaulVehicles.Truck var20 = new FLPVHaulVehicles.Truck(var18.getId(), var18, null, true);
                  if (var4 == null || var4.test(var20)) {
                     Vec3 var21 = bedPoint(var20, 0.0, var19[0], (var19[1] + var19[2]) / 2.0);
                     double var22 = var21.distanceToSqr(var1);
                     if (var22 < var7) {
                        var7 = var22;
                        var6 = var20;
                     }
                  }
               }
            }
         }

         return var6;
      } catch (Throwable var16) {
         return null;
      }
   }

   public static double speed(FLPVHaulVehicles.Truck var0) {
      try {
         return var0.ivf() ? IvfFleet.speed(var0.builder()) / 20.0 : Math.abs(var0.veh().velocity);
      } catch (Throwable var2) {
         return 0.0;
      }
   }

   public static FLPVTeam team(FLPVHaulVehicles.Truck var0) {
      try {
         UUID var1 = var0.ivf() ? var0.builder().getUUID() : var0.veh().uniqueUUID;
         FLPVTeam var2 = FLPVServerEvents.VEHICLE_TEAMS.get(var1);
         return var2 == null ? FLPVTeam.NONE : var2;
      } catch (Throwable var3) {
         return FLPVTeam.NONE;
      }
   }

   public static boolean hasBody(FLPVHaulVehicles.Truck var0) {
      try {
         if (var0.ivf()) {
            return true;
         }

         if (var0.veh().allParts != null) {
            for (APart var2 : var0.veh().allParts) {
               if (var2 != null
                  && var2.definition != null
                  && ((JSONPart)var2.definition).systemName != null
                  && ((JSONPart)var2.definition).systemName.toLowerCase(Locale.ROOT).contains("kuzov")) {
                  return true;
               }
            }
         }
      } catch (Throwable var3) {
      }

      return false;
   }

   public static double[] bed(FLPVHaulVehicles.Truck var0) {
      FLPVHaul.Config var1 = FLPVHaul.config();
      if (var0 != null && var0.ivf()) {
         double[] var2 = ivfBed(var0.builder());
         if (var2 != null) {
            return new double[]{var2[0] + 0.02, var2[1], var2[2]};
         }
      }

      return new double[]{var1.bedY, var1.bedFront, var1.bedBack};
   }

   public static Vec3 bedPoint(FLPVHaulVehicles.Truck var0, double var1, double var3, double var5) {
      if (var0.ivf()) {
         Vec3 var8 = IvfFleet.worldPoint(var0.builder(), -var1, var3, var5);
         return var8 != null ? var8 : var0.builder().position();
      } else {
         Point3D var7 = new Point3D(var1, var3, var5);
         var0.veh().orientation.rotate(var7);
         return new Vec3(var0.veh().position.x + var7.x, var0.veh().position.y + var7.y, var0.veh().position.z + var7.z);
      }
   }

   public static double[] renderPose(Entity var0, float var1) {
      if (var0 == null || var0.isRemoved()) {
         return null;
      } else if (IvfFleet.isIvfVehicle(var0)) {
         return IvfFleet.renderedPose(var0, var1);
      } else if (!available()) {
         return null;
      } else {
         try {
            EntityVehicleF_Physics var2 = vehicleOf(var0);
            if (var2 == null) {
               return null;
            } else {
               double var3 = var1;
               double var5 = var2.prevPosition.x + (var2.position.x - var2.prevPosition.x) * var3;
               double var7 = var2.prevPosition.y + (var2.position.y - var2.prevPosition.y) * var3;
               double var9 = var2.prevPosition.z + (var2.position.z - var2.prevPosition.z) * var3;
               RotationMatrix var11 = new RotationMatrix();
               var2.getInterpolatedOrientation(var11, var3);
               Point3D var12 = var11.rotate(new Point3D(1.0, 0.0, 0.0));
               Point3D var13 = var11.rotate(new Point3D(0.0, 1.0, 0.0));
               Point3D var14 = var11.rotate(new Point3D(0.0, 0.0, 1.0));
               Quaterniond var15 = new Matrix3d(var12.x, var12.y, var12.z, var13.x, var13.y, var13.z, var14.x, var14.y, var14.z)
                  .getNormalizedRotation(new Quaterniond());
               return new double[]{var5, var7, var9, var15.x, var15.y, var15.z, var15.w};
            }
         } catch (Throwable var16) {
            return null;
         }
      }
   }

   public static float yawOf(FLPVHaulVehicles.Truck var0) {
      if (var0.ivf()) {
         float var2 = IvfFleet.headingYaw(var0.builder());
         return Float.isNaN(var2) ? var0.builder().getYRot() : var2;
      } else {
         Point3D var1 = new Point3D(0.0, 0.0, 1.0);
         var0.veh().orientation.rotate(var1);
         return (float)Math.toDegrees(Math.atan2(-var1.x, var1.z));
      }
   }

   public static void syncCargo(MinecraftServer var0, Map<Integer, Integer> var1) {
      if (!var1.isEmpty() || !CARGO_SENT.isEmpty()) {
         try {
            for (Entry var3 : var1.entrySet()) {
               if (!((Integer)var3.getValue()).equals(CARGO_SENT.get(var3.getKey()))) {
                  Entity var4 = entityOf(var0, (Integer)var3.getKey());
                  if (var4 != null && ivfBed(var4) != null) {
                     IvfFleet.setCargo(var4, (Integer)var3.getValue());
                     CARGO_SENT.put((Integer)var3.getKey(), (Integer)var3.getValue());
                  }
               }
            }

            Iterator var6 = CARGO_SENT.entrySet().iterator();

            while (var6.hasNext()) {
               Entry var7 = (Entry)var6.next();
               if (!var1.containsKey(var7.getKey())) {
                  Entity var8 = entityOf(var0, (Integer)var7.getKey());
                  if (var8 != null && ivfBed(var8) != null) {
                     IvfFleet.setCargo(var8, 0);
                  }

                  var6.remove();
               }
            }

            if (IVF_SEEN.size() > 64) {
               IVF_SEEN.values().removeIf(var0x -> var0x.get() == null);
            }
         } catch (Throwable var5) {
         }
      }
   }

   private static Entity entityOf(MinecraftServer var0, int var1) {
      for (ServerLevel var3 : var0.getAllLevels()) {
         Entity var4 = var3.getEntity(var1);
         if (var4 != null) {
            return var4;
         }
      }

      return null;
   }

   public static void resetForTests() {
      IVF_SEEN.clear();
      CARGO_SENT.clear();
   }

   public static enum State {
      ALIVE,
      WRECKED,
      GONE,
      NO_BODY;
   }

   public record Truck(int entityId, Entity builder, EntityVehicleF_Physics veh, boolean ivf) {
      public Truck(int var1, Entity var2, EntityVehicleF_Physics var3) {
         this(var1, var2, var3, false);
      }
   }
}
