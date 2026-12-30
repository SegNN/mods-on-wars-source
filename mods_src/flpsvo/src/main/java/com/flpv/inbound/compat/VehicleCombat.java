package com.flpv.inbound.compat;

import com.flpv.compat.c4.FLPVC4Blast;
import com.flpv.inbound.Inbound;
import com.flpv.inbound.compat.mc120.LevelTickEvent;
import com.flpv.inbound.nuclear.model.BlastModel;
import com.flpv.inbound.nuclear.world.BlastBody;
import com.flpv.inbound.registry.ModDamageTypes;
import com.flpv.inbound.util.Terrain;
import com.flpv.inbound.warhead.Warheads;
import com.flpv.server.combat.FLPVBlastZones;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.fml.ModList;

public final class VehicleCombat {
   private static final int FLIGHT_TICKS = 20;
   private static final int SEPARATION_TICKS = 3;
   private static final int BLAST_WAKE_TICKS = 80;
   private static final Map<ServerLevel, PriorityQueue<VehicleCombat.PendingDamage>> PENDING = new HashMap<>();
   private static final Map<Entity, Long> BLAST_WAKE = new WeakHashMap<>();
   private static final Map<Entity, Long> VEHICLE_JOIN = new WeakHashMap<>();
   private static boolean warned;

   private VehicleCombat() {
   }

   public static void tick(LevelTickEvent.Post var0) {
      if (var0.getLevel() instanceof ServerLevel var2) {
         PriorityQueue var3 = PENDING.get(var2);
         if (var3 != null) {
            while (!var3.isEmpty() && ((VehicleCombat.PendingDamage)var3.element()).tick() <= var2.getGameTime()) {
               VehicleCombat.PendingDamage var4 = (VehicleCombat.PendingDamage)var3.remove();
               if (var4.vehicle().isAlive() && var2.getEntity(var4.vehicle().getUUID()) == var4.vehicle()) {
                  var4.damage().run();
               }
            }

            if (var3.isEmpty()) {
               PENDING.remove(var2);
            }
         }
      }
   }

   public static void unload(Unload var0) {
      if (var0.getLevel() instanceof ServerLevel var2) {
         PENDING.remove(var2);
         BLAST_WAKE.keySet().removeIf(var1 -> var1.level() == var2);
         VEHICLE_JOIN.keySet().removeIf(var1 -> var1.level() == var2);
      }
   }

   public static void join(EntityJoinLevelEvent var0) {
      if (var0.getLevel() instanceof ServerLevel var2
         && (isIvf(var0.getEntity()) || var0.getEntity().getClass().getName().startsWith("mcinterface1201.BuilderEntity"))) {
         VEHICLE_JOIN.put(var0.getEntity(), var2.getGameTime());
      }
   }

   public static boolean presentAtBlast(Entity var0, long var1) {
      return VEHICLE_JOIN.getOrDefault(var0, Long.MAX_VALUE) <= var1;
   }

   public static boolean airborneFromBlast(Entity var0) {
      return var0.level() instanceof ServerLevel var2 && BLAST_WAKE.getOrDefault(var0, Long.MIN_VALUE) > var2.getGameTime();
   }

   public static void markGroundWake(Entity vehicle) {
      if(vehicle.level() instanceof ServerLevel server)
         BLAST_WAKE.merge(vehicle,server.getGameTime()+35L,Math::max);
   }

