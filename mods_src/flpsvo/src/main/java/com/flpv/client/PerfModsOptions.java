package com.flpv.client;

import com.flpv.FLPV;
import com.flpv.client.atmo.FLPVShaderPack;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class PerfModsOptions {
   private static final Map<String, Class<?>> CLASSES = new HashMap<>();
   private static final Map<String, Field> FIELDS = new HashMap<>();
   private static final Map<String, Method> METHODS = new HashMap<>();
   private static final Object NONE = new Object();
   private static final String VOXY_CFG = "me.cortex.voxy.client.config.VoxyConfig";
   private static final String VOXY_RENDER = "me.cortex.voxy.client.core.IGetVoxyRenderSystem";
   private static final String VOXY_COMMON = "me.cortex.voxy.commonImpl.VoxyCommon";
   private static final double SUBDIV_CONST = Math.log(9.142857142857142) / Math.log(2.0);
   private static WeakReference<Object> mended = new WeakReference<>(null);
   private static int mends;
   private static boolean dirtyVoxy;
   private static boolean dirtyEmb;
   private static boolean reloadAfter;
   private static boolean dirtyDyn;
   private static final String VOXY_MEMORY = "voxy.geometryBufferSizeOverrideMB";
   private static boolean voxyCapped;
   private static int fogTick;
   public static final int MIN_RENDER = 6;

   private PerfModsOptions() {
   }

   private static Class<?> cls(String var0) {
      if (!CLASSES.containsKey(var0)) {
         Class var1;
         try {
            var1 = Class.forName(var0);
         } catch (Throwable var3) {
            var1 = null;
         }

         CLASSES.put(var0, var1);
      }

      return CLASSES.get(var0);
   }

   private static Field field(Class<?> var0, String var1) {
      if (var0 == null) {
         return null;
      } else {
         String var2 = var0.getName() + "#" + var1;
         if (!FIELDS.containsKey(var2)) {
            Field var3;
            try {
               var3 = var0.getField(var1);
            } catch (Throwable var5) {
               var3 = null;
            }

            FIELDS.put(var2, var3);
         }

         return FIELDS.get(var2);
      }
   }

   private static Method method(Class<?> var0, String var1, Class<?>... var2) {
      if (var0 == null) {
         return null;
      } else {
         StringBuilder var3 = new StringBuilder(var0.getName()).append('#').append(var1);

         for (Class var7 : var2) {
            var3.append(',').append(var7.getName());
         }

         String var9 = var3.toString();
         if (!METHODS.containsKey(var9)) {
            Method var10;
            try {
               var10 = var0.getMethod(var1, var2);
            } catch (Throwable var8) {
               var10 = null;
            }

            METHODS.put(var9, var10);
         }

         return METHODS.get(var9);
      }
   }

   private static Object call(Class<?> var0, Object var1, String var2, Class<?>[] var3, Object... var4) {
      Method var5 = method(var0, var2, var3);
      if (var5 == null) {
         return NONE;
      } else {
         try {
            return var5.invoke(var1, var4);
         } catch (Throwable var7) {
            return NONE;
         }
      }
   }

   private static Object get(Object var0, String var1) {
      if (var0 == null) {
         return null;
      } else {
         Field var2 = field(var0.getClass(), var1);

         try {
            return var2 == null ? null : var2.get(var0);
         } catch (Throwable var4) {
            return null;
         }
      }
   }

   private static boolean set(Object var0, String var1, Object var2) {
      if (var0 == null) {
         return false;
      } else {
         Field var3 = field(var0.getClass(), var1);
         if (var3 == null) {
            return false;
         } else {
            try {
               var3.set(var0, var2);
               return true;
            } catch (Throwable var5) {
               return false;
            }
         }
      }
   }

   private static boolean bool(Object var0, String var1) {
      return get(var0, var1) instanceof Boolean var2 && var2;
   }

   private static int integer(Object var0, String var1) {
      return get(var0, var1) instanceof Number var2 ? var2.intValue() : 0;
   }

   private static Object voxyConfig() {
      Class var0 = cls("me.cortex.voxy.client.config.VoxyConfig");
      Field var1 = field(var0, "CONFIG");

      try {
         return var1 == null ? null : var1.get(null);
      } catch (Throwable var3) {
         return null;
      }
   }

   public static boolean voxy() {
      return voxyConfig() != null;
   }

   public static boolean voxyFar() {
      Object var0 = voxyConfig();
      return bool(var0, "enabled") && bool(var0, "enableRendering");
   }

   public static void setVoxyFar(boolean var0) {
      Object var1 = voxyConfig();
      if (var1 != null) {
         if (var0) {
            set(var1, "enabled", true);
         }

         set(var1, "enableRendering", var0);
         voxyRebuild();
      }
   }

   public static boolean voxyEnabled() {
      return bool(voxyConfig(), "enabled");
   }

   public static void setVoxyEnabled(boolean var0) {
      if (set(voxyConfig(), "enabled", var0)) {
         voxyRebuild();
      }
   }

   public static boolean voxyRendering() {
      return bool(voxyConfig(), "enableRendering");
   }

   public static void setVoxyRendering(boolean var0) {
      if (set(voxyConfig(), "enableRendering", var0)) {
         voxyRebuild();
      }
   }

   private static void voxyRebuild() {
      saveVoxy();
      voxyRenderer("voxy$shutdownRenderer");
      Class var0 = cls("me.cortex.voxy.commonImpl.VoxyCommon");

      try {
         boolean var1 = voxyThere(call(var0, null, "getInstance", new Class[0]));
         if (voxyEnabled()) {
            Field var2 = field(cls("me.cortex.voxy.client.ClientSessionEvents"), "inSession");
            if (!var1 && var2 != null && var2.getBoolean(null)) {
               call(var0, null, "createInstance", new Class[0]);
            }
         } else if (var1) {
            call(var0, null, "shutdownInstance", new Class[0]);
         }
      } catch (Throwable var3) {
      }

      if (FLPVShaderPack.loaded()) {
         FLPVShaderPack.reread();
      } else {
         afterShaderReload();
      }
   }

   public static void afterShaderReload() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.level != null && voxyWithoutRenderer()) {
         var0.levelRenderer.allChanged();
      }
   }

   private static boolean voxyWithoutRenderer() {
      if (voxyFar() && voxyThere(call(cls("me.cortex.voxy.commonImpl.VoxyCommon"), null, "getInstance", new Class[0]))) {
         LevelRenderer var0 = Minecraft.getInstance().levelRenderer;
         Class var1 = cls("me.cortex.voxy.client.core.IGetVoxyRenderSystem");
         return var1 != null && var1.isInstance(var0) && call(var1, var0, "voxy$getRenderSystem", new Class[0]) == null;
      } else {
         return false;
      }
   }

   private static boolean voxyThere(Object var0) {
      return var0 != null && var0 != NONE;
   }

   private static void keepVoxy() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.level != null) {
         if (mended.get() != var0.level) {
            mended = new WeakReference<>(var0.level);
            mends = 0;
         }

         if (mends < 3 && FLPVShaderPack.running() && voxyWithoutRenderer()) {
            mends++;
            var0.levelRenderer.allChanged();
         }
      }
   }

   private static void voxyRenderer(String var0) {
      LevelRenderer var1 = Minecraft.getInstance().levelRenderer;
      Class var2 = cls("me.cortex.voxy.client.core.IGetVoxyRenderSystem");
      if (var2 != null && var2.isInstance(var1)) {
         call(var2, var1, var0, new Class[0]);
      }
   }

   public static int voxyDistance() {
      return integer(voxyConfig(), "sectionRenderDistance");
   }

   public static void setVoxyDistance(int var0) {
      Object var1 = voxyConfig();
      if (set(var1, "sectionRenderDistance", Math.max(1, var0))) {
         LevelRenderer var2 = Minecraft.getInstance().levelRenderer;
         Class var3 = cls("me.cortex.voxy.client.core.IGetVoxyRenderSystem");
         if (var3 != null && var3.isInstance(var2)) {
            Object var4 = call(var3, var2, "voxy$getRenderSystem", new Class[0]);
            if (var4 != null && var4 != NONE) {
               call(var4.getClass(), var4, "setRenderDistance", new Class[]{float.class}, (float)Math.max(1, var0));
            }
         }

         dirtyVoxy = true;
      }
   }

   public static double voxyDetail() {
      float var1 = get(voxyConfig(), "subDivisionSize") instanceof Number var2 ? var2.floatValue() : 64.0F;
      double var4 = Math.log(Math.max(28.0, (double)var1) / 28.0) / Math.log(2.0) / SUBDIV_CONST;
      return Math.max(0.0, Math.min(1.0, 1.0 - var4));
   }

   public static void setVoxyDetail(double var0) {
      double var2 = 1.0 - Math.max(0.0, Math.min(1.0, var0));
      if (set(voxyConfig(), "subDivisionSize", (float)(28.0 * Math.pow(2.0, SUBDIV_CONST * var2)))) {
         dirtyVoxy = true;
      }
   }

   public static boolean voxyIngest() {
      return bool(voxyConfig(), "ingestEnabled");
   }

   public static void setVoxyIngest(boolean var0) {
      if (set(voxyConfig(), "ingestEnabled", var0)) {
         saveVoxy();
      }
   }

   public static int voxyThreads() {
      return integer(voxyConfig(), "serviceThreads");
   }

   public static void setVoxyThreads(int var0) {
      if (set(voxyConfig(), "serviceThreads", Math.max(1, var0))) {
         Object var1 = call(cls("me.cortex.voxy.commonImpl.VoxyCommon"), null, "getInstance", new Class[0]);
         if (var1 != null && var1 != NONE) {
            call(var1.getClass(), var1, "updateDedicatedThreads", new Class[0]);
         }

         dirtyVoxy = true;
      }
   }

   private static void saveVoxy() {
      Object var0 = voxyConfig();
      if (var0 != null) {
         call(var0.getClass(), var0, "save", new Class[0]);
      }

      dirtyVoxy = false;
   }

   private static Object embeddium() {
      Object var0 = call(cls("me.jellysquid.mods.sodium.client.SodiumClientMod"), null, "options", new Class[0]);
      return var0 == NONE ? null : var0;
   }

   public static boolean hasEmbeddium() {
      return embeddium() != null;
   }

   private static Object embGroup(String var0) {
      return get(embeddium(), var0);
   }

   public static boolean embBool(String var0, String var1) {
      return bool(embGroup(var0), var1);
   }

   public static void setEmbBool(String var0, String var1, boolean var2, boolean var3) {
      if (set(embGroup(var0), var1, var2)) {
         saveEmbeddium();
         if (var3) {
            reloadChunks();
         }
      }
   }

   public static int embInt(String var0, String var1) {
      return integer(embGroup(var0), var1);
   }

   public static void setEmbInt(String var0, String var1, int var2, boolean var3) {
      if (set(embGroup(var0), var1, var2)) {
         dirtyEmb = true;
         if (var3) {
            reloadAfter = true;
         }
      }
   }

   public static String embQuality(String var0) {
      return get(embGroup("quality"), var0) instanceof Enum var1 ? var1.name() : "DEFAULT";
   }

   public static void cycleEmbQuality(String var0, int var1, boolean var2) {
      Object var3 = embGroup("quality");
      if (get(var3, var0) instanceof Enum var4) {
         Object[] var6 = var4.getDeclaringClass().getEnumConstants();
         if (set(var3, var0, var6[Math.floorMod(var4.ordinal() + var1, var6.length)])) {
            saveEmbeddium();
            if (var2) {
               reloadChunks();
            }
         }
      }
   }

   private static void saveEmbeddium() {
      Object var0 = embeddium();
      if (var0 != null) {
         call(var0.getClass(), var0, "writeChanges", new Class[0]);
      }

      dirtyEmb = false;
   }

   private static void reloadChunks() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.level != null) {
         var0.levelRenderer.allChanged();
      }
   }

   private static Object extra() {
      Object var0 = call(cls("me.flashyreese.mods.sodiumextra.client.SodiumExtraClientMod"), null, "options", new Class[0]);
      return var0 == NONE ? null : var0;
   }

   public static boolean hasExtra() {
      return extra() != null;
   }

   public static boolean extraBool(String var0, String var1) {
      return bool(get(extra(), var0), var1);
   }

   public static void setExtraBool(String var0, String var1, boolean var2) {
      if (set(get(extra(), var0), var1, var2)) {
         saveExtra();
      }
   }

   private static void saveExtra() {
      Object var0 = extra();
      if (var0 != null) {
         call(var0.getClass(), var0, "writeChanges", new Class[0]);
      }
   }

   private static Object dynFps() {
      Field var0 = field(cls("dynamic_fps.impl.config.DynamicFPSConfig"), "INSTANCE");

      try {
         return var0 == null ? null : var0.get(null);
      } catch (Throwable var2) {
         return null;
      }
   }

   public static boolean hasDynFps() {
      return dynFps() != null;
   }

   public static boolean dynFpsEnabled() {
      Object var0 = dynFps();
      return var0 != null && call(var0.getClass(), var0, "enabled", new Class[0]) instanceof Boolean var1 && var1;
   }

   public static void setDynFpsEnabled(boolean var0) {
      Object var1 = dynFps();
      if (var1 != null) {
         call(var1.getClass(), var1, "setEnabled", new Class[]{boolean.class}, var0);
         saveDynFps();
      }
   }

   private static Object dynState(String var0) {
      Object var1 = dynFps();
      Class var2 = cls("dynamic_fps.impl.PowerState");
      if (var1 != null && var2 != null) {
         try {
            Enum var3 = Enum.valueOf(var2, var0);
            Object var4 = call(var1.getClass(), var1, "get", new Class[]{var2}, var3);
            return var4 == NONE ? null : var4;
         } catch (Throwable var5) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static int dynFpsTarget(String var0) {
      Object var1 = dynState(var0);
      return var1 != null && call(var1.getClass(), var1, "frameRateTarget", new Class[0]) instanceof Integer var2 ? var2 : -1;
   }

   public static void setDynFpsTarget(String var0, int var1) {
      Object var2 = dynState(var0);
      if (var2 != null) {
         call(var2.getClass(), var2, "setFrameRateTarget", new Class[]{int.class}, var1);
         dirtyDyn = true;
      }
   }

   public static int dynFpsIdle() {
      Object var0 = dynFps();
      Object var1 = var0 == null ? null : call(var0.getClass(), var0, "idle", new Class[0]);
      return var1 != null && var1 != NONE && call(var1.getClass(), var1, "timeout", new Class[0]) instanceof Integer var2 ? var2 : 0;
   }

   public static void setDynFpsIdle(int var0) {
      Object var1 = dynFps();
      Object var2 = var1 == null ? null : call(var1.getClass(), var1, "idle", new Class[0]);
      if (var2 != null && var2 != NONE) {
         call(var2.getClass(), var2, "setTimeout", new Class[]{int.class}, Math.max(0, var0));
         dirtyDyn = true;
      }
   }

   private static void saveDynFps() {
      Object var0 = dynFps();
      if (var0 != null) {
         call(var0.getClass(), var0, "save", new Class[0]);
      }

      call(cls("dynamic_fps.impl.DynamicFPSMod"), null, "onConfigChanged", new Class[0]);
      dirtyDyn = false;
   }

   public static void saveAll() {
      if (dirtyVoxy) {
         saveVoxy();
      }

      if (dirtyEmb) {
         saveEmbeddium();
      }

      if (reloadAfter) {
         reloadAfter = false;
         reloadChunks();
      }

      if (dirtyDyn) {
         saveDynFps();
      }
   }

   private static void capVoxy() {
      voxyCapped = true;
      if (System.getProperty("voxy.geometryBufferSizeOverrideMB", "").isEmpty()) {
         int var0 = 0;

         try {
            if (GL.getCapabilities().GL_NVX_gpu_memory_info) {
               var0 = GL11.glGetInteger(36935) / 1024;
            }
         } catch (Throwable var2) {
         }

         int var1 = var0 <= 0 ? 1024 : Math.max(512, Math.min(2048, var0 / 8));
         System.setProperty("voxy.geometryBufferSizeOverrideMB", String.valueOf(var1));
         FLPV.LOGGER.info("[FLPV] far land (Voxy): at most {} MB of video memory, the card has {}", var1, var0 <= 0 ? "an unknown amount" : var0 + " MB");
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent var0) {
      if (!voxyCapped) {
         capVoxy();
      }

      if (var0.phase == Phase.END && ++fogTick >= 40) {
         fogTick = 0;
         keepFog();
         keepSight();
         keepVoxy();
      }
   }

   public static void keepSight() {
      Options var0 = Minecraft.getInstance().options;
      boolean var1 = false;
      if ((Integer)var0.renderDistance().get() < 6) {
         var0.renderDistance().set(6);
         var1 = true;
      }

      if ((Double)var0.entityDistanceScaling().get() < 1.0) {
         var0.entityDistanceScaling().set(1.0);
         var1 = true;
      }

      if (var1) {
         var0.save();
      }
   }

   public static void keepFog() {
      Object var0 = voxyConfig();
      if (var0 != null && !bool(var0, "renderVanillaFog") && set(var0, "renderVanillaFog", true)) {
         saveVoxy();
      }

      Object var1 = get(extra(), "renderSettings");
      if (var1 != null) {
         int var2 = Minecraft.getInstance().options.getEffectiveRenderDistance();
         boolean var3 = false;
         int var4 = integer(var1, "fogDistance");
         if (var4 != 0 && (var4 >= 33 || var4 > var2)) {
            var3 = set(var1, "fogDistance", 0);
         }

         if (get(var1, "dimensionFogDistanceMap") instanceof Map<?, ?> var5Raw) {
            @SuppressWarnings("unchecked")
            Map<Object, Object> var5 = (Map<Object, Object>)var5Raw;
            for (Entry<Object, Object> var7 : var5.entrySet()) {
               if (var7.getValue() instanceof Integer var8 && var8 != 0 && (var8 >= 33 || var8 > var2)) {
                  var7.setValue(0);
                  var3 = true;
               }
            }
         }

         if (var3) {
            saveExtra();
         }
      }
   }
}
