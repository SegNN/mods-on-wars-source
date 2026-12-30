package com.fpsvo.weather;

import com.fpsvo.FPSVO;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.MethodHandles.Lookup;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.world.entity.Entity;

public final class SvoShelter {
   private static volatile boolean tried;
   private static boolean broken;
   private static Class<?> humvee;
   private static Class<?> tracked;
   private static Class<?> aircraft;
   private static MethodHandle hVariant;
   private static MethodHandle hSeat;
   private static MethodHandle vBike;
   private static MethodHandle vStanding;
   private static MethodHandle vGunner;
   private static MethodHandle vEnclosed;
   private static MethodHandle tSeat;
   private static MethodHandle tSpec;
   private static MethodHandle specSeat;
   private static MethodHandle seatHatch;
   private static MethodHandle tCrew;
   private static MethodHandle crewOpen;

   private SvoShelter() {
   }

   public static boolean closedVehicle(Entity var0) {
      Entity var1 = var0.getVehicle();
      if (var1 == null) {
         return false;
      } else {
         if (!tried) {
            init();
         }

         if (broken) {
            return false;
         } else {
            Class var2 = var1.getClass();

            try {
               if (var2 == humvee) {
                  Object var7 = (Object)hVariant.invokeExact((Object)var1);
                  int var8 = (int)hSeat.invokeExact((Object)var1, (Object)var0);
                  return var8 >= 0 && !(boolean)vBike.invokeExact((Object)var7) && !(boolean)vStanding.invokeExact((Object)var7, (int)var8)
                     ? var8 != (int)vGunner.invokeExact((Object)var7) || (boolean)vEnclosed.invokeExact((Object)var7, (int)var8)
                     : false;
               } else if (var2 == tracked) {
                  int var3 = (int)tSeat.invokeExact((Object)var1, (Object)var0);
                  if (var3 < 0) {
                     return false;
                  } else {
                     Object var4 = (Object)tSpec.invokeExact((Object)var1);
                     int var5 = (int)seatHatch.invokeExact((Object)(Object)specSeat.invokeExact((Object)var4, (int)var3));
                     return var5 < 0 || !(boolean)crewOpen.invokeExact((Object)(Object)tCrew.invokeExact((Object)var1), (int)var5);
                  }
               } else {
                  return aircraft != null && aircraft.isInstance(var1);
               }
            } catch (Throwable var6) {
               broken = true;
               FPSVO.LOGGER.warn("fpsvo: IVF shelter check is off for this session: {}", var6.toString());
               return false;
            }
         }
      }
   }

   private static synchronized void init() {
      if (!tried) {
         try {
            Lookup var0 = MethodHandles.lookup();
            humvee = find("ivf.forge.vehicle.HumveeEntity");
            if (humvee != null) {
               Method var1 = humvee.getMethod("variant");
               Class var2 = var1.getReturnType();
               hVariant = var0.unreflect(var1).asType(MethodType.methodType(Object.class, Object.class));
               hSeat = var0.unreflect(humvee.getMethod("seat", Entity.class)).asType(MethodType.methodType(int.class, Object.class, Object.class));
               vBike = var0.unreflect(var2.getMethod("bike")).asType(MethodType.methodType(boolean.class, Object.class));
               vStanding = var0.unreflect(var2.getMethod("standingSeat", int.class)).asType(MethodType.methodType(boolean.class, Object.class, int.class));
               vGunner = var0.unreflect(var2.getMethod("gunnerSeat")).asType(MethodType.methodType(int.class, Object.class));
               vEnclosed = var0.unreflect(var2.getMethod("enclosedSeat", int.class)).asType(MethodType.methodType(boolean.class, Object.class, int.class));
            }

            tracked = find("ivf.forge.vehicle.Bmp2Entity");
            if (tracked != null) {
               tSeat = var0.unreflect(tracked.getMethod("seat", Entity.class)).asType(MethodType.methodType(int.class, Object.class, Object.class));
               Method var5 = tracked.getMethod("spec");
               tSpec = var0.unreflect(var5).asType(MethodType.methodType(Object.class, Object.class));
               Method var6 = var5.getReturnType().getMethod("seat", int.class);
               specSeat = var0.unreflect(var6).asType(MethodType.methodType(Object.class, Object.class, int.class));
               seatHatch = var0.unreflect(var6.getReturnType().getMethod("hatch")).asType(MethodType.methodType(int.class, Object.class));
               Field var3 = tracked.getDeclaredField("crew");
               var3.setAccessible(true);
               tCrew = var0.unreflectGetter(var3).asType(MethodType.methodType(Object.class, Object.class));
               crewOpen = var0.unreflect(var3.getType().getMethod("open", int.class)).asType(MethodType.methodType(boolean.class, Object.class, int.class));
            }

            aircraft = find("ivf.forge.aircraft.frame.AircraftEntity");
            if (humvee != null) {
               FPSVO.LOGGER.info("fpsvo: IVF found, closed vehicles keep out the cold, the snow and the storm veil");
            }
         } catch (Throwable var4) {
            broken = true;
            FPSVO.LOGGER.warn("fpsvo: IVF shelter check not available: {}", var4.toString());
         }

         tried = true;
      }
   }

   private static Class<?> find(String var0) {
      try {
         return Class.forName(var0, false, SvoShelter.class.getClassLoader());
      } catch (Throwable var2) {
         return null;
      }
   }
}
