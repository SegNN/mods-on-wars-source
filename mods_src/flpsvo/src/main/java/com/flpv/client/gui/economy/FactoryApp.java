package com.flpv.client.gui.economy;

import com.flpv.client.FLPVClientData;
import com.flpv.client.FLPVVehicleCatalog;
import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.gui.work.WorkWindow;
import com.flpv.client.hangar.VehiclePics;
import com.flpv.client.hud.FLPVRecruitPathHud;
import com.flpv.client.kpk.AppHostScreen;
import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.kpk.app.BattleState;
import com.flpv.client.kpk.app.ItemIcons;
import com.flpv.client.kpk.app.MaskShopApp;
import com.flpv.client.ui.FLPVMilUi;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVBattleCoins;
import com.flpv.network.FLPVFactoryOpenS2CPacket;
import com.flpv.network.FLPVFactoryOrderC2SPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.server.FLPVLevels;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import minecrafttransportsimulator.items.instances.ItemVehicle;
import minecrafttransportsimulator.packloading.PackParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public final class FactoryApp extends WorkWindow {
   private static final int BATTLE_COLOR = -2511252;
   private static final String[] CATEGORIES = new String[]{"Всё", "Техника", "Оружие", "Обвесы", "Броня", "Патроны", "Снаряжение", "Добыча"};
   private static final int TROPHY_TAB = 7;
   private static final int TROPHY_CATEGORY = 6;
   private static final String[] SORTS = new String[]{"название", "цена", "трофеи", "сборка"};
   private static final FactoryApp.Sort[] SORT_VALUES = new FactoryApp.Sort[]{
      FactoryApp.Sort.NAME, FactoryApp.Sort.PRICE_D, FactoryApp.Sort.PRICE_M, FactoryApp.Sort.TIME
   };
   private final int npcId;
   private int dollars;
   private int personalMaterials;
   private int factionMaterials;
   private final List<FLPVFactoryOpenS2CPacket.Item> items = new ArrayList<>();
   private final Map<String, FLPVFactoryOpenS2CPacket.Item> byId = new HashMap<>();
   private final Map<String, ItemStack> stacks = new HashMap<>();
   private final Map<String, Integer> cart = new LinkedHashMap<>();
   private final AppWindow.Field search = new AppWindow.Field("Найти", 28);
   private FLPVFactoryOpenS2CPacket.Item priceEdit;
   private final AppWindow.Field priceDollarsField = new AppWindow.Field("$", 9);
   private final AppWindow.Field priceMatsField = new AppWindow.Field("трофеи", 9);
   private int category;
   private FactoryApp.Sort sort = FactoryApp.Sort.NAME;
   private boolean ascending = true;
   private int scroll;
   private String teamLabel = "";
   private int factionCap;
   private boolean payFaction;
   private boolean canPayFaction = true;
   private int poolKind = 1;
   private String poolLabel = "ФРАКЦИИ";
   private long unitDollars;
   private String lastQuery = "";
   String statusText = "";
   boolean statusOk = true;
   private long statusUntil;
   private static final int ARMOUR_TAB = 4;
   private float gridAt;
   private float cartScroll;
   private static final int NONE = -2;
   private static final int NEW = -1;
   private static final int SHUT = -4617602;
   private List<FactoryPresets.Preset> presets = new ArrayList<>();
   private int presetMenu = -2;
   private int presetNaming = -2;
   private int presetOver = -2;
   private float presetMenuX;
   private float presetMenuY;
   private float presetTipX;
   private float presetTipY;
   private boolean presetDrop;
   private final AppWindow.Field presetName = new AppWindow.Field("Название набора", 18);
   private boolean waiting;
   private FactoryPresets.Preset waitingSet;
   private long waitingDollars;
   private long sentAt;
   private String waitingWithout = "";
   private FactoryPresets.Preset boughtSet;
   private long boughtAt;

   public FactoryApp(Runnable var1, FLPVFactoryOpenS2CPacket var2) {
      super(var1);
      this.npcId = var2.npcId();
      this.apply(var2);
   }

   public int npcId() {
      return this.npcId;
   }

   public void apply(FLPVFactoryOpenS2CPacket var1) {
      this.dollars = var1.dollars();
      this.personalMaterials = var1.personalMaterials();
      this.factionMaterials = var1.factionMaterials();
      this.canPayFaction = var1.canPayFaction();
      this.poolKind = var1.poolKind();
      this.poolLabel = var1.poolLabel() != null && !var1.poolLabel().isBlank() ? var1.poolLabel() : "ФРАКЦИИ";
      this.unitDollars = Math.max(0L, var1.poolDollars());
      if (!this.canPayFaction) {
         this.payFaction = false;
      }

      FLPVClientData.dollars = var1.dollars();
      FLPVClientData.materials = var1.personalMaterials();
      if (this.poolKind != 2) {
         FLPVClientData.factionMaterials = var1.factionMaterials();
      }

      this.items.clear();
      this.items.addAll(var1.items());
      this.byId.clear();

      for (FLPVFactoryOpenS2CPacket.Item var3 : this.items) {
         this.byId.putIfAbsent(var3.id(), var3);
      }

      this.cart.keySet().removeIf(var1x -> this.find(var1x) == null);
      List var4 = FactoryPresets.of(FactoryPresets.side());
      if (var4 != this.presets) {
         this.closePresets();
      }

      this.presets = var4;
      this.teamLabel = var1.teamLabel() == null ? "" : var1.teamLabel();
      this.factionCap = var1.factionCap();
   }

   public void onResult(boolean var1, String var2) {
      this.result(var1, var2, this.totalDollars());
      if (var1) {
         this.cart.clear();
      }
   }

   void onAnswer(boolean var1, String var2) {
      FactoryPresets.Preset var3 = this.waitingSet;
      this.waiting = false;
      this.waitingSet = null;
      if (var3 == null) {
         this.onResult(var1, var2);
      } else {
         this.result(var1, (var1 ? "«" + var3.name + "»" + this.waitingWithout + ": " : "Набор «" + var3.name + "» не куплен. ") + var2, this.waitingDollars);
         if (var1) {
            this.boughtSet = var3;
            this.boughtAt = System.currentTimeMillis();
         }

         sound(var1);
      }
   }

   private void say(boolean var1, String var2) {
      this.statusText = var2;
      this.statusOk = var1;
      this.statusUntil = System.currentTimeMillis() + 5000L;
   }

   private void result(boolean var1, String var2, long var3) {
      this.say(var1, var2);
      this.dollars = FLPVClientData.dollars;
      this.personalMaterials = FLPVClientData.materials;
      if (this.poolKind == 2) {
         if (var1 && this.payFaction) {
            this.unitDollars = Math.max(0L, this.unitDollars - var3);
         }
      } else {
         this.factionMaterials = FLPVClientData.factionMaterials;
      }
   }

   private FLPVFactoryOpenS2CPacket.Item find(String var1) {
      return this.byId.get(var1);
   }

   private List<FLPVFactoryOpenS2CPacket.Item> visible() {
      ArrayList var1 = new ArrayList();
      String var2 = this.search.text.trim().toLowerCase(Locale.ROOT);

      for (FLPVFactoryOpenS2CPacket.Item var4 : this.items) {
         if ((this.category <= 0 || var4.category() == tabToCategory(this.category))
            && (this.category != 0 || var4.category() != 6)
            && (var2.isEmpty() || var4.name().toLowerCase(Locale.ROOT).contains(var2))) {
            var1.add(var4);
         }
      }
      Comparator<FLPVFactoryOpenS2CPacket.Item> var5 = switch (this.sort) {
         case PRICE_D -> Comparator.comparingInt(FLPVFactoryOpenS2CPacket.Item::priceDollars);
         case PRICE_M -> Comparator.comparingInt(FLPVFactoryOpenS2CPacket.Item::priceMaterials);
         case TIME -> Comparator.comparingInt(FLPVFactoryOpenS2CPacket.Item::buildSeconds);
         default -> Comparator.comparing(var0 -> var0.name().toLowerCase(Locale.ROOT));
      };
      var1.sort(this.ascending ? var5 : var5.reversed());
      ((List<FLPVFactoryOpenS2CPacket.Item>)var1).sort(Comparator.comparingInt(var0 -> pathTarget(var0) ? 0 : 1));
      return var1;
   }

   private static boolean pathTarget(FLPVFactoryOpenS2CPacket.Item var0) {
      String var1 = FLPVRecruitPathHud.highlightAmmo();
      return !var1.isEmpty() && var0.category() == 3 && var0.id().contains(var1);
   }

   private boolean tabHasPathTarget(int var1) {
      if (var1 != 0 && var1 != 7) {
         for (FLPVFactoryOpenS2CPacket.Item var3 : this.items) {
            if (pathTarget(var3) && var3.category() == tabToCategory(var1)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static int pathPulse() {
      float var0 = 0.5F + 0.5F * (float)Math.abs(Math.sin(System.currentTimeMillis() / 300.0));
      return (int)(96.0F + 159.0F * var0) << 24 | 15778379;
   }

   private static int tabToCategory(int var0) {
      return switch (var0) {
         case 1 -> 0;
         case 2 -> 1;
         case 3 -> 4;
         case 4 -> 2;
         default -> 3;
         case 6 -> 5;
         case 7 -> 6;
      };
   }

   private long totalDollars() {
      long var1 = 0L;

      for (Entry var4 : this.cart.entrySet()) {
         FLPVFactoryOpenS2CPacket.Item var5 = this.find((String)var4.getKey());
         if (var5 != null) {
            var1 += (long)var5.priceDollars() * ((Integer)var4.getValue()).intValue();
         }
      }

      return var1;
   }

   private int totalBattle() {
      int var1 = 0;

      for (Entry var3 : this.cart.entrySet()) {
         FLPVFactoryOpenS2CPacket.Item var4 = this.find((String)var3.getKey());
         if (var4 != null) {
            var1 += FLPVBattleCoins.lineCost(var4.priceQ(), (Integer)var3.getValue());
         }
      }

      return var1;
   }

   private long totalMaterials() {
      long var1 = 0L;

      for (Entry var4 : this.cart.entrySet()) {
         FLPVFactoryOpenS2CPacket.Item var5 = this.find((String)var4.getKey());
         if (var5 != null) {
            var1 += (long)var5.priceMaterials() * ((Integer)var4.getValue()).intValue();
         }
      }

      return var1;
   }

   private int maxBuildSeconds() {
      int var1 = 0;

      for (String var3 : this.cart.keySet()) {
         FLPVFactoryOpenS2CPacket.Item var4 = this.find(var3);
         if (var4 != null) {
            var1 = Math.max(var1, var4.buildSeconds());
         }
      }

      return var1;
   }

   private long poolDollars() {
      return this.poolKind == 2 ? this.unitDollars : FLPVClientData.factionDollars;
   }

   private int poolTrophies() {
      return this.poolKind == 2 ? this.factionMaterials : FLPVClientData.factionMaterials;
   }

   private int trophies() {
      return this.payFaction ? this.poolTrophies() : this.personalMaterials;
   }

   private boolean canOrder() {
      if (this.cart.isEmpty()) {
         return false;
      } else if (this.totalDollars() > (this.payFaction ? this.poolDollars() : this.dollars)) {
         return false;
      } else {
         return this.totalBattle() > BattleState.coins ? false : this.totalMaterials() <= this.trophies();
      }
   }

   private static int maxQty(FLPVFactoryOpenS2CPacket.Item var0) {
      return var0.category() == 0 ? 2 : 16;
   }

   private void addToCart(FLPVFactoryOpenS2CPacket.Item var1, int var2) {
      int var3 = this.cart.getOrDefault(var1.id(), 0);
      int var4 = Mth.clamp(var3 + var2, 0, maxQty(var1));
      if (var4 <= 0) {
         this.cart.remove(var1.id());
      } else {
         this.cart.put(var1.id(), var4);
      }
   }

   private static boolean playerIsBlue() {
      return FLPVClientData.team() != FLPVTeam.RED;
   }

   private void order() {
      ArrayList var1 = new ArrayList();

      for (Entry var3 : this.cart.entrySet()) {
         var1.add(new FLPVFactoryOrderC2SPacket.Line((String)var3.getKey(), (Integer)var3.getValue()));
      }

      this.send(var1, null);
      this.click();
   }

   private void send(List<FLPVFactoryOrderC2SPacket.Line> var1, FactoryPresets.Preset var2) {
      FLPVNetwork.sendToServerSafe(new FLPVFactoryOrderC2SPacket(this.npcId, this.payFaction ? 1 : 0, var1));
      this.waiting = true;
      this.waitingSet = var2;
      this.sentAt = System.currentTimeMillis();
   }

   private boolean busy() {
      long var1 = System.currentTimeMillis() - this.sentAt;
      if (var1 < 1000L) {
         return true;
      } else if (this.waiting && var1 <= 5000L) {
         this.say(false, "Прошлый заказ ещё оформляется.");
         return true;
      } else {
         return false;
      }
   }

   private void tryOrder() {
      if (!this.busy()) {
         if (this.canOrder()) {
            this.order();
         } else {
            this.onResult(false, this.cart.isEmpty() ? "Корзина пуста." : "Не хватает средств для заказа.");
         }
      }
   }

   private void click() {
      FLPVMenusDesign.playClickSound();
   }

   private void sellTrophy(String var1) {
      ArrayList var2 = new ArrayList();
      var2.add(new FLPVFactoryOrderC2SPacket.Line(var1, 1));
      FLPVNetwork.sendToServerSafe(new FLPVFactoryOrderC2SPacket(this.npcId, 2, var2));
      this.sentAt = System.currentTimeMillis();
      this.click();
   }

   private long trophyTotal() {
      long var1 = 0L;

      for (FLPVFactoryOpenS2CPacket.Item var4 : this.items) {
         if (var4.category() == 6) {
            var1 += (long)var4.priceDollars() * var4.count();
         }
      }

      return var1;
   }

   private ItemStack stackOf(FLPVFactoryOpenS2CPacket.Item var1) {
      return this.stacks.computeIfAbsent(var1.id(), var1x -> buildStack(var1));
   }

   private static ItemStack buildStack(FLPVFactoryOpenS2CPacket.Item var0) {
      try {
         if (var0.itemId().startsWith("iv:")) {
            return ivIcon(var0.itemId());
         } else {
            ResourceLocation var1 = ResourceLocation.tryParse(var0.itemId());
            if (var1 == null) {
               return ItemStack.EMPTY;
            } else {
               ItemStack var2 = new ItemStack((ItemLike)BuiltInRegistries.ITEM.get(var1), Math.max(1, Math.min(var0.count(), 64)));
               if (var0.nbt() != null && !var0.nbt().isBlank()) {
                  try {
                     var2.setTag(TagParser.parseTag(var0.nbt()));
                  } catch (Exception var4) {
                  }
               }

               return var2;
            }
         }
      } catch (Throwable var5) {
         return ItemStack.EMPTY;
      }
   }

   private static ItemStack ivIcon(String var0) {
      try {
         String[] var1 = var0.split(":", 4);
         if (var1.length < 3) {
            return ItemStack.EMPTY;
         } else {
            String var2 = var1.length > 3 ? var1[3] : "";
            ItemVehicle var3 = (ItemVehicle)(Object)PackParser.getItem(var1[1], var1[2], var2);
            if (var3 == null && var2.isEmpty()) {
               var3 = (ItemVehicle)(Object)PackParser.getItem(var1[1], var1[2], "default");
            }

            if (var3 == null && var2.equalsIgnoreCase("default")) {
               var3 = (ItemVehicle)(Object)PackParser.getItem(var1[1], var1[2], "");
            }

            return var3 == null ? ItemStack.EMPTY : FLPVVehicleCatalog.iconFor(var3);
         }
      } catch (Throwable var4) {
         return ItemStack.EMPTY;
      }
   }

   private void drawIcon(FLPVFactoryOpenS2CPacket.Item var1, float var2, float var3, float var4, int var5) {
      if (var1.itemId().startsWith("ivf:")) {
         ResourceLocation var6 = VehiclePics.ofItemId(var1.itemId());
         if (var6 != null) {
            this.tex(var6, var2 + 2.0F, var3 + 2.0F, var2 + var4 - 2.0F, var3 + var4 - 2.0F, var5);
            return;
         }
      }

      int var7 = ItemIcons.textureOf(var1.id(), () -> this.stackOf(var1));
      if (var7 != 0) {
         this.texId(var7, var2 + 2.0F, var3 + 2.0F, var2 + var4 - 2.0F, var3 + var4 - 2.0F, var5);
      } else if (ItemIcons.failedOf(var1.id())) {
         this.textMid(
            var1.name().isEmpty() ? "?" : var1.name().substring(0, 1).toUpperCase(Locale.ROOT),
            var2 + var4 / 2.0F,
            var3 + var4 / 2.0F,
            var4 * 0.45F,
            -5003631,
            1
         );
      }
   }

   private static String money(long var0) {
      return num(var0);
   }

   private static String formatTime(int var0) {
      return var0 >= 60 ? var0 / 60 + " мин" + (var0 % 60 == 0 ? "" : " " + var0 % 60 + " с") : var0 + " с";
   }

   private static String shortTime(int var0) {
      return var0 >= 60 ? var0 / 60 + " мин" : var0 + " с";
   }

   @Override
   protected boolean backInApp() {
      if (this.priceEdit != null) {
         this.closePriceEdit();
         return true;
      } else if (this.presetMenu != -2 || this.presetNaming != -2) {
         this.closePresets();
         return true;
      } else if (this.hasFocus(this.search)) {
         this.focus(null);
         return true;
      } else {
         return false;
      }
   }

   @Override
   protected float fieldSize(AppWindow.Field var1) {
      return var1 == this.search ? 15.0F : 17.0F;
   }

   @Override
   protected void update(float var1) {
      super.update(var1);
      this.setModal(this.presetMenu != -2 || this.presetNaming != -2);
      String var2 = this.search.text.trim().toLowerCase(Locale.ROOT);
      if (!var2.equals(this.lastQuery)) {
         this.lastQuery = var2;
         this.scroll = 0;
      }
   }

   @Override
   protected float wantW() {
      return 1320.0F;
   }

   @Override
   protected float wantH() {
      return 740.0F;
   }

   @Override
   protected String title() {
      return "Снабжение";
   }

   @Override
   protected String subtitle() {
      return "завод" + (this.teamLabel.isBlank() ? "" : ", " + calm(this.teamLabel));
   }

   @Override
   protected void headRight(float var1, float var2) {
      float var3 = this.have(var1, var2, money(this.dollars) + " $", "у вас", -998837);
      var3 = this.have(var3 - 26.0F, var2, money(this.personalMaterials) + " из " + money(10000L), "трофеи", -923173);
      if (this.poolKind != 0) {
         this.have(var3 - 26.0F, var2, money(this.poolDollars()) + " $", calm(this.poolLabel).toLowerCase(Locale.ROOT), -923173);
      }
   }

   private float have(float var1, float var2, String var3, String var4, int var5) {
      this.textMid(var3, var1, var2 - 7.0F, 17.0F, var5, 2);
      this.textMid(var4, var1, var2 + 12.0F, 13.0F, -8161174, 2);
      return var1 - Math.max(this.tw(var3, 17.0F), this.tw(var4, 13.0F));
   }

   @Override
   protected void body(float var1, float var2, float var3, float var4) {
      float var5 = var2 + 16.0F;
      float var6 = var4 - 18.0F;
      float var7 = 196.0F;
      float var8 = 286.0F;
      this.sidebar(var1, var5, var1 + var7, var6);
      this.catalog(var1 + var7 + 16.0F, var5, var3 - var8 - 16.0F, var6);
      if (this.category == 7) {
         this.trophies(var3 - var8, var5, var3, var6);
      } else {
         this.orderPanel(var3 - var8, var5, var3, var6);
      }

      this.presetTip();
      if (this.priceEdit != null) {
         this.priceDialog();
      }

      if (this.presetNaming != -2) {
         this.presetDialog();
      } else if (this.presetMenu != -2) {
         this.presetMenuBox();
      }

      this.toast();
   }

   private int countIn(int var1) {
      int var2 = 0;

      for (FLPVFactoryOpenS2CPacket.Item var4 : this.items) {
         if (var1 == 0 ? var4.category() != 6 : var4.category() == tabToCategory(var1)) {
            var2++;
         }
      }

      return var2;
   }

   private static void armourShop() {
      Minecraft var0 = Minecraft.getInstance();
      MaskShopApp.showArmour();
      var0.setScreen(new AppHostScreen(Component.literal("Военторг"), var1 -> new MaskShopApp(() -> var0.setScreen(null))));
   }

   private void sidebar(float var1, float var2, float var3, float var4) {
      float var5 = var2;
      float var6 = 40.0F;

      for (int var7 = 0; var7 < CATEGORIES.length; var7++) {
         int var8 = var7;
         boolean var9 = this.category == var7;
         boolean var10 = var7 == 4;
         int var11 = var10 ? 1 : this.countIn(var7);
         float var12 = this.ease(4100 + var7, this.click(var1, var5, var3, var5 + var6, () -> {
            this.click();
            if (var10) {
               armourShop();
            } else {
               this.category = var8;
               this.scroll = 0;
            }
         }));
         this.fill(var1, var5, var3, var5 + var6, var9 ? -13424358 : mix(-15001837, -13949666, var12));
         if (var9) {
            this.fill(var1, var5, var1 + 3.0F, var5 + var6, -998837);
         }

         this.fill(var1, var5 + var6, var3, var5 + var6 + 1.0F, -14278631);
         this.textMid(CATEGORIES[var7], var1 + 16.0F, var5 + var6 / 2.0F, 16.5F, var9 ? -923173 : (var11 == 0 ? -8161174 : mix(-5003631, -923173, var12)), 0);
         if (this.tabHasPathTarget(var7) && !var9) {
            this.outline(var1, var5, var3, var5 + var6, 2.0F, pathPulse());
            this.textMid("сюда", var3 - 12.0F, var5 + var6 / 2.0F, 14.0F, -998837, 2);
         } else {
            this.textMid(var10 ? "военторг" : String.valueOf(var11), var3 - 12.0F, var5 + var6 / 2.0F, var10 ? 13.0F : 14.5F, var9 ? -998837 : -8161174, 2);
         }

         this.mark("tab:" + var7, var1, var5, var3, var5 + var6);
         var5 += var6 + 1.0F;
      }

      this.btn("Ремонт промзоны", var1, var4 - 40.0F, var3, var4, 1, 15.0F, "repair", () -> AppsClient.send("irep", 1, var1x -> var1x.writeInt(this.npcId)));
      String var13 = FLPVLevels.getRankNameForIndex(FLPVLevels.getRankIndex(FLPVClientData.clientRankXp));
      this.textMid("Ваше звание", var1, var4 - 82.0F, 13.0F, -8161174, 0);
      this.textMid(this.fit(var13, 16.0F, var3 - var1), var1, var4 - 62.0F, 16.0F, -923173, 0);
   }

   private void catalog(float var1, float var2, float var3, float var4) {
      List var5 = this.visible();
      float var6 = var2 + 16.0F;
      float var7 = var3 - Math.min(230.0F, (var3 - var1) * 0.34F);
      float var8 = var1;
      if (var7 - var1 > 380.0F) {
         this.textMid("Сначала", var1, var6, 14.0F, -8161174, 0);
         var8 = var1 + (this.tw("Сначала", 14.0F) + 12.0F);
      }

      for (int var9 = 0; var9 < SORTS.length; var9++) {
         int var10 = var9;
         boolean var11 = this.sort == SORT_VALUES[var9];
         float var12 = this.tw(SORTS[var9], 14.5F) + (var11 ? 18 : 0);
         if (var8 + var12 > var7 - 14.0F) {
            break;
         }

         boolean var13 = this.click(var8 - 5.0F, var2, var8 + var12 + 5.0F, var2 + 32.0F, () -> {
            if (this.sort == SORT_VALUES[var10]) {
               this.ascending = !this.ascending;
            } else {
               this.sort = SORT_VALUES[var10];
               this.ascending = true;
            }

            this.click();
         });
         this.textMid(SORTS[var9], var8, var6, 14.5F, var11 ? -998837 : (var13 ? -923173 : -5003631), 0);
         if (var11) {
            float var14 = var8 + var12 - 5.0F;
            if (this.ascending) {
               this.triangle(var14 - 5.0F, var6 + 3.0F, var14 + 5.0F, var6 + 3.0F, var14, var6 - 4.0F, -998837);
            } else {
               this.triangle(var14 - 5.0F, var6 - 3.0F, var14 + 5.0F, var6 - 3.0F, var14, var6 + 4.0F, -998837);
            }
         }

         this.mark("sort:" + var9, var8 - 5.0F, var2, var8 + var12 + 5.0F, var2 + 32.0F);
         var8 += var12 + 20.0F;
      }

      this.field(this.search, var7, var2, var3, var2 + 32.0F, 15.0F, -923173, -8161174, -15791094, -12963544, -998837);
      this.mark("search", var7, var2, var3, var2 + 32.0F);
      this.presetOver = -2;
      this.grid(var5, var1, this.category == 7 ? var2 + 44.0F : this.presetRow(var1, var2 + 44.0F, var3 - 12.0F), var3, var4);
   }

   private void grid(List<FLPVFactoryOpenS2CPacket.Item> var1, float var2, float var3, float var4, float var5) {
      float var6 = 12.0F;
      float var7 = var4 - var2 - 12.0F;
      int var8 = Math.max(2, (int)((var7 + var6) / (168.0F + var6)));
      float var9 = (var7 - (var8 - 1) * var6) / var8;
      float var10 = 206.0F;
      float var11 = var10 + var6;
      int var12 = (var1.size() + var8 - 1) / var8;
      int var13 = Math.max(1, (int)((var5 - var3 + var6) / var11));
      int var14 = Math.max(0, var12 - var13);
      this.scroll = Mth.clamp(this.scroll, 0, var14);
      if (var1.isEmpty()) {
         this.textMid(
            this.category == 7 ? "Добычи нет" : (this.items.isEmpty() ? "Каталог пуст" : "Ничего не найдено"),
            (var2 + var4) / 2.0F,
            (var3 + var5) / 2.0F - 12.0F,
            19.0F,
            -5003631,
            1
         );
         if (this.category == 7) {
            this.textMid("Сюда сдают оружие и броню другой стороны", (var2 + var4) / 2.0F, (var3 + var5) / 2.0F + 14.0F, 15.0F, -8161174, 1);
         }
      }

      this.wheel(var2, var3, var4, var5, var2x -> this.scroll = Mth.clamp(this.scroll - var2x, 0, var14));
      float var15 = var12 * var11 - var6;
      float var16 = var5 - var3;
      float var17 = Math.min(this.scroll * var11, Math.max(0.0F, var15 - var16));
      this.gridAt = Math.abs(var17 - this.gridAt) < 0.5F ? var17 : this.gridAt + (var17 - this.gridAt) * Math.min(1.0F, this.dt * 16.0F);
      this.clip(var2, var3, var4 - 10.0F, var5);

      for (int var18 = 0; var18 < var1.size(); var18++) {
         float var19 = var2 + var18 % var8 * (var9 + var6);
         float var20 = var3 + var18 / var8 * var11 - this.gridAt;
         if (!(var20 > var5) && !(var20 + var10 < var3)) {
            this.card((FLPVFactoryOpenS2CPacket.Item)var1.get(var18), var18 - this.scroll * var8, var19, var20, var19 + var9, var20 + var10);
         }
      }

      this.unclip();
      if (var15 > var16) {
         this.fill(var4 - 4.0F, var3, var4, var5, -13752545);
         float var21 = Math.max(24.0F, var16 * var16 / var15);
         float var22 = var3 + (var16 - var21) * this.gridAt / (var15 - var16);
         this.fill(var4 - 4.0F, var22, var4, var22 + var21, -10793409);
      }
   }

   private boolean affordOneMore(FLPVFactoryOpenS2CPacket.Item var1) {
      int var2 = this.cart.getOrDefault(var1.id(), 0);
      long var3 = this.payFaction ? this.poolDollars() : this.dollars;
      long var5 = this.trophies();
      int var7 = this.totalBattle() - FLPVBattleCoins.lineCost(var1.priceQ(), var2) + FLPVBattleCoins.lineCost(var1.priceQ(), var2 + 1);
      return this.totalDollars() + var1.priceDollars() <= var3 && this.totalMaterials() + var1.priceMaterials() <= var5 && var7 <= BattleState.coins;
   }

   private void take(FLPVFactoryOpenS2CPacket.Item var1, int var2) {
      String var3 = var1.rankNote() == null ? "" : var1.rankNote();
      if (!var3.isBlank()) {
         this.onResult(false, var3.startsWith("#") ? "Закрыто: " + var3.substring(1) : "«" + var1.name() + "» — со звания " + var3 + ".");
      } else if (!this.cart.containsKey(var1.id()) && !this.affordOneMore(var1)) {
         this.onResult(false, "Не хватает средств на «" + var1.name() + "» (" + (this.payFaction ? "казна " + this.poolLabel : "личные") + ").");
      } else {
         this.addToCart(var1, var2);
         this.click();
      }
   }

   private void card(FLPVFactoryOpenS2CPacket.Item var1, int var2, float var3, float var4, float var5, float var6) {
      boolean var7 = var1.category() == 6;
      String var8 = var1.rankNote() == null ? "" : var1.rankNote();
      boolean var9 = var8.startsWith("#");
      boolean var10 = !var7 && !var8.isBlank();
      int var11 = this.cart.getOrDefault(var1.id(), 0);
      boolean var12 = !var7 && var11 == 0 && pathTarget(var1);
      boolean var13 = var7
         ? this.click(var3, var4, var5, var6, () -> this.sellTrophy(var1.id()))
         : this.click(var3, var4, var5, var6, () -> this.take(var1, hasShiftDown() ? 5 : 1), () -> {
            this.addToCart(var1, -1);
            this.click();
         });
      float var14 = this.ease(var1.id().hashCode(), var13 && !var10);
      this.card(var3, var4, var5, var6, var11 > 0, var14);
      if (var12) {
         this.outline(var3, var4, var5, var6, 2.0F, pathPulse());
      }

      float var15 = 12.0F;
      float var16 = 92.0F;
      float var17 = var4 + 8.0F + var16;
      if (var1.itemId().startsWith("ivf:")) {
         ResourceLocation var18 = VehiclePics.side(var1.itemId().substring(4));
         if (var18 != null) {
            this.picture(var18, var3 + 4.0F, var4 + 10.0F, var5 - 4.0F, var17, 2.6666667F, var10 ? -10332084 : -1);
         } else {
            this.drawIcon(var1, (var3 + var5) / 2.0F - var16 / 2.0F, var4 + 8.0F, var16, var10 ? -10332084 : -1);
         }
      } else {
         this.drawIcon(var1, (var3 + var5) / 2.0F - var16 / 2.0F, var4 + 8.0F - var14 * 2.0F, var16, var10 ? -10332084 : -1);
      }

      if (!var7) {
         this.textMid(shortTime(var1.buildSeconds()), var3 + var15, var4 + 16.0F, 12.5F, -8161174, 0);
      }

      if (var1.count() > 1) {
         this.textMid("×" + var1.count(), var5 - var15, var17 - 6.0F, 14.0F, -5003631, 2);
      }

      if (var12) {
         this.textMid("задание", var5 - var15, var4 + 16.0F, 13.0F, -998837, 2);
      }

      this.textMid(this.fit(var1.name(), 15.5F, var5 - var3 - 2.0F * var15), var3 + var15, var17 + 16.0F, 15.5F, var10 ? -8161174 : -923173, 0);
      if (var7) {
         this.textMid("по " + money(var1.priceDollars()) + " $ за штуку", var3 + var15, var17 + 38.0F, 14.0F, -5003631, 0);
      } else {
         this.priceLine(var1, var3 + var15, var17 + 38.0F, var5 - var15, var10);
      }

      float var24 = var3 + var15;
      float var19 = var6 - 42.0F;
      float var20 = var5 - var15;
      float var21 = var6 - 10.0F;
      if (var7) {
         this.btn(
            "Сдать за " + money((long)var1.priceDollars() * var1.count()) + " $",
            var24,
            var19,
            var20,
            var21,
            var13 ? 0 : 1,
            14.5F,
            null,
            () -> this.sellTrophy(var1.id())
         );
      } else if (var10) {
         this.fill(var24, var19, var20, var21, -15067886);
         this.pixelArt(PixelIcons.of("lock"), var24 + 8.0F, (var19 + var21) / 2.0F - 6.0F, 0.75F, -8161174);
         this.textMid(
            this.fit(var9 ? var8.substring(1) : "со звания " + var8, 13.5F, var20 - var24 - 34.0F), var24 + 28.0F, (var19 + var21) / 2.0F, 13.5F, -4617602, 0
         );
      } else if (var11 > 0) {
         float var22 = 34.0F;
         boolean var23 = var11 < maxQty(var1) && this.affordOneMore(var1);
         this.btn("-", var24, var19, var24 + var22, var21, 1, 20.0F, "cart-:" + var1.id(), () -> this.addToCart(var1, -1));
         this.btn("+", var20 - var22, var19, var20, var21, var23 ? 1 : 3, 20.0F, "cart+:" + var1.id(), () -> this.addToCart(var1, 1));
         this.textMid(String.valueOf(var11), (var24 + var20) / 2.0F, (var19 + var21) / 2.0F, 20.0F, -998837, 1);
      } else if (!this.affordOneMore(var1)) {
         this.fill(var24, var19, var20, var21, -14740206);
         this.textMid("Не хватает средств", (var24 + var20) / 2.0F, (var19 + var21) / 2.0F, 13.5F, -2070182, 1);
      } else {
         this.btn("Взять", var24, var19, var20, var21, var13 ? 0 : 1, 16.0F, null, () -> this.take(var1, hasShiftDown() ? 5 : 1));
      }

      if (operator() && !var7) {
         this.btn(
            "цена",
            var5 - 52.0F,
            var4 + (var12 ? 28 : 6),
            var5 - 6.0F,
            var4 + (var12 ? 50 : 28),
            1,
            12.5F,
            "price:" + var1.id(),
            () -> this.openPriceEdit(var1)
         );
      }

      this.mark("row:" + var1.id(), var3, var4, var5, var6);
      this.mark("rowi:" + var2, var3, var4, var5, var6);
   }

   private void priceLine(FLPVFactoryOpenS2CPacket.Item var1, float var2, float var3, float var4, boolean var5) {
      String var6 = money(var1.priceDollars()) + " $";
      this.textMid(var6, var2, var3, 18.0F, var5 ? -8161174 : -998837, 0);
      var2 += this.tw(var6, 18.0F) + 12.0F;
      if (var1.priceMaterials() > 0) {
         this.pixelArt(PixelIcons.of("trophy"), var2, var3 - 7.0F, 0.875F, var5 ? -8161174 : -5003631);
         String var7 = money(var1.priceMaterials());
         this.textMid(var7, var2 + 17.0F, var3, 15.0F, var5 ? -8161174 : -5003631, 0);
         var2 += 17.0F + this.tw(var7, 15.0F) + 10.0F;
      }

      if (var1.priceQ() > 0) {
         String var9 = FLPVBattleCoins.format(var1.priceQ());
         if (var2 + 17.0F + this.tw(var9, 15.0F) > var4) {
            return;
         }

         this.pixelArt(PixelIcons.of("bullet"), var2, var3 - 7.0F, 0.875F, var5 ? -8161174 : -2511252);
         this.textMid(var9, var2 + 17.0F, var3, 15.0F, var5 ? -8161174 : -2511252, 0);
      }
   }

   private void orderPanel(float var1, float var2, float var3, float var4) {
      this.fill(var1, var2, var3, var4, -15791094);
      this.outline(var1, var2, var3, var4, 1.0F, -12963544);
      float var5 = 16.0F;
      this.textMid("Заказ", var1 + var5, var2 + 24.0F, 20.0F, -923173, 0);
      if (!this.cart.isEmpty()) {
         boolean var6 = this.click(var3 - var5 - this.tw("очистить", 14.0F) - 6.0F, var2 + 10.0F, var3 - 8.0F, var2 + 38.0F, () -> {
            this.cart.clear();
            this.click();
         });
         this.textMid("очистить", var3 - var5, var2 + 24.0F, 14.0F, var6 ? -2070182 : -8161174, 2);
      }

      this.mark("clear", var3 - var5 - this.tw("очистить", 14.0F) - 6.0F, var2 + 10.0F, var3 - 8.0F, var2 + 38.0F);
      this.rule(var1 + var5, var2 + 46.0F, var3 - var5);
      float var25 = var4 - (this.poolKind == 0 ? 176 : 214);
      float var7 = var2 + 52.0F;
      float var8 = 46.0F;
      if (this.cart.isEmpty()) {
         float var9 = (var7 + var25) / 2.0F;
         this.pixelArt(FLPVMilUi.ICON_CRATE, (var1 + var3) / 2.0F - 18.0F, var9 - 50.0F, 4.0F, -12766166);
         this.textMid("Пока пусто", (var1 + var3) / 2.0F, var9 + 6.0F, 17.0F, -5003631, 1);
         this.textMid("Shift — сразу по пять, ПКМ — убрать", (var1 + var3) / 2.0F, var9 + 28.0F, 13.0F, -8161174, 1);
      }

      float var26 = this.cart.size() * var8;
      float var10 = var25 - var7;
      this.cartScroll = Math.max(0.0F, Math.min(this.cartScroll, Math.max(0.0F, var26 - var10)));
      this.wheel(var1, var7, var3, var25, var2x -> this.cartScroll -= var2x * var8);
      this.clip(var1 + 1.0F, var7, var3 - 1.0F, var25);
      float var11 = var7 - this.cartScroll;

      for (Entry var13 : new ArrayList<>(this.cart.entrySet())) {
         FLPVFactoryOpenS2CPacket.Item var14 = this.find((String)var13.getKey());
         if (var14 != null) {
            if (var11 < var25 && var11 + var8 > var7) {
               this.drawIcon(var14, var1 + 10.0F, var11 + 4.0F, 38.0F, -1);
               float var15 = var3 - var5 - 24.0F;
               this.textMid(this.fit(var14.name(), 14.5F, var15 - 30.0F - var1 - 56.0F), var1 + 54.0F, var11 + 15.0F, 14.5F, -923173, 0);
               this.textMid(money((long)var14.priceDollars() * ((Integer)var13.getValue()).intValue()) + " $", var1 + 54.0F, var11 + 33.0F, 14.0F, -5003631, 0);
               this.textMid("×" + var13.getValue(), var15 - 4.0F, var11 + var8 / 2.0F, 16.0F, -998837, 2);
               boolean var16 = this.click(var15, var11 + 9.0F, var15 + 28.0F, var11 + var8 - 9.0F, () -> {
                  this.cart.remove(var14.id());
                  this.click();
               });
               float var17 = var15 + 14.0F;
               float var18 = var11 + var8 / 2.0F;
               float var19 = 5.0F;
               this.line(var17 - var19, var18 - var19, var17 + var19, var18 + var19, 1.8F, var16 ? -2070182 : -8161174);
               this.line(var17 - var19, var18 + var19, var17 + var19, var18 - var19, 1.8F, var16 ? -2070182 : -8161174);
               this.fill(var1 + var5, var11 + var8 - 1.0F, var3 - var5, var11 + var8, -14541545);
            }

            var11 += var8;
         }
      }

      this.unclip();
      long var27 = this.totalDollars();
      long var28 = this.totalMaterials();
      int var29 = this.totalBattle();
      long var30 = this.payFaction ? this.poolDollars() : this.dollars;
      long var31 = this.trophies();
      this.rule(var1 + var5, var25, var3 - var5);
      float var21 = var25 + 24.0F;
      this.textMid("Итого", var1 + var5, var21, 15.0F, -5003631, 0);
      this.textMid(money(var27) + " $", var3 - var5, var21, 25.0F, var27 > var30 ? -2070182 : -998837, 2);
      var21 += 28.0F;
      this.textMid(this.cart.isEmpty() ? "" : "Сборка " + formatTime(this.maxBuildSeconds()), var1 + var5, var21, 14.0F, -8161174, 0);
      float var22 = var3 - var5;
      if (var29 > 0) {
         String var23 = FLPVBattleCoins.format(var29);
         this.textMid(var23, var22, var21, 15.0F, var29 > BattleState.coins ? -2070182 : -2511252, 2);
         this.pixelArt(PixelIcons.of("bullet"), var22 - this.tw(var23, 15.0F) - 17.0F, var21 - 7.0F, 0.875F, -2511252);
         var22 -= this.tw(var23, 15.0F) + 30.0F;
      }

      if (var28 > 0L) {
         String var33 = money(var28);
         this.textMid(var33, var22, var21, 15.0F, var28 > var31 ? -2070182 : -923173, 2);
         this.pixelArt(PixelIcons.of("trophy"), var22 - this.tw(var33, 15.0F) - 17.0F, var21 - 7.0F, 0.875F, -5003631);
      }

      float var34 = var25 + 72.0F;
      if (this.poolKind == 0) {
         this.paySource("Личные", this.dollars, this.personalMaterials, false, true, var1 + var5, var34, var3 - var5, var34 + 40.0F);
         this.mark("pay:personal", var1 + var5, var34, var3 - var5, var34 + 40.0F);
      } else {
         this.paySource("Свои", this.dollars, this.personalMaterials, false, !this.payFaction, var1 + var5, var34, var3 - var5, var34 + 36.0F);
         this.paySource(
            this.poolLabel.startsWith("ПОДРАЗДЕЛЕНИЯ ") ? "Казна " + this.poolLabel.substring(14) : (this.poolLabel.startsWith("ЧВК") ? "Казна ЧВК" : "Казна"),
            this.poolDollars(),
            this.poolTrophies(),
            true,
            this.payFaction,
            var1 + var5,
            var34 + 41.0F,
            var3 - var5,
            var34 + 77.0F
         );
         this.mark("pay:personal", var1 + var5, var34, var3 - var5, var34 + 36.0F);
         this.mark("pay:faction", var1 + var5, var34 + 41.0F, var3 - var5, var34 + 77.0F);
      }

      boolean var24 = this.canOrder();
      this.btn("В набор", var1 + var5, var4 - 54.0F, var1 + var5 + 92.0F, var4 - 14.0F, this.cart.isEmpty() ? 3 : 1, 15.0F, "preset:save", this::presetFromCart);
      this.btn("Заказать", var1 + var5 + 100.0F, var4 - 54.0F, var3 - var5, var4 - 14.0F, var24 ? 0 : 1, 18.0F, "order", this::tryOrder);
   }

   private void paySource(String var1, long var2, int var4, boolean var5, boolean var6, float var7, float var8, float var9, float var10) {
      boolean var11 = var5 && !this.canPayFaction;
      boolean var12 = !var11 && this.click(var7, var8, var9, var10, () -> {
         this.payFaction = var5;
         this.click();
      });
      float var13 = (var8 + var10) / 2.0F;
      this.fill(var7, var8, var9, var10, var6 ? -13424358 : (var12 ? -13949666 : -14475752));
      this.outline(var7, var8, var9, var10, 1.0F, var6 ? -998837 : -12963544);
      this.ring(var7 + 18.0F, var13, 6.0F, 1.5F, var6 ? -998837 : -8161174);
      if (var6) {
         this.circle(var7 + 18.0F, var13, 3.0F, -998837);
      }

      String var14 = var11 ? "только командир" : money(var2) + " $";
      this.textMid(var14, var9 - 12.0F, var13, 14.5F, var11 ? -8161174 : (var6 ? -923173 : -5003631), 2);
      float var15 = var9 - 12.0F - this.tw(var14, 14.5F);
      if (!var11) {
         String var16 = money(var4);
         this.textMid(var16, var15 - 12.0F, var13, 14.5F, var6 ? -923173 : -5003631, 2);
         var15 -= 12.0F + this.tw(var16, 14.5F) + 16.0F;
         this.pixelArt(PixelIcons.of("trophy"), var15, var13 - 6.0F, 0.75F, var6 ? -5003631 : -8161174);
      }

      this.textMid(this.fit(var1, 14.5F, var15 - 10.0F - var7 - 34.0F), var7 + 34.0F, var13, 14.5F, var11 ? -8161174 : (var6 ? -923173 : -5003631), 0);
   }

   private void trophies(float var1, float var2, float var3, float var4) {
      this.fill(var1, var2, var3, var4, -15791094);
      this.outline(var1, var2, var3, var4, 1.0F, -12963544);
      float var5 = 16.0F;
      long var6 = this.trophyTotal();
      this.textMid("Сдача добычи", var1 + var5, var2 + 24.0F, 20.0F, -923173, 0);
      this.rule(var1 + var5, var2 + 46.0F, var3 - var5);
      this.words(
         "Оружие и броня другой стороны из вашего инвентаря. Завод платит 30 % их цены, деньги приходят сразу.",
         var1 + var5,
         var2 + 60.0F,
         15.0F,
         var3 - var1 - 2.0F * var5,
         21.0F,
         8,
         -5003631
      );
      this.rule(var1 + var5, var4 - 116.0F, var3 - var5);
      this.textMid("Всё вместе", var1 + var5, var4 - 90.0F, 15.0F, -5003631, 0);
      this.textMid(money(var6) + " $", var3 - var5, var4 - 90.0F, 25.0F, var6 > 0L ? -998837 : -8161174, 2);
      this.btn("Сдать всё", var1 + var5, var4 - 54.0F, var3 - var5, var4 - 14.0F, var6 > 0L ? 0 : 3, 18.0F, "trophy:all", () -> this.sellTrophy("trophy:all"));
   }

   private static boolean operator() {
      LocalPlayer var0 = Minecraft.getInstance().player;
      return var0 != null && var0.hasPermissions(2);
   }

   private void openPriceEdit(FLPVFactoryOpenS2CPacket.Item var1) {
      this.priceEdit = var1;
      this.priceDollarsField.numeric = this.priceMatsField.numeric = true;
      this.priceDollarsField.set(String.valueOf(var1.priceDollars()));
      this.priceMatsField.set(String.valueOf(var1.priceMaterials()));
      this.priceDollarsField.onEnter = this.priceMatsField.onEnter = this::savePrice;
      this.focus(this.priceDollarsField);
      this.click();
   }

   private static int parsePrice(String var0) {
      try {
         String var1 = var0.replace(" ", "").trim();
         return var1.isEmpty() ? -1 : Math.max(0, Math.min(10000000, Integer.parseInt(var1)));
      } catch (NumberFormatException var2) {
         return -1;
      }
   }

   private void savePrice() {
      FLPVFactoryOpenS2CPacket.Item var1 = this.priceEdit;
      if (var1 != null) {
         int var2 = parsePrice(this.priceDollarsField.text);
         int var3 = parsePrice(this.priceMatsField.text);
         if (var2 < 0 && var3 < 0) {
            this.onResult(false, "Впишите число.");
         } else {
            AppsClient.send("fprice", 1, var4 -> {
               var4.writeInt(this.npcId);
               var4.writeUtf(var1.id(), 128);
               var4.writeVarInt(var2 + 1);
               var4.writeVarInt(var3 + 1);
            });
            this.onResult(true, "Цена «" + var1.name() + "»: " + (var2 >= 0 ? money(var2) + " $" : "") + (var3 >= 0 ? "  " + money(var3) + " троф." : ""));
            this.closePriceEdit();
         }
      }
   }

   private void resetPrice() {
      FLPVFactoryOpenS2CPacket.Item var1 = this.priceEdit;
      if (var1 != null) {
         AppsClient.send("fprice", 2, var2 -> {
            var2.writeInt(this.npcId);
            var2.writeUtf(var1.id(), 128);
         });
         this.onResult(true, "Цена «" + var1.name() + "» снова по прайсу.");
         this.closePriceEdit();
      }
   }

   private void closePriceEdit() {
      this.priceEdit = null;
      this.focus(null);
   }

   private void priceDialog() {
      this.absorb(0.0F, 0.0F, this.W, this.H, this::closePriceEdit);
      this.fill(0.0F, 0.0F, this.W, this.H, -1728053248);
      float var1 = 520.0F;
      float var2 = 262.0F;
      float var3 = this.W / 2.0F - var1 / 2.0F;
      float var4 = this.H / 2.0F - var2 / 2.0F;
      float var5 = var3 + var1;
      float var6 = var4 + var2;
      float var7 = var3 + var1 / 2.0F;
      this.absorb(var3, var4, var5, var6, null);
      this.fill(var3, var4, var5, var6, -15001837);
      this.outline(var3, var4, var5, var6, 2.0F, -998837);
      this.textMid(this.fit(this.priceEdit.name(), 21.0F, var1 - 40.0F), var3 + 20.0F, var4 + 30.0F, 21.0F, -923173, 0);
      this.textMid("Цена позиции, меняет оператор", var3 + 20.0F, var4 + 56.0F, 14.0F, -5003631, 0);
      this.textMid("Доллары", var3 + 20.0F, var4 + 86.0F, 14.0F, -5003631, 0);
      this.textMid("Трофеи", var7 + 6.0F, var4 + 86.0F, 14.0F, -5003631, 0);
      this.field(this.priceDollarsField, var3 + 20.0F, var4 + 98.0F, var7 - 6.0F, var4 + 138.0F, 17.0F, -998837, -8161174, -15791094, -12963544, -998837);
      this.mark("price:dollars", var3 + 20.0F, var4 + 98.0F, var7 - 6.0F, var4 + 138.0F);
      this.field(this.priceMatsField, var7 + 6.0F, var4 + 98.0F, var5 - 20.0F, var4 + 138.0F, 17.0F, -923173, -8161174, -15791094, -12963544, -998837);
      this.mark("price:mats", var7 + 6.0F, var4 + 98.0F, var5 - 20.0F, var4 + 138.0F);
      this.textMid("Цена одна для всех покупателей. Пустое поле не меняет цену.", var3 + 20.0F, var4 + 160.0F, 14.0F, -8161174, 0);
      float var8 = var6 - 62.0F;
      float var9 = var6 - 22.0F;
      float var10 = (var1 - 40.0F - 20.0F) / 3.0F;
      this.btn("Сохранить", var3 + 20.0F, var8, var3 + 20.0F + var10, var9, 0, 16.0F, "price:save", this::savePrice);
      this.btn("По прайсу", var3 + 30.0F + var10, var8, var3 + 30.0F + 2.0F * var10, var9, 1, 16.0F, "price:reset", this::resetPrice);
      this.btn("Отмена", var5 - 20.0F - var10, var8, var5 - 20.0F, var9, 1, 16.0F, "price:cancel", this::closePriceEdit);
   }

   private void toast() {
      if (!this.statusText.isEmpty() && System.currentTimeMillis() < this.statusUntil) {
         float var1 = Math.min(this.W - 80.0F, this.tw(this.statusText, 16.0F) + 56.0F);
         float var2 = this.W / 2.0F - var1 / 2.0F;
         float var3 = this.y1 - 74.0F;
         this.fill(var2, var3, var2 + var1, var3 + 44.0F, this.statusOk ? -266458599 : -265414636);
         this.outline(var2, var3, var2 + var1, var3 + 44.0F, 1.5F, this.statusOk ? -7552913 : -2070182);
         this.textMid(this.fit(this.statusText, 16.0F, var1 - 30.0F), this.W / 2.0F, var3 + 22.0F, 16.0F, -923173, 1);
      }
   }

   private static boolean closed(FLPVFactoryOpenS2CPacket.Item var0) {
      return var0.rankNote() != null && !var0.rankNote().isBlank();
   }

   private FactoryApp.Basket basket(FactoryPresets.Preset var1) {
      FactoryApp.Basket var2 = new FactoryApp.Basket();
      long var3 = this.payFaction ? this.poolDollars() : this.dollars;

      for (Entry var6 : var1.lines.entrySet()) {
         FLPVFactoryOpenS2CPacket.Item var7 = this.find((String)var6.getKey());
         if (var7 != null && var7.category() != 6) {
            int var8 = Mth.clamp((Integer)var6.getValue(), 1, maxQty(var7));
            var2.lines.add(Map.entry(var7, var8));
            var2.dollars = var2.dollars + (long)var7.priceDollars() * var8;
            var2.trophies = var2.trophies + (long)var7.priceMaterials() * var8;
            var2.battle = var2.battle + FLPVBattleCoins.lineCost(var7.priceQ(), var8);
            if (var2.shut == null && closed(var7)) {
               var2.shut = var7;
            }

            if (var2.poor == null && (var2.dollars > var3 || var2.trophies > this.trophies() || var2.battle > BattleState.coins)) {
               var2.poor = var7;
            }
         } else {
            var2.gone.add(var1.title((String)var6.getKey()));
         }
      }

      return var2;
   }

   private String trouble(FactoryApp.Basket var1) {
      if (var1.lines.isEmpty()) {
         return "Его товаров нет в продаже.";
      } else if (var1.shut != null) {
         String var7 = var1.shut.rankNote();
         return var7.startsWith("#")
            ? "Закрыто «" + var1.shut.name() + "»: " + var7.substring(1) + "."
            : "«" + var1.shut.name() + "» продают со звания " + var7 + ".";
      } else if (var1.poor == null) {
         return "";
      } else {
         long var2 = var1.dollars - (this.payFaction ? this.poolDollars() : this.dollars);
         long var4 = var1.trophies - this.trophies();
         String var6 = var2 > 0L
            ? money(var2) + " $" + (this.payFaction ? " в казне" : "")
            : (
               var4 > 0L
                  ? money(var4) + (var4 % 10L == 1L && var4 % 100L != 11L ? " трофея" : " трофеев") + (this.payFaction ? " в казне" : "")
                  : var1.battle - BattleState.coins + " БО"
            );
         return "Не хватает " + var6 + ", первой не проходит «" + var1.poor.name() + "».";
      }
   }

   private static String without(FactoryApp.Basket var0) {
      return var0.gone.isEmpty()
         ? ""
         : " без «" + var0.gone.get(0) + "»" + (var0.gone.size() > 1 ? " и ещё " + (var0.gone.size() - 1) : "") + " (нет в продаже)";
   }

   private static String positions(int var0) {
      int var1 = var0 % 10;
      int var2 = var0 % 100;
      return var0 + (var1 != 0 && var1 <= 4 && (var2 <= 10 || var2 >= 20) ? (var1 == 1 ? " позиция" : " позиции") : " позиций");
   }

   private static void sound(boolean var0) {
      Minecraft.getInstance()
         .getSoundManager()
         .play(SimpleSoundInstance.forUI(var0 ? SoundEvents.EXPERIENCE_ORB_PICKUP : (SoundEvent)SoundEvents.NOTE_BLOCK_BASS.value(), var0 ? 1.0F : 0.6F, 0.5F));
   }

   private void buyPreset(FactoryPresets.Preset var1) {
      if (!this.busy()) {
         this.click();
         FactoryApp.Basket var2 = this.basket(var1);
         String var3 = this.trouble(var2);
         if (!var3.isEmpty()) {
            int var7 = 0;

            for (Entry var9 : var2.lines) {
               if (!closed((FLPVFactoryOpenS2CPacket.Item)var9.getKey())) {
                  this.cart.merge(((FLPVFactoryOpenS2CPacket.Item)var9.getKey()).id(), (Integer)var9.getValue(), Math::max);
                  var7++;
               }
            }

            this.say(
               false,
               "Набор «"
                  + var1.name
                  + "» не куплен. "
                  + var3
                  + (var7 == 0 ? "" : (var7 < var1.lines.size() ? " Остальное лежит в заказе." : " Он лежит в заказе."))
            );
            sound(false);
         } else {
            ArrayList var4 = new ArrayList();

            for (Entry var6 : var2.lines) {
               var4.add(new FLPVFactoryOrderC2SPacket.Line(((FLPVFactoryOpenS2CPacket.Item)var6.getKey()).id(), (Integer)var6.getValue()));
            }

            this.waitingDollars = var2.dollars;
            this.waitingWithout = without(var2);
            this.send(var4, var1);
         }
      }
   }

   private void takePreset(FactoryPresets.Preset var1) {
      FactoryApp.Basket var2 = this.basket(var1);

      for (Entry var4 : var2.lines) {
         if (!closed((FLPVFactoryOpenS2CPacket.Item)var4.getKey())) {
            this.addToCart((FLPVFactoryOpenS2CPacket.Item)var4.getKey(), (Integer)var4.getValue());
         }
      }

      this.closePresets();
      if (var2.shut == null && !var2.lines.isEmpty()) {
         this.say(true, "Набор «" + var1.name + "» в заказе" + without(var2) + ".");
      } else {
         this.say(false, "Набор «" + var1.name + "» не весь в заказе. " + this.trouble(var2));
      }
   }

   private boolean fillPreset(FactoryPresets.Preset var1) {
      if (this.cart.size() > 24) {
         this.say(false, "В наборе до 24 позиций, в заказе сейчас " + this.cart.size() + ".");
         return false;
      } else {
         var1.clear();

         for (Entry var3 : this.cart.entrySet()) {
            FLPVFactoryOpenS2CPacket.Item var4 = this.find((String)var3.getKey());
            var1.put((String)var3.getKey(), (Integer)var3.getValue(), var4 == null ? "" : var4.name());
         }

         return true;
      }
   }

   private void replacePreset(FactoryPresets.Preset var1) {
      this.closePresets();
      if (this.fillPreset(var1)) {
         FactoryPresets.save();
         this.say(true, "Набор «" + var1.name + "» заменён: " + positions(var1.lines.size()) + ".");
      }
   }

   private void dropPreset(FactoryPresets.Preset var1) {
      if (!this.presetDrop) {
         this.presetDrop = true;
      } else {
         this.presets.remove(var1);
         FactoryPresets.save();
         this.closePresets();
         this.say(true, "Набор «" + var1.name + "» удалён.");
      }
   }

   private void presetFromCart() {
      if (this.presets.size() >= 6) {
         this.say(false, "Наборов уже 6. Правый клик по набору: заменить текущим заказом или удалить.");
      } else if (this.cart.size() > 24) {
         this.say(false, "В наборе до 24 позиций, в заказе сейчас " + this.cart.size() + ".");
      } else {
         this.namePreset(-1, FactoryPresets.freeName(this.presets));
      }
   }

   private void namePreset(int var1, String var2) {
      this.presetMenu = -2;
      this.presetNaming = var1;
      this.presetName.set(var2);
      this.presetName.anchor = 0;
      this.presetName.onEnter = this::savePreset;
      this.focus(this.presetName);
   }

   private void savePreset() {
      String var1 = FactoryPresets.cleanName(this.presetName.text);
      if (this.presetNaming == -1) {
         FactoryPresets.Preset var2 = new FactoryPresets.Preset(var1.isEmpty() ? FactoryPresets.freeName(this.presets) : var1);
         if (this.cart.isEmpty() || this.presets.size() >= 6 || !this.fillPreset(var2)) {
            this.closePresets();
            return;
         }

         this.presets.add(var2);
         this.say(true, "Набор «" + var2.name + "» сохранён: " + positions(var2.lines.size()) + ".");
      } else {
         if (this.presetNaming < 0 || this.presetNaming >= this.presets.size() || var1.isEmpty()) {
            this.closePresets();
            return;
         }

         FactoryPresets.Preset var3 = this.presets.get(this.presetNaming);
         var3.name = var1;
      }

      FactoryPresets.save();
      this.closePresets();
   }

   private void closePresets() {
      this.presetMenu = this.presetNaming = -2;
      this.presetDrop = false;
      if (this.hasFocus(this.presetName)) {
         this.focus(null);
      }
   }

   private float presetRow(float var1, float var2, float var3) {
      float var4 = 8.0F;
      float var5 = 52.0F;
      if (this.presets.isEmpty()) {
         String var14 = "Наборы: соберите заказ и нажмите «В набор», потом всё это берётся одним кликом";
         if (this.tw(var14, 13.5F) > var3 - var1 - 24.0F) {
            var14 = "Соберите заказ и нажмите «В набор»";
         }

         this.outline(var1, var2, var3, var2 + 30.0F, 1.0F, -12963544);
         this.textMid(this.fit(var14, 13.5F, var3 - var1 - 24.0F), var1 + 12.0F, var2 + 15.0F, 13.5F, -8161174, 0);
         return var2 + 42.0F;
      } else {
         this.textMid("Наборы", var1, var2 + 7.0F, 14.0F, -5003631, 0);
         this.textMid("ЛКМ — купить сразу, ПКМ — изменить", var3, var2 + 7.0F, 12.5F, -8161174, 2);
         var2 += 20.0F;
         int var6 = this.presets.size();
         int var7 = Math.max(2, (int)((var3 - var1 + var4) / (118.0F + var4)));
         int var8 = Math.min(var6, var7);
         float var9 = Math.min(180.0F, (var3 - var1 - (var8 - 1) * var4) / var8);

         for (int var10 = 0; var10 < var6; var10++) {
            float var11 = var1 + var10 % var7 * (var9 + var4);
            float var12 = var2 + var10 / var7 * (var5 + var4);
            this.presetTile(var10, var11, var12, var11 + var9, var12 + var5);
         }

         return var2 + (var6 + var7 - 1) / var7 * (var5 + var4) + 4.0F;
      }
   }

   private void presetTile(int var1, float var2, float var3, float var4, float var5) {
      FactoryPresets.Preset var6 = this.presets.get(var1);
      Runnable var7 = () -> {
         this.presetMenu = var1;
         this.presetMenuX = var2;
         this.presetMenuY = var5 + 6.0F;
         this.presetDrop = false;
         this.click();
      };
      boolean var8 = this.click(var2, var3, var4, var5, () -> this.buyPreset(var6), var7);
      boolean var9 = this.click(var4 - 22.0F, var3, var4, var3 + 28.0F, var7, var7);
      FactoryApp.Basket var10 = this.basket(var6);
      boolean var11 = this.waiting && this.waitingSet == var6;
      boolean var12 = this.boughtSet == var6 && System.currentTimeMillis() - this.boughtAt < 2000L;
      boolean var13 = var10.shut != null || var10.lines.isEmpty();
      this.card(var2, var3, var4, var5, var11 || this.presetMenu == var1, this.ease(4200 + var1, var8));
      if (var12) {
         this.outline(var2, var3, var4, var5, 2.0F, -7552913);
      }

      float var14 = var2 + 9.0F;
      float var15 = var3 + 17.0F;
      if (var13) {
         this.pixelArt(PixelIcons.of("lock"), var14, var15 - 6.0F, 0.75F, -4617602);
         var14 += 17.0F;
      }

      this.textMid(this.fit(var6.name, 14.5F, var4 - (var8 ? 22 : 8) - var14), var14, var15, 14.5F, var13 ? -5003631 : -923173, 0);

      for (int var16 = -1; var8 && var16 <= 1; var16++) {
         this.circle(var4 - 12.0F, var15 + var16 * 5, 1.4F, var9 ? -923173 : -8161174);
      }

      var14 = var2 + 9.0F;
      var15 = var5 - 16.0F;
      if (var11 || var12) {
         this.textMid(var11 ? "заказываю" : "заказано", var14, var15, 14.0F, var11 ? -998837 : -7552913, 0);
      } else if (var10.lines.isEmpty()) {
         this.textMid("нет в продаже", var14, var15, 13.0F, -4617602, 0);
      } else {
         String var23 = money(var10.dollars) + " $";
         String var17 = var10.gone.isEmpty() ? var10.lines.size() + " поз." : var10.lines.size() + " из " + var6.lines.size();
         if (this.tw(var23, 14.5F) + this.tw(var17, 12.5F) + 6.0F > var4 - 10.0F - var14) {
            var17 = String.valueOf(var10.lines.size());
         }

         this.textMid(var17, var4 - 10.0F, var15, 12.5F, var10.gone.isEmpty() ? -8161174 : -4617602, 2);
         this.textMid(var23, var14, var15, 14.5F, var10.poor != null ? -2070182 : (var13 ? -8161174 : -998837), 0);
         var14 += this.tw(var23, 14.5F) + 9.0F;
         float var18 = var4 - 10.0F - this.tw(var17, 12.5F) - 6.0F - var14;
         String var19 = money(var10.trophies);
         if (var10.trophies > 0L && var18 > 13.0F) {
            this.pixelArt(PixelIcons.of("trophy"), var14, var15 - 6.0F, 0.75F, var10.trophies > this.trophies() ? -2070182 : -5003631);
            if (var18 > 15.0F + this.tw(var19, 13.0F)) {
               this.textMid(var19, var14 + 15.0F, var15, 13.0F, var10.trophies > this.trophies() ? -2070182 : -5003631, 0);
            }
         }
      }

      if (var8) {
         this.presetOver = var1;
         this.presetTipX = var2;
         this.presetTipY = var5 + 8.0F;
      }

      this.mark("preset:" + var1, var2, var3, var4, var5);
      this.mark("presetmenu:" + var1, var4 - 22.0F, var3, var4, var3 + 28.0F);
   }

   private void presetTip() {
      boolean var1 = this.presetOver != -2 && this.presetOver < this.presets.size() && this.priceEdit == null;
      if (!(this.ease(4299, var1 ? 1.0F : 0.0F, 7.0F) < 0.8F) && var1) {
         FactoryPresets.Preset var2 = this.presets.get(this.presetOver);
         FactoryApp.Basket var3 = this.basket(var2);
         ArrayList var4 = new ArrayList();

         record Row(String name, String count, String right, int tone, int rightTone) {
         }

         for (String var6 : var3.gone) {
            var4.add(new Row(var6, "", "нет в продаже", -8161174, -4617602));
         }

         for (Entry var22 : var3.lines) {
            FLPVFactoryOpenS2CPacket.Item var7 = (FLPVFactoryOpenS2CPacket.Item)var22.getKey();
            boolean var8 = closed(var7);
            var4.add(
               new Row(
                  var7.name(),
                  "×" + var22.getValue(),
                  var8 ? "закрыто" : money((long)var7.priceDollars() * ((Integer)var22.getValue()).intValue()) + " $",
                  var8 ? -8161174 : -923173,
                  var8 ? -4617602 : -5003631
               )
            );
         }

         byte var21 = 10;
         int var23 = var4.size() > var21 ? var21 - 1 : var4.size();
         String var24 = this.trouble(var3);
         float var25 = 340.0F;
         float var9 = 21.0F;
         float var10 = 14.0F;
         List var11 = this.wrap(
            var24.isEmpty() ? "Клик закажет всё сразу. Платят " + (this.payFaction ? "из казны: " + calm(this.poolLabel) : "личные деньги") + "." : var24,
            13.5F,
            var25 - 2.0F * var10
         );
         float var12 = 42.0F + Math.min(var4.size(), var21) * var9 + 40.0F + var11.size() * 18 + 8.0F;
         float var13 = Math.min(this.presetTipX, this.x1 - 22.0F - var25);
         float var14 = Math.min(this.presetTipY, this.y1 - 10.0F - var12);
         float var15 = var13 + var25;
         float var16 = var14 + 20.0F;
         this.fill(var13, var14, var15, var14 + var12, -15791094);
         this.outline(var13, var14, var15, var14 + var12, 1.5F, -10793409);
         this.textMid(this.fit(var2.name, 16.0F, var25 - 2.0F * var10), var13 + var10, var16, 16.0F, -923173, 0);
         var16 += 27.0F;

         for (int var17 = 0; var17 < var23; var17++) {
            Row var18 = (Row)var4.get(var17);
            this.textMid(var18.right(), var15 - var10, var16, 13.5F, var18.rightTone(), 2);
            this.textMid(var18.count(), var15 - var10 - 88.0F, var16, 13.5F, var18.tone() == -923173 ? -998837 : -8161174, 2);
            this.textMid(this.fit(var18.name(), 13.5F, var25 - 2.0F * var10 - 88.0F - 34.0F), var13 + var10, var16, 13.5F, var18.tone(), 0);
            var16 += var9;
         }

         if (var23 < var4.size()) {
            this.textMid("и ещё " + positions(var4.size() - var23), var13 + var10, var16, 13.5F, -8161174, 0);
            var16 += var9;
         }

         this.rule(var13 + var10, var16 - 8.0F, var15 - var10);
         var16 += 10.0F;
         this.textMid("Итого", var13 + var10, var16, 14.0F, -5003631, 0);
         String var29 = money(var3.dollars) + " $";
         this.textMid(var29, var15 - var10, var16, 17.0F, var3.dollars > (this.payFaction ? this.poolDollars() : this.dollars) ? -2070182 : -998837, 2);
         if (var3.trophies > 0L) {
            String var30 = money(var3.trophies);
            float var19 = var15 - var10 - this.tw(var29, 17.0F) - 16.0F;
            this.textMid(var30, var19, var16, 15.0F, var3.trophies > this.trophies() ? -2070182 : -923173, 2);
            this.pixelArt(PixelIcons.of("trophy"), var19 - this.tw(var30, 15.0F) - 17.0F, var16 - 7.0F, 0.875F, -5003631);
         }

         var16 += 22.0F;

         for (String var32 : (List<String>)var11) {
            this.textMid(var32, var13 + var10, var16, 13.5F, var24.isEmpty() ? -8161174 : -2070182, 0);
            var16 += 18.0F;
         }
      }
   }

   private void presetMenuBox() {
      if (this.presetMenu >= this.presets.size()) {
         this.closePresets();
      } else {
         this.popupLayer();
         int var1 = this.presetMenu;
         FactoryPresets.Preset var2 = this.presets.get(var1);
         this.click(0.0F, 0.0F, this.W, this.H, this::closePresets, this::closePresets);
         float var3 = 256.0F;
         float var4 = 36.0F;
         float var5 = 40.0F + 4.0F * var4 + 4.0F;
         float var6 = Math.min(this.presetMenuX, this.x1 - 22.0F - var3);
         float var7 = Math.min(this.presetMenuY, this.y1 - 10.0F - var5);
         float var8 = var6 + var3;
         this.absorb(var6, var7, var8, var7 + var5, null);
         this.fill(var6, var7, var8, var7 + var5, -15791094);
         this.outline(var6, var7, var8, var7 + var5, 1.5F, -10793409);
         this.textMid(this.fit(var2.name, 15.0F, var3 - 28.0F), var6 + 14.0F, var7 + 18.0F, 15.0F, -5003631, 0);
         this.rule(var6 + 14.0F, var7 + 36.0F, var8 - 14.0F);
         float var9 = var7 + 40.0F;
         this.presetMenuLine("В заказ", var6, var9, var8, var9 + var4, -923173, "presetmenu:take", () -> this.takePreset(var2));
         this.presetMenuLine(
            "Заменить текущим заказом",
            var6,
            var9 + var4,
            var8,
            var9 + 2.0F * var4,
            -923173,
            "presetmenu:replace",
            this.cart.isEmpty() ? null : () -> this.replacePreset(var2)
         );
         this.presetMenuLine(
            "Переименовать", var6, var9 + 2.0F * var4, var8, var9 + 3.0F * var4, -923173, "presetmenu:name", () -> this.namePreset(var1, var2.name)
         );
         this.presetMenuLine(
            this.presetDrop ? "Точно удалить?" : "Удалить",
            var6,
            var9 + 3.0F * var4,
            var8,
            var9 + 4.0F * var4,
            -2070182,
            "presetmenu:drop",
            () -> this.dropPreset(var2)
         );
      }
   }

   private void presetMenuLine(String var1, float var2, float var3, float var4, float var5, int var6, String var7, Runnable var8) {
      this.mark(var7, var2, var3, var4, var5);
      boolean var9 = var8 != null && this.click(var2 + 2.0F, var3, var4 - 2.0F, var5, () -> {
         this.click();
         var8.run();
      });
      if (var9) {
         this.fill(var2 + 2.0F, var3, var4 - 2.0F, var5, -13424358);
      }

      this.textMid(var1, var2 + 14.0F, (var3 + var5) / 2.0F, 15.0F, var8 == null ? -10594998 : (var9 ? mix(var6, -1, 0.4F) : var6), 0);
   }

   private void presetDialog() {
      this.popupLayer();
      this.absorb(0.0F, 0.0F, this.W, this.H, this::closePresets);
      this.fill(0.0F, 0.0F, this.W, this.H, -1728053248);
      boolean var1 = this.presetNaming == -1;
      float var2 = 460.0F;
      float var3 = 200.0F;
      float var4 = this.W / 2.0F - var2 / 2.0F;
      float var5 = this.H / 2.0F - var3 / 2.0F;
      float var6 = var4 + var2;
      float var7 = var5 + var3;
      float var8 = (var2 - 50.0F) / 2.0F;
      this.absorb(var4, var5, var6, var7, null);
      this.fill(var4, var5, var6, var7, -15001837);
      this.outline(var4, var5, var6, var7, 2.0F, -998837);
      this.textMid(var1 ? "Новый набор" : "Новое имя набора", var4 + 20.0F, var5 + 30.0F, 21.0F, -923173, 0);
      this.textMid(
         var1 ? positions(this.cart.size()) + ", сейчас " + money(this.totalDollars()) + " $" : "Товары в нём не меняются",
         var4 + 20.0F,
         var5 + 56.0F,
         14.0F,
         -5003631,
         0
      );
      this.field(this.presetName, var4 + 20.0F, var5 + 76.0F, var6 - 20.0F, var5 + 116.0F, 17.0F, -923173, -8161174, -15791094, -12963544, -998837);
      this.mark("preset:name", var4 + 20.0F, var5 + 76.0F, var6 - 20.0F, var5 + 116.0F);
      this.btn("Сохранить", var4 + 20.0F, var7 - 62.0F, var4 + 20.0F + var8, var7 - 22.0F, 0, 16.0F, "preset:ok", this::savePreset);
      this.btn("Отмена", var6 - 20.0F - var8, var7 - 62.0F, var6 - 20.0F, var7 - 22.0F, 1, 16.0F, "preset:cancel", this::closePresets);
   }

   public String firstItemIdForTests() {
      for (FLPVFactoryOpenS2CPacket.Item var2 : this.visible()) {
         if (var2.category() != 6) {
            return var2.id();
         }
      }

      return null;
   }

   public int dollarsOfForTests(String var1) {
      for (FLPVFactoryOpenS2CPacket.Item var3 : this.items) {
         if (var3.id().equals(var1)) {
            return var3.priceDollars();
         }
      }

      return -1;
   }

   public boolean priceEditOpenForTests() {
      return this.priceEdit != null;
   }

   public int cartSize() {
      return this.cart.size();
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

   private static final class Basket {
      final List<Entry<FLPVFactoryOpenS2CPacket.Item, Integer>> lines = new ArrayList<>();
      final List<String> gone = new ArrayList<>();
      long dollars;
      long trophies;
      int battle;
      FLPVFactoryOpenS2CPacket.Item shut;
      FLPVFactoryOpenS2CPacket.Item poor;
   }

   private static enum Sort {
      NAME,
      PRICE_D,
      PRICE_M,
      TIME;
   }
}
