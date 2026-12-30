package com.flpv.client.gui.reforger;

import com.flpv.client.FLPVClientData;
import com.flpv.client.FLPVClientForgeEvents;
import com.flpv.client.org.OrgTags;
import com.flpv.client.ui.StrictText;
import com.flpv.data.FLPVRanks;
import com.flpv.server.FLPVLevels;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.builder.AmmoItemBuilder;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.tacz.guns.util.AttachmentDataUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag.Default;

final class InventoryCards {
   static final int TX = -923173;
   static final int TX2 = -4016479;
   static final int TX3 = -7108486;
   static final int SAND = -2307672;
   static final int GOLD = -998837;
   static final int GOOD = -7552913;
   static final int BAD = -2070182;
   static final int LINE = -12963544;
   static float k = 2.0F;
   private static InventoryCards.Info info;
   private static ItemStack infoOf = ItemStack.EMPTY;
   private static long infoAt;
   static final int ITEM_H = 46;
   static final int HINT_H = 14;

   private InventoryCards() {
   }

   static int fade(int var0, float var1) {
      return Math.round((var0 >>> 24) * Mth.clamp(var1, 0.0F, 1.0F)) << 24 | var0 & 16777215;
   }

   static void text(GuiGraphics var0, String var1, float var2, float var3, float var4, int var5, float var6) {
      StrictText.draw(var0, var1, var2, var3, var4, k, fade(var5, var6), false);
   }

   static void right(GuiGraphics var0, String var1, float var2, float var3, float var4, int var5, float var6) {
      text(var0, var1, var2 - width(var1, var4), var3, var4, var5, var6);
   }

   static float width(String var0, float var1) {
      return StrictText.width(var0, var1, k);
   }

   static String fit(String var0, float var1, float var2) {
      return StrictText.fit(var0, var1, k, var2);
   }

   static String plain(Component var0) {
      String var1 = ChatFormatting.stripFormatting(var0.getString());
      return var1 == null ? "" : var1.trim();
   }

   private static int health(float var0) {
      return var0 >= 0.6F ? -7552913 : (var0 >= 0.3F ? -998837 : -2070182);
   }

   static void worn(GuiGraphics var0, ItemStack var1, String var2, String var3, int var4, int var5, int var6, int var7, float var8) {
      text(var0, var2, var4, var5 - 9, 7.5F, var1.isEmpty() ? -7108486 : -4016479, var8);
      float var9 = var6 - 12;
      float var10 = var4 + 6;
      if (var1.isEmpty()) {
         text(var0, "нет", var4 + 26, var5 + var7 / 2.0F - 2.6F, 7.5F, -7108486, var8);
      } else {
         String var11 = plain(var1.getHoverName());
         String var12 = "";
         if (width(var11, 8.0F) > var9) {
            int var13 = var11.length();

            while (var13 > 0 && width(var11.substring(0, var13), 8.0F) > var9) {
               var13 = var11.lastIndexOf(32, var13 - 1);
            }

            if (var13 > 0) {
               var12 = var11.substring(var13).trim();
               var11 = var11.substring(0, var13);
            }
         }

         boolean var18 = !var12.isEmpty();
         float var14 = var5 + var7 / 2.0F - (var18 ? 13.5F : 8.5F);
         text(var0, fit(var11, 8.0F, var9), var10, var14, 8.0F, -923173, var8);
         if (var18) {
            text(var0, fit(var12, 8.0F, var9), var10, var14 + 9.0F, 8.0F, -923173, var8);
         }

         float var15 = var1.isDamageableItem() ? 1.0F - (float)var1.getDamageValue() / var1.getMaxDamage() : 1.0F;
         String var16 = Math.max(var15 > 0.0F ? 1 : 0, Math.round(var15 * 100.0F)) + " %";
         String var17 = var3 != null ? var3 : "прочность " + var16;
         if (var3 == null && width(var17, 7.0F) > var9) {
            var17 = var16;
         }

         text(var0, fit(var17, 7.0F, var9), var10, var14 + (var18 ? 20.0F : 11.5F), 7.0F, var3 != null ? -4016479 : health(var15), var8);
      }
   }

