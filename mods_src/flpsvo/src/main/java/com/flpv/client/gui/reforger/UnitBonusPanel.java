package com.flpv.client.gui.reforger;

import com.flpv.client.FLPVClientData;
import com.flpv.data.FLPVRanks;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

final class UnitBonusPanel {
   private static final int TEXT = -4016479;

   private UnitBonusPanel() {
   }

   static List<String> bonuses(FLPVRanks.Subdivision var0) {
      return switch (var0) {
         case SB -> List.of(
            "Трофеи за бой ×1.3 себе (в фонд как у всех)", "+20 $ в выплату за взятый квадрат (60 с на точках)", "В заводе нет снайперских винтовок"
         );
         case RB -> List.of(
            "Дроны: завод, командир в поставщике",
            "Снайперки, глушители и лучшие прицелы в поставщике",
            "+25 $ за попадание по вражескому промзданию",
            "Взлом ящиков вдвое проще, карта планшета ×1.3"
         );
         case LB -> List.of("Норма на станках и руда в шахте ×1.3", "Ремонт промзданий в 1.3 раза быстрее и дешевле", "Склад фракции открыт любому бойцу ЛБ");
         case VS -> List.of(
            "Авиация только для ВС",
            "+50 $ сразу за игрока, убитого с самолёта",
            "+100 $ сразу за вражескую технику, уничтоженную с самолёта",
            "Дроны: завод, командир в поставщике"
         );
         case TB -> List.of(
            "Тяжёлая техника (танки) только для ТБ", "35 $ / 60 $ в выплату экипажу за вражескую технику", "+25 $ за попадание по вражескому промзданию"
         );
         case VP -> List.of(
            "Штрафы, КПЗ и лицензии выдаёт только ВП",
            "Доля штрафа в выплату: 20 % рядовой, 30 % офицер, 40 % командир",
            "Сбитые дроны: FPV 20 $, Шахед 40 $, Flamingo 60 $"
         );
         default -> List.of("Бонусов нет: вступите в подразделение (планшет, «Фракция»)");
      };
   }

   static void draw(GuiGraphics var0, UUID var1, int var2, int var3, int var4, int var5, float var6, int var7, int var8, float var9) {
      if (var5 >= 14 && var4 >= 60) {
         FLPVRanks.Subdivision var10 = FLPVClientData.getPlayerUnit(var1);
         if (var10 == null) {
            var10 = FLPVRanks.Subdivision.NONE;
         }

         try {
            for (float var14 : new float[]{9.0F, 8.0F, 7.0F}) {
               List var15 = layout(var14, var10, var4);
               float var16 = var14 * 1.3F + 1.0F;
               boolean var17 = var15.size() * var16 + 5.0F <= var5;
               if (var17 || var14 == 7.0F) {
                  render(var0, var14, var15, var16, var2, var3, var4, var5, var6);
                  if (!var17 && var7 >= var2 && var7 < var2 + var4 && var8 >= var3 && var8 < var3 + var5) {
                     ReforgerInventoryScreen.tip(var0, var9, var7, var8, (var2x, var3x) -> tooltip(var0, var1, var2x, var3x));
                  }

                  return;
               }
            }
         } catch (Throwable var18) {
         }
      }
   }

   private static void tooltip(GuiGraphics var0, UUID var1, int var2, int var3) {
      FLPVRanks.Subdivision var4 = FLPVClientData.getPlayerUnit(var1);
      if (var4 == null) {
         var4 = FLPVRanks.Subdivision.NONE;
      }

      Font var5 = Minecraft.getInstance().font;
      ArrayList var6 = new ArrayList();
      var6.addAll(var5.split(Component.literal("§6" + head(var4)), 240));

      for (String var8 : bonuses(var4)) {
         var6.addAll(var5.split(Component.literal(var4 == FLPVRanks.Subdivision.NONE ? var8 : "• " + var8), 240));
      }

      var0.renderTooltip(var5, var6, var2, var3);
   }

   private static String head(FLPVRanks.Subdivision var0) {
      return var0 == FLPVRanks.Subdivision.NONE ? "Без подразделения" : cap(var0.getFullName()) + ", что даёт";
   }

   private static List<UnitBonusPanel.Line> layout(float var0, FLPVRanks.Subdivision var1, int var2) {
      ArrayList var3 = new ArrayList();
      var3.add(new UnitBonusPanel.Line(head(var1), -2307672));

      for (String var5 : bonuses(var1)) {
         wrap(var0, (var1 == FLPVRanks.Subdivision.NONE ? "" : "• ") + var5, var2, var3);
      }

      return var3;
   }

   static String cap(String var0) {
      if (var0 != null && !var0.isEmpty()) {
         String var1 = var0.toLowerCase(Locale.ROOT);
         return Character.toUpperCase(var1.charAt(0)) + var1.substring(1);
      } else {
         return "";
      }
   }

   private static void wrap(float var0, String var1, int var2, List<UnitBonusPanel.Line> var3) {
      String var4 = var1;

      for (boolean var5 = true; !var4.isEmpty(); var5 = false) {
         String var6 = var5 ? "" : "  ";
         int var7 = var4.length();

         while (var7 > 1 && InventoryCards.width(var6 + var4.substring(0, var7), var0) > var2) {
            int var8 = var4.lastIndexOf(32, var7 - 1);
            var7 = var8 > 0 ? var8 : var7 - 1;
         }

         var3.add(new UnitBonusPanel.Line(var6 + var4.substring(0, var7).trim(), -4016479));
         var4 = var4.substring(var7).trim();
      }
   }

   private static void render(GuiGraphics var0, float var1, List<UnitBonusPanel.Line> var2, float var3, int var4, int var5, int var6, int var7, float var8) {
      var0.fill(var4, var5, var4 + var6, var5 + 1, applyAlpha(-12963544, var8));
      int var9 = Math.max(1, (int)((var7 - 5) / var3));
      float var10 = var5 + 7;

      for (int var11 = 0; var11 < var2.size() && var11 < var9; var11++) {
         UnitBonusPanel.Line var12 = (UnitBonusPanel.Line)var2.get(var11);
         String var13 = var12.text();
         if (var11 == var9 - 1 && var11 < var2.size() - 1) {
            var13 = var13.length() > 3 ? var13.substring(0, var13.length() - 3) + "..." : "...";
         }

         InventoryCards.text(var0, var13, var4, var10, var1, var12.color(), var8);
         var10 += var3;
      }
   }

   private static int applyAlpha(int var0, float var1) {
      int var2 = (int)((var0 >>> 24 & 0xFF) * Math.max(0.0F, Math.min(1.0F, var1)));
      return var2 << 24 | var0 & 16777215;
   }

   private record Line(String text, int color) {
   }
}
