package com.flpv.client;

import com.flpv.face.HeartRace;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;

public final class FLPVParCoolStamina {
   public static final double SPRINT_PER_TICK = 0.0013;
   public static final double JUMP_COST = 0.035;
   private static boolean tried;
   private static boolean failed;
   private static Method parkourabilityGet;
   private static Method getStamina;
   private static Method consume;
   private static Method recover;
   private static Method value;
   private static Method max;
   private static Method exhausted;
   private static Class<?> localStamina;

   private FLPVParCoolStamina() {
   }

   private static boolean init() {
      if (failed) {
         return false;
      } else if (tried) {
         return true;
      } else {
         tried = true;

         try {
            Class var0 = Class.forName("com.alrex.parcool.common.Parkourability");
            localStamina = Class.forName("com.alrex.parcool.api.stamina.AbstractLocalStamina");
            parkourabilityGet = var0.getMethod("get", Player.class);
            getStamina = var0.getMethod("getStamina");
            consume = localStamina.getMethod("consume", double.class);
            recover = localStamina.getMethod("recover", double.class);
            value = localStamina.getMethod("value");
            max = localStamina.getMethod("max");
            exhausted = localStamina.getMethod("isExhausted");
            return true;
         } catch (Throwable var1) {
            failed = true;
            return false;
         }
      }
   }

   public static Object of(LocalPlayer var0) {
      if (var0 != null && init()) {
         try {
            Object var1 = parkourabilityGet.invoke(null, var0);
            if (var1 == null) {
               return null;
            } else {
               Object var2 = getStamina.invoke(var1);
               return localStamina.isInstance(var2) ? var2 : null;
            }
         } catch (Throwable var3) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static double max(Object var0) {
      try {
         return (Double)max.invoke(var0);
      } catch (Throwable var2) {
         return 0.0;
      }
   }

   public static double value(Object var0) {
      try {
         return (Double)value.invoke(var0);
      } catch (Throwable var2) {
         return 0.0;
      }
   }

   public static boolean isExhausted(Object var0) {
      try {
         return (Boolean)exhausted.invoke(var0);
      } catch (Throwable var2) {
         return false;
      }
   }

   public static double full(Object var0) {
      return HeartRace.full(Minecraft.getInstance().player, max(var0));
   }

   public static void spend(Object var0, double var1) {
      try {
         consume.invoke(var0, var1 * full(var0));
      } catch (Throwable var4) {
      }
   }

   public static void refill(Object var0) {
      try {
         recover.invoke(var0, max(var0));
      } catch (Throwable var2) {
      }
   }
}
