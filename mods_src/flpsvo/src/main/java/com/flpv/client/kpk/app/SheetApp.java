package com.flpv.client.kpk.app;

import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.ui.UiFont;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.ResourceLocation;

abstract class SheetApp extends StyledApp {
   static final int CARD = -15265008;
   static final int CARD_HI = -14607595;
   static final int PICK = -14015977;
   static final int LINE = -13423838;
   static final int LINE_HI = -10793409;
   static final int TEXT = -1055018;
   static final int TEXT2 = -6056318;
   static final int TEXT3 = -8227222;
   static final int GOLD = -998837;
   static final int OK = -7552913;
   static final int BAD = -2070182;
   static final int HEAD = -15791094;
   static final int TRACK = -14015716;
   static final int MAIN = 0;
   static final int QUIET = 1;
   static final int OFF = 2;
   static final float HEAD_H = 62.0F;
   static final float PAD = 22.0F;
   static final float GAP = 16.0F;
   private float lineX;
   private float lineW = -1.0F;
   private float age;
   private float was = 1.0F;
   private final Map<String, List<String>> wrapped = new HashMap<>();
   private float wrappedAt;
   static final char NB = ' ';
   private String told = "";
   private boolean toldOk;
   private long toldAt;

   protected SheetApp(Runnable var1) {
      super(var1);
      this.sheet(false);
   }

   protected abstract void sheet();

   @Override
   protected final void draw() {
      UiFont.enterCaps();

      try {
         this.baseLayer();
         this.fill(0.0F, 0.0F, this.W, this.H, -15856630);
         this.age = this.age + this.dt;
         this.sheet();
         this.drawToast();
      } finally {
         UiFont.exitCaps();
      }
   }

   float head(String var1) {
      this.fill(0.0F, 0.0F, this.W, 62.0F, -15791094);
      this.fill(0.0F, 61.0F, this.W, 62.0F, -13423838);
      this.textMid(var1, 22.0F, 30.0F, 25.0F, -1055018, 0);
      return 22.0F + this.tw(var1, 25.0F) + 46.0F;
   }

   void sections(String[] var1, int var2, StyledApp.OnTab var3, String var4, float var5) {
      float var6 = 30.0F;
      float var7 = var5;
      float var8 = 0.0F;

      for (int var9 = 0; var9 < var1.length; var9++) {
         int var10 = var9;
         float var11 = this.tw(var1[var9], 18.0F);
         boolean var12 = this.click(var5 - 19.0F, 0.0F, var5 + var11 + 19.0F, 62.0F, () -> {
            if (var10 != var2) {
               FLPVMenusDesign.playClickSound();
               var3.go(var10);
            }
         });
         this.mark(var4 + var9, var5 - 19.0F, 0.0F, var5 + var11 + 19.0F, 62.0F);
         this.textMid(var1[var9], var5, var6, 18.0F, mix(-6056318, -1055018, this.ease(8100 + var9, var12 || var2 == var9)), 0);
         if (var2 == var9) {
            var7 = var5;
            var8 = var11;
         }

         var5 += var11 + 38.0F;
      }

      float var13 = this.lineW < 0.0F ? 1.0F : 1.0F - (float)Math.exp(-this.dt * 16.0F);
      this.lineX = this.lineX + (var7 - this.lineX) * var13;
      this.lineW = Math.max(0.0F, this.lineW) + (var8 - Math.max(0.0F, this.lineW)) * var13;
      this.fill(this.lineX, 58.0F, this.lineX + this.lineW, 61.0F, -998837);
   }

   void headNote(String var1, float var2, float var3) {
      if (this.tw(var1, 16.0F) <= var3 - var2) {
         this.textMid(var1, var2, 31.0F, 16.0F, -6056318, 0);
      }
   }

   void headRight(String var1, String var2, int var3) {
      this.textMid(var1, this.W - 22.0F, 22.0F, 18.0F, var3, 2);
      this.textMid(var2, this.W - 22.0F, 43.0F, 14.0F, -8227222, 2);
   }

   void waiting(String var1) {
      if (AppsClient.outdated(var1)) {
         this.versionNotice(this.W / 2.0F, this.H / 2.0F - 40.0F, Math.min(this.W - 44.0F, 560.0F));
      } else {
         this.textMid("Загрузка…", this.W / 2.0F, this.H / 2.0F, 18.0F, -6056318, 1);
      }
   }

   void again() {
      this.age = 0.0F;
   }

   float enter(int var1) {
      float var2 = 1.0F - Math.max(0.0F, Math.min(1.0F, (this.age - var1 * 0.045F) / 0.22F));
      var2 = 1.0F - var2 * var2 * var2;
      this.was = this.show(var2);
      return (1.0F - var2) * 14.0F;
   }

   void leave() {
      this.done(this.was);
   }

