package com.flpv.client.gui.economy;

import com.flpv.client.FLPVClientData;
import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.kpk.app.ItemIcons;
import com.flpv.network.FLPVMineOpenS2CPacket;
import com.flpv.network.FLPVMineSellC2SPacket;
import com.flpv.network.FLPVNetwork;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.Mth;

public final class MineApp extends AppWindow {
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
   private static final String[] SORTS = new String[]{"НАЗВАНИЕ", "ЦЕНА", "ЕСТЬ"};
   private static final MineApp.Sort[] SORT_VALUES = new MineApp.Sort[]{MineApp.Sort.NAME, MineApp.Sort.PRICE, MineApp.Sort.COUNT};
   private final int npcId;
   private int dollars;
   private int pickaxePrice;
   private final List<FLPVMineOpenS2CPacket.Entry> entries = new ArrayList<>();
   private final Map<String, Integer> selected = new HashMap<>();
   private final AppWindow.Field search = new AppWindow.Field("Поиск руды…", 24);
   private MineApp.Sort sort = MineApp.Sort.NAME;
   private boolean ascending = true;
   private int scroll;
   private String lastQuery = "";
   String statusText = "";
   boolean statusOk = true;
   private long statusUntil;

   public MineApp(Runnable var1, FLPVMineOpenS2CPacket var2) {
      super(var1);
      this.npcId = var2.npcId();
      this.apply(var2);
   }

   public int npcId() {
      return this.npcId;
   }

   public void apply(FLPVMineOpenS2CPacket var1) {
      this.dollars = var1.dollars();
      this.pickaxePrice = var1.pickaxePrice();
      FLPVClientData.dollars = var1.dollars();
      this.entries.clear();
      this.entries.addAll(var1.entries());
      this.selected.keySet().removeIf(var1x -> this.countOf(var1x) <= 0);
      this.selected.replaceAll((var1x, var2) -> Math.min(var2, this.countOf(var1x)));
   }

   public void onResult(boolean var1, String var2) {
      this.statusText = var2;
      this.statusOk = var1;
      this.statusUntil = System.currentTimeMillis() + 4000L;
   }

   private int countOf(String var1) {
      for (FLPVMineOpenS2CPacket.Entry var3 : this.entries) {
         if (var3.itemId().equals(var1)) {
            return var3.count();
         }
      }

      return 0;
   }

   private List<FLPVMineOpenS2CPacket.Entry> visible() {
      ArrayList var1 = new ArrayList();
      String var2 = this.search.text.trim().toLowerCase(Locale.ROOT);

      for (FLPVMineOpenS2CPacket.Entry var4 : this.entries) {
         if (var2.isEmpty() || var4.name().toLowerCase(Locale.ROOT).contains(var2)) {
            var1.add(var4);
         }
      }
      Comparator<FLPVMineOpenS2CPacket.Entry> var5 = switch (this.sort) {
         case PRICE -> Comparator.comparingInt(FLPVMineOpenS2CPacket.Entry::price);
         case COUNT -> Comparator.comparingInt(FLPVMineOpenS2CPacket.Entry::count);
         default -> Comparator.comparing(var0 -> var0.name().toLowerCase(Locale.ROOT));
      };
      var1.sort(this.ascending ? var5 : var5.reversed());
      return var1;
   }

   private long selectedTotal() {
      long var1 = 0L;

      for (FLPVMineOpenS2CPacket.Entry var4 : this.entries) {
         var1 += (long)var4.price() * this.selected.getOrDefault(var4.itemId(), 0).intValue();
      }

      return var1;
   }

   private int selectedCount() {
      int var1 = 0;

      for (int var3 : this.selected.values()) {
         var1 += var3;
      }

      return var1;
   }

   private long allTotal() {
      long var1 = 0L;

      for (FLPVMineOpenS2CPacket.Entry var4 : this.entries) {
         var1 += (long)var4.price() * var4.count();
      }

      return var1;
   }

   private void setSel(String var1, int var2, int var3) {
      int var4 = Mth.clamp(var2, 0, var3);
      if (var4 <= 0) {
         this.selected.remove(var1);
      } else {
         this.selected.put(var1, var4);
      }
   }

   private void click() {
      FLPVMenusDesign.playClickSound();
   }

   private void sellSelected() {
      ArrayList var1 = new ArrayList();

      for (Entry var3 : this.selected.entrySet()) {
         if ((Integer)var3.getValue() > 0) {
            var1.add(new FLPVMineSellC2SPacket.SellLine((String)var3.getKey(), (Integer)var3.getValue()));
         }
      }

      if (!var1.isEmpty()) {
         FLPVNetwork.sendToServerSafe(new FLPVMineSellC2SPacket(this.npcId, var1));
         this.selected.clear();
         this.click();
      }
   }

