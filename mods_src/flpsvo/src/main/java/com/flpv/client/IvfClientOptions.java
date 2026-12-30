package com.flpv.client;

import java.lang.reflect.Field;
import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.ConfigValue;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.common.ForgeConfigSpec.EnumValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;

public final class IvfClientOptions {
   private static Class<?> config;
   private static boolean looked;

   private IvfClientOptions() {
   }

   private static Class<?> config() {
      if (!looked) {
         looked = true;

         try {
            config = Class.forName("ivf.forge.IvfClientConfig");
         } catch (Throwable var1) {
            config = null;
         }
      }

      return config;
   }

   public static boolean available() {
      return config() != null;
   }

   private static Object field(String var0) {
      if (config() == null) {
         return null;
      } else {
         try {
            Field var1 = config.getField(var0);
            return var1.get(null);
         } catch (Throwable var2) {
            return null;
         }
      }
   }

   public static BooleanValue bool(String var0) {
      return field(var0) instanceof BooleanValue var1 ? var1 : null;
   }

   public static DoubleValue number(String var0) {
      return field(var0) instanceof DoubleValue var1 ? var1 : null;
   }

   public static IntValue integer(String var0) {
      return field(var0) instanceof IntValue var1 ? var1 : null;
   }

   public static EnumValue<? extends Enum<?>> choice(String var0) {
      return field(var0) instanceof EnumValue var1 ? var1 : null;
   }

   public static ConfigValue<List<? extends String>> list(String var0) {
      return field(var0) instanceof ConfigValue var1 ? var1 : null;
   }

   public static void save() {
      if (field("SPEC") instanceof ForgeConfigSpec var0) {
         try {
            var0.save();
         } catch (Throwable var2) {
         }
      }
   }

   public static void cycle(EnumValue var0, int var1) {
      Enum var2 = (Enum)var0.get();
      Object[] var3 = var2.getDeclaringClass().getEnumConstants();
      var0.set((Enum)var3[Math.floorMod(var2.ordinal() + var1, var3.length)]);
   }
}
