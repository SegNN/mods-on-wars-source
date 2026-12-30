package com.flpv.client.kpk.app;

import com.flpv.client.gui.economy.PixelIcons;
import com.flpv.client.kpk.AppWindow;
import com.flpv.economy.FLPVBattleCoins;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.IntConsumer;
import net.minecraft.resources.ResourceLocation;

public final class SupplierApp extends AppWindow {
   private static final int BG = -15067630;
   private static final int PANEL = -15265008;
   private static final int CARD = -15265008;
   private static final int CARD_HOVER = -14607595;
   private static final int BTN = -15265008;
   private static final int BTN_HOVER = -14015977;
   private static final int TEXT = -1055018;
   private static final int GRAY = -6056318;
   private static final int DARK_GRAY = -8227222;
   private static final int LINE = -15198959;
   private static final int OK = -7552913;
   private static final int OK_HOVER = -7552913;
   private static final int WARN = -2307672;
   private static final int RED = -2070182;
   private static final int DIM = -1442840576;
   private static final int FIELD = -16053752;
   private static final int EDGE = -13423838;
   private static final int WHITE = -1;
   private static final int BLACK = -16777216;
   private static final float M = 12.0F;
   private static final String[][] CATS = new String[][]{
      {"ALL", "ВСЕ"},
      {"WEAPON", "ОРУЖИЕ"},
      {"AT", "ПТ"},
      {"ATTACHMENT", "ОБВЕСЫ"},
      {"DRONE", "ДРОНЫ"},
      {"ARMOR", "БРОНЯ"},
      {"AMMO", "ПАТРОНЫ"},
      {"GEAR", "СНАРЯЖЕНИЕ"}
   };
   private static final String[] SORTS = new String[]{"Сначала дешёвые", "Сначала дорогие", "По названию", "По наличию"};
   private static final DecimalFormat MONEY = new DecimalFormat("#,###", DecimalFormatSymbols.getInstance(Locale.US));
   private static final int MAX_QTY = 20;
   private static final int MAX_ITEMS = 30;
   private static final int MAX_LINES = 12;
   private final AppWindow.Field search = new AppWindow.Field("ПОИСК ПРЕДМЕТОВ...", 40);
   private final Map<String, Integer> cart = new LinkedHashMap<>();
   private SupplierApp.Pop pop = SupplierApp.Pop.NONE;
   private int sort;
   private int cat;
   private float gridScroll;
   private float cartScroll;
   private float refreshIn = 20.0F;
   private long lastOrderClick;

   private static ResourceLocation icon(String var0) {
      return new ResourceLocation("flpv", "textures/gui/kpk_app/" + var0 + ".png");
   }

   public SupplierApp(Runnable var1) {
      super(var1);
      this.sheet(true);
      SupplierState.catalogKnown = false;
      AppsClient.send("sup", 1);
   }

   @Override
   protected float fieldSize(AppWindow.Field var1) {
      return 15.0F;
   }

   @Override
   protected float designHeight() {
      return 860.0F;
   }

   @Override
   protected void update(float var1) {
      this.refreshIn -= var1;
      if (this.refreshIn <= 0.0F) {
         this.refreshIn = 20.0F;
         AppsClient.send("sup", 1);
      }
   }

   private static String money(long var0) {
      return SheetApp.num(var0);
   }

   private SupplierState.Entry find(String var1) {
      for (SupplierState.Entry var3 : SupplierState.CATALOG) {
         if (var3.id().equals(var1)) {
            return var3;
         }
      }

      return null;
   }

   private int cartItems() {
      int var1 = 0;

      for (int var3 : this.cart.values()) {
         var1 += var3;
      }

      return var1;
   }

   private void add(SupplierState.Entry var1) {
      if (!SupplierState.canOrder) {
         this.say(false, SupplierState.reason.isEmpty() ? "Заказ недоступен" : SupplierState.reason);
      } else {
         int var2 = this.cart.getOrDefault(var1.id(), 0);
         if (var2 >= Math.min(20, var1.stock())) {
            this.say(false, var1.stock() <= var2 ? "Больше нет на складе" : "В строке не больше 20");
         } else if (this.cartItems() >= 30) {
            this.say(false, "В заказе не больше 30 предметов");
         } else if (!this.cart.containsKey(var1.id()) && this.cart.size() >= 12) {
            this.say(false, "В заказе не больше 12 позиций");
         } else {
            this.cart.put(var1.id(), var2 + 1);
         }
      }
   }

