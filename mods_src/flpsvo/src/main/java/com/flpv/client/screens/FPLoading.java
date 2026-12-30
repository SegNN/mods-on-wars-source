package com.flpv.client.screens;

import com.flpv.client.diag.ClientFaults;
import com.fpsvo.client.menu.SvoLoadFacts;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FPLoading {
   private static final Logger LOG = LoggerFactory.getLogger("FLPV/Screens");
   static final boolean OFF = Boolean.getBoolean("flpv.vanillaScreens");
   private static final float IN = 0.4F;
   private static final float OUT = 0.65F;
   private static final float APPEAR = 0.5F;
   private static final FPLoadGl PEN = new FPLoadGl();
   private static final FPLoadScene SCENE = new FPLoadScene(PEN);
   static final FPLoadView VIEW = new FPLoadView(PEN);
   static final FPLoadView.Model MODEL = new FPLoadView.Model();
   private static double clock;
   private static double road;
   private static float front;
   private static float speed = 1.0F;
   private static float cover;
   private static float laid;
   private static float dt;
   private static boolean running;
   private static boolean painted;
   private static boolean world;
   private static boolean broken;
   private static long last;
   private static RenderTarget aside;
   private static FPLoadArt art;
   private static int taken;
   private static float shown;
   public static double hold = -1.0;
   public static long cost;

   private FPLoading() {
   }

   public static boolean works() {
      return !OFF && !broken;
   }

   public static boolean running() {
      return running;
   }

   public static float covers() {
      return running ? laid : 0.0F;
   }

   public static boolean ready() {
      return art != null && shown >= 1.0F;
   }

   public static int percent() {
      return MODEL.percent;
   }

   public static String tells() {
      return MODEL.kind
         + " "
         + (art == null ? "no pictures" : art.mood + "/" + art.car)
         + " covers "
         + laid
         + " front "
         + front
         + " "
         + MODEL.percent
         + "% | "
         + MODEL.title
         + " | "
         + MODEL.line
         + " | "
         + MODEL.detail;
   }

   public static double[] button(boolean var0) {
      FPLoadView.Button var1 = var0 ? MODEL.second : MODEL.first;
      Window var2 = Minecraft.getInstance().getWindow();
      double var3 = FPLoadView.unit(var2.getWidth(), var2.getHeight()) / var2.getGuiScale();
      return running && var1.on ? new double[]{(var1.x0 + var1.x1) / 2.0 * var3, (var1.y0 + var1.y1) / 2.0 * var3} : null;
   }

   static float lately() {
      return dt;
   }

   static float front() {
      return front;
   }

   static void fail(String var0, Throwable var1) {
      if (!broken) {
         broken = true;
         LOG.warn("[Screens] the loading road is off for this session ({}), the game's own screens are back", var0, var1);

         try {
            ClientFaults.caught("loading road: " + var0, var1);
            over();
            forget();
         } catch (Throwable var3) {
         }
      }
   }

   static FPLoadView.Model say(FPLoadView.Kind var0, String var1, String var2, String var3) {
      if (!running) {
         begin();
      }

      FPLoadView.Model var4 = MODEL;
      if (var4.kind != var0 || !var4.title.equals(var1)) {
         var4.in = 0.0F;
      }

      var4.kind = var0;
      var4.title = var1;
      var4.line = var2;
      var4.detail = var3;
      var4.more = "";
      var4.percent = var4.stage = -1;
      var4.first.on = var4.second.on = false;
      return var4;
   }

   static void paint(GuiGraphics var0, float var1, float var2, boolean var3) {
      long var4 = System.nanoTime();
      if (!running) {
         begin();
      }

      painted = true;
      step();
      cover = Math.min(1.0F, cover + dt / 0.4F);
      MODEL.in = MODEL.in + (1.0F - MODEL.in) * (1.0F - (float)Math.exp(-dt * 9.0F));
      drive(var1, var2);
      float var6 = FPLoadArt.clamp(smooth(cover));
      float var7 = var6 >= 1.0F ? 1.0F : (var3 ? (var6 - laid) / Math.max(0.001F, 1.0F - laid) : var6);
      laid = var6;
      draw(var0, var7);
      cost = System.nanoTime() - var4;
   }

   static void after() {
      Minecraft var0 = Minecraft.getInstance();
      if (world != (var0.level != null)) {
         world = var0.level != null;
         SvoLoadFacts.Side var1 = SvoLoadFacts.side();
         if (!world && (art == null || art.mood != FPLoadReader.mood(var1) || art.car != FPLoadReader.car(var1))) {
            FPLoadReader.ask();
         }
      }

      if (painted) {
         painted = false;
      } else if (!running) {
         if (!world && take()) {
            shown = 1.0F;
         }
      } else {
         step();
         cover = cover - dt / 0.65F;
         if (cover <= 0.0F) {
            over();
         } else {
            MODEL.in = MODEL.in * (float)Math.exp(-dt * 10.0F);
            MODEL.first.on = MODEL.second.on = false;
            drive(1.7F, 1.0F);
            laid = smooth(cover);
            var0.getMainRenderTarget().bindWrite(true);
            draw(new GuiGraphics(var0, var0.renderBuffers().bufferSource()), laid);
         }
      }
   }

   private static void begin() {
      running = true;
      dt = 0.0F;
      laid = 0.0F;
      cover = 0.0F;
      speed = 1.0F;
      front = -0.04F;
      last = System.nanoTime();
      road = 2200.0 + last / 1000000L % 60000L;
      SvoLoadFacts.fill();
      FPLoadView.Model var0 = MODEL;
      var0.logo = SvoLoadFacts.title;
      var0.under = SvoLoadFacts.under;
      var0.name = SvoLoadFacts.name;
      var0.who = SvoLoadFacts.who;
      var0.day = SvoLoadFacts.day;
      var0.build = SvoLoadFacts.build;
      var0.kind = FPLoadView.Kind.NOTE;
      var0.title = var0.line = var0.detail = "";
      var0.percent = var0.stage = -1;
      var0.first.on = var0.second.on = false;
      var0.first.hover = var0.second.hover = 0.0F;
      FPTips.of(SvoLoadFacts.side().org);
      FPTips.next();
   }

   private static void over() {
      running = false;
      laid = 0.0F;
      cover = 0.0F;
      if (aside != null) {
         aside.destroyBuffers();
      }

      aside = null;
   }

   private static void step() {
      long var0 = System.nanoTime();
      dt = Math.min(0.1F, (float)(var0 - last) / 1.0E9F);
      last = var0;
      clock = clock + dt;
   }

   static void put(float var0) {
      front = var0;
   }

   private static void drive(float var0, float var1) {
      Window var2 = Minecraft.getInstance().getWindow();
      int var3 = Math.max(1, var2.getWidth());
      float var4 = 1.0F + 760.0F * FPLoadScene.scale(var3, Math.max(1, var2.getHeight())) / var3;
      if (var0 < front - 0.14F) {
         var0 = var4 + 0.3F;
         if (front >= var4) {
            var0 = -0.06F;
            front = -0.06F;
         }
      }

      float var5 = (var0 - front) * (1.0F - (float)Math.exp(-dt * 2.4F));
      float var6 = 0.62F * dt;
      front = front + Math.max(-var6, Math.min(var6, var5));
      speed = speed + (var1 - speed) * (1.0F - (float)Math.exp(-dt * 2.6F));
      road = road + speed * 300.0F * dt;
      if (art != null && taken >= art.sheets().length) {
         shown = Math.min(1.0F, shown + dt / 0.5F);
      }

      long var7 = (long)(clock * 1000.0);
      MODEL.tip = FPTips.current(var7);
      MODEL.tipIn = FPTips.alpha(var7);
   }

   private static boolean take() {
      if (art == null || taken >= art.sheets().length) {
         FPLoadArt var0 = FPLoadReader.take();
         if (var0 != null) {
            forget();
            art = var0;
         }
      }

      if (art == null) {
         FPLoadReader.ask();
         return false;
      } else {
         FPLoadArt.Sheet[] var2 = art.sheets();

         for (int var1 = 0; var1 < 2 && taken < var2.length; var1++) {
            FPLoadGl.take(var2[taken++]);
         }

         return taken >= var2.length;
      }
   }

   private static void forget() {
      if (art != null) {
         for (FPLoadArt.Sheet var3 : art.sheets()) {
            FPLoadGl.drop(var3);
         }
      }

      art = null;
      taken = 0;
      shown = 0.0F;
   }

   private static void draw(GuiGraphics var0, float var1) {
      Minecraft var2 = Minecraft.getInstance();
      Window var3 = var2.getWindow();
      int var4 = var3.getWidth();
      int var5 = var3.getHeight();
      if (var4 >= 64 && var5 >= 64) {
         var0.flush();
         take();
         float var6 = (float)var3.getGuiScale();
         Matrix4f var7 = new Matrix4f(RenderSystem.getProjectionMatrix());
         VertexSorting var8 = RenderSystem.getVertexSorting();
         PoseStack var9 = RenderSystem.getModelViewStack();
         var9.pushPose();
         boolean var10 = false;

         try {
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F, var4 / var6, var5 / var6, 0.0F, 1000.0F, 21000.0F), VertexSorting.ORTHOGRAPHIC_Z);
            var9.setIdentity();
            var9.translate(0.0F, 0.0F, -11000.0F);
            RenderSystem.applyModelViewMatrix();
            if (var1 >= 0.997F) {
               all(var0, var6, var4, var5);
            } else if (var1 > 0.003F) {
               if (aside == null || aside.width != var4 || aside.height != var5) {
                  var10 = true;
                  if (aside != null) {
                     aside.destroyBuffers();
                  }

                  aside = new TextureTarget(var4, var5, false, Minecraft.ON_OSX);
               }

               var10 = true;
               aside.bindWrite(true);
               all(var0, var6, var4, var5);
               var2.getMainRenderTarget().bindWrite(true);
               var10 = false;
               PEN.open(var0, var6);

               try {
                  PEN.picture(aside.getColorTextureId(), 0, 0.0F, 0.0F, var4, var5, 0.0F, 1.0F, 1.0F, 0.0F, 1.0F, 1.0F, 1.0F, var1);
               } finally {
                  PEN.close();
               }
            }
         } finally {
            if (var10) {
               var2.getMainRenderTarget().bindWrite(true);
            }

            var9.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(var7, var8);
         }
      }
   }

   private static void all(GuiGraphics var0, float var1, int var2, int var3) {
      PEN.open(var0, var1);

      try {
         float var4 = front * var2;
         float var5 = art == null ? 0.0F : smooth(shown);
         if (var5 > 0.0F) {
            SCENE.paint(art, var2, var3, hold >= 0.0 ? hold : clock, hold >= 0.0 ? hold * 300.0 : road, speed, var4);
         }

         if (var5 < 1.0F) {
            dark(var2, var3, 1.0F - var5);
         }

         VIEW.paint(MODEL, var2, var3, var4);
      } finally {
         PEN.close();
      }

      RenderSystem.colorMask(false, false, false, true);
      RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 1.0F);
      RenderSystem.clear(16384, Minecraft.ON_OSX);
      RenderSystem.colorMask(true, true, true, true);
      RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 0.0F);
   }

   private static void dark(int var0, int var1, float var2) {
      int var3 = Math.round(255.0F * var2) << 24;
      int var4 = var3 | 526348;
      int var5 = var3 | 2301210;
      int var6 = var3 | 1052173;
      PEN.begin(null, 0, 1);
      PEN.quad(0.0F, 0.0F, var0, var1 * 0.5F, 0.0F, 0.0F, 0.0F, 0.0F, var4, var4, var5, var5);
      PEN.quad(0.0F, var1 * 0.5F, var0, var1, 0.0F, 0.0F, 0.0F, 0.0F, var5, var5, var6, var6);
      PEN.end();
   }

   static float smooth(float var0) {
      var0 = FPLoadArt.clamp(var0);
      return var0 * var0 * (3.0F - 2.0F * var0);
   }
}