   private void sellAll() {
      ArrayList var1 = new ArrayList();

      for (FLPVMineOpenS2CPacket.Entry var3 : this.entries) {
         if (var3.count() > 0) {
            var1.add(new FLPVMineSellC2SPacket.SellLine(var3.itemId(), var3.count()));
         }
      }

      if (!var1.isEmpty()) {
         FLPVNetwork.sendToServerSafe(new FLPVMineSellC2SPacket(this.npcId, var1));
         this.selected.clear();
         this.click();
      }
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
         this.fit(var1, var8, Math.max(10.0F, var4 - var2 - 12.0F)),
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
         this.fill(var1, var9, var1 + 4.0F, var9 + var8, -998837);
      }
   }

   private static String money(long var0) {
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
         this.scroll = 0;
      }
   }

   @Override
   protected void draw() {
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -15001837);
      float var1 = Math.min(this.W - 80.0F, 1040.0F);
      float var2 = Math.min(this.H - 60.0F, 640.0F);
      float var3 = (this.W - var1) / 2.0F;
      float var4 = (this.H - var2) / 2.0F;
      float var5 = var3 + var1;
      float var6 = var4 + var2;
      this.absorb(0.0F, 0.0F, this.W, this.H, () -> this.closeApp());
      this.panel(var3, var4, var5, var6, -15001837, -12437202);
      this.absorb(var3, var4, var5, var6, () -> {});
      this.header(var3, var4, var5);
      this.controls(var3, var4 + 84.0F, var5);
      this.list(var3, var4 + 148.0F, var5, var6 - 112.0F);
      this.footer(var3, var6 - 100.0F, var5, var6);
      this.toast(var3, var5, var6);
   }

   private void header(float var1, float var2, float var3) {
      float var4 = var2 + 72.0F;
      this.panel(var1 + 10.0F, var2 + 10.0F, var3 - 10.0F, var4, -14343910, -12437202);
      this.textMid("ШАХТА · СКУПКА РУДЫ", var1 + 32.0F, var2 + 32.0F, 24.0F, -1, 0);
      this.textMid("ПРОДАЖА РУДЫ ИЗ ИНВЕНТАРЯ  ·  ESC — ЗАКРЫТЬ", var1 + 34.0F, var2 + 58.0F, 10.0F, -10858689, 0);
      float var5 = var3 - 24.0F;
      float var6 = var5 - 44.0F;
      float var7 = var2 + 22.0F;
      float var8 = var4 - 12.0F;
      boolean var9 = this.click(var6, var7, var5, var8, () -> this.closeApp());
      this.plate(
         var6, var7, var5, var8, 2, var9 ? -38050 : -12437202, var9 ? -11918816 : -13620959, mix(-13620959, -1, 0.1F), mix(-13620959, -16777216, 0.2F), false
      );
      this.textMid("X", (var6 + var5) / 2.0F, (var7 + var8) / 2.0F, 17.0F, var9 ? -1 : -6385282, 1);
      float var10 = this.tw(money(this.dollars) + " $", 20.0F) + 40.0F;
      float var11 = var6 - 12.0F;
      float var12 = var11 - var10;
      this.panel(var12, var7, var11, var8, -13620959, -12437202);
      this.textMid("ДОЛЛАРЫ", var12 + 16.0F, var7 + 12.0F, 9.0F, -6385282, 0);
      this.textMid(money(this.dollars) + " $", var12 + 16.0F, var7 + 30.0F, 17.0F, -11744401, 0);
      float var13 = var12 - 12.0F;
      float var14 = var13 - 170.0F;
      this.tinted("РЕМОНТ ШАХТЫ", var14, var7, var13, var8, -998837, true, 13.0F, () -> {
         AppsClient.send("irep", 1, var1x -> var1x.writeInt(this.npcId));
         this.click();
      });
      this.mark("repair", var14, var7, var13, var8);
   }

   private void controls(float var1, float var2, float var3) {
      float var4 = var1 + 330.0F;
      this.field(this.search, var1 + 22.0F, var2, var4, var2 + 44.0F, 15.0F, -1, -10858689, -14804459, -12437202, -998837);
      this.mark("search", var1 + 22.0F, var2, var4, var2 + 44.0F);
      float var5 = var4 + 14.0F;
      float var6 = (var3 - 22.0F - var5 - 12.0F) / 3.0F;

      for (int var7 = 0; var7 < SORTS.length; var7++) {
         int var8 = var7;
         boolean var9 = this.sort == SORT_VALUES[var7];
         float var10 = var5 + var7 * (var6 + 6.0F);
         float var11 = var10 + var6;
         boolean var12 = this.click(var10, var2, var11, var2 + 44.0F, () -> {
            if (this.sort == SORT_VALUES[var8]) {
               this.ascending = !this.ascending;
            } else {
               this.sort = SORT_VALUES[var8];
               this.ascending = true;
            }

            this.click();
         });
         int var13 = var9 ? -13424356 : (var12 ? mix(-13620959, -1, 0.08F) : -13620959);
         this.plate(var10, var2, var11, var2 + 44.0F, 2, var9 ? -998837 : -12437202, var13, mix(var13, -1, 0.08F), mix(var13, -16777216, 0.2F), false);
         this.textMid(SORTS[var7], (var10 + var11) / 2.0F - (var9 ? 8 : 0), var2 + 22.0F, 13.0F, var9 ? -998837 : -6385282, 1);
         if (var9) {
            float var14 = var11 - 24.0F;
            float var15 = var2 + 22.0F;
            if (this.ascending) {
               this.triangle(var14 - 6.0F, var15 + 4.0F, var14 + 6.0F, var15 + 4.0F, var14, var15 - 4.0F, -998837);
            } else {
               this.triangle(var14 - 6.0F, var15 - 4.0F, var14 + 6.0F, var15 - 4.0F, var14, var15 + 4.0F, -998837);
            }
         }

         this.mark("sort:" + var7, var10, var2, var11, var2 + 44.0F);
      }
   }

   private void list(float var1, float var2, float var3, float var4) {
      List var5 = this.visible();
      float var6 = 82.0F;
      int var7 = Math.max(1, (int)((var4 - var2) / var6));
      this.scroll = Mth.clamp(this.scroll, 0, Math.max(0, var5.size() - var7));
      if (var5.isEmpty()) {
         this.textMid(this.entries.isEmpty() ? "Нет руды в прайсе." : "Ничего не найдено.", (var1 + var3) / 2.0F, (var2 + var4) / 2.0F, 17.0F, -10858689, 1);
      } else {
         this.wheel(var1, var2, var3, var4, var2x -> this.scroll = Mth.clamp(this.scroll - var2x, 0, Math.max(0, this.visible().size() - var7)));
         this.clip(var1 + 10.0F, var2, var3 - 10.0F, var4);

         for (int var8 = 0; var8 < var7 + 1 && this.scroll + var8 < var5.size(); var8++) {
            FLPVMineOpenS2CPacket.Entry var9 = (FLPVMineOpenS2CPacket.Entry)var5.get(this.scroll + var8);
            float var10 = var2 + var8 * var6;
            float var11 = var10 + var6 - 8.0F;
            int var12 = this.selected.getOrDefault(var9.itemId(), 0);
            boolean var13 = var9.count() <= 0;
            int var14 = var12 > 0 ? -13424356 : -13620959;
            this.panel(var1 + 22.0F, var10, var3 - 30.0F, var11, var14, var12 > 0 ? -998837 : -12437202);
            float var15 = var11 - var10 - 16.0F;
            this.fill(var1 + 34.0F, var10 + 8.0F, var1 + 34.0F + var15, var10 + 8.0F + var15, -15001581);
            int var16 = ItemIcons.texture(var9.itemId(), null);
            if (var16 != 0) {
               this.texId(var16, var1 + 36.0F, var10 + 10.0F, var1 + 32.0F + var15, var10 + 6.0F + var15, -1);
            }

            float var17 = var1 + 34.0F + var15 + 16.0F;
            this.textMid(this.fit(var9.name(), 17.0F, 330.0F), var17, var10 + 24.0F, 17.0F, var13 ? -10858689 : -1, 0);
            this.textMid(money(var9.price()) + " $ ЗА ШТ.   ·   ЕСТЬ ×" + money(var9.count()), var17, var10 + 50.0F, 12.0F, var13 ? -10858689 : -998837, 0);
            float var18 = var3 - 30.0F - 440.0F;
            float var19 = var10 + (var11 - var10 - 40.0F) / 2.0F;
            float var20 = var19 + 40.0F;
            int var21 = var9.count();
            String var22 = var9.itemId();
            int var23 = hasShiftDown() ? 10 : 1;
            this.tinted("-", var18, var19, var18 + 44.0F, var20, -998837, !var13 && var12 > 0, 18.0F, () -> {
               this.setSel(var22, Math.max(0, var12 - var23), var21);
               this.click();
            });
            this.textMid(String.valueOf(var12), var18 + 44.0F + 36.0F, (var19 + var20) / 2.0F, 17.0F, var12 > 0 ? -1 : -10858689, 1);
            this.tinted("+", var18 + 44.0F + 72.0F, var19, var18 + 44.0F + 72.0F + 44.0F, var20, -998837, !var13 && var12 < var21, 18.0F, () -> {
               this.setSel(var22, Math.min(var21, var12 + var23), var21);
               this.click();
            });
            this.tinted(
               var12 == var21 && var12 > 0 ? "СБРОС" : "ВСЕ",
               var18 + 44.0F + 72.0F + 44.0F + 10.0F,
               var19,
               var18 + 44.0F + 72.0F + 44.0F + 10.0F + 88.0F,
               var20,
               -998837,
               !var13,
               13.0F,
               () -> {
                  this.setSel(var22, var12 == var21 ? 0 : var21, var21);
                  this.click();
               }
            );
            long var24 = (long)var9.price() * var12;
            this.textMid(var24 > 0L ? "= " + money(var24) + " $" : "", var3 - 30.0F - 18.0F, (var19 + var20) / 2.0F, 16.0F, -11744401, 2);
            this.mark("minus:" + var22, var18, var19, var18 + 44.0F, var20);
            this.mark("plus:" + var22, var18 + 44.0F + 72.0F, var19, var18 + 44.0F + 72.0F + 44.0F, var20);
            this.mark("all:" + var22, var18 + 44.0F + 72.0F + 44.0F + 10.0F, var19, var18 + 44.0F + 72.0F + 44.0F + 10.0F + 88.0F, var20);
         }

         this.unclip();
         this.scrollbar(var3 - 22.0F, var2, var4, this.scroll, var5.size(), var7);
      }
   }

   private void footer(float var1, float var2, float var3, float var4) {
      this.panel(var1 + 10.0F, var2, var3 - 10.0F, var4 - 10.0F, -14343910, -12437202);
      long var5 = this.selectedTotal();
      this.textMid("ВЫБРАНО: " + this.selectedCount() + " ШТ.", var1 + 32.0F, var2 + 26.0F, 13.0F, -6385282, 0);
      this.textMid("К ПОЛУЧЕНИЮ", var1 + 32.0F, var2 + 54.0F, 12.0F, -6385282, 0);
      this.textMid(money(var5) + " $", var1 + 32.0F + this.tw("К ПОЛУЧЕНИЮ", 12.0F) + 16.0F, var2 + 54.0F, 22.0F, var5 > 0L ? -11744401 : -10858689, 0);
      float var7 = var2 + 14.0F;
      float var8 = var4 - 24.0F;
      float var9 = var3 - 32.0F;
      this.tinted("ПРОДАТЬ ВСЁ", var9 - 170.0F, var7, var9, var8, -998837, this.allTotal() > 0L, 14.0F, this::sellAll);
      float var10 = var3 - var1 >= 1000.0F ? 270.0F : 200.0F;
      float var11 = var9 - 170.0F - 14.0F - var10;
      if (this.pickaxePrice > 0) {
         this.tinted(
            "КИРКА · " + money(this.pickaxePrice) + " $",
            var11 - 14.0F - 170.0F,
            var7,
            var11 - 14.0F,
            var8,
            -998837,
            this.dollars >= this.pickaxePrice,
            14.0F,
            () -> {
               AppsClient.send("mine", 1, var1x -> {
                  var1x.writeInt(this.npcId);
                  var1x.writeVarInt(this.pickaxePrice);
               });
               this.click();
            }
         );
         this.mark("pickaxe", var11 - 14.0F - 170.0F, var7, var11 - 14.0F, var8);
      }

      this.tinted("ПРОДАТЬ ВЫБРАННОЕ", var11, var7, var9 - 170.0F - 14.0F, var8, -11744401, this.selectedCount() > 0, 15.0F, this::sellSelected);
      this.mark("sell-selected", var11, var7, var9 - 170.0F - 14.0F, var8);
      this.mark("sell-all", var9 - 170.0F, var7, var9, var8);
   }

   private void toast(float var1, float var2, float var3) {
      if (!this.statusText.isEmpty() && System.currentTimeMillis() < this.statusUntil) {
         float var4 = Math.min(var2 - var1 - 60.0F, this.tw(this.statusText, 15.0F) + 48.0F);
         int var5 = this.statusOk ? -14721478 : -10607584;
         float var6 = (var1 + var2) / 2.0F;
         this.panel(var6 - var4 / 2.0F, var3 - 160.0F, var6 + var4 / 2.0F, var3 - 120.0F, var5, this.statusOk ? -11744401 : -38050);
         this.textMid(this.fit(this.statusText, 15.0F, var4 - 30.0F), var6, var3 - 140.0F, 15.0F, -1, 1);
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

   private static enum Sort {
      NAME,
      PRICE,
      COUNT;
   }
}