   private void remove(String var1, int var2) {
      int var3 = this.cart.getOrDefault(var1, 0) - var2;
      if (var3 <= 0) {
         this.cart.remove(var1);
      } else {
         this.cart.put(var1, var3);
      }
   }

   private void say(boolean var1, String var2) {
      SupplierState.toast = var2;
      SupplierState.toastOk = var1;
      SupplierState.toastAt = System.currentTimeMillis();
   }

   private long totalD() {
      long var1 = 0L;

      for (Entry var4 : this.cart.entrySet()) {
         SupplierState.Entry var5 = this.find((String)var4.getKey());
         if (var5 != null) {
            var1 += (long)var5.priceD() * ((Integer)var4.getValue()).intValue();
         }
      }

      return var1;
   }

   private int totalB() {
      int var1 = 0;

      for (Entry var3 : this.cart.entrySet()) {
         SupplierState.Entry var4 = this.find((String)var3.getKey());
         if (var4 != null) {
            var1 += FLPVBattleCoins.lineCost(var4.priceQ(), (Integer)var3.getValue());
         }
      }

      return var1;
   }

   private long totalM() {
      long var1 = 0L;

      for (Entry var4 : this.cart.entrySet()) {
         SupplierState.Entry var5 = this.find((String)var4.getKey());
         if (var5 != null) {
            var1 += (long)var5.priceM() * ((Integer)var4.getValue()).intValue();
         }
      }

      return var1;
   }

   private void checkout() {
      if (this.cart.isEmpty()) {
         this.say(false, "Корзина пуста");
      } else {
         long var1 = System.currentTimeMillis();
         if (var1 - this.lastOrderClick >= 1500L) {
            this.lastOrderClick = var1;
            ArrayList<Entry<String, Integer>> var3 = new ArrayList<>(this.cart.entrySet());
            AppsClient.send("sup", 2, var1x -> {
               var1x.writeVarInt(var3.size());

               for (Entry<String, Integer> var3x : var3) {
                  var1x.writeUtf((String)var3x.getKey(), 80);
                  var1x.writeVarInt((Integer)var3x.getValue());
               }
            });
            this.cart.clear();
         }
      }
   }

   @Override
   protected boolean backInApp() {
      if (this.pop != SupplierApp.Pop.NONE) {
         this.pop = SupplierApp.Pop.NONE;
         return true;
      } else {
         return false;
      }
   }

   private List<SupplierState.Entry> visible() {
      String var1 = this.search.text.strip().toLowerCase(Locale.ROOT);
      ArrayList var2 = new ArrayList();

      for (SupplierState.Entry var4 : SupplierState.CATALOG) {
         if ((this.cat == 0 || var4.category().equals(CATS[this.cat][0])) && (var1.isEmpty() || var4.name().toLowerCase(Locale.ROOT).contains(var1))) {
            var2.add(var4);
         }
      }
      Comparator<SupplierState.Entry> var5 = switch (this.sort) {
         case 1 -> Comparator.comparingInt(SupplierState.Entry::priceD).reversed();
         case 2 -> Comparator.comparing(var0 -> var0.name().toLowerCase(Locale.ROOT));
         case 3 -> Comparator.comparingInt(SupplierState.Entry::stock).reversed();
         default -> Comparator.comparingInt(SupplierState.Entry::priceD);
      };
      var2.sort(var5);
      return var2;
   }

   private void panel(float var1, float var2, float var3, float var4, int var5, int var6, int var7) {
      this.plate(var1, var2, var3, var4, var5, var7, var6, mix(var6, -1, 0.06F), mix(var6, -16777216, 0.25F), false);
   }