   static void count(GuiGraphics var0, ItemStack var1, float var2, float var3, float var4) {
      if (var1.getCount() >= 2) {
         String var5 = String.valueOf(var1.getCount());
         var0.pose().pushPose();
         var0.pose().translate(0.0F, 0.0F, 300.0F);
         StrictText.draw(var0, var5, var2 - width(var5, 8.0F), var3 - 5.6F, 8.0F, k, fade(-923173, var4), true);
         var0.pose().popPose();
      }
   }

   static void tie(GuiGraphics var0, float var1, float var2, float var3, float var4, float var5) {
      PoseStack var6 = var0.pose();
      float var7 = Mth.sqrt((var3 - var1) * (var3 - var1) + (var4 - var2) * (var4 - var2));
      var6.pushPose();
      var6.translate(var1, var2, 0.0F);
      var6.mulPose(Axis.ZP.rotation((float)Math.atan2(var4 - var2, var3 - var1)));
      var6.scale(var7, 0.6F, 1.0F);
      var0.fill(0, 0, 1, 1, fade(-1713583704, var5));
      var6.popPose();
      var6.pushPose();
      var6.translate(var3 - 1.5F, var4 - 1.5F, 0.0F);
      var0.fill(0, 0, 3, 3, fade(-2307672, var5));
      var6.popPose();
   }

   static void fighter(GuiGraphics var0, Player var1, int var2, int var3, int var4, float var5) {
      var0.fill(var2, var3, var2 + var4, var3 + 1, fade(-12963544, var5));
      OrgTags.Tag var6 = OrgTags.ownPmc();
      String var7 = var6 != null
         ? "ЧВК"
         : FLPVRanks.Rank.byLevel(FLPVLevels.getRankIndex(FLPVClientData.clientRankXp)).getDisplayName().toLowerCase(Locale.ROOT);
      FLPVRanks.Subdivision var8 = FLPVClientData.getPlayerUnit(var1.getUUID());
      String var9 = var6 != null
         ? var6.name()
         : (var8 != null && var8 != FLPVRanks.Subdivision.NONE ? UnitBonusPanel.cap(var8.getFullName()) : "без подразделения");
      String var10 = fit(var1.getGameProfile().getName() + ", " + var7, 8.0F, var4 * 0.62F);
      text(var0, var10, var2, var3 + 7, 8.0F, -2307672, var5);
      right(var0, fit(var9, 7.0F, var4 - width(var10, 8.0F) - 8.0F), var2 + var4, var3 + 7.5F, 7.0F, -4016479, var5);
      int var11 = (var4 - 12) / 2;
      float var12 = Math.max(1.0F, var1.getMaxHealth());
      float var13 = Mth.clamp(var1.getHealth(), 0.0F, var12);
      float var14 = FLPVClientForgeEvents.staminaShare();
      bar(var0, "Здоровье", Mth.ceil(var13) + " из " + Mth.ceil(var12), var13 / var12, -3584187, var2, var3 + 21, var11, var5);
      bar(var0, "Силы", Math.round(var14 * 100.0F) + " %", var14, -2307672, var2 + var4 - var11, var3 + 21, var11, var5);
   }

   private static void bar(GuiGraphics var0, String var1, String var2, float var3, int var4, int var5, int var6, int var7, float var8) {
      text(var0, var1, var5, var6, 7.0F, -4016479, var8);
      right(var0, var2, var5 + var7, var6, 7.0F, -923173, var8);
      var0.fill(var5, var6 + 9, var5 + var7, var6 + 12, fade(-871757560, var8));
      var0.fill(var5, var6 + 9, var5 + Math.round(var7 * Mth.clamp(var3, 0.0F, 1.0F)), var6 + 12, fade(var4, var8));
   }

