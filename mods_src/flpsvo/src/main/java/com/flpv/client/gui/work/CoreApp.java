package com.flpv.client.gui.work;

import com.flpv.client.FLPVClientData;
import com.flpv.client.kpk.AppHostScreen;
import com.flpv.client.pvd.PvdPlacing;
import com.flpv.data.FLPVTeam;
import com.flpv.pvd.PvdBase;
import com.flpv.pvd.PvdCargo;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class CoreApp extends WorkWindow {
   private final CoreApp.Base base;
   private final String side = FLPVClientData.localTeam() == FLPVTeam.BLUE ? "_blue" : "_red";

   public static AppHostScreen screen(CoreApp.Base var0) {
      return new AppHostScreen(Component.literal("База ПВД"), var1 -> new CoreApp(var1, var0));
   }

   private CoreApp(Runnable var1, CoreApp.Base var2) {
      super(var1);
      this.base = var2;
   }

   @Override
   protected float designHeight() {
      return 900.0F;
   }

   @Override
   protected float wantW() {
      return 1330.0F;
   }

   @Override
   protected float wantH() {
      return 740.0F;
   }

   @Override
   protected String title() {
      return "База ПВД";
   }

   @Override
   protected String subtitle() {
      return this.base.name;
   }

   private static ResourceLocation tex(String var0) {
      return new ResourceLocation("flpv", "textures/gui/" + var0 + ".png");
   }

   @Override
   protected void body(float var1, float var2, float var3, float var4) {
      float var5 = var1 + 372.0F;
      this.core(var1, var2 + 18.0F, var5, var4 - 18.0F);
      float var6 = var5 + 16.0F;
      float var7 = 13.0F;
      float var8 = (var3 - var6 - 2.0F * var7) / 3.0F;
      float var9 = var2 + 18.0F;
      float var10 = (var4 - 18.0F - var9 - var7) / 2.0F;

      for (int var11 = 0; var11 < this.base.rows.length; var11++) {
         float var12 = var6 + var11 % 3 * (var8 + var7);
         float var13 = var9 + var11 / 3 * (var10 + var7);
         this.building(this.base.rows[var11], var12, var13, var12 + var8, var13 + var10);
      }
   }

   private void core(float var1, float var2, float var3, float var4) {
      this.fill(var1, var2, var3, var4, -15791094);
      this.outline(var1, var2, var3, var4, 1.0F, -12963544);
      this.picture(tex("pvd/core" + this.side), var1 + 4.0F, var2 + 24.0F, var3 - 4.0F, var2 + 304.0F, 1.4925373F, this.base.core == 2 ? -1 : -1711276033);
      float var5 = var1 + 22.0F;
      float var6 = var3 - 22.0F;
      float var7 = var2 + 344.0F;
      this.textMid("Ядро ПВД", var5, var7, 23.0F, -923173, 0);
      this.textMid(
         this.base.core == 2
            ? (this.base.supply > 0 ? "работает" : "нет снабжения")
            : (this.base.core == 1 ? "строится " + this.base.corePercent + "%" : "не построено"),
         var6,
         var7,
         15.0F,
         this.base.core == 2 ? (this.base.supply > 0 ? -7552913 : -2070182) : -5003631,
         2
      );
      if (this.base.core == 0) {
         this.words(
            "Склад базы. Отсюда постройки сами берут снабжение и боеприпасы, сюда их привозит фура.",
            var5,
            var7 + 24.0F,
            16.0F,
            var6 - var5,
            22.0F,
            4,
            -5003631
         );
         String var8 = !this.base.mayPlan
            ? "Ставит командир"
            : (this.base.treasury < this.base.corePrice ? "В казне нет " + num(this.base.corePrice) + " $" : null);
         this.textMid("из казны стороны", var5, var4 - 92.0F, 15.0F, -5003631, 0);
         this.textMid(num(this.base.corePrice) + " $", var6, var4 - 92.0F, 22.0F, -998837, 2);
         this.btn(
            var8 == null ? "Взять схему" : var8,
            var5,
            var4 - 68.0F,
            var6,
            var4 - 22.0F,
            var8 == null ? 0 : 3,
            18.0F,
            "core",
            () -> this.plan(PvdBase.Kind.CORE)
         );
      } else if (this.base.core == 1) {
         this.bar(var5, var7 + 26.0F, var6, 9.0F, this.base.corePercent / 100.0F, -998837);
         this.words(
            "Держите рядом ПКМ сапёрной лопатой: один человек строит 5 минут, вместе быстрее.", var5, var7 + 50.0F, 16.0F, var6 - var5, 22.0F, 3, -5003631
         );
      } else {
         var7 = this.stock(PvdCargo.SUPPLY, "crate_supply", this.base.supply, this.base.waySupply, this.base.yardSupply, var5, var7 + 26.0F, var6);
         var7 = this.stock(PvdCargo.AMMO, "crate_ammo", this.base.ammo, this.base.wayAmmo, this.base.yardAmmo, var5, var7 + 12.0F, var6);
         this.rule(var5, var7 + 6.0F, var6);
         this.words(
            this.base.supply == 0 ? "Без снабжения постройки стоят. Нужна фура с завода." : "Ящики собирают на заводе, возит дальнобойщик.",
            var5,
            var7 + 18.0F,
            15.0F,
            var6 - var5,
            20.0F,
            2,
            this.base.supply == 0 ? -2070182 : -5003631
         );
      }
   }

   private float stock(PvdCargo var1, String var2, int var3, int var4, int var5, float var6, float var7, float var8) {
      this.picture(tex("shift/" + var2), var6 - 6.0F, var7, var6 + 84.0F, var7 + 64.0F, 1.439394F, -1);
      float var9 = var6 + 98.0F;
      this.textMid(var1 == PvdCargo.AMMO ? "Боеприпасы" : "Снабжение", var9, var7 + 13.0F, 17.0F, -923173, 0);
      this.textMid(var3 + " / " + this.base.capacity, var8, var7 + 13.0F, 18.0F, var3 == 0 ? -2070182 : -923173, 2);
      this.bar(var9, var7 + 27.0F, var8, 9.0F, (float)var3 / this.base.capacity, 0xFF000000 | var1.colour);
      this.textMid("на заводе " + var5, var9, var7 + 51.0F, 14.0F, -5003631, 0);
      if (var4 > 0) {
         this.textMid("в пути " + var4, var8, var7 + 51.0F, 14.0F, -998837, 2);
      }

      return var7 + 68.0F;
   }

   private static String name(PvdBase.Kind var0) {
      return switch (var0) {
         case CORE -> "Ядро ПВД";
         case TENT -> "Палатка";
         case AMMO -> "Боепитание";
         case FUEL -> "Заправка";
         case RADIO -> "Релейка";
         case RADAR -> "Радар";
         case AA -> "ПВО";
      };
   }

   private static String what(PvdBase.Kind var0) {
      return switch (var0) {
         case CORE -> "";
         case TENT -> "Возрождение после смерти";
         case AMMO -> "Боезапас и топливо технике";
         case FUEL -> "Полный бак технике";
         case RADIO -> "Сообщает о враге рядом";
         case RADAR -> "Техника и дроны врага на карте";
         case AA -> "Сбивает дроны, нужен радар";
      };
   }

   private void building(CoreApp.Row var1, float var2, float var3, float var4, float var5) {
      boolean var6 = var1.state >= 2;
      boolean var7 = var1.state == 0 && this.base.core == 2 && this.base.mayPlan && this.base.supply >= var1.kind.price;
      this.card(var2, var3, var4, var5, false, this.ease(8800 + var1.kind.ordinal(), this.over(var2, var3, var4, var5)));
      float var8 = var2 + 15.0F;
      float var9 = var4 - 15.0F;
      this.picture(
         tex("pvd/" + var1.kind.structure.mesh() + this.side),
         var2 + 8.0F,
         var3 + 8.0F,
         var4 - 8.0F,
         var5 - 128.0F,
         1.4925373F,
         !var6 && !var7 ? (var1.state == 1 ? -1325400065 : -2130706433) : -1
      );
      this.textMid(name(var1.kind), var8, var5 - 108.0F, 20.0F, -923173, 0);
      if (var1.state == 0) {
         this.textMid(
            PvdBase.boxes(var1.kind.price), var9, var5 - 108.0F, 15.0F, this.base.core == 2 && this.base.supply < var1.kind.price ? -2070182 : -998837, 2
         );
      } else {
         this.textMid(
            var1.state == 1 ? var1.percent + "%" : (var1.state == 2 ? "работает" : "стоит"),
            var9,
            var5 - 108.0F,
            15.0F,
            var1.state == 2 ? -7552913 : (var1.state == 3 ? -2070182 : -998837),
            2
         );
      }

      this.textMid(this.fit(what(var1.kind), 14.5F, var9 - var8), var8, var5 - 82.0F, 14.5F, -5003631, 0);
      float var10 = var5 - 58.0F;
      if (var1.state == 0) {
         String var11 = this.base.core != 2
            ? "Сначала ядро"
            : (!this.base.mayPlan ? "Ставит командир" : (this.base.supply < var1.kind.price ? "Мало снабжения" : null));
         this.btn(
            var11 == null ? "Взять схему" : var11, var8, var10, var9, var5 - 15.0F, var11 == null ? 0 : 3, 17.0F, var1.kind.id, () -> this.plan(var1.kind)
         );
      } else if (var1.state == 1) {
         this.bar(var8, var10 + 8.0F, var9, 9.0F, var1.percent / 100.0F, -998837);
         this.textMid("лопатой, ещё " + left(var1.percent), var8, var10 + 32.0F, 14.0F, -8161174, 0);
      } else if (var1.kind.store > 0) {
         this.bar(var8, var10 + 8.0F, var9, 9.0F, (float)var1.store / var1.kind.store, 0xFF000000 | var1.kind.cargo.colour);
         int var12 = var1.kind == PvdBase.Kind.AA ? var1.store : var1.store / 20;
         this.textMid(
            var1.kind == PvdBase.Kind.AA ? "ракет " + var12 + " из " + var1.kind.store : "хватит на машин: " + var12,
            var8,
            var10 + 32.0F,
            14.0F,
            var12 == 0 ? -2070182 : -5003631,
            0
         );
      } else {
         this.textMid(
            var1.state == 2 ? "берёт снабжение из ядра" : "нет снабжения в ядре", var8, var10 + 24.0F, 14.0F, var1.state == 2 ? -8161174 : -2070182, 0
         );
      }
   }

   private static String left(int var0) {
      int var1 = 300 * (100 - var0) / 100;
      return var1 / 60 + ":" + (var1 % 60 < 10 ? "0" : "") + var1 % 60;
   }

   private void plan(PvdBase.Kind var1) {
      this.closeApp();
      PvdPlacing.start(var1, this.base.x, this.base.z, this.base.range);
   }

   public static final class Base {
      final int point;
      final int core;
      final int corePercent;
      final int supply;
      final int ammo;
      final int capacity;
      final int corePrice;
      final int treasury;
      final int yardSupply;
      final int yardAmmo;
      final int waySupply;
      final int wayAmmo;
      final String name;
      final double x;
      final double z;
      final float range;
      final boolean mayPlan;
      final CoreApp.Row[] rows;

      public Base(FriendlyByteBuf var1) {
         this.point = var1.readVarInt();
         this.name = var1.readUtf(80);
         this.x = var1.readDouble();
         this.z = var1.readDouble();
         this.range = var1.readFloat();
         this.mayPlan = var1.readBoolean();
         this.core = var1.readByte();
         this.corePercent = var1.readByte();
         this.supply = var1.readVarInt();
         this.ammo = var1.readVarInt();
         this.capacity = Math.max(1, var1.readVarInt());
         this.corePrice = var1.readVarInt();
         this.treasury = var1.readVarInt();
         this.yardSupply = var1.readVarInt();
         this.yardAmmo = var1.readVarInt();
         this.waySupply = var1.readVarInt();
         this.wayAmmo = var1.readVarInt();
         this.rows = new CoreApp.Row[Math.min(16, var1.readVarInt())];

         for (int var2 = 0; var2 < this.rows.length; var2++) {
            this.rows[var2] = new CoreApp.Row(
               PvdBase.Kind.values()[Math.floorMod(var1.readByte(), PvdBase.Kind.values().length)], var1.readByte(), var1.readByte(), var1.readVarInt()
            );
         }
      }
   }

   private record Row(PvdBase.Kind kind, int state, int percent, int store) {
   }
}
