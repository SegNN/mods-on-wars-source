package com.flpv.client;

import com.flpv.FLPV;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class VideoMemory {
   private static final int GIVEN = Integer.getInteger("flpv.itemPictures", -1);
   private static final int FONT = Math.max(256, Integer.getInteger("flpv.fontPage", 1024));
   private static final AtomicInteger smaller = new AtomicInteger();
   private static volatile int card;

   private VideoMemory() {
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void look(RegisterClientReloadListenersEvent var0) {
      try {
         if (GL.getCapabilities().GL_NVX_gpu_memory_info) {
            card = GL11.glGetInteger(36935) / 1024;
         } else if (GL.getCapabilities().GL_ATI_meminfo) {
            int[] var1 = new int[4];
            GL11.glGetIntegerv(34812, var1);
            card = var1[0] / 1024;
         }
      } catch (Throwable var2) {
      }

      FLPV.LOGGER.info("[FLPV] video memory: {}, pictures of items up to {}", card <= 0 ? "unknown" : card + " MB", itemCap());
   }

   public static int card() {
      return card;
   }

   public static boolean tight() {
      return card > 0 && card <= 4608;
   }

   public static int fontPage() {
      return FONT;
   }

   private static int itemCap() {
      return GIVEN >= 0 ? GIVEN : (tight() ? 96 : 256);
   }

   public static SpriteContents fit(SpriteContents var0, NativeImage var1) {
      int var2 = itemCap();
      int var3 = var0.width();
      int var4 = var0.height();
      int var5 = Math.max(var3, var4);
      String var6 = var0.name().getPath();
      boolean var7 = var2 > 0 && var2 <= 128 && var6.startsWith("block/");
      if (var7) {
         var2 = 256;
      } else if (var2 > 0 && var2 < 128 && (var5 <= 128 || var6.endsWith("_3d")) && var0.name().getNamespace().equals("flpv")) {
         return var0;
      }

      if (var2 >= 16
         && var5 > var2
         && var1 != null
         && var1.getWidth() == var3
         && var1.getHeight() == var4
         && var1.format() == Format.RGBA
         && (var7 || var6.startsWith("item/"))) {
         int var8 = side(var3, var5, var2);
         int var9 = side(var4, var5, var2);
         NativeImage var10 = shrink(var1, var8, var9);
         SpriteContents var11 = new SpriteContents(var0.name(), new FrameSize(var8, var9), var10, AnimationMetadataSection.EMPTY, var0.forgeMeta);
         var0.close();
         smaller.incrementAndGet();
         return var11;
      } else {
         return var0;
      }
   }

   public static int smaller() {
      return smaller.get();
   }

   private static int side(int var0, int var1, int var2) {
      return Math.max(16, Math.round((float)var0 * var2 / var1 / 16.0F) * 16);
   }

   private static NativeImage shrink(NativeImage var0, int var1, int var2) {
      int var3 = var0.getWidth();
      int var4 = var0.getHeight();
      NativeImage var5 = new NativeImage(Format.RGBA, var1, var2, false);

      for (int var6 = 0; var6 < var2; var6++) {
         int var7 = var6 * var4 / var2;
         int var8 = Math.max(var7 + 1, (var6 + 1) * var4 / var2);

         for (int var9 = 0; var9 < var1; var9++) {
            int var10 = var9 * var3 / var1;
            int var11 = Math.max(var10 + 1, (var9 + 1) * var3 / var1);
            int var12 = 0;
            int var13 = 0;
            int var14 = 0;
            int var15 = 0;

            for (int var16 = var7; var16 < var8; var16++) {
               for (int var17 = var10; var17 < var11; var17++) {
                  int var18 = var0.getPixelRGBA(var17, var16);
                  int var19 = var18 >>> 24;
                  var12 += var19;
                  var13 += (var18 >> 16 & 0xFF) * var19;
                  var14 += (var18 >> 8 & 0xFF) * var19;
                  var15 += (var18 & 0xFF) * var19;
               }
            }

            int var20 = var12 / ((var8 - var7) * (var11 - var10));
            var5.setPixelRGBA(var9, var6, var20 < 8 ? 0 : var20 << 24 | var13 / var12 << 16 | var14 / var12 << 8 | var15 / var12);
         }
      }

      return var5;
   }
}
