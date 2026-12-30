package com.flpv.client.gunskin;

import com.flpv.FLPV;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.gunskin.CaseSkins;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class GunSkinClient {
   public static final String EDIT_ID = "gs__edit";
   private static final int MAX_TEXTURES = 80;
   private static final long MAX_PIXELS = 8000000L;
   private static final long RETRY_MS = 25000L;
   public static volatile List<String> coupons = List.of();
   public static volatile List<GunSkinClient.Skin> skins = List.of();
   public static volatile List<GunSkinClient.Weapon> weapons = List.of();
   public static volatile boolean known;
   public static volatile boolean weaponsKnown;
   public static volatile int maxPng = 200000;
   public static volatile int maxSide = 1024;
   public static volatile boolean lastOk;
   public static volatile String lastText = "";
   public static volatile long lastAt;
   public static volatile int ackNext = -1;
   private static final Map<String, GunSkinClient.Entry> TEXTURES = new LinkedHashMap<>(32, 0.75F, true);
   private static long totalPixels;
   private static final Map<String, Long> ASKED = new ConcurrentHashMap<>();
   private static final Map<String, String> CASE_KEYS = new ConcurrentHashMap<>();
   private static final Map<String, ResourceLocation> CASE_TEXTURES = new ConcurrentHashMap<>();
   private static volatile ResourceLocation editTexture;

   private GunSkinClient() {
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      switch (var0) {
         case 1:
            int var9 = Math.min(var1.readVarInt(), 60);
            ArrayList var10 = new ArrayList();

            for (int var11 = 0; var11 < var9; var11++) {
               var10.add(var1.readUtf(24));
            }

            int var12 = Math.min(var1.readVarInt(), 120);
            ArrayList var5 = new ArrayList();

            for (int var6 = 0; var6 < var12; var6++) {
               var5.add(new GunSkinClient.Skin(var1.readUtf(16), var1.readUtf(80), var1.readUtf(60), var1.readUtf(40), var1.readBoolean()));
            }

            maxPng = var1.readInt();
            maxSide = var1.readVarInt();
            HashMap var13 = new HashMap();
            if (var1.isReadable()) {
               int var7 = Math.min(var1.readVarInt(), 120);

               for (int var8 = 0; var8 < var7; var8++) {
                  var13.put(var1.readUtf(16), var1.readUtf(48));
               }
            }

            CASE_KEYS.clear();
            CASE_KEYS.putAll(var13);
            coupons = var10;
            skins = var5;
            known = true;
            break;
         case 2:
            lastOk = var1.readBoolean();
            lastText = var1.readUtf(120);
            lastAt = System.currentTimeMillis();
            ackNext = -1;
            break;
         case 3:
            int var2 = Math.min(var1.readVarInt(), 200);
            ArrayList var3 = new ArrayList();

            for (int var4 = 0; var4 < var2; var4++) {
               var3.add(new GunSkinClient.Weapon(var1.readUtf(80), var1.readUtf(60), var1.readVarInt(), var1.readUtf(24)));
            }

            weapons = var3;
            weaponsKnown = true;
            break;
         case 4:
            ackNext = var1.readVarInt();
      }
   }

   public static void askState() {
      AppsClient.send("gskin", 1);
   }

   public static void askWeapons() {
      AppsClient.send("gskin", 2);
   }

   public static void equip(String var0, String var1) {
      AppsClient.send("gskin", 6, var2 -> {
         var2.writeUtf(var0, 16);
         var2.writeUtf(var1, 80);
      });
   }

   public static int couponCount() {
      return coupons.size();
   }

   public static ResourceLocation textureOf(String var0) {
      if ("gs__edit".equals(var0)) {
         return editTexture;
      } else {
         CaseSkins.Entry var1 = CaseSkins.byTag(var0);
         if (var1 == null && var0 != null && var0.startsWith("gk")) {
            var1 = CaseSkins.byKey(CASE_KEYS.get(var0));
         }

         if (var1 != null) {
            return caseTexture(var1);
         } else if (var0 != null && var0.startsWith("gk")) {
            return null;
         } else {
            synchronized (TEXTURES) {
               GunSkinClient.Entry var3 = TEXTURES.get(var0);
               if (var3 != null) {
                  return var3.id;
               }
            }

            long var6 = System.currentTimeMillis();
            Long var4 = ASKED.get(var0);
            if (var4 == null || var6 - var4 > 25000L) {
               if (ASKED.size() > 400) {
                  ASKED.clear();
               }

               ASKED.put(var0, var6);
               AppsClient.send("gskinf", 1, var1x -> var1x.writeUtf(var0, 16));
            }

            return null;
         }
      }
   }

   public static ResourceLocation caseTexture(CaseSkins.Entry var0) {
      return CASE_TEXTURES.computeIfAbsent(var0.key(), var1 -> new ResourceLocation(var0.texture()));
   }

   public static String caseKey(String var0) {
      return var0 == null ? null : CASE_KEYS.get(var0);
   }

   public static void setEditTexture(ResourceLocation var0) {
      editTexture = var0;
   }

   public static void receiveFetch(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         String var2 = var1.readUtf(16);
         byte[] var3 = var1.readByteArray(480000);
         Thread var4 = new Thread(() -> {
            try (ByteArrayInputStream var2x = new ByteArrayInputStream(var3)) {
               NativeImage var3x = NativeImage.read(var2x);
               Minecraft.getInstance().execute(() -> register(var2, var3x));
            } catch (Throwable var7) {
               FLPV.LOGGER.warn("Gun skin {}: cannot decode the picture: {}", var2, var7.toString());
            }
         }, "flpv-gunskin-decode");
         var4.setDaemon(true);
         var4.start();
      }
   }

   private static void register(String var0, NativeImage var1) {
      Minecraft var2 = Minecraft.getInstance();
      synchronized (TEXTURES) {
         if (TEXTURES.containsKey(var0)) {
            var1.close();
         } else {
            long var4 = (long)var1.getWidth() * var1.getHeight();
            DynamicTexture var6 = new DynamicTexture(var1);
            var6.setFilter(false, false);
            ResourceLocation var7 = new ResourceLocation("flpv", "gunskin/" + var0);
            var2.getTextureManager().register(var7, var6);
            var6.setPixels(null);
            TEXTURES.put(var0, new GunSkinClient.Entry(var7, var6, var4));
            totalPixels += var4;

            while (TEXTURES.size() > 1 && (TEXTURES.size() > 80 || totalPixels > 8000000L)) {
               Map.Entry var8 = TEXTURES.entrySet().iterator().next();
               var2.getTextureManager().release(((GunSkinClient.Entry)var8.getValue()).id);
               totalPixels = totalPixels - ((GunSkinClient.Entry)var8.getValue()).pixels;
               TEXTURES.remove(var8.getKey());
            }
         }
      }
   }

   public static void registerForTests(String var0, NativeImage var1) {
      register(var0, var1);
   }

   public static void clear() {
      Minecraft var0 = Minecraft.getInstance();
      synchronized (TEXTURES) {
         for (GunSkinClient.Entry var3 : TEXTURES.values()) {
            var0.getTextureManager().release(var3.id);
         }

         TEXTURES.clear();
         totalPixels = 0L;
      }

      ASKED.clear();
      CASE_KEYS.clear();
      coupons = List.of();
      skins = List.of();
      weapons = List.of();
      known = false;
      weaponsKnown = false;
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut var0) {
      Minecraft.getInstance().execute(GunSkinClient::clear);
   }

   @SubscribeEvent
   public static void onTooltip(ItemTooltipEvent var0) {
      CompoundTag var1 = var0.getItemStack().getTag();
      if (var1 != null && var1.contains("FlpvSkin")) {
         String var2 = var1.getString("FlpvSkin");
         CaseSkins.Entry var3 = CaseSkins.byTag(var2);
         if (var3 != null) {
            var0.getToolTip().add(Component.translatable("tooltip.flpv.gunskin_named", new Object[]{var3.name()}).withStyle(ChatFormatting.GOLD));
         } else {
            for (GunSkinClient.Skin var5 : skins) {
               if (var5.id().equals(var2)) {
                  var0.getToolTip().add(Component.translatable("tooltip.flpv.gunskin_named", new Object[]{var5.name()}).withStyle(ChatFormatting.GOLD));
                  return;
               }
            }

            var0.getToolTip().add(Component.translatable("tooltip.flpv.gunskin").withStyle(ChatFormatting.GOLD));
         }
      }
   }

   public static Map<String, List<GunSkinClient.Skin>> byGun() {
      HashMap<String, List<GunSkinClient.Skin>> var0 = new HashMap<>();

      for (GunSkinClient.Skin var2 : skins) {
         var0.computeIfAbsent(var2.gunId(), var0x -> new ArrayList<>()).add(var2);
      }

      return var0;
   }

   private static final class Entry {
      final ResourceLocation id;
      final DynamicTexture texture;
      final long pixels;

      Entry(ResourceLocation var1, DynamicTexture var2, long var3) {
         this.id = var1;
         this.texture = var2;
         this.pixels = var3;
      }
   }

   public record Skin(String id, String gunId, String gunName, String name, boolean equipped) {
   }

   public record Weapon(String gunId, String name, int tier, String label) {
   }
}
