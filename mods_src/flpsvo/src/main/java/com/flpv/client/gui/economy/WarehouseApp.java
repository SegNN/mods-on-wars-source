package com.flpv.client.gui.economy;

import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.kpk.app.ItemIcons;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

public final class WarehouseApp extends AppWindow {
   private static final int BG = -15001837;
   private static final int PANEL = -14343910;
   private static final int CARD = -13620959;
   private static final int FIELD = -14804459;
   private static final int EDGE = -12437202;
   private static final int TEXT = -1;
   private static final int GRAY = -6385282;
   private static final int DIM = -10858689;
   private static final int GOLD = -998837;
   private static final int GREEN = -11744401;
   private static final int RED = -38050;
   private static final int WHITE = -1;
   private static final int BLACK = -16777216;
   private static final int BLUE = -2307672;
   private WarehouseApp.State state;
   private final AppWindow.Field search = new AppWindow.Field("Поиск на складе…", 24);
   private final Map<String, AppWindow.Field> amount = new HashMap<>();
   private boolean stepTen;
   private final Map<String, Integer> qty = new HashMap<>();
   private int scrollWare;
   private int scrollInv;
   private int scrollJournal;
   private String lastQuery = "";
   private String statusText = "";
   private boolean statusOk = true;
   private long statusUntil;

   public WarehouseApp(Runnable var1, WarehouseApp.State var2) {
      super(var1);
      this.state = var2;
   }

   public void apply(WarehouseApp.State var1) {
      this.state = var1;
      this.qty.keySet().removeIf(var1x -> this.countOf(var1x) <= 0);
      this.amount.keySet().removeIf(var1x -> this.countOf(var1x) <= 0);
   }

   public int npcId() {
      return this.state.npcId;
   }

   public void onResult(boolean var1, String var2) {
      this.statusText = var2;
      this.statusOk = var1;
      this.statusUntil = System.currentTimeMillis() + 3500L;
   }

   private int countOf(String var1) {
      for (WarehouseApp.Item var3 : this.state.items) {
         if (var3.id().equals(var1)) {
            return var3.count();
         }
      }

      return 0;
   }

   private static String nameOf(String var0, String var1) {
      try {
         ItemStack var2 = ItemIcons.stackOf(var0, var1);
         if (var2 != null && !var2.isEmpty()) {
            return var2.getHoverName().getString();
         }
      } catch (Throwable var3) {
      }

      return var0;
   }

   private List<WarehouseApp.Item> visible() {
      ArrayList<WarehouseApp.Item> var1 = new ArrayList<>();
      String var2 = this.search.text.trim().toLowerCase(Locale.ROOT);

      for (WarehouseApp.Item var4 : this.state.items) {
         if (var2.isEmpty() || nameOf(var4.item(), var4.nbt()).toLowerCase(Locale.ROOT).contains(var2)) {
            var1.add(var4);
         }
      }

      var1.sort((var0, var1x) -> nameOf(var0.item(), var0.nbt()).compareToIgnoreCase(nameOf(var1x.item(), var1x.nbt())));
      return var1;
   }

   private List<int[]> carried() {
      ArrayList<int[]> var1 = new ArrayList<>();
      Minecraft var2 = Minecraft.getInstance();
      if (var2.player == null) {
         return var1;
      } else {
         NonNullList var3 = var2.player.getInventory().items;

         for (int var4 = 0; var4 < var3.size(); var4++) {
            if (!((ItemStack)var3.get(var4)).isEmpty()) {
               var1.add(new int[]{var4, ((ItemStack)var3.get(var4)).getCount()});
            }
         }

         return var1;
      }
   }

   private void click() {
      FLPVMenusDesign.playClickSound();
   }

   private void deposit(int var1, int var2) {
      AppsClient.send("wh", 1, var2x -> {
         var2x.writeVarInt(var1);
         var2x.writeVarInt(var2);
      });
      this.click();
   }

   private int amountOf(String var1, AppWindow.Field var2, int var3) {
      int var4;
      if (this.hasFocus(var2)) {
         int var5 = 1;
         if (!var2.text.isEmpty()) {
            try {
               var5 = Integer.parseInt(var2.text);
            } catch (NumberFormatException var7) {
               var5 = var3;
            }
         }

         var4 = Math.max(1, Math.min(var5, var3));
         this.qty.put(var1, var4);
      } else {
         var4 = Math.max(1, Math.min(this.qty.getOrDefault(var1, 1), var3));
         String var8 = String.valueOf(var4);
         if (!var8.equals(var2.text)) {
            var2.set(var8);
         }
      }

      return var4;
   }