   public static void externalExplosion(Detonate var0) {
      if (ModList.get().isLoaded("ivf") && var0.getLevel() instanceof ServerLevel var2) {
         Explosion var3 = var0.getExplosion();
         if (!(Warheads.chargeOf(var3) > 0.0)
            && !var3.getDamageSource().is(ModDamageTypes.NUCLEAR_BLAST)
            && !var3.getDamageSource().is(ModDamageTypes.PLAYER_NUCLEAR_BLAST)) {
            try {
               VehicleCombat.Native var4 = VehicleCombat.Native.INSTANCE;
               double var5 = ((Number)var4.power.invoke(null, var3)).doubleValue();
               double var7 = ((Number)var4.charge.invoke(null, var3.getDamageSource())).doubleValue();
               double var9 = var7 > 0.0 ? var7 : 4.0 * Math.pow(var5 / 4.0, 3.0);
               if (FLPVC4Blast.inBlast()) {
                  var9 *= 0.2;
               }

               Vec3 var11 = var3.getPosition();
               BlastBody.Wave var12 = chemical(var11, var9);

               for (Entity var14 : var2.getEntities((Entity)null, AABB.ofSize(var11, var5 * 4.0, var5 * 4.0, var5 * 4.0))) {
                  if (isIvf(var14) && var14.isAlive() && !FLPVBlastZones.inBase(var14)) {
                     double var15 = vehicleExposure(var2, var14, var14.getBoundingBox().getCenter(), var11, false);
                     if (var15 > 0.0) {
                        // LOWEST runs after VehicleExplosions and MineBlast. Keep the aircraft
                        // and emplacement paths, leave ground momentum to the IVF handler.
                        if(!(var14 instanceof ivf.forge.vehicle.HumveeEntity)
                           && !(var14 instanceof ivf.forge.vehicle.Bmp2Entity))
                           impulse(var14, var12, var15, var4);
                     }
                  }
               }
            } catch (ReflectiveOperationException | LinkageError var17) {
               warn(var17);
            }
         }
      }
   }

   private static BlastBody.Wave chemical(final Vec3 var0, final double var1) {
      return new BlastBody.Wave() {
         @Override
         public Vec3 centre() {
            return var0;
         }

         @Override
         public double overpressureKpa(Vec3 var1x) {
            return BlastModel.surfaceOverpressureKpa(Math.max(0.1, var1x.distanceTo(var0)), var1);
         }

         @Override
         public double dynamicPressureKpa(Vec3 var1x) {
            return BlastModel.dynamicPressureKpa(this.overpressureKpa(var1x));
         }

         @Override
         public double windSpeed(Vec3 var1x) {
            return BlastModel.windSpeed(this.overpressureKpa(var1x));
         }

         @Override
         public double phaseSeconds(Vec3 var1x) {
            return BlastModel.chemicalPhaseSeconds(Math.max(0.1, var1x.distanceTo(var0)), var1, true);
         }

         @Override
         public double hitKpa() {
            return 1.0;
         }

         @Override
         public boolean wind(ServerLevel var1x, LivingEntity var2) {
            return true;
         }

         @Override
         public boolean reaches(ServerLevel var1x, LivingEntity var2) {
            return true;
         }

         @Override
         public long id() {
            return 0L;
         }

         @Override
         public ResourceKey<DamageType> damage() {
            return ModDamageTypes.STRIKE;
         }
      };
   }

   public static boolean isIvf(Entity var0) {
      String var1 = var0.getClass().getName();
      return var1.equals("ivf.forge.vehicle.HumveeEntity")
         || var1.equals("ivf.forge.vehicle.Bmp2Entity")
         || var1.startsWith("ivf.forge.aircraft.") && var1.endsWith("Entity");
   }

   public static boolean isVehicle(Entity var0) {
      return isIvf(var0) || mtsVehicle(var0) != null;
   }

   private static Object mtsVehicle(Entity var0) {
      if (var0.getClass().getName().startsWith("mcinterface1201.BuilderEntity") && ModList.get().isLoaded("mts")) {
         try {
            if (VehicleCombat.Mts.BUILDER != null && VehicleCombat.Mts.BUILDER.isInstance(var0)) {
               Object var1 = VehicleCombat.Mts.UNWRAP.invoke(null, var0);
               return VehicleCombat.Mts.VEHICLE.isInstance(var1) ? var1 : null;
            } else {
               return null;
            }
         } catch (ReflectiveOperationException | LinkageError var2) {
            warn(var2);
            return null;
         }
      } else {
         return null;
      }
   }

