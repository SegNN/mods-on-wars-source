package com.flpv.client.kpk.app;

import com.flpv.client.kpk.AppWindow;
import com.flpv.client.org.OrgFlags;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;

abstract class OrgUi extends StyledApp {
   static final OrgFlags.FlagDef[] FLAGS = OrgFlags.FLAGS;
   static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM HH:mm");
   static final ZoneId MOSCOW = ZoneId.of("Europe/Moscow");
   private static final String[] KIND_IDS = new String[]{"capture", "kill", "defend", "escort", "ally", "other"};
   private static final int[] UNIT_MINUTES = new int[]{1, 60, 1440};
   private static final String[] UNIT_NAMES = new String[]{"Минут", "Часов", "Дней"};
   private int cScroll;
   private boolean orderDialog;
   private int orderKind;
   private int orderUnit = 2;
   private final AppWindow.Field fTime = new AppWindow.Field("срок", 4);
   private final AppWindow.Field fTitle = new AppWindow.Field("название задания", 40);
   private final AppWindow.Field fDesc = new AppWindow.Field("описание: что нужно сделать", 160);
   private final AppWindow.Field fDollars = new AppWindow.Field("доллары", 9);
   private String armed = "";
   private long armedAt;

   static OrgFlags.FlagDef flagOf(String var0) {
      return OrgFlags.of(var0);
   }

   void drawFlag(String var1, float var2, float var3, float var4, float var5) {
      this.drawFlag(var1, null, var2, var3, var4, var5);
   }

   void drawFlag(String var1, byte[] var2, float var3, float var4, float var5, float var6) {
      ResourceLocation var7 = OrgFlags.picture(var1);
      if (var7 != null) {
         this.fill(var3 - 2.0F, var4 - 2.0F, var5 + 2.0F, var6 + 2.0F, -16053752);
         this.tex(var7, var3, var4, var5, var6, -1);
      } else {
         if ("custom".equals(var1)) {
            ResourceLocation var8 = OrgFlags.texture(var2);
            if (var8 != null) {
               this.fill(var3 - 2.0F, var4 - 2.0F, var5 + 2.0F, var6 + 2.0F, -16053752);
               this.tex(var8, var3, var4, var5, var6, -1);
               return;
            }
         }

         OrgFlags.FlagDef var13 = flagOf(var1);
         float var9 = var5 - var3;
         float var10 = var6 - var4;
         this.fill(var3 - 2.0F, var4 - 2.0F, var5 + 2.0F, var6 + 2.0F, -16053752);
         switch (var13.pattern()) {
            case 1:
               this.fill(var3, var4, var5, var4 + var10 / 2.0F, var13.c1());
               this.fill(var3, var4 + var10 / 2.0F, var5, var6, var13.c2());
               break;
            case 2:
               this.fill(var3, var4, var3 + var9 / 2.0F, var6, var13.c1());
               this.fill(var3 + var9 / 2.0F, var4, var5, var6, var13.c2());
               break;
            case 3:
               this.fill(var3, var4, var5, var6, var13.c1());
               this.triangle(var3, var6, var5, var6, var5, var4, var13.c2());
               break;
            case 4:
               this.fill(var3, var4, var5, var6, var13.c1());
               this.fill(var3, var4 + var10 / 3.0F, var5, var4 + 2.0F * var10 / 3.0F, var13.c2());
               break;
            case 5:
               this.fill(var3, var4, var5, var6, var13.c1());
               float var14 = Math.max(3.0F, var10 * 0.1F);
               this.fill(var3 + var14, var4 + var14, var5 - var14, var6 - var14, var13.c2());
               break;
            case 6:
               this.fill(var3, var4, var5, var6, var13.c1());
               float var11 = Math.max(4.0F, var10 * 0.16F);
               float var12 = var3 + var9 * 0.36F;
               this.fill(var12 - var11 / 2.0F, var4, var12 + var11 / 2.0F, var6, var13.c2());
               this.fill(var3, (var4 + var6) / 2.0F - var11 / 2.0F, var5, (var4 + var6) / 2.0F + var11 / 2.0F, var13.c2());
               break;
            default:
               this.fill(var3, var4, var5, var6, var13.c1());
         }

         float var15 = Math.min(var9, var10) * 0.62F;
         this.icon(var13.icon(), (var3 + var5) / 2.0F + 1.0F, (var4 + var6) / 2.0F + 1.0F, var15, -872415232);
         this.icon(var13.icon(), (var3 + var5) / 2.0F, (var4 + var6) / 2.0F, var15, var13.iconColor());
      }
   }

