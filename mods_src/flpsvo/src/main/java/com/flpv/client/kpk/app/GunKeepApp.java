package com.flpv.client.kpk.app;

import com.flpv.client.gunskin.GunSkinPreview;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.FriendlyByteBuf;

public final class GunKeepApp extends StyledApp {
   static final List<GunKeepApp.Gun> GUNS = new ArrayList<>();
   static int coins;
   static boolean known;
   static boolean enabled = true;
   static String resultText = "";
   static boolean resultOk;
   static boolean resultFresh;
   private static final int[] TIER_COLORS = new int[]{-7436424, -7362164, -7690572, -6442897, -8413248, -3112605, -4875578};
   private static final int QUIET = -8227222;
   private static final int OK = -7552913;
   private static final int PICK = -14015977;
   private float pollIn;
   private float scroll;
   private String selected = "";
   private GunSkinPreview live;
   private String liveGun = "";
   private float liveMx;
   private float liveMy;

   public GunKeepApp(Runnable var1) {
      super(var1);
      known = false;
      AppsClient.send("gkeep", 1);
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 2) {
         resultOk = var1.readBoolean();
         resultText = var1.readUtf(120);
         resultFresh = true;
      } else if (var0 == 1) {
         int var2 = Math.min(60, var1.readVarInt());
         GUNS.clear();

         for (int var3 = 0; var3 < var2; var3++) {
            String var4 = var1.readUtf(80);
            String var5 = var1.readUtf(60);
            int var6 = var1.readVarInt();
            String var7 = var1.readUtf(12);
            float var8 = var1.readFloat();
            int var9 = var1.readVarInt();
            boolean var10 = var1.readBoolean();
            GUNS.add(new GunKeepApp.Gun(var4, var5, var6, var7, var8, var9, var10));
         }

         coins = var1.readInt();
         enabled = var1.readBoolean();
         known = true;
      }
   }

   @Override
   protected void update(float var1) {
      if (resultFresh) {
         resultFresh = false;
         this.say(resultText, resultOk);
      }

      this.pollIn -= var1;
      if (this.pollIn <= 0.0F) {
         this.pollIn = 5.0F;
         AppsClient.send("gkeep", 1);
      }
   }

   private static String num(long var0) {
      return SheetApp.num(var0);
   }

   private static String dmg(float var0) {
      return var0 == Math.rint(var0) ? Integer.toString((int)var0) : String.format(Locale.US, "%.1f", var0);
   }

   private void drawGun(String var1, float var2, float var3, float var4, float var5) {
      String var6 = "{GunId:\"" + var1 + "\"}";
      int var7 = ItemIcons.texture("tacz:modern_kinetic_gun", var6);
      float var8 = Math.min(var4 - var2, var5 - var3);
      float var9 = (var2 + var4) / 2.0F;
      float var10 = (var3 + var5) / 2.0F;
      if (var7 != 0) {
         this.texId(var7, var9 - var8 / 2.0F, var10 - var8 / 2.0F, var9 + var8 / 2.0F, var10 + var8 / 2.0F, -1);
      } else if (ItemIcons.failed("tacz:modern_kinetic_gun", var6)) {
         this.textMid("?", var9, var10, 24.0F, -6056318, 1);
      }
   }

   private void drawView(GunKeepApp.Gun var1, float var2, float var3, float var4, float var5) {
      int var6 = TIER_COLORS[Math.max(0, Math.min(TIER_COLORS.length - 1, var1.tier()))];
      float var7 = (var2 + var4) / 2.0F;
      this.textMid(this.fit(var1.name(), 24.0F, var4 - var2 - 36.0F - 90.0F), var2 + 18.0F, var3 + 30.0F, 24.0F, -1055018, 0);
      this.textMid("тир " + var1.tier(), var4 - 18.0F, var3 + 30.0F, 17.0F, var6, 2);
      this.textMid((var1.label().isEmpty() ? "урон " : var1.label() + ", урон ") + dmg(var1.damage()), var2 + 18.0F, var3 + 60.0F, 16.0F, -6056318, 0);
      float var8 = var4 - var2 - 36.0F;
      float var9 = Math.min(var5 - var3 - 220.0F, var8 / 1.4F);
      if (var9 > 60.0F) {
         float var10 = var2 + 18.0F;
         float var11 = var3 + 84.0F;
         float var12 = var10 + var8;
         float var13 = var11 + var9;
         this.fill(var10, var11, var12, var13, -15725301);
         this.wedge((var10 + var12) / 2.0F, (var11 + var13) / 2.0F, Math.min(var8, var9) * 0.62F, 0.0F, 360.0F, 603979776 | var6 & 16777215, var6 & 16777215);
         this.outline(var10, var11, var12, var13, 1.0F, -13423838);
         this.liveView(var1, var10, var11, var12, var13, var6);
      }

      float var14 = var5 - 40.0F;
      this.coin(var2 + 32.0F, var14, 30.0F);
      this.textMid(num(var1.price()), var2 + 56.0F, var14, 26.0F, -998837, 0);
      float var15 = var4 - 18.0F;
      float var16 = Math.max(var2 + 190.0F, var15 - 200.0F);
      String var17 = var1.id();
      if (var1.owned()) {
         this.dead("Куплено", var16, var14 - 22.0F, var15, var14 + 22.0F, -7552913, 17.0F);
      } else if (coins < var1.price()) {
         this.dead("Не хватает FP", var16, var14 - 22.0F, var15, var14 + 22.0F, -8227222, 17.0F);
      } else {
         this.btn(
            "Купить",
            var16,
            var14 - 22.0F,
            var15,
            var14 + 22.0F,
            -2307672,
            -15068147,
            18.0F,
            "gk:" + var17,
            () -> AppsClient.send("gkeep", 2, var1x -> var1x.writeUtf(var17, 80))
         );
      }
   }

   private void liveView(GunKeepApp.Gun var1, float var2, float var3, float var4, float var5, int var6) {
      float var7 = var4 - var2;
      float var8 = var5 - var3;
      int var9 = 0;
      if (!this.inspecting()) {
         if (this.live == null || GunSkinPreview.current() != this.live || !this.liveGun.equals(var1.id())) {
            this.live = GunSkinPreview.openSkin(var1.id(), null, 900, var7 / var8);
            this.liveGun = var1.id();
         }

         if (this.live != null) {
            this.live.touch();
            var9 = this.live.viewTexture();
            float var10 = this.mx - this.liveMx;
            float var11 = this.my - this.liveMy;
            if (this.live.fitting || !this.isPressed(var2, var3, var4, var5) || this.heldButton() != 0 || var10 == 0.0F && var11 == 0.0F) {
               if (!this.live.fitting && this.heldButton() < 0) {
                  this.live.rotate(this.dt * 14.0F, 0.0F);
               }
            } else {
               this.live.rotate(var10, var11);
            }

            this.wheel(var2, var3, var4, var5, var1x -> this.live.zoomBy(var1x > 0 ? 1.12F : 0.89285713F));
         }
      }

      this.liveMx = this.mx;
      this.liveMy = this.my;
      if (var9 != 0) {
         float var15 = Math.min(var7, var8 * this.live.w / this.live.h);
         float var18 = var15 * this.live.h / this.live.w;
         float var12 = (var2 + var4 - var15) / 2.0F;
         float var13 = (var3 + var5 - var18) / 2.0F;
         this.texId(var9, var12, var13, var12 + var15, var13 + var18, -1);
      } else {
         String var16 = "{GunId:\"" + var1.id() + "\"}";
         int var19 = ItemIcons.textureLarge("tacz:modern_kinetic_gun", var16);
         float var21 = Math.min(var7, var8);
         float var22 = (var2 + var4) / 2.0F;
         float var14 = (var3 + var5) / 2.0F;
         if (var19 != 0) {
            this.texId(var19, var22 - var21 / 2.0F, var14 - var21 / 2.0F, var22 + var21 / 2.0F, var14 + var21 / 2.0F, -1);
         } else {
            this.textMid("Готовим модель…", var22, var14, 16.0F, -6056318, 1);
         }
      }

      this.mark("gk:view", var2, var3, var4, var5);
      this.textMid("крутите мышью, колесо приближает", var2 + 12.0F, var5 - 15.0F, 14.0F, -8227222, 0);
      String var17 = var1.id();
      String var20 = var1.name();
      this.btn(
         "Осмотреть",
         var4 - 128.0F,
         var3 + 10.0F,
         var4 - 10.0F,
         var3 + 44.0F,
         -14936044,
         -1055018,
         15.0F,
         "gk:inspect",
         () -> this.inspectGun(var17, null, var20, "тир " + var1.tier() + ", урон " + dmg(var1.damage()), var6)
      );
   }

   @Override
   protected void draw() {
      this.setModal(this.inspecting());
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -15856630);
      float var1 = this.headline("Невыпадающее оружие");
      if (known) {
         this.headSay(
            "купленный ствол не выпадает при смерти, до конца вайпа", var1 - 20.0F, this.headValue(num(coins) + " FP", "у вас", -998837, this.W - 22.0F)
         );
      }

      if (!known) {
         if (AppsClient.outdated("gkeep")) {
            this.versionNotice(this.W / 2.0F, this.H / 2.0F - 40.0F, Math.min(this.W - 36.0F, 560.0F));
         } else {
            this.textMid("Загрузка…", this.W / 2.0F, this.H / 2.0F, 18.0F, -6056318, 1);
         }

         this.drawToast();
      } else {
         float var2 = 78.0F;
         float var3 = this.H - 48.0F;
         float var4 = Math.min(520.0F, (this.W - 36.0F) * 0.42F);
         float var5 = this.W - 18.0F - var4 - 12.0F;
         this.panel(18.0F, var2, var5, var3, -15265008, -13423838);
         this.panel(var5 + 12.0F, var2, this.W - 18.0F, var3, -15265008, -13423838);
         if (GUNS.isEmpty()) {
            this.textMid(enabled ? "Ваша сторона ещё ничего не изучила" : "Покупка сейчас отключена", this.W / 2.0F, (var2 + var3) / 2.0F, 18.0F, -6056318, 1);
         } else {
            GunKeepApp.Gun var6 = GUNS.get(0);

            for (GunKeepApp.Gun var8 : GUNS) {
               if (var8.id().equals(this.selected)) {
                  var6 = var8;
               }
            }

            float var23 = 64.0F;
            float var24 = var2 + 8.0F;
            float var9 = var3 - 8.0F;
            float var10 = Math.max(0.0F, GUNS.size() * var23 - (var9 - var24));
            this.scroll = Math.max(0.0F, Math.min(var10, this.scroll));
            this.wheel(18.0F, var24, var5, var9, var2x -> this.scroll -= var2x * var23);
            this.clip(18.0F, var24, var5 - 8.0F, var9);

            for (int var11 = 0; var11 < GUNS.size(); var11++) {
               GunKeepApp.Gun var12 = GUNS.get(var11);
               float var13 = var24 + var11 * var23 - this.scroll;
               float var14 = var13 + var23 / 2.0F;
               if (!(var13 + var23 < var24) && !(var13 > var9)) {
                  boolean var15 = var12.id().equals(var6.id());
                  int var16 = TIER_COLORS[Math.max(0, Math.min(TIER_COLORS.length - 1, var12.tier()))];
                  boolean var17 = this.over(24.0F, var13, var5 - 14.0F, var13 + var23 - 4.0F);
                  this.fill(24.0F, var13, var5 - 14.0F, var13 + var23 - 4.0F, var15 ? -14015977 : (var17 ? -14607595 : -14936044));
                  this.outline(24.0F, var13, var5 - 14.0F, var13 + var23 - 4.0F, var15 ? 2.0F : 1.0F, var15 ? -998837 : (var17 ? -4217476 : -13423838));
                  this.textMid("тир " + var12.tier(), 38.0F, var14 - 2.0F, 15.0F, var16, 0);
                  float var18 = var5 - 130.0F;
                  float var19 = 92.0F;
                  float var20 = var19 + 112.0F;
                  this.drawGun(var12.id(), var19, var13 + 4.0F, var20, var13 + var23 - 8.0F);
                  float var21 = var20 + 14.0F;
                  this.textMid(this.fit(var12.name(), 18.0F, var18 - var21 - 10.0F), var21, var14 - 13.0F, 18.0F, -1055018, 0);
                  this.textMid((var12.label().isEmpty() ? "урон " : var12.label() + ", урон ") + dmg(var12.damage()), var21, var14 + 10.0F, 14.0F, -6056318, 0);
                  if (var12.owned()) {
                     this.textMid("куплено", var5 - 28.0F, var14 - 2.0F, 16.0F, -7552913, 2);
                  } else {
                     this.coin(var18 + 12.0F, var14 - 2.0F, 24.0F);
                     this.textMid(num(var12.price()), var5 - 28.0F, var14 - 2.0F, 19.0F, -998837, 2);
                  }

                  String var22 = var12.id();
                  if (var13 >= var24 - var23 / 2.0F && var13 + var23 <= var9 + var23 / 2.0F) {
                     this.click(24.0F, var13, var5 - 14.0F, var13 + var23 - 4.0F, () -> this.selected = var22);
                  }
               }
            }

            this.unclip();
            this.scroller(var5 - 7.0F, var24, var9, var9 - var24, GUNS.size() * var23, var10 <= 0.0F ? 0.0F : this.scroll / var10);
            this.drawView(var6, var5 + 12.0F, var2, this.W - 18.0F, var3);
         }

         this.textMid(
            this.fit("Ствол выдаётся сразу и остаётся у вас после смерти, пока лежит в вашем инвентаре", 15.0F, this.W - 36.0F - 8.0F),
            22.0F,
            this.H - 24.0F,
            15.0F,
            -6056318,
            0
         );
         this.drawInspect();
         this.drawToast();
      }
   }

   record Gun(String id, String name, int tier, String label, float damage, int price, boolean owned) {
   }
}
