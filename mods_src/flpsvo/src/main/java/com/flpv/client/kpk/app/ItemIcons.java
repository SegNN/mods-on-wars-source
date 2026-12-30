package com.flpv.client.kpk.app;

import com.flpv.FLPV;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class ItemIcons {
   private static final int SIZE = 96;
   private static final Map<String, TextureTarget> READY = new HashMap<>();
   private static final Set<String> FAILED = new HashSet<>();
   private static final Queue<String[]> QUEUE = new ArrayDeque<>();
   private static final Set<String> QUEUED = new HashSet<>();
   private static final Map<String, Supplier<ItemStack>> SUPPLIED = new HashMap<>();
   private static final int LARGE = 256;
   private static final Map<String, Integer> RETRIES = new HashMap<>();
   private static final Map<String, Object[]> LATER = new HashMap<>();

   private ItemIcons() {
   }

   private static String key(String var0, String var1) {
      return var0 + "|" + (var1 == null ? "" : var1);
   }

   public static int texture(String var0, String var1) {
      String var2 = key(var0, var1);
      TextureTarget var3 = READY.get(var2);
      if (var3 != null) {
         return var3.getColorTextureId();
      } else {
         if (!FAILED.contains(var2) && QUEUED.add(var2)) {
            QUEUE.add(new String[]{var2, var0, var1});
         }

         return 0;
      }
   }

   public static int textureOf(String var0, Supplier<ItemStack> var1) {
      String var2 = "s:" + var0;
      TextureTarget var3 = READY.get(var2);
      if (var3 != null) {
         return var3.getColorTextureId();
      } else {
         if (!FAILED.contains(var2) && QUEUED.add(var2)) {
            SUPPLIED.put(var2, var1);
            QUEUE.add(new String[]{var2, var0, null});
         }

         return 0;
      }
   }

   public static int textureLarge(String var0, String var1) {
      String var2 = "L:" + key(var0, var1);
      TextureTarget var3 = READY.get(var2);
      if (var3 != null) {
         return var3.getColorTextureId();
      } else {
         if (!FAILED.contains(var2) && QUEUED.add(var2)) {
            QUEUE.add(new String[]{var2, var0, var1});
         }

         return 0;
      }
   }

   public static boolean failedLarge(String var0, String var1) {
      return FAILED.contains("L:" + key(var0, var1));
   }

   public static boolean failedOf(String var0) {
      return FAILED.contains("s:" + var0);
   }

   public static boolean failed(String var0, String var1) {
      return FAILED.contains(key(var0, var1));
   }

   public static ItemStack stackOf(String var0, String var1) {
      ResourceLocation var2 = ResourceLocation.tryParse(var0);
      if (var2 != null && BuiltInRegistries.ITEM.containsKey(var2)) {
         ItemStack var3 = new ItemStack((ItemLike)BuiltInRegistries.ITEM.get(var2));
         if (var1 != null && !var1.isBlank()) {
            try {
               CompoundTag var4 = TagParser.parseTag(var1);
               var3.setTag(var4);
            } catch (Exception var5) {
            }
         }

         return var3;
      } else {
         return ItemStack.EMPTY;
      }
   }

   private static boolean missing(TextureTarget var0) {
      try {
         NativeImage var1 = new NativeImage(var0.width, var0.height, false);

         boolean var13;
         try {
            GlStateManager._bindTexture(var0.getColorTextureId());
            var1.downloadTexture(0, false);
            int var2 = 0;
            int var3 = 0;

            for (byte var4 = 0; var4 < var0.height; var4 += 2) {
               for (byte var5 = 0; var5 < var0.width; var5 += 2) {
                  int var6 = var1.getPixelRGBA(var5, var4);
                  if (var6 >>> 24 >= 16) {
                     var2++;
                     int var7 = var6 & 0xFF;
                     int var8 = var6 >> 8 & 0xFF;
                     int var9 = var6 >> 16 & 0xFF;
                     if (var7 > 200 && var9 > 200 && var8 < 40) {
                        var3++;
                     }
                  }
               }
            }

            var13 = var2 > 0 && var3 * 10 > var2;
         } catch (Throwable var11) {
            try {
               var1.close();
            } catch (Throwable var10) {
               var11.addSuppressed(var10);
            }

            throw var11;
         }

         var1.close();
         return var13;
      } catch (Throwable var12) {
         return false;
      }
   }

   @SubscribeEvent
   public static void onRenderTick(RenderTickEvent var0) {
      if (var0.phase == Phase.START && !LATER.isEmpty()) {
         long var1 = System.currentTimeMillis();
         Iterator var3 = LATER.entrySet().iterator();

         while (var3.hasNext()) {
            Entry var4 = (Entry)var3.next();
            if ((Long)((Object[])var4.getValue())[1] <= var1) {
               String[] var5 = (String[])((Object[])var4.getValue())[0];
               var3.remove();
               if (QUEUED.add(var5[0])) {
                  QUEUE.add(var5);
               }
            }
         }
      }

      if (var0.phase == Phase.START && !QUEUE.isEmpty()) {
         Minecraft var7 = Minecraft.getInstance();
         if (var7.level != null) {
            for (int var2 = 0; var2 < 2 && !QUEUE.isEmpty(); var2++) {
               String[] var8 = QUEUE.poll();
               QUEUED.remove(var8[0]);

               try {
                  Supplier var9 = SUPPLIED.remove(var8[0]);
                  TextureTarget var10 = draw(var7, var9 != null ? (ItemStack)var9.get() : stackOf(var8[1], var8[2]), var8[0].startsWith("L:") ? 256 : 96);
                  if (var10 == null) {
                     FAILED.add(var8[0]);
                  } else if (missing(var10) && RETRIES.merge(var8[0], 1, Integer::sum) <= 20) {
                     var10.destroyBuffers();
                     if (var9 != null) {
                        SUPPLIED.put(var8[0], var9);
                     }

                     LATER.put(var8[0], new Object[]{var8, System.currentTimeMillis() + 1000L});
                  } else {
                     READY.put(var8[0], var10);
                  }
               } catch (Throwable var6) {
                  FAILED.add(var8[0]);
                  FLPV.LOGGER.warn("Item icon {} failed: {}", var8[1], var6.toString());
                  var7.getMainRenderTarget().bindWrite(true);
               }
            }
         }
      }
   }

   private static TextureTarget draw(Minecraft var0, ItemStack var1, int var2) {
      if (var1.isEmpty()) {
         return null;
      } else {
         RenderTarget var3 = var0.getMainRenderTarget();
         TextureTarget var4 = new TextureTarget(var2, var2, true, Minecraft.ON_OSX);
         var4.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
         var4.clear(Minecraft.ON_OSX);
         var4.bindWrite(true);
         Matrix4f var5 = RenderSystem.getProjectionMatrix();
         VertexSorting var6 = RenderSystem.getVertexSorting();
         PoseStack var7 = RenderSystem.getModelViewStack();

         try {
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F, 16.0F, 16.0F, 0.0F, -1000.0F, 1000.0F), VertexSorting.ORTHOGRAPHIC_Z);
            var7.pushPose();
            var7.setIdentity();
            RenderSystem.applyModelViewMatrix();
            GuiGraphics var8 = new GuiGraphics(var0, var0.renderBuffers().bufferSource());
            var8.renderItem(var1, 0, 0);
            var8.flush();
         } finally {
            var7.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(var5, var6);
            var3.bindWrite(true);
         }

         var4.setFilterMode(9729);
         return var4;
      }
   }

   public static void clear() {
      for (TextureTarget var1 : READY.values()) {
         var1.destroyBuffers();
      }

      READY.clear();
      FAILED.clear();
      RETRIES.clear();
      LATER.clear();
      QUEUE.clear();
      QUEUED.clear();
      SUPPLIED.clear();
   }
}