   protected OrgUi(Runnable var1) {
      super(var1);
   }

   static String money(long var0) {
      return SheetApp.num(var0);
   }

   static String when(long var0) {
      return DATE.format(Instant.ofEpochMilli(var0).atZone(MOSCOW)) + " МСК";
   }

   static String left(long var0) {
      long var2 = Math.max(0L, var0) / 1000L;
      long var4 = var2 / 86400L;
      long var6 = var2 % 86400L / 3600L;
      long var8 = var2 % 3600L / 60L;
      if (var4 > 0L) {
         return var4 + " д " + var6 + " ч";
      } else {
         return var6 > 0L ? var6 + " ч " + var8 + " мин" : Math.max(1L, var8) + " мин";
      }
   }

   static String kindName(String var0) {
      return switch (var0) {
         case "capture" -> "Помощь в захвате";
         case "kill" -> "Ликвидация игроков";
         case "defend" -> "Оборона точки";
         case "escort" -> "Сопровождение";
         case "ally" -> "Временный союз";
         default -> "Другое";
      };
   }

   static int kindColor(String var0) {
      return switch (var0) {
         case "capture" -> -10832651;
         case "kill" -> -2070182;
         case "defend" -> -8402566;
         case "escort" -> -13842768;
         case "ally" -> -4944641;
         default -> -6056318;
      };
   }

   static String kindIcon(String var0) {
      return switch (var0) {
         case "capture" -> "crosshair";
         case "kill" -> "skull";
         case "defend" -> "shield";
         case "escort" -> "truck";
         case "ally" -> "link";
         default -> "board";
      };
   }

   protected void requestContracts() {
      AppsClient.send("org", 10);
   }

   private boolean arm(String var1) {
      long var2 = System.currentTimeMillis();
      if (var1.equals(this.armed) && var2 - this.armedAt < 3500L) {
         this.armed = "";
         return true;
      } else {
         this.armed = var1;
         this.armedAt = var2;
         return false;
      }
   }

   private boolean isArmed(String var1) {
      return var1.equals(this.armed) && System.currentTimeMillis() - this.armedAt < 3500L;
   }

   private static boolean operator() {
      LocalPlayer var0 = Minecraft.getInstance().player;
      return var0 != null && var0.hasPermissions(2);
   }

   protected void drawContracts(float var1, float var2, float var3, float var4, boolean var5) {
      if (!OrgState.cKnown) {
         this.textMid("Загрузка…", (var1 + var3) / 2.0F, (var2 + var4) / 2.0F, 18.0F, -6056318, 1);
      } else {
         if (!var5) {
            if (OrgState.canOrder) {
               this.btn("Заказать контракт", var3 - 240.0F, var2, var3, var2 + 42.0F, -2307672, -15068147, 16.0F, "order", () -> {
                  this.orderDialog = true;
                  this.fTitle.clear();
                  this.fDesc.clear();
                  this.fDollars.clear();
                  this.fDollars.numeric = true;
                  this.fTime.numeric = true;
                  this.fTime.clear();
                  this.fTime.text = "3";
                  this.orderUnit = 2;
                  this.focus(this.fTitle);
               });
            }

            this.textMid(
               this.fit("В казне фракции " + money(OrgState.facDollars) + " $ и " + money(OrgState.facMaterials) + " трофеев", 17.0F, var3 - var1 - 260.0F),
               var1 + 4.0F,
               var2 + 21.0F,
               17.0F,
               -998837,
               0
            );
         } else {
            this.textMid(
               "Взято " + OrgState.takenCount + " из " + OrgState.takenMax,
               var3 - 4.0F,
               var2 + 21.0F,
               17.0F,
               OrgState.takenCount >= OrgState.takenMax ? -2511252 : -1055018,
               2
            );
            this.textMid(
               OrgState.pmcLeader ? "Заказы фракций: берёте вы, командир" : "Заказы фракций: берёт командир компании",
               var1 + 4.0F,
               var2 + 21.0F,
               17.0F,
               -6056318,
               0
            );
         }

         float var6 = var2 + 56.0F;
         float var7 = 124.0F;
         float var8 = 10.0F;
         int var9 = OrgState.CONTRACTS.size();
         if (var9 == 0) {
            this.textMid(var5 ? "Свободных контрактов пока нет" : "Контрактов нет", (var1 + var3) / 2.0F, (var6 + var4) / 2.0F - 10.0F, 20.0F, -1055018, 1);
            this.textMid(
               var5
                  ? "Фракции выкладывают заказы здесь."
                  : (OrgState.canOrder ? "Закажите первый: награда уйдёт в залог из казны фракции." : "Контракты заказывает лидер или генерал фракции."),
               (var1 + var3) / 2.0F,
               (var6 + var4) / 2.0F + 20.0F,
               16.0F,
               -6056318,
               1
            );
            if (this.orderDialog) {
               this.drawOrder();
            }
         } else {
            int var10 = Math.max(1, (int)((var4 - var6 + var8) / (var7 + var8)));
            int var11 = Math.max(0, var9 - var10);
            this.cScroll = Math.max(0, Math.min(var11, this.cScroll));
            if (!this.orderDialog) {
               this.wheel(var1, var6, var3, var4, var1x -> this.cScroll -= var1x);
            }

            this.clip(var1, var6, var3, var4);

            for (int var12 = 0; var12 < var10 + 1 && this.cScroll + var12 < var9; var12++) {
               float var13 = var6 + var12 * (var7 + var8);
               this.card(OrgState.CONTRACTS.get(this.cScroll + var12), var1, var13, var3 - 10.0F, var13 + var7, var5);
            }

            this.unclip();
            if (var11 > 0) {
               this.scroller(var3 - 4.0F, var6, var4, var10, var9, (float)this.cScroll / var11);
            }

            if (this.orderDialog) {
               this.drawOrder();
            }
         }
      }
   }

