package com.flpv.client.kpk.app;

import com.flpv.client.hangar.VehiclePics;
import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.KpkBridge;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public final class VehiclesApp extends AppWindow {
   static final int F_GRAFFITI_BOUGHT = 1;
   static final int F_GRAFFITI_DRAWN = 2;
   static final int F_OWN_COLOUR = 4;
   static final int F_KITS = 8;
   static final List<VehiclesApp.Row> ROWS = new ArrayList<>();
   static boolean known;
   private static final int BG = -15067630;
   private static final int PANEL = -15265008;
   private static final int CARD = -15265008;
   private static final int EDGE = -13423838;
   private static final int TEXT = -1055018;
   private static final int GRAY = -6056318;
   private static final int GOLD = -998837;
   private static final int GREEN = -7552913;
   private static final int RED = -2070182;
   private static final int BLUE = -8408359;
   private static final int WHITE = -1;
   private static final int BLACK = -16777216;
   private static final int ORANGE = -2307672;
   private static final int TEAL = -11546171;
   private static final float M = 18.0F;
   private static final float CARD_H = 268.0F;
   private static final float GAP = 14.0F;
   private static final float CARD_W_MIN = 340.0F;
   private static final Map<String, Boolean> ICON_OK = new HashMap<>();
   private int scroll;
   private float pollIn;
   private String sellArmed = "";
   private long sellArmedAt;
   private String notice = "";
   private long noticeAt;
   static String result = "";
   static boolean resultOk;
   static long resultAt;
   private static final Map<String, long[]> TEMP = new HashMap<>();
   private static final String[] SPRAY_CAN = new String[]{"..##....", "..##....", ".####...", ".####...", ".####...", ".####...", ".####...", ".####..."};
   private static final String[] STAR = new String[]{"...##...", "...##...", "########", ".######.", "..####..", "..####..", ".##..##.", "##....##"};

   public VehiclesApp(Runnable var1) {
      super(var1);
      this.sheet(true);
      known = false;
      ROWS.clear();
      AppsClient.send("veh", 1);
   }

   public static List<VehiclesApp.Row> rows() {
      return ROWS;
   }

   public static void poll() {
      AppsClient.send("veh", 1);
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 2) {
         resultOk = var1.readBoolean();
         result = var1.readUtf(200);
         resultAt = System.currentTimeMillis();
      } else if (var0 == 1) {
         int var2 = var1.readVarInt();
         int var3 = Math.min(var2, 80);
         ArrayList var4 = new ArrayList(var3);
         long var5 = System.currentTimeMillis();

         for (int var7 = 0; var7 < var3; var7++) {
            var4.add(
               new VehiclesApp.Row(
                  var1.readUtf(16),
                  var1.readUtf(80),
                  var1.readUtf(60),
                  var1.readByte(),
                  var1.readLong(),
                  var1.readBoolean(),
                  var1.readUtf(80),
                  var1.readDouble(),
                  var1.readDouble(),
                  var1.readDouble(),
                  var1.readBoolean(),
                  var5,
                  0,
                  0,
                  -1L,
                  -1L,
                  0
               )
            );
         }

         if (var2 == var3) {
            for (int var11 = 0; var11 < var3 && var1.isReadable(); var11++) {
               int var8 = var1.readByte() & 255;
               int var9 = var1.readVarInt();
               VehiclesApp.Row var10 = (VehiclesApp.Row)var4.get(var11);
               var4.set(
                  var11,
                  new VehiclesApp.Row(
                     var10.id(),
                     var10.registry(),
                     var10.name(),
                     var10.status(),
                     var10.respawnLeftMs(),
                     var10.located(),
                     var10.dim(),
                     var10.x(),
                     var10.y(),
                     var10.z(),
                     var10.painted(),
                     var10.receivedAt(),
                     var8,
                     var9,
                     -1L,
                     -1L,
                     0
                  )
               );
            }

            for (int var12 = 0; var12 < var3 && var1.readableBytes() >= 16; var12++) {
               VehiclesApp.Row var15 = (VehiclesApp.Row)var4.get(var12);
               var4.set(
                  var12,
                  new VehiclesApp.Row(
                     var15.id(),
                     var15.registry(),
                     var15.name(),
                     var15.status(),
                     var15.respawnLeftMs(),
                     var15.located(),
                     var15.dim(),
                     var15.x(),
                     var15.y(),
                     var15.z(),
                     var15.painted(),
                     var15.receivedAt(),
                     var15.custom(),
                     var15.kits(),
                     var1.readLong(),
                     var1.readLong(),
                     0
                  )
               );
            }

            for (int var13 = 0; var13 < var3 && var1.isReadable(); var13++) {
               VehiclesApp.Row var16 = (VehiclesApp.Row)var4.get(var13);
               var4.set(
                  var13,
                  new VehiclesApp.Row(
                     var16.id(),
                     var16.registry(),
                     var16.name(),
                     var16.status(),
                     var16.respawnLeftMs(),
                     var16.located(),
                     var16.dim(),
                     var16.x(),
                     var16.y(),
                     var16.z(),
                     var16.painted(),
                     var16.receivedAt(),
                     var16.custom(),
                     var16.kits(),
                     var16.sellDollars(),
                     var16.sellMaterials(),
                     var1.readByte()
                  )
               );
            }

            TEMP.clear();

            for (int var14 = 0; var14 < var3 && var1.readableBytes() >= 8; var14++) {
               long var17 = var1.readLong();
               if (var17 > 0L) {
                  TEMP.put(((VehiclesApp.Row)var4.get(var14)).id(), new long[]{var17, var5});
               }
            }
         }

         ROWS.clear();
         ROWS.addAll(var4);
         known = true;
      }
   }

   @Override
   protected void update(float var1) {
      this.pollIn -= var1;
      if (this.pollIn <= 0.0F) {
         this.pollIn = 5.0F;
         AppsClient.send("veh", 1);
      }
   }

   private void panel(float var1, float var2, float var3, float var4, int var5, int var6) {
      this.plate(var1, var2, var3, var4, 3, var6, var5, mix(var5, -1, 0.06F), mix(var5, -16777216, 0.25F), false);
   }

   private static ResourceLocation icon(String var0) {
      if (var0.startsWith("ivf:")) {
         return VehiclePics.ofKey(var0);
      } else {
         int var1 = var0.indexOf(58);
         if (var1 < 0) {
            return null;
         } else {
            ResourceLocation var2 = new ResourceLocation(var0.substring(0, var1), "textures/item/vehicles/" + var0.substring(var1 + 1) + ".png");
            Boolean var3 = ICON_OK.get(var0);
            if (var3 == null) {
               var3 = Minecraft.getInstance().getResourceManager().getResource(var2).isPresent();
               ICON_OK.put(var0, var3);
            }

            return var3 ? var2 : null;
         }
      }
   }

   private static String clock(long var0) {
      long var2 = Math.max(0L, var0 / 1000L);
      return String.format(Locale.ROOT, "%02d:%02d", var2 / 60L, var2 % 60L);
   }

   @Override
   protected void draw() {
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -15067630);
      float var1 = this.headline("Техника");
      if (!known) {
         this.textMid("ЗАГРУЗКА…", this.W / 2.0F, this.H / 2.0F, 20.0F, -6056318, 1);
      } else {
         int var2 = 0;
         int var3 = 0;
         int var4 = 0;

         for (VehiclesApp.Row var6 : ROWS) {
            if (var6.status() == 1) {
               var3++;
            } else if (var6.status() == 2) {
               var4++;
            } else {
               var2++;
            }
         }

         float var17 = this.headValue(String.valueOf(var4), "уничтожено", var4 > 0 ? -2070182 : -6056318, this.W - 22.0F);
         var17 = this.headValue(String.valueOf(var3), "на карте", var3 > 0 ? -8408359 : -6056318, var17);
         var17 = this.headValue(String.valueOf(var2), "в ангаре", var2 > 0 ? -1055018 : -6056318, var17);
         this.headSay("Ваши личные машины. Выезжают из терминала техники", var1, var17);
         float var20 = 78.0F;
         float var7 = this.H - 18.0F;
         if (ROWS.isEmpty()) {
            this.panel(18.0F, var20, this.W - 18.0F, var7, -15265008, -13423838);
            this.textMid("У вас пока нет своей техники", this.W / 2.0F, this.H / 2.0F - 12.0F, 22.0F, -1055018, 1);
            this.textMid("Купить её можно у терминала техники: личный ангар.", this.W / 2.0F, this.H / 2.0F + 22.0F, 14.0F, -6056318, 1);
         } else {
            int var8 = Math.max(1, (int)((this.W - 36.0F - 10.0F + 14.0F) / 354.0F));
            float var9 = (this.W - 36.0F - 10.0F - (var8 - 1) * 14.0F) / var8;
            int var10 = (ROWS.size() + var8 - 1) / var8;
            int var11 = Math.max(1, (int)((var7 - var20 + 14.0F) / 282.0F));
            int var12 = Math.max(0, var10 - var11);
            this.scroll = Math.max(0, Math.min(var12, this.scroll));
            this.wheel(18.0F, var20, this.W - 18.0F, var7, var1x -> this.scroll -= var1x);
            this.clip(18.0F, var20, this.W - 18.0F, var7);

            for (int var13 = 0; var13 < var11 + 1 && this.scroll + var13 < var10; var13++) {
               for (int var14 = 0; var14 < var8; var14++) {
                  int var15 = (this.scroll + var13) * var8 + var14;
                  if (var15 < ROWS.size()) {
                     float var16 = 18.0F + var14 * (var9 + 14.0F);
                     this.card(ROWS.get(var15), var16, var16 + var9, var20 + var13 * 282.0F);
                     continue;
                  }
               }
            }

            this.unclip();
            if (var12 > 0) {
               this.scroller(this.W - 18.0F - 4.0F, var20, var7, var11, var10, (float)this.scroll / var12);
            }

            if (!result.isEmpty() && System.currentTimeMillis() - resultAt < 3500L && resultAt > this.noticeAt) {
               this.notice = result;
               this.noticeAt = resultAt;
            }

            this.answerLine(this.notice, resultAt != this.noticeAt || resultOk, System.currentTimeMillis() - this.noticeAt, this.W / 2.0F, this.W - 36.0F);
         }
      }
   }

   private static String left(long var0) {
      long var2 = var0 / 60000L;
      long var4 = var2 / 1440L;
      long var6 = var2 % 1440L / 60L;
      long var8 = var2 % 60L;
      return var4 > 0L ? var4 + " д " + var6 + " ч" : (var6 > 0L ? var6 + " ч " + var8 + " мин" : Math.max(1L, var8) + " мин");
   }

   private void card(VehiclesApp.Row var1, float var2, float var3, float var4) {
      float var5 = var4 + 268.0F;
      float var6 = var3 - var2;
      float var7 = var2 + 16.0F;
      float var8 = var6 - 32.0F;
      int var9 = var1.status() == 2 ? -2070182 : (var1.status() == 1 ? -8408359 : -7552913);
      this.panel(var2, var4, var3, var5, -15265008, var1.status() == 2 ? -9553873 : (var1.status() == 1 ? -12757655 : -13423838));
      this.fill(var2 + 1.0F, var4 + 1.0F, var3 - 1.0F, var4 + 118.0F, -15790838);
      ResourceLocation var10 = icon(var1.registry());
      if (var10 != null) {
         this.tex(var10, (var2 + var3) / 2.0F - 54.0F, var4 + 6.0F, (var2 + var3) / 2.0F + 54.0F, var4 + 114.0F, var1.status() == 2 ? -1996488705 : -1);
      } else {
         this.textMid("?", (var2 + var3) / 2.0F, var4 + 59.0F, 40.0F, -6056318, 1);
      }

      String var11 = var1.status() == 1 ? "НА КАРТЕ" : (var1.status() == 2 ? "УНИЧТОЖЕНА" : "В АНГАРЕ");
      this.textMid(var11, var3 - 14.0F, var4 + 20.0F, 15.0F, var9, 2);
      this.textMid(this.fit(var1.name(), 20.0F, var8), var7, var4 + 140.0F, 20.0F, -1055018, 0);
      long[] var12 = TEMP.get(var1.id());
      if (var12 != null) {
         long var13 = Math.max(0L, var12[0] - (System.currentTimeMillis() - var12[1]));
         this.textMid(
            this.fit("перебитые номера, ещё " + left(var13), 15.0F, var8 - 130.0F),
            var3 - 16.0F,
            var4 + 165.0F,
            15.0F,
            var13 < 86400000L ? -2070182 : -998837,
            2
         );
      }

      String var21;
      if (var1.status() == 1) {
         var21 = this.where(var1);
      } else if (var1.status() == 2) {
         long var14 = Math.max(0L, var1.respawnLeftMs() - (System.currentTimeMillis() - var1.receivedAt()));
         var21 = "ВОССТАНОВЛЕНИЕ ЧЕРЕЗ " + clock(var14);
      } else {
         var21 = "ГОТОВА К ВЫЕЗДУ";
      }

      this.textMid(this.fit(var21, 15.0F, var12 == null ? var8 : var8 - 170.0F), var7, var4 + 165.0F, 15.0F, var1.status() == 0 ? -6056318 : var9, 0);
      if (var1.status() == 2) {
         long var22 = 1800000L;
         long var16 = Math.max(0L, var1.respawnLeftMs() - (System.currentTimeMillis() - var1.receivedAt()));
         this.fill(var7, var4 + 180.0F, var7 + var8, var4 + 184.0F, -14015716);
         this.fill(var7, var4 + 180.0F, var7 + var8 * (1.0F - Math.min(1.0F, (float)var16 / (float)var22)), var4 + 184.0F, -2070182);
      }

      this.customMarks(var1, var2, var4, var5, var7, var8);
      float var23 = 36.0F;
      float var15 = var2 + 14.0F;
      float var24 = var3 - 14.0F;
      float var17 = var5 - 12.0F;
      float var18 = var17 - var23;
      if (var1.located()) {
         this.button(
            var1.status() == 2 ? "ОТМЕТИТЬ МЕСТО НА КАРТЕ" : "ОТМЕТИТЬ НА КАРТЕ", var15, var18, var24, var17, -2307672, -990520, -15068147, 16.0F, () -> {
               boolean var2x = KpkBridge.markVehicle(var1.x(), var1.z(), var1.name());
               this.notice = var2x ? "ОТМЕЧЕНО НА КАРТЕ НА 3 МИНУТЫ" : "НА КАРТЕ СЛИШКОМ МНОГО ОТМЕТОК";
               this.noticeAt = System.currentTimeMillis();
            }
         );
         this.mark("mark:" + var1.id(), var15, var18, var24, var17);
      }

      if (var1.status() == 0 && var1.sellDollars() >= 0L) {
         boolean var19 = var1.id().equals(this.sellArmed) && System.currentTimeMillis() - this.sellArmedAt < 4000L;
         String var20 = SheetApp.num(var1.sellDollars()) + " $" + (var1.sellMaterials() > 0L ? " и " + SheetApp.num(var1.sellMaterials()) + " троф." : "");
         this.button(
            (var19 ? "Точно продать за " : "Продать за ") + var20,
            var15,
            var18,
            var24,
            var17,
            var19 ? -5752272 : -14015716,
            -13686752,
            -1055018,
            16.0F,
            () -> {
               if (var1.id().equals(this.sellArmed) && System.currentTimeMillis() - this.sellArmedAt < 4000L) {
                  this.sellArmed = "";
                  AppsClient.send("veh", 2, var1xx -> var1xx.writeUtf(var1.id(), 16));
               } else {
                  this.sellArmed = var1.id();
                  this.sellArmedAt = System.currentTimeMillis();
               }
            }
         );
         this.mark("sell:" + var1.id(), var15, var18, var24, var17);
      }
   }

   private void customMarks(VehiclesApp.Row var1, float var2, float var3, float var4, float var5, float var6) {
      if (var1.customised()) {
         float var7 = var3 + 192.0F;
         float var8 = var5;
         float var9 = var5 + var6;
         if (var1.graffitiBought()) {
            var8 = this.chip(var5, var7, "ГРАФФИТИ", -998837, true, var9) + 8.0F;
         }

         this.chip(var8, var7, "ЗАКАСТОМИЗИРОВАНО", -11546171, false, var9);
         ArrayList var10 = new ArrayList();
         if (var1.ownColour()) {
            var10.add("СВОЯ ОКРАСКА");
         }

         if (var1.kits() > 0) {
            var10.add("ОБВЕСЫ: " + var1.kits());
         }

         if (var1.graffitiBought()) {
            var10.add(var1.graffitiDrawn() ? "РИСУНОК НАНЕСЁН" : "РИСУНОК НЕ НАНЕСЁН");
         }

         var8 = var1.graffitiBought() ? var8 + this.tw("ЗАКАСТОМИЗИРОВАНО", 12.0F) + 48.0F : var5 + this.tw("ЗАКАСТОМИЗИРОВАНО", 12.0F) + 48.0F;
         if (!var10.isEmpty() && var9 - var8 > 60.0F) {
            this.textMid(this.fit(String.join(" · ", var10), 13.0F, var9 - var8), var8, var7, 13.0F, -6056318, 0);
         }
      }
   }

   private float chip(float var1, float var2, String var3, int var4, boolean var5, float var6) {
      float var7 = 24.0F;
      float var8 = 9.0F;
      float var9 = 16.0F;
      float var10 = 6.0F;
      float var11 = 12.0F;
      float var12 = var8 + var9 + var10 + this.tw(var3, var11) + var8;
      if (var1 + var12 > var6) {
         return var1 - 8.0F;
      } else {
         this.plate(var1, var2 - var7 / 2.0F, var1 + var12, var2 + var7 / 2.0F, 2, mix(-15265008, var4, 0.14F), mix(var4, -16777216, 0.2F));
         float var13 = var1 + var8;
         float var14 = var2 - var9 / 2.0F;
         if (var5) {
            this.sprayCan(var13, var14, var4);
         } else {
            this.pixelArt(STAR, var13, var14, 2.0F, var4);
         }

         this.textMid(var3, var13 + var9 + var10, var2, var11, var4, 0);
         return var1 + var12;
      }
   }

   private void sprayCan(float var1, float var2, int var3) {
      float var4 = 2.0F;
      this.pixelArt(SPRAY_CAN, var1, var2, var4, var3);
      this.fill(var1 + var4, var2 + 5.0F * var4, var1 + 5.0F * var4, var2 + 6.0F * var4, mix(var3, -16777216, 0.45F));
      this.fill(var1 + 5.0F * var4, var2 + var4, var1 + 6.0F * var4, var2 + 2.0F * var4, -36939);
      this.fill(var1 + 6.5F * var4, var2, var1 + 7.5F * var4, var2 + var4, -10496792);
      this.fill(var1 + 6.5F * var4, var2 + 2.0F * var4, var1 + 7.5F * var4, var2 + 3.0F * var4, -4919189);
   }

   private String where(VehiclesApp.Row var1) {
      LocalPlayer var2 = Minecraft.getInstance().player;
      String var3 = String.format(Locale.ROOT, "X %.0f  Z %.0f", var1.x(), var1.z());
      if (var2 != null && var2.level().dimension().location().toString().equals(var1.dim())) {
         double var4 = Math.hypot(var2.getX() - var1.x(), var2.getZ() - var1.z());
         return var3 + "   " + (var4 >= 1000.0 ? String.format(Locale.ROOT, "%.1f км", var4 / 1000.0) : (int)var4 + " м");
      } else {
         return var3;
      }
   }

   public record Row(
      String id,
      String registry,
      String name,
      int status,
      long respawnLeftMs,
      boolean located,
      String dim,
      double x,
      double y,
      double z,
      boolean painted,
      long receivedAt,
      int custom,
      int kits,
      long sellDollars,
      long sellMaterials,
      int occ
   ) {
      public boolean graffitiBought() {
         return (this.custom & 1) != 0 || this.painted;
      }

      public boolean graffitiDrawn() {
         return (this.custom & 2) != 0 || this.painted;
      }

      public boolean ownColour() {
         return (this.custom & 4) != 0;
      }

      public boolean customised() {
         return this.graffitiBought() || this.ownColour() || this.kits > 0 || (this.custom & 8) != 0;
      }
   }
}