   public static void wave(ServerLevel var0, Entity var1, BlastBody.Wave var2, DamageSource var3) {
      if (!FLPVBlastZones.inBase(var1)) {
         if (var1.isAlive() && var1.level() == var0 && Terrain.ready(var0, var1.blockPosition())) {
            boolean var4 = isIvf(var1);
            Object var5 = var4 ? null : mtsVehicle(var1);
            if (var4 || var5 != null) {
               boolean var6 = var3.is(ModDamageTypes.NUCLEAR_BLAST) || var3.is(ModDamageTypes.PLAYER_NUCLEAR_BLAST);
               Vec3 var7 = var1.getBoundingBox().getCenter();
               double var8 = vehicleExposure(var0, var1, var7, var2.centre(), var6);
               if (!(var8 <= 0.0)) {
                  double var10 = var2.overpressureKpa(var7) * var8;
                  if (var6 || !(var10 < var2.hitKpa())) {
                     if (var6 && AircraftCombat.isAh1z(var1)) {
                        AircraftCombat.shock(var1);
                     }

                     double var12 = var6 ? nuclearThrowSpeed(var10) : 0.0;

                     try {
                        if (var5 != null) {
                           Object var21 = var5.getClass().getField("motion").get(var5);
                           double var22 = Math.min(3.5, var2.dynamicPressureKpa(var7) * var2.phaseSeconds(var7) * var8 / 9.0);
                           if (var6) {
                              var22 = var12 / 20.0;
                           }

                           Vec3 var24 = blastDirection(var7, var2.centre(), var6 ? 0.55 : 0.3).scale(var22);
                           var21.getClass()
                              .getMethod("add", double.class, double.class, double.class)
                              .invoke(var21, var24.x, var24.y, var24.z);
                           if (!var6) {
                              delay(var0, var1, () -> var1.hurt(var3, (float)Math.min(1000.0, var10 * 0.1)));
                           }

                           return;
                        }

                        VehicleCombat.Native var14 = VehicleCombat.Native.INSTANCE;
                        boolean var15 = ivfRockOnly(var1);
                        boolean ground=var1 instanceof ivf.forge.vehicle.HumveeEntity||var1 instanceof ivf.forge.vehicle.Bmp2Entity;
                        boolean var16;
                        if(ground&&!var6){
                           Vec3 c=var2.centre();
                           double base=Math.max(.3,Math.min(20,var7.distanceTo(c)*Math.sqrt(var10/100.0)*.5));
                           var16=ru.front.field.Fleet.wave(var1,new ivf.physics.math.Vec3(c.x,c.y,c.z),base,
                                   Math.min(1,var8*Math.sqrt(var10/55.0)),false,var3);
                        }else var16=impulse(var1, var2, var8, var14, var12, var15);
                        if (var6) {
                           if (var16 && !var15 && var10 >= 350.0 && var1.getClass().getName().equals("ivf.forge.vehicle.HumveeEntity")) {
                              Vec3 var23 = blastDirection(var7, var2.centre(), 0.55);
                              delay(var0, var1, 3, () -> {
                                 try {
                                    detachHumveeParts(var1, var1.getBoundingBox().getCenter(), var23, var3, var14);
                                 } catch (ReflectiveOperationException | LinkageError var5x) {
                                    warn(var5x);
                                 }
                              });
                           }

                           return;
                        }

                        double var17 = Math.max(0.3, Math.min(20.0, var7.distanceTo(var2.centre()) * Math.sqrt(var10 / 100.0) * 0.5));
                        boolean var19 = var1.getClass().getName().startsWith("ivf.forge.vehicle.");
                        delay(var0, var1, () -> {
                           try {
                              AircraftCombat.directBlast(var0, var1, var2.centre(), var17, var3);
                              if (var19 && var10 >= 350.0) {
                                 var1.getClass().getMethod("startCookOff", DamageSource.class).invoke(var1, var3);
                              } else if (var19) {
                                 Vec3 var11 = var1.getBoundingBox().getCenter().subtract(var7);
                                 if(ground) {
                                    Vec3 c=var2.centre().add(var11);
                                    ivf.forge.vehicle.VehicleExplosions.damageOnly(var1,new ivf.physics.math.Vec3(c.x,c.y,c.z),var17,var3);
                                 }else var14.blast.invoke(null, var1, var14.vector(var2.centre().add(var11)), var17, var3);
                              } else {
                                 var1.hurt(var3, (float)Math.min(1000.0, var10 * 0.1));
                              }
                           } catch (ReflectiveOperationException | LinkageError var12x) {
                              warn(var12x);
                           }
                        });
                     } catch (ReflectiveOperationException | LinkageError var20) {
                        warn(var20);
                     }
                  }
               }
            }
         }
      }
   }