   private void card(OrgState.Contract var1, float var2, float var3, float var4, float var5, boolean var6) {
      boolean var7 = "OPEN".equals(var1.status());
      boolean var8 = "TAKEN".equals(var1.status());
      boolean var9 = "DONE".equals(var1.status());
      int var10 = kindColor(var1.kind());
      this.panel(var2, var3, var4, var5, -14936044, var8 ? -7704520 : -13423838);
      this.tile(kindIcon(var1.kind()), var2 + 16.0F, var3 + 14.0F, 64.0F, -2307672);
      float var11 = var2 + 96.0F;
      float var12 = var4 - 16.0F;
      String var13 = var7 ? "Открыт" : (var8 ? "Взят" : (var9 ? "Выполнен" : ("CANCELLED".equals(var1.status()) ? "Отменён" : "Истёк")));
      int var14 = var7 ? -8402566 : (var8 ? -2511252 : (var9 ? -1055018 : -6056318));
      this.textMid(var13, var12, var3 + 20.0F, 16.0F, var14, 2);
      float var15 = var12 - this.tw(var13, 16.0F) - 24.0F;
      String var16 = var1.factionLabel().isEmpty() ? "Заказ" : var1.factionLabel();
      this.textMid(var16, var15, var3 + 20.0F, 16.0F, "red".equals(var1.faction()) ? -1539985 : -8538912, 2);
      this.textMid(this.fit(kindName(var1.kind()), 14.0F, var15 - this.tw(var16, 16.0F) - var11 - 12.0F), var11, var3 + 18.0F, 14.0F, var10, 0);
      this.textMid(this.fit(var1.title(), 19.0F, var12 - var11), var11, var3 + 42.0F, 19.0F, -1055018, 0);
      this.paragraph(var1.desc().isEmpty() ? "Описания нет." : var1.desc(), var11, var3 + 66.0F, 15.0F, var12 - var11, -6056318, 1);
      float var17 = var5 - 20.0F;
      String var18 = money(var1.dollars()) + " $";
      String var19 = money(var1.materials()) + " троф.";
      this.textMid(var18, var11, var17, 18.0F, var1.dollars() > 0L ? -998837 : -6056318, 0);
      float var20 = var11 + this.tw(var18, 18.0F) + 22.0F;
      this.icon("trophy", var20 + 9.0F, var17, 16.0F, var1.materials() > 0 ? -2307672 : -6056318);
      this.textMid(var19, var20 + 24.0F, var17, 16.0F, var1.materials() > 0 ? -1055018 : -6056318, 0);
      float var21 = var20 + 24.0F + this.tw(var19, 16.0F) + 22.0F;
      String var22 = var7
         ? "ждёт исполнителя ещё " + left(var1.expires() - System.currentTimeMillis())
         : (var8 ? "исполняет " + var1.orgName() : (var9 ? "выплачено: " + var1.orgName() : ""));
      this.textMid(this.fit(var22, 14.0F, var4 - (var6 ? 160 : 350) - var21), var21, var17, 14.0F, -6056318, 0);
      float var23 = 130.0F;
      float var24 = 34.0F;
      float var25 = var5 - 12.0F;
      float var26 = var25 - var24;
      float var27 = var4 - 14.0F;
      boolean var28 = var1.mineSide() && OrgState.canOrder || operator();
      if (var6) {
         if (var7 && OrgState.pmcLeader) {
            this.btn(
               "Взять",
               var27 - var23,
               var26,
               var27,
               var25,
               -2307672,
               -15068147,
               16.0F,
               "take:" + var1.id(),
               () -> AppsClient.send("org", 12, var1x -> var1x.writeInt(var1.id()))
            );
         } else if (var8 && var1.mineOrg() && OrgState.pmcLeader) {
            String var29 = "drop:" + var1.id();
            this.btn(
               this.isArmed(var29) ? "Точно?" : "Отказаться",
               var27 - var23,
               var26,
               var27,
               var25,
               this.isArmed(var29) ? -2070182 : -14936044,
               -1055018,
               15.0F,
               var29,
               () -> {
                  if (this.arm(var29)) {
                     AppsClient.send("org", 13, var1xx -> var1xx.writeInt(var1.id()));
                  }
               }
            );
         } else if (var8 && var1.mineOrg()) {
            this.dead("Вы исполняете", var27 - var23 - 8.0F, var26, var27, var25, -2511252, 15.0F);
         }
      } else if (var28 && (var7 || var8)) {
         String var31 = "cancel:" + var1.id();
         this.btn(
            this.isArmed(var31) ? "Точно?" : "Отменить",
            var27 - 110.0F,
            var26,
            var27,
            var25,
            this.isArmed(var31) ? -2070182 : mix(-2070182, -16777216, 0.45F),
            -1055018,
            15.0F,
            var31,
            () -> {
               if (this.arm(var31)) {
                  AppsClient.send("org", 15, var1xx -> var1xx.writeInt(var1.id()));
               }
            }
         );
         if (var8) {
            String var30 = "done:" + var1.id();
            this.btn(
               this.isArmed(var30) ? "Подтвердить выплату" : "Выполнено",
               var27 - 110.0F - 10.0F - 200.0F,
               var26,
               var27 - 120.0F,
               var25,
               -2307672,
               -15068147,
               15.0F,
               var30,
               () -> {
                  if (this.arm(var30)) {
                     AppsClient.send("org", 14, var1xx -> var1xx.writeInt(var1.id()));
                  }
               }
            );
         }
      }
   }