   static void item(GuiGraphics var0, Player var1, ItemStack var2, boolean var3, int var4, int var5, int var6, float var7) {
      long var8 = System.currentTimeMillis();
      if (info == null || infoOf != var2 || var8 - infoAt > 400L) {
         info = read(var1, var2);
         infoOf = var2;
         infoAt = var8;
      }

      var0.fill(var4, var5, var4 + var6, var5 + 1, fade(-12963544, var7));
      float var10 = width(info.side, 7.0F);
      text(var0, fit(info.name, 9.0F, var6 - var10 - 8.0F), var4, var5 + 7, 9.0F, -923173, var7);
      right(var0, info.side, var4 + var6, var5 + 8, 7.0F, -4016479, var7);
      float var11 = var5 + 20;

      for (String var13 : info.lines) {
         text(var0, fit(var13, 7.0F, var6), var4, var11, 7.0F, -4016479, var7);
         var11 += 10.0F;
      }

      if (var3) {
         float var14 = key(var0, "ПКМ", "действия", var4, var5 + 46 - 4, var7);
         var14 = key(var0, "Q", "выбросить", var14 + 10.0F, var5 + 46 - 4, var7);
         key(var0, "Shift", "подробно", var14 + 10.0F, var5 + 46 - 4, var7);
      }
   }

   private static float key(GuiGraphics var0, String var1, String var2, float var3, float var4, float var5) {
      int var6 = Math.round(width(var1, 6.0F)) + 6;
      int var7 = Math.round(var3);
      int var8 = Math.round(var4);
      var0.fill(var7, var8, var7 + var6, var8 + 10, fade(-11187653, var5));
      var0.fill(var7 + 1, var8 + 1, var7 + var6 - 1, var8 + 9, fade(-15462130, var5));
      text(var0, var1, var7 + 3, var8 + 3, 6.0F, -923173, var5);
      text(var0, var2, var7 + var6 + 4, var8 + 2.7F, 7.0F, -4016479, var5);
      return var7 + var6 + 4 + width(var2, 7.0F);
   }

   private static InventoryCards.Info read(Player var0, ItemStack var1) {
      String var2 = plain(var1.getHoverName());
      String var3 = var1.getCount() > 1 ? var1.getCount() + " шт" : "";
      ArrayList var4 = new ArrayList(2);

      try {
         if (var1.getItem() instanceof IGun var14) {
            GunData var16 = TimelessAPI.getCommonGunIndex(var14.getGunId(var1)).map(var0x -> var0x.getGunData()).orElse(null);
            if (var16 != null) {
               String var18 = plain(AmmoItemBuilder.create().setId(var16.getAmmoId()).setCount(1).build().getHoverName());
               var3 = var18 + ", магазин " + AttachmentDataUtils.getAmmoCountWithAttachment(var1, var16);
            }

            StringBuilder var19 = new StringBuilder();

            for (AttachmentType var11 : AttachmentType.values()) {
               if (var11 != AttachmentType.NONE) {
                  ItemStack var12 = var14.getAttachment(var1, var11);
                  if (!var12.isEmpty()) {
                     var19.append(var19.isEmpty() ? "" : ", ").append(plain(var12.getHoverName()));
                  }
               }
            }

            int var21 = 0;

            for (ItemStack var23 : var0.getInventory().items) {
               if (var23.getItem() instanceof IAmmo var24 && var24.isAmmoOfGun(var1, var23)) {
                  var21 += var23.getCount();
               }
            }

            var4.add(var19.isEmpty() ? "Обвесов нет" : "Обвесы: " + var19);
            var4.add("В магазине " + (var14.getCurrentAmmoCount(var1) + (var14.hasBulletInBarrel(var1) ? 1 : 0)) + ", с собой " + var21);
            return new InventoryCards.Info(var2, var3, var4);
         }
      } catch (Throwable var13) {
      }

      if (var3.isEmpty() && var1.isDamageableItem()) {
         var3 = "прочность " + Math.round(100.0F * (var1.getMaxDamage() - var1.getDamageValue()) / var1.getMaxDamage()) + " %";
      }

      List var5 = var1.getTooltipLines(var0, Default.NORMAL);

      for (int var15 = 1; var15 < var5.size() && var4.size() < 2; var15++) {
         if (((Component)var5.get(var15)).getContents() instanceof TranslatableContents var7 && var7.getKey().startsWith("item.modifiers.")) {
            break;
         }

         String var17 = plain((Component)var5.get(var15));
         if (!var17.isEmpty()) {
            var4.add(var17);
         }
      }

      return new InventoryCards.Info(var2, var3, var4);
   }

   private record Info(String name, String side, List<String> lines) {
   }
}
