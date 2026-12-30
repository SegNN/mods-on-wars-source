package com.fpsvo.client.menu;

import com.flpv.FLPV;
import com.flpv.client.GuiScaleRule;
import com.flpv.client.gui.menu.FLPVControlsScreen;
import com.flpv.client.kpk.AppHostScreen;
import com.flpv.client.kpk.app.MaskShopApp;
import com.flpv.client.kpk.app.PassApp;
import com.flpv.client.ui.FLPVFont;
import com.flpv.faq.FLPVFaq;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.client.event.ScreenEvent.Opening;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

public final class SvoPauseScreen extends Screen {
   private static final int BG = -267514870;
   private static final int PANEL = -233105645;
   private static final int CARD = -15265008;
   private static final int LINE = -13423838;
   private static final int LINE_HI = -12963544;
   private static final int SAND = -2307672;
   private static final int SAND_HI = -990520;
   private static final int SAND_LOW = -4217476;
   private static final int INK = -15068147;
   private static final int TEXT = -1055018;
   private static final int MUTED = -6056318;
   private static final int GREEN = -10504097;
   private static final float DW = 960.0F;
   private static final float DH = 540.0F;
   private static final String[] TABS = new String[]{"ИГРА", "БАТЛПАСС", "МАРКЕТ", "НАСТРОЙКИ", "ПРАВИЛА", "ПОМОЩЬ"};
   private static final int GAME = 0;
   private static final int PASS = 1;
   private static final int MARKET = 2;
   private static final int SETTINGS = 3;
   private static final int RULES = 4;
   private static final int HELP = 5;
   private int tab;
   private static final List<String[]> CHAT = new ArrayList<>();
   private static final StringBuilder ASK = new StringBuilder();
   private static List<String> suggest = List.of();
   private float chatScroll;
   private float chatMax;
   private long openedAt;
   private float k = 1.0F;
   private float ox;
   private float oy;
   private float tabY = -1.0F;
   private float mx;
   private float my;
   private long lastFrame;
   private final float[] hover = new float[64];
   private final List<SvoPauseScreen.Hit> hits = new ArrayList<>();
   private boolean typePort;
   private static List<SvoPauseScreen.Section> sections;
   private static List<String> general = List.of();
   private static int ruleSection = 0;
   private float rulesScroll;
   private float rulesMax;
   private List<Object[]> rulesLayout;
   private int layoutFor = -1;
   private float layoutWidth;
   private static final String HELLO = "Привет! Я помощник FrontPole. Спросите своими словами: как заработать, где взять технику, как работает захват. Если не найду ответ, помогу написать администрации.";

   public SvoPauseScreen() {
      super(Component.translatable("menu.game"));
   }

   public SvoPauseScreen(int var1) {
      this();
      this.tab = Math.max(0, Math.min(TABS.length - 1, var1));
   }

   public static void register() {
      MinecraftForge.EVENT_BUS.addListener(SvoPauseScreen::onOpening);
   }

   private static void onOpening(Opening var0) {
      if (var0.getNewScreen() instanceof PauseScreen var1) {
         Minecraft var6 = Minecraft.getInstance();
         if (var6.level != null && var6.player != null) {
            Boolean var3 = true;

            try {
               var3 = (Boolean)ObfuscationReflectionHelper.getPrivateValue(PauseScreen.class, var1, "f_96306_");
            } catch (Throwable var5) {
            }

            if (Boolean.TRUE.equals(var3)) {
               var0.setNewScreen(new SvoPauseScreen());
            }
         }
      }
   }

   protected void init() {
      if (this.openedAt == 0L) {
         this.openedAt = System.currentTimeMillis();
      }

      this.lastFrame = System.nanoTime();
   }

   public boolean isPauseScreen() {
      return true;
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      long var5 = System.nanoTime();
      float var7 = Math.min(0.1F, (float)(var5 - this.lastFrame) / 1.0E9F);
      this.lastFrame = var5;
      this.k = Math.min(this.width / 960.0F, this.height / 540.0F) * this.uiShare();
      this.ox = (this.width - 960.0F * this.k) / 2.0F;
      this.oy = (this.height - 540.0F * this.k) / 2.0F;
      this.mx = (var2 - this.ox) / this.k;
      this.my = (var3 - this.oy) / this.k;
      float var8 = Math.min(1.0F, (float)(System.currentTimeMillis() - this.openedAt) / 260.0F);
      float var9 = 1.0F - (1.0F - var8) * (1.0F - var8) * (1.0F - var8);
      this.hits.clear();
      var1.fill(0, 0, this.width, this.height, alpha(-939524096, var9));
      PoseStack var10 = var1.pose();
      var10.pushPose();
      var10.translate(this.ox - (1.0F - var9) * 40.0F * this.k, this.oy, 0.0F);
      var10.scale(this.k, this.k, 1.0F);
      this.drawFrame(var1, var7, var9);
      var10.popPose();
   }

   private float uiShare() {
      if (this.minecraft == null) {
         return 1.0F;
      } else {
         Window var1 = this.minecraft.getWindow();
         int var2 = GuiScaleRule.fits(this.minecraft);
         double var3 = var1.getGuiScale();
         return var2 > 1 && !(var3 >= var2) ? (float)Math.max(0.6, Math.min(1.0, 0.6 + 0.4 * (var3 - 1.0) / (var2 - 1.0))) : 1.0F;
      }
   }