   private void drawOrder() {
      this.popupLayer();
      this.absorb(0.0F, 0.0F, this.W, this.H, () -> this.orderDialog = false);
      this.fill(0.0F, 0.0F, this.W, this.H, -1442840576);
      float var1 = Math.min(760.0F, this.W - 80.0F);
      float var2 = 470.0F;
      float var3 = (this.W - var1) / 2.0F;
      float var4 = (this.H - var2) / 2.0F;
      float var5 = var3 + var1;
      float var6 = var4 + var2;
      this.absorb(var3, var4, var5, var6, () -> {});
      this.fill(var3, var4, var5, var6, -15265008);
      this.outline(var3, var4, var5, var6, 1.0F, -10793409);
      this.textMid("Заказ контракта", var3 + 28.0F, var4 + 32.0F, 23.0F, -1055018, 0);
      this.textMid("Награда уходит в залог из казны фракции и вернётся при отмене", var3 + 28.0F, var4 + 60.0F, 15.0F, -6056318, 0);
      float var7 = var3 + 28.0F;
      float var8 = var1 - 56.0F;
      this.textMid("Задание", var7, var4 + 90.0F, 14.0F, -6056318, 0);
      float var9 = var7;
      float var10 = var4 + 106.0F;

      for (int var11 = 0; var11 < KIND_IDS.length; var11++) {
         int var12 = var11;
         String var13 = kindName(KIND_IDS[var11]);
         float var14 = this.tw(var13, 14.0F) + 24.0F;
         if (var9 + var14 > var5 - 28.0F) {
            var9 = var7;
            var10 += 40.0F;
         }

         boolean var15 = this.orderKind == var11;
         this.choice(var13, var9, var10, var9 + var14, var10 + 32.0F, var15, 14.0F, () -> this.orderKind = var12);
         this.mark("kind" + var11, var9, var10, var9 + var14, var10 + 32.0F);
         var9 += var14 + 8.0F;
      }

      float var18 = var10 + 52.0F;
      this.field(this.fTitle, var7, var18, var7 + var8, var18 + 40.0F, 15.0F, -1055018, -6056318, -13620959, -13423838, -2511252);
      this.mark("f_title", var7, var18, var7 + var8, var18 + 40.0F);
      this.field(this.fDesc, var7, var18 + 50.0F, var7 + var8, var18 + 90.0F, 14.0F, -1055018, -6056318, -13620959, -13423838, -2511252);
      this.mark("f_desc", var7, var18 + 50.0F, var7 + var8, var18 + 90.0F);
      float var19 = (var8 - 12.0F) / 2.0F;
      this.textMid("Доллары", var7, var18 + 110.0F, 14.0F, -6056318, 0);
      this.field(this.fDollars, var7, var18 + 124.0F, var7 + var19, var18 + 164.0F, 16.0F, -1055018, -6056318, -13620959, -13423838, -8402566);
      this.mark("f_dollars", var7, var18 + 124.0F, var7 + var19, var18 + 164.0F);
      this.textMid(
         this.fit("Не больше пятой части казны: " + money(OrgState.facDollars / 5L) + " $", 14.0F, var19),
         var7 + var19 + 12.0F,
         var18 + 144.0F,
         14.0F,
         -6056318,
         0
      );
      this.textMid("Ждёт исполнителя", var7, var18 + 187.0F, 15.0F, -6056318, 0);
      float var20 = var7 + 150.0F;
      this.field(this.fTime, var20, var18 + 172.0F, var20 + 70.0F, var18 + 202.0F, 15.0F, -1055018, -6056318, -13620959, -13423838, -10832651);
      this.mark("f_time", var20, var18 + 172.0F, var20 + 70.0F, var18 + 202.0F);
      var20 += 82.0F;

      for (int var22 = 0; var22 < UNIT_MINUTES.length; var22++) {
         int var24 = var22;
         boolean var16 = this.orderUnit == var22;
         this.choice(UNIT_NAMES[var22], var20, var18 + 172.0F, var20 + 82.0F, var18 + 202.0F, var16, 14.0F, () -> this.orderUnit = var24);
         this.mark("unit" + var22, var20, var18 + 172.0F, var20 + 82.0F, var18 + 202.0F);
         var20 += 88.0F;
      }

      long var23 = this.waitMinutes();
      this.textMid(
         this.fit(left(var23 * 60000L) + (var23 == this.orderWaitRaw() ? "" : ", от 10 мин до 30 дней"), 14.0F, var5 - 28.0F - var20 - 4.0F),
         var20 + 4.0F,
         var18 + 187.0F,
         14.0F,
         -6056318,
         0
      );
      float var25 = var6 - 62.0F;
      float var17 = var6 - 18.0F;
      this.btn("Отмена", var5 - 28.0F - 340.0F, var25, var5 - 28.0F - 180.0F, var17, -14936044, -1055018, 16.0F, "order_cancel", () -> this.orderDialog = false);
      this.btn("Заказать", var5 - 28.0F - 160.0F, var25, var5 - 28.0F, var17, -2307672, -15068147, 16.0F, "order_send", this::sendOrder);
      this.baseLayer();
   }

