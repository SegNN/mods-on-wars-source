package com.flpv.client.gui.work;

import com.flpv.client.gui.economy.PixelIcons;
import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.gunskin.GunSkinPreview;
import com.flpv.client.kpk.app.ItemIcons;
import com.tacz.guns.api.TimelessAPI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public abstract class ShopWindow extends WorkWindow {
   private static final float TILE_H = 156.0F;
   private static final float GAP = 10.0F;
   private static final float NAME_H = 34.0F;
   protected ShopWindow.Good pick;
   protected int times = 1;
   protected int money;
   protected int cups = -1;
   protected String said = "";
   protected boolean saidOk = true;
   protected long saidAt;
   private float shownMoney = -1.0F;
   private float shownCups = -1.0F;
   private float scrollTo;
   private float scrollAt;
   private float lineX;
   private float lineW = -1.0F;
   private GunSkinPreview gun;
   private String gunId = "";
   private float gunAspect;
   private float lastMx;
   private float lastMy;
   private boolean touched;
   private boolean airy;
   private Map<String, String> calibres = Map.of();
   private long calibresAt;

   protected ShopWindow(Runnable var1) {
      super(var1);
   }

   protected abstract String about(ShopWindow.Good var1);

   protected abstract void buy(ShopWindow.Good var1, int var2);

   static String tagged(ItemStack var0, String var1) {
      CompoundTag var2 = var0.getTag();
      return var2 == null ? "" : var2.getString(var1);
   }

   protected String fits(ShopWindow.Good var1) {
      String var2 = tagged(var1.stack(), "AmmoId");
      if (var2.isEmpty()) {
         return "";
      } else {
         long var3 = System.currentTimeMillis();
         if (var3 - this.calibresAt > 1000L) {
            this.calibresAt = var3;
            LinkedHashMap var5 = new LinkedHashMap();
            LocalPlayer var6 = Minecraft.getInstance().player;
            if (var6 != null) {
               for (ItemStack var8 : var6.getInventory().items) {
                  ResourceLocation var9 = ResourceLocation.tryParse(tagged(var8, "GunId"));
                  if (!var8.isEmpty() && var9 != null && !var9.getPath().isEmpty()) {
                     TimelessAPI.getClientGunIndex(var9).ifPresent(var1x -> {
                        String var2x = String.valueOf(var1x.getGunData().getAmmoId());
                        String var3x = I18n.get(var1x.getName(), new Object[0]);
                        String var4 = (String)var5.get(var2x);
                        if (var4 == null) {
                           var5.put(var2x, var3x);
                        } else if (!var4.contains(var3x)) {
                           var5.put(var2x, var4 + ", " + var3x);
                        }
                     });
                  }
               }
            }

            this.calibres = var5;
         }

         return this.calibres.getOrDefault(var2, "");
      }
   }

   protected static int has(ShopWindow.Good var0) {
      LocalPlayer var1 = Minecraft.getInstance().player;
      if (var1 == null) {
         return 0;
      } else {
         int var2 = 0;
         CompoundTag var3 = var0.stack().getTag();

         for (ItemStack var5 : var1.getInventory().items) {
            if (var5.is(var0.stack().getItem()) && (var3 == null || var3.isEmpty() || same(var3, var5.getTag()))) {
               var2 += var5.getCount();
            }
         }

         return var2;
      }
   }

   private static boolean same(CompoundTag var0, CompoundTag var1) {
      for (String var5 : new String[]{"AmmoId", "GunId", "AttachmentId"}) {
         if (var0.contains(var5)) {
            return var1 != null && var0.getString(var5).equals(var1.getString(var5));
         }
      }

      return var0.equals(var1);
   }

   protected boolean enough(ShopWindow.Good var1, int var2) {
      return var1.left() != 0 && this.money >= (long)var1.dollars() * var2 && (var1.trophies() == 0 || this.cups >= var1.trophies() * var2);
   }

   protected void choose(ShopWindow.Good var1) {
      FLPVMenusDesign.playClickSound();
      if (this.pick == null || !this.pick.key().equals(var1.key())) {
         this.times = 1;
      }

      this.pick = var1;
   }

   protected void keepPick(List<ShopWindow.Good> var1) {
      ShopWindow.Good var2 = null;
      if (this.pick != null) {
         for (ShopWindow.Good var4 : var1) {
            if (var4.key().equals(this.pick.key())) {
               var2 = var4;
            }
         }
      }

      if (var2 == null) {
         this.times = 1;
         var2 = var1.isEmpty() ? null : (ShopWindow.Good)var1.get(0);
      } else if (ItemStack.matches(var2.stack(), this.pick.stack())) {
         var2 = new ShopWindow.Good(var2.key(), this.pick.stack(), var2.count(), var2.name(), var2.dollars(), var2.trophies(), var2.left(), var2.pic());
      }

      this.pick = var2;
   }

   protected void answer(boolean var1, String var2) {
      this.said = var2;
      this.saidOk = var1;
      this.saidAt = System.currentTimeMillis();
   }

   protected void toTop() {
      this.scrollTo = this.scrollAt = 0.0F;
   }

   @Override
   protected void headRight(float var1, float var2) {
      float var3 = 1.0F - (float)Math.exp(-this.dt * 10.0F);
      this.shownMoney = !(this.shownMoney < 0.0F) && !(Math.abs(this.money - this.shownMoney) < 1.0F)
         ? this.shownMoney + (this.money - this.shownMoney) * var3
         : this.money;
      String var4 = num(Math.round(this.shownMoney)) + " $";
      this.textMid(var4, var1, var2 + 1.0F, 21.0F, -998837, 2);
      if (this.cups >= 0) {
         this.shownCups = !(this.shownCups < 0.0F) && !(Math.abs(this.cups - this.shownCups) < 1.0F)
            ? this.shownCups + (this.cups - this.shownCups) * var3
            : this.cups;
         float var5 = var1 - this.tw(var4, 21.0F) - 26.0F;
         String var6 = num(Math.round(this.shownCups));
         this.textMid(var6, var5, var2 + 1.0F, 21.0F, -990520, 2);
         this.cup(var5 - this.tw(var6, 21.0F) - 28.0F, var2 - 10.0F, 1.25F, -2307672);
      }
   }

   protected void cup(float var1, float var2, float var3, int var4) {
      this.pixelArt(PixelIcons.of("trophy"), var1, var2, var3, var4);
   }

   protected void tabs(String[] var1, String[] var2, int[] var3, int var4, IntConsumer var5, float var6, float var7, float var8) {
      float var9 = 18.0F;
      float var10 = 34.0F;

      while (true) {
         float var11 = -var10;

         for (int var12 = 0; var12 < var1.length; var12++) {
            var11 += this.tw(var1[var12], var9) + (var3[var12] < 0 ? 0.0F : 7.0F + this.tw(String.valueOf(var3[var12]), 14.0F)) + var10;
         }

         if (var11 <= var7 - var6 || var9 <= 13.0F) {
            float var20 = var6;
            float var13 = var6;
            float var14 = 0.0F;

            for (int var15 = 0; var15 < var1.length; var15++) {
               int var16 = var15;
               float var17 = this.tw(var1[var15], var9);
               float var18 = var3[var15] < 0 ? 0.0F : 7.0F + this.tw(String.valueOf(var3[var15]), 14.0F);
               boolean var19 = this.click(var20 - var10 / 2.0F, var8 - 20.0F, var20 + var17 + var18 + var10 / 2.0F, var8 + 20.0F, () -> {
                  if (var16 != var4) {
                     FLPVMenusDesign.playClickSound();
                     var5.accept(var16);
                  }
               });
               this.mark(var2[var15], var20 - var10 / 2.0F, var8 - 20.0F, var20 + var17 + var18 + var10 / 2.0F, var8 + 20.0F);
               this.textMid(var1[var15], var20, var8, var9, mix(-5003631, -923173, this.ease(8300 + var15, var19 || var4 == var15)), 0);
               if (var18 > 0.0F) {
                  this.textMid(String.valueOf(var3[var15]), var20 + var17 + 7.0F, var8 + 1.0F, 14.0F, var4 == var15 ? -998837 : -8161174, 0);
               }

               if (var4 == var15) {
                  var13 = var20;
                  var14 = var17;
               }

               var20 += var17 + var18 + var10;
            }

            float var21 = this.lineW < 0.0F ? 1.0F : 1.0F - (float)Math.exp(-this.dt * 16.0F);
            this.lineX = this.lineW < 0.0F ? var13 : this.lineX + (var13 - this.lineX) * var21;
            this.lineW = Math.max(0.0F, this.lineW) + (var14 - Math.max(0.0F, this.lineW)) * var21;
            this.fill(var6, var8 + 20.0F, var7, var8 + 21.0F, -12963544);
            this.fill(this.lineX, var8 + 18.0F, this.lineX + this.lineW, var8 + 21.0F, -998837);
            return;
         }

         var9 -= 0.5F;
         var10 = Math.max(16.0F, var10 - 2.0F);
      }
   }

   protected void grid(List<ShopWindow.Part> var1, float var2, float var3, float var4, float var5, float var6, boolean var7) {
      float var8 = var4 - 13.0F;
      int var9 = Math.max(2, (int)((var8 - var2 + 10.0F) / (var6 + 10.0F)));
      float var10 = (var8 - var2 - 10.0F * (var9 - 1)) / var9;
      float var11 = -10.0F;

      for (ShopWindow.Part var13 : var1) {
         var11 += (var13.name().isEmpty() ? 0.0F : 34.0F) + rows(var13, var9) * 166.0F;
      }

      float var20 = Math.max(0.0F, var11 - (var5 - var3));
      this.wheel(var2, var3, var4, var5, var1x -> this.scrollTo -= var1x * 166.0F);
      this.scrollTo = Math.max(0.0F, Math.min(var20, this.scrollTo));
      this.scrollAt = this.scrollAt + (this.scrollTo - this.scrollAt) * (1.0F - (float)Math.exp(-this.dt * 15.0F));
      if (Math.abs(this.scrollTo - this.scrollAt) < 0.4F) {
         this.scrollAt = this.scrollTo;
      }

      this.clip(var2 - 2.0F, var3, var4, var5);
      float var21 = var3 - this.scrollAt;
      int var14 = 0;

      for (ShopWindow.Part var16 : var1) {
         if (!var16.name().isEmpty()) {
            if (var21 + 34.0F > var3 && var21 < var5) {
               this.textMid(var16.name(), var2, var21 + 13.0F, 16.5F, -5003631, 0);
               this.fill(var2 + this.tw(var16.name(), 16.5F) + 14.0F, var21 + 13.0F, var8, var21 + 14.0F, -12963544);
            }

            var21 += 34.0F;
         }

         for (int var17 = 0; var17 < var16.goods().size(); var14++) {
            float var18 = var2 + var17 % var9 * (var10 + 10.0F);
            float var19 = var21 + var17 / var9 * 166.0F;
            if (var19 + 156.0F > var3 && var19 < var5) {
               this.tile(var16.goods().get(var17), var14, var18, var19, var18 + var10, var19 + 156.0F, var7);
            }

            var17++;
         }

         var21 += rows(var16, var9) * 166.0F;
      }

      this.unclip();
      this.scroller(var4 - 3.0F, var3, var5, var5 - var3, var11, var20 <= 0.0F ? 0.0F : this.scrollAt / var20);
   }

   private static int rows(ShopWindow.Part var0, int var1) {
      return (var0.goods().size() + var1 - 1) / var1;
   }

   private void tile(ShopWindow.Good var1, int var2, float var3, float var4, float var5, float var6, boolean var7) {
      boolean var8 = this.pick != null && this.pick.key().equals(var1.key());
      boolean var9 = var7 || this.enough(var1, 1);
      float var10 = this.ease(8400 + var2, this.click(var3, var4, var5, var6, () -> this.choose(var1)));
      float var11 = (var3 + var5) / 2.0F;
      this.card(var3, var4, var5, var6, var8, var10);
      this.mark("good:" + var1.key(), var3, var4, var5, var6);
      this.mark("good#" + var2, var3, var4, var5, var6);
      this.still(var1, var11, var4 + 53.0F, 74.0F + 6.0F * var10, var9 ? -1 : -6055024);
      if (var1.count() > 1) {
         this.textMid("×" + var1.count(), var5 - 10.0F, var4 + 18.0F, 14.5F, -5003631, 2);
      }

      if (!this.fits(var1).isEmpty()) {
         this.circle(var3 + 15.0F, var4 + 18.0F, 4.0F, -7552913);
         if (var5 - var3 > 150.0F) {
            this.textMid("подходит", var3 + 24.0F, var4 + 18.0F, 13.0F, -7552913, 0);
         }
      }

      List var12 = this.wrap(var1.name(), 15.0F, var5 - var3 - 16.0F);
      if (var12.size() == 1) {
         this.textMid((String)var12.get(0), var11, var4 + 110.0F, 15.0F, -923173, 1);
      } else {
         this.textMid((String)var12.get(0), var11, var4 + 101.0F, 15.0F, -923173, 1);
         this.textMid(
            var12.size() == 2 ? (String)var12.get(1) : this.fit((String)var12.get(1) + " " + (String)var12.get(2), 15.0F, var5 - var3 - 16.0F),
            var11,
            var4 + 118.0F,
            15.0F,
            -923173,
            1
         );
      }

      this.price(var1, var11, var6 - 19.0F, 18.0F, var7);
   }

   private void price(ShopWindow.Good var1, float var2, float var3, float var4, boolean var5) {
      String var6 = (var5 ? "+" : "") + num(var1.dollars()) + " $";
      int var7 = var5 ? -7552913 : (this.money >= var1.dollars() ? -998837 : -2070182);
      if (var1.trophies() <= 0) {
         this.textMid(var6, var2, var3, var4, var7, 1);
      } else {
         String var8 = num(var1.trophies());
         float var9 = this.tw(var6, var4) + 16.0F + 20.0F + this.tw(var8, var4);
         float var10 = var2 - var9 / 2.0F;
         this.textMid(var6, var10, var3, var4, var7, 0);
         var10 += this.tw(var6, var4) + 16.0F;
         int var11 = this.cups >= var1.trophies() ? -990520 : -2070182;
         this.cup(var10 - 2.0F, var3 - 9.0F, 1.1F, var11);
         this.textMid(var8, var10 + 20.0F, var3, var4, var11, 0);
      }
   }

   protected void still(ShopWindow.Good var1, float var2, float var3, float var4, int var5) {
      int var6 = ItemIcons.textureOf(var1.pic(), () -> var1.stack().copy());
      if (var6 != 0) {
         this.texId(var6, var2 - var4 / 2.0F, var3 - var4 / 2.0F, var2 + var4 / 2.0F, var3 + var4 / 2.0F, var5);
      }
   }

   protected float side(ShopWindow.Good var1, float var2, float var3, float var4, float var5) {
      float var6 = var3 + var5;
      this.gradient(var2, var3, var4, var6, -14476010, -14476010, -15791094, -15791094);
      this.outline(var2, var3, var4, var6, 1.0F, -12963544);
      this.stage(var1, var2 + 2.0F, var3 + 2.0F, var4 - 2.0F, var6 - 2.0F);
      var6 += 28.0F;
      List var7 = this.wrap(var1.name(), 23.0F, var4 - var2);

      for (int var8 = 0; var8 < Math.min(2, var7.size()); var6 += 27.0F) {
         this.textMid(
            var8 == 1 && var7.size() > 2 ? this.fit((String)var7.get(1) + " " + (String)var7.get(2), 23.0F, var4 - var2) : (String)var7.get(var8),
            var2,
            var6,
            23.0F,
            -923173,
            0
         );
         var8++;
      }

      String var11 = this.about(var1);
      var6 -= 7.0F;
      return var11.isEmpty() ? var6 : this.words(var11, var2, var6, 15.5F, var4 - var2, 21.0F, 4, -5003631) + 6.0F;
   }

   protected void stage(ShopWindow.Good var1, float var2, float var3, float var4, float var5) {
      float var6 = var4 - var2;
      float var7 = var5 - var3;
      float var8 = (var2 + var4) / 2.0F;
      float var9 = (var3 + var5) / 2.0F;
      this.clip(var2, var3, var4, var5);
      this.wedge(var8, var9, Math.min(var6, var7) * 0.82F, 0.0F, 360.0F, 886884776, 14469544);
      this.unclip();
      String var10 = tagged(var1.stack(), "GunId");
      if (var10.isEmpty()) {
         this.noGun();
         float var16 = Math.min(var6, var7) * 0.96F;
         int var17 = ShopStage.thing(var1.stack(), Math.round(var16 * this.u));
         if (var17 != 0) {
            this.texId(var17, var8 - var16 / 2.0F, var9 - var16 / 2.0F, var8 + var16 / 2.0F, var9 + var16 / 2.0F, -1);
         } else {
            this.still(var1, var8, var9, var16 * 0.8F, -1);
         }
      } else {
         float var11 = var6 / var7;
         if (this.gun == null || GunSkinPreview.current() != this.gun || !var10.equals(this.gunId) || Math.abs(var11 - this.gunAspect) > 0.12F * this.gunAspect
            )
          {
            this.gun = GunSkinPreview.openPlain(var10, var11);
            this.gunId = var10;
            this.gunAspect = var11;
            this.touched = this.airy = false;
         }

         int var12 = 0;
         if (this.gun != null) {
            this.gun.touch();
            var12 = this.gun.viewTexture();
            if (!this.gun.fitting && !this.airy) {
               this.gun.zoomBy(0.88F);
               this.airy = true;
            }

            this.click(var2, var3, var4, var5, () -> {});
            boolean var13 = this.isPressed(var2, var3, var4, var5) && this.heldButton() == 0;
            float var14 = this.mx - this.lastMx;
            float var15 = this.my - this.lastMy;
            if (!var13 || this.gun.fitting || var14 == 0.0F && var15 == 0.0F) {
               if (!this.touched && !this.gun.fitting) {
                  this.gun.rotate(this.dt * 14.0F, 0.0F);
               }
            } else {
               this.touched = true;
               this.gun.rotate(var14, var15);
            }
         }

         this.lastMx = this.mx;
         this.lastMy = this.my;
         if (var12 == 0) {
            this.still(var1, var8, var9, Math.min(var6, var7) * 0.8F, -1);
         } else {
            float var18 = Math.min(var6, var7 * this.gun.w / this.gun.h);
            float var19 = var18 * this.gun.h / this.gun.w;
            this.texId(var12, var8 - var18 / 2.0F, var9 - var19 / 2.0F, var8 + var18 / 2.0F, var9 + var19 / 2.0F, -1);
         }
      }
   }

   private void noGun() {
      if (this.gun != null && GunSkinPreview.current() == this.gun) {
         GunSkinPreview.close();
      }

      this.gun = null;
      this.gunId = "";
   }

   @Override
   protected void onClosed() {
      this.noGun();
      ShopStage.free();
   }

   protected void say(String var1, float var2, float var3, float var4) {
      boolean var5 = !this.said.isEmpty() && System.currentTimeMillis() - this.saidAt < 5000L;
      String var6 = var5 ? this.said : var1;
      List var7 = this.wrap(var6, 15.5F, var3 - var2 - 18.0F);
      int var8 = Math.min(2, var7.size());
      if (var5) {
         this.fill(var2, var4 - 17.0F, var2 + 3.0F, var4 + 17.0F, this.saidOk ? -7552913 : -2070182);
      }

      for (int var9 = 0; var9 < var8; var9++) {
         this.textMid(
            (String)var7.get(var9),
            var2 + (var5 ? 14 : 0),
            var4 + (var9 - (var8 - 1) / 2.0F) * 20.0F,
            15.5F,
            var5 ? (this.saidOk ? -7552913 : -2070182) : -5003631,
            0
         );
      }
   }

   protected float till(ShopWindow.Good var1, int var2, String var3, float var4, float var5, float var6) {
      float var7 = 280.0F;
      float var8 = var5 - var7;
      if (var1 == null) {
         this.btn("Нечего выбрать", var8, var4, var5, var6, 3, 17.0F, "buy", () -> {});
         return var8 - 20.0F;
      } else {
         int var9 = var1.left() == 0 ? 0 : var2;

         while (var9 > 1 && !this.enough(var1, var9)) {
            var9--;
         }

         this.times = Math.max(1, Math.min(this.times, Math.max(1, var9)));
         int var10 = this.times;
         String var11 = var1.left() == 0
            ? "Разобрали"
            : (
               this.money < (long)var1.dollars() * var10
                  ? "Не хватает " + num((long)var1.dollars() * var10 - this.money) + " $"
                  : (
                     var1.trophies() > 0 && this.cups < var1.trophies() * var10
                        ? "Не хватает трофеев: " + num(var1.trophies() * var10 - Math.max(0, this.cups))
                        : ""
                  )
            );
         if (var11.isEmpty()) {
            this.btn(
               var3 + " за " + num((long)var1.dollars() * var10) + " $" + (var1.trophies() > 0 ? " и " + num(var1.trophies() * var10) + " троф." : ""),
               var8,
               var4,
               var5,
               var6,
               0,
               18.0F,
               "buy",
               () -> this.buy(var1, var10)
            );
         } else {
            this.btn(var11, var8, var4, var5, var6, 3, 17.0F, "buy", () -> {});
         }

         if (var2 <= 1) {
            return var8 - 20.0F;
         } else {
            float var12 = var6 - var4;
            float var13 = var8 - 14.0F;
            float var14 = var13 - var12 * 2.0F - 52.0F;
            int var15 = var9;
            this.step(var14, var4, var14 + var12, var6, false, var10 > 1, "less", () -> this.times--);
            this.step(var13 - var12, var4, var13, var6, true, var10 < var15, "more", () -> this.times++);
            this.fill(var14 + var12, var4, var13 - var12, var6, -15791094);
            this.fill(var14 + var12, var4, var13 - var12, var4 + 1.0F, -12963544);
            this.fill(var14 + var12, var6 - 1.0F, var13 - var12, var6, -12963544);
            this.textMid(String.valueOf(var10), (var14 + var13) / 2.0F, (var4 + var6) / 2.0F, 20.0F, var10 > 1 ? -998837 : -923173, 1);
            this.wheel(var14, var4, var13, var6, var2x -> this.times = Math.max(1, Math.min(Math.max(1, var15), this.times + (var2x > 0 ? 1 : -1))));
            return var14 - 20.0F;
         }
      }
   }

   private void step(float var1, float var2, float var3, float var4, boolean var5, boolean var6, String var7, Runnable var8) {
      this.mark(var7, var1, var2, var3, var4);
      boolean var9 = var6 && this.click(var1, var2, var3, var4, () -> {
         FLPVMenusDesign.playClickSound();
         var8.run();
      });
      float var10 = this.ease(var5 ? 8291 : 8290, var9);
      float var11 = (var1 + var3) / 2.0F;
      float var12 = (var2 + var4) / 2.0F;
      this.fill(var1, var2, var3, var4, mix(-14870251, -13686752, var10));
      this.outline(var1, var2, var3, var4, 1.0F, mix(-12963544, -4217476, var10));
      int var13 = var6 ? mix(-5003631, -1, var10) : -11910600;
      this.fill(var11 - 7.0F, var12 - 1.0F, var11 + 7.0F, var12 + 1.0F, var13);
      if (var5) {
         this.fill(var11 - 1.0F, var12 - 7.0F, var11 + 1.0F, var12 + 7.0F, var13);
      }
   }

   public String stateForTests() {
      return "pick "
         + (this.pick == null ? "-" : this.pick.name() + " x" + this.times)
         + ", money "
         + this.money
         + ", cups "
         + this.cups
         + ", said "
         + this.said
         + ", scroll "
         + Math.round(this.scrollAt)
         + ", gun "
         + this.gunId;
   }

   public abstract List<ShopWindow.Good> goodsForTests();

   public void chooseForTests(String var1) {
      for (ShopWindow.Good var3 : this.goodsForTests()) {
         if (var3.key().equals(var1)) {
            this.choose(var3);
         }
      }
   }

   protected static List<ShopWindow.Good> flat(List<ShopWindow.Part> var0) {
      ArrayList var1 = new ArrayList();

      for (ShopWindow.Part var3 : var0) {
         var1.addAll(var3.goods());
      }

      return var1;
   }

   public record Good(String key, ItemStack stack, int count, String name, int dollars, int trophies, int left, String pic) {
      public Good(String var1, ItemStack var2, int var3, String var4, int var5, int var6, int var7) {
         this(var1, var2, var3, var4, var5, var6, var7, "shop:" + BuiltInRegistries.ITEM.getKey(var2.getItem()) + "|" + var2.getTag());
      }
   }

   protected record Part(String name, List<ShopWindow.Good> goods) {
   }
}