   private void drawFrame(GuiGraphics var1, float var2, float var3) {
      float var4 = 250.0F;
      fill(var1, 0.0F, 0.0F, var4, 540.0F, alpha(-267514870, var3));
      fill(var1, var4 - 1.0F, 0.0F, var4, 540.0F, -13423838);
      text(var1, "FRONTPOLE", 28.0F, 34.0F, 12.0F, -4217476);
      text(var1, "ПАУЗА", 28.0F, 52.0F, 30.0F, -1055018);
      fill(var1, 28.0F, 92.0F, 120.0F, 94.0F, -2307672);
      float var5 = 124.0F;
      float var6 = 42.0F;
      float var7 = 6.0F;
      float var8 = var5 + this.tab * (var6 + var7);
      if (this.tabY < 0.0F) {
         this.tabY = var8;
      }

      this.tabY = this.tabY + (var8 - this.tabY) * (1.0F - (float)Math.exp(-var2 * 16.0F));
      gradient(var1, 0.0F, this.tabY, var4 - 1.0F, this.tabY + var6, -2307672, alpha(-2307672, 0.0F));
      fill(var1, 0.0F, this.tabY, 4.0F, this.tabY + var6, -990520);

      for (int var9 = 0; var9 < TABS.length; var9++) {
         int var10 = var9;
         float var11 = var5 + var9 * (var6 + var7);
         boolean var12 = this.hit(0.0F, var11, var4, var11 + var6, () -> this.go(var10));
         float var13 = this.ease(var9, var12 && this.tab != var9, var2);
         float var14 = Math.max(0.0F, 1.0F - Math.abs(this.tabY - var11) / var6);
         textIn(var1, TABS[var9], 28.0F + 6.0F * var13, var11, var6, 15.0F, mix(mix(-5858682, -1055018, var13), -15068147, var14));
      }

      this.mainButton(var1, "ПРОДОЛЖИТЬ", 24.0F, 468.0F, var4 - 24.0F, 512.0F, var2, this::onClose);
      float var15 = var4 + 40.0F;
      float var16 = 60.0F;
      float var17 = 920.0F;
      text(var1, this.tab == 3 ? "МИР ДЛЯ ДРУЗЕЙ" : TABS[this.tab], var15, var16 - 34.0F, 22.0F, -1055018);
      fill(var1, var15, var16, var17, var16 + 1.0F, -12963544);
      float var18 = var16 + 22.0F;
      switch (this.tab) {
         case 1:
            paragraph(var1, "Сезонный пропуск: награды за уровни, задания дня, кейсы. Откроется на весь экран.", var15, var18, var17 - var15, -6056318);
            float var24 = var18 + 56.0F;
            this.bigCard(
               var1,
               "ОТКРЫТЬ БАТЛПАСС",
               "уровни · награды · задания дня",
               var15,
               var24,
               var17,
               var24 + 120.0F,
               var2,
               10,
               () -> this.openPass(var15, var24, var17, var24 + 120.0F)
            );
            break;
         case 2:
            paragraph(
               var1,
               "Статусы ЧВК и ССО, техника, оружие и броня на заказ, кейсы со скинами, маски, военторг, FP-коины. Откроется на весь экран.",
               var15,
               var18,
               var17 - var15,
               -6056318
            );
            float var23 = var18 + 56.0F;
            this.bigCard(
               var1,
               "ОТКРЫТЬ МАРКЕТ",
               "статусы · заказы · кейсы · маски · военторг",
               var15,
               var23,
               var17,
               var23 + 120.0F,
               var2,
               11,
               () -> this.openMarket(var15, var23, var17, var23 + 120.0F)
            );
            break;
         case 3:
            this.drawNet(var1, var15, var18, var17, var2);
            break;
         case 4:
            this.drawRules(var1, var15, var18, var17, var2);
            break;
         case 5:
            this.drawHelp(var1, var15, var18, var17, var2);
            break;
         default:
            var18 = this.row(var1, "Настройки", "ОТКРЫТЬ", var15, var18, var17, var2, 51, () -> this.go(3), null);
            var18 = this.row(var1, "Батлпасс", "ОТКРЫТЬ", var15, var18, var17, var2, 52, () -> this.go(1), null);
            var18 = this.row(var1, "Маркет", "ОТКРЫТЬ", var15, var18, var17, var2, 54, () -> this.go(2), null);
            var18 = this.row(var1, "Правила сервера", "ЧИТАТЬ", var15, var18, var17, var2, 55, () -> this.go(4), null);
            if (LanWorld.single()) {
               var18 = this.row(var1, "Мир для друзей", LanWorld.open() ? "ОТКРЫТ" : "ОТКРЫТЬ ПОРТ", var15, var18, var17, var2, 56, () -> this.tab = 3, null);
            }

            this.row(var1, LanWorld.single() ? "Выйти из мира" : "Выйти с сервера", "ВЫЙТИ", var15, var18 + 20.0F, var17, var2, 53, this::leave, null);
      }
   }

