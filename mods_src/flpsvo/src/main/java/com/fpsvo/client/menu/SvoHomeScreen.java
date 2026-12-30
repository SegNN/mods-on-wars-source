package com.fpsvo.client.menu;

import com.flpv.client.gui.menu.FLPVControlsScreen;
import com.flpv.client.gui.menu.FLPVTitleBaseScreen;
import com.flpv.client.screens.FPLoading;
import com.flpv.client.ui.FLPVFont;
import com.flpv.client.ui.MineText;
import com.fpsvo.FPSVO;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraftforge.fml.ModList;
import org.joml.Matrix4f;

public final class SvoHomeScreen extends Screen {
   private static final int SAND = -2307672;
   private static final int SAND_HI = -990520;
   private static final int INK = -15068147;
   private static final int INK_LOW = -11911894;
   private static final int TEXT = -2502722;
   private static final int MUTED = -6056318;
   private static final int STRIP = -871757560;
   private static final int LINE = -12963544;
   private static final int CELL = -13423838;
   private static final int PANEL = -233960438;
   private static final int NIGHT = 526350;
   private static final float STRIP_H = 96.0F;
   private static final float ROW = 65.2F;
   private static final float T_PLAY = 58.0F;
   private static final float T_ROW = 39.0F;
   private static final float T_VALUE = 29.0F;
   private static final float T_SMALL = 20.0F;
   private static final ZoneId MSK = ZoneId.of("Europe/Moscow");
   static float[] testPointer;
   private static final int PLAY = 0;
   private static final int SERVERS = 1;
   private static final int SOLO = 2;
   private static final int SETTINGS = 3;
   private static final int EXIT = 4;
   private static final int NEWS = 5;
   private static final int CLOSE = 6;
   private static final int LINKS = 7;
   private final List<SvoHomeScreen.Spot> spots = new ArrayList<>();
   private final float[] hover = new float[16];
   private int hovered = -1;
   private float k = 1.0F;
   private float dw = 1920.0F;
   private float dh = 1080.0F;
   private float newsOpen;
   private boolean news;
   private long openedAt;
   private long lastFrame;
   private boolean lit;
   private ServerStatusPinger pinger;
   private ServerData pingData;
   private volatile boolean pingFailed;
   private long pingAt;
   private int online = -1;
   private int max = -1;
   private long ping = -1L;
   private static String build;

   public SvoHomeScreen() {
      super(Component.literal("FRONTPOLE"));
   }

   protected void init() {
      if (this.openedAt == 0L) {
         this.openedAt = Util.getMillis();
         SvoMenuData.refresh();
         this.ping();
      }
   }

   private void play() {
      String var1 = SvoMenuData.serverAddress();
      ServerData var2 = new ServerData(SvoMenuData.config().serverName, var1, false);
      ConnectScreen.startConnecting(this, this.minecraft, ServerAddress.parseString(var1), var2, false);
   }

   private void link(String var1) {
      if (var1 != null && (var1.startsWith("https://") || var1.startsWith("http://"))) {
         this.minecraft.setScreen(new ConfirmLinkScreen(var2 -> {
            if (var2) {
               Util.getPlatform().openUri(var1);
            }

            this.minecraft.setScreen(this);
         }, var1, true));
      }
   }

   private void ping() {
      try {
         if (this.pinger != null) {
            this.pinger.removeAll();
         }
      } catch (Throwable var4) {
      }

      this.pinger = new ServerStatusPinger();
      this.pingData = new ServerData(SvoMenuData.config().serverName, SvoMenuData.serverAddress(), false);
      this.pingFailed = false;
      this.pingAt = Util.getMillis();
      ServerStatusPinger var1 = this.pinger;
      ServerData var2 = this.pingData;
      Thread var3 = new Thread(() -> {
         try {
            var1.pingServer(var2, () -> {});
         } catch (Throwable var4x) {
            this.pingFailed = true;
         }
      }, "fpsvo-menu-ping");
      var3.setDaemon(true);
      var3.start();
   }

