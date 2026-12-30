package com.flpv.client.kpk.app;

import com.flpv.client.gui.economy.PixelIcons;
import com.flpv.client.gunskin.GunSkinPreview;
import com.flpv.client.kpk.AppWindow;
import com.flpv.gunskin.CaseSkins;
import com.flpv.look.LookAccessories;
import com.flpv.look.LookFaceMasks;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

abstract class StyledApp extends AppWindow {
   static final int BG = -15067630;
   static final int PANEL = -15265008;
   static final int CARD = -14936044;
   static final int EDGE = -13423838;
   static final int TEXT = -1055018;
   static final int GRAY = -6056318;
   static final int GOLD = -998837;
   static final int GREEN = -8402566;
   static final int RED = -2070182;
   static final int BLUE = -10832651;
   static final int ORANGE = -2511252;
   static final int TEAL = -13842768;
   static final int PURPLE = -4944641;
   static final int WHITE = -1;
   static final int BLACK = -16777216;
   static final float M = 18.0F;
   private String toast = "";
   private boolean toastOk;
   private long toastAt;
   static final ResourceLocation FP_COIN = new ResourceLocation("flpv", "textures/gui/kpk_app/fp_coin.png");
   static final float BAR = 64.0F;
   private float tabX0 = -1.0F;
   private float tabX1;
   private GunSkinPreview inspectView;
   private String inspectTitle = "";
   private String inspectSub = "";
   private int inspectColor = -2307672;
   private Supplier<GunSkinPreview> inspectOpen;
   private float inspectMx;
   private float inspectMy;
   private float inspectIn;

   protected StyledApp(Runnable var1) {
      super(var1);
      this.sheet(true);
   }

   void coin(float var1, float var2, float var3) {
      this.tex(FP_COIN, var1 - var3 / 2.0F, var2 - var3 / 2.0F, var1 + var3 / 2.0F, var2 + var3 / 2.0F, -1);
   }

   void coinTile(float var1, float var2, float var3, int var4) {
      if (this.isSheet()) {
         this.cell(var1, var2, var3);
      } else {
         this.panel(var1, var2, var1 + var3, var2 + var3, mix(var4, -16777216, 0.72F), mix(var4, -16777216, 0.35F));
      }

      this.coin(var1 + var3 / 2.0F, var2 + var3 / 2.0F, var3 * 0.72F);
   }

   void panel(float var1, float var2, float var3, float var4, int var5, int var6) {
      this.plate(var1, var2, var3, var4, 3, var6, var5, mix(var5, -1, 0.06F), mix(var5, -16777216, 0.25F), false);
   }

   void icon(String var1, float var2, float var3, float var4, int var5) {
      float var6 = var4 / 16.0F;
      this.pixelArt(PixelIcons.of(var1), var2 - var4 / 2.0F, var3 - var4 / 2.0F, var6, var5);
   }

   void tile(String var1, float var2, float var3, float var4, int var5) {
      if (this.isSheet()) {
         this.cell(var2, var3, var4);
      } else {
         this.panel(var2, var3, var2 + var4, var3 + var4, mix(var5, -16777216, 0.72F), mix(var5, -16777216, 0.35F));
      }

      this.icon(var1, var2 + var4 / 2.0F, var3 + var4 / 2.0F, var4 * 0.56F, var5);
   }

   private void cell(float var1, float var2, float var3) {
      this.fill(var1, var2, var1 + var3, var2 + var3, -15790838);
      this.outline(var1, var2, var1 + var3, var2 + var3, 1.0F, -13423838);
   }

   float pill(String var1, float var2, float var3, float var4, int var5) {
      float var6 = this.tw(var1, var4) + 22.0F;
      float var7 = var4 + 14.0F;
      this.panel(
         var2 - var6,
         var3 - var7 / 2.0F,
         var2,
         var3 + var7 / 2.0F,
         mix(var5, this.isSheet() ? -15725302 : -16777216, this.isSheet() ? 0.88F : 0.78F),
         mix(var5, -16777216, this.isSheet() ? 0.55F : 0.15F)
      );
      this.textMid(var1, var2 - var6 / 2.0F, var3, var4, var5, 1);
      return var2 - var6;
   }