   private float row(GuiGraphics var1, String var2, String var3, float var4, float var5, float var6, float var7, int var8, Runnable var9, BooleanSupplier var10) {
      float var11 = 46.0F;
      boolean var12 = var9 != null && this.hit(var4, var5, var6, var5 + var11, () -> {
         var9.run();
         this.click();
      });
      float var13 = this.ease(var8, var12, var7);
      fill(var1, var4, var5, var6, var5 + var11, mix(-15265008, -13884131, var13));
      outline(var1, var4, var5, var6, var5 + var11, mix(-13423838, -4217476, var13 * 0.7F));
      textIn(var1, var2, var4 + 18.0F, var5, var11, 15.0F, var9 == null ? -6056318 : -1055018);
      if (var10 != null) {
         boolean var14 = var10.getAsBoolean();
         float var15 = 52.0F;
         float var16 = var6 - 18.0F - var15;
         float var17 = var5 + var11 / 2.0F - 11.0F;
         fill(var1, var16, var17, var16 + var15, var17 + 22.0F, var14 ? -2307672 : -14015716);
         outline(var1, var16, var17, var16 + var15, var17 + 22.0F, var14 ? -990520 : -12963544);
         float var18 = var14 ? var16 + var15 - 20.0F : var16 + 2.0F;
         fill(var1, var18, var17 + 2.0F, var18 + 18.0F, var17 + 20.0F, var14 ? -15068147 : -10596030);
      } else if (var3 != null) {
         float var19 = width(var3, 12.0F);
         textIn(var1, var3, var6 - 18.0F - var19, var5, var11, 12.0F, var9 == null ? -6056318 : mix(-2307672, -990520, var13));
      }

      return var5 + var11 + 8.0F;
   }

   private void bigCard(GuiGraphics var1, String var2, String var3, float var4, float var5, float var6, float var7, float var8, int var9, Runnable var10) {
      boolean var11 = this.hit(var4, var5, var6, var7, var10);
      float var12 = this.ease(var9, var11, var8);
      gradient(var1, var4, var5, var6, var7, mix(-14015975, -12964062, var12), -15462130);
      outline(var1, var4, var5, var6, var7, mix(-4217476, -990520, var12));
      fill(var1, var4, var5, var4 + 4.0F, var7, -2307672);
      text(var1, var2, var4 + 26.0F + 6.0F * var12, var5 + 34.0F, 24.0F, -1055018);
      text(var1, var3.toUpperCase(Locale.ROOT), var4 + 26.0F + 6.0F * var12, var5 + 70.0F, 12.0F, -2307672);
      text(var1, "›", var6 - 40.0F + 6.0F * var12, var5 + (var7 - var5) / 2.0F - 16.0F, 32.0F, mix(-4217476, -990520, var12));
   }

   private void mainButton(GuiGraphics var1, String var2, float var3, float var4, float var5, float var6, float var7, Runnable var8) {
      boolean var9 = this.hit(var3, var4, var5, var6, var8);
      float var10 = this.ease(60, var9, var7);
      gradient(var1, var3, var4, var5, var6, mix(-990520, -2850, var10), mix(-4217476, -2307672, var10));
      float var11 = width(var2, 16.0F);
      textIn(var1, var2, (var3 + var5) / 2.0F - var11 / 2.0F, var4, var6 - var4, 16.0F, -15068147);
   }

   private void drawNet(GuiGraphics var1, float var2, float var3, float var4, float var5) {
      boolean var6 = LanWorld.open();
      boolean var7 = this.typePort && !var6 && System.currentTimeMillis() / 500L % 2L == 0L;
      var3 = this.row(
         var1,
         var6 ? "Порт открыт" : (this.typePort ? "Порт: введите число, затем Enter" : "Порт"),
         LanWorld.portText() + (var7 ? "_" : ""),
         var2,
         var3,
         var4,
         var5,
         35,
         var6 ? null : () -> this.typePort = !this.typePort,
         null
      );
      var3 = this.row(var1, "Режим для гостей", LanWorld.modeName(), var2, var3, var4, var5, 36, var6 ? null : LanWorld::nextMode, null);
      var3 = this.row(var1, "Команды для гостей", null, var2, var3, var4, var5, 37, var6 ? null : LanWorld::toggleCheats, LanWorld::cheats);
      var3 = this.row(var1, "Пускать без лицензии Minecraft", null, var2, var3, var4, var5, 38, var6 ? null : LanWorld::toggleOffline, LanWorld::offline);
      if (var6) {
         var3 = this.row(
            var1,
            "Адрес в вашей сети: " + LanWorld.address(),
            "СКОПИРОВАТЬ",
            var2,
            var3,
            var4,
            var5,
            39,
            () -> this.minecraft.keyboardHandler.setClipboard(LanWorld.address()),
            null
         );
      } else {
         this.mainButton(var1, "ОТКРЫТЬ МИР", var2, var3 + 6.0F, var4, var3 + 50.0F, var5, () -> {
            this.typePort = false;
            LanWorld.publish();
            this.click();
         });
         var3 += 58.0F;
      }

      paragraph(
         var1,
         !LanWorld.error().isEmpty()
            ? LanWorld.error()
            : "Друзья в вашей домашней сети увидят мир в списке серверов. Через интернет порт нужно открыть и в роутере (TCP и UDP) или играть через общую сеть вроде Radmin VPN. У всех должна быть одинаковая сборка.",
         var2,
         var3 + 10.0F,
         var4 - var2,
         LanWorld.error().isEmpty() ? -6056318 : -2068385
      );
   }

