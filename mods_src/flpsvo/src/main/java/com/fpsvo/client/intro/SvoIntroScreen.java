package com.fpsvo.client.intro;

import com.flpv.FLPVSoundEvents;
import com.flpv.client.SoftTex;
import com.flpv.client.WakeUp;
import com.flpv.client.ui.FLPVFont;
import com.flpv.client.ui.FLPVRankIcons;
import com.flpv.client.ui.UiFont;
import com.flpv.data.FLPVTeam;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public final class SvoIntroScreen extends Screen {
   static final int PAGES = 6;
   private static final int GOLD = -2307672;
   private static final int AMBER = -1457542;
   private static final int CREAM = -857381;
   private static final int TEXT = -3160652;
   private static final int DIM = -6845318;
   private static final int DARK = -15462132;
   private static final int SHADE = 657414;
   private static final String GUI = "textures/gui/";
   private static final ResourceLocation GLOW = flpv("team/scene/glow.png");
   private static final ResourceLocation BLAST = flpv("team/scene/blast.png");
   private static final ResourceLocation COIN = flpv("kpk_app/fp_coin.png");
   private static final float TURN = 1.0F;
   private static final float OUT = 0.45F;
   private static final float X = 112.0F;
   private static final float WIDE = 690.0F;
   private static final float ROUTE_Y = 962.0F;
   private static final SvoIntroScreen.Page[] TEXTS = new SvoIntroScreen.Page[]{
      new SvoIntroScreen.Page(
         "СТАРТ",
         "Пройди путь новичка",
         new SvoIntroScreen.Fact("ЗАЧЕМ", "Задания учат игре и готовят к войне"),
         new SvoIntroScreen.Fact("ЧТО ДЕЛАТЬ", "Задание и объяснение к нему всегда слева сверху на экране"),
         new SvoIntroScreen.Fact("КУДА ИДТИ", "За меткой: она стоит на месте задания")
      ),
      new SvoIntroScreen.Page(
         "ЗВАНИЯ",
         "Повышайся по званию",
         new SvoIntroScreen.Fact("ЗАРПЛАТА", "Выше звание, больше зарплата"),
         new SvoIntroScreen.Fact("ПОЛОЖЕНИЕ", "Звание поднимает твоё положение"),
         new SvoIntroScreen.Fact("ЛИЧНЫЙ АНГАР", "Открывает покупку техники и смену её вида")
      ),
      new SvoIntroScreen.Page(
         "ВОЙНА И ФАРМ",
         "Война и фарм",
         new SvoIntroScreen.Fact("ЗАРАБОТАЙ", "Дальнобой, лесорубка, станки, шахта, наркота, грузы, поставки"),
         new SvoIntroScreen.Fact("ВООРУЖИСЬ", "На эти деньги закупай вооружение"),
         new SvoIntroScreen.Fact("ВОЮЙ", "В этом и есть игра: фарм ради войны")
      ),
      new SvoIntroScreen.Page(
         "ЗАРАБОТКИ",
         "Заработки",
         new SvoIntroScreen.Fact("ЛЕСОРУБ, СТАНКИ, РУДА", "У каждого своё место на карте"),
         new SvoIntroScreen.Fact("ДАЛЬНОБОЙ И ГРУЗЫ", "Нужен грузовик"),
         new SvoIntroScreen.Fact("НАРКОЛАБА", "Нужен свой участок и предметы от тайного торговца"),
         new SvoIntroScreen.Fact("КАК НАЙТИ", "Планшет, приложение «Карта»: выбери заработок и езжай по GPS")
      ),
      new SvoIntroScreen.Page(
         "ПОМОЩЬ",
         "Удачной игры!",
         new SvoIntroScreen.Fact("FAQ", "Приложение в планшете с ответами на вопросы"),
         new SvoIntroScreen.Fact("[Y]РЕПОРТ", "Пункт в радиальном меню: напиши администрации")
      ),
      new SvoIntroScreen.Page(
         "МАРКЕТ",
         "Маркет и боевой пропуск",
         new SvoIntroScreen.Fact("FP-КОИНЫ", "За них в «Маркете» планшета берут кейсы со скинами, маски и нашивки"),
         new SvoIntroScreen.Fact("БЕСПЛАТНЫЙ ПРОПУСК", "Есть у всех: качай его заданиями дня, захватами и грузами"),
         new SvoIntroScreen.Fact("ПЛАТНЫЙ, 350 FP", "На 2 вайпа, вторая награда на каждом уровне")
      )
   };
   private static long clockStart = Util.getMillis();
   private static boolean showing;
   private static final int MAIN = 0;
   private static final int PLAIN = 1;
   private static final int LINK = 2;
   private static final int POINT = 3;
   private final Runnable after;
   private final FLPVTeam side;
   private IntroPictures.Picture[] pictures;
   private final List<SvoIntroScreen.Btn> buttons = new ArrayList<>();
   private int page;
   private int old = -1;
   private int dir = 1;
   private long openedAt;
   private long changedAt;
   private long leavingAt;
   private long lastFrame;
   private float t;
   private float dt;
   private float mouseX;
   private float mouseY;
   private float mark;
   private SvoIntroScreen.Btn hovered;
   private SvoIntroScreen.WindBed wind;
   private float s = 1.0F;
   private float wide = 1920.0F;
   private Matrix4f pose;
   private float nextShell;
   private float shellAt = -99.0F;
   private float jolt;
   private float flash;
   private int shell;
   private boolean heard = true;
   private float nextCrackle;
   private float left;
   private float topY;
   private float zoom;
   private float shiftX;
   private float shiftY;
   private static final float[][] FALLS = new float[][]{{640.0F, 668.0F, 0.8F}, {500.0F, 662.0F, 0.58F}, {745.0F, 665.0F, 0.66F}};
   private static final int[] RANKS = new int[]{1, 2, 3, 5, 7, 8};
   private static final String[] RANK_NAMES = new String[]{"РЯДОВОЙ", "КАПРАЛ", "СЕРЖАНТ", "ЛЕЙТЕНАНТ", "КАПИТАН", "МАЙОР"};

   public static float clock() {
      return (float)(Util.getMillis() - clockStart) / 1000.0F;
   }

   public static boolean showing() {
      return showing;
   }

   public SvoIntroScreen(FLPVTeam var1, Runnable var2) {
      super(Component.literal("ПУТЬ НОВИЧКА"));
      this.after = var2;
      this.side = var1 == FLPVTeam.BLUE ? FLPVTeam.BLUE : FLPVTeam.RED;
   }

   private static ResourceLocation flpv(String var0) {
      return new ResourceLocation("flpv", "textures/gui/" + var0);
   }

   public FLPVTeam side() {
      return this.side;
   }

   public int page() {
      return this.page;
   }

   public void show(int var1) {
      this.go(var1);
   }

   public String describe() {
      StringBuilder var1 = new StringBuilder("side " + this.side + " page " + (this.page + 1) + " pictures");
      if (this.pictures != null) {
         for (IntroPictures.Picture var5 : this.pictures) {
            var1.append(var5.ready() ? " +" : " -");
         }
      }

      return var1.toString();
   }

   protected void init() {
      if (this.pictures == null) {
         this.pictures = IntroPictures.of(this.side == FLPVTeam.BLUE);
         this.openedAt = this.changedAt = clockStart = Util.getMillis();
         this.nextShell = 1.4F;
         this.around();
         this.whoosh(true, 0.85F);
         this.wind = new SvoIntroScreen.WindBed();
         this.minecraft.getSoundManager().play(this.wind);
      }

      showing = true;
      this.s = this.height / 1080.0F;
      this.wide = this.width / this.s;
      this.layout();
   }

   private void around() {
      for (int var1 = 0; var1 < this.pictures.length; var1++) {
         if (Math.abs(var1 - this.page) > 1 && var1 != this.old) {
            this.pictures[var1].drop();
         } else {
            this.pictures[var1].want();
         }
      }
   }

   private void layout() {
      List<SvoIntroScreen.Btn> var1 = List.copyOf(this.buttons);
      this.buttons.clear();
      boolean var2 = this.page == 5;
      float var3 = 930.0F;
      float var4 = this.wide - 112.0F;
      this.buttons.add(new SvoIntroScreen.Btn(var4 - 250.0F, var3, 250.0F, 64.0F, var2 ? "В БОЙ" : "ДАЛЕЕ", 0, this::forward));
      if (this.page > 0) {
         this.buttons.add(new SvoIntroScreen.Btn(var4 - 250.0F - 16.0F - 170.0F, var3, 170.0F, 64.0F, "НАЗАД", 1, () -> this.go(this.page - 1)));
      }

      this.buttons.add(new SvoIntroScreen.Btn(var4 - 262.0F, 52.0F, 262.0F, 52.0F, "ПРОПУСТИТЬ", 2, this::leave));

      for (int var5 = 0; var5 < 6; var5++) {
         int var6 = var5;
         this.buttons.add(new SvoIntroScreen.Btn(this.pointX(var5) - 62.0F, 928.0F, 124.0F, 84.0F, TEXTS[var5].point, 3, () -> this.go(var6)));
      }

      for (SvoIntroScreen.Btn var10 : this.buttons) {
         for (SvoIntroScreen.Btn var8 : var1) {
            if (var8.kind == var10.kind && var8.x == var10.x) {
               var10.hover = var8.hover;
            }
         }
      }
   }

   private float pointX(int var1) {
      float var2 = Math.max(672.0F, Math.min(this.wide - 112.0F - 250.0F - 16.0F - 170.0F - 130.0F, 1122.0F));
      return 138.0F + (var2 - 112.0F - 26.0F) * var1 / 5.0F;
   }

   private void forward() {
      if (this.page == 5) {
         this.leave();
      } else {
         this.go(this.page + 1);
      }
   }

   private void go(int var1) {
      if (this.pictures != null && var1 >= 0 && var1 < 6 && var1 != this.page && this.leavingAt == 0L) {
         this.dir = var1 > this.page ? 1 : -1;
         this.old = this.page;
         this.page = var1;
         this.changedAt = Util.getMillis();
         this.nextShell = Math.min(this.nextShell, this.t + 1.2F);
         this.around();
         this.whoosh(this.dir > 0, 1.0F);
         this.layout();
      }
   }

   private void leave() {
      if (this.leavingAt == 0L) {
         this.leavingAt = Util.getMillis();
         SvoIntro.markSeen();
         if (this.page == 5) {
            this.play(new ResourceLocation("flpv", "walkietalkie_on"), 1.0F, 0.7F);
         } else {
            this.whoosh(false, 0.9F);
         }

         if (this.wind != null) {
            this.wind.fadeOut();
         }
      }
   }

   public void tick() {
      if (this.leavingAt != 0L && !((float)(Util.getMillis() - this.leavingAt) < 450.0F)) {
         this.minecraft.setScreen(null);
         if (this.after != null) {
            this.after.run();
         }
      }
   }

   public void removed() {
      showing = false;
      if (this.wind != null) {
         this.wind.fadeOut();
      }

      this.wind = null;
      if (this.pictures != null) {
         for (IntroPictures.Picture var4 : this.pictures) {
            var4.drop();
         }
      }

      this.pictures = null;
   }

   public boolean isPauseScreen() {
      return false;
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (var1 == 256) {
         this.leave();
         return true;
      } else if (var1 == 262 || var1 == 68 || var1 == 257 || var1 == 32 || var1 == 335) {
         this.click();
         this.forward();
         return true;
      } else if (var1 != 263 && var1 != 65) {
         return super.keyPressed(var1, var2, var3);
      } else {
         this.click();
         this.go(this.page - 1);
         return true;
      }
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (var5 == 0) {
         for (SvoIntroScreen.Btn var7 : List.copyOf(this.buttons)) {
            if (var7.over(var1 / this.s, var3 / this.s)) {
               this.click();
               var7.action.run();
               return true;
            }
         }
      }

      return super.mouseClicked(var1, var3, var5);
   }

   public boolean mouseScrolled(double var1, double var3, double var5) {
      if (Util.getMillis() - this.changedAt > 350L) {
         this.go(this.page + (var5 < 0.0 ? 1 : -1));
      }

      return true;
   }

   private void click() {
      this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.25F, 0.35F));
   }

   private void whoosh(boolean var1, float var2) {
      this.minecraft
         .getSoundManager()
         .play(SimpleSoundInstance.forUI(var1 ? SoundEvents.UI_TOAST_IN : SoundEvents.UI_TOAST_OUT, var2 * (var1 ? 1.08F : 0.96F), 0.55F));
   }

   private void play(ResourceLocation var1, float var2, float var3) {
      this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(var1), var2, var3));
   }

   private static float ease(float var0) {
      return WakeUp.ease(var0);
   }

   private static float settle(float var0) {
      var0 = 1.0F - Mth.clamp(var0, 0.0F, 1.0F);
      return 1.0F - var0 * var0 * var0 * var0;
   }

   private float near(float var1, float var2, float var3) {
      return var1 + (var2 - var1) * (1.0F - (float)Math.exp(-var3 * this.dt));
   }

   private static float rnd(int var0, int var1) {
      float var2 = (float)Math.sin(var0 * 12.9898F + var1 * 78.233F) * 43758.547F;
      return var2 - (float)Math.floor(var2);
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      long var5 = Util.getMillis();
      this.t = clock();
      this.dt = this.lastFrame == 0L ? 0.0F : Math.min(0.1F, (float)(var5 - this.lastFrame) / 1000.0F);
      this.lastFrame = var5;
      if (var5 - this.openedAt < 320L) {
         var1.fill(0, 0, this.width, this.height, Math.round(255.0F * ease((float)(var5 - this.openedAt) / 300.0F)) << 24 | 657414);
      } else {
         float var7 = ease((float)(var5 - this.openedAt - 320L) / 800.0F);
         float var8 = this.leavingAt == 0L ? 0.0F : ease((float)(var5 - this.leavingAt) / 450.0F);
         float var9 = 1.0F - var8;
         this.mouseX = this.near(this.mouseX, Mth.clamp((float)var2 / this.width * 2.0F - 1.0F, -1.0F, 1.0F), 5.0F);
         this.mouseY = this.near(this.mouseY, Mth.clamp((float)var3 / this.height * 2.0F - 1.0F, -1.0F, 1.0F), 5.0F);
         this.mark = this.near(this.mark, this.page, 5.5F);
         float var10 = this.old < 0 ? 1.0F : Mth.clamp((float)(var5 - this.changedAt) / 1000.0F / 1.0F, 0.0F, 1.0F);
         var1.flush();
         var1.pose().pushPose();
         var1.pose().scale(this.s, this.s, 1.0F);
         this.pose = var1.pose().last().pose();
         if (var8 <= 0.0F) {
            var1.fill(0, 0, Math.round(this.wide) + 1, 1081, -16119802);
         }

         var1.flush();
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         this.shells();
         if (var10 < 1.0F && this.pictures != null && this.old >= 0 && this.old < this.pictures.length) {
            this.picture(this.old, 1.0F, 0.0F, 1.0F + 0.05F * ease(var10), var9);
         }

         if (this.pictures != null && this.page < this.pictures.length) {
            this.picture(this.page, var10 < 1.0F ? ease(var10 * 1.5F) : 1.0F, this.dir * (1.0F - settle(var10)), 1.0F + 0.07F * (1.0F - settle(var10)), var9);
         }

         if (var10 >= 1.0F && this.old >= 0) {
            this.old = -1;
            this.around();
         }

         this.shades(var1, var9);
         UiFont.enterCaps();

         try {
            if (var10 < 0.32F && this.old >= 0) {
               this.words(var1, this.old, 1.0F, 1.0F - ease(var10 / 0.32F), -this.dir * 46.0F * var10 / 0.32F, var9);
            }

            float var11 = (float)(var5 - this.changedAt) / 1000.0F
               - (this.old < 0 && var5 - this.openedAt < 4000L && this.changedAt == this.openedAt ? 0.85F : 0.22F);
            this.words(var1, this.page, var11, 1.0F, 0.0F, var9 * var7);
            this.top(var1, var9 * var7);
            this.route(var9 * var7);
            SvoIntroScreen.Btn var12 = null;

            for (SvoIntroScreen.Btn var14 : this.buttons) {
               boolean var15 = this.leavingAt == 0L && var14.over(var2 / this.s, var3 / this.s);
               if (var15) {
                  var12 = var14;
               }

               var14.hover = this.near(var14.hover, var15 ? 1.0F : 0.0F, 13.0F);
               this.button(var1, var14, var9 * var7);
            }

            if (var12 != null && (this.hovered == null || !var12.label.equals(this.hovered.label))) {
               this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 2.0F, 0.08F));
            }

            this.hovered = var12;
         } finally {
            UiFont.exitCaps();
         }

         var1.flush();
         if (var7 < 1.0F) {
            var1.fill(0, 0, Math.round(this.wide) + 1, 1081, Math.round(255.0F * (1.0F - var7)) << 24 | 657414);
         }

         var1.pose().popPose();
      }
   }

   private void place(float var1, float var2, float var3) {
      float var4 = Math.max(1.0F, this.wide / 1920.0F);
      this.zoom = var4 * var2 * (1.03F + 0.014F * (float)Math.sin(this.t * 0.13F));
      float var5 = this.wide - 1920.0F * var4;
      float var6 = 1240.0F;
      float var7 = 600.0F;
      this.left = var5 + var6 * var4 - var6 * this.zoom;
      this.topY = (1080.0F - 1080.0F * var4) / 2.0F + var7 * var4 - var7 * this.zoom;
      this.shiftX = -this.mouseX * 9.0F * var3 + var1 * 34.0F * var3 + this.jolt * (float)Math.sin(this.t * 71.0F);
      this.shiftY = -this.mouseY * 5.0F * var3 + this.jolt * (float)Math.cos(this.t * 83.0F);
   }

   private float px(float var1) {
      return this.left + var1 * this.zoom + this.shiftX;
   }

   private float py(float var1) {
      return this.topY + var1 * this.zoom + this.shiftY;
   }

   private void picture(int var1, float var2, float var3, float var4, float var5) {
      IntroPictures.Picture var6 = this.pictures[var1];
      if (var6.ready()) {
         var2 *= var5 * ease((float)(Util.getMillis() - var6.readyAt) / 450.0F);
         if (!(var2 <= 0.004F)) {
            this.place(var3, var4 * (1.0F + 0.05F * (1.0F - var5)), 1.0F);
            normal();
            this.quad(var6.back, this.px(0.0F), this.py(0.0F), this.px(1920.0F), this.py(1080.0F), 0.0F, 0.0F, 1.0F, 1.0F, 16777215, var2, var2);
            this.behind(var1, var6, var2);
            this.place(var3 * 1.9F, var4 * (1.0F + 0.05F * (1.0F - var5)) * 1.003F, 1.9F);
            normal();
            float var7 = 1.6F * (float)Math.sin(this.t * 1.5F);
            this.quad(
               var6.front,
               this.px(var6.men[0]),
               this.py(var6.men[1]) + var7,
               this.px(var6.men[2]),
               this.py(var6.men[3]),
               0.0F,
               0.0F,
               1.0F,
               1.0F,
               16777215,
               var2,
               var2
            );
            this.before(var1, var6, var2);
            normal();
         }
      }
   }

   private void behind(int var1, IntroPictures.Picture var2, float var3) {
      if (var1 == 0) {
         this.mark(var2.marks.get("way"), var3);
      }

      if (var1 == 2) {
         float[] var4 = FALLS[this.shell % FALLS.length];
         float var5 = this.t - this.shellAt;
         float var6 = var4[2];
         float var7 = 4.6F;
         if (var5 >= 0.0F && var5 < var7) {
            float var8 = 240.0F * var6;
            float var9 = 288.0F * var6;
            float var10 = this.px(var4[0]);
            float var11 = this.py(var4[1]);
            float var12 = var10 - var8 / 2.0F;
            float var13 = var11 - var9 + 14.0F * var6;
            float var14 = Mth.clamp((float)Math.sqrt(var5 / var7) * 48.0F - 0.6F, 0.0F, 47.0F);
            this.burst((int)var14, var12, var13, var8, var9, var3);
            if (var14 < 47.0F) {
               this.burst((int)var14 + 1, var12, var13, var8, var9, var3 * (var14 - (int)var14));
            }

            additive();
            float var15 = 560.0F * var6;
            float var16 = (float)Math.exp(-var5 * 5.0F);
            this.quad(
               GLOW,
               var10 - var15,
               var11 - var15 * 0.95F,
               var10 + var15,
               var11 + var15 * 0.65F,
               0.0F,
               0.0F,
               1.0F,
               1.0F,
               16764037,
               0.75F * var16 * var3,
               0.75F * var16 * var3
            );
            normal();
         }
      }
   }

   private void burst(int var1, float var2, float var3, float var4, float var5, float var6) {
      float var7 = var1 % 8 / 8.0F;
      float var8 = var1 / 8 / 6.0F;
      float var9 = 8.0E-4F;
      boolean var10 = this.shell % 2 == 1;
      this.quad(
         BLAST,
         var2,
         var3,
         var2 + var4,
         var3 + var5,
         var10 ? var7 + 0.125F - var9 : var7 + var9,
         var8 + var9,
         var10 ? var7 + var9 : var7 + 0.125F - var9,
         var8 + 0.16666667F - var9,
         15782580,
         var6 * 0.94F,
         var6 * 0.94F
      );
   }

   private void before(int var1, IntroPictures.Picture var2, float var3) {
      switch (var1) {
         case 0:
            this.snow(70, 0.8F, var3);
            break;
         case 1:
            this.snow(46, 0.6F, var3);
            this.rank(var2.marks.get("man"), var3);
            break;
         case 2:
            additive();
            if (this.flash > 0.02F) {
               this.quad(
                  GLOW, -300.0F, -200.0F, this.wide + 300.0F, 1300.0F, 0.0F, 0.0F, 1.0F, 1.0F, 16756838, 0.16F * this.flash * var3, 0.16F * this.flash * var3
               );
            }

            this.sparks(60, 1.0F, null, var3);
            break;
         case 3:
            this.snow(80, 1.0F, var3);
            this.chip(var2.marks.get("wood"), "ЛЕСОРУБ", 0, var3);
            this.chip(var2.marks.get("load"), "ГРУЗЫ", 1, var3);
            this.chip(var2.marks.get("truck"), "ДАЛЬНОБОЙ", 2, var3);
            this.money(var2.marks.get("load"), var3);
            break;
         case 4:
            float[] var4 = var2.marks.get("fire");
            float[] var5 = var2.marks.get("lamp");
            additive();
            float var6 = 0.5F
               + 0.2F * (float)Math.sin(this.t * 9.1F)
               + 0.16F * (float)Math.sin(this.t * 14.7F + 1.3F)
               + 0.14F * (float)Math.sin(this.t * 23.0F + 0.4F);
            if (var4 != null) {
               this.quad(
                  GLOW,
                  this.px(var4[0]) - 620.0F,
                  this.py(var4[1]) - 520.0F,
                  this.px(var4[0]) + 620.0F,
                  this.py(var4[1]) + 420.0F,
                  0.0F,
                  0.0F,
                  1.0F,
                  1.0F,
                  16747060,
                  0.2F * var6 * var3,
                  0.2F * var6 * var3
               );
               this.quad(
                  GLOW,
                  this.px(var4[0]) - 190.0F,
                  this.py(var4[1]) - 210.0F,
                  this.px(var4[0]) + 190.0F,
                  this.py(var4[1]) + 150.0F,
                  0.0F,
                  0.0F,
                  1.0F,
                  1.0F,
                  16760944,
                  0.42F * var6 * var3,
                  0.42F * var6 * var3
               );
               this.sparks(34, 1.0F, var4, var3);
            }

            if (var5 != null) {
               this.quad(
                  GLOW,
                  this.px(var5[0]) - 210.0F,
                  this.py(var5[1]) - 190.0F,
                  this.px(var5[0]) + 210.0F,
                  this.py(var5[1]) + 190.0F,
                  0.0F,
                  0.0F,
                  1.0F,
                  1.0F,
                  16761466,
                  (0.16F + 0.03F * (float)Math.sin(this.t * 2.3F)) * var3,
                  0.16F * var3
               );
            }

            if (this.t > this.nextCrackle && this.page == 4) {
               this.nextCrackle = this.t + 0.7F + 1.5F * rnd((int)(this.t * 10.0F), 7);
               this.play(new ResourceLocation("minecraft", "block.campfire.crackle"), 0.9F + 0.2F * rnd((int)(this.t * 10.0F), 9), 0.55F);
            }
            break;
         default:
            additive();
            this.dust(var3);
            this.chip(var2.marks.get("man"), this.side == FLPVTeam.BLUE ? "СКИН «РУБИН»" : "СКИН «НЕОНОВЫЙ КОНТУР»", 0, var3);
      }
   }

   private void shells() {
      if (this.page != 2) {
         this.jolt = this.flash = 0.0F;
      } else {
         if (this.t > this.nextShell) {
            this.shellAt = this.t;
            this.shell++;
            this.heard = false;
            this.nextShell = this.t + 4.9F + 2.6F * rnd(this.shell, 45);
         }

         float var1 = this.t - this.shellAt;
         float var2 = 0.35F;
         this.flash = (float)Math.exp(-Math.max(0.0F, var1) * 4.0F);
         this.jolt = var1 < var2 ? 0.0F : 3.4F * (float)Math.exp(-(var1 - var2) * 4.6F);
         if (!this.heard && var1 >= var2) {
            this.heard = true;
            this.minecraft
               .getSoundManager()
               .play(SimpleSoundInstance.forUI((SoundEvent)FLPVSoundEvents.AIRSTRIKE_BOOM_DISTANT.get(), 0.9F + 0.2F * rnd(this.shell, 46), 0.34F));
         }
      }
   }

   private void mark(float[] var1, float var2) {
      if (var1 != null) {
         float var3 = this.px(var1[0] + 52.0F);
         float var4 = this.py(var1[1]) - 46.0F + 5.0F * (float)Math.sin(this.t * 2.0F);
         float var5 = this.t % 1.8F / 1.8F;
         additive();
         this.quad(GLOW, var3 - 120.0F, var4 - 120.0F, var3 + 120.0F, var4 + 120.0F, 0.0F, 0.0F, 1.0F, 1.0F, 16763000, 0.42F * var2, 0.42F * var2);
         normal();

         for (int var6 = 0; var6 < 9; var6++) {
            this.solid(var3 - 1.5F, var4 + 34.0F + var6 * 13.0F, var3 + 1.5F, var4 + 41.0F + var6 * 13.0F, fade(-2307672, var2 * (0.75F - var6 * 0.08F)));
         }

         this.ring(var3, var4, 22.0F + 34.0F * var5, 3.0F, fade(-2307672, var2 * (1.0F - var5) * 0.8F));
         this.diamond(var3, var4, 22.0F, fade(-15462132, var2 * 0.85F));
         this.ring(var3, var4, 22.0F, 4.0F, fade(-2307672, var2));
         this.diamond(var3, var4, 8.0F, fade(-2307672, var2));
         this.label("120 М", var3, var4 - 52.0F, 22.0F, -857381, var2);
      }
   }

   private void rank(float[] var1, float var2) {
      if (var1 != null) {
         float var3 = Math.max(0.0F, this.t - Math.max(0.0F, (float)(this.changedAt - clockStart) / 1000.0F) - 0.9F) / 1.7F;
         float var4 = var3 % 1.0F;
         float var5 = settle(var4 / 0.24F);
         float var6 = this.px(var1[0]);
         float var7 = this.py(var1[1]) - 82.0F;
         float var8 = 104.0F * (1.0F + 0.45F * (1.0F - var5));
         int var9 = (int)var3 % RANKS.length;
         additive();
         float var10 = 0.24F + 0.55F * (1.0F - var5);
         this.quad(GLOW, var6 - 170.0F, var7 - 160.0F, var6 + 170.0F, var7 + 160.0F, 0.0F, 0.0F, 1.0F, 1.0F, 16763000, var10 * var2, var10 * var2);
         normal();
         float var11 = var4 > 0.9F ? (1.0F - var4) / 0.1F : 1.0F;
         this.quad(
            FLPVRankIcons.forRankIndex(RANKS[var9]),
            var6 - var8 / 2.0F,
            var7 - var8 / 2.0F,
            var6 + var8 / 2.0F,
            var7 + var8 / 2.0F,
            0.0F,
            0.0F,
            1.0F,
            1.0F,
            16777215,
            var2 * Math.min(var5, var11),
            var2 * Math.min(var5, var11)
         );
         this.label(RANK_NAMES[var9], var6, var7 - 84.0F, 26.0F, -2307672, var2 * Math.min(var5, var11));

         for (int var12 = 0; var12 < RANKS.length; var12++) {
            this.solid(
               var6 - 73.0F + var12 * 25.0F,
               var7 - 118.0F,
               var6 - 53.0F + var12 * 25.0F,
               var7 - 113.0F,
               fade(var12 <= var9 ? -2307672 : -6845318, var2 * (var12 <= var9 ? 1.0F : 0.5F))
            );
         }
      }
   }

   private void chip(float[] var1, String var2, int var3, float var4) {
      if (var1 != null) {
         float var5 = settle((this.t - (float)(this.changedAt - clockStart) / 1000.0F - 0.6F - 0.14F * var3) / 0.6F);
         float var6 = this.px(var1[0]);
         float var7 = this.py(var1[1]) - 26.0F - 24.0F * (1.0F - var5);
         var4 *= var5;
         if (!(var4 < 0.02F)) {
            UiFont.enterCaps();
            float var8 = FLPVFont.get(22.0F).width(var2) / 2.0F + 18.0F;
            UiFont.exitCaps();
            this.solid(var6 - var8, var7 - 40.0F, var6 + var8, var7, fade(-435418617, var4));
            this.solid(var6 - var8, var7 - 3.0F, var6 + var8, var7, fade(-2307672, var4));
            this.diamond(var6, var7 + 12.0F, 5.0F, fade(-2307672, var4));
            this.label(var2, var6, var7 - 21.0F, 22.0F, -857381, var4);
         }
      }
   }

   private void money(float[] var1, float var2) {
      if (var1 != null) {
         float var3 = this.t % 3.2F / 1.9F;
         if (!(var3 > 1.0F)) {
            float var4 = Math.min(1.0F, var3 / 0.15F) * Math.min(1.0F, (1.0F - var3) / 0.35F);
            this.label("+500 $", this.px(var1[0]) + 118.0F, this.py(var1[1]) + 30.0F - 92.0F * settle(var3), 40.0F, -6561654, var2 * var4);
         }
      }
   }

   private void label(String var1, float var2, float var3, float var4, int var5, float var6) {
      if (!(var6 < 0.03F)) {
         UiFont.enterCaps();
         FLPVFont var7 = FLPVFont.get(var4);
         PoseStack var8 = new PoseStack();
         var8.last().pose().set(this.pose);
         var7.draw(var8, var1, var2 - var7.width(var1) / 2.0F + 1.5F, var3 - var7.getLineHeight() / 2.0F + 2.0F, fade(-1342177280, var6));
         var7.draw(var8, var1, var2 - var7.width(var1) / 2.0F, var3 - var7.getLineHeight() / 2.0F, fade(var5, var6));
         UiFont.exitCaps();
      }
   }

   private void snow(int var1, float var2, float var3) {
      RenderSystem.setShaderTexture(0, GLOW);
      BufferBuilder var4 = begin();

      for (int var5 = 0; var5 < var1; var5++) {
         float var6 = 0.35F + 1.0F * rnd(var5, 1) * rnd(var5, 1);
         float var7 = (this.t * (0.055F + 0.085F * var6) + rnd(var5, 2)) % 1.0F;
         float var8 = (rnd(var5, 3) * 1.1F * this.wide + this.t * 26.0F * var6 + 30.0F * (float)Math.sin(this.t * 0.7F + var5)) % (this.wide * 1.1F)
            - this.wide * 0.05F
            - this.mouseX * 26.0F * var6;
         float var9 = var7 * 1160.0F - 40.0F;
         float var10 = 4.0F + 11.0F * var6;
         this.put(
            var4,
            var8 - var10,
            var9 - var10,
            var8 + var10,
            var9 + var10,
            0.0F,
            0.0F,
            1.0F,
            1.0F,
            15593974,
            var2 * var3 * (0.25F + 0.45F * var6) * Math.min(1.0F, Math.min(var7, 1.0F - var7) * 10.0F)
         );
      }

      BufferUploader.drawWithShader(var4.end());
   }

   private void sparks(int var1, float var2, float[] var3, float var4) {
      RenderSystem.setShaderTexture(0, GLOW);
      BufferBuilder var5 = begin();

      for (int var6 = 0; var6 < var1; var6++) {
         float var7 = 0.1F + 0.16F * rnd(var6, 11);
         float var8 = (this.t * var7 * (var3 == null ? 0.6F : 1.7F) + rnd(var6, 12)) % 1.0F;
         float var9;
         float var10;
         if (var3 == null) {
            var9 = rnd(var6, 13) * this.wide + 90.0F * (float)Math.sin(this.t * 0.5F + var6) - var8 * 190.0F;
            var10 = 1100.0F - var8 * 1150.0F;
         } else {
            var9 = this.px(var3[0]) + (rnd(var6, 13) - 0.5F) * 90.0F * (1.0F + 2.4F * var8) + 26.0F * (float)Math.sin(this.t * 1.7F + var6 * 2.0F) * var8;
            var10 = this.py(var3[1]) - 40.0F - var8 * 620.0F * (0.5F + 0.6F * rnd(var6, 14));
         }

         float var11 = 3.0F + 4.5F * rnd(var6, 15);
         float var12 = 0.6F + 0.4F * (float)Math.sin(this.t * 11.0F + var6 * 5.0F);
         this.put(
            var5,
            var9 - var11,
            var10 - var11,
            var9 + var11,
            var10 + var11,
            0.0F,
            0.0F,
            1.0F,
            1.0F,
            16754768,
            var2 * var4 * var12 * Math.min(1.0F, Math.min(var8 * 8.0F, (1.0F - var8) * 2.2F))
         );
      }

      BufferUploader.drawWithShader(var5.end());
   }

   private void dust(float var1) {
      RenderSystem.setShaderTexture(0, GLOW);
      BufferBuilder var2 = begin();

      for (int var3 = 0; var3 < 40; var3++) {
         float var4 = this.wide * (0.42F + 0.56F * rnd(var3, 21)) + 46.0F * (float)Math.sin(this.t * 0.16F + var3 * 1.7F);
         float var5 = 90.0F + 800.0F * rnd(var3, 22) + 36.0F * (float)Math.cos(this.t * 0.13F + var3);
         float var6 = 3.0F + 5.0F * rnd(var3, 23);
         this.put(
            var2,
            var4 - var6,
            var5 - var6,
            var4 + var6,
            var5 + var6,
            0.0F,
            0.0F,
            1.0F,
            1.0F,
            16767392,
            var1 * 0.3F * (0.5F + 0.5F * (float)Math.sin(this.t * 0.5F + var3 * 2.3F))
         );
      }

      BufferUploader.drawWithShader(var2.end());
   }

   private void shades(GuiGraphics var1, float var2) {
      this.side(var1, 0.0F, 470.0F, 0.86F * var2, 0.8F * var2);
      this.side(var1, 470.0F, 800.0F, 0.8F * var2, 0.34F * var2);
      this.side(var1, 800.0F, 1120.0F, 0.34F * var2, 0.0F);
      var1.fillGradient(0, 780, Math.round(this.wide) + 1, 1081, 657414, Math.round(225.0F * var2) << 24 | 657414);
      var1.fillGradient(0, 0, Math.round(this.wide) + 1, 190, Math.round(150.0F * var2) << 24 | 657414, 657414);
      var1.flush();
   }

   private void side(GuiGraphics var1, float var2, float var3, float var4, float var5) {
      VertexConsumer var6 = var1.bufferSource().getBuffer(RenderType.gui());
      int var7 = Math.round(255.0F * var4) << 24 | 657414;
      int var8 = Math.round(255.0F * var5) << 24 | 657414;
      var6.vertex(this.pose, var2, 0.0F, 0.0F).color(var7).endVertex();
      var6.vertex(this.pose, var2, 1081.0F, 0.0F).color(var7).endVertex();
      var6.vertex(this.pose, var3, 1081.0F, 0.0F).color(var8).endVertex();
      var6.vertex(this.pose, var3, 0.0F, 0.0F).color(var8).endVertex();
      var1.flush();
   }

   private void write(GuiGraphics var1, float var2, String var3, float var4, float var5, int var6, float var7, int var8) {
      if (!(var7 < 0.03F)) {
         FLPVFont var9 = FLPVFont.get(var2);
         float var10 = var8 == 0 ? 0.0F : (var8 == 1 ? var9.width(var3) / 2.0F : var9.width(var3));
         var9.draw(var1.pose(), var3, var4 - var10, var5 - var9.getLineHeight() / 2.0F, fade(var6, var7));
      }
   }

   private void words(GuiGraphics var1, int var2, float var3, float var4, float var5, float var6) {
      if (!(var4 * var6 < 0.02F)) {
         boolean var7 = var2 != this.page;
         SvoIntroScreen.Page var8 = TEXTS[var2];
         FLPVFont var9 = FLPVFont.get(74.0F);
         List var10 = var9.wrap(var8.title.toUpperCase(Locale.ROOT), 730.0F);
         float var11 = 0.0F;
         FLPVFont var12 = FLPVFont.get(28.0F);
         ArrayList<List<String>> var13 = new ArrayList<>();

         for (SvoIntroScreen.Fact var17 : var8.facts) {
            List var18 = var12.wrap(var17.text, 646.0F);
            var13.add(var18);
            var11 += 34.0F + var18.size() * 36.0F + 26.0F;
         }

         float var29 = 60.0F + var10.size() * 80.0F + 40.0F + var11;
         float var30 = Math.max(170.0F, 500.0F - var29 / 2.0F);
         float var33 = var7 ? 1.0F : settle(var3 / 0.6F);
         float var36 = 112.0F + var5;
         var4 *= var6;
         this.write(var1, 25.0F, "ШАГ " + (var2 + 1) + " ИЗ 6", var36 - 26.0F * (1.0F - var33), var30, -2307672, var4 * var33, 0);
         float var37 = var36 + FLPVFont.get(25.0F).width("ШАГ " + (var2 + 1) + " ИЗ 6") + 24.0F;
         this.solid(
            var37, var30 - 1.0F, var37 + (802.0F - var37 + var5) * (var7 ? 1.0F : settle((var3 - 0.1F) / 0.9F)), var30 + 1.0F, fade(-2307672, 0.45F * var4)
         );
         var30 += 66.0F;

         for (int var19 = 0; var19 < var10.size(); var19++) {
            var33 = var7 ? 1.0F : settle((var3 - 0.08F - 0.07F * var19) / 0.65F);
            this.write(var1, 74.0F, (String)var10.get(var19), var36 - 40.0F * (1.0F - var33), var30 + 6.0F, -857381, var4 * var33, 0);
            var30 += 80.0F;
         }

         var30 += 28.0F;

         for (int var20 = 0; var20 < var13.size(); var20++) {
            float var21 = var3 - 0.3F - 0.13F * var20;
            var33 = var7 ? 1.0F : settle(var21 / 0.6F);
            float var22 = 34.0F + ((List)var13.get(var20)).size() * 36.0F + 26.0F;
            if (var20 < var13.size() - 1) {
               this.solid(var36 + 7.0F, var30 + 16.0F, var36 + 9.0F, var30 + 16.0F + (var22 - 32.0F) * var33, fade(-2307672, 0.4F * var4 * var33));
            }

            this.diamond(var36 + 8.0F, var30, 9.0F * var33, fade(-2307672, var4 * var33));
            float var23 = var36 + 44.0F + 22.0F * (1.0F - var33);
            String var24 = var8.facts[var20].head;
            if (var24.startsWith("[")) {
               String var25 = var24.substring(1, var24.indexOf(93));
               this.solid(var23, var30 - 21.0F, var23 + 42.0F, var30 + 21.0F, fade(-2307672, var4 * var33));
               this.write(var1, 28.0F, var25, var23 + 21.0F, var30 + 1.0F, -15462132, var4 * var33, 1);
               this.write(var1, 23.0F, var24.substring(var24.indexOf(93) + 1), var23 + 58.0F, var30, -1457542, var4 * var33, 0);
            } else {
               this.write(var1, 23.0F, var24, var23, var30, -1457542, var4 * var33, 0);
               if (var24.contains("FP")) {
                  normal();
                  float var38 = var23 + FLPVFont.get(23.0F).width(var24) + 30.0F;
                  float var26 = 17.0F;
                  this.quad(COIN, var38 - var26, var30 - var26, var38 + var26, var30 + var26, 0.0F, 0.0F, 1.0F, 1.0F, 16777215, var4 * var33, var4 * var33);
               }
            }

            float var39 = var30 + (var24.startsWith("[") ? 44.0F : 37.0F);

            for (String var27 : var13.get(var20)) {
               this.write(var1, 28.0F, var27, var23, var39, -3160652, var4 * var33, 0);
               var39 += 36.0F;
            }

            var30 += var22;
         }
      }
   }

   private void top(GuiGraphics var1, float var2) {
      float var3 = 78.0F;
      var1.flush();
      normal();
      ResourceLocation var4 = flpv(this.side == FLPVTeam.BLUE ? "team/scene/emblem_nato.png" : "team/scene/emblem_rf.png");
      this.quad(var4, 108.0F, var3 - 29.0F, 166.0F, var3 + 29.0F, 0.0F, 0.0F, 1.0F, 1.0F, 16777215, var2, var2);
      this.write(var1, 34.0F, "FRONTPOLE", 186.0F, var3 - 10.0F, -2307672, var2, 0);
      this.write(var1, 19.0F, "ПУТЬ НОВИЧКА", 187.0F, var3 + 20.0F, -6845318, var2, 0);
   }

   private void route(float var1) {
      float var2 = 962.0F;
      float var3 = this.pointX(0);
      float var4 = this.pointX(5);
      float var5 = Mth.lerp(this.mark / 5.0F, var3, var4);

      for (float var6 = var3; var6 < var4; var6 += 16.0F) {
         this.solid(var6, var2 - 1.0F, Math.min(var4, var6 + 8.0F), var2 + 1.0F, fade(-6845318, 0.75F * var1));
      }

      this.solid(var3, var2 - 1.5F, var5, var2 + 1.5F, fade(-2307672, var1));

      for (int var11 = 0; var11 < 6; var11++) {
         float var7 = Mth.clamp(1.0F - Math.abs(this.mark - var11) * 1.6F, 0.0F, 1.0F);
         float var8 = this.pointX(var11);
         boolean var9 = this.mark > var11 - 0.05F;
         this.diamond(var8, var2, 11.0F, fade(-15462132, var1));
         if (var9) {
            this.diamond(var8, var2, 8.0F, fade(-2307672, var1));
         } else {
            this.ring(var8, var2, 9.0F, 2.0F, fade(-6845318, var1));
         }

         if (var7 > 0.0F) {
            float var10 = this.t % 1.6F / 1.6F;
            this.ring(var8, var2, 17.0F * var7, 2.5F, fade(-2307672, var1 * var7));
            this.ring(var8, var2, 17.0F + 13.0F * var10, 2.0F, fade(-2307672, var1 * var7 * (1.0F - var10) * 0.7F));
         }
      }
   }

   private void button(GuiGraphics var1, SvoIntroScreen.Btn var2, float var3) {
      float var4 = var2.hover;
      switch (var2.kind) {
         case 0:
            this.solid(var2.x, var2.y, var2.x + var2.w, var2.y + var2.h, fade(mix(-2307672, -596021, var4), var3));
            boolean var9 = !var2.label.equals("В БОЙ");
            this.write(var1, 30.0F, var2.label, var2.x + var2.w / 2.0F - (var9 ? 18.0F : 0.0F), var2.y + var2.h / 2.0F + 1.0F, -15462132, var3, 1);
            if (var9) {
               float var12 = var2.x + var2.w - 52.0F + 7.0F * var4;
               float var7 = var2.y + var2.h / 2.0F;
               this.head(var12, var7, 11.0F, fade(-15462132, var3));
               this.head(var12 + 13.0F, var7, 11.0F, fade(-15462132, var3 * (0.35F + 0.65F * var4)));
            }
            break;
         case 1:
            this.solid(var2.x, var2.y, var2.x + var2.w, var2.y + var2.h, fade(mix(-1341125367, -534109414, var4), var3));
            this.frame(var2, fade(mix(-10858432, -2307672, var4), var3));
            this.write(var1, 26.0F, var2.label, var2.x + var2.w / 2.0F, var2.y + var2.h / 2.0F + 1.0F, mix(-3160652, -857381, var4), var3, 1);
            break;
         case 2:
            float var8 = var2.y + var2.h / 2.0F;
            float var10 = var2.x + var2.w;
            this.solid(var2.x, var2.y, var10, var2.y + var2.h, fade(-1676932601, var3));
            var10 -= 10.0F;
            this.solid(var10 - 66.0F, var8 - 19.0F, var10, var8 + 19.0F, fade(mix(-1070980326, -2307672, var4), var3));
            this.write(var1, 20.0F, "ESC", var10 - 33.0F, var8 + 1.0F, mix(-3160652, -15462132, var4), var3, 1);
            this.write(var1, 24.0F, var2.label, var10 - 82.0F, var8 + 1.0F, mix(-3160652, -2307672, var4), var3, 2);
            break;
         default:
            int var5 = 0;

            while (var5 < 5 && !TEXTS[var5].point.equals(var2.label)) {
               var5++;
            }

            float var6 = Mth.clamp(1.0F - Math.abs(this.mark - var5) * 1.6F, 0.0F, 1.0F);
            this.write(var1, 18.0F, var2.label, var2.x + var2.w / 2.0F, 1002.0F, mix(mix(-6845318, -3160652, var4), -2307672, var6), var3, 1);
      }
   }

   private void frame(SvoIntroScreen.Btn var1, int var2) {
      this.solid(var1.x, var1.y, var1.x + var1.w, var1.y + 2.0F, var2);
      this.solid(var1.x, var1.y + var1.h - 2.0F, var1.x + var1.w, var1.y + var1.h, var2);
      this.solid(var1.x, var1.y + 2.0F, var1.x + 2.0F, var1.y + var1.h - 2.0F, var2);
      this.solid(var1.x + var1.w - 2.0F, var1.y + 2.0F, var1.x + var1.w, var1.y + var1.h - 2.0F, var2);
   }

   private static int fade(int var0, float var1) {
      return Math.round((var0 >>> 24) * Mth.clamp(var1, 0.0F, 1.0F)) << 24 | var0 & 16777215;
   }

   private static int mix(int var0, int var1, float var2) {
      int var3 = 0;

      for (byte var4 = 0; var4 < 32; var4 += 8) {
         var3 |= Math.round((var0 >>> var4 & 0xFF) + ((var1 >>> var4 & 0xFF) - (var0 >>> var4 & 0xFF)) * var2) << var4;
      }

      return var3;
   }

   private static void normal() {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableDepthTest();
   }

   private static void additive() {
      RenderSystem.enableBlend();
      RenderSystem.blendFuncSeparate(SourceFactor.SRC_ALPHA, DestFactor.ONE, SourceFactor.ZERO, DestFactor.ONE);
   }

   private static BufferBuilder begin() {
      RenderSystem.enableBlend();
      RenderSystem.setShader(SoftTex::get);
      BufferBuilder var0 = Tesselator.getInstance().getBuilder();
      var0.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      return var0;
   }

   private void put(BufferBuilder var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, int var10, float var11) {
      int var12 = Math.round(255.0F * Mth.clamp(var11, 0.0F, 1.0F)) << 24 | var10;
      var1.vertex(this.pose, var2, var5, 0.0F).uv(var6, var9).color(var12).endVertex();
      var1.vertex(this.pose, var4, var5, 0.0F).uv(var8, var9).color(var12).endVertex();
      var1.vertex(this.pose, var4, var3, 0.0F).uv(var8, var7).color(var12).endVertex();
      var1.vertex(this.pose, var2, var3, 0.0F).uv(var6, var7).color(var12).endVertex();
   }

   private void quad(
      ResourceLocation var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      int var10,
      float var11,
      float var12
   ) {
      if (!(var11 < 0.004F) || !(var12 < 0.004F)) {
         if (var1.getNamespace().equals("flpv") && !var1.getPath().contains("ranks")) {
            this.minecraft.getTextureManager().getTexture(var1).setFilter(true, false);
         }

         RenderSystem.setShaderTexture(0, var1);
         BufferBuilder var13 = begin();
         int var14 = Math.round(255.0F * Mth.clamp(var11, 0.0F, 1.0F)) << 24 | var10;
         int var15 = Math.round(255.0F * Mth.clamp(var12, 0.0F, 1.0F)) << 24 | var10;
         var13.vertex(this.pose, var2, var5, 0.0F).uv(var6, var9).color(var15).endVertex();
         var13.vertex(this.pose, var4, var5, 0.0F).uv(var8, var9).color(var15).endVertex();
         var13.vertex(this.pose, var4, var3, 0.0F).uv(var8, var7).color(var14).endVertex();
         var13.vertex(this.pose, var2, var3, 0.0F).uv(var6, var7).color(var14).endVertex();
         BufferUploader.drawWithShader(var13.end());
      }
   }

   private void shape(int var1, float... var2) {
      if (var1 >>> 24 >= 4) {
         normal();
         RenderSystem.setShader(GameRenderer::getPositionColorShader);
         BufferBuilder var3 = Tesselator.getInstance().getBuilder();
         var3.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

         for (byte var4 = 0; var4 + 1 < var2.length; var4 += 2) {
            var3.vertex(this.pose, var2[var4], var2[var4 + 1], 0.0F).color(var1).endVertex();
         }

         BufferUploader.drawWithShader(var3.end());
      }
   }

   private void solid(float var1, float var2, float var3, float var4, int var5) {
      this.shape(var5, var1, var2, var1, var4, var3, var4, var3, var2);
   }

   private void diamond(float var1, float var2, float var3, int var4) {
      this.shape(var4, var1, var2 - var3, var1 - var3, var2, var1, var2 + var3, var1 + var3, var2);
   }

   private void ring(float var1, float var2, float var3, float var4, int var5) {
      float var6 = Math.max(0.0F, var3 - var4 * 1.414F);
      this.shape(
         var5,
         var1,
         var2 - var3,
         var1 - var3,
         var2,
         var1 - var6,
         var2,
         var1,
         var2 - var6,
         var1 - var3,
         var2,
         var1,
         var2 + var3,
         var1,
         var2 + var6,
         var1 - var6,
         var2,
         var1,
         var2 + var3,
         var1 + var3,
         var2,
         var1 + var6,
         var2,
         var1,
         var2 + var6,
         var1 + var3,
         var2,
         var1,
         var2 - var3,
         var1,
         var2 - var6,
         var1 + var6,
         var2
      );
   }

   private void head(float var1, float var2, float var3, int var4) {
      float var5 = 5.0F;
      this.shape(
         var4,
         var1,
         var2 - var3,
         var1 + var3,
         var2,
         var1 + var3 + var5,
         var2,
         var1 + var5,
         var2 - var3,
         var1 + var3,
         var2,
         var1,
         var2 + var3,
         var1 + var5,
         var2 + var3,
         var1 + var3 + var5,
         var2
      );
   }

   private static final class Btn {
      final float x;
      final float y;
      final float w;
      final float h;
      final String label;
      final int kind;
      final Runnable action;
      float hover;

      Btn(float var1, float var2, float var3, float var4, String var5, int var6, Runnable var7) {
         this.x = var1;
         this.y = var2;
         this.w = var3;
         this.h = var4;
         this.label = var5;
         this.kind = var6;
         this.action = var7;
      }

      boolean over(double var1, double var3) {
         return var1 >= this.x && var1 < this.x + this.w && var3 >= this.y && var3 < this.y + this.h;
      }
   }

   private record Fact(String head, String text) {
   }

   private record Page(String point, String title, SvoIntroScreen.Fact... facts) {
   }

   private static final class WindBed extends AbstractTickableSoundInstance {
      private static final float LEVEL = 0.32F;
      private boolean out;

      WindBed() {
         super(SoundEvent.createVariableRangeEvent(new ResourceLocation("fpsvo", "wind")), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
         this.looping = true;
         this.delay = 0;
         this.volume = 0.001F;
         this.relative = true;
         this.attenuation = Attenuation.NONE;
      }

      void fadeOut() {
         this.out = true;
      }

      public void tick() {
         this.volume = this.out ? this.volume - 0.015999999F : Math.min(0.32F, this.volume + 0.010666667F);
         if (this.out && this.volume <= 0.002F) {
            this.stop();
         }

         this.volume = Math.max(0.001F, this.volume);
      }
   }
}
