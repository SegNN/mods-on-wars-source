package com.flpv.client.heads;

import com.flpv.FLPV;
import com.flpv.client.FLPVClientData;
import com.flpv.client.look.ClientLook;
import com.flpv.client.look.HairStore;
import com.flpv.data.FLPVTeam;
import com.flpv.heads.HeadFormat;
import com.flpv.heads.HeadSide;
import com.flpv.heads.HeadStore;
import com.flpv.look.LookData;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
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
public final class ClientHeads {
   static final int MAX_TEXTURES = 96;
   static final int MAX_PLAYERS = 512;
   static final long RETRY_MS = 500L;
   static final long RELEASE_DELAY_MS = 1000L;
   private static final String NAMESPACE = "flpv";
   private static final String PATH_PREFIX = "heads/";
   private static final Map<UUID, ClientHeads.Slots> HEADS = new HashMap<>();
   private static final Map<UUID, Map<Object, ClientHeads.Built>> BUILT = new HashMap<>();
   private static final Map<UUID, Map<ResourceLocation, Long>> WAIT = new HashMap<>();
   private static final Map<ResourceLocation, ResourceLocation> BASE_OF = new HashMap<>();
   private static final List<Object[]> GRAVE = new ArrayList<>();
   private static int sequence;
   private static int builtCount;
   private static boolean warned;
   private static final Map<String, Integer> HAIR = new HashMap<>();

   private ClientHeads() {
   }

   public static void onUpdate(UUID var0, int var1, String var2, byte[] var3) {
      HeadSide var4 = HeadSide.byId(var1);
      if (var0 != null && var4 != null && HeadFormat.validHash(var2) && HeadFormat.clientOk(var3)) {
         if (HEADS.containsKey(var0) || HEADS.size() < 512) {
            HEADS.computeIfAbsent(var0, var0x -> new ClientHeads.Slots()).s[var4.id] = new HeadStore.Slot(var2, var3);
         }
      }
   }

   public static void onClear(UUID var0, int var1) {
      ClientHeads.Slots var2 = HEADS.get(var0);
      if (var2 != null) {
         if (var1 == 255) {
            HEADS.remove(var0);
         } else {
            HeadSide var3 = HeadSide.byId(var1);
            if (var3 == null) {
               return;
            }

            var2.s[var3.id] = null;
            if (var2.empty()) {
               HEADS.remove(var0);
            }
         }

         dropTextures(var0);
      }
   }

   public static void clearAll() {
      HEADS.clear();

      for (UUID var1 : new ArrayList<>(BUILT.keySet())) {
         dropTextures(var1);
      }

      BUILT.clear();
      WAIT.clear();
      flushGrave(Long.MAX_VALUE);
   }

   @SubscribeEvent
   public static void onLoggingOut(LoggingOut var0) {
      try {
         clearAll();
      } catch (Throwable var2) {
      }
   }

   public static boolean isOurs(ResourceLocation var0) {
      return var0 != null && "flpv".equals(var0.getNamespace()) && var0.getPath().startsWith("heads/");
   }

   public static ResourceLocation baseOf(ResourceLocation var0) {
      ResourceLocation var1 = var0 == null ? null : BASE_OF.get(var0);
      return ClientLook.baseOf(var1 != null ? var1 : var0);
   }

   private static HeadSide sideOf(UUID var0) {
      FLPVTeam var1 = FLPVClientData.sideOfUniform(FLPVClientData.getUniform(var0));
      if (!var1.isPlayable()) {
         Minecraft var2 = Minecraft.getInstance();
         if (var2.player != null && var0.equals(var2.player.getUUID())) {
            var1 = FLPVClientData.localTeam();
         }
      }

      return var1 == FLPVTeam.RED ? HeadSide.RED : (var1 == FLPVTeam.BLUE ? HeadSide.BLUE : null);
   }

