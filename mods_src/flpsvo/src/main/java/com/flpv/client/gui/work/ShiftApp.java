package com.flpv.client.gui.work;

import com.flpv.client.hangar.VehiclePics;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.kpk.app.ItemIcons;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

public final class ShiftApp extends WorkWindow {
   private final String have;
   private final List<ShiftApp.Row> rows;
   private final List<ShiftApp.Row> cards;
   private final ShiftApp.Words words;
   private final Map<String, String> models;

   public ShiftApp(Runnable var1, String var2, List<ShiftApp.Row> var3, ShiftApp.Words var4, Map<String, String> var5) {
      super(var1);
      this.have = var2;
      this.rows = var3;
      this.words = var4;
      this.models = var5;
      this.cards = var3.stream().filter(var0 -> !"cancel".equals(var0.id())).toList();
   }

   @Override
   protected float wantW() {
      return this.cards.size() <= 2 ? 860.0F : 1130.0F;
   }

   @Override
   protected float wantH() {
      return 610.0F;
   }

   @Override
   protected String title() {
      return calm(this.words.title());
   }

   @Override
   protected String subtitle() {
      return calm(this.words.sub());
   }

   @Override
   protected void headRight(float var1, float var2) {
      for (ShiftApp.Row var4 : this.cards) {
         int var5 = var4.pay().indexOf(", до ");
         if (var5 >= 0) {
            String var6 = var4.pay().substring(var5 + 2);
            this.textMid(var6, var1, var2 + 1.0F, 16.0F, -998837, 2);
            this.textMid("Заработок", var1 - this.tw(var6, 16.0F) - 8.0F, var2 + 1.0F, 14.0F, -8161174, 2);
            return;
         }
      }
   }

   private void choose(String var1) {
      AppsClient.send(this.words.app(), 1, var1x -> var1x.writeUtf(var1, 16));
      this.closeApp();
   }

   @Override
   protected void body(float var1, float var2, float var3, float var4) {
      float var5 = 58.0F;
      float var6 = 16.0F;
      float var7 = var2 + 22.0F;
      float var8 = var4 - var5;
      int var9 = Math.max(1, this.cards.size());
      float var10 = Math.min(400.0F, (var3 - var1 - var6 * (var9 - 1)) / var9);
      float var11 = (var1 + var3 - var10 * var9 - var6 * (var9 - 1)) / 2.0F;

      for (int var12 = 0; var12 < this.cards.size(); var12++) {
         this.shift(this.cards.get(var12), var11 + var12 * (var10 + var6), var7, var11 + var12 * (var10 + var6) + var10, var8);
      }

      ShiftApp.Row var13 = this.rows.stream().filter(var0 -> "cancel".equals(var0.id())).findFirst().orElse(null);
      if (var13 != null) {
         this.btn(calm(var13.title()), var3 - 220.0F, var4 - 48.0F, var3, var4 - 12.0F, 2, 15.0F, "row:cancel", () -> this.choose("cancel"));
         this.textMid(this.fit(calm(var13.pay()) + ". " + var13.hint(), 14.0F, var3 - var1 - 240.0F), var1, var4 - 30.0F, 14.0F, -5003631, 0);
      } else {
         this.textMid(this.fit(this.words.footer(), 14.5F, var3 - var1), (var1 + var3) / 2.0F, var4 - 29.0F, 14.5F, -5003631, 1);
      }
   }

   private void shift(ShiftApp.Row var1, float var2, float var3, float var4, float var5) {
      boolean var6 = var1.id().equals(this.have);
      boolean var7 = this.click(var2, var3, var4, var5, () -> this.choose(var1.id()));
      float var8 = this.ease(var1.id().hashCode(), var7);
      float var9 = 24.0F;
      this.card(var2, var3, var4, var5, var6, var8);
      this.mark("row:" + var1.id(), var2, var3, var4, var5);
      this.textMid(this.fit(calm(var1.title()), 25.0F, var4 - var2 - 2.0F * var9), var2 + var9, var3 + 36.0F, 25.0F, -923173, 0);
      float var10 = var5 - 22.0F;
      float var11 = var10 - 48.0F;
      float var12 = var11 - 44.0F;
      float var13 = var12 - 30.0F;
      float var14 = var13 - 68.0F;
      this.thing(var1, var2 + var9, var3 + 62.0F, var4 - var9, var14 - 10.0F, var8);
      this.words(var1.hint(), var2 + var9, var14, 15.5F, var4 - var2 - 2.0F * var9, 20.0F, 3, -5003631);
      this.rule(var2 + var9, var13, var4 - var9);
      String var15 = var1.pay();
      String var16 = "";
      int var17 = var15.indexOf(", до ");
      if (var17 >= 0) {
         var15 = var15.substring(0, var17);
      }

      int var18 = var15.indexOf(" = ");
      int var19 = var15.indexOf(" / ");
      if (var18 >= 0) {
         var16 = var15.substring(0, var18);
         var15 = var15.substring(var18 + 3);
      } else if (var19 >= 0) {
         var16 = "за " + var15.substring(var19 + 3).toLowerCase(Locale.ROOT);
         var15 = var15.substring(0, var19);
      }

      this.textMid(var16, var2 + var9, var12, 15.5F, -5003631, 0);
      this.textMid(var15, var4 - var9, var12, 30.0F, -998837, 2);
      if (var6) {
         this.fill(var2 + var9, var11, var4 - var9, var10, -11912414);
         this.textMid(calm(this.words.mine()), (var2 + var4) / 2.0F, (var11 + var10) / 2.0F, 17.0F, -998837, 1);
      } else {
         this.btn(calm(this.words.pick()), var2 + var9, var11, var4 - var9, var10, var7 ? 0 : 1, 17.0F, "pick:" + var1.id(), () -> this.choose(var1.id()));
      }
   }

   private void thing(ShiftApp.Row var1, float var2, float var3, float var4, float var5, float var6) {
      String var7 = this.models.getOrDefault(var1.id(), "driver".equals(var1.id()) ? "ural4320:ural4320" : "");
      float var8 = var6 * 4.0F;
      if (!var7.isEmpty()) {
         ResourceLocation var14 = VehiclePics.side(var7);
         if (var14 != null) {
            this.picture(var14, var2 - 8.0F, var3 - var8, var4 + 8.0F, var5 - var8, 2.6666667F, -1);
         } else {
            ResourceLocation var15 = VehiclePics.ivf(var7, "");
            if (var15 != null) {
               this.picture(var15, var2, var3 - var8, var4, var5 - var8, 1.0F, -1);
            }
         }
      } else {
         String var9 = "sawyer".equals(var1.id()) ? "minecraft:spruce_planks" : "minecraft:spruce_log";
         int var10 = ItemIcons.textureLarge(var9, "");
         if (var10 != 0) {
            float var11 = Math.min(150.0F, Math.min(var4 - var2, var5 - var3));
            float var12 = (var2 + var4) / 2.0F;
            float var13 = (var3 + var5) / 2.0F - var8;
            this.texId(var10, var12 - var11 / 2.0F, var13 - var11 / 2.0F, var12 + var11 / 2.0F, var13 + var11 / 2.0F, -1);
         }
      }
   }

   public record Row(String id, String title, String hint, String pay) {
   }

   public record Words(String app, String title, String sub, String pick, String mine, String footer) {
   }
}
