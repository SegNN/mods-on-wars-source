package com.flpv.inbound.client.render;

import com.flpv.inbound.Inbound;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Locale;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4f;

final class VoxyDepth implements LodDepth.Source {
   private static final String CORE = "me.cortex.voxy.client.core.";
   private final Method renderSystem;
   private final Method viewport;
   private final Method depthTex;
   private final Method zeroToOne;
   private final Method reverseZ;
   private final Method clearDepth;
   private final Method nearDepth;
   private final Field pipeline;
   private final Field fb;
   private final Field properties;
   private final Field textureId;
   private final Field projection;
   private final Field frameId;
   private int taken = -1;
   private int last = -1;
   private int logged = -1;
   private String described = "";
   private boolean broken;
   private final Matrix4f projectionCopy = new Matrix4f();
   private final Vector4f point = new Vector4f();

   VoxyDepth(ClassLoader var1) throws ReflectiveOperationException {
      Class var2 = Class.forName("me.cortex.voxy.client.core.IGetVoxyRenderSystem", false, var1);
      Class var3 = Class.forName("me.cortex.voxy.client.core.VoxyRenderSystem", false, var1);
      Class var4 = Class.forName("me.cortex.voxy.client.core.AbstractRenderPipeline", false, var1);
      Class var5 = Class.forName("me.cortex.voxy.client.core.rendering.util.DepthFramebuffer", false, var1);
      Class var6 = Class.forName("me.cortex.voxy.client.core.gl.GlTexture", false, var1);
      Class var7 = Class.forName("me.cortex.voxy.client.core.rendering.Viewport", false, var1);
      this.renderSystem = var2.getMethod("getNullable");
      this.viewport = var3.getMethod("getViewport");
      this.pipeline = var3.getDeclaredField("pipeline");
      this.pipeline.setAccessible(true);
      this.fb = var4.getField("fb");
      this.depthTex = var5.getMethod("getDepthTex");
      this.textureId = var6.getField("id");
      Field var8 = null;
      Method var9 = null;
      Method var10 = null;
      Method var11 = null;
      Method var12 = null;

      try {
         Class var13 = Class.forName("me.cortex.voxy.client.core.RenderProperties", false, var1);
         var8 = var4.getField("properties");
         var9 = var13.getMethod("isZero2One");
         var10 = var13.getMethod("isReverseZ");
         var11 = var13.getMethod("clearDepth");
         var12 = var13.getMethod("inverseClearDepth");
      } catch (ClassNotFoundException var14) {
         Inbound.LOG.info("Voxy 0.2.14 depth adapter: ordinary OpenGL depth pipeline");
      }

      this.properties = var8;
      this.zeroToOne = var9;
      this.reverseZ = var10;
      this.clearDepth = var11;
      this.nearDepth = var12;
      this.projection = var7.getField("projection");
      this.frameId = var7.getField("frameId");
   }

   @Nullable
   static LodDepth.Source init() {
      if (!ModList.get().isLoaded("voxy")) {
         return null;
      } else if (!Boolean.parseBoolean(System.getProperty("inbound.lodDepth.voxy", "true"))) {
         Inbound.LOG.info("Voxy depth for the effects layer: off (-Dinbound.lodDepth.voxy=false)");
         return null;
      } else {
         try {
            VoxyDepth var0 = new VoxyDepth(VoxyDepth.class.getClassLoader());
            Inbound.LOG.info("Voxy depth for the effects layer: classes found, reading its depth texture (read-only)");
            return var0;
         } catch (RuntimeException | ReflectiveOperationException | LinkageError var1) {
            Inbound.LOG
               .warn("Voxy: its classes differ from Voxy 0.2.16 the mod reads ({}) — Voxy terrain does not hide distant smoke and blasts", var1.toString());
            return null;
         }
      }
   }

   @Override
   public boolean current(LodDepth.View var1) {
      if (this.broken) {
         return false;
      } else {
         try {
            Object var2 = this.renderSystem.invoke(null);
            if (var2 == null) {
               return false;
            } else {
               Object var3 = this.viewport.invoke(var2);
               Object var4 = this.pipeline.get(var2);
               if (var3 != null && var4 != null) {
                  int var5 = this.frameId.getInt(var3);
                  if (var5 == this.taken) {
                     return false;
                  } else {
                     this.last = var5;
                     Object var6 = this.fb.get(var4);
                     Object var7 = var6 == null ? null : this.depthTex.invoke(var6);
                     int var8 = var7 == null ? 0 : this.textureId.getInt(var7);
                     if (var8 <= 0) {
                        return false;
                     } else {
                        Object var9 = this.properties == null ? null : this.properties.get(var4);
                        boolean var10 = var9 != null && (Boolean)this.zeroToOne.invoke(var9);
                        boolean var11 = var9 != null && (Boolean)this.reverseZ.invoke(var9);
                        var1.texture = var8;
                        var1.negativeOneToOne = !var10;
                        var1.empty = var9 == null ? 1.0F : ((Number)this.clearDepth.invoke(var9)).floatValue();
                        var1.world = var9 == null ? 0.0F : ((Number)this.nearDepth.invoke(var9)).floatValue();
                        var1.pinsWorldDepth = true;
                        this.projectionCopy.set((Matrix4fc)this.projection.get(var3)).invert(var1.inverseProjection);
                        if (!var1.inverseProjection.isFinite()) {
                           return false;
                        } else {
                           int var12 = (var11 ? 1 : 0) | (var10 ? 2 : 0);
                           if (var12 != this.logged) {
                              this.logged = var12;
                              this.described = LodDepth.describe(
                                 !var11,
                                 var1.negativeOneToOne,
                                 var1.empty,
                                 this.nearest(var1, var11),
                                 String.format(Locale.ROOT, ", Minecraft pixels marked %.1f", var1.world)
                              );
                              Inbound.LOG.info("Voxy depth for the effects layer: {}", this.described);
                           }

                           var1.source = "Voxy";
                           var1.how = this.described;
                           return true;
                        }
                     }
                  }
               } else {
                  return false;
               }
            }
         } catch (LinkageError | ReflectiveOperationException | RuntimeException var13) {
            this.broken = true;
            Inbound.LOG
               .warn("Voxy depth for the effects layer: reading Voxy failed ({}), Voxy terrain no longer hides distant smoke and blasts", var13.toString());
            return false;
         }
      }
   }

   @Override
   public void endFrame() {
      if (!this.broken) {
         try {
            Object var1 = this.renderSystem.invoke(null);
            Object var2 = var1 == null ? null : this.viewport.invoke(var1);
            this.taken = var2 == null ? this.last : this.frameId.getInt(var2);
         } catch (LinkageError | ReflectiveOperationException | RuntimeException var3) {
            this.taken = this.last;
         }
      }
   }

   private float nearest(LodDepth.View var1, boolean var2) {
      float var3 = var2 ? 1.0F : 0.0F;
      var1.inverseProjection.transform(this.point.set(0.0F, 0.0F, var1.negativeOneToOne ? var3 * 2.0F - 1.0F : var3, 1.0F));
      return -this.point.z / this.point.w;
   }
}
