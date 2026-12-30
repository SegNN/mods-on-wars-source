package com.flpv.diag;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

final class DiagOwner {
   static final String GAME = "minecraft";
   static final String FORGE = "forge";
   static final String JAVA = "java";
   private static final String[] MIXIN = new String[]{
      "handler$",
      "redirect$",
      "modify$",
      "localvar$",
      "constant$",
      "args$",
      "wrapOperation$",
      "wrapWithCondition$",
      "wrapMethod$",
      "modifyExpressionValue$",
      "modifyReceiver$",
      "modifyReturnValue$",
      "md"
   };
   private static volatile Set<String> mods = Set.of();
   private static volatile Map<String, String> packages = Map.of();
   private static volatile ClassLoader loader;
   private static final Map<String, Map<String, String>> MERGED = new ConcurrentHashMap<>();

   private DiagOwner() {
   }

   static void setUp(Set<String> var0, Map<String, String> var1, ClassLoader var2) {
      mods = Set.copyOf(var0);
      packages = Map.copyOf(var1);
      loader = var2;
      MERGED.clear();
   }

   static boolean isMod(String var0) {
      return var0 != null && !var0.equals("minecraft") && !var0.equals("forge") && !var0.equals("java") && !var0.startsWith("lib:");
   }

   static String of(String var0, String var1, String var2) {
      if (mergedName(var2)) {
         String var3 = mixinOf(var1, var2);
         if (var3 != null) {
            String var4 = byPackage(var3);
            return var4 != null ? var4 : "mixin:" + cut(var3);
         }
      }

      if (var0 != null) {
         if (var0.equals("minecraft")) {
            return "minecraft";
         }

         if (var0.equals("forge") || var0.startsWith("net.minecraftforge") || var0.startsWith("cpw.mods")) {
            return "forge";
         }

         if (var0.startsWith("java.") || var0.startsWith("jdk.")) {
            return "java";
         }

         if (mods.contains(var0)) {
            return var0;
         }
      }

      String var5 = byPackage(var1);
      if (var5 != null) {
         return var5;
      } else if (var1.startsWith("java.") || var1.startsWith("jdk.") || var1.startsWith("sun.") || var1.startsWith("com.sun.") || var1.startsWith("javax.")) {
         return "java";
      } else if (var1.startsWith("net.minecraftforge.") || var1.startsWith("cpw.mods.")) {
         return "forge";
      } else {
         return !var1.startsWith("net.minecraft.") && !var1.startsWith("com.mojang.") ? "lib:" + (var0 != null ? var0 : cut(var1)) : "minecraft";
      }
   }

   private static String cut(String var0) {
      int var1 = -1;

      for (int var2 = 0; var2 < 3; var2++) {
         int var3 = var0.indexOf(46, var1 + 1);
         if (var3 < 0) {
            break;
         }

         var1 = var3;
      }

      return var1 <= 0 ? var0 : var0.substring(0, var1);
   }

   static String byPackage(String var0) {
      Map var1 = packages;
      if (var1.isEmpty()) {
         return null;
      } else {
         for (int var2 = var0.lastIndexOf(46); var2 > 0; var2 = var0.lastIndexOf(46, var2 - 1)) {
            String var3 = (String)var1.get(var0.substring(0, var2));
            if (var3 != null) {
               return var3;
            }
         }

         return null;
      }
   }

   static boolean mergedName(String var0) {
      int var1 = var0.indexOf(36);
      if (var1 <= 0) {
         return false;
      } else {
         for (String var5 : MIXIN) {
            if (var0.startsWith(var5)) {
               return !var5.equals("md") || var1 >= 8;
            }
         }

         return false;
      }
   }

   static String mixinOf(String var0, String var1) {
      Map var2 = MERGED.computeIfAbsent(var0, DiagOwner::merged);
      return (String)var2.get(var1);
   }

   private static Map<String, String> merged(String var0) {
      HashMap var1 = new HashMap();
      ClassLoader var2 = loader;
      if (var2 == null) {
         return var1;
      } else {
         try {
            for (Method var6 : Class.forName(var0, false, var2).getDeclaredMethods()) {
               for (Annotation var10 : var6.getDeclaredAnnotations()) {
                  if (var10.annotationType().getSimpleName().equals("MixinMerged")) {
                     var1.put(var6.getName(), String.valueOf(var10.annotationType().getMethod("mixin").invoke(var10)));
                  }
               }
            }
         } catch (Throwable var11) {
         }

         return var1;
      }
   }
}
