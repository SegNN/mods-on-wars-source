package com.flpv.client.patch;

import com.flpv.FLPV;
import com.flpv.look.FLPVDrawnPatch;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class DrawnPatchClient {
   private static final int MAX_TEXTURES = 64;
   private static final long RELEASE_MS = 30000L;
   private static final Map<UUID, DrawnPatchClient.State> STATES = new HashMap<>();
   private static final Map<Long, int[]> PIXELS = new HashMap<>();
   private static final Map<Long, DrawnPatchClient.Tex> TEXTURES = new HashMap<>();
   private static int sequence;
   private static int previewSpot = -1;
   private static boolean resultOk;
   private static String resultText;
   private static int ticks;

   private DrawnPatchClient() {
   }

   public static void receiveState(FriendlyByteBuf var0) {
      UUID var1 = var0.readUUID();
      byte var2 = var0.readByte();
      long var3 = var0.readLong();
      if (var0.readBoolean()) {
         int[] var5 = new int[256];

         for (int var6 = 0; var6 < var5.length; var6++) {
            var5[var6] = FLPVDrawnPatch.clean(var0.readInt());
         }

         if (var3 != 0L) {
            PIXELS.put(var3, var5);
         }
      }

      if (var2 > 0 && var2 < 6 && var3 != 0L) {
         STATES.put(var1, new DrawnPatchClient.State(var2, var3));
      } else {
         Minecraft var7 = Minecraft.getInstance();
         if (var7.player != null && var1.equals(var7.player.getUUID()) && var3 != 0L) {
            STATES.put(var1, new DrawnPatchClient.State(0, var3));
         } else {
            STATES.remove(var1);
         }
      }
   }

   public static void receiveResult(FriendlyByteBuf var0) {
      resultOk = var0.readBoolean();
      resultText = var0.readUtf(120);
   }

   public static String takeResult() {
      String var0 = resultText;
      resultText = null;
      return var0;
   }

   public static boolean lastResultOk() {
      return resultOk;
   }

   public static int[] pixelsOf(UUID var0) {
      DrawnPatchClient.State var1 = var0 == null ? null : STATES.get(var0);
      return var1 != null && var1.hash != 0L ? PIXELS.get(var1.hash) : null;
   }

   public static int spotOf(UUID var0) {
      DrawnPatchClient.State var1 = var0 == null ? null : STATES.get(var0);
      return var1 == null ? 0 : var1.spot;
   }

   public static void setPreviewSpot(int var0) {
      previewSpot = var0;
   }

   static int drawSpot(UUID var0) {
      if (STATES.isEmpty()) {
         return 0;
      } else {
         DrawnPatchClient.State var1 = STATES.get(var0);
         if (var1 != null && var1.hash != 0L) {
            if (previewSpot >= 0) {
               Minecraft var2 = Minecraft.getInstance();
               if (var2.player != null && var0.equals(var2.player.getUUID())) {
                  return previewSpot;
               }
            }

            return var1.spot;
         } else {
            return 0;
         }
      }
   }

   static RenderType renderType(UUID var0) {
      DrawnPatchClient.State var1 = STATES.get(var0);
      if (var1 != null && var1.hash != 0L) {
         DrawnPatchClient.Tex var2 = TEXTURES.get(var1.hash);
         if (var2 == null) {
            int[] var3 = PIXELS.get(var1.hash);
            if (var3 == null || TEXTURES.size() >= 64) {
               return null;
            }

            var2 = build(var1.hash, var3);
            if (var2 == null) {
               return null;
            }

            TEXTURES.put(var1.hash, var2);
         }

         var2.lastUse = Util.getMillis();
         return var2.type;
      } else {
         return null;
      }
   }

   private static DrawnPatchClient.Tex build(long var0, int[] var2) {
      try {
         NativeImage var3 = new NativeImage(Format.RGBA, 16, 16, false);

         for (int var4 = 0; var4 < 16; var4++) {
            for (int var5 = 0; var5 < 16; var5++) {
               int var6 = var2[var4 * 16 + var5];
               var3.setPixelRGBA(var5, var4, var6 & -16711936 | (var6 & 0xFF) << 16 | var6 >> 16 & 0xFF);
            }
         }

         DynamicTexture var8 = new DynamicTexture(var3);
         var8.setFilter(false, false);
         ResourceLocation var9 = new ResourceLocation("flpv", "dpatch/" + Long.toHexString(var0) + "_" + ++sequence);
         Minecraft.getInstance().getTextureManager().register(var9, var8);
         DrawnPatchClient.Tex var10 = new DrawnPatchClient.Tex(var9);
         var10.lastUse = Util.getMillis();
         return var10;
      } catch (Throwable var7) {
         FLPV.LOGGER.warn("[Patch] the drawn patch texture could not be made: {}", var7.toString());
         return null;
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END && !TEXTURES.isEmpty() && ++ticks % 100 == 0) {
         long var1 = Util.getMillis();
         Iterator var3 = TEXTURES.values().iterator();

         while (var3.hasNext()) {
            DrawnPatchClient.Tex var4 = (DrawnPatchClient.Tex)var3.next();
            if (var1 - var4.lastUse >= 30000L) {
               release(var4);
               var3.remove();
            }
         }
      }
   }

   private static void release(DrawnPatchClient.Tex var0) {
      try {
         Minecraft.getInstance().getTextureManager().release(var0.loc);
      } catch (Throwable var2) {
      }
   }

   @SubscribeEvent
   public static void onLoggingOut(LoggingOut var0) {
      try {
         for (DrawnPatchClient.Tex var2 : TEXTURES.values()) {
            release(var2);
         }

         TEXTURES.clear();
         STATES.clear();
         PIXELS.clear();
         previewSpot = -1;
      } catch (Throwable var3) {
      }
   }

   private record State(int spot, long hash) {
   }

   private static final class Tex {
      final ResourceLocation loc;
      final RenderType type;
      long lastUse;

      Tex(ResourceLocation var1) {
         this.loc = var1;
         this.type = RenderType.entityCutoutNoCull(var1);
      }
   }
}