   public static ResourceLocation overlay(UUID var0, ResourceLocation var1) {
      if (var0 != null && var1 != null && !isOurs(var1)) {
         var1 = ClientLook.overlay(var0, var1);
         if (HEADS.isEmpty() || ClientLook.ownFace(var0, var1)) {
            return var1;
         } else if (!RenderSystem.isOnRenderThread()) {
            return var1;
         } else {
            try {
               ClientHeads.Slots var2 = HEADS.get(var0);
               if (var2 == null) {
                  return var1;
               } else {
                  HeadSide var3 = HeadSide.pick(sideOf(var0), var2.s[1] != null, var2.s[2] != null, var2.s[0] != null);
                  if (var3 == null) {
                     return var1;
                  } else {
                     HeadStore.Slot var4 = var2.s[var3.id];
                     long var5 = System.currentTimeMillis();
                     Map var7 = BUILT.get(var0);
                     int var8 = HairStore.worn(var0);
                     Object var9 = HairStore.onBody() ? new ClientHeads.OnBody(var1, var8) : var1;
                     ClientHeads.Built var10 = var7 == null ? null : (ClientHeads.Built)var7.get(var9);
                     String var11 = signature(var0, var4);
                     if (var10 != null && var10.worn == var8 && var10.hash.equals(var11)) {
                        var10.lastUse = var5;
                        return var10.texture;
                     } else {
                        Map var12 = WAIT.get(var0);
                        Long var13 = var12 == null ? null : (Long)var12.get(var1);
                        if (var13 != null && var5 < var13) {
                           return var1;
                        } else {
                           ResourceLocation var14 = build(var0, var1, var9, var4, var8, var5);
                           return var14 != null ? var14 : var1;
                        }
                     }
                  }
               }
            } catch (Throwable var15) {
               if (!warned) {
                  warned = true;
                  FLPV.LOGGER.warn("[Heads] a head could not be drawn, the skin stays as it is: {}", var15.toString());
               }

               return var1;
            }
         }
      } else {
         return var1;
      }
   }

   public static int drawnHair(UUID var0, ResourceLocation var1) {
      if (!isOurs(var1)) {
         return -1;
      } else {
         LookData var2 = ClientLook.lookFor(var0);
         ClientHeads.Slots var3 = var2 == null ? null : HEADS.get(var0);
         HeadSide var4 = var3 == null ? null : HeadSide.pick(sideOf(var0), var3.s[1] != null, var3.s[2] != null, var3.s[0] != null);
         return var4 == null ? -1 : HAIR.getOrDefault(var3.s[var4.id].hash(), -1);
      }
   }

   public static boolean drawn(UUID var0) {
      return HEADS.containsKey(var0);
   }

   private static String signature(UUID var0, HeadStore.Slot var1) {
      LookData var2 = ClientLook.lookFor(var0);
      return var2 != null && var2.recolours() ? var1.hash() + "#" + var2.colourKey() : var1.hash();
   }

   static int[] composeHd(int[] var0, byte[] var1, LookData var2) {
      return composeHd(var0, var1, var2, 0);
   }

   private static int[] composeHd(int[] var0, byte[] var1, LookData var2, int var3) {
      int[] var4 = new int[4096];

      for (int var5 = 0; var5 < 64; var5++) {
         for (int var6 = 0; var6 < 64; var6++) {
            var4[var5 * 64 + var6] = var0[2 * var5 * 128 + 2 * var6];
         }
      }

      int[] var12 = HeadCompose.compose(var4, 64, 64, var1);
      if (var12 == null) {
         return null;
      } else {
         var12 = HeadRecolor.apply(var12, var2, var3);
         HairStore.trim(var12, 64, var3);
         int[] var14 = (int[])var0.clone();

         for (int var7 = 0; var7 < 16; var7++) {
            for (int var8 = 0; var8 < 64; var8++) {
               int var9 = var12[var7 * 64 + var8];
               if (var9 != var4[var7 * 64 + var8]) {
                  for (int var10 = 0; var10 < 2; var10++) {
                     for (int var11 = 0; var11 < 2; var11++) {
                        var14[(2 * var7 + var10) * 128 + 2 * var8 + var11] = var9;
                     }
                  }
               }
            }
         }

         return var14;
      }
   }