   boolean btn(String var1, float var2, float var3, float var4, float var5, int var6, int var7, float var8, String var9, Runnable var10) {
      boolean var11 = this.button(var1, var2, var3, var4, var5, var6, mix(var6, -1, 0.16F), var7, var8, var10);
      this.mark(var9, var2, var3, var4, var5);
      return var11;
   }

   void toolPlate(float var1, float var2, float var3, float var4, boolean var5, boolean var6) {
      this.fill(var1, var2, var3, var4, var5 ? -14015977 : (var6 ? -14607595 : -14936044));
      this.outline(var1, var2, var3, var4, var5 ? 2.0F : 1.0F, var5 ? -998837 : (var6 ? -4217476 : -13423838));
   }

   void pickBtn(String var1, float var2, float var3, float var4, float var5, boolean var6, float var7, String var8, Runnable var9) {
      this.choice(var1, var2, var3, var4, var5, var6, var7, var9);
      this.mark(var8, var2, var3, var4, var5);
   }

   void dead(String var1, float var2, float var3, float var4, float var5, int var6, float var7) {
      if (this.isSheet()) {
         this.fill(var2, var3, var4, var5, -15462131);
         this.outline(var2, var3, var4, var5, 1.0F, -13423838);
      } else {
         this.panel(var2, var3, var4, var5, mix(var6, -16777216, 0.82F), mix(var6, -16777216, 0.45F));
      }

      this.textMid(this.fit(var1, var7, var4 - var2 - 12.0F), (var2 + var4) / 2.0F, (var3 + var5) / 2.0F, var7, var6, 1);
   }

   void header(String var1, String var2, float var3) {
      float var4 = this.headline(var1);
      this.headSay(var2, var4, (var3 <= 0.0F ? this.W : var3) - 22.0F);
   }

   float topBar(String[] var1, int var2, StyledApp.OnTab var3, String var4) {
      this.fill(0.0F, 0.01F, this.W, 64.0F, -15791094);
      this.fill(0.0F, 63.0F, this.W, 64.0F, -13423838);
      float var5 = this.W < 900.0F ? 16.0F : 18.0F;
      float var6 = this.W < 900.0F ? 13.0F : 19.0F;
      float var7 = 4.0F;
      float var8 = var7;
      float var9 = var7;

      for (int var10 = 0; var10 < var1.length; var10++) {
         int var11 = var10;
         float var12 = this.tw(var1[var10], var5) + var6 * 2.0F;
         boolean var13 = this.click(var7, 0.0F, var7 + var12, 64.0F, () -> {
            if (var11 != var2) {
               uiSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.3F, 0.25F);
               var3.go(var11);
            }
         });
         this.mark(var4 + var10, var7, 0.0F, var7 + var12, 64.0F);
         float var14 = this.ease(90210 + var10, var13 || var2 == var10);
         if (var2 == var10) {
            var8 = var7 + var6;
            var9 = var7 + var12 - var6;
         }

         this.textMid(var1[var10], var7 + var12 / 2.0F, 31.0F, var5, mix(-6056318, -1055018, var14), 1);
         var7 += var12;
      }

      if (this.tabX0 < 0.0F) {
         this.tabX0 = var8;
         this.tabX1 = var9;
      }

