package com.fullfud.fullfud.client.vfx;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;

public final class ReusableVfxBuffer {
   private ReusableVfxBuffer() {
   }

   public static BufferBuilder prepare(BufferBuilder builder) {
      finish(builder);
      return builder;
   }

   public static void finish(BufferBuilder builder) {
      if (builder.building()) {
         RenderedBuffer unfinished = builder.endOrDiscardIfEmpty();
         if (unfinished != null) {
            unfinished.release();
         }
      }

      builder.discard();
   }
}