   public void tick() {
      if (this.pinger != null) {
         this.pinger.tick();
      }

      if (this.pingData != null && this.pingData.players != null) {
         this.online = this.pingData.players.online();
         this.max = this.pingData.players.max();
         if (this.pingData.ping >= 0L) {
            this.ping = this.pingData.ping;
         }
      }

      long var1 = Util.getMillis() - this.pingAt;
      if (var1 > 30000L) {
         if (this.pingData == null || this.pingData.players == null) {
            this.online = this.max = -1;
            this.ping = -1L;
         }

         this.ping();
      }

      if (this.minecraft.level == null) {
         FLPVTitleBaseScreen.keepMenuMusic();
      }
   }

   public void removed() {
      if (this.pinger != null) {
         this.pinger.removeAll();
      }
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (var1 == 256 && this.news) {
         this.news = false;
         return true;
      } else {
         return super.keyPressed(var1, var2, var3);
      }
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      float var6 = (float)this.minecraft.getWindow().getGuiScale();
      float var7 = (float)var1 * var6 / this.k;
      float var8 = (float)var3 * var6 / this.k;
      if (var5 == 0) {
         for (int var9 = this.spots.size() - 1; var9 >= 0; var9--) {
            SvoHomeScreen.Spot var10 = this.spots.get(var9);
            if (var10.over(var7, var8)) {
               if (var10.action != null) {
                  this.click(1.0F, 1.0F);
                  var10.action.run();
               }

               return true;
            }
         }
      }

      if (this.news) {
         this.news = false;
      }

      return super.mouseClicked(var1, var3, var5);
   }

   private void click(float var1, float var2) {
      this.minecraft
         .getSoundManager()
         .play(
            var2 >= 1.0F
               ? SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, var1)
               : SimpleSoundInstance.forUI((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), var1, var2)
         );
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      Window var5 = this.minecraft.getWindow();
      float var6 = (float)var5.getGuiScale();
      float var7 = var5.getWidth();
      float var8 = var5.getHeight();
      this.k = Math.max(0.2F, Math.min(var7 / 1920.0F, var8 / 1080.0F));
      this.dw = var7 / this.k;
      this.dh = var8 / this.k;
      float var9 = var2 * var6 / this.k;
      float var10 = var3 * var6 / this.k;
      if (testPointer != null) {
         var9 = testPointer[0];
         var10 = testPointer[1];
      }

      long var11 = Util.getMillis();
      float var13 = Math.min(0.1F, (float)(var11 - this.lastFrame) / 1000.0F);
      float var14 = (float)(var11 - this.openedAt) / 1000.0F;
      this.lastFrame = var11;
      if (!SvoMenuScene.paint(var1, var9 / this.dw * 2.0F - 1.0F, var10 / this.dh * 2.0F - 1.0F)) {
         var1.fill(0, 0, this.width, this.height, -16053751);
      }

      PoseStack var15 = var1.pose();
      var15.pushPose();