   private static List<SvoPauseScreen.Section> sections() {
      if (sections != null) {
         return sections;
      } else {
         ArrayList var0 = new ArrayList();

         try (InputStream var1 = SvoPauseScreen.class.getResourceAsStream("/assets/flpv/faq/rules_ru.json")) {
            if (var1 != null) {
               JsonObject var2 = JsonParser.parseReader(new InputStreamReader(var1, StandardCharsets.UTF_8)).getAsJsonObject();
               ArrayList var3 = new ArrayList();
               if (var2.has("general")) {
                  for (JsonElement var5 : var2.getAsJsonArray("general")) {
                     var3.add(var5.getAsString());
                  }
               }

               general = var3;

               for (JsonElement var18 : var2.getAsJsonArray("sections")) {
                  JsonObject var6 = var18.getAsJsonObject();
                  ArrayList var7 = new ArrayList();

                  for (JsonElement var9 : var6.getAsJsonArray("rules")) {
                     JsonObject var10 = var9.getAsJsonObject();
                     ArrayList var11 = new ArrayList();
                     if (var10.has("p")) {
                        for (JsonElement var13 : var10.getAsJsonArray("p")) {
                           var11.add(var13.getAsString());
                        }
                     }

                     var7.add(
                        new SvoPauseScreen.Rule(
                           str(var10, "n"), str(var10, "t"), str(var10, "x"), var11, str(var10, "note"), var10.has("off") && var10.get("off").getAsBoolean()
                        )
                     );
                  }

                  String var19 = str(var6, "s");
                  var0.add(new SvoPauseScreen.Section(str(var6, "n"), var19.isEmpty() ? str(var6, "t") : var19, str(var6, "t"), var7));
               }
            }
         } catch (Exception var16) {
            FLPV.LOGGER.warn("[fpsvo] rules_ru.json: {}", var16.toString());
         }

         sections = var0;
         return var0;
      }
   }

   private static String str(JsonObject var0, String var1) {
      return var0.has(var1) && !var0.get(var1).isJsonNull() ? var0.get(var1).getAsString() : "";
   }

   private static List<String> wrapAll(String var0, int var1, float var2) {
      ArrayList var3 = new ArrayList();

      for (String var7 : var0.split("\n")) {
         var3.addAll(FLPVFont.get(var1).wrap(var7, var2));
      }

      return var3;
   }

   private static int[] punishColours(String var0) {
      String var1 = var0.toLowerCase(Locale.ROOT);
      if (var1.contains("ban") || var1.contains("бан")) {
         return new int[]{-10871014, -19288};
      } else {
         return var1.contains("jail") ? new int[]{-11912678, -997256} : new int[]{-13752029, -2568256};
      }
   }

   private List<Object[]> layout(float var1) {
      if (this.rulesLayout != null && this.layoutFor == ruleSection && this.layoutWidth == var1) {
         return this.rulesLayout;
      } else {
         ArrayList<Object[]> var2 = new ArrayList<>();
         if (ruleSection == 0) {
            for (String var4 : general) {
               List var5 = wrapAll(var4, 13, var1 - 40.0F);
               var2.add(new Object[]{null, List.of(), var5, List.of(), List.of(), 24.0F + var5.size() * 18});
            }
         } else {
            SvoPauseScreen.Section var16 = sections().get(ruleSection - 1);

            for (SvoPauseScreen.Rule var18 : var16.rules()) {
               List var6 = wrapAll(var18.num() + "   " + var18.title().toUpperCase(Locale.ROOT), 15, var1 - 40.0F);
               List var7 = wrapAll(var18.text(), 13, var1 - 40.0F);
               List var8 = var18.note().isEmpty() ? List.of() : wrapAll(var18.note(), 12, var1 - 40.0F);
               ArrayList<List<String>> var9 = new ArrayList<>();
               ArrayList<String> var10 = new ArrayList<>();
               float var11 = 0.0F;
               ArrayList<String> var12 = new ArrayList<>(var18.punish());
               if (var18.off()) {
                  var12.add(0, "НЕ ДЕЙСТВУЕТ");
               }

               for (String var14 : var12) {
                  float var15 = width(var14.toUpperCase(Locale.ROOT), 11.0F) + 20.0F;
                  if (var11 > 0.0F && var11 + var15 > var1 - 40.0F) {
                     var9.add(var10);
                     var10 = new ArrayList();
                     var11 = 0.0F;
                  }

                  var10.add(var14);
                  var11 += var15 + 8.0F;
               }

               if (!var10.isEmpty()) {
                  var9.add(var10);
               }

               float var19 = 16
                  + var6.size() * 20
                  + (var9.isEmpty() ? 0 : var9.size() * 26 + 6)
                  + var7.size() * 18
                  + (var8.isEmpty() ? 0 : 6 + var8.size() * 16)
                  + 12;
               var2.add(new Object[]{var18, var6, var7, var8, var9, var19});
            }
         }

         this.rulesLayout = var2;
         this.layoutFor = ruleSection;
         this.layoutWidth = var1;
         return var2;
      }
   }

