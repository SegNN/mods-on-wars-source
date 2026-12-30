package com.flpv.client.look;

import com.flpv.FLPV;
import com.flpv.client.patch.DrawnPatchClient;
import com.flpv.look.LookData;
import com.flpv.look.LookScale;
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
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderGuiEvent.Pre;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class ClientLook {
   static final int MAX_TEXTURES = 128;
   private static final long RELEASE_DELAY_MS = 1000L;
   private static final String PREFIX = "look/";
   private static final Map<UUID, LookData> LOOKS = new HashMap<>();
   private static LookData preview;
   private static final Map<ResourceLocation, Map<Long, ClientLook.Built>> BUILT = new HashMap<>();
   private static final Map<ResourceLocation, ResourceLocation> BASE_OF = new HashMap<>();
   private static final List<Object[]> GRAVE = new ArrayList<>();
   private static int builtCount;
   private static int sequence;
   private static boolean warned;
   private static long lastMade;

   private ClientLook() {
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      switch (var0) {
         case 1:
            BlockPos var11 = BlockPos.of(var1.readLong());
            boolean var14 = var1.readBoolean();
            LookData var15 = LookData.read(var1);
            boolean var16 = var1.readableBytes() >= 6;
            boolean var6 = var16 && var1.readBoolean();
            int var7 = var16 ? var1.readInt() : 0;
            byte var8 = var16 ? var1.readByte() : 0;
            LookEditorScreen var9 = new LookEditorScreen(var11, var14, var15.readHair(var1).forSex(var14));
            if (var16) {
               var9.patchInfo(var6, var7, var8);
            }

            Minecraft.getInstance().setScreen(var9);
            break;
         case 2:
            set(var1.readUUID(), LookData.read(var1).readHair(var1).sanitized(true));
            break;
         case 3:
            boolean var10 = var1.readBoolean();
            String var13 = var1.readUtf(128);
            if (Minecraft.getInstance().screen instanceof LookEditorScreen var4) {
               var4.onResult(var10, var13);
            }
            break;
         case 4:
            DrawnPatchClient.receiveState(var1);
            break;
         case 5:
            DrawnPatchClient.receiveResult(var1);
            if (Minecraft.getInstance().screen instanceof LookEditorScreen var2) {
               String var12 = DrawnPatchClient.takeResult();
               if (var12 != null) {
                  var2.patchMessage(var12, DrawnPatchClient.lastResultOk());
               }
            }
      }
   }

   public static void set(UUID var0, LookData var1) {
      if (var0 != null) {
         if (var1 != null && !var1.isDefault()) {
            LOOKS.put(var0, var1);
         } else {
            LOOKS.remove(var0);
         }

         LookScale.set(true, var0, var1 == null ? 1.0F : var1.scale());
         LookPhysics.forget(var0);
         HairCover.forget(var0);
         Minecraft var2 = Minecraft.getInstance();
         if (var2.level != null) {
            Player var3 = var2.level.getPlayerByUUID(var0);
            if (var3 != null) {
               var3.refreshDimensions();
            }
         }
      }
   }

   public static LookData get(UUID var0) {
      return LOOKS.get(var0);
   }

   public static LookData lookFor(UUID var0) {
      if (var0 == null) {
         return null;
      } else {
         LookData var1 = preview;
         if (var1 != null) {
            Minecraft var2 = Minecraft.getInstance();
            if (var2.player != null && var0.equals(var2.player.getUUID())) {
               return var1;
            }
         }

         return LOOKS.isEmpty() ? null : LOOKS.get(var0);
      }
   }

   static void setPreview(LookData var0) {
      preview = var0;
   }

   public static float renderScale(AbstractClientPlayer var0) {
      if (var0.getVehicle() != null) {
         return 1.0F;
      } else {
         LookData var1 = lookFor(var0.getUUID());
         return var1 == null ? 1.0F : var1.scale();
      }
   }

   public static boolean isOurs(ResourceLocation var0) {
      return var0 != null && "flpv".equals(var0.getNamespace()) && var0.getPath().startsWith("look/");
   }

   public static ResourceLocation baseOf(ResourceLocation var0) {
      ResourceLocation var1 = var0 == null ? null : BASE_OF.get(var0);
      return var1 != null ? var1 : var0;
   }

   public static ResourceLocation overlay(UUID var0, ResourceLocation var1) {
      if (var0 != null && var1 != null && !isOurs(var1) && RenderSystem.isOnRenderThread()) {
         int var2 = HairCover.of(var0);
         if (var2 == 0 && LOOKS.isEmpty() && preview == null) {
            return var1;
         } else {
            try {
               LookData var3 = lookFor(var0);
               if (var2 != 0 || var3 != null && var3.recolours()) {
                  LookMasks.Mask var4 = LookMasks.forSkin(var1);
                  if (var4 == null) {
                     return var1;
                  } else {
                     if (var3 == null) {
                        var3 = HairStore.NOTHING;
                     }

                     var2 &= HairStore.matters(var4, var3);
                     if (var2 == 0 && !var3.recolours()) {
                        return var1;
                     } else {
                        ResourceLocation var5 = made(var1, var4, var3, var2, false);
                        return var5 == null ? var1 : var5;
                     }
                  }
               } else {
                  return var1;
               }
            } catch (Throwable var6) {
               if (!warned) {
                  warned = true;
                  FLPV.LOGGER.warn("[Look] a skin could not be recoloured, the uniform stays as it is: {}", var6.toString());
               }

               return var1;
            }
         }
      } else {
         return var1;
      }
   }

   private static ResourceLocation made(ResourceLocation var0, LookMasks.Mask var1, LookData var2, int var3, boolean var4) {
      long var5 = var2.colourKey() * 521L + var3;
      long var7 = System.currentTimeMillis();
      Map var9 = BUILT.computeIfAbsent(var0, var0x -> new HashMap<>());
      ClientLook.Built var10 = (ClientLook.Built)var9.get(var5);
      if (var10 == null) {
         if (var4 && var7 - lastMade < 15L) {
            return null;
         }

         lastMade = var7;
         ResourceLocation var11 = build(var0, var1, var2, var3);
         if (var11 == null) {
            return null;
         }

         var10 = new ClientLook.Built(var11, var7);
         var9.put(var5, var10);
         builtCount++;
         evict(var7);
      }

      var10.lastUse = var7;
      return var10.texture;
   }

   static ResourceLocation portrait(ResourceLocation var0, LookData var1) {
      LookMasks.Mask var2 = var1.recolours() ? LookMasks.forSkin(var0) : null;
      return var2 == null ? var0 : made(var0, var2, var1, 0, true);
   }

   public static boolean ownFace(UUID var0, ResourceLocation var1) {
      if (!isOurs(var1)) {
         return false;
      } else {
         LookData var2 = lookFor(var0);
         if (var2 != null && (var2.face != 0 || var2.styled())) {
            LookMasks.Mask var3 = LookMasks.forSkin(baseOf(var1));
            return var3 != null && HairStore.girl(var3, var2);
         } else {
            return false;
         }
      }
   }

   private static ResourceLocation build(ResourceLocation var0, LookMasks.Mask var1, LookData var2, int var3) {
      int[] var4 = HairStore.dress(var1, var2, var3);
      if (var4 == null) {
         return null;
      } else {
         int var5 = var1.size();
         NativeImage var6 = new NativeImage(Format.RGBA, var5, var5, false);

         for (int var7 = 0; var7 < var5; var7++) {
            for (int var8 = 0; var8 < var5; var8++) {
               var6.setPixelRGBA(var8, var7, var4[var7 * var5 + var8]);
            }
         }

         DynamicTexture var9 = new DynamicTexture(var6);
         var9.setFilter(false, false);
         ResourceLocation var10 = new ResourceLocation("flpv", "look/" + Long.toHexString(var2.colourKey() & 281474976710655L) + "_" + ++sequence);
         Minecraft.getInstance().getTextureManager().register(var10, var9);
         BASE_OF.put(var10, var0);
         return var10;
      }
   }

   private static void evict(long var0) {
      while (builtCount > 128) {
         ResourceLocation var2 = null;
         Long var3 = null;
         long var4 = Long.MAX_VALUE;

         for (Entry var7 : BUILT.entrySet()) {
            for (Entry<Long, ClientLook.Built> var9 : ((Map<Long, ClientLook.Built>)var7.getValue()).entrySet()) {
               if (((ClientLook.Built)var9.getValue()).lastUse < var4) {
                  var4 = ((ClientLook.Built)var9.getValue()).lastUse;
                  var2 = (ResourceLocation)var7.getKey();
                  var3 = (Long)var9.getKey();
               }
            }
         }

         if (var2 == null) {
            return;
         }

         Map var10 = BUILT.get(var2);
         GRAVE.add(new Object[]{((ClientLook.Built)var10.remove(var3)).texture, var0 + 1000L});
         builtCount--;
         if (var10.isEmpty()) {
            BUILT.remove(var2);
         }
      }
   }

   static void dropTextures() {
      long var0 = System.currentTimeMillis();

      for (Map<Long, ClientLook.Built> var3 : BUILT.values()) {
         for (ClientLook.Built var5 : var3.values()) {
            GRAVE.add(new Object[]{var5.texture, var0 + 1000L});
         }
      }

      BUILT.clear();
      builtCount = 0;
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
               } catch (Throwable var6) {
               }

               BASE_OF.remove((ResourceLocation)var4[0]);
               var3.remove();
            }
         }
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         if (!GRAVE.isEmpty()) {
            flushGrave(System.currentTimeMillis());
         }

         LookPhysics.tick();
         HairCover.tick();
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onHud(Pre var0) {
      if (Minecraft.getInstance().screen instanceof LookEditorScreen) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onHand(RenderHandEvent var0) {
      if (Minecraft.getInstance().screen instanceof LookEditorScreen) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onJoin(EntityJoinLevelEvent var0) {
      if (var0.getLevel().isClientSide() && var0.getEntity() instanceof Player var1 && LOOKS.containsKey(var1.getUUID())) {
         var1.refreshDimensions();
      }
   }

   @SubscribeEvent
   public static void onLoggingOut(LoggingOut var0) {
      try {
         LOOKS.clear();
         preview = null;
         LookScale.clear(true);
         LookPhysics.clear();
         HairCover.clear();
         dropTextures();
         flushGrave(Long.MAX_VALUE);
      } catch (Throwable var2) {
      }
   }

   private static final class Built {
      final ResourceLocation texture;
      long lastUse;

      Built(ResourceLocation var1, long var2) {
         this.texture = var1;
         this.lastUse = var2;
      }
   }
}
