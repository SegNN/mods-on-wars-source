package com.flpv.inbound.client.render;

import com.flpv.inbound.Inbound;
import java.util.Locale;
import net.minecraftforge.fml.ModList;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class DhDepth implements LodDepth.Source {
   private static final DhDepth SOURCE = new DhDepth();
   private static int logged = -1;
   private static String described = "";
   private static final int UNUSABLE = 8;
   private static final Vector4f VIEW = new Vector4f();
   private static final DhDepth.Frame FRAME = new DhDepth.Frame();
   private static final Matrix4f PROJECTION = new Matrix4f();

   private DhDepth() {
   }

   static LodDepth.Source init() {
      if (!ModList.get().isLoaded("distanthorizons")) {
         return null;
      } else {
         try {
            if (!DhDepthApi.supported()) {
               return null;
            } else {
               DhDepthApi.subscribe();
               return SOURCE;
            }
         } catch (LinkageError var1) {
            Inbound.LOG.warn("Distant Horizons: API differs from the one the mod was built for — DH terrain does not hide distant smoke and blasts", var1);
            return null;
         }
      }
   }

   @Override
   public boolean current(LodDepth.View var1) {
      DhDepth.Frame var2 = FRAME;
      if (!DhDepthApi.current(var2)) {
         return false;
      } else {
         Matrix4f var3 = PROJECTION.set(var2.projection);
         if (irisDrawn(var2.foreign, var2.forward, var2.negativeOneToOne)) {
            irisPlanes(var3, var2.near, var2.far);
         }

         var3.invert(var1.inverseProjection);
         var1.texture = var2.texture;
         var1.negativeOneToOne = var2.negativeOneToOne;
         var1.empty = var2.empty;
         var1.source = "Distant Horizons";
         int var4 = (var2.forward ? 1 : 0) | (var2.negativeOneToOne ? 2 : 0) | (var2.foreign ? 4 : 0);
         boolean var5 = var1.inverseProjection.isFinite();
         int var6 = var5 ? var4 : 8;
         if (var6 != logged) {
            logged = var6;
            described = LodDepth.describe(
               var2.forward,
               var2.negativeOneToOne,
               var2.empty,
               along(var1.inverseProjection, var2.forward ? 0.0F : 1.0F, var2.negativeOneToOne),
               String.format(Locale.ROOT, " (DH planes %.1f to %.0f), LOD drawn by %s", var2.near, var2.far, var2.foreign ? "the shader pack" : "DH")
            );
            if (var5) {
               Inbound.LOG.info("Distant Horizons depth for the effects layer: {}", described);
            } else {
               Inbound.LOG.warn("Distant Horizons depth for the effects layer: DH projection is not invertible ({}), DH terrain ignored", described);
            }
         }

         var1.how = described;
         return var5;
      }
   }

   static boolean irisDrawn(boolean var0, boolean var1, boolean var2) {
      return var0 && var1 && var2;
   }

   static float along(Matrix4f var0, float var1, boolean var2) {
      var0.transform(VIEW.set(0.0F, 0.0F, var2 ? var1 * 2.0F - 1.0F : var1, 1.0F));
      return -VIEW.z / VIEW.w;
   }

   static Matrix4f irisPlanes(Matrix4f var0, float var1, float var2) {
      return var0.m22((var2 + var1) / (var1 - var2)).m32(2.0F * var2 * var1 / (var1 - var2));
   }

   @Override
   public void endFrame() {
      DhDepthApi.endFrame();
   }

   static final class Frame {
      int texture;
      boolean negativeOneToOne;
      float empty;
      boolean forward;
      boolean foreign;
      final Matrix4f projection = new Matrix4f();
      float near;
      float far;
   }
}
