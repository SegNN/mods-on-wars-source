package com.flpv.inbound.compat;

import com.flpv.inbound.Inbound;
import java.lang.reflect.Method;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.ModList;

public final class DhChunks {
   private static final int API_MAJOR = 7;
   private static volatile int state;
   private static boolean logged;

   private DhChunks() {
   }

   public static void onServerStarting(ServerStartingEvent var0) {
      DhUpdates.resetWaiting();
      state = 0;
      logged = false;
   }

   public static void onServerStopped(ServerStoppedEvent var0) {
      DhUpdates.resetWaiting();
      if (available()) {
         try {
            Class var1 = Class.forName("com.seibel.distanthorizons.coreapi.DependencyInjection.WorldGeneratorInjector");
            Object var2 = var1.getField("INSTANCE").get(null);
            var1.getMethod("clear").invoke(var2);
         } catch (ReflectiveOperationException | LinkageError var3) {
         }
      }
   }

   public static boolean available() {
      if (state == 0) {
         state = ModList.get().isLoaded("distanthorizons") && major() == 7 ? 1 : -1;
      }

      return state > 0;
   }

   static void overwrite(ServerLevel var0, ChunkAccess var1) {
      if (available()) {
         try {
            Class var2 = Class.forName("com.seibel.distanthorizons.api.DhApi");
            Class var3 = Class.forName(var2.getName() + "$Delayed");
            Object var4 = var3.getField("worldProxy").get(null);
            Object var5 = var3.getField("terrainRepo").get(null);
            if (var4 == null || var5 == null || !Boolean.TRUE.equals(call(var4, "worldLoaded"))) {
               return;
            }

            Object var6 = call(var4, "getAllLoadedLevelWrappers");
            if (!(var6 instanceof Iterable)) {
               return;
            }

            for (Object var8 : (Iterable)var6) {
               if (call(var8, "getWrappedMcObject") == var0) {
                  Method var9 = find(var5.getClass(), "overwriteChunkDataAsync", 2);
                  var9.invoke(var5, var8, new Object[]{var1, var0});
                  return;
               }
            }
         } catch (ReflectiveOperationException | LinkageError var10) {
            state = -1;
            if (!logged) {
               logged = true;
               Inbound.LOG.warn("Distant Horizons API is incompatible; changed LODs will update on chunk save", var10);
            }
         }
      }
   }

   static int threads() {
      if (!available()) {
         return 1;
      } else {
         try {
            Class var0 = Class.forName("com.seibel.distanthorizons.api.DhApi$Delayed");
            Object var1 = var0.getField("configs").get(null);
            if (var1 == null) {
               return 1;
            } else {
               Object var2 = call(var1, "multiThreading");
               Object var3 = call(var2, "threadCount");
               int var5;
               if (call(var3, "getValue") instanceof Number var6) {
                  var5 = Math.max(1, var6.intValue());
               } else {
                  var5 = 1;
               }

               return var5;
            }
         } catch (ReflectiveOperationException | LinkageError var7) {
            return 1;
         }
      }
   }

   static void listen() {
   }

   private static int major() {
      try {
         Class var0 = Class.forName("com.seibel.distanthorizons.api.DhApi");
         return ((Number)var0.getMethod("getApiMajorVersion").invoke(null)).intValue();
      } catch (ReflectiveOperationException | LinkageError var1) {
         return -1;
      }
   }

   private static Object call(Object var0, String var1) throws ReflectiveOperationException {
      return var0.getClass().getMethod(var1).invoke(var0);
   }

   private static Method find(Class<?> var0, String var1, int var2) throws NoSuchMethodException {
      for (Method var6 : var0.getMethods()) {
         if (var6.getName().equals(var1) && var6.getParameterCount() == var2) {
            return var6;
         }
      }

      throw new NoSuchMethodException(var0.getName() + "." + var1);
   }
}