   private static double vehicleExposure(ServerLevel var0, Entity var1, Vec3 var2, Vec3 var3, boolean var4) {
      Vec3 var5 = var4 ? var3.add(0.0, 0.25, 0.0) : var3;
      if (!Double.isFinite(var5.distanceToSqr(var2))) {
         return 0.0;
      } else {
         double var6 = var4 && BlastBody.windAt(var0, var2) ? 0.5 : 0.0;
         AABB var8 = var1.getBoundingBox();
         double var9 = Math.min(1.0, var8.getYsize() * 0.35);
         int var11 = clearBlastRay(var0, var1, var2, var5) ? 1 : 0;
         if (clearBlastRay(var0, var1, var2.add(0.0, var9, 0.0), var5)) {
            var11++;
         }

         if (clearBlastRay(var0, var1, var2.add(0.0, -var9, 0.0), var5)) {
            var11++;
         }

         return Math.max(var6, var11 / 3.0);
      }
   }

   private static boolean clearBlastRay(ServerLevel var0, Entity var1, Vec3 var2, Vec3 var3) {
      Vec3 var4 = var3.subtract(var2);
      double var5 = var4.length();
      if (var5 < 1.0E-5) {
         return true;
      } else {
         Vec3 var7 = var2.add(var4.scale(Math.min(1.0, 96.0 / var5)));
         return !Terrain.readyAlong(var0, var2, var7)
            ? false
            : var0.clip(new ClipContext(var2, var7, Block.COLLIDER, Fluid.NONE, var1)).getType() == Type.MISS;
      }
   }

   static double nuclearThrowSpeed(double var0) {
      return 28.0 + 77.0 * Math.min(1.0, Math.sqrt(Math.max(0.0, var0) / 450.0));
   }

   private static boolean ivfRockOnly(Entity var0) throws ReflectiveOperationException {
      String var2 = var0.getClass().getName();
      boolean var1;
      switch (var2) {
         case "ivf.forge.vehicle.Bmp2Entity":
            String var4 = (String)call(call(var0, "spec"), "family");
            switch (var4) {
               case "abrams":
               case "m1a1":
               case "m1a2":
               case "t72":
               case "bmp2":
                  return true;
               default:
                  return false;
            }
         case "ivf.forge.vehicle.HumveeEntity":
            var1 = "btr80up".equals(call(call(var0, "variant"), "id"));
            break;
         default:
            var1 = false;
      }

      return var1;
   }

   private static void detachHumveeParts(Entity var0, Vec3 var1, Vec3 var2, DamageSource var3, VehicleCombat.Native var4) throws ReflectiveOperationException {
      Class var5 = Class.forName("ivf.humvee.HumveeDamage$Part");
      Class var6 = Class.forName("ivf.forge.vehicle.BallisticDamage$Separation");
      Method var7 = var0.getClass().getMethod("damagePart", var5, double.class, DamageSource.class, var6);
      Method var8 = var5.getMethod("detachable");
      Constructor var9 = var6.getConstructor(var4.vector, var4.vector, var4.vector, double.class);

      for (Object var13 : var5.getEnumConstants()) {
         if ((Boolean)var8.invoke(var13)) {
            double var14 = var5.getField("failureJoules").getDouble(var13) * 1.5;
            Object var16 = var9.newInstance(var4.vector(var1), var4.vector(var2), var4.vector(var2.scale(-1.0)), var14);
            var7.invoke(var0, var13, var14, var3, var16);
         }
      }
   }

   private static void delay(ServerLevel var0, Entity var1, Runnable var2) {
      delay(var0, var1, 20, var2);
   }

   private static void delay(ServerLevel var0, Entity var1, int var2, Runnable var3) {
      PENDING.computeIfAbsent(var0, var0x -> new PriorityQueue<>(Comparator.comparingLong(VehicleCombat.PendingDamage::tick)))
         .add(new VehicleCombat.PendingDamage(var0.getGameTime() + var2, var1, var3));
   }

   private static void impulse(Entity var0, BlastBody.Wave var1, double var2, VehicleCombat.Native var4) throws ReflectiveOperationException {
      impulse(var0, var1, var2, var4, 0.0, ivfRockOnly(var0));
   }

