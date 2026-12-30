package com.flpv.inbound.client.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.joml.Matrix4f;

public final class LodDepth {
   private static final List<LodDepth.Source> SOURCES = new ArrayList<>();

   private LodDepth() {
   }

   public static void init() {
      LodDepth.Source var0 = DhDepth.init();
      if (var0 != null) {
         SOURCES.add(var0);
      }

      LodDepth.Source var1 = VoxyDepth.init();
      if (var1 != null) {
         SOURCES.add(var1);
      }
   }

   public static boolean current(LodDepth.View var0) {
      for (LodDepth.Source var2 : SOURCES) {
         var0.pinsWorldDepth = false;
         var0.world = -1.0F;
         if (var2.current(var0)) {
            return true;
         }
      }

      return false;
   }

   public static void endFrame() {
      for (LodDepth.Source var1 : SOURCES) {
         var1.endFrame();
      }
   }

   static String describe(boolean var0, boolean var1, float var2, float var3, String var4) {
      return String.format(
         Locale.ROOT, "%s Z, NDC %s, empty %.1f, nearest LOD %.1f blocks%s", var0 ? "forward" : "reverse", var1 ? "-1..1" : "0..1", var2, var3, var4
      );
   }

   interface Source {
      boolean current(LodDepth.View var1);

      void endFrame();
   }

   public static final class View {
      public int texture;
      public final Matrix4f inverseProjection = new Matrix4f();
      public boolean negativeOneToOne;
      public float empty;
      public float world = -1.0F;
      public boolean pinsWorldDepth;
      String source = "";
      String how = "";

      public String describe() {
         return this.source + ": " + this.how;
      }
   }
}