   private void drawRules(GuiGraphics var1, float var2, float var3, float var4, float var5) {
      String var6 = FLPVFaq.get().rulesUrl;
      var3 = this.row(var1, "Полные правила на сайте: " + var6.replaceFirst("^https?://", ""), "ОТКРЫТЬ", var2, var3, var4, var5, 80, this::openRules, null)
         + 4.0F;
      List var7 = sections();
      float var8 = var2;

      for (int var9 = 0; var9 <= var7.size(); var9++) {
         int var10 = var9;
         String var11 = var9 == 0 ? "ОБЩЕЕ" : ((SvoPauseScreen.Section)var7.get(var9 - 1)).num() + " " + ((SvoPauseScreen.Section)var7.get(var9 - 1)).chip();
         float var12 = width(var11, 12.0F) + 28.0F;
         boolean var13 = ruleSection == var9;
         boolean var14 = this.hit(var8, var3, var8 + var12, var3 + 28.0F, () -> {
            if (ruleSection != var10) {
               ruleSection = var10;
               this.rulesScroll = 0.0F;
               this.click();
            }
         });
         float var15 = this.ease(90 + var9, var14 && !var13, var5);
         fill(var1, var8, var3, var8 + var12, var3 + 28.0F, var13 ? -2307672 : mix(-15265008, -13884131, var15));
         outline(var1, var8, var3, var8 + var12, var3 + 28.0F, var13 ? -990520 : mix(-13423838, -4217476, var15 * 0.7F));
         textIn(var1, var11, var8 + 14.0F, var3, 28.0F, 12.0F, var13 ? -15068147 : mix(-6056318, -1055018, var15));
         var8 += var12 + 6.0F;
      }

      var3 += 38.0F;
      String var34 = ruleSection == 0
         ? "ОБЩИЕ ПОЛОЖЕНИЯ"
         : ((SvoPauseScreen.Section)var7.get(ruleSection - 1)).num()
            + ". "
            + ((SvoPauseScreen.Section)var7.get(ruleSection - 1)).title().replace('\n', ' ').toUpperCase(Locale.ROOT);
      text(var1, var34, var2, var3, 12.0F, -4217476);
      var3 += 20.0F;
      float var35 = var3;
      float var36 = 516.0F;
      float var37 = var4 - var2;
      List<Object[]> var38 = this.layout(var37);
      float var39 = 0.0F;

      for (Object[] var16 : var38) {
         var39 += (Float)var16[5] + 8.0F;
      }

      if (ruleSection == 0) {
         var39 += 60.0F;
      }

      this.rulesMax = Math.max(0.0F, var39 - (var36 - var3));
      this.rulesScroll = Math.max(0.0F, Math.min(this.rulesMax, this.rulesScroll));
      var1.enableScissor(this.sx(var2), this.sy(var3), this.sx(var4 + 1.0F), this.sy(var36));
      float var41 = var3 - this.rulesScroll;

      for (Object[] var17 : var38) {
         float var18 = (Float)var17[5];
         if (var41 + var18 > var35 && var41 < var36) {
            SvoPauseScreen.Rule var19 = (SvoPauseScreen.Rule)var17[0];
            boolean var20 = var19 != null && var19.off();
            fill(var1, var2, var41, var4, var41 + var18, -15265008);
            outline(var1, var2, var41, var4, var41 + var18, -13423838);
            fill(var1, var2, var41, var2 + 3.0F, var41 + var18, var20 ? -12963544 : -2307672);
            float var21 = var41 + 12.0F;

            for (String var23 : (List<String>)var17[1]) {
               text(var1, var23, var2 + 20.0F, var21, 15.0F, var20 ? -6056318 : -1055018);
               var21 += 20.0F;
            }

            List<List<String>> var47 = (List<List<String>>)var17[4];
            if (!var47.isEmpty()) {
               var21 += 2.0F;

               for (List<String> var24 : var47) {
                  float var25 = var2 + 20.0F;

                  for (String var27 : var24) {
                     String var28 = var27.toUpperCase(Locale.ROOT);
                     float var29 = width(var28, 11.0F) + 20.0F;
                     int[] var30 = "НЕ ДЕЙСТВУЕТ".equals(var27) ? new int[]{-14014942, -7568781} : punishColours(var27);
                     fill(var1, var25, var21, var25 + var29, var21 + 20.0F, var30[0]);
                     textIn(var1, var28, var25 + 10.0F, var21, 20.0F, 11.0F, var30[1]);
                     var25 += var29 + 8.0F;
                  }

                  var21 += 26.0F;
               }

               var21 += 4.0F;
            }

            for (String var51 : (List<String>)var17[2]) {
               text(var1, var51, var2 + 20.0F, var21, 13.0F, var20 ? -8489881 : -6056318);
               var21 += 18.0F;
            }

            List<String> var50 = (List<String>)var17[3];
            if (!var50.isEmpty()) {
               var21 += 6.0F;

               for (String var53 : var50) {
                  text(var1, var53, var2 + 20.0F, var21, 12.0F, -4217476);
                  var21 += 16.0F;
               }
            }
         }

         var41 += var18 + 8.0F;
      }

      if (ruleSection == 0) {
         paragraph(
            var1, "Незнание правил не освобождает от наказания. Спорный случай: раздел ПОМОЩЬ, «Создать обращение».", var2, var41 + 6.0F, var4 - var2, -6056318
         );
      }

      var1.disableScissor();
      if (this.rulesMax > 0.0F) {
         float var43 = (var36 - var35) * (var36 - var35) / var39;
         float var44 = var35 + (var36 - var35 - var43) * (this.rulesScroll / this.rulesMax);
         fill(var1, var4 + 6.0F, var35, var4 + 9.0F, var36, 1090519039);
         fill(var1, var4 + 6.0F, var44, var4 + 9.0F, var44 + var43, -4217476);
      }
   }

   private void openRules() {
      this.click();
      String var1 = FLPVFaq.get().rulesUrl;
      if (FLPVFaq.safeUrl(var1)) {
         Minecraft var2 = this.minecraft;
         var2.setScreen(new ConfirmLinkScreen(var2x -> {
            if (var2x) {
               try {
                  Util.getPlatform().openUri(var1);
               } catch (Throwable var4) {
               }
            }

            var2.setScreen(new SvoPauseScreen(4));
         }, var1, true));
      }
   }

   private static void say(String var0, String var1) {
      CHAT.add(new String[]{var0, var1});

      while (CHAT.size() > 40) {
         CHAT.remove(0);
      }
   }

