package com.flpv.client.kpk.app;

import com.flpv.client.hangar.VehiclePics;
import com.flpv.client.kpk.AppHostScreen;
import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.MenuSection;
import com.flpv.client.kpk.TabletScreen;
import com.flpv.look.LookFaceMasks;
import com.flpv.util.FLPVSite;
import com.fpsvo.client.menu.SvoPauseScreen;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public final class DonateApp extends StyledApp {
   static int coins;
   static String storeUrl = "https://frontpole.ru";
   static final List<DonateApp.Offer> OFFERS = new ArrayList<>();
   static final Map<String, String> PICS = new HashMap<>();
   static final Set<String> HEAVY = new HashSet<>();
   static boolean known;
   private static int tab;
   private static String resultText = "";
   private static boolean resultOk;
   private static long resultAt;
   private static boolean resultFresh;
   static String buying = "";
   private float pollIn;
   static DonateApp.Receipt receipt;
   static final String CONTACT = "@pipkas15";
   private DonateApp.Offer ordering;
   private final AppWindow.Field orderModel = new AppWindow.Field("например: Т-90М «Прорыв» в зимнем камуфляже", 60);
   private final AppWindow.Field orderText = new AppWindow.Field("подробно: вид, цвета, обвесы, характеристики…", 300);
   private float scrollY;
   private static float testScroll = -1.0F;
   static final Map<String, ResourceLocation> PICTURES;
   static final ResourceLocation GROUND = pic("ground");
   private final Map<String, Float> hoverAnim = new HashMap<>();
   private static final float STRIP = 50.0F;
   private static final float PAD = 8.0F;
   private static int exAmount;
   private long seenBankToast = BankApp.toastAt;
   private static final List<List<String>> ROW_ORDER;

   public DonateApp(Runnable var1) {
      super(var1);
      known = false;
      AppsClient.send("don", 1);
      AppsClient.send("bank", 1);
      this.orderModel.player = true;
      this.orderText.player = true;
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         coins = var1.readInt();
         storeUrl = FLPVSite.fix(var1.readUtf(120));
         int var2 = var1.readVarInt();
         OFFERS.clear();
         PICS.clear();
         HEAVY.clear();

         for (int var3 = 0; var3 < var2; var3++) {
            String var4 = var1.readUtf(16);
            String var5 = var1.readUtf(60);
            String var6 = var1.readUtf(80);
            int var7 = var1.readVarInt();
            ArrayList var8 = new ArrayList();

            for (int var9 = 0; var9 < var7; var9++) {
               String var10 = var1.readUtf(120);
               if (var9 < 10) {
                  var8.add(var10);
               }
            }

            DonateApp.Offer var22 = new DonateApp.Offer(
               var4, var5, var6, var8, var1.readInt(), var1.readBoolean(), var1.readInt(), var1.readInt(), var1.readBoolean()
            );
            if (var3 < 24) {
               OFFERS.add(var22);
            }
         }

         if (var1.readableBytes() > 0) {
            int var11 = var1.readVarInt();

            for (int var13 = 0; var13 < var11; var13++) {
               String var16 = var1.readUtf(16);
               String var19 = var1.readUtf(80);
               boolean var21 = var1.readBoolean();
               PICS.put(var16, var19);
               if (var21) {
                  HEAVY.add(var16);
               }
            }
         }

         boolean var12 = false;

         for (DonateApp.Offer var17 : OFFERS) {
            var12 |= "cases".equals(var17.id());
         }

         if (!var12) {
            OFFERS.add(
               new DonateApp.Offer(
                  "cases",
                  "КЕЙСЫ СО СКИНАМИ",
                  "СКИНЫ НА ОРУЖИЕ И НОЖИ · ОСМОТР В 3D",
                  List.of(
                     "Кейс на каждое оружие и кейс с ножами",
                     "Шансы редкостей видны до открытия",
                     "Каждую вещь кейса можно осмотреть в 3D",
                     "Лишние скины продаются другим игрокам"
                  ),
                  50,
                  true,
                  0,
                  -1,
                  false
               )
            );
         }

         boolean var15 = false;

         for (DonateApp.Offer var20 : OFFERS) {
            var15 |= "xmask".equals(var20.id());
         }

         if (!var15) {
            OFFERS.add(
               new DonateApp.Offer(
                  "xmask",
                  "ЭКСКЛЮЗИВНАЯ МАСКА",
                  "САМЫЙ ПРОРАБОТАННЫЙ ДИЗАЙН НА СЕРВЕРЕ",
                  List.of(
                     "Дизайн, с которым не сравнится ни одна маска",
                     "Перья, карты, пламя и детали, каких нет у других",
                     "Перед покупкой маску можно осмотреть в 3D",
                     "Надевается в шкафчике, видна всем"
                  ),
                  LookFaceMasks.Rarity.EXCLUSIVE.coins,
                  true,
                  0,
                  -1,
                  false
               )
            );
         }

         known = true;
      } else if (var0 == 3) {
         receipt = new DonateApp.Receipt(
            var1.readVarInt(),
            var1.readLong(),
            var1.readUtf(60),
            var1.readUtf(120),
            var1.readUtf(600),
            var1.readVarInt(),
            var1.readUtf(40),
            var1.readUtf(16)
         );
      } else if (var0 == 2) {
         resultOk = var1.readBoolean();
         resultText = var1.readUtf(120);
         resultAt = System.currentTimeMillis();
         resultFresh = true;
      }
   }

   @Override
   protected void update(float var1) {
      if (BankApp.toastAt != this.seenBankToast) {
         this.seenBankToast = BankApp.toastAt;
         this.say(BankApp.toast, BankApp.toastOk);
         AppsClient.send("don", 1);
      }

      this.pollIn -= var1;
      if (this.pollIn <= 0.0F) {
         this.pollIn = 6.0F;
         AppsClient.send("don", 1);
      }

      showResult(this);
   }

   static void showResult(StyledApp var0) {
      if (resultFresh) {
         resultFresh = false;
         var0.say(resultText, resultOk);
         AppsClient.send("mask", 1);
         boolean var1 = "sso".equals(buying) || "pmc".equals(buying);
         buying = "";
         if (resultOk && var1 && Minecraft.getInstance().screen instanceof TabletScreen var2) {
            var2.openChild(var0x -> new OrgApp(var0x));
         }
      }
   }

   static String safeUrl() {
      try {
         URI var0 = URI.create(storeUrl);
         String var1 = var0.getHost() == null ? "" : var0.getHost().toLowerCase(Locale.ROOT);
         if ("https".equalsIgnoreCase(var0.getScheme()) && (var1.equals("frontpole.ru") || var1.endsWith(".frontpole.ru"))) {
            return storeUrl;
         }
      } catch (Exception var2) {
      }

      return "https://frontpole.ru";
   }

   private void openStore() {
      openSite(this);
   }

   static void openSite(StyledApp var0) {
      String var1 = safeUrl();

      try {
         Util.getPlatform().openUri(var1);
      } catch (Throwable var4) {
      }

      try {
         Minecraft.getInstance().keyboardHandler.setClipboard(var1);
      } catch (Throwable var3) {
      }

      var0.say("Магазин открыт в браузере (ссылка скопирована)", true);
   }

   private static String num(int var0) {
      return String.format(Locale.US, "%,d", var0);
   }

   static boolean isVehicle(String var0) {
      return var0 != null && var0.length() == 9 && var0.charAt(0) == 'v';
   }

   static String iconOf(String var0) {
      if (isVehicle(var0)) {
         return "tank";
      } else {
         return switch (var0) {
            case "sso" -> "shield";
            case "pmc" -> "skull";
            case "unit" -> "unlock";
            case "gskin", "gkeep" -> "gun";
            case "gearkeep" -> "shield";
            case "cases" -> "gem";
            case "ovehicle" -> "tank";
            case "oweapon" -> "gun";
            case "oarmor" -> "shield";
            case "ofigure" -> "user";
            case "toyota" -> "truck";
            case "xmask" -> "skull";
            default -> "patch";
         };
      }
   }

   static int colorOf(String var0) {
      if (isVehicle(var0)) {
         return HEAVY.contains(var0) ? -12806432 : -6501554;
      } else {
         return switch (var0) {
            case "sso" -> -15043;
            case "pmc" -> -42419;
            case "unit" -> -11552769;
            case "gskin" -> -2511252;
            case "gkeep" -> -2074022;
            case "gearkeep" -> -998837;
            case "dpatch" -> -4861846;
            case "cases" -> -6652929;
            case "ovehicle" -> -7491506;
            case "oweapon" -> -678365;
            case "oarmor" -> -4734342;
            case "ofigure" -> -5215544;
            case "toyota" -> -7362470;
            case "xmask" -> -1657822;
            default -> -13246268;
         };
      }
   }

   @Override
   protected void draw() {
      if (receipt != null) {
         this.ordering = null;
      }

      this.setModal(this.ordering != null || receipt != null);
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -15067630);
      float var1 = 0.5F + 0.5F * (float)Math.sin(this.time * 1.3);
      this.gradient(
         0.0F,
         0.0F,
         this.W,
         this.H,
         mix(-15067630, -12965354, 0.3F + 0.12F * var1),
         mix(-15067630, -12963288, 0.3F),
         -15067630,
         mix(-15067630, -13818080, 0.24F)
      );
      this.header("МАРКЕТ", "МАГАЗИН ЗА FP КОИНЫ", 0.0F);
      String var2 = num(coins) + " FP";
      float var3 = this.tw(var2, 26.0F) + 84.0F;
      float var4 = this.W - 18.0F - 14.0F - var3;
      float var5 = 30.0F;
      float var6 = 82.0F;
      this.panel(var4 - 3.0F, var5 - 3.0F, this.W - 18.0F - 11.0F, var6 + 3.0F, mix(-998837, -16777216, 0.6F), mix(-998837, -1, 0.12F));
      this.panel(var4, var5, this.W - 18.0F - 14.0F, var6, -14936044, -998837);
      this.coin(var4 + 30.0F, 56.0F, 34.0F);
      this.textMid(var2, this.W - 18.0F - 28.0F, 56.0F, 26.0F, -998837, 2);
      if (!known) {
         this.textMid("ЗАГРУЗКА…", this.W / 2.0F, this.H / 2.0F, 20.0F, -6056318, 1);
         this.drawToast();
      } else if (AppsClient.outdated("don")) {
         this.versionNotice(this.W / 2.0F, this.H / 2.0F - 80.0F, Math.min(560.0F, this.W - 80.0F));
      } else {
         ArrayList var7 = new ArrayList();
         ArrayList var8 = new ArrayList();

         for (DonateApp.Offer var10 : OFFERS) {
            (isVehicle(var10.id()) ? var8 : var7).add(var10);
         }

         if (var8.isEmpty()) {
            tab = 0;
         } else {
            this.tabs(var4 - 16.0F, var8.size());
         }

         float var27 = 108.0F;
         float var28 = 14.0F;
         float var11 = 112.0F;
         float var12 = this.H - 18.0F - var11 - var28;
         float var13 = (this.W - 36.0F - var28) / 2.0F;
         if (tab == 1) {
            int var14 = Math.min(var8.size(), 6);
            int var15 = Math.max(1, (var14 + 1) / 2);
            float var16 = (var12 - var27 - var28 * (var15 - 1)) / var15;

            for (int var17 = 0; var17 < var14; var17++) {
               float var18 = 18.0F + var17 % 2 * (var13 + var28);
               float var19 = var27 + var17 / 2 * (var16 + var28);
               this.card((DonateApp.Offer)var8.get(var17), var18, var19, var18 + var13, var19 + var16, false, var17);
            }
         } else {
            List var29 = statusRows(var7);
            float var30 = 4.0F;
            float var31 = (this.W - 36.0F - var30) / 2.0F;
            float var32 = (var31 - 16.0F) * 9.0F / 16.0F + 50.0F + 24.0F;
            float var33 = var29.size() * var32 + Math.max(0, var29.size() - 1) * var30;
            float var34 = Math.max(0.0F, var33 - (var12 - var27));
            if (testScroll >= 0.0F) {
               this.scrollY = testScroll;
               testScroll = -1.0F;
            }

            this.scrollY = Math.max(0.0F, Math.min(var34, this.scrollY));
            this.wheel(18.0F, var27, this.W - 18.0F, var12, var1x -> this.scrollY = Math.max(0.0F, this.scrollY - var1x * 90.0F));
            this.clip(14.0F, var27 - 4.0F, this.W - 18.0F + 4.0F, var12 + 4.0F);
            int var20 = 0;

            for (int var21 = 0; var21 < var29.size(); var21++) {
               List var22 = (List)var29.get(var21);
               float var23 = var27 + var21 * (var32 + var30) - this.scrollY;
               float var24 = var22.size() == 1 ? 18.0F + (this.W - 36.0F - var31) / 2.0F : 18.0F;

               for (int var25 = 0; var25 < var22.size(); var20++) {
                  if (!(var23 + var32 < var27 - 6.0F) && !(var23 > var12 + 6.0F)) {
                     float var26 = var24 + var25 * (var31 + var30);
                     this.offer((DonateApp.Offer)var22.get(var25), var26, var23, var26 + var31, var23 + var32, var20);
                  }

                  var25++;
               }
            }

            this.unclip();
            if (var34 > 0.0F) {
               float var35 = var12 - var27;
               float var36 = Math.max(36.0F, var35 * var35 / var33);
               float var37 = var27 + (var35 - var36) * (this.scrollY / var34);
               this.fill(this.W - 18.0F + 6.0F, var27, this.W - 18.0F + 10.0F, var12, 872415231);
               this.fill(this.W - 18.0F + 6.0F, var37, this.W - 18.0F + 10.0F, var37 + var36, -998837);
            }
         }

         this.store(18.0F, this.H - 18.0F - var11, this.W - 18.0F, this.H - 18.0F);
         if (this.ordering != null) {
            this.drawOrderForm();
         } else if (receipt != null) {
            this.drawReceipt();
         }

         this.drawToast();
      }
   }

   private void tabs(float var1, int var2) {
      float var3 = 40.0F;
      float var4 = 56.0F;
      float var5 = 170.0F;
      float var6 = 10.0F;
      String var7 = "ТЕХНИКА (" + var2 + ")";
      float var9 = var1 - var5;
      this.btn(
         var7,
         var9,
         var4 - var3 / 2.0F,
         var1,
         var4 + var3 / 2.0F,
         tab == 1 ? -998837 : -12568531,
         tab == 1 ? -16777216 : -1055018,
         15.0F,
         "tab:veh",
         () -> tab = 1
      );
      this.btn(
         "СТАТУСЫ",
         var9 - var6 - var5,
         var4 - var3 / 2.0F,
         var9 - var6,
         var4 + var3 / 2.0F,
         tab == 0 ? -998837 : -12568531,
         tab == 0 ? -16777216 : -1055018,
         15.0F,
         "tab:status",
         () -> tab = 0
      );
   }

   private void sparks(float var1, float var2, float var3, float var4, int var5, int var6, int var7, float var8) {
      float var9 = var3 - var1;
      float var10 = var4 - var2;

      for (int var11 = 0; var11 < var7; var11++) {
         double var12 = frac(Math.sin((var11 + 1) * 12.9898 + var6 * 78.233) * 43758.5453);
         double var14 = frac(Math.sin((var11 + 1) * 4.1414 + var6 * 9.31) * 24634.6345);
         double var16 = 0.08 + 0.16 * var14;
         double var18 = frac(this.time * var16 + var12);
         float var20 = (float)Math.sin(Math.PI * var18);
         if (!(var20 <= 0.05F)) {
            float var21 = var1 + (float)(frac(var12 * 7.77 + Math.sin(this.time * 0.7 + var11) * 0.02) * var9);
            float var22 = var4 - (float)(var18 * var10);
            float var23 = var8 * (0.6F + 0.8F * (float)var14);
            int var24 = Math.min(255, (int)(var20 * 190.0F)) << 24 | mix(var5, -1, 0.35F + 0.4F * (float)var12) & 16777215;
            this.fill(var21 - var23 * 1.6F, var22 - var23 * 0.35F, var21 + var23 * 1.6F, var22 + var23 * 0.35F, var24);
            this.fill(var21 - var23 * 0.35F, var22 - var23 * 1.6F, var21 + var23 * 0.35F, var22 + var23 * 1.6F, var24);
            this.fill(
               var21 - var23 * 0.5F, var22 - var23 * 0.5F, var21 + var23 * 0.5F, var22 + var23 * 0.5F, Math.min(255, (int)(var20 * 255.0F)) << 24 | 16777215
            );
         }
      }
   }

   private void shadowMid(String var1, float var2, float var3, float var4, int var5, int var6) {
      this.textMid(var1, var2 + 1.0F, var3 + 1.0F, var4, -1442840576, var6);
      this.textMid(var1, var2, var3, var4, var5, var6);
   }

   private static double frac(double var0) {
      return var0 - Math.floor(var0);
   }

   public static void testScroll(float var0) {
      testScroll = var0;
   }

   private static ResourceLocation pic(String var0) {
      return new ResourceLocation("flpv", "textures/gui/donate/" + var0 + ".png");
   }

   static int pictureColor(String var0) {
      return switch (var0) {
         case "pmc" -> -1559508;
         case "unit" -> -3561914;
         case "patch" -> -7358390;
         default -> colorOf(var0);
      };
   }

   private static int withAlpha(int var0, float var1) {
      return Math.max(0, Math.min(255, Math.round(var1 * 255.0F))) << 24 | var0 & 16777215;
   }

   private static boolean light(int var0) {
      int var1 = var0 >> 16 & 0xFF;
      int var2 = var0 >> 8 & 0xFF;
      int var3 = var0 & 0xFF;
      return var1 * 0.299 + var2 * 0.587 + var3 * 0.114 > 150.0;
   }

   private void offer(DonateApp.Offer var1, float var2, float var3, float var4, float var5, int var6) {
      int var7 = pictureColor(var1.id());
      boolean var8 = var1.term() && var1.owned() > 0 && var1.daysLeft() >= 0;
      boolean var9 = !var1.repeatable() && var1.owned() > 0 && !var8;
      float var10 = var5 - var3 - 50.0F - 24.0F;
      float var11 = Math.min(var4 - var2 - 16.0F, var10 * 2.0F);
      float var12 = Math.min(var10, var11 * 9.0F / 16.0F);
      float var13 = Math.min(1.0F, var12 / var11 * 1.7777778F);
      float var14 = (1.0F - var13) * 0.25F;
      float var15 = var11 + 16.0F;
      float var16 = var12 + 50.0F + 24.0F;
      float var17 = (var2 + var4 - var15) / 2.0F;
      float var18 = var3 + (var5 - var3 - var16) / 2.0F;
      float var19 = var17 + var15;
      float var20 = var18 + var16;
      float var21 = var17 + 8.0F;
      float var22 = var18 + 8.0F;
      float var23 = var21 + var11;
      float var24 = var22 + var12;
      boolean var25 = this.over(var17, var18, var19, var20);
      float var26 = this.hoverAnim.getOrDefault(var1.id(), 0.0F);
      var26 = var25 ? Math.min(1.0F, var26 + this.dt * 6.0F) : Math.max(0.0F, var26 - this.dt * 5.0F);
      this.hoverAnim.put(var1.id(), var26);
      float var27 = var26 * var26 * (3.0F - 2.0F * var26);
      this.panel(var17, var18, var19, var20, mix(var7, -16777216, 0.86F), mix(mix(var7, -16777216, 0.55F), var7, var27));
      float var28 = 1.0F + 0.07F * var27;
      float var29 = (1.0F - 1.0F / var28) / 2.0F;
      float var30 = var14 + var13 / 2.0F;
      float var31 = var13 / 2.0F / var28;
      ResourceLocation var32 = PICTURES.get(var1.id());
      if (var32 != null) {
         this.texUv(GROUND, var21, var22, var23, var24, 0.0F, 0.1F, 1.0F, 0.9F, -1);
         float var33 = (var24 - var22) * var28;
         float var34 = var33 * 1.5F;
         float var35 = (var21 + var23) / 2.0F;
         float var36 = (var22 + var24) / 2.0F;
         this.clip(var21, var22, var23, var24);
         this.texSmooth(var32, var35 - var34 / 2.0F, var36 - var33 / 2.0F, var35 + var34 / 2.0F, var36 + var33 / 2.0F, -1);
         this.unclip();
      } else {
         this.poster(var1, var21, var22, var23, var24, var7, var28, var6);
      }

      if (var9) {
         this.fill(var21, var22, var23, var24, 1996488704);
         float var52 = this.tw("КУПЛЕНО", 18.0F) + 44.0F;
         this.panel(
            (var21 + var23 - var52) / 2.0F,
            (var22 + var24) / 2.0F - 18.0F,
            (var21 + var23 + var52) / 2.0F,
            (var22 + var24) / 2.0F + 18.0F,
            mix(-8402566, -16777216, 0.7F),
            -8402566
         );
         this.icon("check", (var21 + var23 - var52) / 2.0F + 18.0F, (var22 + var24) / 2.0F, 14.0F, -8402566);
         this.textMid("КУПЛЕНО", (var21 + var23) / 2.0F + 9.0F, (var22 + var24) / 2.0F, 18.0F, -8402566, 1);
      }

      this.outline(var21 - 1.0F, var22 - 1.0F, var23 + 1.0F, var24 + 1.0F, 1.0F + 2.0F * var27, mix(mix(var7, -16777216, 0.6F), mix(var7, -1, 0.3F), var27));
      if (var27 > 0.02F) {
         this.outline(var21 - 4.0F, var22 - 4.0F, var23 + 4.0F, var24 + 4.0F, 1.0F, withAlpha(var7, 0.55F * var27));
         this.outline(var21 - 6.0F, var22 - 6.0F, var23 + 6.0F, var24 + 6.0F, 1.0F, withAlpha(var7, 0.25F * var27));
      }

      if ("dpatch".equals(var1.id()) && var1.owned() > 0) {
         float var53 = Math.max(150.0F, this.tw("НАРИСОВАТЬ", 17.0F) + 44.0F);
         float var55 = Math.min(38.0F, (var24 - var22) / 4.0F);
         int var57 = var1.daysLeft();
         this.framed(
            "НАРИСОВАТЬ",
            var23 - 14.0F - var53,
            var24 - 14.0F - var55,
            var23 - 14.0F,
            var24 - 14.0F,
            -998837,
            "dpatch:draw",
            () -> DrawnPatchEditorApp.open(var57)
         );
      }

      float var54 = var24 + 8.0F;
      float var56 = var20 - 8.0F;
      float var58 = (var54 + var56) / 2.0F;
      boolean var59 = "gkeep".equals(var1.id()) || "cases".equals(var1.id());
      boolean var37 = "ovehicle".equals(var1.id()) || "oweapon".equals(var1.id()) || "oarmor".equals(var1.id()) || "ofigure".equals(var1.id());
      String var38 = !"gkeep".equals(var1.id()) && !"xmask".equals(var1.id())
         ? ("cases".equals(var1.id()) ? "ОТКРЫТЬ" : (var37 ? "ЗАКАЗАТЬ" : (var8 ? "ПРОДЛИТЬ" : "КУПИТЬ")))
         : "ВЫБРАТЬ";
      float var39 = Math.max(126.0F, this.tw(var38, 17.0F) + 44.0F);
      float var40 = Math.min(38.0F, var56 - var54 - 6.0F);
      float var42 = var23 - var39;
      String var43 = (var59 ? "ОТ " : "") + num(var1.price());
      String var44 = !var1.term() && !"patch".equals(var1.id()) ? "" : " /МЕС";
      String var45 = var8 ? "ОСТАЛОСЬ " + var1.daysLeft() + " ДН." : (var1.repeatable() && var1.owned() > 0 ? "КУПЛЕНО: " + var1.owned() : "");
      float var46 = 24.0F;

      while (var46 > 14.0F && 34.0F + this.tw(var43, var46) + this.tw(var44, var46 * 0.55F) > var42 - var21 - 10.0F) {
         var46--;
      }

      float var47 = var58 - (var45.isEmpty() ? 0 : 8);
      this.coin(var21 + 13.0F, var47, 26.0F);
      this.shadowMid(var43, var21 + 32.0F, var47, var46, -998837, 0);
      if (!var44.isEmpty()) {
         this.textMid(var44, var21 + 34.0F + this.tw(var43, var46), var47 + 3.0F, var46 * 0.55F, mix(-998837, -1, 0.3F), 0);
      }

      if (!var45.isEmpty()) {
         this.textMid(this.fit(var45, 11.0F, var42 - var21 - 10.0F), var21 + 2.0F, var58 + 14.0F, 11.0F, var8 && var1.daysLeft() <= 3 ? -30070 : -2634307, 0);
      }

      float var48 = var58 - var40 / 2.0F;
      float var49 = var58 + var40 / 2.0F;
      if ("gkeep".equals(var1.id())) {
         this.framed(var38, var42, var48, var23, var49, var7, "gkeep:open", () -> openApp("Невыпадающее оружие", GunKeepApp::new));
      } else if ("cases".equals(var1.id())) {
         this.framed(var38, var42, var48, var23, var49, var7, "cases:open", DonateApp::openCases);
      } else if ("xmask".equals(var1.id())) {
         this.framed(var38, var42, var48, var23, var49, var7, "xmask:open", DonateApp::openMasks);
      } else if (var37 && coins >= var1.price()) {
         this.framed(var38, var42, var48, var23, var49, var7, "order:" + var1.id(), () -> this.openOrder(var1));
      } else if (var9) {
         this.panel(var42 - 2.0F, var48 - 2.0F, var23 + 2.0F, var49 + 2.0F, mix(-8402566, -16777216, 0.75F), mix(-8402566, -16777216, 0.45F));
         this.dead("КУПЛЕНО", var42, var48, var23, var49, -8402566, 15.0F);
      } else if (coins < var1.price()) {
         this.panel(var42 - 2.0F, var48 - 2.0F, var23 + 2.0F, var49 + 2.0F, mix(-6056318, -16777216, 0.75F), mix(-6056318, -16777216, 0.45F));
         this.dead("НЕ ХВАТАЕТ", var42, var48, var23, var49, -6056318, 15.0F);
      } else {
         String var50 = var1.id();
         this.framed(var38, var42, var48, var23, var49, var7, "buy:" + var50, () -> {
            buying = var50;
            AppsClient.send("don", 2, var1x -> var1x.writeUtf(var50, 16));
         });
      }
   }

   private void exchange(float var1, float var2, float var3, float var4) {
      if (!(var3 - var1 < 220.0F)) {
         this.panel(var1, var2, var3, var4, -15396338, -12963544);
         float var5 = var1 + 12.0F;
         float var6 = var3 - 12.0F;
         this.textMid("ОБМЕН FP НА $", var5, var2 + 16.0F, 14.0F, -1055018, 0);
         this.textMid("1 FP = " + num(BankApp.rate) + " $", var6, var2 + 16.0F, 13.0F, -8402566, 2);
         int[] var7 = new int[]{100, 500, 1000, 0};
         float var8 = 6.0F;
         float var9 = 120.0F;
         float var10 = (var6 - var5 - var9 - var8 * 4.0F) / 4.0F;
         float var11 = var2 + 32.0F;
         float var12 = var2 + 62.0F;

         for (int var13 = 0; var13 < var7.length; var13++) {
            int var14 = var7[var13];
            float var15 = var5 + var13 * (var10 + var8);
            boolean var16 = exAmount == var14;
            this.btn(
               var14 == 0 ? "ВСЁ" : num(var14),
               var15,
               var11,
               var15 + var10,
               var12,
               var16 ? -998837 : -14015716,
               var16 ? -16777216 : -1055018,
               13.0F,
               "ex:" + var14,
               () -> exAmount = var14
            );
         }

         int var17 = exAmount == 0 ? coins : Math.min(exAmount, coins);
         if (var17 > 0) {
            this.btn("ОБМЕНЯТЬ", var6 - var9, var11, var6, var12, -8402566, -16777216, 14.0F, "ex:go", () -> {
               AppsClient.send("bank", 3, var1x -> var1x.writeInt(var17));
               AppsClient.send("don", 1);
            });
         } else {
            this.dead("НЕТ FP", var6 - var9, var11, var6, var12, -6056318, 13.0F);
         }

         this.textMid(
            var17 > 0 ? "ВЫ ПОЛУЧИТЕ " + String.format(Locale.US, "%,d", (long)var17 * BankApp.rate) + " $" : "НА СЧЕТУ НЕТ FP КОИНОВ",
            var5,
            var4 - 12.0F,
            11.0F,
            var17 > 0 ? -2634307 : -6056318,
            0
         );
      }
   }

   private static void openCases() {
      MaskShopApp.showCases();
      Minecraft var0 = Minecraft.getInstance();
      if (var0.screen instanceof TabletScreen var1) {
         var1.switchTo(MenuSection.MASKS);
      } else {
         var0.setScreen(new AppHostScreen(Component.literal("Маркет"), var1x -> new MaskShopApp(() -> var0.setScreen(new SvoPauseScreen()))));
      }
   }

   private void openOrder(DonateApp.Offer var1) {
      this.ordering = var1;
      this.orderModel.clear();
      this.orderText.clear();
      orderHints(var1.id(), this.orderModel, this.orderText);
      this.focus(this.orderModel);
      uiSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.2F, 0.3F);
   }

   static void orderHints(String var0, AppWindow.Field var1, AppWindow.Field var2) {
      boolean var3 = "ofigure".equals(var0);
      var1.hint = var3 ? "например: лиса в шлеме" : "например: Т-90М «Прорыв» в зимнем камуфляже";
      var2.hint = var3 ? "ссылка на картинку, размер, на какую машину поставить" : "подробно: вид, цвета, обвесы, характеристики…";
   }

   static String modelWord(String var0) {
      return "ofigure".equals(var0) ? "КТО НА ФИГУРКЕ" : "МОДЕЛЬ";
   }

   static String textWord(String var0) {
      return "ofigure".equals(var0) ? "ССЫЛКА НА КАРТИНКУ И ОПИСАНИЕ" : "ПОДРОБНОЕ ОПИСАНИЕ";
   }

   private void drawOrderForm() {
      DonateApp.Offer var1 = this.ordering;
      int var2 = pictureColor(var1.id());
      this.popupLayer();
      this.fill(0.1F, 0.0F, this.W, this.H, -805306368);
      this.absorb(0.0F, 0.0F, this.W, this.H, () -> this.ordering = null);
      float var3 = Math.min(this.W - 80.0F, 760.0F);
      float var4 = Math.min(this.H - 60.0F, 560.0F);
      float var5 = (this.W - var3) / 2.0F;
      float var6 = (this.H - var4) / 2.0F;
      float var7 = var5 + var3;
      float var8 = var6 + var4;
      this.absorb(var5, var6, var7, var8, () -> {});
      this.panel(var5, var6, var7, var8, -15462130, -11911373);
      this.fill(var5, var6, var7, var6 + 3.0F, var2);
      float var9 = var5 + 26.0F;
      float var10 = var7 - 26.0F;
      this.textMid("ЗАКАЗ", var9, var6 + 30.0F, 12.0F, mix(var2, -1, 0.25F), 0);
      this.textMid(var1.name(), var9, var6 + 58.0F, 24.0F, -1055018, 0);
      this.coin(var10 - this.tw(num(var1.price()), 24.0F) - 20.0F, var6 + 58.0F, 26.0F);
      this.textMid(num(var1.price()), var10, var6 + 58.0F, 24.0F, -998837, 2);
      this.textMid(modelWord(var1.id()), var9, var6 + 96.0F, 13.0F, -2307672, 0);
      this.field(this.orderModel, var9, var6 + 108.0F, var10, var6 + 148.0F, 15.0F, -1055018, -6056318, -15790838, -13423838, var2);
      this.mark("order:model", var9, var6 + 108.0F, var10, var6 + 148.0F);
      this.textMid(textWord(var1.id()), var9, var6 + 172.0F, 13.0F, -2307672, 0);
      this.textMid(this.orderText.text.length() + " / 300", var10, var6 + 172.0F, 11.0F, -6056318, 2);
      this.field(this.orderText, var9, var6 + 184.0F, var10, var6 + 224.0F, 15.0F, -1055018, -6056318, -15790838, -13423838, var2);
      this.mark("order:text", var9, var6 + 184.0F, var10, var6 + 224.0F);
      this.orderModel.onEnter = () -> this.focus(this.orderText);
      float var11 = var6 + 238.0F;
      float var12 = var8 - 110.0F;
      this.panel(var9, var11, var10, var12, -15001837, -13423838);
      this.textMid("В ЧЕКЕ БУДЕТ ТАК", var9 + 12.0F, var11 + 16.0F, 11.0F, -6056318, 0);
      float var13 = var11 + 38.0F;
      String var14 = this.orderModel.text.trim();
      String var15 = this.orderText.text.trim();
      this.textMid("Модель: " + (var14.isEmpty() ? "—" : var14), var9 + 12.0F, var13, 13.0F, -1055018, 0);
      var13 += 22.0F;

      for (String var17 : this.wrap("Описание: " + (var15.isEmpty() ? "—" : var15), 13.0F, var10 - var9 - 24.0F)) {
         if (var13 > var12 - 12.0F) {
            break;
         }

         this.textMid(var17, var9 + 12.0F, var13, 13.0F, -2634307, 0);
         var13 += 19.0F;
      }

      this.textMid("После оплаты откроется чек. Отправьте его в Telegram @pipkas15 или репортом на сайте.", var9, var8 - 88.0F, 12.0F, -6056318, 0);
      float var23 = var8 - 64.0F;
      float var24 = var8 - 22.0F;
      this.btn("ОТМЕНА", var9, var23, var9 + 180.0F, var24, -14936044, -1055018, 15.0F, "order:cancel", () -> this.ordering = null);
      String var18 = var14.length() < 2
         ? ("ofigure".equals(var1.id()) ? "ВПИШИТЕ, КТО НА ФИГУРКЕ" : "ВПИШИТЕ МОДЕЛЬ")
         : (var15.length() < 10 ? "ОПИШИТЕ ПОДРОБНЕЕ" : (coins < var1.price() ? "НЕ ХВАТАЕТ FP" : null));
      if (var18 != null) {
         this.dead(var18, var10 - 300.0F, var23, var10, var24, -6056318, 15.0F);
      } else {
         String var19 = var1.id();
         this.framed("ОПЛАТИТЬ · " + num(var1.price()) + " FP", var10 - 300.0F, var23, var10, var24, var2, "order:pay", () -> {
            AppsClient.send("don", 4, var3xx -> {
               var3xx.writeUtf(var19, 16);
               var3xx.writeUtf(var14, 120);
               var3xx.writeUtf(var15, 600);
            });
            this.ordering = null;
         });
      }

      this.baseLayer();
   }

   private void drawReceipt() {
      this.receiptSlip();
   }

   private static void openMasks() {
      MaskShopApp.showExclusiveMasks();
      Minecraft var0 = Minecraft.getInstance();
      if (var0.screen instanceof TabletScreen var1) {
         var1.switchTo(MenuSection.MASKS);
      } else {
         var0.setScreen(new AppHostScreen(Component.literal("Маркет"), var1x -> new MaskShopApp(() -> var0.setScreen(new SvoPauseScreen()))));
      }
   }

   private static void openApp(String var0, Function<Runnable, ? extends AppWindow> var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var2.screen instanceof TabletScreen var5) {
         var5.openChild(var1::apply);
      } else {
         Runnable var3 = () -> var2.setScreen(
            new AppHostScreen(Component.literal("Маркет"), var1x -> new DonateApp(() -> var2.setScreen(new SvoPauseScreen())))
         );
         var2.setScreen(new AppHostScreen(Component.literal(var0), var2x -> (AppWindow)var1.apply(var3)));
      }
   }

   private void framed(String var1, float var2, float var3, float var4, float var5, int var6, String var7, Runnable var8) {
      this.panel(var2 - 3.0F, var3 - 3.0F, var4 + 3.0F, var5 + 3.0F, mix(var6, -16777216, 0.72F), mix(var6, -16777216, 0.4F));
      this.btn(var1, var2, var3, var4, var5, var6, light(var6) ? -16777216 : -1, 17.0F, var7, var8);
      this.outline(var2, var3, var4, var5, 1.0F, mix(var6, -1, 0.5F));
   }

   private void poster(DonateApp.Offer var1, float var2, float var3, float var4, float var5, int var6, float var7, int var8) {
      float var9 = var4 - var2;
      float var10 = var5 - var3;
      this.gradient(var2, var3, var4, var5, mix(var6, -16777216, 0.2F), mix(var6, -16777216, 0.42F), mix(var6, -16777216, 0.72F), mix(var6, -16777216, 0.52F));
      this.clip(var2, var3, var4, var5);

      for (int var11 = 0; var11 < 4; var11++) {
         float var12 = var2 + var9 * (var11 * 0.3F - 0.15F) + (float)Math.sin(this.time * 0.35 + var11 * 1.3) * 8.0F;
         this.triangle(var12, var5, var12 + var9 * 0.12F, var5, var12 + var9 * 0.32F, var3, 318767103);
         this.triangle(var12, var5, var12 + var9 * 0.32F, var3, var12 + var9 * 0.2F, var3, 318767103);
      }

      this.sparks(var2, var3, var4, var5, var6, var8 * 3 + 1, 10, 2.4F);
      this.unclip();
      float var19 = var10 * 0.46F * var7;
      this.icon(iconOf(var1.id()), var2 + var9 * 0.22F, (var3 + var5) / 2.0F, var19, mix(var6, -1, 0.6F));
      float var20 = var2 + var9 * 0.65F;
      float var13 = var9 * 0.58F;
      float var14 = Math.max(28.0F, var10 * 0.14F) * var7;
      List var15 = this.wrap(var1.name(), var14, var13);

      while (var14 > 12.0F && (var15.size() > 2 || var15.size() * (var14 + 6.0F) > var10 * 0.8F || this.widestWord(var1.name(), var14) > var13)) {
         var15 = this.wrap(var1.name(), --var14, var13);
      }

      float var16 = (var3 + var5) / 2.0F - (var15.size() - 1) * (var14 + 6.0F) / 2.0F;

      for (String var18 : (List<String>)var15) {
         this.shadowMid(var18, var20, var16, var14, -1, 1);
         var16 += var14 + 6.0F;
      }
   }

   private static List<List<DonateApp.Offer>> statusRows(List<DonateApp.Offer> var0) {
      LinkedHashMap var1 = new LinkedHashMap();

      for (DonateApp.Offer var3 : var0) {
         var1.put(var3.id(), var3);
      }

      ArrayList var9 = new ArrayList();

      for (List var4 : ROW_ORDER) {
         ArrayList var5 = new ArrayList();

         for (String var7 : (List<String>)var4) {
            DonateApp.Offer var8 = (DonateApp.Offer)var1.remove(var7);
            if (var8 != null) {
               var5.add(var8);
            }
         }

         if (!var5.isEmpty()) {
            var9.add(var5);
         }
      }

      ArrayList var11 = new ArrayList(var1.values());

      for (byte var12 = 0; var12 < var11.size(); var12 += 2) {
         var9.add(new ArrayList(var11.subList(var12, Math.min(var11.size(), var12 + 2))));
      }

      return var9;
   }

   private float widestWord(String var1, float var2) {
      float var3 = 0.0F;

      for (String var7 : var1.split(" ")) {
         var3 = Math.max(var3, this.tw(var7, var2));
      }

      return var3;
   }

   private void card(DonateApp.Offer var1, float var2, float var3, float var4, float var5, boolean var6, int var7) {
      int var8 = colorOf(var1.id());
      boolean var9 = var1.term() && var1.owned() > 0 && var1.daysLeft() >= 0;
      boolean var10 = !var1.repeatable() && var1.owned() > 0 && !var9;
      float var11 = 0.5F + 0.5F * (float)Math.sin(this.time * 2.0 + var7 * 1.7);
      int var12 = mix(var8, -16777216, 0.8F);
      int var13 = mix(var8, -16777216, 0.62F);
      int var14 = var10 ? -8402566 : mix(var8, -1, 0.1F + 0.22F * var11);
      this.panel(var2 - 2.0F, var3 - 2.0F, var4 + 2.0F, var5 + 2.0F, mix(var8, -16777216, 0.65F), var14);
      this.plate(var2, var3, var4, var5, 3, var14, var13, mix(var13, -1, 0.08F), mix(var13, -16777216, 0.25F), false);
      this.gradient(
         var2 + 4.0F, var3 + 4.0F, var4 - 4.0F, var5 - 4.0F, mix(var8, -16777216, 0.5F), mix(var8, -16777216, 0.66F), var12, mix(var8, -16777216, 0.74F)
      );
      float var15 = (float)frac(this.time * 0.16 + var7 * 0.23);
      float var16 = var2 - 60.0F + var15 * (var4 - var2 + 120.0F);
      this.clip(var2 + 4.0F, var3 + 4.0F, var4 - 4.0F, var5 - 4.0F);
      this.fill(var16, var3, var16 + 26.0F, var5, 352321535);
      this.fill(var16 + 26.0F, var3, var16 + 36.0F, var5, 184549375);
      this.sparks(var2 + 4.0F, var3 + 4.0F, var4 - 4.0F, var5 - 4.0F, var8, var7 * 3 + 1, var6 ? 18 : 10, var6 ? 3.0F : 2.4F);
      this.unclip();
      boolean var17 = isVehicle(var1.id());
      float var18 = var6 ? 92.0F : (var17 ? Math.max(56.0F, Math.min(104.0F, var5 - var3 - 96.0F)) : 66.0F);
      float var19 = var2 + 18.0F;
      float var20 = var3 + 18.0F;
      this.panel(var19 - 3.0F, var20 - 3.0F, var19 + var18 + 3.0F, var20 + var18 + 3.0F, mix(var8, -16777216, 0.55F), mix(var8, -1, 0.25F + 0.3F * var11));
      ResourceLocation var21 = var17 ? VehiclePics.ofKey(PICS.get(var1.id())) : null;
      if (var21 != null) {
         this.panel(var19, var20, var19 + var18, var20 + var18, mix(var8, -16777216, 0.72F), mix(var8, -16777216, 0.35F));
         this.tex(var21, var19 + 4.0F, var20 + 4.0F, var19 + var18 - 4.0F, var20 + var18 - 4.0F, -1);
      } else {
         this.tile(iconOf(var1.id()), var19, var20, var18, mix(var8, -1, 0.12F));
      }

      float var22 = var19 + var18 + 20.0F;
      float var23 = var4 - 18.0F;
      float var24 = 0.0F;
      if (var6 && !var10) {
         String var25 = var1.id().equals("pmc") ? "ХИТ" : "ЭЛИТА";
         float var26 = this.tw(var25, 13.0F) + 24.0F;
         var24 = var26 + 10.0F;
         this.panel(var4 - 18.0F - var26, var3 + 18.0F, var4 - 18.0F, var3 + 44.0F, mix(var8, -16777216, 0.12F + 0.12F * var11), mix(var8, -1, 0.5F));
         this.textMid(var25, var4 - 18.0F - var26 / 2.0F, var3 + 31.0F, 13.0F, -16777216, 1);
      }

      float var47 = var6 ? 28.0F : 21.0F;

      while (var47 > 14.0F && this.tw(var1.name(), var47) > var23 - var22 - var24) {
         var47--;
      }

      this.shadowMid(this.fit(var1.name(), var47, var23 - var22 - var24), var22, var3 + (var6 ? 36 : 30), var47, -1055018, 0);
      float var48 = var6 ? 12.0F : 11.0F;

      while (var48 > 8.0F && this.tw(var1.tag(), var48) > var23 - var22) {
         var48 -= 0.5F;
      }

      this.shadowMid(this.fit(var1.tag(), var48, var23 - var22), var22, var3 + (var6 ? 60 : 50), var48, mix(var8, -1, 0.65F), 0);
      float var27 = var3 + (var6 ? 82 : 66);
      float var28 = var5 - (var6 ? 66 : 58);
      float var29 = var23 - var22 - 20.0F;
      int var30 = Math.min(var1.perks().size(), var6 ? 6 : 3);
      float var31 = var6 ? 16.0F : 14.0F;
      ArrayList var32 = new ArrayList();

      while (true) {
         var32.clear();
         int var33 = 0;

         for (int var34 = 0; var34 < var30; var34++) {
            List var35 = this.wrap(var1.perks().get(var34), var31, var29);
            var32.add(var35);
            var33 += var35.size();
         }

         if (var33 * (var31 + 5.0F) + (var30 - 1) * 3 <= var28 - var27) {
            break;
         }

         if (var31 > 10.5F) {
            var31 -= 0.5F;
         } else {
            if (var30 <= 1) {
               break;
            }

            var30--;
         }
      }

      float var49 = var31 + 5.0F;
      float var50 = var27 + 6.0F;
      this.fill(
         var22 - 6.0F,
         var27 - 4.0F,
         var23 + 2.0F,
         Math.min(var28 + 4.0F, var27 + 6.0F + ((List<List<String>>)var32).stream().mapToInt(List::size).sum() * var49 + var32.size() * 3),
         -1340927731
      );

      for (List<String> var36 : (List<List<String>>)var32) {
         this.icon("check", var22 + 6.0F, var50, 12.0F, mix(var8, -1, 0.45F));

         for (int var37 = 0; var37 < var36.size(); var37++) {
            this.shadowMid((String)var36.get(var37), var22 + 20.0F, var50, var31, -722949, 0);
            var50 += var49;
         }

         var50 += 3.0F;
      }

      float var52 = var5 - (var6 ? 30 : 26);
      String var53 = "gkeep".equals(var1.id()) ? "ОТ " + num(var1.price()) : num(var1.price());
      if (var1.term()) {
         var53 = var53 + " /МЕС";
      }

      float var54 = this.tw(var53, var6 ? 26.0F : 22.0F);
      boolean var38 = var1.repeatable() && var1.owned() > 0 || var9;
      this.coin(var19 + 16.0F, var52 - (var38 ? 8 : 0), var6 ? 34.0F : 28.0F);
      this.shadowMid(var53, var19 + 38.0F, var52 - (var38 ? 8 : 0), var6 ? 26.0F : 22.0F, -998837, 0);
      if (var9) {
         this.textMid("ОСТАЛОСЬ: " + var1.daysLeft() + " дн.", var19 + 4.0F, var52 + 16.0F, 11.0F, var1.daysLeft() <= 3 ? -30070 : -2634307, 0);
      } else if (var1.repeatable() && var1.owned() > 0) {
         this.textMid("КУПЛЕНО: " + var1.owned(), var19 + 4.0F, var52 + 16.0F, 11.0F, -2634307, 0);
      }

      float var39 = var4 - 18.0F;
      float var40 = Math.max(var39 - (var6 ? 200 : 170), var19 + 38.0F + var54 + 20.0F);
      var40 = Math.min(var40, var39 - 150.0F);
      float var41 = var6 ? 25.0F : 21.0F;
      if ("gkeep".equals(var1.id())) {
         this.btn("ВЫБРАТЬ ОРУЖИЕ", var40, var52 - var41, var39, var52 + var41, mix(var8, -1, 0.1F), -16777216, var6 ? 20.0F : 17.0F, "gkeep:open", () -> {
            if (Minecraft.getInstance().screen instanceof TabletScreen var0) {
               var0.openChild(var0x -> new GunKeepApp(var0x));
            }
         });
      } else if (var10) {
         this.dead("КУПЛЕНО", var40, var52 - var41, var39, var52 + var41, -8402566, 15.0F);
         this.icon("check", var40 + 20.0F, var52, 16.0F, -8402566);
      } else if (coins < var1.price()) {
         this.dead("НЕ ХВАТАЕТ", var40, var52 - var41, var39, var52 + var41, -6056318, 15.0F);
      } else {
         String var42 = var1.id();
         float var43 = 0.5F + 0.5F * (float)Math.sin(this.time * 3.2 + var7);
         int var44 = mix(var8, -1, 0.06F + 0.1F * var43);
         this.btn(var9 ? "ПРОДЛИТЬ" : "КУПИТЬ", var40, var52 - var41, var39, var52 + var41, var44, -16777216, var6 ? 20.0F : 17.0F, "buy:" + var42, () -> {
            buying = var42;
            AppsClient.send("don", 2, var1x -> var1x.writeUtf(var42, 16));
         });
         float var45 = (float)frac(this.time * 0.7 + var7 * 0.3);
         this.clip(var40 + 3.0F, var52 - var41 + 3.0F, var39 - 3.0F, var52 + var41 - 3.0F);
         float var46 = var40 - 30.0F + var45 * (var39 - var40 + 60.0F);
         this.fill(var46, var52 - var41, var46 + 14.0F, var52 + var41, 1442840575);
         this.fill(var46 + 14.0F, var52 - var41, var46 + 20.0F, var52 + var41, 721420287);
         this.unclip();
      }
   }

   private void store(float var1, float var2, float var3, float var4) {
      this.panel(var1, var2, var3, var4, -15265008, -998837);
      float var5 = (var2 + var4) / 2.0F;
      this.coinTile(var1 + 16.0F, var2 + 16.0F, var4 - var2 - 32.0F, -998837);
      float var6 = var1 + 16.0F + (var4 - var2 - 32.0F) + 20.0F;
      this.textMid("FP КОИНЫ: ПОКУПКА И ОБМЕН", var6, var2 + 26.0F, 20.0F, -1055018, 0);
      this.textMid("Купить коины можно на сайте магазина:", var6, var2 + 50.0F, 12.0F, -6056318, 0);
      String var7 = "frontpole.ru";
      this.textMid(var7, var6, var2 + 72.0F, 20.0F, -10832651, 0);
      float var8 = this.tw(var7, 20.0F);
      this.fill(var6, var2 + 85.0F, var6 + var8, var2 + 87.0F, -10832651);
      this.textMid("После оплаты нажмите «Обновить баланс».", var6, var2 + 98.0F, 11.0F, -6056318, 0);
      float var9 = 230.0F;
      float var10 = var3 - 18.0F;
      this.exchange(Math.max(var6 + var8 + 30.0F, var10 - var9 - 26.0F - 380.0F), var2 + 12.0F, var10 - var9 - 26.0F, var4 - 12.0F);
      this.btn("ОТКРЫТЬ МАГАЗИН", var10 - var9, var5 - 42.0F, var10, var5 - 4.0F, -2511252, -16777216, 16.0F, "store", this::openStore);
      this.btn("ОБНОВИТЬ БАЛАНС", var10 - var9, var5 + 4.0F, var10, var5 + 42.0F, -9808329, -1055018, 16.0F, "refresh", () -> AppsClient.send("don", 3));
   }

   static {
      HashMap var0 = new HashMap();

      for (String var4 : new String[]{
         "sso", "pmc", "unit", "ovehicle", "oweapon", "oarmor", "ofigure", "gskin", "gkeep", "gearkeep", "patch", "dpatch", "cases", "xmask", "toyota"
      }) {
         var0.put(var4, pic("r_" + var4));
      }

      PICTURES = Map.copyOf(var0);
      exAmount = 100;
      ROW_ORDER = List.of(
         List.of("sso", "pmc"),
         List.of("ovehicle", "oweapon"),
         List.of("oarmor", "xmask"),
         List.of("gearkeep", "gkeep"),
         List.of("cases"),
         List.of("unit", "patch"),
         List.of("dpatch", "gskin"),
         List.of("ofigure", "toyota")
      );
   }

   record Offer(String id, String name, String tag, List<String> perks, int price, boolean repeatable, int owned, int daysLeft, boolean term) {
   }

   record Receipt(int no, long at, String title, String model, String text, int coins, String name, String code) {
   }
}
