package com.flpv.inbound.client;

import java.lang.reflect.Proxy;

public final class LssApiBridge {
   private LssApiBridge() {
   }

   public static Object register(LssApiBridge.Columns var0) throws ReflectiveOperationException {
      Class var1 = Class.forName("dev.vox.lss.api.LSSApi");
      Class var2 = Class.forName("dev.vox.lss.api.VoxelColumnConsumer");
      Object var3 = Proxy.newProxyInstance(var2.getClassLoader(), new Class[]{var2}, (var1x, var2x, var3x) -> {
         if (var2x.getName().equals("onVoxelColumnReceived")) {
            var0.receive(var3x[0], var3x[1], (Integer)var3x[2], (Integer)var3x[3], var3x[4]);
            return null;
         } else if (var2x.getName().equals("toString")) {
            return "Inbound LSS column consumer";
         } else if (var2x.getName().equals("hashCode")) {
            return System.identityHashCode(var1x);
         } else {
            return var2x.getName().equals("equals") ? var1x == var3x[0] : null;
         }
      });
      var1.getMethod("registerColumnConsumer", var2).invoke(null, var3);
      return var3;
   }

   public static void remove(Object var0) throws ReflectiveOperationException {
      Class var1 = Class.forName("dev.vox.lss.api.LSSApi");
      Class var2 = Class.forName("dev.vox.lss.api.VoxelColumnConsumer");
      var1.getMethod("removeColumnConsumer", var2).invoke(null, var0);
   }

   public static Object[] sections(Object var0) throws ReflectiveOperationException {
      return (Object[])var0.getClass().getMethod("sections").invoke(var0);
   }

   public static int sectionY(Object var0) throws ReflectiveOperationException {
      return ((Number)var0.getClass().getMethod("sectionY").invoke(var0)).intValue();
   }

   public static Object section(Object var0) throws ReflectiveOperationException {
      return var0.getClass().getMethod("section").invoke(var0);
   }

   public static boolean isServerEnabled() throws ReflectiveOperationException {
      return (Boolean)Class.forName("dev.vox.lss.api.LSSApi").getMethod("isServerEnabled").invoke(null);
   }

   public static int serverLodDistance() throws ReflectiveOperationException {
      return ((Number)Class.forName("dev.vox.lss.api.LSSApi").getMethod("getServerLodDistance").invoke(null)).intValue();
   }

   @FunctionalInterface
   public interface Columns {
      void receive(Object var1, Object var2, int var3, int var4, Object var5) throws Throwable;
   }
}