   private void sendOrder() {
      long var1 = parse(this.fDollars.text);
      String var3 = KIND_IDS[Math.max(0, Math.min(KIND_IDS.length - 1, this.orderKind))];
      String var4 = this.fTitle.text.trim();
      String var5 = this.fDesc.text.trim();
      int var6 = (int)this.waitMinutes();
      int var7 = Math.max(1, var6 / 60);
      this.orderDialog = false;
      AppsClient.send("org", 11, var7x -> {
         var7x.writeUtf(var3, 16);
         var7x.writeUtf(var4, 60);
         var7x.writeUtf(var5, 200);
         var7x.writeLong(var1);
         var7x.writeInt(0);
         var7x.writeInt(var7);
         var7x.writeInt(var6);
      });
   }

   private long orderWaitRaw() {
      return Math.min(10000000L, parse(this.fTime.text)) * UNIT_MINUTES[Math.max(0, Math.min(UNIT_MINUTES.length - 1, this.orderUnit))];
   }

   private long waitMinutes() {
      return Math.max(10L, Math.min(43200L, this.orderWaitRaw()));
   }

   protected static long parse(String var0) {
      try {
         return var0 != null && !var0.isEmpty() ? Math.min(2000000000L, Long.parseLong(var0.trim())) : 0L;
      } catch (NumberFormatException var2) {
         return 0L;
      }
   }

   protected boolean orderOpen() {
      return this.orderDialog;
   }

   protected void rpanel(float var1, float var2, float var3, float var4, int var5, int var6) {
      this.plate(var1, var2, var3, var4, 2, var6, var5, mix(var5, -1, 0.05F), mix(var5, -16777216, 0.25F), false);
   }

   protected static int CARD() {
      return -13620959;
   }
}