   private static ResourceLocation build(UUID var0, ResourceLocation var1, Object var2, HeadStore.Slot var3, int var4, long var5) {
      Minecraft var7 = Minecraft.getInstance();
      TextureManager var8 = var7.getTextureManager();
      AbstractTexture var9 = var8.getTexture(var1);
      int[] var10 = null;
      int var11 = 0;
      int var12 = 0;
      if (var9 != null) {
         RenderSystem.bindTexture(var9.getId());
         var11 = GlStateManager._getTexLevelParameter(3553, 0, 4096);
         var12 = GlStateManager._getTexLevelParameter(3553, 0, 4097);
         if (var11 == 64 && var12 >= 64 && var12 <= 256 || var11 == 128 && var12 == 128) {
            NativeImage var13 = new NativeImage(Format.RGBA, var11, var12, false);

            try {
               var13.downloadTexture(0, false);
               var10 = new int[var11 * var12];

               for (int var14 = 0; var14 < var12; var14++) {
                  for (int var15 = 0; var15 < var11; var15++) {
                     var10[var14 * var11 + var15] = var13.getPixelRGBA(var15, var14);
                  }
               }
            } catch (Throwable var20) {
               try {
                  var13.close();
               } catch (Throwable var19) {
                  var20.addSuppressed(var19);
               }

               throw var20;
            }

            var13.close();
         }
      }

      int[] var21;
      if (var10 != null && var11 == 128) {
         var21 = composeHd(var10, var3.pixels(), ClientLook.lookFor(var0), var4);
      } else {
         var21 = var10 == null ? null : HeadCompose.compose(var10, var11, var12, var3.pixels());
         if (var21 != null) {
            var21 = HeadRecolor.apply(var21, ClientLook.lookFor(var0), var4);
         }

         if (var21 != null && var11 == 64) {
            HairStore.trim(var21, 64, var4);
         }
      }

      if (var21 == null) {
         WAIT.computeIfAbsent(var0, var0x -> new HashMap<>()).put(var1, var5 + 500L);
         return null;
      } else {
         NativeImage var22 = new NativeImage(Format.RGBA, var11, var12, false);

         for (int var23 = 0; var23 < var12; var23++) {
            for (int var16 = 0; var16 < var11; var16++) {
               var22.setPixelRGBA(var16, var23, var21[var23 * var11 + var16]);
            }
         }

         DynamicTexture var24 = new DynamicTexture(var22);
         var24.setFilter(false, false);
         if (HAIR.size() > 256) {
            HAIR.clear();
         }

         HAIR.put(var3.hash(), HeadRecolor.lastHair);
         ResourceLocation var25 = new ResourceLocation(
            "flpv", "heads/" + var0.toString().replace("-", "") + "_" + var3.hash().substring(0, 8) + "_" + ++sequence
         );
         var8.register(var25, var24);
         BASE_OF.put(var25, var1);
         Map<Object, ClientHeads.Built> var17 = BUILT.computeIfAbsent(var0, var0x -> new HashMap<>());
         ClientHeads.Built var18 = var17.put(var2, new ClientHeads.Built(signature(var0, var3), var25, var4, var5));
         if (var18 != null) {
            bury(var18.texture, var5);
            builtCount--;
         }

         builtCount++;
         evict(var5);
         flushGrave(var5);
         return var25;
      }
   }

   private static void evict(long var0) {
      while (builtCount > 96) {
         UUID var2 = null;
         Object var3 = null;
         long var4 = Long.MAX_VALUE;

         for (Entry var7 : BUILT.entrySet()) {
            for (Entry<Object, ClientHeads.Built> var9 : ((Map<Object, ClientHeads.Built>)var7.getValue()).entrySet()) {
               if (((ClientHeads.Built)var9.getValue()).lastUse < var4) {
                  var4 = ((ClientHeads.Built)var9.getValue()).lastUse;
                  var2 = (UUID)var7.getKey();
                  var3 = var9.getKey();
               }
            }
         }

         if (var2 == null) {
            return;
         }

         Map var10 = BUILT.get(var2);
         bury(((ClientHeads.Built)var10.remove(var3)).texture, var0);
         builtCount--;
         if (var10.isEmpty()) {
            BUILT.remove(var2);
         }
      }
   }

   private static void dropTextures(UUID var0) {
      Map<Object, ClientHeads.Built> var1 = BUILT.remove(var0);
      WAIT.remove(var0);
      if (var1 != null) {
         long var2 = System.currentTimeMillis();

         for (ClientHeads.Built var5 : var1.values()) {
            bury(var5.texture, var2);
            builtCount--;
         }
      }
   }

   private static void bury(ResourceLocation var0, long var1) {
      GRAVE.add(new Object[]{var0, var1 + 1000L});
   }

   private static void flushGrave(long var0) {
      if (!GRAVE.isEmpty()) {
         TextureManager var2 = Minecraft.getInstance().getTextureManager();
         Iterator var3 = GRAVE.iterator();

         while (var3.hasNext()) {
            Object[] var4 = (Object[])var3.next();
            if (var0 >= (Long)var4[1]) {
               try {
                  var2.release((ResourceLocation)var4[0]);
                  BASE_OF.remove((ResourceLocation)var4[0]);
               } catch (Throwable var6) {
               }

               var3.remove();
            }
         }
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END && !GRAVE.isEmpty()) {
         flushGrave(System.currentTimeMillis());
      }
   }

   private static final class Built {
      final String hash;
      final ResourceLocation texture;
      final int worn;
      long lastUse;

      Built(String var1, ResourceLocation var2, int var3, long var4) {
         this.hash = var1;
         this.texture = var2;
         this.worn = var3;
         this.lastUse = var4;
      }
   }

   private record OnBody(ResourceLocation base, int worn) {
   }

   private static final class Slots {
      final HeadStore.Slot[] s = new HeadStore.Slot[3];

      boolean empty() {
         return this.s[0] == null && this.s[1] == null && this.s[2] == null;
      }
   }
}
