package com.flpv.client.kpk.app;

import com.flpv.client.gunskin.GunSkinClient;
import com.flpv.client.gunskin.GunSkinPreview;
import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.TabletAccess;
import com.flpv.client.patch.FLPVPatchManager;
import com.flpv.gunskin.CaseSkins;
import com.flpv.look.LookFaceMasks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public final class InventoryApp extends StyledApp {
   static boolean has;
   static boolean sso;
   static boolean ssoOn;
   static boolean pmc;
   static boolean pmcOn;
   static boolean unitFree;
   static boolean known;
   static String equipped = "";
   static final List<InventoryApp.Patch> PATCHES = new ArrayList<>();
   private float pollIn;
   private int scroll;
   private static int tab;
   private int skinScroll;
   private int pickScroll;
   private boolean picking;
   private GunSkinPreview prev;
   private String prevGun = "";
   private float prevAspect;
   private float lastMx;
   private float lastMy;
   private String pickCoupon = "";
   private int pickSel = -1;
   private final AppWindow.Field search = new AppWindow.Field("Поиск оружия", 24);
   private static int stamp;
   private static final ResourceLocation BLANK = new ResourceLocation("flpv", "textures/gui/patches/custom_patch_blank.png");
   private static final Map<String, ResourceLocation> PICS = new HashMap<>();
   private static final int QUIET = -8227222;
   private static final int OK = -7552913;
   private static final int PICK = -14015977;
   private static final String[] TAB_NAMES = new String[]{"Нашивки", "Скины оружия", "Маски"};
   private static final String[] TAB_MARKS = new String[]{"tab:patch", "tab:skin", "tab:mask"};
   private int maskScroll;
   private static final Map<String, ResourceLocation> CARDS = new HashMap<>();

   public InventoryApp(Runnable var1) {
      super(var1);
      known = false;
      AppsClient.send("inv", 1);
      GunSkinClient.askState();
      MaskShopApp.askState();
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         has = var1.readBoolean();
         sso = var1.readBoolean();
         ssoOn = var1.readBoolean();
         pmc = var1.readBoolean();
         pmcOn = var1.readBoolean();
         unitFree = var1.readBoolean();
         equipped = var1.readUtf(64);
         int var2 = Math.min(var1.readVarInt(), 80);
         ArrayList var3 = new ArrayList();

         for (int var4 = 0; var4 < var2; var4++) {
            var3.add(new InventoryApp.Patch(var1.readUtf(64), var1.readUtf(60), var1.readBoolean(), var1.readBoolean()));
         }

         PATCHES.clear();
         PATCHES.addAll(var3);
         known = true;
         stamp++;
         TabletAccess.setDonor(has);
      }
   }

   public static boolean patchesKnown() {
      return known;
   }

   public static int patchStamp() {
      return stamp;
   }

   public static String equippedPatch() {
      return equipped == null ? "" : equipped;
   }

   public static int patchCount() {
      return PATCHES.size();
   }

   private static InventoryApp.Patch at(int var0) {
      return var0 >= 0 && var0 < PATCHES.size() ? PATCHES.get(var0) : null;
   }

   public static String patchId(int var0) {
      InventoryApp.Patch var1 = at(var0);
      return var1 == null ? "" : var1.id();
   }

   public static String patchName(int var0) {
      InventoryApp.Patch var1 = at(var0);
      return var1 == null ? "" : var1.name();
   }

   public static boolean patchWearable(int var0) {
      InventoryApp.Patch var1 = at(var0);
      return var1 != null && (!var1.custom() || var1.painted());
   }

   public static ResourceLocation patchPicture(int var0) {
      InventoryApp.Patch var1 = at(var0);
      return var1 == null ? null : pic(var1);
   }

   @Override
   protected void update(float var1) {
      this.pollIn -= var1;
      if (this.pollIn <= 0.0F) {
         this.pollIn = 5.0F;
         AppsClient.send("inv", 1);
         GunSkinClient.askState();
         if (tab == 2) {
            MaskShopApp.askState();
         }
      }
   }

   private static ResourceLocation pic(InventoryApp.Patch var0) {
      if (var0.custom()) {
         ResourceLocation var1 = var0.painted() ? FLPVPatchManager.getPatchTexture(var0.id()) : null;
         return var1 == null ? BLANK : var1;
      } else {
         return PICS.computeIfAbsent(var0.id(), InventoryApp::picture);
      }
   }

   private static ResourceLocation picture(String var0) {
      String var1 = (var0.endsWith(".png") ? var0.substring(0, var0.length() - 4) : var0).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");

      while (var1.contains("__")) {
         var1 = var1.replace("__", "_");
      }

      return !var1.isEmpty() && !var1.equals("_") ? new ResourceLocation("flpv", "textures/gui/patches/" + var1 + ".png") : BLANK;
   }

   @Override
   protected void draw() {
      this.setModal(this.picking);
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -15856630);
      List var1 = MaskShopApp.owned();
      float var2 = this.headline("Инвентарь");
      if (!known) {
         this.textMid("Загрузка…", this.W / 2.0F, this.H / 2.0F, 18.0F, -6056318, 1);
      } else {
         TAB_NAMES[0] = PATCHES.isEmpty() ? "Нашивки" : "Нашивки " + PATCHES.size();
         int var3 = GunSkinClient.skins.size() + GunSkinClient.couponCount();
         TAB_NAMES[1] = var3 == 0 ? "Скины оружия" : "Скины оружия " + var3;
         TAB_NAMES[2] = var1.isEmpty() ? "Маски" : "Маски " + var1.size();
         var2 = this.words(TAB_NAMES, TAB_MARKS, tab, var0 -> tab = var0, var2, this.W - 22.0F);
         this.headSay(
            tab == 0
               ? "красят один раз, потом носят на броне"
               : (tab == 1 ? "рисуют один раз, потом надевается сам" : "надеваются в шкафчике: «Аксессуары», «Лицо»"),
            var2 + 46.0F,
            this.W - 22.0F
         );
         float var4 = 78.0F;
         float var5 = this.H - 16.0F;
         float var6 = 14.0F;
         float var7 = 22.0F;
         float var8 = Math.min(360.0F, this.W * 0.32F);
         float var9 = Math.min(176.0F, (var5 - var4 - var6 * 2.0F) / 3.0F);
         this.status("ССО", "Силы специальных операций", "shield", sso, ssoOn, var7, var4, var7 + var8, var4 + var9, 0);
         this.status("ЧВК", "Частная военная компания", "skull", pmc, pmcOn, var7, var4 + var9 + var6, var7 + var8, var4 + var9 * 2.0F + var6, 1);
         float var10 = var4 + (var9 + var6) * 2.0F;
         this.panel(var7, var10, var7 + var8, var10 + var9, -15265008, -13423838);
         this.tile(unitFree ? "unlock" : "lock", var7 + 16.0F, var10 + 16.0F, 56.0F, unitFree ? -2307672 : -8227222);
         this.textMid(this.fit("Техника подразделений", 19.0F, var8 - 102.0F), var7 + 88.0F, var10 + 31.0F, 19.0F, -1055018, 0);
         this.textMid(unitFree ? "ограничение снято" : "ограничение действует", var7 + 88.0F, var10 + 57.0F, 15.0F, unitFree ? -7552913 : -6056318, 0);
         this.paragraph(
            unitFree ? "Вам доступна вся техника в любом подразделении." : "Танки только у ТБ, авиация только у ВС. Снять можно в «Маркете».",
            var7 + 16.0F,
            var10 + 98.0F,
            15.0F,
            var8 - 32.0F,
            -6056318,
            3
         );
         float var11 = var7 + var8 + 16.0F;
         float var12 = this.W - 22.0F;
         if (tab == 2) {
            this.drawMasks(var1, var11, var4, var12, var5);
         } else if (tab == 1) {
            this.drawSkins(var11, var4, var12, var5);
            if (this.picking) {
               this.drawPicker();
            }
         } else if (PATCHES.isEmpty()) {
            this.nothing("У вас пока нет нашивок", "Нашивка покупается в приложении «Маркет»", var11, var4, var12, var5);
         } else {
            int var13 = Math.max(2, (int)((var12 - var11 + var6) / (212.0F + var6)));
            float var14 = (var12 - var11 - 10.0F - var6 * (var13 - 1)) / var13;
            float var15 = 200.0F;
            int var16 = (PATCHES.size() + var13 - 1) / var13;
            int var17 = Math.max(1, (int)((var5 - var4 + var6) / (var15 + var6)));
            int var18 = Math.max(0, var16 - var17);
            this.scroll = Math.max(0, Math.min(var18, this.scroll));
            this.wheel(var11, var4, var12, var5, var1x -> this.scroll -= var1x);
            this.clip(var11, var4, var12, var5);

            for (int var19 = this.scroll * var13; var19 < PATCHES.size() && var19 < (this.scroll + var17 + 1) * var13; var19++) {
               int var20 = var19 / var13 - this.scroll;
               int var21 = var19 % var13;
               this.patch(PATCHES.get(var19), var11 + var21 * (var14 + var6), var4 + var20 * (var15 + var6), var14, var15);
            }

            this.unclip();
            this.scroller(var12 - 3.0F, var4, var5, var17, var16, var18 == 0 ? 0.0F : (float)this.scroll / var18);
         }
      }
   }

   private void nothing(String var1, String var2, float var3, float var4, float var5, float var6) {
      this.textMid(var1, (var3 + var5) / 2.0F, (var4 + var6) / 2.0F - 14.0F, 20.0F, -1055018, 1);
      this.textMid(var2, (var3 + var5) / 2.0F, (var4 + var6) / 2.0F + 16.0F, 15.0F, -6056318, 1);
   }

   private void drawMasks(List<String> var1, float var2, float var3, float var4, float var5) {
      if (var1.isEmpty()) {
         this.nothing("У вас пока нет масок", "Маски продаются в приложении «Маркет»", var2, var3, var4, var5);
      } else {
         float var6 = 12.0F;
         int var7 = Math.max(3, (int)((var4 - var2 - 10.0F + var6) / (140.0F + var6)));
         float var8 = (var4 - var2 - 10.0F - var6 * (var7 - 1)) / var7;
         float var9 = var8 / 0.7222222F * 0.55F + 60.0F;
         int var10 = (var1.size() + var7 - 1) / var7;
         int var11 = Math.max(1, (int)((var5 - var3 + var6) / (var9 + var6)));
         int var12 = Math.max(0, var10 - var11);
         this.maskScroll = Math.max(0, Math.min(var12, this.maskScroll));
         this.wheel(var2, var3, var4, var5, var1x -> this.maskScroll -= var1x);
         this.clip(var2, var3, var4, var5);

         for (int var13 = this.maskScroll * var7; var13 < var1.size() && var13 < (this.maskScroll + var11 + 1) * var7; var13++) {
            LookFaceMasks.Mask var14 = LookFaceMasks.byId((String)var1.get(var13));
            if (var14 != null) {
               int var15 = var13 / var7 - this.maskScroll;
               int var16 = var13 % var7;
               float var17 = var2 + var16 * (var8 + var6);
               float var18 = var3 + var15 * (var9 + var6);
               int var19 = var14.rarity().color;
               this.glowCell(
                  var17, var18, var17 + var8, var18 + var9, var19, this.ease(var14.id().hashCode(), this.over(var17, var18, var17 + var8, var18 + var9))
               );
               float var20 = var9 - 66.0F;
               float var21 = var20 * 0.7222222F;
               this.texUv(
                  MaskShopApp.texture(var14),
                  var17 + var8 / 2.0F - var21 / 2.0F,
                  var18 + 10.0F,
                  var17 + var8 / 2.0F + var21 / 2.0F,
                  var18 + 10.0F + var20,
                  0.0390625F,
                  0.0078125F,
                  0.2421875F,
                  0.2890625F,
                  -1
               );
               this.textMid(this.fit(var14.name(), 16.0F, var8 - 12.0F), var17 + var8 / 2.0F, var18 + var9 - 38.0F, 16.0F, -1055018, 1);
               this.textMid(var14.rarity().label, var17 + var8 / 2.0F, var18 + var9 - 17.0F, 14.0F, var19, 1);
            }
         }

         this.unclip();
         this.scroller(var4 - 3.0F, var3, var5, var11, var10, var12 == 0 ? 0.0F : (float)this.maskScroll / var12);
      }
   }

   private void drawSkins(float var1, float var2, float var3, float var4) {
      List var5 = GunSkinClient.coupons;
      List var6 = GunSkinClient.skins;
      int var7 = var5.size() + var6.size();
      if (!GunSkinClient.known) {
         this.textMid("Загрузка…", (var1 + var3) / 2.0F, (var2 + var4) / 2.0F, 18.0F, -6056318, 1);
      } else if (var7 == 0) {
         this.nothing("У вас пока нет скинов", "Кейсы и купон «Скин на оружие» продаются в приложении «Маркет»", var1, var2, var3, var4);
      } else {
         float var8 = 14.0F;
         int var9 = Math.max(2, (int)((var3 - var1 + var8) / (286.0F + var8)));
         float var10 = (var3 - var1 - 10.0F - var8 * (var9 - 1)) / var9;
         float var11 = 190.0F;
         int var12 = (var7 + var9 - 1) / var9;
         int var13 = Math.max(1, (int)((var4 - var2 + var8) / (var11 + var8)));
         int var14 = Math.max(0, var12 - var13);
         this.skinScroll = Math.max(0, Math.min(var14, this.skinScroll));
         this.wheel(var1, var2, var3, var4, var1x -> this.skinScroll -= var1x);
         this.clip(var1, var2, var3, var4);

         for (int var15 = this.skinScroll * var9; var15 < var7 && var15 < (this.skinScroll + var13 + 1) * var9; var15++) {
            int var16 = var15 / var9 - this.skinScroll;
            int var17 = var15 % var9;
            float var18 = var1 + var17 * (var10 + var8);
            float var19 = var2 + var16 * (var11 + var8);
            if (var15 < var5.size()) {
               this.coupon((String)var5.get(var15), var18, var19, var10, var11);
            } else {
               this.skinCard((GunSkinClient.Skin)var6.get(var15 - var5.size()), var18, var19, var10, var11);
            }
         }

         this.unclip();
         this.scroller(var3 - 3.0F, var2, var4, var13, var12, var14 == 0 ? 0.0F : (float)this.skinScroll / var14);
      }
   }

   private void coupon(String var1, float var2, float var3, float var4, float var5) {
      this.panel(var2, var3, var2 + var4, var3 + var5, -15265008, -4217476);
      this.tile("brush", var2 + 14.0F, var3 + 14.0F, 56.0F, -2307672);
      this.textMid("Купон на скин", var2 + 84.0F, var3 + 30.0F, 18.0F, -1055018, 0);
      this.textMid("нарисуете сами", var2 + 84.0F, var3 + 55.0F, 15.0F, -6056318, 0);
      this.paragraph("Выберите оружие своей стороны и раскрасьте его один раз.", var2 + 14.0F, var3 + 92.0F, 14.0F, var4 - 28.0F, -6056318, 2);
      float var6 = var3 + var5 - 12.0F;
      float var7 = var6 - 36.0F;
      this.btn("Выбрать оружие", var2 + 12.0F, var7, var2 + var4 - 12.0F, var6, -2307672, -15068147, 16.0F, "coupon:" + var1, () -> this.openPicker(var1));
   }

   private void skinCard(GunSkinClient.Skin var1, float var2, float var3, float var4, float var5) {
      CaseSkins.Entry var6 = CaseSkins.byKey(GunSkinClient.caseKey(var1.id()));
      if (var6 != null) {
         this.caseSkinCard(var1, var6, var2, var3, var4, var5);
      } else {
         this.plateOf(var2, var3, var2 + var4, var3 + var5, var1.equipped());
         float var7 = 64.0F;
         this.fill(var2 + 14.0F, var3 + 14.0F, var2 + 14.0F + var7, var3 + 14.0F + var7, -16053752);
         ResourceLocation var8 = GunSkinClient.textureOf(var1.id());
         if (var8 != null) {
            this.tex(var8, var2 + 16.0F, var3 + 16.0F, var2 + 12.0F + var7, var3 + 12.0F + var7, -1);
         } else {
            this.icon("gun", var2 + 14.0F + var7 / 2.0F, var3 + 14.0F + var7 / 2.0F, 36.0F, -6056318);
         }

         float var9 = var2 + 92.0F;
         this.textMid(this.fit(var1.gunName(), 17.0F, var4 - 104.0F), var9, var3 + 26.0F, 17.0F, -1055018, 0);
         this.textMid(this.fit("«" + var1.name() + "»", 15.0F, var4 - 104.0F), var9, var3 + 49.0F, 15.0F, -2307672, 0);
         this.textMid(var1.equipped() ? "надет на оружие" : "ваш навсегда", var9, var3 + 71.0F, 14.0F, var1.equipped() ? -7552913 : -6056318, 0);
         this.paragraph("Его получает оружие с завода, от поставщика и от игрока.", var2 + 14.0F, var3 + 100.0F, 14.0F, var4 - 28.0F, -6056318, 2);
         float var10 = var3 + var5 - 12.0F;
         float var11 = var10 - 34.0F;
         String var12 = var1.id();
         String var13 = var1.gunId();
         if (var1.equipped()) {
            this.btn(
               "Снять", var2 + 12.0F, var11, var2 + var4 - 12.0F, var10, -14936044, -1055018, 15.0F, "skin-off:" + var12, () -> GunSkinClient.equip("", var13)
            );
         } else {
            this.btn(
               "Надеть на оружие",
               var2 + 12.0F,
               var11,
               var2 + var4 - 12.0F,
               var10,
               -14936044,
               -1055018,
               15.0F,
               "skin-on:" + var12,
               () -> GunSkinClient.equip(var12, var13)
            );
         }
      }
   }

   private void caseSkinCard(GunSkinClient.Skin var1, CaseSkins.Entry var2, float var3, float var4, float var5, float var6) {
      int var7 = var2.rarity().color;
      float var8 = this.ease(var1.id().hashCode(), this.over(var3, var4, var3 + var5, var4 + var6));
      this.glowCell(var3, var4, var3 + var5, var4 + var6, var7, var8);
      if (var1.equipped()) {
         this.outline(var3, var4, var3 + var5, var4 + var6, 2.0F, -998837);
      }

      float var9 = var3 + 12.0F;
      float var10 = var4 + 22.0F;
      float var11 = var3 + var5 - 12.0F;
      float var12 = var4 + 92.0F;
      float var13 = Math.min(var11 - var9 - 8.0F, (var12 - var10 - 2.0F) * 384.0F / 144.0F) * (1.0F + 0.05F * var8);
      float var14 = var13 * 144.0F / 384.0F;
      float var15 = (var9 + var11) / 2.0F;
      float var16 = (var10 + var12) / 2.0F;
      this.texSmooth(
         CARDS.computeIfAbsent(var2.key(), var1x -> new ResourceLocation(var2.card())),
         var15 - var13 / 2.0F,
         var16 - var14 / 2.0F,
         var15 + var13 / 2.0F,
         var16 + var14 / 2.0F,
         -1
      );
      this.textMid(var2.rarity().skin(), var3 + 12.0F, var4 + 17.0F, 14.0F, mix(var7, -1, 0.2F), 0);
      this.textMid(this.fit(var2.gunName() + " «" + var2.name() + "»", 16.0F, var5 - 24.0F), var3 + 12.0F, var4 + 105.0F, 16.0F, -1055018, 0);
      this.textMid(
         this.fit(var1.equipped() ? "надет на оружие" : "из кейса, остаётся после вайпа", 14.0F, var5 - 24.0F),
         var3 + 12.0F,
         var4 + 126.0F,
         14.0F,
         var1.equipped() ? -7552913 : -6056318,
         0
      );
      float var17 = var4 + var6 - 13.0F;
      float var18 = var17 - 34.0F;
      float var19 = var3 + var5 * 0.54F;
      String var20 = var1.id();
      String var21 = var1.gunId();
      if (var1.equipped()) {
         this.btn("Снять", var3 + 12.0F, var18, var19 - 4.0F, var17, -14936044, -1055018, 15.0F, "skin-off:" + var20, () -> GunSkinClient.equip("", var21));
      } else {
         this.btn("Надеть", var3 + 12.0F, var18, var19 - 4.0F, var17, -14936044, -1055018, 15.0F, "skin-on:" + var20, () -> GunSkinClient.equip(var20, var21));
      }

      this.btn(
         "Продать",
         var19 + 4.0F,
         var18,
         var3 + var5 - 12.0F,
         var17,
         -14936044,
         -1055018,
         15.0F,
         "skin-sell:" + var20,
         () -> MaskShopApp.sellFromInventory(var20)
      );
   }

   private void plateOf(float var1, float var2, float var3, float var4, boolean var5) {
      this.fill(var1, var2, var3, var4, var5 ? -14015977 : -15265008);
      this.outline(var1, var2, var3, var4, var5 ? 2.0F : 1.0F, var5 ? -998837 : -13423838);
   }

   private void openPicker(String var1) {
      this.picking = true;
      this.pickCoupon = var1;
      this.pickSel = -1;
      this.pickScroll = 0;
      this.search.clear();
      GunSkinClient.weaponsKnown = false;
      GunSkinClient.askWeapons();
   }

   private List<GunSkinClient.Weapon> pickList() {
      String var1 = this.search.text.trim().toLowerCase(Locale.ROOT);
      ArrayList var2 = new ArrayList();

      for (GunSkinClient.Weapon var4 : GunSkinClient.weapons) {
         if (var1.isEmpty() || var4.name().toLowerCase(Locale.ROOT).contains(var1) || var4.label().toLowerCase(Locale.ROOT).contains(var1)) {
            var2.add(var4);
         }
      }

      return var2;
   }

   private GunSkinClient.Weapon selected() {
      return this.pickSel >= 0 && this.pickSel < GunSkinClient.weapons.size() ? GunSkinClient.weapons.get(this.pickSel) : null;
   }

   private void closePicker() {
      this.picking = false;
      this.closePreview();
   }

   private void closePreview() {
      if (this.prev != null && GunSkinPreview.current() == this.prev) {
         GunSkinPreview.close();
      }

      this.prev = null;
      this.prevGun = "";
   }

   @Override
   protected void onClosed() {
      this.closePreview();
   }

   private void drawPicker() {
      this.popupLayer();
      this.absorb(0.0F, 0.0F, this.W, this.H, this::closePicker);
      this.fill(0.0F, 0.0F, this.W, this.H, -938800889);
      float var1 = Math.min(980.0F, this.W - 60.0F);
      float var2 = Math.min(this.H - 60.0F, 640.0F);
      float var3 = (this.W - var1) / 2.0F;
      float var4 = (this.H - var2) / 2.0F;
      this.absorb(var3, var4, var3 + var1, var4 + var2, () -> {});
      this.panel(var3, var4, var3 + var1, var4 + var2, -15265008, -10793409);
      this.textMid("Какое оружие раскрасить", var3 + 24.0F, var4 + 30.0F, 22.0F, -1055018, 0);
      this.textMid("Здесь то, что изучила ваша сторона", var3 + 24.0F, var4 + 56.0F, 15.0F, -6056318, 0);
      boolean var5 = var1 >= 700.0F;
      float var6 = var3 + 24.0F;
      float var7 = var5 ? var6 + Math.min(400.0F, var1 * 0.44F) : var3 + var1 - 24.0F;
      this.field(this.search, var6, var4 + 74.0F, var7, var4 + 112.0F, 15.0F, -1055018, -6056318, mix(-14936044, -16777216, 0.3F), -13423838, -2511252);
      this.mark("search", var6, var4 + 74.0F, var7, var4 + 112.0F);
      float var8 = var4 + 124.0F;
      float var9 = var4 + var2 - 78.0F;
      float var10 = 48.0F;
      List var11 = this.pickList();
      if (!GunSkinClient.weaponsKnown) {
         this.textMid("Загрузка…", (var6 + var7) / 2.0F, (var8 + var9) / 2.0F, 18.0F, -6056318, 1);
      } else if (var11.isEmpty()) {
         this.textMid(
            GunSkinClient.weapons.isEmpty() ? "Вступите во фракцию" : "Ничего не найдено",
            (var6 + var7) / 2.0F,
            (var8 + var9) / 2.0F - 10.0F,
            16.0F,
            -6056318,
            1
         );
         if (GunSkinClient.weapons.isEmpty()) {
            this.textMid("оружие берётся из её прокачки", (var6 + var7) / 2.0F, (var8 + var9) / 2.0F + 14.0F, 15.0F, -6056318, 1);
         }
      } else {
         int var12 = Math.max(1, (int)((var9 - var8) / var10));
         int var13 = Math.max(0, var11.size() - var12);
         this.pickScroll = Math.max(0, Math.min(var13, this.pickScroll));
         this.wheel(var6, var8, var7, var9, var1x -> this.pickScroll -= var1x);
         this.clip(var6 - 2.0F, var8, var7 + 2.0F, var9);
         GunSkinClient.Weapon var14 = this.selected();

         for (int var15 = this.pickScroll; var15 < var11.size() && var15 < this.pickScroll + var12 + 1; var15++) {
            GunSkinClient.Weapon var16 = (GunSkinClient.Weapon)var11.get(var15);
            float var17 = var8 + (var15 - this.pickScroll) * var10;
            boolean var18 = var14 != null && var16.gunId().equals(var14.gunId());
            int var19 = GunSkinClient.weapons.indexOf(var16);
            boolean var20 = this.click(var6, var17, var7 - 10.0F, var17 + var10 - 4.0F, () -> this.pickSel = var19);
            this.fill(var6, var17, var7 - 10.0F, var17 + var10 - 4.0F, var18 ? -14015977 : (var20 ? -14607595 : -14936044));
            this.outline(var6, var17, var7 - 10.0F, var17 + var10 - 4.0F, var18 ? 2.0F : 1.0F, var18 ? -998837 : -13423838);
            this.icon("gun", var6 + 26.0F, var17 + var10 / 2.0F - 2.0F, 22.0F, var18 ? -2307672 : -8227222);
            boolean var21 = !var16.label().isEmpty();
            this.textMid(this.fit(var16.name(), 16.0F, var7 - var6 - (var21 ? 156 : 80)), var6 + 52.0F, var17 + var10 / 2.0F - 2.0F, 16.0F, -1055018, 0);
            if (var21) {
               this.textMid(this.fit(var16.label(), 14.0F, 86.0F), var7 - 22.0F, var17 + var10 / 2.0F - 2.0F, 14.0F, -6056318, 2);
            }

            this.mark("weapon:" + var16.gunId(), var6, var17, var7 - 10.0F, var17 + var10 - 4.0F);
         }

         this.unclip();
         this.scroller(var7 - 4.0F, var8, var9, var12, var11.size(), var13 == 0 ? 0.0F : (float)this.pickScroll / var13);
      }

      if (var5) {
         this.drawPreview(var7 + 16.0F, var4 + 74.0F, var3 + var1 - 24.0F, var9);
      }

      float var22 = (var1 - 48.0F - 12.0F) / 2.0F;
      float var23 = var4 + var2 - 20.0F;
      float var24 = var23 - 46.0F;
      this.btn("Отмена", var3 + 24.0F, var24, var3 + 24.0F + var22, var23, -14936044, -1055018, 17.0F, "pick-cancel", this::closePicker);
      GunSkinClient.Weapon var25 = this.selected();
      if (var25 != null) {
         this.btn("Рисовать", var3 + 36.0F + var22, var24, var3 + var1 - 24.0F, var23, -2307672, -15068147, 17.0F, "pick-ok", () -> {
            this.closePicker();
            GunSkinEditorApp.open(this.pickCoupon, var25);
         });
      } else {
         this.dead("Рисовать", var3 + 36.0F + var22, var24, var3 + var1 - 24.0F, var23, -8227222, 17.0F);
      }
   }

   private void drawPreview(float var1, float var2, float var3, float var4) {
      this.panel(var1, var2, var3, var4, -15725301, -13423838);
      GunSkinClient.Weapon var5 = this.selected();
      if (var5 == null) {
         this.closePreview();
         this.textMid("Выберите оружие в списке", (var1 + var3) / 2.0F, (var2 + var4) / 2.0F - 10.0F, 16.0F, -6056318, 1);
         this.textMid("здесь оно появится в 3D", (var1 + var3) / 2.0F, (var2 + var4) / 2.0F + 14.0F, 15.0F, -6056318, 1);
      } else {
         float var6 = var3 - var1 - 8.0F;
         float var7 = var4 - var2 - 8.0F;
         float var8 = var6 / var7;
         if (this.prev == null || !var5.gunId().equals(this.prevGun) || Math.abs(var8 - this.prevAspect) > 0.12F * this.prevAspect) {
            this.prev = GunSkinPreview.openPlain(var5.gunId(), var8);
            this.prevGun = var5.gunId();
            this.prevAspect = var8;
         }

         if (this.prev == null) {
            this.textMid("3D-вид недоступен", (var1 + var3) / 2.0F, (var2 + var4) / 2.0F, 16.0F, -6056318, 1);
         } else {
            this.prev.touch();
            float var9 = Math.min(var6, var7 * this.prev.w / this.prev.h);
            float var10 = var9 * this.prev.h / this.prev.w;
            float var11 = var1 + 4.0F + (var6 - var9) / 2.0F;
            float var12 = var2 + 4.0F + (var7 - var10) / 2.0F;
            float var13 = var11 + var9;
            float var14 = var12 + var10;
            int var15 = this.prev.viewTexture();
            if (var15 == 0) {
               this.textMid("Готовим модель…", (var11 + var13) / 2.0F, (var12 + var14) / 2.0F, 16.0F, -6056318, 1);
            } else {
               this.texId(var15, var11, var12, var13, var14, -1);
            }

            this.textMid(this.fit(var5.name(), 17.0F, var9 - 24.0F), var11 + 12.0F, var12 + 22.0F, 17.0F, -1055018, 0);
            this.click(var11, var12, var13, var14, () -> {});
            this.mark("preview3d", var11, var12, var13, var14);
            this.wheel(var11, var12, var13, var14, var1x -> this.prev.zoomBy(var1x > 0 ? 1.12F : 0.89285713F));
            float var16 = this.mx - this.lastMx;
            float var17 = this.my - this.lastMy;
            this.lastMx = this.mx;
            this.lastMy = this.my;
            if (!this.prev.fitting && this.isPressed(var11, var12, var13, var14)) {
               int var18 = this.heldButton();
               boolean var19 = var18 == 1 || var18 == 2 || var18 == 0 && Screen.hasShiftDown();
               if (var19) {
                  this.prev.pan(var16 / var9 * this.prev.w, var17 / var10 * this.prev.h);
               } else if (var18 == 0 && (var16 != 0.0F || var17 != 0.0F)) {
                  this.prev.rotate(var16, var17);
               }
            }

            float var20 = var14 - 46.0F;
            float var21 = var14 - 10.0F;
            this.btn(
               "+", var11 + 10.0F, var20, var11 + 46.0F, var21, mix(-14936044, -16777216, 0.2F), -1055018, 18.0F, "pv-zoom-in", () -> this.prev.zoomBy(1.25F)
            );
            this.btn(
               "−", var11 + 54.0F, var20, var11 + 90.0F, var21, mix(-14936044, -16777216, 0.2F), -1055018, 18.0F, "pv-zoom-out", () -> this.prev.zoomBy(0.8F)
            );
            this.btn("Сброс", var11 + 98.0F, var20, var11 + 180.0F, var21, mix(-14936044, -16777216, 0.2F), -1055018, 15.0F, "pv-refit", this.prev::refit);
            this.textMid(this.fit("крутите мышью, колесо приближает", 14.0F, var9 - 210.0F), var13 - 12.0F, (var20 + var21) / 2.0F, 14.0F, -8227222, 2);
         }
      }
   }

   private void status(String var1, String var2, String var3, boolean var4, boolean var5, float var6, float var7, float var8, float var9, int var10) {
      this.panel(var6, var7, var8, var9, -15265008, -13423838);
      this.tile(var3, var6 + 16.0F, var7 + 16.0F, 56.0F, var4 ? -2307672 : -8227222);
      String var11 = !var4 ? "не куплен" : (var5 ? "действует" : "выключен");
      float var12 = var6 + 88.0F;
      this.textMid(var1, var12, var7 + 31.0F, 22.0F, -1055018, 0);
      this.textMid(var11, var8 - 16.0F, var7 + 31.0F, 15.0F, !var4 ? -8227222 : (var5 ? -7552913 : -998837), 2);
      this.textMid(this.fit(var2, 15.0F, var8 - var12 - 14.0F), var12, var7 + 57.0F, 15.0F, -6056318, 0);
      float var13 = var9 - 16.0F;
      float var14 = var13 - 40.0F;
      if (var4) {
         this.btn(
            var5 ? "Выключить" : "Включить",
            var6 + 16.0F,
            var14,
            var8 - 16.0F,
            var13,
            var5 ? -14936044 : -2307672,
            var5 ? -1055018 : -15068147,
            16.0F,
            "toggle" + var10,
            () -> AppsClient.send("inv", 2, var1x -> var1x.writeByte(var10))
         );
      } else {
         this.textMid("Продаётся в приложении «Маркет»", var6 + 16.0F, var13 - 12.0F, 15.0F, -8227222, 0);
      }
   }

   private void patch(InventoryApp.Patch var1, float var2, float var3, float var4, float var5) {
      boolean var6 = var1.id().equals(equipped);
      boolean var7 = var1.custom() && !var1.painted();
      this.plateOf(var2, var3, var2 + var4, var3 + var5, var6);
      float var8 = Math.min(var4 - 28.0F, 96.0F);
      float var9 = var2 + (var4 - var8) / 2.0F;
      this.fill(var9 - 6.0F, var3 + 12.0F, var9 + var8 + 6.0F, var3 + 20.0F + var8, -16053752);
      this.tex(pic(var1), var9, var3 + 16.0F, var9 + var8, var3 + 16.0F + var8, -1);
      this.textMid(this.fit(var1.name().replace(" (пустая)", ""), 16.0F, var4 - 20.0F), var2 + var4 / 2.0F, var3 + var8 + 38.0F, 16.0F, -1055018, 1);
      float var10 = var3 + var5 - 12.0F;
      float var11 = var10 - 34.0F;
      String var12 = var1.id();
      if (var7) {
         this.btn(
            "Раскрасить",
            var2 + 12.0F,
            var11,
            var2 + var4 - 12.0F,
            var10,
            -2307672,
            -15068147,
            15.0F,
            "paint:" + var12,
            () -> PatchEditorApp.open(var12, var1.name())
         );
      } else if (var6) {
         this.btn(
            "Снять",
            var2 + 12.0F,
            var11,
            var2 + var4 - 12.0F,
            var10,
            -14936044,
            -1055018,
            15.0F,
            "off:" + var12,
            () -> AppsClient.send("inv", 3, var0 -> var0.writeUtf("", 64))
         );
      } else {
         this.btn(
            "Надеть",
            var2 + 12.0F,
            var11,
            var2 + var4 - 12.0F,
            var10,
            -14936044,
            -1055018,
            15.0F,
            "on:" + var12,
            () -> AppsClient.send("inv", 3, var1x -> var1x.writeUtf(var12, 64))
         );
      }
   }

   record Patch(String id, String name, boolean custom, boolean painted) {
   }
}