   private static boolean impulse(Entity var0, BlastBody.Wave var1, double var2, VehicleCombat.Native var4, double var5, boolean var7) throws ReflectiveOperationException {
      Object var8 = var4.world.invoke(null, var0.level());
      Object var9 = call(var8, "physics");
      String var10 = var0.getClass().getName();
      Object var11;
      List var12;
      if (var10.equals("ivf.forge.vehicle.HumveeEntity")) {
         Object var13 = call(var0, "rig");
         if (var13 == null) {
            return false;
         }

         var11 = call(call(var13, "car"), "chassis");
         List var14 = (List)call(var13, "debrisBodies");
         var12 = ((List)call(var13, "physicalBodies")).stream().filter(var1x -> !var14.contains(var1x)).toList();
      } else if (var10.equals("ivf.forge.vehicle.Bmp2Entity")) {
         Object var27 = call(var0, "rig");
         if (var27 == null) {
            return false;
         }

         var11 = call(var27, "hull");
         var12 = (List)call(var27, "bodies");
      } else {
         Object var28 = call(var0, "assembly");
         var12 = (List)Class.forName("ivf.forge.vehicle.VehicleWorld$Auxiliary").getMethod("bodies").invoke(var28);
         if (var12.isEmpty()) {
            return false;
         }

         var11 = var12.get(0);
      }

      Vec3 var29 = var0.getBoundingBox().getCenter();
      boolean var30 = (Boolean)var4.clientDriven.invoke(var8, var0);
      if ((Boolean)var4.frozen.invoke(var9, var11) && !var30) {
         if (var5 <= 0.0 && !var7) {
            return false;
         }

         var4.thaw.invoke(var9, var12);
         if ((Boolean)var4.frozen.invoke(var9, var11)) {
            return false;
         }
      }

      Object var15 = var4.mass.invoke(var9, var11);
      if (var5 > 0.0 || var7) {
         long var16 = var0.level().getGameTime() + (var5 > 0.0 ? 80 : 20);
         BLAST_WAKE.merge(var0, var16, Math::max);
      }

      if (!var30) {
         var4.activate.invoke(var9, List.of(var11));
      }

      Object var31 = var4.state.invoke(var9, var11);
      if (var7) {
         double var32 = var1.overpressureKpa(var29) * var2;
         double var33 = 1.35 * Math.min(1.0, Math.sqrt(Math.max(0.0, var32) / 55.0));
         if (var5 > 0.0) {
            var33 = Math.max(0.5, var33);
         }

         Object var35 = call(var15, "inertia");
         Object var22 = call(var31, "rotation");
         Object var36 = var35.getClass().getMethod("rotated", var22.getClass()).invoke(var35, var22);
         Object var37 = var4.vector(rockAxis(var29, var1.centre()).scale(var33));
         Object var38 = var36.getClass().getMethod("multiply", var4.vector).invoke(var36, var37);
         var4.angular.invoke(var9, var11, var38);
         return true;
      } else {
         double var17 = ((Number)call(var15, "mass")).doubleValue();
         double var19 = var0.getBbWidth() * var0.getBbHeight();
         double var21 = var1.dynamicPressureKpa(var29) * 1000.0 * var19 * var1.phaseSeconds(var29) * 0.5 * var2;
         var21 = var5 > 0.0 ? var17 * var5 : Math.min(var21, var17 * 70.0);
         Vec3 var23 = blastDirection(var29, var1.centre(), var5 > 0.0 ? 0.55 : 0.3);
         Object var24 = call(var31, "centerOfMass");
         var4.impulse.invoke(var9, var11, var4.vector(var23.scale(var21)), var24);
         if (var5 > 0.0) {
            Vec3 var25 = var29.subtract(var1.centre());
            Vec3 var26 = new Vec3(var25.z, 0.0, -var25.x).normalize().scale(var21 * 0.24);
            if (AircraftCombat.isAh1z(var0)) {
               var26 = var26.add(0.0, var21 * 0.65, 0.0);
            }

            var4.angular.invoke(var9, var11, var4.vector(var26));
         }

         return true;
      }
   }

   private static Vec3 rockAxis(Vec3 var0, Vec3 var1) {
      Vec3 var2 = var0.subtract(var1);
      return var2.horizontalDistanceSqr() < 1.0E-8 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(var2.z, 0.0, -var2.x).normalize();
   }

   private static Vec3 blastDirection(Vec3 var0, Vec3 var1, double var2) {
      Vec3 var4 = var0.subtract(var1);
      return var4.horizontalDistanceSqr() < 1.0E-8
         ? new Vec3(0.0, 1.0, 0.0)
         : new Vec3(var4.x, Math.max(var4.y, var4.horizontalDistance() * var2), var4.z).normalize();
   }