   @Override
   protected float fieldSize(AppWindow.Field var1) {
      return 14.0F;
   }

   private void take(String var1, int var2) {
      AppsClient.send("wh", 2, var2x -> {
         var2x.writeUtf(var1, 16);
         var2x.writeVarInt(var2);
      });
      this.click();
   }

   private void panel(float var1, float var2, float var3, float var4, int var5, int var6) {
      this.plate(var1, var2, var3, var4, 3, var6, var5, mix(var5, -1, 0.06F), mix(var5, -16777216, 0.25F), false);
   }

   private boolean tinted(String var1, float var2, float var3, float var4, float var5, int var6, boolean var7, float var8, Runnable var9) {
      boolean var10 = var7 && this.click(var2, var3, var4, var5, var9);
      boolean var11 = var7 && this.isPressed(var2, var3, var4, var5);
      int var12 = !var7 ? -14541545 : mix(-13620959, var6, var11 ? 0.5F : (var10 ? 0.4F : 0.24F));
      this.plate(
         var2,
         var3,
         var4,
         var5,
         2,
         var7 ? mix(var6, -16777216, var10 ? 0.0F : 0.25F) : -12437202,
         var12,
         mix(var12, -1, 0.1F),
         mix(var12, -16777216, 0.2F),
         false
      );
      this.textMid(
         this.fit(var1, var8, Math.max(10.0F, var4 - var2 - 8.0F)),
         (var2 + var4) / 2.0F,
         (var3 + var5) / 2.0F + (var11 ? 1 : 0),
         var8,
         var7 ? -1 : -10858689,
         1
      );
      return var10;
   }

   private void scrollbar(float var1, float var2, float var3, int var4, int var5, int var6) {
      if (var5 > var6) {
         float var7 = var3 - var2;
         this.fill(var1, var2, var1 + 4.0F, var3, -14804459);
         float var8 = Math.max(24.0F, var7 * var6 / var5);
         float var9 = var2 + (var7 - var8) * ((float)var4 / Math.max(1, var5 - var6));
         this.fill(var1, var9, var1 + 4.0F, var9 + var8, -2307672);
      }
   }

   private static String num(long var0) {
      return String.format(Locale.US, "%,d", var0);
   }

   @Override
   protected boolean backInApp() {
      if (this.hasFocus(this.search)) {
         this.focus(null);
         return true;
      } else {
         return false;
      }
   }

   @Override
   protected void update(float var1) {
      String var2 = this.search.text.trim().toLowerCase(Locale.ROOT);
      if (!var2.equals(this.lastQuery)) {
         this.lastQuery = var2;
         this.scrollWare = 0;
      }
   }