   private void ask(String var1) {
      String var2 = var1.trim();
      if (!var2.isEmpty()) {
         say("me", var2);
         List var3 = FLPVFaq.ranked(var2, 4);
         if (var3.isEmpty()) {
            say("bot", "Не нашёл ответа в базе. Нажмите «СОЗДАТЬ ОБРАЩЕНИЕ»: вопрос уйдёт администрации, ответ придёт в игре.");
            suggest = List.of();
         } else {
            FLPVFaq.Hit var4 = (FLPVFaq.Hit)var3.get(0);
            say("bot", var4.item().a + "  [" + var4.category().title + "]");
            ArrayList var5 = new ArrayList();

            for (int var6 = 1; var6 < var3.size(); var6++) {
               var5.add(((FLPVFaq.Hit)var3.get(var6)).item().q);
            }

            suggest = var5;
         }

         this.chatScroll = 1000000.0F;
      }
   }

   private List<String> starters() {
      ArrayList var1 = new ArrayList();

      for (FLPVFaq.Category var3 : FLPVFaq.get().categories) {
         if (!var3.items.isEmpty()) {
            var1.add(var3.items.get(0).q);
         }

         if (var1.size() >= 3) {
            break;
         }
      }

      return var1;
   }

   private void drawHelp(GuiGraphics var1, float var2, float var3, float var4, float var5) {
      if (CHAT.isEmpty()) {
         say(
            "bot",
            "Привет! Я помощник FrontPole. Спросите своими словами: как заработать, где взять технику, как работает захват. Если не найду ответ, помогу написать администрации."
         );
      }

      float var6 = 210.0F;
      this.smallButton(var1, "СОЗДАТЬ ОБРАЩЕНИЕ", var4 - var6, var3 - 70.0F, var4, var3 - 42.0F, var5, 40, () -> this.command("report"));
      if (this.minecraft.player != null && this.minecraft.player.hasPermissions(2)) {
         this.smallButton(
            var1, "АДМИНПАНЕЛЬ", var4 - var6 - 150.0F, var3 - 70.0F, var4 - var6 - 10.0F, var3 - 42.0F, var5, 41, () -> this.command("adminpanel")
         );
      }

      float var7 = var3;
      float var8 = 420.0F;
      fill(var1, var2, var3, var4, var8, -15593716);
      outline(var1, var2, var3, var4, var8, -13423838);
      float var9 = (var4 - var2) * 0.72F;
      ArrayList<float[]> var10 = new ArrayList<>();
      ArrayList<List<String>> var11 = new ArrayList<>();
      float var12 = 0.0F;

      for (String[] var14 : CHAT) {
         List<String> var15 = FLPVFont.get(13.0F).wrap(var14[1], var9 - 28.0F);
         float var16 = 20 + var15.size() * 18;
         var11.add(var15);
         var10.add(new float[]{var16});
         var12 += var16 + 10.0F;
      }

      float var26 = var8 - var3 - 20.0F;
      this.chatMax = Math.max(0.0F, var12 - var26);
      this.chatScroll = Math.max(0.0F, Math.min(this.chatMax, this.chatScroll));
      float var27 = var3 + 10.0F - (this.chatMax - this.chatScroll);
      var1.enableScissor(this.sx(var2 + 1.0F), this.sy(var3 + 1.0F), this.sx(var4 - 1.0F), this.sy(var8 - 1.0F));
      float var28 = var12 < var26 ? var8 - 10.0F - var12 : var27;

      for (int var29 = 0; var29 < CHAT.size(); var29++) {
         boolean var17 = "me".equals(CHAT.get(var29)[0]);
         List<String> var18 = var11.get(var29);
         float var19 = var10.get(var29)[0];
         float var20 = 28.0F;

         for (String var22 : var18) {
            var20 = Math.max(var20, width(var22, 13.0F) + 28.0F);
         }

         float var37 = var17 ? var4 - 14.0F - var20 : var2 + 14.0F;
         float var40 = var37 + var20;
         if (var28 + var19 > var7 && var28 < var8) {
            fill(var1, var37, var28, var40, var28 + var19, var17 ? -12964062 : -14738923);
            outline(var1, var37, var28, var40, var28 + var19, var17 ? -4217476 : -12963544);
            if (!var17) {
               fill(var1, var37, var28, var37 + 3.0F, var28 + var19, -2307672);
            }

            float var23 = var28 + 10.0F;

            for (String var25 : var18) {
               text(var1, var25, var37 + 14.0F, var23, 13.0F, var17 ? -1055018 : -1845052);
               var23 += 18.0F;
            }
         }

         var28 += var19 + 10.0F;
      }

      var1.disableScissor();
      List var30 = suggest.isEmpty() ? this.starters() : suggest;
      float var31 = var2;
      float var32 = var8 + 10.0F;

      for (int var33 = 0; var33 < var30.size(); var33++) {
         String var35 = (String)var30.get(var33);
         String var38 = var35.length() > 46 ? var35.substring(0, 45) + "…" : var35;
         float var41 = width(var38, 11.0F) + 24.0F;
         if (var31 + var41 > var4) {
            break;
         }

         boolean var43 = this.hit(var31, var32, var31 + var41, var32 + 26.0F, () -> {
            this.click();
            this.ask(var35);
         });
         float var45 = this.ease(90 + var33, var43, var5);
         fill(var1, var31, var32, var31 + var41, var32 + 26.0F, mix(-15265008, -13884131, var45));
         outline(var1, var31, var32, var31 + var41, var32 + 26.0F, mix(-12963544, -4217476, var45));
         textIn(var1, var38, var31 + 12.0F, var32, 26.0F, 11.0F, mix(-6056318, -1055018, var45));
         var31 += var41 + 8.0F;
      }

      float var34 = var8 + 44.0F;
      float var36 = var34 + 40.0F;
      fill(var1, var2, var34, var4 - 130.0F, var36, -15856630);
      outline(var1, var2, var34, var4 - 130.0F, var36, -4217476);
      boolean var39 = System.currentTimeMillis() / 500L % 2L == 0L;
      String var42 = ASK.toString();
      float var44 = var4 - 130.0F - var2 - 36.0F;

      while (var42.length() > 0 && width(var42, 14.0F) > var44) {
         var42 = var42.substring(1);
      }

      if (ASK.length() == 0) {
         textIn(var1, "Ваш вопрос… (Enter: отправить)", var2 + 16.0F, var34, var36 - var34, 14.0F, -9542828);
      } else {
         textIn(var1, var42 + (var39 ? "_" : ""), var2 + 16.0F, var34, var36 - var34, 14.0F, -1055018);
      }

      this.smallButton(var1, "СПРОСИТЬ", var4 - 120.0F, var34, var4, var36, var5, 42, () -> {
         String var1x = ASK.toString();
         ASK.setLength(0);
         this.ask(var1x);
      });
   }

