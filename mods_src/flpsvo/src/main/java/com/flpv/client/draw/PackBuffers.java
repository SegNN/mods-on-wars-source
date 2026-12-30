package com.flpv.client.draw;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.renderer.RenderType;

public final class PackBuffers {
   private static final boolean MORE = !"false".equals(System.getProperty("flpv.packBuffers"));
   public static boolean fast = !"false".equals(System.getProperty("flpv.packVerts"));

   private PackBuffers() {
   }

   public static int buffers(int var0) {
      return MORE ? Math.max(var0, 96) : var0;
   }

   public static int size(int var0) {
      return MORE ? Math.min(var0, 131072) : var0;
   }

   public static VertexConsumer writer(RenderType var0, VertexConsumer var1) {
      return fast && var0.mode() == Mode.QUADS ? QuadWriter.delegate(var1) : null;
   }
}