   public static void fragments(Entity var0, double var1, DamageSource var3) {
      if (!FLPVBlastZones.inBase(var0) || !FLPVBlastZones.isVehicle(var0)) {
         if (var0.isAlive() && !(var1 <= 0.0)) {
            float var4 = (float)Math.min(100.0, var1 / 2000.0);
            if (!(var4 <= 0.0F)) {
               if (isIvf(var0)) {
                  try {
                     String var5 = var0.getClass().getName().endsWith("Bmp2Entity") ? "applyHullDamage" : "applyWeaponDamage";
                     if (var0.getClass().getName().startsWith("ivf.forge.vehicle.")) {
                        var0.getClass().getMethod(var5, float.class, DamageSource.class).invoke(var0, var4, var3);
                     } else {
                        var0.hurt(var3, var4);
                     }
                  } catch (ReflectiveOperationException | LinkageError var6) {
                     warn(var6);
                  }
               } else {
                  var0.hurt(var3, var4);
               }
            }
         }
      }
   }

   private static Object call(Object var0, String var1) throws ReflectiveOperationException {
      return var0.getClass().getMethod(var1).invoke(var0);
   }

   private static void warn(Throwable var0) {
      if (!warned) {
         warned = true;
         Inbound.LOG.error("Vehicle combat API integration failed", var0);
      }
   }

   private static final class Mts {
      static final Class<?> BUILDER;
      static final Class<?> VEHICLE;
      static final Method UNWRAP;

      static {
         Class var0 = null;
         Class var1 = null;
         Method var2 = null;

         try {
            var0 = Class.forName("mcinterface1201.BuilderEntityExisting");
            var1 = Class.forName("minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics");
            var2 = Class.forName("mcinterface1201.InterfaceInterface").getMethod("toInternal", var0);
         } catch (ReflectiveOperationException | LinkageError var4) {
            VehicleCombat.warn(var4);
         }

         BUILDER = var2 == null ? null : var0;
         VEHICLE = var1;
         UNWRAP = var2;
      }
   }

   private static final class Native {
      static final VehicleCombat.Native INSTANCE = new VehicleCombat.Native();
      final Class<?> vector;
      final Class<?> body;
      final Method world;
      final Method blast;
      final Method mass;
      final Method state;
      final Method frozen;
      final Method thaw;
      final Method activate;
      final Method impulse;
      final Method angular;
      final Method power;
      final Method charge;
      final Method clientDriven;

      Native() {
         try {
            this.vector = Class.forName("ivf.physics.math.Vec3");
            this.body = Class.forName("ivf.physics.body.BodyHandle");
            Class var1 = Class.forName("ivf.forge.vehicle.VehicleWorld");
            this.world = var1.getMethod("get", Level.class);
            this.clientDriven = var1.getMethod("clientDriven", Entity.class);
            this.blast = Class.forName("ivf.forge.vehicle.VehicleExplosions").getMethod("blast", Entity.class, this.vector, double.class, DamageSource.class);
            this.power = Class.forName("ivf.forge.vehicle.VehicleExplosions").getMethod("power", Explosion.class);
            this.charge = Class.forName("ivf.forge.vehicle.VehicleExplosions").getMethod("customCharge", DamageSource.class);
            Class var2 = Class.forName("ivf.physics.world.PhysicsWorld");
            this.mass = var2.getMethod("aggregateMass", this.body);
            this.state = var2.getMethod("state", this.body);
            this.frozen = var2.getMethod("frozen", this.body);
            this.thaw = var2.getMethod("thaw", Collection.class);
            this.activate = var2.getMethod("activate", Collection.class);
            this.impulse = var2.getMethod("addImpulse", this.body, this.vector, this.vector);
            this.angular = var2.getMethod("addAngularImpulse", this.body, this.vector);
         } catch (ReflectiveOperationException var3) {
            throw new IllegalStateException("Unsupported IVF combat API", var3);
         }
      }

      Object vector(Vec3 var1) throws ReflectiveOperationException {
         return this.vector.getConstructor(double.class, double.class, double.class).newInstance(var1.x, var1.y, var1.z);
      }
   }

   private record PendingDamage(long tick, Entity vehicle, Runnable damage) {
   }
}
