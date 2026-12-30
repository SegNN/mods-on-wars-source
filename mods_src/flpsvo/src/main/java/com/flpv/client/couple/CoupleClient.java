package com.flpv.client.couple;

import com.flpv.client.kpk.app.StatsApp;
import com.flpv.couple.CoupleText;
import com.flpv.item.FLPVItems;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public final class CoupleClient {
   public static final int HEART = -3647410;
   public static final int RINGS = -2307672;
   private static final ResourceLocation HEART_PICTURE = new ResourceLocation("flpv", "textures/gui/couple/heart.png");
   private static final ResourceLocation RINGS_PICTURE = new ResourceLocation("flpv", "textures/gui/couple/rings.png");
   public static final int MARK_W = 12;
   public static final int MARK_H = 9;
   private static final Map<UUID, CoupleClient.Info> OF = new HashMap<>();
   private static boolean enabled;
   private static boolean overHead;
   private static int price = 5000;
   private static String page = "";
   private static long pageAt;

   private CoupleClient() {
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         OF.clear();

         for (int var2 = var1.readVarInt(); var2 > 0; var2--) {
            read(var1);
         }

         byte var3 = var1.isReadable() ? var1.readByte() : 0;
         enabled = (var3 & 1) != 0;
         overHead = (var3 & 2) != 0;
         if (var1.isReadable()) {
            price = var1.readVarInt();
         }

         StatsApp.family = CoupleClient::page;
      } else if (var0 == 2) {
         read(var1);
      } else {
         CarryClient.receive(var0, var1);
      }
   }

   private static void read(FriendlyByteBuf var0) {
      UUID var1 = var0.readUUID();
      boolean var2 = var0.readBoolean();
      byte var3 = var0.readByte();
      OF.put(
         var1,
         var3 == 0
            ? new CoupleClient.Info(var2, var3, null, "", false, 0L)
            : new CoupleClient.Info(var2, var3, var0.readUUID(), var0.readUtf(64), var0.readBoolean(), var0.readLong())
      );
   }

   static void clear() {
      OF.clear();
      overHead = false;
      enabled = false;
   }

   public static CoupleClient.Info of(UUID var0) {
      return var0 == null ? null : OF.get(var0);
   }

   public static CoupleClient.Info taken(UUID var0) {
      CoupleClient.Info var1 = OF.isEmpty() ? null : of(var0);
      return var1 != null && var1.kind != 0 ? var1 : null;
   }

   public static boolean enabled() {
      return enabled;
   }

   public static String price() {
      return String.format(Locale.ROOT, "%,d", price).replace(',', ' ') + " $";
   }

   public static boolean hasRing() {
      LocalPlayer var0 = Minecraft.getInstance().player;
      return var0 != null && var0.getInventory().contains(new ItemStack((ItemLike)FLPVItems.WEDDING_RING.get()));
   }

   public static int kind(UUID var0) {
      CoupleClient.Info var1 = of(var0);
      return var1 == null ? 0 : var1.kind;
   }

   public static String nick(UUID var0) {
      CoupleClient.Info var1 = of(var0);
      return var1 == null ? "" : var1.nick;
   }

   public static boolean woman(UUID var0) {
      CoupleClient.Info var1 = of(var0);
      return var1 != null && var1.woman;
   }

   public static boolean mine(UUID var0) {
      Minecraft var1 = Minecraft.getInstance();
      CoupleClient.Info var2 = var0 != null && var1.player != null && !OF.isEmpty() ? OF.get(var1.player.getUUID()) : null;
      return var2 != null && var0.equals(var2.partner);
   }

   public static String line(UUID var0) {
      CoupleClient.Info var1 = enabled ? of(var0) : null;
      return var1 == null ? "" : CoupleText.line(var1.kind, var1.woman, var1.partnerWoman, var1.nick);
   }

   public static String caps(UUID var0) {
      String var1 = line(var0);
      int var2 = var1.length() - nick(var0).length();
      return var1.substring(0, var2).toUpperCase(Locale.ROOT) + var1.substring(var2);
   }

   public static String since(UUID var0) {
      CoupleClient.Info var1 = of(var0);
      return var1 == null ? "" : CoupleText.since(var1.kind, var1.began, System.currentTimeMillis());
   }

   private static String page() {
      long var0 = System.currentTimeMillis();
      if (var0 - pageAt < 500L) {
         return page;
      } else {
         pageAt = var0;
         LocalPlayer var2 = Minecraft.getInstance().player;
         String var3 = var2 == null ? "" : line(var2.getUUID());
         String var4 = var2 == null ? "" : since(var2.getUUID());
         return page = var4.isEmpty() ? var3 : var3 + "\n" + var4;
      }
   }

   public static void mark(GuiGraphics var0, int var1, float var2, float var3, float var4, float var5) {
      if (var1 != 0 && !(var5 <= 0.02F)) {
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         var0.setColor(1.0F, 1.0F, 1.0F, var5);
         var0.pose().pushPose();
         var0.pose().translate(var2, var3, 0.0F);
         var0.pose().scale(var4, var4, 1.0F);
         var0.blit(var1 == 2 ? RINGS_PICTURE : HEART_PICTURE, 0, 0, 0.0F, 0.0F, 12, 9, 16, 16);
         var0.pose().popPose();
         var0.setColor(1.0F, 1.0F, 1.0F, 1.0F);
      }
   }

   public static boolean overHead() {
      return overHead;
   }

   public static ResourceLocation picture(int var0) {
      return var0 == 2 ? RINGS_PICTURE : HEART_PICTURE;
   }

   public record Info(boolean woman, int kind, UUID partner, String nick, boolean partnerWoman, long began) {
   }
}