   float show(float var1) {
      float var2 = RenderSystem.getShaderColor()[3];
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, var2 * var1);
      return var2;
   }

   void done(float var1) {
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, var1);
   }

   void card(float var1, float var2, float var3, float var4, boolean var5, float var6) {
      this.fill(var1, var2, var3, var4, var5 ? -14015977 : mix(-15265008, -14607595, var6));
      this.outline(var1, var2, var3, var4, var5 ? 2.0F : 1.0F, var5 ? -998837 : mix(-13423838, -10793409, var6));
   }

   private float hair() {
      return Math.max(1, Math.round(this.u)) / this.u;
   }

   void rule(float var1, float var2, float var3) {
      this.fill(var1, var2, var3, var2 + this.hair(), -13423838);
   }

   void split(float var1, float var2, float var3) {
      this.fill(var1, var2, var1 + this.hair(), var3, -13423838);
   }

   void bar(float var1, float var2, float var3, float var4, float var5, int var6) {
      this.bar(var1, var2, var3, var4, var5, var6, -14015716);
   }

   void bar(float var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      var4 = Math.max(1, Math.round(var4 * this.u)) / this.u;
      this.fill(var1, var2, var3, var2 + var4, var7);
      float var8 = Math.max(0.0F, Math.min(1.0F, var5));
      if (var8 > 0.0F) {
         this.fill(var1, var2, var1 + Math.max(2.0F, (var3 - var1) * var8), var2 + var4, var6);
      }
   }

   float fact(String var1, String var2, float var3, float var4, float var5, float var6, int var7, boolean var8) {
      float var9 = var4 + var6 / 2.0F;
      this.textMid(var1, var3, var9, 16.0F, -6056318, 0);
      this.textIn(var2, var5, var9, 16.0F, var7, 2, var5 - var3 - this.tw(var1, 16.0F) - 14.0F);
      if (var8) {
         this.rule(var3, var4 + var6 - 1.0F, var5);
      }

      return var4 + var6;
   }

   boolean act(String var1, float var2, float var3, float var4, float var5, int var6, float var7, String var8, Runnable var9) {
      this.mark(var8, var2, var3, var4, var5);
      float var10 = var4 - var2 - 16.0F;
      float var11 = (var2 + var4) / 2.0F;
      float var12 = (var3 + var5) / 2.0F;
      if (var6 == 2) {
         this.fill(var2, var3, var4, var5, -14870251);
         this.outline(var2, var3, var4, var5, 1.0F, -13423838);
         this.textIn(var1, var11, var12, var7, -8227222, 1, var10);
         return false;
      } else {
         boolean var13 = this.click(var2, var3, var4, var5, () -> {
            FLPVMenusDesign.playClickSound();
            var9.run();
         });
         boolean var14 = this.isPressed(var2, var3, var4, var5);
         float var15 = this.ease(var8.hashCode(), var13);
         float var16 = var14 ? 1.0F : 0.0F;
         if (var6 == 0) {
            this.fill(var2, var3, var4, var5, var14 ? -4217476 : mix(-2307672, -990520, var15));
            this.textIn(var1, var11, var12 + var16, var7, -15068147, 1, var10);
         } else {
            this.fill(var2, var3, var4, var5, mix(-14870251, -13686752, var15));
            this.outline(var2, var3, var4, var5, 1.5F, mix(-13423838, -4217476, var15));
            this.textIn(var1, var11, var12 + var16, var7, mix(-6056318, -1, var15 * 0.8F), 1, var10);
         }

         return var13;
      }
   }

   void scrollBar(float var1, float var2, float var3, float var4, float var5) {
      if (!(var5 <= 0.0F)) {
         float var6 = var3 - var2;
         float var7 = Math.max(26.0F, var6 * var6 / (var6 + var5));
         float var8 = var2 + (var6 - var7) * Math.max(0.0F, Math.min(1.0F, var4 / var5));
         this.fill(var1, var2, var1 + 3.0F, var3, -14015716);
         this.fill(var1, var8, var1 + 3.0F, var8 + var7, -10793409);
      }
   }

   float textIn(String var1, float var2, float var3, float var4, int var5, int var6, float var7) {
      if (var1 != null && !var1.isEmpty() && !(var7 <= 0.0F)) {
         float var8 = var4;
         float var9 = this.tw(var1, var4);

         while (var9 > var7 && var8 > var4 * 0.78F && this.sz(var8) > 10) {
            var9 = this.tw(var1, var8 -= 0.5F);
         }

         if (var9 > var7) {
            var9 = this.tw(var1 = this.fewer(var1, var8, var7), var8);
         }

         this.textMid(var1, var2, var3, var8, var5, var6);
         return var9;
      } else {
         return 0.0F;
      }
   }

   private String fewer(String var1, float var2, float var3) {
      for (int var4 = var1.lastIndexOf(32); var4 > 0; var4 = var1.lastIndexOf(32, var4 - 1)) {
         if (var4 - var1.lastIndexOf(32, var4 - 1) > 3 || var1.lastIndexOf(32, var4 - 1) <= 0) {
            String var5 = var1.substring(0, var4) + "…";
            if (this.tw(var5, var2) <= var3) {
               return var5;
            }
         }
      }

      int var6 = var1.length() - 1;

      while (var6 > 1 && this.tw(var1.substring(0, var6) + "…", var2) > var3) {
         var6--;
      }

      return var1.substring(0, var6) + "…";
   }

   List<String> lines(String var1, float var2, float var3) {
      if (this.wrappedAt != this.u || this.wrapped.size() > 160) {
         this.wrapped.clear();
      }

      this.wrappedAt = this.u;
      return this.wrapped.computeIfAbsent(Math.round(var2 * 10.0F) + ":" + Math.round(var3) + ":" + var1, var4 -> this.wrap(var1, var2, var3));
   }

   float para(String var1, float var2, float var3, float var4, float var5, float var6, int var7, int var8) {
      List var9 = this.lines(var1, var4, var5);
      int var10 = 0;

      while (var10 < var9.size() && var10 < var7) {
         String var11 = (String)var9.get(var10);
         if (var10 == var7 - 1 && var9.size() > var7) {
            var11 = this.fewer(var11 + " …", var4, var5);
         }

         this.textMid(var11, var2, var3, var4, var8, 0);
         var10++;
         var3 += var6;
      }

      return var3;
   }

   static String num(long var0) {
      if (var0 > -1000L && var0 < 1000L) {
         return Long.toString(var0);
      } else {
         StringBuilder var2 = new StringBuilder(28).append(Math.abs(var0));

         for (int var3 = var2.length() - 3; var3 > 0; var3 -= 3) {
            var2.insert(var3, ' ');
         }

         return var0 < 0L ? var2.insert(0, '-').toString() : var2.toString();
      }
   }

   static String usd(long var0) {
      return num(var0) + " $";
   }

   static String many(long var0, String var2, String var3, String var4) {
      long var5 = Math.abs(var0) % 100L;
      long var7 = var5 % 10L;
      return (var5 <= 10L || var5 >= 20L) && var7 != 0L && var7 <= 4L ? (var7 == 1L ? var2 : var3) : var4;
   }

   static String clock(long var0) {
      long var2 = Math.max(0L, var0);
      long var4 = var2 / 3600L;
      long var6 = var2 % 3600L / 60L;
      if (var4 > 0L) {
         return var6 != 0L && var4 < 1000L ? num(var4) + " ч " + var6 + " мин" : num(var4) + " ч";
      } else {
         return var6 <= 0L && var2 != 0L ? var2 + " с" : var6 + " мин";
      }
   }

   static ResourceLocation skinOf(String var0) {
      ClientPacketListener var1 = Minecraft.getInstance().getConnection();
      PlayerInfo var2 = var1 == null ? null : var1.getPlayerInfo(var0);
      return var2 == null ? null : var2.getSkinLocation();
   }

   void face(ResourceLocation var1, float var2, float var3, float var4) {
      if (var1 == null) {
         this.fill(var2, var3, var2 + var4, var3 + var4, -14015716);
         this.icon("user", var2 + var4 / 2.0F, var3 + var4 / 2.0F, var4 * 0.62F, -8227222);
      } else {
         this.texUv(var1, var2, var3, var2 + var4, var3 + var4, 0.125F, 0.125F, 0.25F, 0.25F, -1);
         this.texUv(var1, var2, var3, var2 + var4, var3 + var4, 0.625F, 0.125F, 0.75F, 0.25F, -1);
      }
   }

   @Override
   void say(String var1, boolean var2) {
      this.told = var1 == null ? "" : var1;
      this.toldOk = var2;
      this.toldAt = System.currentTimeMillis();
   }

   @Override
   void drawToast() {
      long var1 = System.currentTimeMillis() - this.toldAt;
      if (!this.told.isEmpty() && var1 <= 6500L) {
         float var3 = Math.min(1.0F, (float)var1 / 180.0F) * Math.min(1.0F, (float)(6500L - var1) / 400.0F);
         float var4 = Math.min(this.W - 60.0F, this.tw(this.told, 17.0F) + 54.0F);
         float var5 = this.H - 74.0F + (1.0F - var3) * 12.0F;
         int var6 = Math.round(var3 * 255.0F) << 24;
         this.fill(this.W / 2.0F - var4 / 2.0F, var5, this.W / 2.0F + var4 / 2.0F, var5 + 46.0F, var6 | 2235156);
         this.fill(this.W / 2.0F - var4 / 2.0F, var5, this.W / 2.0F - var4 / 2.0F + 4.0F, var5 + 46.0F, var6 | (this.toldOk ? -7552913 : -2070182) & 16777215);
         this.textIn(this.told, this.W / 2.0F + 2.0F, var5 + 23.0F, 17.0F, var6 | 15722198, 1, var4 - 40.0F);
      }
   }
}