   private void smallButton(GuiGraphics var1, String var2, float var3, float var4, float var5, float var6, float var7, int var8, Runnable var9) {
      boolean var10 = this.hit(var3, var4, var5, var6, () -> {
         this.click();
         var9.run();
      });
      float var11 = this.ease(var8, var10, var7);
      fill(var1, var3, var4, var5, var6, mix(-2307672, -990520, var11));
      float var12 = width(var2, 12.0F);
      textIn(var1, var2, (var3 + var5) / 2.0F - var12 / 2.0F, var4, var6 - var4, 12.0F, -15068147);
   }

   private int sx(float var1) {
      return Math.round(this.ox + var1 * this.k);
   }

   private int sy(float var1) {
      return Math.round(this.oy + var1 * this.k);
   }

   private void go(int var1) {
      if (var1 == 3) {
         this.click();
         this.minecraft.setScreen(new FLPVControlsScreen(this));
      } else if (var1 != this.tab) {
         this.tab = var1;
         this.click();
      }
   }

   private void step(int var1) {
      int var2 = this.tab;

      do {
         var2 = Math.floorMod(var2 + var1, TABS.length);
      } while (var2 == 3);

      this.go(var2);
   }

   private void click() {
      if (this.minecraft != null) {
         this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.3F, 0.25F));
      }
   }

   private void command(String var1) {
      if (this.minecraft != null && this.minecraft.player != null) {
         this.minecraft.setScreen(null);
         this.minecraft.player.connection.sendCommand(var1);
      }
   }

   private void openPass(float var1, float var2, float var3, float var4) {
      this.click();
      Minecraft var5 = this.minecraft;
      AppHostScreen var6 = new AppHostScreen(Component.literal("Батлпасс"), var1x -> new PassApp(() -> var5.setScreen(new SvoPauseScreen())));
      float var7 = this.ox + (var1 + var3) / 2.0F * this.k;
      float var8 = this.oy + (var2 + var4) / 2.0F * this.k;
      var6.window().setOpenOrigin(var7 * 800.0F / Math.max(1, this.width), var8 * 528.0F / Math.max(1, this.height));
      var5.setScreen(var6);
   }

   private void openMarket(float var1, float var2, float var3, float var4) {
      this.click();
      Minecraft var5 = this.minecraft;
      MaskShopApp.showHome();
      AppHostScreen var6 = new AppHostScreen(Component.literal("Маркет"), var1x -> new MaskShopApp(() -> var5.setScreen(new SvoPauseScreen(2))));
      float var7 = this.ox + (var1 + var3) / 2.0F * this.k;
      float var8 = this.oy + (var2 + var4) / 2.0F * this.k;
      var6.window().setOpenOrigin(var7 * 800.0F / Math.max(1, this.width), var8 * 528.0F / Math.max(1, this.height));
      var5.setScreen(var6);
   }

   public static void openDonateFromMarket() {
      Minecraft var0 = Minecraft.getInstance();
      MaskShopApp.showStatuses();
      var0.setScreen(new AppHostScreen(Component.literal("Магазин"), var1 -> new MaskShopApp(() -> var0.setScreen(new SvoPauseScreen()))));
   }

   private void leave() {
      Minecraft var1 = this.minecraft;
      if (var1 != null && var1.level != null) {
         boolean var2 = var1.isLocalServer();
         var1.level.disconnect();
         if (var2) {
            var1.clearLevel(new GenericDirtMessageScreen(Component.translatable("menu.savingLevel")));
         } else {
            var1.clearLevel();
         }

         var1.setScreen(new TitleScreen());
      }
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (var5 != 0) {
         return false;
      } else {
         float var6 = (float)((var1 - this.ox) / this.k);
         float var7 = (float)((var3 - this.oy) / this.k);
         this.mx = var6;
         this.my = var7;

         for (int var8 = this.hits.size() - 1; var8 >= 0; var8--) {
            SvoPauseScreen.Hit var9 = this.hits.get(var8);
            if (var6 >= var9.x0 && var6 < var9.x1 && var7 >= var9.y0 && var7 < var9.y1) {
               var9.action.run();
               return true;
            }
         }

         return false;
      }
   }

   public boolean mouseScrolled(double var1, double var3, double var5) {
      if (this.tab == 5) {
         this.chatScroll -= (float)var5 * 40.0F;
         return true;
      } else if (this.tab == 4) {
         this.rulesScroll -= (float)var5 * 60.0F;
         return true;
      } else {
         return super.mouseScrolled(var1, var3, var5);
      }
   }

   public boolean charTyped(char var1, int var2) {
      if (this.typePort && this.tab == 3) {
         LanWorld.type(var1);
         return true;
      } else if (this.tab == 5 && var1 >= ' ' && ASK.length() < 160) {
         ASK.append(var1);
         return true;
      } else {
         return super.charTyped(var1, var2);
      }
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (this.typePort && this.tab == 3) {
         if (var1 == 259) {
            LanWorld.erase();
         } else if (var1 == 257 || var1 == 335 || var1 == 256) {
            this.typePort = false;
         }

         return true;
      } else {
         if (this.tab == 5) {
            if (var1 == 259) {
               if (ASK.length() > 0) {
                  ASK.setLength(ASK.length() - 1);
               }

               return true;
            }

            if (var1 == 257 || var1 == 335) {
               String var9 = ASK.toString();
               ASK.setLength(0);
               this.ask(var9);
               return true;
            }

            if (var1 == 86 && hasControlDown()) {
               String var4 = this.minecraft == null ? "" : this.minecraft.keyboardHandler.getClipboard();

               for (char var8 : var4.toCharArray()) {
                  if (var8 >= ' ' && ASK.length() < 160) {
                     ASK.append(var8);
                  }
               }

               return true;
            }
         }

         if (var1 == 265) {
            this.step(-1);
            return true;
         } else if (var1 == 264) {
            this.step(1);
            return true;
         } else {
            return super.keyPressed(var1, var2, var3);
         }
      }
   }

   private boolean hit(float var1, float var2, float var3, float var4, Runnable var5) {
      this.hits.add(new SvoPauseScreen.Hit(var1, var2, var3, var4, var5));
      return this.mx >= var1 && this.mx < var3 && this.my >= var2 && this.my < var4;
   }

   private float ease(int var1, boolean var2, float var3) {
      int var4 = Math.floorMod(var1, this.hover.length);
      this.hover[var4] = this.hover[var4] + ((var2 ? 1.0F : 0.0F) - this.hover[var4]) * (1.0F - (float)Math.exp(-var3 * 14.0F));
      return this.hover[var4];
   }

   private static void fill(GuiGraphics var0, float var1, float var2, float var3, float var4, int var5) {
      var0.fill(Math.round(var1), Math.round(var2), Math.round(var3), Math.round(var4), var5);
   }

   private static void outline(GuiGraphics var0, float var1, float var2, float var3, float var4, int var5) {
      fill(var0, var1, var2, var3, var2 + 1.0F, var5);
      fill(var0, var1, var4 - 1.0F, var3, var4, var5);
      fill(var0, var1, var2, var1 + 1.0F, var4, var5);
      fill(var0, var3 - 1.0F, var2, var3, var4, var5);
   }

   private static void gradient(GuiGraphics var0, float var1, float var2, float var3, float var4, int var5, int var6) {
      int var7 = Math.max(1, Math.min(48, Math.round((var3 - var1) / 4.0F)));

      for (int var8 = 0; var8 < var7; var8++) {
         float var9 = var1 + (var3 - var1) * var8 / var7;
         float var10 = var1 + (var3 - var1) * (var8 + 1) / var7;
         fill(var0, var9, var2, var10, var4, mix(var5, var6, (var8 + 0.5F) / var7));
      }
   }

   private static void text(GuiGraphics var0, String var1, float var2, float var3, float var4, int var5) {
      FLPVFont.get(var4).draw(var0.pose(), var1, var2, var3, var5);
   }

   private static void textIn(GuiGraphics var0, String var1, float var2, float var3, float var4, float var5, int var6) {
      FLPVFont var7 = FLPVFont.get(var5);
      var7.draw(var0.pose(), var1, var2, var7.getYForBox(var3, var4), var6);
   }

   private static float width(String var0, float var1) {
      return FLPVFont.get(var1).getWidth(var0);
   }

   private static void paragraph(GuiGraphics var0, String var1, float var2, float var3, float var4, int var5) {
      StringBuilder var6 = new StringBuilder();
      float var7 = var3;

      for (String var11 : var1.split(" ")) {
         String var12 = var6.length() == 0 ? var11 : var6 + " " + var11;
         if (width(var12, 13.0F) > var4 && var6.length() > 0) {
            text(var0, var6.toString(), var2, var7, 13.0F, var5);
            var7 += 18.0F;
            var6 = new StringBuilder(var11);
         } else {
            var6 = new StringBuilder(var12);
         }
      }

      if (var6.length() > 0) {
         text(var0, var6.toString(), var2, var7, 13.0F, var5);
      }
   }

   private static int alpha(int var0, float var1) {
      return Math.round((var0 >>> 24 & 0xFF) * Math.max(0.0F, Math.min(1.0F, var1))) << 24 | var0 & 16777215;
   }

   private static int mix(int var0, int var1, float var2) {
      var2 = Math.max(0.0F, Math.min(1.0F, var2));
      int var3 = 0;

      for (byte var4 = 0; var4 < 32; var4 += 8) {
         int var5 = var0 >>> var4 & 0xFF;
         int var6 = var1 >>> var4 & 0xFF;
         var3 |= Math.round(var5 + (var6 - var5) * var2) << var4;
      }

      return var3;
   }

   private record Hit(float x0, float y0, float x1, float y1, Runnable action) {
   }

   private record Rule(String num, String title, String text, List<String> punish, String note, boolean off) {
   }

   private record Section(String num, String chip, String title, List<SvoPauseScreen.Rule> rules) {
   }
}
