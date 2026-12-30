package ivf.forge.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;

public final class IrisCompat {
   private static boolean tried;
   private static Object api;
   private static Method inUse;
   private static boolean phaseTried;
   private static Field particlePhase;
   private static Method translucentParticles;
   private static boolean particleShaderTried;
   private static final long CACHE_NANOS = 100000000L;
   private static long cachedAt;
   private static boolean cached;
   private static Method packName;
   private static long markAt = -1L;
   private static boolean mark;
   private static Method shadowPass;
   private static final boolean FORCED = Boolean.getBoolean("ivf.packPath");

   private IrisCompat() {
   }

   public static boolean shaderPackInUse() {
      if (FORCED) {
         return true;
      } else {
         long now = System.nanoTime();
         if (cachedAt != 0L && now - cachedAt < 100000000L) {
            return cached;
         } else {
            cached = askIris();
            cachedAt = now == 0L ? 1L : now;
            return cached;
         }
      }
   }

   private static boolean askIris() {
      if (!tried) {
         tried = true;

         try {
            Class<?> type = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            api = type.getMethod("getInstance").invoke(null);
            inUse = type.getMethod("isShaderPackInUse");
         } catch (LinkageError | ReflectiveOperationException var2) {
            api = null;
            inUse = null;
         }
      }

      if (api == null) {
         return false;
      } else {
         try {
            return Boolean.TRUE.equals(inUse.invoke(api));
         } catch (RuntimeException | ReflectiveOperationException var1) {
            api = null;
            return false;
         }
      }
   }

   public static boolean additiveMark() {
      if (!shaderPackInUse()) {
         return false;
      } else {
         if (markAt != cachedAt) {
            markAt = cachedAt;
            mark = false;
            if (Integer.getInteger("flpv.photon.version", 0) >= 9) {
               try {
                  if (packName == null) {
                     packName = Class.forName("net.irisshaders.iris.Iris").getMethod("getCurrentPackName");
                  }

                  mark = "FP-Photon.zip".equals(packName.invoke(null));
               } catch (LinkageError | ReflectiveOperationException var1) {
                  mark = false;
               }
            }
         }

         return mark;
      }
   }

   public static boolean shadowPass() {
      if (shaderPackInUse() && api != null) {
         try {
            if (shadowPass == null) {
               Method found = api.getClass().getMethod("isRenderingShadowPass");
               found.setAccessible(true);
               shadowPass = found;
            }

            return Boolean.TRUE.equals(shadowPass.invoke(api));
         } catch (RuntimeException | ReflectiveOperationException var1) {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean opaqueParticlePhase(Object engine) {
      if (!tried) {
         shaderPackInUse();
      }

      if (api == null && !FORCED) {
         return false;
      } else {
         if (!phaseTried) {
            phaseTried = true;

            try {
               particlePhase = engine.getClass().getDeclaredField("phase");
               particlePhase.setAccessible(true);
            } catch (RuntimeException | ReflectiveOperationException var3) {
               particlePhase = null;
            }
         }

         if (particlePhase == null) {
            return false;
         } else {
            try {
               return "OPAQUE".equals(String.valueOf(particlePhase.get(engine)));
            } catch (IllegalAccessException var2) {
               return false;
            }
         }
      }
   }

   public static ShaderInstance particleShader() {
      if (!particleShaderTried) {
         particleShaderTried = true;

         try {
            translucentParticles = Class.forName("net.irisshaders.iris.pipeline.programs.ShaderAccess").getMethod("getParticleTranslucentShader");
         } catch (LinkageError | ReflectiveOperationException var2) {
            translucentParticles = null;
         }
      }

      if (translucentParticles != null) {
         try {
            ShaderInstance shader = (ShaderInstance)translucentParticles.invoke(null);
            if (shader != null) {
               return shader;
            }
         } catch (ReflectiveOperationException var1) {
            translucentParticles = null;
         }
      }

      return GameRenderer.getParticleShader();
   }
}