   private void panel(float var1, float var2, float var3, float var4, int var5) {
      this.panel(var1, var2, var3, var4, var5, -15265008, -13423838);
   }

   private void drawItem(SupplierState.Entry var1, float var2, float var3, float var4, float var5) {
      int var6 = ItemIcons.texture(var1.itemId(), var1.nbt());
      if (var6 != 0) {
         this.texId(var6, var2, var3, var4, var5, -1);
      } else if (ItemIcons.failed(var1.itemId(), var1.nbt())) {
         this.pixelFill(var2 + 6.0F, var3 + 6.0F, var4 - 6.0F, var5 - 6.0F, 2, -13226202);
         this.textMid(
            var1.name().isEmpty() ? "?" : var1.name().substring(0, 1).toUpperCase(Locale.ROOT),
            (var2 + var4) / 2.0F,
            (var3 + var5) / 2.0F,
            (var5 - var3) * 0.45F,
            -6056318,
            1
         );
      } else {
         this.pixelFill(var2 + 10.0F, var3 + 10.0F, var4 - 10.0F, var5 - 10.0F, 2, -13554910);
      }
   }

   @Override
   protected void draw() {
      this.setModal(this.pop != SupplierApp.Pop.NONE);
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -15067630);
      float var1 = this.W - 420.0F;
      this.drawHeader(var1);
      this.drawCatalog(var1);
      this.drawCart(var1);
      this.popupLayer();
      this.answerLine(SupplierState.toast, SupplierState.toastOk, System.currentTimeMillis() - SupplierState.toastAt, var1 / 2.0F, var1 - 60.0F);
      this.baseLayer();
      if (this.pop != SupplierApp.Pop.NONE) {
         this.popupLayer();
         this.drawPopup(var1);
      }
   }

   private void selectButton(float var1, float var2, float var3, float var4, String var5, ResourceLocation var6, String var7, Runnable var8, String var9) {
      boolean var10 = this.click(var1, var2, var3, var4, var8);
      this.panel(var1, var2, var3, var4, 2, var10 ? -14015977 : -15265008, var10 ? -4217476 : -13423838);
      float var11 = (var2 + var4) / 2.0F;
      if (var6 != null) {
         this.tex(var6, var1 + 10.0F, var11 - 11.0F, var1 + 32.0F, var11 + 11.0F, -1);
      } else {
         this.textMid(var5, var1 + 22.0F, var11, 22.0F, -1055018, 1);
      }

      this.textMid(this.fit(var7, 15.0F, var3 - var1 - 90.0F), var1 + 44.0F, var11, 15.0F, -1055018, 0);
      this.tex(icon("sup_chevron"), var3 - 32.0F, var11 - 9.0F, var3 - 10.0F, var11 + 9.0F, -1);
      this.mark(var9, var1, var2, var3, var4);
   }

   private void drawHeader(float var1) {
      float var2 = this.headline("Поставщик");
      float var3 = this.headValue(money(SupplierState.materials), "трофеи", -1055018, this.W - 22.0F);
      var3 = this.headValue(money(SupplierState.dollars) + " $", "доллары", -1055018, var3);
      String var4 = SupplierState.buyerTitle.isEmpty() ? "" : "Платит: " + SupplierState.buyerTitle;
      this.headSay(var4, var2, var3);
      float var5 = 78.0F;
      float var6 = 40.0F;
      float var7 = var1 - 20.0F;
      float var8 = filterWidth(var1);
      float var9 = sortWidth(var1);
      float var10 = Math.max(150.0F, Math.min(var7 - var9 - var8 - 40.0F, 460.0F));
      this.field(this.search, 20.0F, var5, var10, var5 + var6, 15.0F, -1055018, -8227222, -16053752, -13423838, -3559806);
      this.mark("search", 20.0F, var5, var10, var5 + var6);
      float var11 = var7 - var8 - var9 - 14.0F;
      this.selectButton(var11, var5, var11 + var9, var5 + var6, "$", null, SORTS[this.sort], () -> this.pop = SupplierApp.Pop.SORT, "sort");
      float var12 = var7 - var8;
      this.selectButton(var12, var5, var12 + var8, var5 + var6, "", icon("sup_filter"), CATS[this.cat][1], () -> this.pop = SupplierApp.Pop.FILTER, "filter");
   }

   private static float sortWidth(float var0) {
      return var0 < 880.0F ? 220.0F : 300.0F;
   }

   private static float filterWidth(float var0) {
      return var0 < 880.0F ? 140.0F : 190.0F;
   }

   private void outdatedNotice(float var1, float var2, float var3) {
      float var4 = var1 - var3 / 2.0F;
      float var5 = var1 + var3 / 2.0F;
      float var6 = var2 - 20.0F;
      float var7 = var2 + 150.0F;
      this.panel(var4, var6, var5, var7, 2, -15265008, -2307672);
      this.textMid("СЕРВЕР НЕ ОБНОВЛЁН", var1, var6 + 34.0F, 22.0F, -2307672, 1);
      List var8 = this.wrap(
         "Мод на сервере старее вашего, поэтому каталог не загружается. Администратору нужно загрузить свежий серверный jar мода и перезапустить сервер.",
         15.0F,
         var3 - 48.0F
      );

      for (int var9 = 0; var9 < var8.size() && var9 < 5; var9++) {
         this.textMid((String)var8.get(var9), var4 + 24.0F, var6 + 70.0F + var9 * 22, 15.0F, -1055018, 0);
      }
   }

   private void drawCatalog(float var1) {
      boolean var2 = !SupplierState.canOrder && SupplierState.catalogKnown;
      float var3 = 132.0F;
      float var4 = this.H - 12.0F - (var2 ? 54 : 0);
      float var5 = 20.0F;
      float var6 = var1 - 24.0F;
      List var7 = this.visible();
      int var8 = var6 - var5 >= 600.0F ? 3 : 2;
      float var9 = 16.0F;
      float var10 = (var6 - var5 - var9 * (var8 - 1)) / var8;
      float var11 = 212.0F;
      int var12 = (var7.size() + var8 - 1) / var8;
      float var13 = Math.max(0.0F, var12 * (var11 + var9) - var9 - (var4 - var3));
      this.gridScroll = Math.max(0.0F, Math.min(var13, this.gridScroll));
      this.wheel(var5, var3, var6 + 14.0F, var4, var3x -> this.gridScroll -= var3x * (var11 + var9) / 2.0F);
      if (!SupplierState.catalogKnown) {
         if (AppsClient.outdated("sup")) {
            this.outdatedNotice((var5 + var6) / 2.0F, var3 + 60.0F, Math.min(var6 - var5 - 20.0F, 560.0F));
         } else {
            this.textMid("загрузка каталога...", (var5 + var6) / 2.0F, var3 + 90.0F, 17.0F, -6056318, 1);
         }
      } else if (var7.isEmpty()) {
         this.textMid(SupplierState.CATALOG.isEmpty() ? "каталог пуст" : "ничего не найдено", (var5 + var6) / 2.0F, var3 + 90.0F, 17.0F, -6056318, 1);
      }

      this.clip(var5, var3, var6 + 16.0F, var4);

      for (int var14 = 0; var14 < var7.size(); var14++) {
         SupplierState.Entry var15 = (SupplierState.Entry)var7.get(var14);
         int var16 = var14 / var8;
         int var17 = var14 % var8;
         float var18 = var5 + var17 * (var10 + var9);
         float var19 = var3 + var16 * (var11 + var9) - this.gridScroll;
         if (!(var19 + var11 < var3) && !(var19 > var4)) {
            this.panel(var18, var19, var18 + var10, var19 + var11, 2, -15265008, -13423838);
            this.drawItem(var15, var18 + var10 / 2.0F - 50.0F, var19 + 8.0F, var18 + var10 / 2.0F + 50.0F, var19 + 108.0F);
            float var20 = 14.0F;
            this.textMid(this.fit(var15.name(), 18.0F, var10 - var20 * 2.0F), var18 + var20, var19 + 122.0F, 18.0F, -1055018, 0);
            if (var15.priceM() > 0) {
               this.pixelArt(PixelIcons.of("trophy"), var18 + var20, var19 + 137.0F, 1.1F, -2516398);
               this.textMid(var15.priceM() + "", var18 + var20 + 24.0F, var19 + 146.0F, 16.0F, -1055018, 0);
            }

            if (var15.priceQ() > 0) {
               float var21 = var15.priceM() > 0 ? var18 + var20 + 24.0F + this.tw(var15.priceM() + "", 16.0F) + 18.0F : var18 + var20;
               this.pixelArt(PixelIcons.of("bullet"), var21, var19 + 137.0F, 1.1F, -2511252);
               this.textMid(FLPVBattleCoins.format(var15.priceQ()), var21 + 22.0F, var19 + 146.0F, 16.0F, -2511252, 0);
            }

            boolean var27 = var15.stock() <= 0;
            String var22 = var27 ? "нет в наличии" : "в наличии " + var15.stock();
            if (var15.priceM() <= 0 && var15.priceQ() <= 0) {
               this.textMid(money(var15.priceD()) + " $", var18 + var20, var19 + 146.0F, 18.0F, -1055018, 0);
            } else {
               this.textMid(money(var15.priceD()) + " $", var18 + var10 - var20, var19 + 146.0F, 18.0F, -1055018, 2);
            }

            if (var15.priceM() <= 0 && var15.priceQ() <= 0) {
               this.textMid(var22, var18 + var10 - var20, var19 + 146.0F, 15.0F, var27 ? -2070182 : -6056318, 2);
            } else {
               this.textMid(var22, var18 + var20, var19 + 122.0F - 104.0F, 14.0F, var27 ? -2070182 : -6056318, 0);
            }

            boolean var23 = SupplierState.canOrder && !var27;
            float var24 = var19 + var11 - 44.0F;
            float var25 = var19 + var11 - 10.0F;
            this.button(
               "В КОРЗИНУ", var18 + 10.0F, var24, var18 + var10 - 10.0F, var25, -15265008, -14015977, var23 ? -1055018 : -8227222, 16.0F, () -> this.add(var15)
            );
            this.mark("add:" + var14, var18 + 8.0F, var24, var18 + var10 - 8.0F, var25);
         }
      }

      this.unclip();
      if (var13 > 0.0F) {
         this.scroller(var6 + 7.0F, var3, var4, var4 - var3, var12 * (var11 + var9) - var9, this.gridScroll / var13);
      }

      if (var2) {
         this.fill(var5, this.H - 12.0F - 42.0F, var6, this.H - 12.0F, -14542060);
         this.fill(var5, this.H - 12.0F - 42.0F, var5 + 4.0F, this.H - 12.0F, -998837);
         float var26 = 16.0F;

         while (var26 > 13.0F && this.tw(SupplierState.reason, var26) > var6 - var5 - 32.0F) {
            var26 -= 0.5F;
         }

         this.textMid(this.fit(SupplierState.reason, var26, var6 - var5 - 32.0F), var5 + 18.0F, this.H - 12.0F - 21.0F, var26, -1055018, 0);
      }
   }

   private void drawCart(float var1) {
      float var2 = this.W - 12.0F;
      float var3 = var1 + 20.0F;
      float var4 = var2 - 20.0F;
      this.panel(var1, 78.0F, var2, this.H - 12.0F, 3);
      int var5 = this.cartItems();
      this.textMid("Корзина", var3, 110.0F, 24.0F, -1055018, 0);
      if (var5 > 0) {
         this.textMid(var5 + " шт.", var4, 110.0F, 18.0F, -6056318, 2);
      }

      int var6 = SupplierState.activeOrders();
      this.choice(var6 > 0 ? "Мои доставки: " + var6 : "Мои доставки", var3, 138.0F, var4, 174.0F, false, 16.0F, () -> this.pop = SupplierApp.Pop.ORDERS);
      this.mark("orders", var3, 138.0F, var4, 174.0F);
      float var7 = 188.0F;
      float var8 = this.H - 12.0F - 196.0F;
      float var9 = 70.0F;
      ArrayList var10 = new ArrayList<>(this.cart.entrySet());
      float var11 = Math.max(0.0F, var10.size() * var9 - (var8 - var7));
      this.cartScroll = Math.max(0.0F, Math.min(var11, this.cartScroll));
      this.wheel(var1, var7, var2, var8, var2x -> this.cartScroll -= var2x * var9 / 2.0F);
      if (var10.isEmpty()) {
         this.textMid("Корзина пуста", (var1 + var2) / 2.0F, var7 + 100.0F, 17.0F, -8227222, 1);
      }

      this.clip(var1, var7, var2, var8);

      for (int var12 = 0; var12 < var10.size(); var12++) {
         Entry var13 = (Entry)var10.get(var12);
         SupplierState.Entry var14 = this.find((String)var13.getKey());
         float var15 = var7 + var12 * var9 - this.cartScroll;
         if (var14 != null && !(var15 + var9 < var7) && !(var15 > var8)) {
            float var16 = var15 + var9 - 6.0F;
            float var17 = (var15 + var16) / 2.0F;
            this.panel(var3 - 6.0F, var15, var4 + 6.0F, var16, 2, -15265008, -13423838);
            this.drawItem(var14, var3, var17 - 26.0F, var3 + 52.0F, var17 + 26.0F);
            this.textMid(this.fit(var14.name(), 16.0F, 178.0F), var3 + 62.0F, var17 - 12.0F, 16.0F, -1055018, 0);
            if (var14.priceM() > 0) {
               this.pixelArt(PixelIcons.of("trophy"), var3 + 62.0F, var17 + 2.0F, 1.0F, -2516398);
               this.textMid(var14.priceM() + "", var3 + 84.0F, var17 + 10.0F, 13.0F, -6056318, 0);
            }

            this.textMid(money(var14.priceD()) + " $", var3 + (var14.priceM() > 0 ? 130 : 62), var17 + 10.0F, 14.0F, -6056318, 0);
            if (var14.priceQ() > 0) {
               this.pixelArt(PixelIcons.of("bullet"), var3 + 62.0F + 128.0F, var17 + 2.0F, 1.0F, -2511252);
               this.textMid(FLPVBattleCoins.format(var14.priceQ()), var3 + 62.0F + 150.0F, var17 + 10.0F, 13.0F, -2511252, 0);
            }

            float var18 = var4 - 118.0F;
            String var19 = var14.id();
            this.button("−", var18, var17 - 15.0F, var18 + 30.0F, var17 + 15.0F, -15265008, -14015977, -1055018, 18.0F, () -> this.remove(var19, 1));
            this.textMid(String.valueOf(var13.getValue()), var18 + 55.0F, var17, 17.0F, -1055018, 1);
            this.button("+", var18 + 80.0F, var17 - 15.0F, var18 + 110.0F, var17 + 15.0F, -15265008, -14015977, -1055018, 18.0F, () -> this.add(var14));
            this.click(var4 - 6.0F, var15 + 6.0F, var4 + 6.0F, var15 + 20.0F, () -> this.remove(var19, 99));
            this.textMid("×", var4, var15 + 13.0F, 16.0F, -8227222, 1);
            this.mark("cart:" + var12 + ":plus", var18 + 80.0F, var17 - 15.0F, var18 + 110.0F, var17 + 15.0F);
         }
      }

      this.unclip();
      float var22 = this.H - 12.0F - 186.0F;
      this.fill(var3 - 6.0F, var22 - 5.0F, var4 + 6.0F, var22 - 4.0F, -13423838);
      this.textMid("Итого", var3, var22 + 22.0F, 21.0F, -1055018, 0);
      long var23 = this.totalD();
      long var24 = this.totalM();
      int var25 = this.totalB();
      boolean var26 = var23 <= SupplierState.dollars && var24 <= SupplierState.materials && var25 <= BattleState.coins;
      this.pixelArt(PixelIcons.of("trophy"), var3, var22 + 46.0F, 1.75F, -2516398);
      this.textMid(money(var24) + " троф.", var3 + 36.0F, var22 + 62.0F, 17.0F, var24 <= SupplierState.materials ? -1055018 : -2070182, 0);
      this.textMid(money(var23) + " $", var4, var22 + 62.0F, 20.0F, var23 <= SupplierState.dollars ? -1055018 : -2070182, 2);
      if (var25 > 0) {
         this.pixelArt(PixelIcons.of("bullet"), var3, var22 + 84.0F, 1.5F, -2511252);
         this.textMid("БОЕВЫЕ ОЧКИ", var3 + 36.0F, var22 + 96.0F, 13.0F, -6056318, 0);
         this.textMid(var25 + " / " + BattleState.coins, var4, var22 + 96.0F, 17.0F, var25 <= BattleState.coins ? -2511252 : -2070182, 2);
      }

      boolean var27 = SupplierState.canOrder && !this.cart.isEmpty() && var26;
      float var20 = this.H - 12.0F - 76.0F;
      float var21 = this.H - 12.0F - 20.0F;
      this.button(
         "ОФОРМИТЬ ДОСТАВКУ",
         var3,
         var20,
         var4,
         var21,
         var27 ? -2307672 : -15265008,
         var27 ? -990520 : -14015977,
         var27 ? -15068147 : -8227222,
         18.0F,
         this::checkout
      );
      this.mark("checkout", var3, var20, var4, var21);
      if (!var26 && !this.cart.isEmpty()) {
         this.textMid(
            this.totalB() > BattleState.coins ? "не хватает боевых очков" : "не хватает средств в казне",
            (var3 + var4) / 2.0F,
            var20 - 14.0F,
            13.0F,
            -2070182,
            1
         );
      }
   }

   private static int BLUE(int var0) {
      return var0 > 0 ? -998837 : -2307672;
   }

   private void drawPopup(float var1) {
      this.absorb(0.0F, 0.0F, this.W, this.H, () -> this.pop = SupplierApp.Pop.NONE);
      float var2 = 122.0F;
      switch (this.pop) {
         case SORT:
            float var6 = var1 - 20.0F - filterWidth(var1) - 14.0F - sortWidth(var1);
            this.dropdown(var6, var2, sortWidth(var1), SORTS, this.sort, var1x -> {
               this.sort = var1x;
               this.gridScroll = 0.0F;
            }, "sort");
            break;
         case FILTER:
            float var3 = var1 - 20.0F - filterWidth(var1);
            String[] var4 = new String[CATS.length];

            for (int var5 = 0; var5 < CATS.length; var5++) {
               var4[var5] = CATS[var5][1];
            }

            this.dropdown(var3, var2, filterWidth(var1), var4, this.cat, var1x -> {
               this.cat = var1x;
               this.gridScroll = 0.0F;
            }, "filter");
            break;
         case ORDERS:
            this.drawOrders();
      }
   }

   private void dropdown(float var1, float var2, float var3, String[] var4, int var5, IntConsumer var6, String var7) {
      float var8 = 40.0F;
      float var9 = var4.length * var8 + 8.0F;
      this.absorb(var1, var2, var1 + var3, var2 + var9, null);
      this.panel(var1, var2, var1 + var3, var2 + var9, 3);

      for (int var10 = 0; var10 < var4.length; var10++) {
         int var11 = var10;
         float var12 = var2 + 4.0F + var10 * var8;
         boolean var13 = this.click(var1 + 4.0F, var12, var1 + var3 - 4.0F, var12 + var8, () -> {
            var6.accept(var11);
            this.pop = SupplierApp.Pop.NONE;
         });
         if (var10 == var5 || var13) {
            this.pixelFill(var1 + 6.0F, var12 + 2.0F, var1 + var3 - 6.0F, var12 + var8 - 2.0F, 2, var10 == var5 ? -12568531 : -14015977);
         }

         this.textMid(var4[var10], var1 + 20.0F, var12 + var8 / 2.0F, 15.0F, -1055018, 0);
         this.mark(var7 + ":" + var10, var1, var12, var1 + var3, var12 + var8);
      }
   }

   private void drawOrders() {
      float var1 = 640.0F;
      float var2 = 460.0F;
      float var3 = (this.W - var1) / 2.0F;
      float var4 = (this.H - var2) / 2.0F;
      this.fill(0.0F, 0.0F, this.W, this.H, -1442840576);
      this.absorb(var3, var4, var3 + var1, var4 + var2, null);
      this.panel(var3, var4, var3 + var1, var4 + var2, 3);
      this.textMid("Мои доставки", var3 + 24.0F, var4 + 34.0F, 22.0F, -1055018, 0);
      float var5 = var4 + 64.0F;
      if (SupplierState.orders.isEmpty()) {
         this.textMid("заказов пока нет", var3 + var1 / 2.0F, var5 + 70.0F, 16.0F, -6056318, 1);
      }

      int var6 = 0;
      long var7 = System.currentTimeMillis();
      ArrayList<SupplierState.OrderInfo> var9 = new ArrayList<>(SupplierState.orders);
      Collections.reverse(var9);

      for (SupplierState.OrderInfo var11 : var9) {
         if (var6 >= 6) {
            break;
         }

         float var12 = var5 + var6 * 56;
         this.panel(var3 + 20.0F, var12, var3 + var1 - 20.0F, var12 + 50.0F, 2, -15265008, -13423838);
         this.textMid("ЗАКАЗ #" + var11.id() + "  ·  " + var11.items() + " предм.", var3 + 36.0F, var12 + 16.0F, 16.0F, -1055018, 0);
         int var14 = -6056318;
         String var15 = var11.state();
         String var13;
         switch (var15) {
            case "PENDING":
               long var17 = Math.max(0L, var11.eta() - (var7 - var11.at()) / 1000L);
               var13 = String.format(Locale.ROOT, "ящик появится через %d:%02d", var17 / 60L, var17 % 60L);
               var14 = -2307672;
               break;
            case "WORLD":
               var13 = "ящик в квадрате " + var11.cell() + ": заберите и везите на завод";
               var14 = -7552913;
               break;
            case "DELIVERED":
               var13 = "доставлен на завод";
               break;
            case "LOST":
               var13 = "потерян";
               var14 = -2070182;
               break;
            default:
               var13 = "отменён";
         }

         this.textMid(this.fit(var13, 13.0F, 360.0F), var3 + 36.0F, var12 + 36.0F, 13.0F, var14, 0);
         if (var11.state().equals("PENDING")) {
            int var19 = var11.id();
            this.button(
               "ОТМЕНИТЬ",
               var3 + var1 - 156.0F,
               var12 + 9.0F,
               var3 + var1 - 32.0F,
               var12 + 41.0F,
               -5752272,
               -5752272,
               -1055018,
               15.0F,
               () -> AppsClient.send("sup", 4, var1x -> var1x.writeInt(var19))
            );
         }

         var6++;
      }

      this.button(
         "ЗАКРЫТЬ",
         var3 + 20.0F,
         var4 + var2 - 54.0F,
         var3 + var1 - 20.0F,
         var4 + var2 - 16.0F,
         -15265008,
         -14015977,
         -1055018,
         15.0F,
         () -> this.pop = SupplierApp.Pop.NONE
      );
   }

   public int testCatalogSize() {
      return SupplierState.CATALOG.size();
   }

   public boolean testCanOrder() {
      return SupplierState.canOrder;
   }

   public String testBuyer() {
      return SupplierState.buyerTitle;
   }

   public int testCartItems() {
      return this.cartItems();
   }

   public int testCartLines() {
      return this.cart.size();
   }

   public String testPopup() {
      return this.pop.name();
   }

   public int testOrders() {
      return SupplierState.orders.size();
   }

   public int testActive() {
      return SupplierState.activeOrders();
   }

   public String testToast() {
      return SupplierState.toast;
   }

   public void testSetSort(int var1) {
      this.sort = var1;
   }

   public void testSetCategory(int var1) {
      this.cat = var1;
   }

   public int testVisibleCount() {
      return this.visible().size();
   }

   private static enum Pop {
      NONE,
      SORT,
      FILTER,
      ORDERS;
   }
}
