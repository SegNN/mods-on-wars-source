package com.flpv.client;

import com.flpv.FLPV;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FLPVVoxyLens {
   static final int VERSION = 1;
   private static final String VOXY_INTERFACE = "me.cortex.voxy.client.core.IGetVoxyRenderSystem";
   private static final long RECHECK_NANOS = 250000000L;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static boolean loaded;
   private static boolean enabled = true;
   private static boolean lookedUp;
   private static Method renderSystemGetter;
   private static long checkedAt;
   private static boolean voxyRendering;
   private static boolean logged;
   private static Object realMode;

   private FLPVVoxyLens() {
   }

   private static Path file() {
      return FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("voxy_lens.json");
   }

   private static void load() {
      loaded = true;
      Path var0 = file();

      try {
         if (Files.exists(var0)) {
            JsonObject var1 = (JsonObject)GSON.fromJson(Files.readString(var0, StandardCharsets.UTF_8), JsonObject.class);
            if (var1 != null && var1.has("version") && var1.get("version").getAsInt() >= 1) {
               enabled = !var1.has("enabled") || var1.get("enabled").getAsBoolean();
               return;
            }
         }

         JsonObject var3 = new JsonObject();
         var3.addProperty("version", 1);
         var3.addProperty("enabled", true);
         Files.createDirectories(var0.getParent());
         Files.writeString(var0, GSON.toJson(var3), StandardCharsets.UTF_8);
      } catch (Exception var2) {
         FLPV.LOGGER.warn("[FLPV] voxy_lens.json not read, defaults used: {}", var2.toString());
      }
   }

   public static Object override(Object var0) {
      try {
         if (var0 instanceof Enum var1 && "INLINE".equals(var1.name())) {
            if (!loaded) {
               load();
            }

            if (enabled && voxyIsRendering()) {
               Object var2 = realMode;
               if (var2 == null) {
                  for (Enum var6 : (Enum[])var1.getDeclaringClass().getEnumConstants()) {
                     if ("REAL".equals(var6.name())) {
                        var2 = var6;
                        break;
                     }
                  }

                  if (var2 == null) {
                     enabled = false;
                     return null;
                  }

                  realMode = var2;
               }

               if (!logged) {
                  logged = true;
                  FLPV.LOGGER.info("[FLPV] Voxy is rendering: the taczso scope lens uses its REAL mode (second world pass) so the LOD shows in the lens");
               }

               return var2;
            } else {
               return null;
            }
         } else {
            return null;
         }
      } catch (Throwable var7) {
         enabled = false;
         FLPV.LOGGER.warn("[FLPV] Voxy lens hook switched off: {}", var7.toString());
         return null;
      }
   }

   private static boolean voxyIsRendering() throws ReflectiveOperationException {
      LevelRenderer var0 = Minecraft.getInstance().levelRenderer;
      if (var0 == null) {
         return false;
      } else {
         if (!lookedUp) {
            lookedUp = true;

            for (Class var1 = var0.getClass(); var1 != null && renderSystemGetter == null; var1 = var1.getSuperclass()) {
               for (Class var5 : var1.getInterfaces()) {
                  if ("me.cortex.voxy.client.core.IGetVoxyRenderSystem".equals(var5.getName())) {
                     renderSystemGetter = var5.getMethod("voxy$getRenderSystem");
                     break;
                  }
               }
            }
         }

         Method var6 = renderSystemGetter;
         if (var6 == null) {
            return false;
         } else {
            long var7 = System.nanoTime();
            if (checkedAt != 0L && var7 - checkedAt < 250000000L) {
               return voxyRendering;
            } else {
               checkedAt = var7;
               voxyRendering = var6.invoke(var0) != null;
               return voxyRendering;
            }
         }
      }
   }
}