   @Override
   protected void draw() {
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -15001837);
      float var1 = Math.min(this.W - 80.0F, 1120.0F);
      float var2 = Math.min(this.H - 60.0F, 660.0F);
      float var3 = (this.W - var1) / 2.0F;
      float var4 = (this.H - var2) / 2.0F;
      float var5 = var3 + var1;
      float var6 = var4 + var2;
      this.absorb(0.0F, 0.0F, this.W, this.H, () -> this.closeApp());
      this.panel(var3, var4, var5, var6, -15001837, -12437202);
      this.absorb(var3, var4, var5, var6, () -> {});
      this.header(var3, var4, var5);
      float var7 = var3 + (var5 - var3) * 0.58F;
      this.warehouse(var3 + 10.0F, var4 + 84.0F, var7 - 6.0F, var6 - 10.0F);
      this.inventory(var7 + 6.0F, var4 + 84.0F, var5 - 10.0F, var4 + 84.0F + (var6 - var4 - 94.0F) * 0.58F);
      this.journal(var7 + 6.0F, var4 + 84.0F + (var6 - var4 - 94.0F) * 0.58F + 10.0F, var5 - 10.0F, var6 - 10.0F);
      this.toast(var3, var5, var6);
   }

   private void header(float var1, float var2, float var3) {
      float var4 = var2 + 72.0F;
      this.panel(var1 + 10.0F, var2 + 10.0F, var3 - 10.0F, var4, -14343910, -12437202);
      this.textMid("СКЛАД ФРАКЦИИ · " + this.state.side.toUpperCase(Locale.ROOT), var1 + 32.0F, var2 + 32.0F, 24.0F, -1, 0);
      String var5 = this.state.canTake
         ? (this.state.left < 0 ? "ВЫ БЕРЁТЕ БЕЗ ЛИМИТА" : "ПАТРОНЫ БЕЗ ЛИМИТА · ОСТАЛЬНОГО ЕЩЁ " + this.state.left + " ШТ. В ЭТОТ ЧАС")
         : "ВЗЯТЬ ОТСЮДА МОГУТ ОФИЦЕРЫ И ВЫШЕ И БОЙЦЫ ЛБ · СДАТЬ МОЖЕТ ЛЮБОЙ";
      this.textMid(var5 + "  ·  ESC — ЗАКРЫТЬ", var1 + 34.0F, var2 + 58.0F, 10.0F, this.state.canTake ? -11744401 : -10858689, 0);
      float var6 = var3 - 24.0F;
      float var7 = var6 - 44.0F;
      float var8 = var2 + 22.0F;
      float var9 = var4 - 12.0F;
      boolean var10 = this.click(var7, var8, var6, var9, () -> this.closeApp());
      this.plate(
         var7, var8, var6, var9, 2, var10 ? -38050 : -12437202, var10 ? -11918816 : -13620959, mix(-13620959, -1, 0.1F), mix(-13620959, -16777216, 0.2F), false
      );
      this.textMid("X", (var7 + var6) / 2.0F, (var8 + var9) / 2.0F, 17.0F, var10 ? -1 : -6385282, 1);
      String var11 = "ПОЗИЦИЙ " + this.state.used + " / " + this.state.max;
      float var12 = this.tw(var11, 18.0F) + 40.0F;
      float var13 = var7 - 12.0F;
      float var14 = var13 - var12;
      this.panel(var14, var8, var13, var9, -13620959, -12437202);
      this.textMid("ЗАНЯТО", var14 + 16.0F, var8 + 12.0F, 9.0F, -6385282, 0);
      float var15 = this.state.max <= 0 ? 0.0F : Mth.clamp((float)this.state.used / this.state.max, 0.0F, 1.0F);
      this.textMid(var11, var14 + 16.0F, var8 + 30.0F, 15.0F, var15 > 0.9F ? -38050 : (var15 > 0.7F ? -998837 : -2307672), 0);
   }

   private void warehouse(float var1, float var2, float var3, float var4) {
      this.panel(var1, var2, var3, var4, -14343910, -12437202);
      this.textMid("НА СКЛАДЕ", var1 + 20.0F, var2 + 24.0F, 15.0F, -6385282, 0);
      this.field(this.search, var1 + 150.0F, var2 + 8.0F, var3 - 190.0F, var2 + 40.0F, 14.0F, -1, -10858689, -14804459, -12437202, -2307672);
      this.mark("search", var1 + 150.0F, var2 + 8.0F, var3 - 190.0F, var2 + 40.0F);
      this.tinted(
         "ШАГ: ×" + (this.stepTen ? "10" : "1"),
         var3 - 180.0F,
         var2 + 8.0F,
         var3 - 16.0F,
         var2 + 40.0F,
         this.stepTen ? -998837 : -2307672,
         true,
         13.0F,
         () -> this.stepTen = !this.stepTen
      );
      this.mark("step", var3 - 180.0F, var2 + 8.0F, var3 - 16.0F, var2 + 40.0F);
      List var5 = this.visible();
      float var6 = var2 + 52.0F;
      float var7 = var4 - 10.0F;
      float var8 = 78.0F;
      int var9 = Math.max(1, (int)((var7 - var6) / var8));
      this.scrollWare = Mth.clamp(this.scrollWare, 0, Math.max(0, var5.size() - var9));
      if (var5.isEmpty()) {
         this.textMid(
            this.state.items.isEmpty() ? "Склад пуст. Сдайте что-нибудь справа." : "Ничего не найдено.",
            (var1 + var3) / 2.0F,
            (var6 + var7) / 2.0F,
            15.0F,
            -10858689,
            1
         );
      } else {
         this.wheel(var1, var6, var3, var7, var2x -> this.scrollWare = Mth.clamp(this.scrollWare - var2x, 0, Math.max(0, this.visible().size() - var9)));
         this.clip(var1 + 8.0F, var6, var3 - 8.0F, var7);

         for (int var10 = 0; var10 < var9 + 1 && this.scrollWare + var10 < var5.size(); var10++) {
            WarehouseApp.Item var11 = (WarehouseApp.Item)var5.get(this.scrollWare + var10);
            float var12 = var6 + var10 * var8;
            float var13 = var12 + var8 - 6.0F;
            this.panel(var1 + 14.0F, var12, var3 - 20.0F, var13, -13620959, -12437202);
            float var14 = var13 - var12 - 12.0F;
            this.fill(var1 + 22.0F, var12 + 6.0F, var1 + 22.0F + var14, var12 + 6.0F + var14, -15001581);
            int var15 = ItemIcons.texture(var11.item(), var11.nbt().isEmpty() ? null : var11.nbt());
            if (var15 != 0) {
               this.texId(var15, var1 + 24.0F, var12 + 8.0F, var1 + 20.0F + var14, var12 + 4.0F + var14, -1);
            }

            float var16 = var1 + 22.0F + var14 + 12.0F;
            this.textMid(this.fit(nameOf(var11.item(), var11.nbt()), 15.0F, (var3 - var1) * 0.3F), var16, var12 + 22.0F, 15.0F, -1, 0);
            this.textMid("ЕСТЬ ×" + num(var11.count()), var16, var12 + 44.0F, 12.0F, -2307672, 0);
            String var17 = var11.id();
            int var18 = var11.count();
            AppWindow.Field var19 = this.amount.computeIfAbsent(var17, var0 -> {
               AppWindow.Field var1x = new AppWindow.Field("1", 5);
               var1x.numeric = true;
               return var1x;
            });
            int var20 = this.amountOf(var17, var19, var18);
            var19.onEnter = () -> this.take(var17, this.amountOf(var17, var19, var18));
            float var21 = var3 - 30.0F;
            float var22 = var12 + 8.0F;
            float var23 = var22 + 36.0F;
            boolean var24 = this.state.canTake;
            int var25 = !this.stepTen && !hasShiftDown() ? 1 : 10;
            this.tinted("ВЗЯТЬ", var21 - 86.0F, var22, var21, var23, -11744401, var24, 13.0F, () -> this.take(var17, var20));
            float var26 = var21 - 86.0F - 8.0F - 34.0F;
            this.tinted(
               var25 == 10 ? "+10" : "+",
               var26,
               var22,
               var26 + 34.0F,
               var23,
               -2307672,
               var24 && var20 < var18,
               var25 == 10 ? 12.0F : 16.0F,
               () -> this.qty.put(var17, Math.min(var18, var25 == 10 ? (var20 / 10 + 1) * 10 : var20 + 1))
            );
            float var27 = var26 - 6.0F;
            float var28 = var27 - 78.0F;
            if (var24) {
               this.field(var19, var28, var22, var27, var23, 14.0F, -1, -10858689, -14804459, -12437202, -11744401);
            } else {
               this.textMid("×" + var20, (var28 + var27) / 2.0F, (var22 + var23) / 2.0F, 15.0F, -10858689, 1);
            }

            this.mark("amount:" + var11.item(), var28, var22, var27, var23);
            float var29 = var28 - 6.0F - 34.0F;
            this.tinted(
               var25 == 10 ? "-10" : "-",
               var29,
               var22,
               var29 + 34.0F,
               var23,
               -2307672,
               var24 && var20 > 1,
               var25 == 10 ? 12.0F : 16.0F,
               () -> this.qty.put(var17, Math.max(1, var25 == 10 ? (var20 % 10 == 0 ? var20 - 10 : var20 / 10 * 10) : var20 - 1))
            );
            this.tinted("ВСЕ", var29 - 8.0F - 58.0F, var22, var29 - 8.0F, var23, -998837, var24, 13.0F, () -> this.take(var17, var18));
            this.mark("takeall:" + var11.item(), var29 - 8.0F - 58.0F, var22, var29 - 8.0F, var23);
            this.mark("take:" + var11.item(), var21 - 86.0F, var22, var21, var23);
            this.amountSlider(var17, var19, var11.item(), var16, var21, var13 - 16.0F, var20, var18, var24);
         }

         this.unclip();
         this.scrollbar(var3 - 16.0F, var6, var7, this.scrollWare, var5.size(), var9);
      }
   }

   private void amountSlider(String var1, AppWindow.Field var2, String var3, float var4, float var5, float var6, int var7, int var8, boolean var9) {
      float var10 = 9.0F;
      float var11 = 12.0F;
      float var12 = var6 - var10 / 2.0F;
      float var13 = var6 + var10 / 2.0F;
      this.fill(var4 - 1.0F, var12 - 1.0F, var5 + 1.0F, var13 + 1.0F, -12437202);
      this.fill(var4, var12, var5, var13, -14804459);
      if (var8 > 1 && var9) {
         float var14 = var5 - var4 - var11;
         this.click(var4 - 6.0F, var6 - 10.0F, var5 + 6.0F, var6 + 10.0F, () -> {});
         this.mark("slider:" + var3, var4, var6 - 10.0F, var5, var6 + 10.0F);
         boolean var15 = this.isPressed(var4 - 6.0F, var6 - 10.0F, var5 + 6.0F, var6 + 10.0F);
         int var16 = var7;
         if (var15) {
            float var17 = Mth.clamp((this.mx - var4 - var11 / 2.0F) / var14, 0.0F, 1.0F);
            var16 = 1 + Math.round(var17 * (var8 - 1));
            if (var16 != var7) {
               this.qty.put(var1, var16);
               var2.set(String.valueOf(var16));
            }
         }

         float var20 = (float)(var16 - 1) / (var8 - 1);
         float var18 = var4 + var20 * var14;
         this.fill(var4, var12, var18 + var11 / 2.0F, var13, mix(-11744401, -16777216, 0.35F));
         boolean var19 = this.over(var4 - 6.0F, var6 - 10.0F, var5 + 6.0F, var6 + 10.0F);
         this.fill(var18, var6 - 8.0F, var18 + var11, var6 + 8.0F, !var15 && !var19 ? -998837 : -1);
         this.textMid("1", var4, var6 + 15.0F, 9.0F, -10858689, 0);
         this.textMid(num(var8), var5, var6 + 15.0F, 9.0F, -10858689, 2);
      } else {
         this.textMid(var8 <= 1 ? "всего 1" : "", var4 + 4.0F, var6, 9.0F, -10858689, 0);
      }
   }

   private void inventory(float var1, float var2, float var3, float var4) {
      this.panel(var1, var2, var3, var4, -14343910, -12437202);
      this.textMid("ВАШ ИНВЕНТАРЬ · СДАТЬ НА СКЛАД", var1 + 20.0F, var2 + 24.0F, 14.0F, -6385282, 0);
      List var5 = this.carried();
      float var6 = var2 + 42.0F;
      float var7 = var4 - 8.0F;
      float var8 = 50.0F;
      int var9 = Math.max(1, (int)((var7 - var6) / var8));
      this.scrollInv = Mth.clamp(this.scrollInv, 0, Math.max(0, var5.size() - var9));
      if (var5.isEmpty()) {
         this.textMid("В инвентаре пусто.", (var1 + var3) / 2.0F, (var6 + var7) / 2.0F, 14.0F, -10858689, 1);
      } else {
         this.wheel(var1, var6, var3, var7, var2x -> this.scrollInv = Mth.clamp(this.scrollInv - var2x, 0, Math.max(0, this.carried().size() - var9)));
         this.clip(var1 + 8.0F, var6, var3 - 8.0F, var7);
         Minecraft var10 = Minecraft.getInstance();

         for (int var11 = 0; var11 < var9 + 1 && this.scrollInv + var11 < var5.size(); var11++) {
            int var12 = ((int[])var5.get(this.scrollInv + var11))[0];
            ItemStack var13 = (ItemStack)var10.player.getInventory().items.get(var12);
            if (!var13.isEmpty()) {
               float var14 = var6 + var11 * var8;
               float var15 = var14 + var8 - 5.0F;
               this.panel(var1 + 12.0F, var14, var3 - 18.0F, var15, -13620959, -12437202);
               float var16 = var15 - var14 - 10.0F;
               this.fill(var1 + 18.0F, var14 + 5.0F, var1 + 18.0F + var16, var14 + 5.0F + var16, -15001581);
               ResourceLocation var17 = BuiltInRegistries.ITEM.getKey(var13.getItem());
               String var18 = var17 == null ? "" : var17.toString();
               String var19 = var13.hasTag() && var13.getTag() != null ? var13.getTag().toString() : "";
               int var20 = ItemIcons.texture(var18, var19.isEmpty() ? null : var19);
               if (var20 != 0) {
                  this.texId(var20, var1 + 20.0F, var14 + 7.0F, var1 + 16.0F + var16, var14 + 3.0F + var16, -1);
               }

               float var21 = var1 + 18.0F + var16 + 10.0F;
               this.textMid(this.fit(var13.getHoverName().getString(), 13.0F, (var3 - var1) * 0.4F), var21, var14 + 19.0F, 13.0F, -1, 0);
               this.textMid("×" + var13.getCount(), var21, var14 + 37.0F, 11.0F, -6385282, 0);
               float var22 = var3 - 26.0F;
               float var23 = var14 + 8.0F;
               float var24 = var15 - 8.0F;
               int var25 = var13.getCount();
               this.tinted("ВСЁ", var22 - 56.0F, var23, var22, var24, -998837, true, 12.0F, () -> this.deposit(var12, var25));
               this.tinted("×1", var22 - 56.0F - 6.0F - 44.0F, var23, var22 - 56.0F - 6.0F, var24, -998837, true, 12.0F, () -> this.deposit(var12, 1));
               this.mark("give:" + var12, var22 - 56.0F, var23, var22, var24);
            }
         }

         this.unclip();
         this.scrollbar(var3 - 14.0F, var6, var7, this.scrollInv, var5.size(), var9);
      }
   }

   private void journal(float var1, float var2, float var3, float var4) {
      this.panel(var1, var2, var3, var4, -14343910, -12437202);
      this.textMid("ЖУРНАЛ", var1 + 20.0F, var2 + 22.0F, 14.0F, -6385282, 0);
      float var5 = var2 + 44.0F;
      float var6 = 19.0F;
      int var7 = Math.max(1, (int)((var4 - var5 - 6.0F) / var6));
      List var8 = this.state.journal;
      this.scrollJournal = Mth.clamp(this.scrollJournal, 0, Math.max(0, var8.size() - var7));
      this.wheel(
         var1, var2, var3, var4, var2x -> this.scrollJournal = Mth.clamp(this.scrollJournal - var2x, 0, Math.max(0, this.state.journal.size() - var7))
      );
      int var9 = var8.size() - 1 - this.scrollJournal;
      int var10 = Math.max(0, var9 - var7 + 1);
      SimpleDateFormat var11 = new SimpleDateFormat("HH:mm");
      if (var8.size() > var7) {
         this.scrollbar(var3 - 14.0F, var5, var4 - 6.0F, this.scrollJournal, var8.size(), var7);
      }

      int var12 = var9;

      for (int var13 = 0; var12 >= var10 && var13 < var7; var13++) {
         WarehouseApp.Line var14 = (WarehouseApp.Line)var8.get(var12);
         float var15 = var5 + var13 * var6;
         this.textMid(var11.format(new Date(var14.ts())), var1 + 20.0F, var15 + 8.0F, 11.0F, -10858689, 0);
         this.textMid(
            this.fit(var14.who() + " " + var14.text(), 11.0F, var3 - var1 - 90.0F),
            var1 + 66.0F,
            var15 + 8.0F,
            11.0F,
            var14.text().startsWith("взял") ? -998837 : -11744401,
            0
         );
         var12--;
      }

      if (var8.isEmpty()) {
         this.textMid("Пока никто ничего не сдавал и не брал.", (var1 + var3) / 2.0F, (var2 + var4) / 2.0F + 8.0F, 12.0F, -10858689, 1);
      }
   }

   private void toast(float var1, float var2, float var3) {
      if (!this.statusText.isEmpty() && System.currentTimeMillis() < this.statusUntil) {
         float var4 = Math.min(var2 - var1 - 60.0F, this.tw(this.statusText, 15.0F) + 48.0F);
         int var5 = this.statusOk ? -14721478 : -10607584;
         float var6 = (var1 + var2) / 2.0F;
         this.panel(var6 - var4 / 2.0F, var3 - 64.0F, var6 + var4 / 2.0F, var3 - 24.0F, var5, this.statusOk ? -11744401 : -38050);
         this.textMid(this.fit(this.statusText, 15.0F, var4 - 30.0F), var6, var3 - 44.0F, 15.0F, -1, 1);
      }
   }

   public String statusText() {
      return this.statusText;
   }

   public boolean statusOk() {
      return this.statusOk;
   }

   private static boolean hasShiftDown() {
      return Screen.hasShiftDown();
   }

   public record Item(String id, String item, String nbt, int count) {
   }

   public record Line(long ts, String who, String text) {
   }

   public static final class State {
      public int npcId;
      public String side = "";
      public int used;
      public int max;
      public boolean canTake;
      public int left = -1;
      public final List<WarehouseApp.Item> items = new ArrayList<>();
      public final List<WarehouseApp.Line> journal = new ArrayList<>();
   }
}