      try {
         var15.scale(1.0F / var6, 1.0F / var6, 1.0F);
         this.spots.clear();
         this.side(var1, 0.0F, 0.0F, this.dw * 0.24F, this.dh, -871888882, -2146957298);
         this.side(var1, this.dw * 0.24F, 0.0F, this.dw * 0.47F, this.dh, -2146957298, 526350);
         this.down(var1, this.dw * 0.6F, 0.0F, this.dw, 170.0F, 1879574542, 526350);
         this.logo(var1, !this.lit && !FPLoading.running() ? come(var14, 0) : 1.0F);
         this.column(var1, var9, var10, var13, var14);
         this.who(var1, come(var14, 1));
         this.strip(var1, var9, var10, var13, come(var14, 3));
         this.newsOpen = this.newsOpen + ((this.news ? 1.0F : 0.0F) - this.newsOpen) * (1.0F - (float)Math.exp(-var13 * 13.0F));
         if (this.newsOpen > 0.01F) {
            this.newsPanel(var1, var9, var10, var13, this.newsOpen);
         }

         int var16 = -1;

         for (SvoHomeScreen.Spot var18 : this.spots) {
            if (var18.action != null && var18.over(var9, var10)) {
               var16 = var18.id;
            }
         }

         if (var16 >= 0 && var16 != this.hovered) {
            this.click(2.0F, 0.08F);
         }

         this.hovered = var16;
         this.lit = this.lit | FPLoading.running();
         float var22 = this.lit ? 0.0F : 1.0F - Math.min(1.0F, var14 / 0.7F);
         if (var22 > 0.01F) {
            this.box(var1, 0.0F, 0.0F, this.dw, this.dh, (int)(var22 * 255.0F) << 24);
         }
      } finally {
         var15.popPose();
      }
   }

   private static float come(float var0, int var1) {
      float var2 = Mth.clamp((var0 - 0.15F - 0.07F * var1) / 0.5F, 0.0F, 1.0F);
      return 1.0F - (1.0F - var2) * (1.0F - var2) * (1.0F - var2);
   }

   private void logo(GuiGraphics var1, float var2) {
      if (!(var2 < 0.04F)) {
         float var3 = 96.0F - 46.0F * (1.0F - var2);
         String var4 = SvoMenuData.config().title;
         int var5 = Math.max(1, Math.round(12.0F * this.k));
         float var6 = var5 * 10.0F;
         MineText.draw(var1, var4, var3 * this.k, 127.0F * this.k + Math.max(1, Math.round(3.0F * this.k)), var6, 1.0F, fade(-1946157056, var2), false);
         MineText.draw(var1, var4, var3 * this.k, 127.0F * this.k, var6, 1.0F, fade(-990520, var2), false);
         String var7 = SvoMenuData.config().subtitle;
         float var8 = var3 + 2.0F;
         float var9 = 4.0F * this.cell(29.0F) / this.k;

         for (int var10 = 0; var10 < var7.length(); var10++) {
            String var11 = String.valueOf(var7.charAt(var10));
            this.text(var1, var11, var8, 229.0F, 29.0F, 200.0F, fade(-2307672, var2), true);
            var8 += this.width(var11, 29.0F) + var9 + this.cell(29.0F) / this.k;
         }
      }
   }

   private void column(GuiGraphics var1, float var2, float var3, float var4, float var5) {
      float var6 = come(var5, 1);
      float var7 = 96.0F - 46.0F * (1.0F - var6);
      SvoHomeScreen.Spot var8 = new SvoHomeScreen.Spot(0, 96.0F, 336.0F, 526.0F, 440.0F, this::play);
      this.spots.add(var8);
      float var9 = this.ease(0, var8.over(var2, var3) && !this.news, var4);
      if (var6 > 0.04F) {
         double var10 = SvoMenuTrack.now();
         this.halo(
            var1,
            var7,
            336.0F,
            var7 + 430.0F,
            440.0F,
            46.0F,
            fade(-995700, var6 * (0.36F * var9 + 0.1F * SvoMenuTrack.bass(var10) + 0.16F * SvoMenuTrack.ring(var10)))
         );
         this.box(var1, var7, 336.0F, var7 + 430.0F, 440.0F, fade(-990520, var6));
         this.inner(var1, var7, 336.0F, var7 + 430.0F, 440.0F, fade(mix(-2307672, -990520, var9), var6));
         float var12 = this.high(58.0F);
         float var13 = 336.0F + (104.0F - var12 - 14.0F - this.high(20.0F)) / 2.0F;
         this.text(var1, "ИГРАТЬ", var7 + 30.0F + 5.0F * var9, var13, 58.0F, 400.0F, fade(-15068147, var6), false);
         this.text(var1, this.state(370.0F), var7 + 30.0F, var13 + var12 + 14.0F, 20.0F, 390.0F, fade(-11911894, var6), false);
      }

      this.row(var1, 1, 0, "СЕРВЕРЫ", var2, var3, var4, come(var5, 2), () -> this.minecraft.setScreen(SvoServersScreen.open(this)));
      this.row(var1, 2, 1, "ОДИНОЧНАЯ ИГРА", var2, var3, var4, come(var5, 3), () -> this.minecraft.setScreen(new SelectWorldScreen(this)));
      this.row(var1, 3, 2, "НАСТРОЙКИ", var2, var3, var4, come(var5, 4), () -> this.minecraft.setScreen(new FLPVControlsScreen(this)));
      this.row(var1, 4, 3, "ВЫЙТИ", var2, var3, var4, come(var5, 5), this.minecraft::stop);
   }

   private void row(GuiGraphics var1, int var2, int var3, String var4, float var5, float var6, float var7, float var8, Runnable var9) {
      float var10 = 462.0F + 65.2F * var3;
      float var11 = var10 + 65.2F;
      float var12 = 96.0F - 46.0F * (1.0F - var8);
      SvoHomeScreen.Spot var13 = new SvoHomeScreen.Spot(var2, 96.0F, var10, 526.0F, var11, var9);
      this.spots.add(var13);
      if (!(var8 < 0.04F)) {
         float var14 = this.ease(var2, var13.over(var5, var6) && !this.news, var7);
         if (var14 > 0.01F) {
            this.side(var1, var12, var10, var12 + 344.0F, var11, fade(953993640, var14 * var8), 14469544);
         }

         this.box(var1, var12, var10, var12 + 2.0F, var11, fade(mix(953993640, -2307672, var14), var8));
         this.text(
            var1, var4, var12 + 28.0F + 14.0F * var14, var10 + (65.2F - this.high(39.0F)) / 2.0F, 39.0F, 410.0F, fade(mix(-2502722, -1, var14), var8), true
         );
      }
   }

   private String serverName() {
      String var1 = SvoMenuData.config().serverName;
      return var1 != null && !var1.isBlank() && !var1.equalsIgnoreCase(SvoMenuData.config().title) ? var1.toUpperCase(Locale.ROOT) : "БЕСПЛАТКА";
   }

   private int onlineNow() {
      return SvoMenuData.online >= 0 ? SvoMenuData.online : this.online;
   }

   private boolean silent() {
      return this.onlineNow() < 0 && (this.pingFailed || Util.getMillis() - this.pingAt > 9000L);
   }

   private String state(float var1) {
      int var2 = this.onlineNow();
      String var3 = var2 >= 0 ? "НА ФРОНТЕ " + var2 : (this.silent() ? "СЕРВЕР НЕ ОТВЕЧАЕТ" : "ИЩУ СЕРВЕР");
      String var4 = this.serverName() + " · " + var3;
      if (this.width(var4, 20.0F) <= var1) {
         return var4;
      } else {
         return var2 < 0 && this.width(var3, 20.0F) > var1 ? "НЕТ СВЯЗИ" : var3;
      }
   }

   private void who(GuiGraphics var1, float var2) {
      if (!(var2 < 0.04F)) {
         float var3 = this.dw - 64.0F;
         float var4 = 52.0F - 20.0F * (1.0F - var2);
         String var5 = SvoMenuData.accountName();
         String var6 = SvoLastSeen.who();
         this.text(var1, var5, var3 - this.width(var5, 29.0F), var4, 29.0F, 900.0F, fade(-990520, var2), true);
         this.text(var1, var6, var3 - this.width(var6, 20.0F), var4 + this.high(29.0F) + 13.0F, 20.0F, 900.0F, fade(-3556186, var2), true);
      }
   }

   private static String[] fight() {
      ZonedDateTime var0 = ZonedDateTime.now(MSK);
      int var1 = var0.getHour() * 60 + var0.getMinute();
      int var2 = Integer.MAX_VALUE;

      for (String var6 : SvoMenuData.config().fights.split(",")) {
         String[] var7 = var6.trim().split("-");

         try {
            int var8 = Integer.parseInt(var7[0].trim());
            int var9 = Integer.parseInt(var7[1].trim());
            if (var1 >= var8 * 60 && var1 < var9 * 60) {
               return new String[]{"БОЙ ИДЁТ", String.format(Locale.ROOT, "ДО %02d:00 МСК", var9 % 24)};
            }

            int var10 = var8 * 60 - var1;
            var2 = Math.min(var2, var10 >= 0 ? var10 : var10 + 1440);
         } catch (RuntimeException var11) {
            return null;
         }
      }

      return var2 == Integer.MAX_VALUE ? null : new String[]{"СЛЕДУЮЩИЙ БОЙ", String.format(Locale.ROOT, "%d:00 МСК", (var1 + var2) / 60 % 24)};
   }

   private void strip(GuiGraphics var1, float var2, float var3, float var4, float var5) {
      float var6 = this.dh - 96.0F * var5;
      this.box(var1, 0.0F, var6, this.dw, this.dh + 1.0F, -871757560);
      this.box(var1, 0.0F, var6, this.dw, var6 + 1.0F, -12963544);
      float var7 = 96.0F;
      String var8 = SvoLastSeen.day();
      if (var8 != null) {
         var7 = this.cell(var1, var7, var6, "ДЕНЬ ВАЙПА", var8);
      }

      String[] var9 = fight();
      if (var9 != null) {
         var7 = this.cell(var1, var7, var6, var9[0], var9[1]);
      }

      int var10 = this.onlineNow();
      int var11 = Math.max(var10, SvoMenuData.online >= 0 ? SvoMenuData.max : this.max);
      var7 = this.cell(var1, var7, var6, "НА СЕРВЕРЕ", var10 >= 0 ? var10 + " / " + var11 : (this.silent() ? "НЕТ СВЯЗИ" : "ПРОВЕРКА"));
      if (this.ping >= 0L && var10 >= 0) {
         var7 = this.cell(var1, var7, var6, "ПИНГ", this.ping + " МС");
      }

      String var12 = build();
      float var13 = Math.max(this.width("СБОРКА", 20.0F), this.width(var12, 20.0F));
      float var14 = this.dw - 40.0F - var13;
      float var15 = var6 + (96.0F - this.high(20.0F) - 14.0F - this.high(29.0F)) / 2.0F;
      float var16 = var15 + this.high(20.0F) + 14.0F;
      this.text(var1, "СБОРКА", var14, var15, 20.0F, 400.0F, -9542829, true);
      this.text(var1, var12, var14, var16 + (this.high(29.0F) - this.high(20.0F)) / 2.0F, 20.0F, 400.0F, -7701143, true);
      float var17 = var14 - 34.0F - var7;
      if (!(var17 < 190.0F)) {
         List var18 = SvoMenuData.news;
         SvoHomeScreen.Spot var19 = new SvoHomeScreen.Spot(5, var7 - 34.0F, var6, var14 - 34.0F, this.dh, var18.isEmpty() ? null : () -> this.news = !this.news);
         this.spots.add(var19);
         float var20 = this.ease(5, !var18.isEmpty() && (this.news || var19.over(var2, var3)), var4);
         if (var20 > 0.01F) {
            this.box(var1, var19.x0, var6 + 1.0F, var19.x1, this.dh, fade(618449320, var20));
            this.box(var1, var19.x0, var6, var19.x1, var6 + 2.0F, fade(-2307672, var20));
         }

         this.text(var1, "НОВОСТИ", var7, var15, 20.0F, var17, -6056318, true);
         this.text(
            var1, var18.isEmpty() ? "ПОКА НЕТ" : ((SvoMenuData.News)var18.get(0)).title, var7, var16, 29.0F, var17 - 20.0F, mix(-990520, -1, var20), true
         );
      }
   }

   static String build() {
      if (build != null) {
         return build;
      } else {
         try {
            String[] var0 = ModList.get()
               .getModFileById("flpv")
               .getFile()
               .getSecureJar()
               .moduleDataProvider()
               .getManifest()
               .getMainAttributes()
               .getValue("Implementation-Timestamp")
               .substring(0, 10)
               .split("-");
            build = var0[2] + "." + var0[1] + "." + var0[0];
         } catch (Exception var1) {
            FPSVO.LOGGER.info("fpsvo: the jar does not tell its day: {}", var1.toString());
            build = "r20261228".toUpperCase(Locale.ROOT);
         }

         return build;
      }
   }

   private float cell(GuiGraphics var1, float var2, float var3, String var4, String var5) {
      float var6 = var3 + (96.0F - this.high(20.0F) - 14.0F - this.high(29.0F)) / 2.0F;
      this.text(var1, var4, var2, var6, 20.0F, 600.0F, -6056318, true);
      this.text(var1, var5, var2, var6 + this.high(20.0F) + 14.0F, 29.0F, 600.0F, -990520, true);
      float var7 = Math.max(this.width(var4, 20.0F), this.width(var5, 29.0F));
      float var8 = var2 + var7 + 34.0F;
      this.box(var1, var8, var3 + 1.0F, var8 + 1.0F, this.dh, -13423838);
      return var8 + 34.0F;
   }

   private void newsPanel(GuiGraphics var1, float var2, float var3, float var4, float var5) {
      SvoHomeScreen.Spot var6 = null;

      for (SvoHomeScreen.Spot var8 : this.spots) {
         if (var8.id == 5) {
            var6 = var8;
         }
      }

      if (var6 != null) {
         float var34 = 840.0F;
         float var35 = Math.min(var6.x0, this.dw - 64.0F - var34);
         float var9 = 34.0F;
         float var10 = var34 - var9 * 2.0F;
         float var11 = this.high(20.0F) + 13.0F;
         float var12 = this.high(29.0F);
         float var13 = 26.0F + var12 + 14.0F;
         List<SvoMenuData.News> var14 = SvoMenuData.news;
         float var15 = 88.0F;
         float var16 = this.dh - 96.0F - 150.0F;
         int var17 = 0;
         ArrayList<List<String>> var18 = new ArrayList<>();

         for (SvoMenuData.News var20 : var14) {
            List var21 = var20.text.isBlank() ? List.of() : FLPVFont.getCase(8.0F * this.cell(20.0F)).wrap(var20.text, var10 * this.k);
            if (var21.size() > 4) {
               var21 = var21.subList(0, 4);
            }

            float var22 = var13 + var21.size() * var11 + 12.0F;
            if (var15 + var22 > var16) {
               break;
            }

            var15 += var22;
            var18.add(var21);
            var17++;
         }

         float var36 = this.dh - 96.0F - 14.0F + 26.0F * (1.0F - var5);
         float var37 = var36 - var15;
         this.spots.add(new SvoHomeScreen.Spot(15, var35, var37, var35 + var34, var36, null));
         this.box(var1, var35, var37, var35 + var34, var36, fade(-12963544, var5));
         this.inner(var1, var35, var37, var35 + var34, var36, fade(-233960438, var5));
         this.text(var1, "НОВОСТИ", var35 + var9, var37 + 30.0F, 29.0F, var10, fade(-990520, var5), true);
         float var38 = this.width("ЗАКРЫТЬ", 20.0F);
         SvoHomeScreen.Spot var39 = new SvoHomeScreen.Spot(
            6, var35 + var34 - var9 - var38 - 12.0F, var37 + 16.0F, var35 + var34 - var9 + 12.0F, var37 + 58.0F, () -> this.news = false
         );
         if (this.news) {
            this.spots.add(var39);
         }

         this.text(
            var1,
            "ЗАКРЫТЬ",
            var35 + var34 - var9 - var38,
            var37 + 30.0F + (var12 - this.high(20.0F)) / 2.0F,
            20.0F,
            var10,
            fade(mix(-6056318, -1, this.ease(6, this.news && var39.over(var2, var3), var4)), var5),
            true
         );
         float var23 = var37 + 78.0F;

         for (int var24 = 0; var24 < var17; var24++) {
            SvoMenuData.News var25 = (SvoMenuData.News)var14.get(var24);
            float var26 = var13 + ((List)var18.get(var24)).size() * var11 + 12.0F;
            this.box(var1, var35 + var9, var23, var35 + var34 - var9, var23 + 1.0F, fade(-13423838, var5));
            boolean var27 = var25.url != null && !var25.url.isBlank();
            SvoHomeScreen.Spot var28 = new SvoHomeScreen.Spot(
               7 + var24, var35 + 12.0F, var23, var35 + var34 - 12.0F, var23 + var26, var27 ? () -> this.link(var25.url) : null
            );
            float var29 = 0.0F;
            if (var27 && this.news) {
               this.spots.add(var28);
               var29 = this.ease(7 + var24, var28.over(var2, var3), var4);
            }

            float var30 = var25.date.isBlank() ? 0.0F : this.width(var25.date, 20.0F);
            this.text(var1, var25.title, var35 + var9, var23 + 26.0F, 29.0F, var10 - var30 - 24.0F, fade(mix(-990520, -1, var29), var5), true);
            if (var30 > 0.0F) {
               this.text(
                  var1, var25.date, var35 + var34 - var9 - var30, var23 + 26.0F + (var12 - this.high(20.0F)) / 2.0F, 20.0F, 200.0F, fade(-6056318, var5), true
               );
            }

            float var31 = var23 + var13;

            for (String var33 : var18.get(var24)) {
               this.text(var1, var33, var35 + var9, var31, 20.0F, var10 + 20.0F, fade(-6056318, var5), true);
               var31 += var11;
            }

            var23 += var26;
         }
      }
   }

   private float ease(int var1, boolean var2, float var3) {
      this.hover[var1] = this.hover[var1] + ((var2 ? 1.0F : 0.0F) - this.hover[var1]) * (1.0F - (float)Math.exp(-var3 * 16.0F));
      return this.hover[var1];
   }

   private int cell(float var1) {
      return Math.max(this.k >= 0.42F ? 2 : 1, Math.round(var1 * this.k / 10.0F));
   }

   private float high(float var1) {
      return 7.0F * this.cell(var1) / this.k;
   }

   private float width(String var1, float var2) {
      return MineText.width(var1, 10.0F * this.cell(var2), 1.0F) / this.k;
   }

   private void text(GuiGraphics var1, String var2, float var3, float var4, float var5, float var6, int var7, boolean var8) {
      if (var7 >>> 24 >= 8 && var2 != null && !var2.isEmpty()) {
         float var9 = 10.0F * this.cell(var5);
         MineText.draw(var1, MineText.fit(var2, var9, 1.0F, var6 * this.k), var3 * this.k, var4 * this.k, var9, 1.0F, var7, var8);
      }
   }

   private void box(GuiGraphics var1, float var2, float var3, float var4, float var5, int var6) {
      if (var6 >>> 24 != 0) {
         int var7 = Math.round(var2 * this.k);
         int var8 = Math.round(var3 * this.k);
         var1.fill(var7, var8, Math.max(var7 + 1, Math.round(var4 * this.k)), Math.max(var8 + 1, Math.round(var5 * this.k)), var6);
      }
   }

   private void inner(GuiGraphics var1, float var2, float var3, float var4, float var5, int var6) {
      var1.fill(Math.round(var2 * this.k) + 1, Math.round(var3 * this.k) + 1, Math.round(var4 * this.k) - 1, Math.round(var5 * this.k) - 1, var6);
   }

   private void quad(GuiGraphics var1, float var2, float var3, float var4, float var5, int var6, int var7, int var8, int var9) {
      Matrix4f var10 = var1.pose().last().pose();
      VertexConsumer var11 = var1.bufferSource().getBuffer(RenderType.gui());
      var11.vertex(var10, var2 * this.k, var3 * this.k, 0.0F).color(var6).endVertex();
      var11.vertex(var10, var2 * this.k, var5 * this.k, 0.0F).color(var8).endVertex();
      var11.vertex(var10, var4 * this.k, var5 * this.k, 0.0F).color(var9).endVertex();
      var11.vertex(var10, var4 * this.k, var3 * this.k, 0.0F).color(var7).endVertex();
      var1.flush();
   }

   private void side(GuiGraphics var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      this.quad(var1, var2, var3, var4, var5, var6, var7, var6, var7);
   }

   private void down(GuiGraphics var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      this.quad(var1, var2, var3, var4, var5, var7, var6, var7, var7);
   }

   private void halo(GuiGraphics var1, float var2, float var3, float var4, float var5, float var6, int var7) {
      if (var7 >>> 24 >= 3) {
         int var9 = var7 & 16777215;
         this.quad(var1, var2, var3 - var6, var4, var3, var9, var9, var7, var7);
         this.quad(var1, var2, var5, var4, var5 + var6, var7, var7, var9, var9);
         this.quad(var1, var2 - var6, var3, var2, var5, var9, var7, var9, var7);
         this.quad(var1, var4, var3, var4 + var6, var5, var7, var9, var7, var9);
         this.quad(var1, var2 - var6, var3 - var6, var2, var3, var9, var9, var9, var7);
         this.quad(var1, var4, var3 - var6, var4 + var6, var3, var9, var9, var7, var9);
         this.quad(var1, var2 - var6, var5, var2, var5 + var6, var9, var7, var9, var9);
         this.quad(var1, var4, var5, var4 + var6, var5 + var6, var7, var9, var9, var9);
      }
   }

   private static int fade(int var0, float var1) {
      return Math.round((var0 >>> 24) * Mth.clamp(var1, 0.0F, 1.0F)) << 24 | var0 & 16777215;
   }

   private static int mix(int var0, int var1, float var2) {
      int var3 = 0;

      for (byte var4 = 0; var4 < 32; var4 += 8) {
         int var5 = var0 >>> var4 & 0xFF;
         int var6 = var1 >>> var4 & 0xFF;
         var3 |= Math.round(var5 + (var6 - var5) * Mth.clamp(var2, 0.0F, 1.0F)) << var4;
      }

      return var3;
   }

   private record Spot(int id, float x0, float y0, float x1, float y1, Runnable action) {
      boolean over(float var1, float var2) {
         return var1 >= this.x0 && var1 < this.x1 && var2 >= this.y0 && var2 < this.y1;
      }
   }
}