      float var15 = 1.0F - (float)Math.exp(-this.dt * 16.0F);
      this.tabX0 = this.tabX0 + (var8 - this.tabX0) * var15;
      this.tabX1 = this.tabX1 + (var9 - this.tabX1) * var15;
      this.fill(this.tabX0, 60.0F, this.tabX1, 63.0F, -998837);
      return var7;
   }

   float balance(float var1, int var2) {
      String var3 = String.format(Locale.US, "%,d", var2).replace(',', ' ') + " FP";
      float var4 = this.tw(var3, 18.0F) + 34.0F;
      this.textMid(var3, var1, 32.0F, 18.0F, -998837, 2);
      this.coin(var1 - var4 + 12.0F, 32.0F, 24.0F);
      return var1 - var4;
   }

   void progress(float var1, float var2, float var3, float var4, float var5, int var6) {
      this.fill(var1, var2, var3, var4, -14015716);
      float var7 = (var3 - var1) * Math.max(0.0F, Math.min(1.0F, var5));
      if (!(var7 < 1.0F)) {
         this.fill(var1, var2, var1 + var7, var4, var6);
      }
   }

   static void uiSound(SoundEvent var0, float var1, float var2) {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(var0, var1, var2));
   }

   void ptextMid(String var1, float var2, float var3, float var4, int var5) {
      this.ptext(var1, var2, var3 - this.lineHeight(var4) / 2.0F, var4, var5, 0);
   }

   void say(String var1, boolean var2) {
      this.toast = var1 == null ? "" : var1;
      this.toastOk = var2;
      this.toastAt = System.currentTimeMillis();
   }

   void drawToast() {
      long var1 = System.currentTimeMillis() - this.toastAt;
      if (!this.toast.isEmpty() && var1 <= 4500L) {
         this.popupLayer();
         float var3 = Math.min(1.0F, (float)var1 / 180.0F) * Math.min(1.0F, (float)(4500L - var1) / 400.0F);
         float var4 = Math.min(this.W - 60.0F, this.tw(this.toast, 17.0F) + 54.0F);
         float var5 = this.W / 2.0F - var4 / 2.0F;
         float var6 = this.H - 74.0F + (1.0F - var3) * 12.0F;
         int var7 = Math.round(var3 * 255.0F) << 24;
         this.fill(var5, var6, var5 + var4, var6 + 46.0F, var7 | 2235156);
         this.fill(var5, var6, var5 + 4.0F, var6 + 46.0F, var7 | (this.toastOk ? 9224303 : 14707034));
         this.textMid(this.fit(this.toast, 17.0F, var4 - 40.0F), this.W / 2.0F + 2.0F, var6 + 23.0F, 17.0F, var7 | 15722198, 1);
         this.baseLayer();
      }
   }

   void versionNotice(float var1, float var2, float var3) {
      float var4 = var1 - var3 / 2.0F;
      float var5 = var1 + var3 / 2.0F;
      float var6 = var2 - 20.0F;
      float var7 = var2 + 150.0F;
      this.panel(var4, var6, var5, var7, -15265008, -10793409);
      this.textMid("Сервер не обновлён", var1, var6 + 34.0F, 22.0F, -1055018, 1);
      this.paragraph(
         "Мод на сервере старее вашего, поэтому приложение не получает данные. Администратору нужно загрузить свежий серверный jar мода и перезапустить сервер.",
         var4 + 24.0F,
         var6 + 70.0F,
         15.0F,
         var3 - 48.0F,
         -1055018,
         5
      );
   }

   void paragraph(String var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      List var8 = this.wrap(var1, var4, var5);
      float var9 = this.lineHeight(var4);

      for (int var10 = 0; var10 < var8.size() && var10 < var7; var10++) {
         String var11 = (String)var8.get(var10);
         if (var10 == var7 - 1 && var8.size() > var7) {
            var11 = this.fit(var11 + "…", var4, var5);
         }

         this.textMid(var11, var2, var3 + var10 * var9, var4, var6, 0);
      }
   }

   private static int alphaOf(int var0, float var1) {
      return Math.round((var0 >>> 24 & 0xFF) * Math.max(0.0F, Math.min(1.0F, var1))) << 24 | var0 & 16777215;
   }

   boolean inspecting() {
      return this.inspectOpen != null;
   }

   boolean inspectSkin(String var1, String var2, int var3) {
      CaseSkins.Entry var4 = CaseSkins.byKey(var1);
      String var5 = CaseSkins.knifeId(var1);
      if (var5 != null) {
         Item var6 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation(var5));
         if (var6 != null && var6 != Items.AIR) {
            ItemStack var7 = new ItemStack(var6);
            return this.inspect(var2, "нож", var3, () -> GunSkinPreview.openItem(var7, var5, 1200, 1.75F));
         } else {
            return false;
         }
      } else {
         return var4 == null ? false : this.inspect(var2, var4.gunName(), var3, () -> GunSkinPreview.openSkin(var4.gunId(), var4.tag(), 1200, 1.75F));
      }
   }

   boolean inspectGun(String var1, String var2, String var3, String var4, int var5) {
      return var1 != null && !var1.isEmpty() ? this.inspect(var3, var4, var5, () -> GunSkinPreview.openSkin(var1, var2, 1200, 1.75F)) : false;
   }

   boolean inspectMask(LookFaceMasks.Mask var1, int var2) {
      if (var1 == null) {
         return false;
      } else {
         LookAccessories.Accessory var3 = LookAccessories.byId(var1.accessoryId());
         return var3 == null ? false : this.inspect(var1.name(), "маска", var2, () -> GunSkinPreview.openModels(var3.models(), var1.accessoryId(), 900, 1.2F));
      }
   }

   private boolean inspect(String var1, String var2, int var3, Supplier<GunSkinPreview> var4) {
      this.closeInspect();
      this.inspectTitle = var1 == null ? "" : var1;
      this.inspectSub = var2 == null ? "" : var2;
      this.inspectColor = var3 == 0 ? -2307672 : var3;
      this.inspectOpen = var4;
      this.inspectIn = 0.0F;
      uiSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.2F, 0.3F);
      return true;
   }

   @Override
   protected boolean backInApp() {
      if (!this.inspecting()) {
         return super.backInApp();
      } else {
         this.closeInspect();
         return true;
      }
   }

   void closeInspect() {
      if (this.inspectView != null && GunSkinPreview.current() == this.inspectView) {
         GunSkinPreview.close();
      }

      this.inspectView = null;
      this.inspectOpen = null;
   }

   void drawInspect() {
      if (this.inspectOpen != null) {
         if (this.inspectView == null || GunSkinPreview.current() != this.inspectView) {
            this.inspectView = this.inspectOpen.get();
         }

         this.popupLayer();
         this.inspectIn = Math.min(1.0F, this.inspectIn + this.dt / 0.28F);
         float var1 = 1.0F - (float)Math.pow(1.0F - this.inspectIn, 3.0);
         this.fill(0.1F, 0.0F, this.W, this.H, alphaOf(-16777216, 0.82F * var1));
         this.absorb(0.0F, 0.0F, this.W, this.H, this::closeInspect);
         float var2 = Math.min(this.W - 60.0F, 1100.0F);
         float var3 = Math.min(this.H - 60.0F, 640.0F);
         float var4 = (this.W - var2) / 2.0F;
         float var5 = (this.H - var3) / 2.0F + (1.0F - var1) * 30.0F;
         this.absorb(var4, var5, var4 + var2, var5 + var3, () -> {});
         this.panel(var4, var5, var4 + var2, var5 + var3, -15462130, -11911373);
         this.fill(var4, var5, var4 + var2, var5 + 3.0F, this.inspectColor);
         this.textMid(this.fit(this.inspectTitle, 24.0F, var2 - 260.0F), var4 + 24.0F, var5 + 36.0F, 24.0F, -1055018, 0);
         if (!this.inspectSub.isEmpty()) {
            this.textMid(this.fit(this.inspectSub, 16.0F, var2 - 260.0F), var4 + 24.0F, var5 + 66.0F, 16.0F, -6056318, 0);
         }

         this.btn(
            "Закрыть", var4 + var2 - 150.0F, var5 + 22.0F, var4 + var2 - 20.0F, var5 + 62.0F, -14936044, -1055018, 16.0F, "inspect:close", this::closeInspect
         );
         float var6 = var4 + 20.0F;
         float var7 = var5 + 90.0F;
         float var8 = var4 + var2 - 20.0F;
         float var9 = var5 + var3 - 56.0F;
         this.wedge(
            (var6 + var8) / 2.0F,
            (var7 + var9) / 2.0F,
            Math.min(var8 - var6, var9 - var7) * 0.62F,
            0.0F,
            360.0F,
            alphaOf(this.inspectColor, 0.22F),
            alphaOf(this.inspectColor, 0.0F)
         );
         GunSkinPreview var10 = this.inspectView;
         if (var10 == null) {
            this.textMid("3D-вид недоступен", (var6 + var8) / 2.0F, (var7 + var9) / 2.0F, 16.0F, -6056318, 1);
         } else {
            var10.touch();
            float var11 = var8 - var6;
            float var12 = var9 - var7;
            float var13 = Math.min(var11, var12 * var10.w / var10.h);
            float var14 = var13 * var10.h / var10.w;
            float var15 = (var6 + var8 - var13) / 2.0F;
            float var16 = (var7 + var9 - var14) / 2.0F;
            int var17 = var10.viewTexture();
            if (var17 == 0) {
               this.textMid("Готовим модель…", (var6 + var8) / 2.0F, (var7 + var9) / 2.0F, 16.0F, -6056318, 1);
            } else {
               this.texId(var17, var15, var16, var15 + var13, var16 + var14, alphaOf(-1, var1));
            }

            this.mark("inspect:view", var6, var7, var8, var9);
            this.click(var6, var7, var8, var9, () -> {});
            this.wheel(var6, var7, var8, var9, var1x -> var10.zoomBy(var1x > 0 ? 1.12F : 0.89285713F));
            float var18 = this.mx - this.inspectMx;
            float var19 = this.my - this.inspectMy;
            if (!var10.fitting && this.isPressed(var6, var7, var8, var9)) {
               int var20 = this.heldButton();
               if (var20 == 1 || var20 == 2) {
                  var10.pan(var18 / var13 * var10.w, var19 / var14 * var10.h);
               } else if (var20 == 0 && (var18 != 0.0F || var19 != 0.0F)) {
                  var10.rotate(var18, var19);
               }
            } else if (!var10.fitting && this.heldButton() < 0) {
               var10.rotate(this.dt * 10.0F, 0.0F);
            }
         }

         this.inspectMx = this.mx;
         this.inspectMy = this.my;
         this.textMid("Левая кнопка вращает, правая двигает, колесо приближает", var4 + 24.0F, var5 + var3 - 29.0F, 15.0F, -8227222, 0);
         if (var10 != null) {
            this.btn(
               "Сбросить вид",
               var4 + var2 - 170.0F,
               var5 + var3 - 48.0F,
               var4 + var2 - 20.0F,
               var5 + var3 - 10.0F,
               -14936044,
               -1055018,
               15.0F,
               "inspect:reset",
               var10::refit
            );
         }

         this.baseLayer();
      }
   }

   void receiptSlip() {
      DonateApp.Receipt var1 = DonateApp.receipt;
      if (var1 != null) {
         this.popupLayer();
         this.fill(0.1F, 0.0F, this.W, this.H, -805306368);
         this.absorb(0.0F, 0.0F, this.W, this.H, () -> {});
         float var2 = Math.min(this.W - 80.0F, 560.0F);
         float var3 = Math.min(this.H - 40.0F, 640.0F);
         float var4 = (this.W - var2) / 2.0F;
         float var5 = (this.H - var3) / 2.0F;
         float var6 = var4 + var2;
         float var7 = var5 + var3;
         int var8 = -990520;
         int var9 = -15068147;
         int var10 = -8754606;
         this.fill(var4 + 6.0F, var5 + 8.0F, var6 + 6.0F, var7 + 8.0F, 1711276032);
         this.fill(var4, var5, var6, var7, var8);

         for (float var11 = var4; var11 < var6; var11 += 12.0F) {
            this.fill(var11, var5 - 4.0F, var11 + 6.0F, var5, var8);
            this.fill(var11 + 6.0F, var7, var11 + 12.0F, var7 + 4.0F, var8);
         }

         float var18 = var4 + 28.0F;
         float var12 = var6 - 28.0F;
         float var13 = var5 + 34.0F;
         this.textMid("FRONTPOLE · МАРКЕТ", (var4 + var6) / 2.0F, var13, 13.0F, var10, 1);
         var13 += 30.0F;
         this.textMid("ЧЕК ЗАКАЗА #" + var1.no(), (var4 + var6) / 2.0F, var13, 24.0F, var9, 1);
         var13 += 26.0F;
         this.textMid(dateOf(var1.at()) + " МСК", (var4 + var6) / 2.0F, var13, 12.0F, var10, 1);
         var13 += 22.0F;
         this.dashes(var18, var12, var13, var10);
         var13 += 22.0F;
         var13 = this.receiptRow("ИГРОК", var1.name(), var18, var12, var13, var9, var10);
         var13 = this.receiptRow("ТОВАР", var1.title(), var18, var12, var13, var9, var10);
         var13 = this.receiptRow("МОДЕЛЬ", var1.model(), var18, var12, var13, var9, var10);
         this.textMid("ОПИСАНИЕ", var18, var13, 12.0F, var10, 0);
         var13 += 20.0F;

         for (String var15 : this.wrap(var1.text(), 13.0F, var12 - var18)) {
            if (var13 > var7 - 220.0F) {
               break;
            }

            this.textMid(var15, var18, var13, 13.0F, var9, 0);
            var13 += 18.0F;
         }

         var13 += 6.0F;
         this.dashes(var18, var12, var13, var10);
         var13 += 24.0F;
         this.textMid("ОПЛАЧЕНО", var18, var13, 14.0F, var9, 0);
         this.textMid(String.format(Locale.US, "%,d", var1.coins()) + " FP", var12, var13, 20.0F, var9, 2);
         var13 += 26.0F;
         this.textMid("КОД ПРОВЕРКИ", var18, var13, 12.0F, var10, 0);
         this.textMid(var1.code(), var12, var13, 16.0F, var9, 2);
         var13 += 22.0F;
         this.dashes(var18, var12, var13, var10);
         float var31 = var7 - 150.0F;

         for (String var16 : this.wrap(
            "Отправьте этот чек в Telegram @pipkas15 или репортом на сайте, чтобы ваш заказ оформили и сделали. Можно и в игре: клавиша Y, «Обращение».",
            13.0F,
            var12 - var18
         )) {
            this.textMid(var16, var18, var31, 13.0F, var9, 0);
            var31 += 18.0F;
         }

         float var33 = var7 - 66.0F;
         float var34 = var7 - 24.0F;
         float var17 = (var18 + var12) / 2.0F;
         this.btn("СКОПИРОВАТЬ ЧЕК", var18, var33, var17 - 6.0F, var34, -14015716, -1055018, 14.0F, "receipt:copy", () -> {
            Minecraft.getInstance().keyboardHandler.setClipboard(receiptText(var1));
            this.say("Чек скопирован: вставьте его в Telegram @pipkas15 или в репорт на сайте", true);
         });
         this.btn("ГОТОВО", var17 + 6.0F, var33, var12, var34, -998837, -16777216, 14.0F, "receipt:close", () -> DonateApp.receipt = null);
         this.baseLayer();
      }
   }

   float receiptRow(String var1, String var2, float var3, float var4, float var5, int var6, int var7) {
      this.textMid(var1, var3, var5, 12.0F, var7, 0);
      this.textMid(this.fit(var2, 15.0F, var4 - var3 - 110.0F), var4, var5, 15.0F, var6, 2);
      return var5 + 26.0F;
   }

   void dashes(float var1, float var2, float var3, int var4) {
      for (float var5 = var1; var5 < var2; var5 += 10.0F) {
         this.fill(var5, var3, Math.min(var2, var5 + 5.0F), var3 + 1.5F, var4);
      }
   }

   static String dateOf(long var0) {
      return DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.of("Europe/Moscow")).format(Instant.ofEpochMilli(var0));
   }

   static String receiptText(DonateApp.Receipt var0) {
      return "ЧЕК ЗАКАЗА № "
         + var0.no()
         + " · FrontPole\nДата: "
         + dateOf(var0.at())
         + " МСК\nИгрок: "
         + var0.name()
         + "\nТовар: "
         + var0.title()
         + "\nМодель: "
         + var0.model()
         + "\nОписание: "
         + var0.text()
         + "\nОплачено: "
         + var0.coins()
         + " FP\nКод проверки: "
         + var0.code()
         + "\nОтправьте этот чек в Telegram @pipkas15 или репортом на сайте (можно и в игре: Y → «Обращение»), чтобы заказ оформили и сделали.";
   }

   interface OnTab {
      void go(int var1);
   }
}
