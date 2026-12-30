package com.flpv.client.kpk;

import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.ui.Calm;
import com.flpv.client.ui.UiFont;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import org.joml.Vector2f;

public abstract class AppWindow implements TabletWindow {
   public static final int LEFT = 0;
   public static final int CENTER = 1;
   public static final int RIGHT = 2;
   private final Runnable closeRequest;
   private boolean focused;
   private float densityX = 1.0F;
   private float densityY = 1.0F;
   protected float gw = 800.0F;
   protected float gh = 528.0F;
   protected float u = 1.0F;
   protected float W = 1280.0F;
   protected float H = 720.0F;
   private Matrix4f matrix = new Matrix4f();
   private MapGfx gfx;
   private TabletSurfaceView view;
   protected float mx = -9999.0F;
   protected float my = -9999.0F;
   protected float dt;
   protected double time;
   private boolean down;
   private int downButton;
   private AppWindow.Zone pressed;
   private List<AppWindow.Zone> zones = new ArrayList<>();
   private List<AppWindow.Zone> live = new ArrayList<>();
   private AppWindow.Field focus;
   private boolean layerEnabled = true;
   private boolean modal;
   private final ArrayDeque<float[]> clips = new ArrayDeque<>();
   private boolean sheet;
   private boolean asTyped;
   private static final float OPEN_SECONDS = 0.3F;
   private static final float CLOSE_SECONDS = 0.21F;
   private static final float START_SCALE = 0.09F;
   private float anim = 0.0F;
   private boolean closingAnim;
   private double originX = 400.0;
   private double originY = 264.0;
   private boolean playerFont;
   public static final int SAND = -2307672;
   public static final int SAND_HI = -990520;
   public static final int SAND_LOW = -4217476;
   public static final int INK = -15068147;
   public static final int NIGHT = -15856630;
   private final Map<Integer, float[]> eased = new HashMap<>();
   private static final int B_BACK = -14870251;
   private static final int B_WARM = -13686752;
   private static final int B_LINE = -12963544;
   private static final int B_TEXT = -5003631;
   private static final int B_BAD = -2070182;
   protected static final float HEAD_BAND = 62.0F;
   protected static final float PAGE = 78.0F;
   private static final int H_BACK = -15791094;
   private static final int H_LINE = -13423838;
   private static final int H_TEXT = -1055018;
   private static final int H_QUIET = -6056318;
   private static final int H_DIM = -8227222;
   private static final int H_GOLD = -998837;
   private float wordX;
   private float wordW = -1.0F;
   private final Map<String, float[]> marks = new HashMap<>();

   protected AppWindow(Runnable var1) {
      this.closeRequest = var1;
   }

   protected final void sheet(boolean var1) {
      this.sheet = var1;
   }

   protected final boolean isSheet() {
      return this.sheet;
   }

   private String calm(String var1) {
      return this.sheet && !this.playerFont && !this.asTyped ? Calm.of(var1) : var1;
   }

   public void setOpenOrigin(double var1, double var3) {
      this.originX = var1;
      this.originY = var3;
   }

   public void showAtOnce() {
      this.anim = 1.0F;
      this.closingAnim = false;
   }

   private float animScale() {
      if (this.anim >= 1.0F) {
         return 1.0F;
      } else {
         float var1 = Math.max(0.0F, this.anim);
         float var2 = this.closingAnim ? var1 * var1 * (3.0F - 2.0F * var1) : 1.0F - (float)Math.pow(1.0F - var1, 4.0);
         return 0.09F + 0.90999997F * var2;
      }
   }

   private boolean animating() {
      return this.anim < 1.0F;
   }

   public boolean inTransition() {
      return this.anim < 1.0F || this.closingAnim;
   }

   private void startClosing() {
      if (!this.closingAnim) {
         this.focus = null;
         this.closingAnim = true;
      }
   }

   @Override
   public boolean isOpaque() {
      return this.anim >= 1.0F && !this.closingAnim;
   }

   @Override
   public void prepareSurface(TabletSurfaceView var1) {
      this.view = var1;
      this.densityX = Math.max(0.01F, var1.scaleX());
      this.densityY = Math.max(0.01F, var1.scaleY());
      this.gw = 800.0F * this.densityX;
      this.gh = 528.0F * this.densityY;
      float var2 = this.designHeight() + 70.0F;
      this.u = Math.max(0.35F, Math.min(this.gh / var2, this.gw / (var2 * 1.3889F)));
      this.W = this.gw / this.u;
      this.H = this.gh / this.u;
      this.matrix = new Matrix4f(var1.glass())
         .translate(-7.825F, 10.45F, 0.35599998F)
         .scale(0.0195625F, -0.017992424F, 1.0F)
         .scale(1.0F / this.densityX, 1.0F / this.densityY, 1.0F);
   }

   @Override
   public void render(GuiGraphics var1, double var2, double var4, float var6) {
      this.mx = (float)(var2 * this.densityX / this.u);
      this.my = (float)(var4 * this.densityY / this.u);
      this.dt = Math.min(var6, 0.1F);
      this.time = this.time + this.dt;
      if (this.closingAnim) {
         this.anim = Math.max(0.0F, this.anim - this.dt / 0.21F);
         if (this.anim <= 0.0F) {
            this.closingAnim = false;
            this.closeRequest.run();
            return;
         }
      } else if (this.anim < 1.0F) {
         this.anim = Math.min(1.0F, this.anim + this.dt / 0.3F);
      }

      this.update(this.dt);
   }

   protected float designHeight() {
      return 720.0F;
   }

   protected void update(float var1) {
   }

   @Override
   public void renderSurfaceOverlay(TabletSurfaceView var1) {
      Matrix4f var2 = this.matrix;
      float var3 = 1.0F;
      if (this.animating()) {
         float var4 = this.animScale();
         float var5 = (float)(this.originX * this.densityX);
         float var6 = (float)(this.originY * this.densityY);
         var2 = new Matrix4f(this.matrix).translate(var5, var6, 0.0F).scale(var4, var4, 1.0F).translate(-var5, -var6, 0.0F);
         float var7 = Math.max(0.0F, Math.min(1.0F, this.anim * 2.4F));
         var3 = var7 * var7 * (3.0F - 2.0F * var7);
      }

      this.gfx = new MapGfx(var2);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, var3);
      this.live = new ArrayList<>();
      this.layerEnabled = !this.modal;
      if (this.sheet) {
         UiFont.enterCaps();
      }

      try {
         this.draw();
      } finally {
         if (this.sheet) {
            UiFont.exitCaps();
         }

         while (!this.clips.isEmpty()) {
            this.unclip();
         }

         RenderSystem.disableScissor();
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      }

      this.zones = this.live;
   }

   protected abstract void draw();

   protected void setModal(boolean var1) {
      this.modal = var1;
   }

   protected void baseLayer() {
      this.layerEnabled = !this.modal;
   }

   protected void popupLayer() {
      this.layerEnabled = true;
   }

   protected float px(float var1) {
      return Math.round(var1 * this.u);
   }

   protected int sz(float var1) {
      if (this.sheet && var1 < 15.0F) {
         var1 += (15.0F - var1) * 0.5F;
      }

      return Math.max(10, Math.round(var1 * this.u));
   }

   protected void fill(float var1, float var2, float var3, float var4, int var5) {
      if (var5 >>> 24 != 0) {
         if (var1 <= 0.0F && var2 <= 0.0F && var3 >= this.W && var4 >= this.H && var5 >>> 24 == 255 && dark(var5)) {
            this.backdrop();
         } else {
            this.gfx.rect(this.px(var1), this.px(var2), this.px(var3), this.px(var4), var5);
         }
      }
   }

   protected void gradient(float var1, float var2, float var3, float var4, int var5, int var6, int var7, int var8) {
      this.gfx.gradient(this.px(var1), this.px(var2), this.px(var3), this.px(var4), var5, var6, var7, var8);
   }

   protected void outline(float var1, float var2, float var3, float var4, float var5, int var6) {
      float var7 = Math.max(1.0F, (float)Math.round(var5 * this.u));
      this.gfx.frame(this.px(var1), this.px(var2), this.px(var3), this.px(var4), var7, var6);
   }

   protected void circle(float var1, float var2, float var3, int var4) {
      this.gfx.circle(var1 * this.u, var2 * this.u, var3 * this.u, var4);
   }

   protected void ring(float var1, float var2, float var3, float var4, int var5) {
      this.gfx.ring(var1 * this.u, var2 * this.u, var3 * this.u, Math.max(1.0F, var4 * this.u), var5);
   }

   protected void wedge(float var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      this.gfx.wedge(var1 * this.u, var2 * this.u, var3 * this.u, var4, var5, var6, var7);
   }

   protected void arc(float var1, float var2, float var3, float var4, float var5, float var6, float var7, int var8) {
      this.gfx.arc(var1 * this.u, var2 * this.u, var3 * this.u, var4 * this.u, var5, var6, var7 * this.u, var8);
   }

   protected void line(float var1, float var2, float var3, float var4, float var5, int var6) {
      this.gfx.line(var1 * this.u, var2 * this.u, var3 * this.u, var4 * this.u, Math.max(1.0F, var5 * this.u), var6);
   }

   protected void triangle(float var1, float var2, float var3, float var4, float var5, float var6, int var7) {
      this.gfx.triangle(var1 * this.u, var2 * this.u, var3 * this.u, var4 * this.u, var5 * this.u, var6 * this.u, var7);
   }

   protected void pixelArt(String[] var1, float var2, float var3, float var4, int var5) {
      for (int var6 = 0; var6 < var1.length; var6++) {
         String var7 = var1[var6];
         int var8 = 0;

         while (var8 < var7.length()) {
            if (var7.charAt(var8) != '#') {
               var8++;
            } else {
               int var9 = var8;

               while (var8 < var7.length() && var7.charAt(var8) == '#') {
                  var8++;
               }

               this.fill(var2 + var9 * var4, var3 + var6 * var4, var2 + var8 * var4, var3 + (var6 + 1) * var4, var5);
            }
         }
      }
   }

   protected void dashedRing(float var1, float var2, float var3, float var4, int var5, float var6, int var7) {
      this.gfx.dashedRing(var1 * this.u, var2 * this.u, var3 * this.u, Math.max(1.0F, var4 * this.u), var5, var6, var7);
   }

   protected void texSmooth(ResourceLocation var1, float var2, float var3, float var4, float var5, int var6) {
      MapGfx.mipmaps(var1);
      this.gfx.texture(var1, var2 * this.u, var3 * this.u, var4 * this.u, var5 * this.u, 0.0F, 0.0F, 1.0F, 1.0F, var6);
   }

   protected void tex(ResourceLocation var1, float var2, float var3, float var4, float var5, int var6) {
      this.gfx.texture(var1, this.px(var2), this.px(var3), this.px(var4), this.px(var5), 0.0F, 0.0F, 1.0F, 1.0F, var6);
   }

   protected void texUv(ResourceLocation var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, int var10) {
      this.gfx.texture(var1, this.px(var2), this.px(var3), this.px(var4), this.px(var5), var6, var7, var8, var9, var10);
   }

   protected void texUvSmooth(ResourceLocation var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, int var10) {
      MapGfx.mipmaps(var1);
      this.gfx.texture(var1, var2 * this.u, var3 * this.u, var4 * this.u, var5 * this.u, var6, var7, var8, var9, var10);
   }

   protected void texIdUv(int var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, int var10) {
      this.gfx.textureIdUv(var1, this.px(var2), this.px(var3), this.px(var4), this.px(var5), var6, var7, var8, var9, var10);
   }

   protected void texId(int var1, float var2, float var3, float var4, float var5, int var6) {
      this.gfx.textureId(var1, this.px(var2), this.px(var3), this.px(var4), this.px(var5), var6);
   }

   protected void texIdSmooth(int var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, int var10) {
      this.gfx.textureIdUv(var1, var2 * this.u, var3 * this.u, var4 * this.u, var5 * this.u, var6, 1.0F - var7, var8, 1.0F - var9, var10);
   }

   protected void icon(ResourceLocation var1, float var2, float var3, float var4, float var5, int var6) {
      MapGfx.mipmaps(var1);
      this.gfx.icon(var1, var2 * this.u, var3 * this.u, var4 * this.u, var5, var6);
   }

   protected void stamps(ResourceLocation var1, float[] var2, int var3, float var4, int var5) {
      MapGfx.mipmaps(var1);

      for (int var6 = 0; var6 < var3 * 2; var6++) {
         var2[var6] *= this.u;
      }

      this.gfx.stamps(var1, var2, var3, var4 * this.u, var5);
   }

   protected boolean worldPicture(double var1, double var3, double var5, double var7, float var9, float var10, float var11, float var12, int var13) {
      MapStore.tick();
      MapSettings var14 = MapStore.settings();
      ClientLevel var15 = Minecraft.getInstance().level;
      if (MapStore.state() == MapStore.State.READY && var14 != null && var15 != null && var15.dimension() == Level.OVERWORLD) {
         double var16 = Math.max(var1, var14.minX());
         double var18 = Math.min(var5, var14.maxX());
         double var20 = Math.max(var3, var14.minZ());
         double var22 = Math.min(var7, var14.maxZ());
         if (!(var18 <= var16) && !(var22 <= var20)) {
            double var24 = (var11 - var9) / (var5 - var1) * this.u;
            double var26 = (var12 - var10) / (var7 - var3) * this.u;
            float var28 = (float)(var9 * this.u + (var16 - var1) * var24);
            float var29 = (float)(var9 * this.u + (var18 - var1) * var24);
            float var30 = (float)(var10 * this.u + (var20 - var3) * var26);
            float var31 = (float)(var10 * this.u + (var22 - var3) * var26);
            this.gfx
               .texture(
                  MapStore.texture(),
                  var28,
                  var30,
                  var29,
                  var31,
                  (float)((var16 - var14.minX()) / var14.width()),
                  (float)((var20 - var14.minZ()) / var14.height()),
                  (float)((var18 - var14.minX()) / var14.width()),
                  (float)((var22 - var14.minZ()) / var14.height()),
                  var13
               );
            if (MapFog.hides()) {
               MapFog.draw(this.gfx, var14, var16, var20, var18, var22, var28, var30, var29, var31);
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   protected void text(String var1, float var2, float var3, float var4, int var5, int var6) {
      if (var1 != null && !var1.isEmpty()) {
         this.gfx.text(this.calm(var1), var2 * this.u, var3 * this.u, this.sz(var4), var5, var6, false, this.playerFont);
      }
   }

   protected void ptext(String var1, float var2, float var3, float var4, int var5, int var6) {
      boolean var7 = this.playerFont;
      this.playerFont = true;

      try {
         this.text(var1, var2, var3, var4, var5, var6);
      } finally {
         this.playerFont = var7;
      }
   }

   protected float ptw(String var1, float var2) {
      boolean var3 = this.playerFont;
      this.playerFont = true;

      float var4;
      try {
         var4 = this.tw(var1, var2);
      } finally {
         this.playerFont = var3;
      }

      return var4;
   }

   protected List<String> pwrap(String var1, float var2, float var3) {
      boolean var4 = this.playerFont;
      this.playerFont = true;

      List var5;
      try {
         var5 = this.wrap(var1, var2, var3);
      } finally {
         this.playerFont = var4;
      }

      return var5;
   }

   protected String pfit(String var1, float var2, float var3) {
      boolean var4 = this.playerFont;
      this.playerFont = true;

      String var5;
      try {
         var5 = this.fit(var1, var2, var3);
      } finally {
         this.playerFont = var4;
      }

      return var5;
   }

   protected void textShadow(String var1, float var2, float var3, float var4, int var5, int var6) {
      if (var1 != null && !var1.isEmpty()) {
         this.gfx.text(this.calm(var1), var2 * this.u, var3 * this.u, this.sz(var4), var5, var6, !this.sheet);
      }
   }

   protected void textMid(String var1, float var2, float var3, float var4, int var5, int var6) {
      if (var1 != null && !var1.isEmpty()) {
         int var7 = this.sz(var4);
         float[] var8 = TabletText.cap(var7);
         this.gfx.text(this.calm(var1), var2 * this.u, var3 * this.u - var8[0] - var8[1] / 2.0F, var7, var5, var6, false, this.playerFont);
      }
   }

   protected float module() {
      return Math.max(1, Math.round(this.u * 2.0F));
   }

   protected static int mix(int var0, int var1, float var2) {
      int var3 = Math.round((var0 >> 16 & 0xFF) * (1.0F - var2) + (var1 >> 16 & 0xFF) * var2);
      int var4 = Math.round((var0 >> 8 & 0xFF) * (1.0F - var2) + (var1 >> 8 & 0xFF) * var2);
      int var5 = Math.round((var0 & 0xFF) * (1.0F - var2) + (var1 & 0xFF) * var2);
      return var0 & 0xFF000000 | var3 << 16 | var4 << 8 | var5;
   }

   private static float luma(int var0) {
      return ((var0 >> 16 & 0xFF) * 0.3F + (var0 >> 8 & 0xFF) * 0.59F + (var0 & 0xFF) * 0.11F) / 255.0F;
   }

   private static boolean dark(int var0) {
      return luma(var0) < 0.2F;
   }

   private static boolean sandy(int var0) {
      int var1 = var0 >> 16 & 0xFF;
      int var2 = var0 >> 8 & 0xFF;
      int var3 = var0 & 0xFF;
      return var1 >= var2 && var2 >= var3 && var1 > 165 && var1 - var3 < 96 && var1 - var2 < 48;
   }

   protected void backdrop() {
      this.gfx.rect(this.px(0.0F), this.px(0.0F), this.px(this.W), this.px(this.H), -15856630);
      this.gfx.wedge(this.W * 0.62F * this.u, this.H * 0.3F * this.u, this.W * 0.62F * this.u, 0.0F, 360.0F, -1338561248, 3616032);
      this.gfx.gradient(this.px(0.0F), this.px(0.0F), this.px(this.W * 0.16F), this.px(this.H), -2012739834, 526086, 526086, -2012739834);
      this.gfx.gradient(this.px(this.W * 0.84F), this.px(0.0F), this.px(this.W), this.px(this.H), 526086, -2012739834, -2012739834, 526086);
   }

   protected void glowCell(float var1, float var2, float var3, float var4, int var5, float var6) {
      float var7 = this.px(var1);
      float var8 = this.px(var2);
      float var9 = this.px(var3);
      float var10 = this.px(var4);
      float var11 = Math.max(1.0F, (float)Math.round(this.u));
      float var12 = this.sheet ? 0.42F : 1.0F;
      int var13 = this.sheet ? -15265008 : -15396337;
      int var14 = mix(var13, var5 | 0xFF000000, (0.4F + 0.16F * var6) * var12);
      int var15 = mix(var13, var5 | 0xFF000000, (0.1F + 0.08F * var6) * var12);
      this.gfx.rect(var7, var8, var9, var10, mix(mix(var13, var5 | 0xFF000000, 0.45F * var12), -990520, var6 * (this.sheet ? 0.6F : 0.85F)));
      var7 += var11;
      var8 += var11;
      var9 -= var11;
      var10 -= var11;
      float var16 = (var7 + var9) / 2.0F;
      float var17 = var8 + (var10 - var8) * 0.44F;
      int var18 = mix(var15, var14, 0.3F);
      this.gfx.gradient(var7, var8, var16, var17, var15, var18, var14, var18);
      this.gfx.gradient(var16, var8, var9, var17, var18, var15, var18, var14);
      this.gfx.gradient(var16, var17, var9, var10, var14, var18, var15, var18);
      this.gfx.gradient(var7, var17, var16, var10, var18, var14, var18, var15);
      this.gfx.rect(var7, var10 - Math.max(2.0F, this.px(3.0F)), var9, var10, var5 | 0xFF000000);
   }

   private void sandBody(float var1, float var2, float var3, float var4, int var5) {
      float var6 = this.px(var1);
      float var7 = this.px(var2);
      float var8 = this.px(var3);
      float var9 = this.px(var4);
      float var10 = Math.max(1.0F, (float)Math.round(this.u));
      this.gfx.gradient(var6, var7, var8, var9, mix(var5, -1, 0.22F), mix(var5, -1, 0.22F), mix(var5, -16777216, 0.14F), mix(var5, -16777216, 0.14F));
      this.gfx.rect(var6, var9 - var10, var8, var9, mix(var5, -16777216, 0.38F));
      if (var4 - var2 >= 26.0F && var3 - var1 >= 90.0F) {
         float var11 = Math.max(2.0F, this.px(4.0F));
         float var12 = this.px(6.0F);
         float var13 = this.px(5.0F);
         this.gfx.rect(var6 + var12, var7 + var13, var6 + var12 + var11, var9 - var13, -1508240371);
         this.gfx.rect(var8 - var12 - var11, var7 + var13, var8 - var12, var9 - var13, -1508240371);
      }
   }

   protected float ease(int var1, boolean var2) {
      return this.ease(var1, var2 ? 1.0F : 0.0F, 14.0F);
   }

   protected float ease(int var1, float var2, float var3) {
      float[] var4 = this.eased.computeIfAbsent(var1, var1x -> new float[]{var2 > 1.5F ? var2 : 0.0F});
      var4[0] += (var2 - var4[0]) * (1.0F - (float)Math.exp(-this.dt * var3));
      if (Math.abs(var2 - var4[0]) < 0.002F) {
         var4[0] = var2;
      }

      if (this.eased.size() > 4000) {
         this.eased.clear();
      }

      return var4[0];
   }

   protected void plate(float var1, float var2, float var3, float var4, int var5, int var6, int var7, int var8, int var9, boolean var10) {
      if (!(var3 <= var1) && !(var4 <= var2)) {
         if (this.sheet) {
            float var18 = this.px(var1);
            float var19 = this.px(var2);
            float var20 = this.px(var3);
            float var21 = this.px(var4);
            this.gfx.rect(var18, var19, var20, var21, calmFill(var7));
            if (var6 != var7 && var6 >>> 24 != 0) {
               this.gfx.frame(var18, var19, var20, var21, Math.max(1.0F, (float)Math.round(this.u)), calmEdge(var6));
            }
         } else if ((var5 != 0 || var8 != var7 || var9 != var7) && var7 >>> 24 == 255 && var6 >>> 24 == 255) {
            float var11 = this.px(var1);
            float var12 = this.px(var2);
            float var13 = this.px(var3);
            float var14 = this.px(var4);
            float var15 = Math.max(1.0F, (float)Math.round(this.u));
            if (var10) {
               this.gfx.rect(var11 + 2.0F * var15, var12 + 4.0F * var15, var13 + 2.0F * var15, var14 + 4.0F * var15, 1711276032);
            }

            this.gfx.rect(var11, var12, var13, var14, var6);
            int var16 = mix(var7, -1, 0.035F);
            int var17 = mix(var7, -16777216, 0.2F);
            this.gfx.gradient(var11 + var15, var12 + var15, var13 - var15, var14 - var15, var16, var16, var17, var17);
         } else {
            this.gfx.plate(this.px(var1), this.px(var2), this.px(var3), this.px(var4), this.module(), 0, var6, var7, var8, var9, var10);
         }
      }
   }

   protected void plate(float var1, float var2, float var3, float var4, int var5, int var6, int var7) {
      this.plate(var1, var2, var3, var4, var5, var7, var6, mix(var6, -1, 0.1F), mix(var6, -16777216, 0.14F), false);
   }

   protected void pixelFill(float var1, float var2, float var3, float var4, int var5, int var6) {
      if (!(var3 <= var1) && !(var4 <= var2) && var6 >>> 24 != 0) {
         if (this.sheet) {
            this.gfx.rect(this.px(var1), this.px(var2), this.px(var3), this.px(var4), var6);
         } else {
            this.gfx.pixelRect(this.px(var1), this.px(var2), this.px(var3), this.px(var4), this.module(), var5, var6);
         }
      }
   }

   protected void pixelOutline(float var1, float var2, float var3, float var4, int var5, int var6) {
      if (!(var3 <= var1) && !(var4 <= var2)) {
         if (this.sheet) {
            this.gfx.frame(this.px(var1), this.px(var2), this.px(var3), this.px(var4), Math.max(1.0F, (float)Math.round(this.u)), var6);
         } else {
            this.gfx.pixelFrame(this.px(var1), this.px(var2), this.px(var3), this.px(var4), this.module(), Math.max(1, var5), false, var6);
         }
      }
   }

   protected float tw(String var1, float var2) {
      return var1 == null ? 0.0F : TabletText.measure(this.calm(var1), this.sz(var2), this.playerFont) / this.u;
   }

   protected float lineHeight(float var1) {
      return var1 * 1.3F;
   }

   protected String fit(String var1, float var2, float var3) {
      if (var1 == null) {
         return "";
      } else {
         var1 = this.calm(var1);
         if (this.tw(var1, var2) <= var3) {
            return var1;
         } else {
            String var4 = this.sheet ? "…" : "..";
            int var5 = 0;
            int var6 = var1.length();

            while (var5 < var6) {
               int var7 = (var5 + var6 + 1) / 2;
               if (this.tw(var1.substring(0, var7) + var4, var2) <= var3) {
                  var5 = var7;
               } else {
                  var6 = var7 - 1;
               }
            }

            return var1.substring(0, var5) + var4;
         }
      }
   }

   protected List<String> wrap(String var1, float var2, float var3) {
      ArrayList var4 = new ArrayList();
      if (var1 == null) {
         return var4;
      } else {
         var1 = this.calm(var1);

         for (String var8 : var1.split("\n", -1)) {
            if (var8.isEmpty()) {
               var4.add("");
            } else {
               StringBuilder var9 = new StringBuilder();

               for (String var13 : var8.split(" ", -1)) {
                  String var14 = var9.length() == 0 ? var13 : var9 + " " + var13;
                  if (this.tw(var14, var2) <= var3) {
                     var9.setLength(0);
                     var9.append(var14);
                  } else {
                     if (var9.length() > 0) {
                        var4.add(var9.toString());
                        var9.setLength(0);
                     }

                     String var15 = var13;

                     while (this.tw(var15, var2) > var3 && var15.length() > 1) {
                        int var16 = var15.length() - 1;

                        while (var16 > 1 && this.tw(var15.substring(0, var16), var2) > var3) {
                           var16--;
                        }

                        var4.add(var15.substring(0, var16));
                        var15 = var15.substring(var16);
                     }

                     var9.append(var15);
                  }
               }

               var4.add(var9.toString());
            }
         }

         return var4;
      }
   }

   protected void clip(float var1, float var2, float var3, float var4) {
      if (this.view != null) {
         float[] var5 = this.clips.peek();
         float[] var6 = var5 == null
            ? new float[]{var1, var2, var3, var4}
            : new float[]{Math.max(var1, var5[0]), Math.max(var2, var5[1]), Math.min(var3, var5[2]), Math.min(var4, var5[3])};
         this.clips.push(var6);
         this.applyScissor(var6);
      }
   }

   private void applyScissor(float[] var1) {
      double var2 = var1[0] * this.u / this.densityX;
      double var4 = var1[1] * this.u / this.densityY;
      double var6 = var1[2] * this.u / this.densityX;
      double var8 = var1[3] * this.u / this.densityY;
      if (this.animating()) {
         float var10 = this.animScale();
         var2 = this.originX + (var2 - this.originX) * var10;
         var6 = this.originX + (var6 - this.originX) * var10;
         var4 = this.originY + (var4 - this.originY) * var10;
         var8 = this.originY + (var8 - this.originY) * var10;
      }

      Vector2f var17 = this.view.project(var2, var4);
      Vector2f var11 = this.view.project(var6, var8);
      int var12 = Minecraft.getInstance().getWindow().getHeight();
      int var13 = (int)Math.floor(Math.min(var17.x, var11.x));
      int var14 = (int)Math.ceil(Math.max(var17.x, var11.x));
      int var15 = (int)Math.floor(Math.min(var17.y, var11.y));
      int var16 = (int)Math.ceil(Math.max(var17.y, var11.y));
      RenderSystem.enableScissor(Math.max(0, var13), Math.max(0, var12 - var16), Math.max(0, var14 - var13), Math.max(0, var16 - var15));
   }

   protected void unclip() {
      if (!this.clips.isEmpty()) {
         this.clips.pop();
         if (this.clips.isEmpty()) {
            RenderSystem.disableScissor();
         } else {
            this.applyScissor(this.clips.peek());
         }
      }
   }

   private float[] cut(float var1, float var2, float var3, float var4) {
      float[] var5 = this.clips.peek();
      return var5 == null
         ? new float[]{var1, var2, var3, var4}
         : new float[]{Math.max(var1, var5[0]), Math.max(var2, var5[1]), Math.min(var3, var5[2]), Math.min(var4, var5[3])};
   }

   protected boolean over(float var1, float var2, float var3, float var4) {
      float[] var5 = this.cut(var1, var2, var3, var4);
      return this.layerEnabled && this.mx >= var5[0] && this.mx < var5[2] && this.my >= var5[1] && this.my < var5[3];
   }

   private AppWindow.Zone zone(float var1, float var2, float var3, float var4) {
      float[] var5 = this.cut(var1, var2, var3, var4);
      AppWindow.Zone var6 = new AppWindow.Zone();
      var6.x0 = var5[0];
      var6.y0 = var5[1];
      var6.x1 = var5[2];
      var6.y1 = var5[3];
      if (this.layerEnabled && var5[2] > var5[0] && var5[3] > var5[1]) {
         this.live.add(var6);
      }

      return var6;
   }

   protected int heldButton() {
      return this.down ? this.downButton : -1;
   }

   protected boolean isPressed(float var1, float var2, float var3, float var4) {
      float[] var5 = this.cut(var1, var2, var3, var4);
      return this.down
         && this.pressed != null
         && this.pressed.x0 == var5[0]
         && this.pressed.y0 == var5[1]
         && this.pressed.x1 == var5[2]
         && this.pressed.y1 == var5[3];
   }

   protected boolean click(float var1, float var2, float var3, float var4, Runnable var5) {
      AppWindow.Zone var6 = this.zone(var1, var2, var3, var4);
      var6.click = var5;
      return this.over(var1, var2, var3, var4);
   }

   protected boolean click(float var1, float var2, float var3, float var4, Runnable var5, Runnable var6) {
      AppWindow.Zone var7 = this.zone(var1, var2, var3, var4);
      var7.click = var5;
      var7.alt = var6;
      return this.over(var1, var2, var3, var4);
   }

   protected void absorb(float var1, float var2, float var3, float var4, Runnable var5) {
      AppWindow.Zone var6 = this.zone(var1, var2, var3, var4);
      var6.absorb = true;
      var6.click = var5;
   }

   protected void wheel(float var1, float var2, float var3, float var4, IntConsumer var5) {
      AppWindow.Zone var6 = this.zone(var1, var2, var3, var4);
      var6.wheel = var5;
      var6.absorb = false;
   }

   protected boolean button(String var1, float var2, float var3, float var4, float var5, int var6, int var7, int var8, float var9, Runnable var10) {
      boolean var11 = this.click(var2, var3, var4, var5, var10);
      boolean var12 = this.isPressed(var2, var3, var4, var5);
      float var13 = this.ease((var1.hashCode() * 31 + Math.round(var2)) * 31 + Math.round(var3 / 8.0F), var11);
      if (this.sheet) {
         this.sheetButton(var1, var2, var3, var4, var5, var6, var8, var9, var12, var13);
         return var11;
      } else {
         int var14 = var12 ? mix(var7, -16777216, 0.18F) : mix(var6, var7, var13);
         boolean var15 = luma(var14) > 0.56F;
         if (sandy(var14)) {
            this.sandBody(var2, var3, var4, var5, var14);
         } else {
            this.plate(var2, var3, var4, var5, 1, mix(mix(var14, var15 ? -16777216 : -1, var15 ? 0.35F : 0.16F), -2307672, var13 * 0.75F), var14);
         }

         boolean var16 = sandy(var14) && var5 - var3 >= 26.0F && var4 - var2 >= 90.0F;
         this.textMid(
            this.fit(var1, var9, Math.max(10.0F, var4 - var2 - (var16 ? 26 : 12))),
            (var2 + var4) / 2.0F,
            (var3 + var5) / 2.0F + (var12 ? 1 : 0),
            var9,
            var15 && luma(var8) > 0.45F ? -15068147 : var8,
            1
         );
         return var11;
      }
   }

   private static int calmFill(int var0) {
      int var1 = var0 >> 16 & 0xFF;
      int var2 = var0 >> 8 & 0xFF;
      int var3 = var0 & 0xFF;
      if (var1 >= 24 && var1 <= 96 && var1 >= var2 && var2 >= var3 && var1 - var3 <= 48) {
         float var4 = (var1 < 38 ? 23.0F : 23.0F + (var1 - 37) * 0.6F) / var1;
         return var0 & 0xFF000000 | Math.round(var1 * var4) << 16 | Math.round(var2 * var4) << 8 | Math.round(var3 * var4);
      } else {
         return var0;
      }
   }

   private static int calmEdge(int var0) {
      int var1 = var0 >> 16 & 0xFF;
      int var2 = var0 >> 8 & 0xFF;
      int var3 = var0 & 0xFF;
      return var1 >= 52 && var1 <= 110 && var1 >= var2 && var2 >= var3 && var1 - var3 <= 48
         ? var0 & 0xFF000000 | Math.round(var1 * 0.8F) << 16 | Math.round(var2 * 0.8F) << 8 | Math.round(var3 * 0.8F)
         : var0;
   }

   private void sheetButton(String var1, float var2, float var3, float var4, float var5, int var6, int var7, float var8, boolean var9, float var10) {
      int var11 = var6 >> 16 & 0xFF;
      int var12 = var6 >> 8 & 0xFF;
      int var13 = var6 & 0xFF;
      float var14 = (var2 + var4) / 2.0F;
      float var15 = (var3 + var5) / 2.0F + (var9 ? 1 : 0);
      float var16 = Math.max(10.0F, var4 - var2 - 12.0F);
      boolean var17 = sandy(var6) || luma(var6) > 0.24F && var12 > var13 * 1.25F && (var12 > var11 * 1.1F || var11 > 150 && var12 > 110);
      boolean var18 = var11 > var12 * 1.6F && var11 > var13 * 1.5F && var11 > 60;
      if (var17) {
         this.fill(var2, var3, var4, var5, var9 ? -4217476 : mix(-2307672, -990520, var10));
         this.textMid(this.fit(var1, var8, var16), var14, var15, var8, -15068147, 1);
      } else if (var18) {
         this.fill(var2, var3, var4, var5, mix(-14870251, -12968166, var10));
         this.outline(var2, var3, var4, var5, 1.0F, mix(-9553873, -2070182, var10));
         this.textMid(this.fit(var1, var8, var16), var14, var15, var8, mix(-2070182, -1, var10 * 0.7F), 1);
      } else {
         boolean var19 = luma(var6) > 0.235F;
         boolean var20 = Math.abs((var7 >> 16 & 0xFF) - (var7 & 0xFF)) < 56;
         this.fill(var2, var3, var4, var5, mix(var19 ? -13424358 : -14870251, var19 ? -12766686 : -13686752, var10));
         this.outline(var2, var3, var4, var5, 1.0F, var19 ? -4217476 : mix(-12963544, -4217476, var10));
         this.textMid(
            this.fit(var1, var8, var16), var14, var15, var8, var19 ? -990520 : (var20 ? (luma(var7) < 0.5F ? var7 : mix(-5003631, -923173, var10)) : var7), 1
         );
      }
   }

   protected float headline(String var1) {
      this.fill(0.0F, 0.01F, this.W, 62.0F, -15791094);
      this.fill(0.0F, 61.0F, this.W, 62.0F, -13423838);
      this.textMid(var1, 22.0F, 30.0F, 25.0F, -1055018, 0);
      return 22.0F + this.tw(var1, 25.0F) + 46.0F;
   }

   protected void headSay(String var1, float var2, float var3) {
      if (var1 != null && !var1.isEmpty() && var3 - var2 > 80.0F) {
         this.textMid(this.fit(var1, 16.0F, var3 - var2), var2, 31.0F, 16.0F, -6056318, 0);
      }
   }

   protected float words(String[] var1, String[] var2, int var3, IntConsumer var4, float var5, float var6) {
      float var7 = 18.0F;
      float var8 = 38.0F;
      float var9 = -var8;

      for (String var13 : var1) {
         var9 += this.tw(var13, var7) + var8;
      }

      while (var5 + var9 > var6 && var8 > 16.0F) {
         var8 -= 2.0F;
         var9 -= 2 * (var1.length - 1);
      }

      while (var5 + var9 > var6 && var7 > 13.0F) {
         var7 -= 0.5F;
         var9 = -var8;

         for (String var23 : var1) {
            var9 += this.tw(var23, var7) + var8;
         }
      }

      float var18 = 30.0F;
      float var20 = var5;
      float var22 = 0.0F;

      for (int var24 = 0; var24 < var1.length; var24++) {
         int var14 = var24;
         float var15 = this.tw(var1[var24], var7);
         boolean var16 = this.click(var5 - var8 / 2.0F, 0.0F, var5 + var15 + var8 / 2.0F, 62.0F, () -> {
            if (var14 != var3) {
               FLPVMenusDesign.playClickSound();
               var4.accept(var14);
            }
         });
         this.mark(var2[var24], var5 - var8 / 2.0F, 0.0F, var5 + var15 + var8 / 2.0F, 62.0F);
         this.textMid(var1[var24], var5, var18, var7, mix(-6056318, -1055018, this.ease(8300 + var24, var16 || var3 == var24)), 0);
         if (var3 == var24) {
            var20 = var5;
            var22 = var15;
         }

         var5 += var15 + var8;
      }

      float var25 = this.wordW < 0.0F ? 1.0F : 1.0F - (float)Math.exp(-this.dt * 16.0F);
      this.wordX = this.wordX + (var20 - this.wordX) * var25;
      this.wordW = Math.max(0.0F, this.wordW) + (var22 - Math.max(0.0F, this.wordW)) * var25;
      this.fill(this.wordX, 58.0F, this.wordX + this.wordW, 61.0F, -998837);
      return var5 - var8;
   }

   protected float headValue(String var1, String var2, int var3, float var4) {
      this.textMid(var1, var4, 22.0F, 18.0F, var3, 2);
      this.textMid(var2, var4, 43.0F, 14.0F, -8227222, 2);
      return var4 - Math.max(this.tw(var1, 18.0F), this.tw(var2, 14.0F)) - 30.0F;
   }

   protected float factLine(String var1, String var2, float var3, float var4, float var5, float var6, int var7, boolean var8) {
      float var9 = var4 + var6 / 2.0F;
      this.textMid(var1, var3, var9, 16.0F, -6056318, 0);
      this.textMid(this.fit(var2, 16.0F, var5 - var3 - this.tw(var1, 16.0F) - 14.0F), var5, var9, 16.0F, var7, 2);
      if (var8) {
         this.fill(var3, var4 + var6 - 1.0F, var5, var4 + var6, -13423838);
      }

      return var4 + var6;
   }

   protected boolean choice(String var1, float var2, float var3, float var4, float var5, boolean var6, float var7, Runnable var8) {
      boolean var9 = var8 != null && this.click(var2, var3, var4, var5, var8);
      float var10 = this.ease((var1.hashCode() * 31 + Math.round(var2)) * 31 + Math.round(var3 / 8.0F), var9);
      this.fill(var2, var3, var4, var5, mix(var6 ? -13424358 : -14870251, var6 ? -12766686 : -13686752, var10));
      this.outline(var2, var3, var4, var5, 1.0F, var6 ? -4217476 : mix(-12963544, -4217476, var10));
      this.textMid(
         this.fit(var1, var7, var4 - var2 - 10.0F),
         (var2 + var4) / 2.0F,
         (var3 + var5) / 2.0F,
         var7,
         var8 == null ? -9805742 : (var6 ? -990520 : mix(-5003631, -923173, var10)),
         1
      );
      return var9;
   }

   protected void scroller(float var1, float var2, float var3, float var4, float var5, float var6) {
      if (!(var5 <= var4)) {
         float var7 = var3 - var2;
         float var8 = Math.max(26.0F, var7 * var4 / var5);
         float var9 = var2 + (var7 - var8) * Math.max(0.0F, Math.min(1.0F, var6));
         this.fill(var1, var2, var1 + 3.0F, var3, -14015716);
         this.fill(var1, var9, var1 + 3.0F, var9 + var8, -10793409);
      }
   }

   protected void answerLine(String var1, boolean var2, long var3, float var5, float var6) {
      if (var1 != null && !var1.isEmpty() && var3 >= 0L && var3 <= 4500L) {
         float var7 = Math.min(1.0F, (float)var3 / 180.0F) * Math.min(1.0F, (float)(4500L - var3) / 400.0F);
         float var8 = Math.min(var6, this.tw(var1, 17.0F) + 54.0F);
         float var9 = this.H - 74.0F + (1.0F - var7) * 12.0F;
         int var10 = Math.round(var7 * 255.0F) << 24;
         this.fill(var5 - var8 / 2.0F, var9, var5 + var8 / 2.0F, var9 + 46.0F, var10 | 2235156);
         this.fill(var5 - var8 / 2.0F, var9, var5 - var8 / 2.0F + 4.0F, var9 + 46.0F, var10 | (var2 ? 9224303 : 14707034));
         this.textMid(this.fit(var1, 17.0F, var8 - 40.0F), var5 + 2.0F, var9 + 23.0F, 17.0F, var10 | 15722198, 1);
      }
   }

   protected boolean blink() {
      return (int)(this.time * 2.0) % 2 == 0;
   }

   protected void field(AppWindow.Field var1, float var2, float var3, float var4, float var5, float var6, int var7, int var8, int var9, int var10, int var11) {
      boolean var12 = this.playerFont;
      this.playerFont = var1.player;

      try {
         this.drawField(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11);
      } finally {
         this.playerFont = var12;
      }
   }

   private void drawField(AppWindow.Field var1, float var2, float var3, float var4, float var5, float var6, int var7, int var8, int var9, int var10, int var11) {
      boolean var12 = this.focus == var1;
      AppWindow.Zone var13 = this.zone(var2, var3, var4, var5);
      var13.field = var1;
      if (this.sheet) {
         var9 = -16053752;
         var10 = -12963544;
         var11 = -4217476;
      }

      this.pixelFill(var2, var3, var4, var5, 2, var9);
      this.pixelOutline(var2, var3, var4, var5, 2, var12 ? var11 : var10);
      float var14 = 10.0F;
      float var15 = var4 - var2 - var14 * 2.0F;
      float var16 = (var3 + var5) / 2.0F;
      if (var1.text.isEmpty() && !var12) {
         this.clip(var2 + 3.0F, var3 + 2.0F, var4 - 3.0F, var5 - 2.0F);
         this.textMid(this.sheet ? Calm.of(var1.hint) : var1.hint, var2 + var14, var16, var6, var8, 0);
         this.unclip();
      } else {
         this.asTyped = true;
         float var17 = this.tw(var1.text.substring(0, var1.cursor), var6);
         float var18 = Math.max(0.0F, var17 - var15 + 4.0F);
         this.clip(var2 + 3.0F, var3 + 2.0F, var4 - 3.0F, var5 - 2.0F);
         if (var12 && var1.cursor != var1.anchor) {
            float var19 = this.tw(var1.text.substring(0, Math.min(var1.cursor, var1.anchor)), var6);
            float var20 = this.tw(var1.text.substring(0, Math.max(var1.cursor, var1.anchor)), var6);
            this.fill(var2 + var14 + var19 - var18, var3 + 5.0F, var2 + var14 + var20 - var18, var5 - 5.0F, 1724493442);
         }

         this.textMid(var1.text, var2 + var14 - var18, var16, var6, var7, 0);
         if (var12 && this.blink()) {
            this.fill(var2 + var14 + var17 - var18, var3 + 7.0F, var2 + var14 + var17 - var18 + 1.5F, var5 - 7.0F, var7);
         }

         this.asTyped = false;
         this.unclip();
      }
   }

   protected boolean hasFocus(AppWindow.Field var1) {
      return this.focus == var1;
   }

   protected void focus(AppWindow.Field var1) {
      this.focus = var1;
   }

   protected void mark(String var1, float var2, float var3, float var4, float var5) {
      this.marks.put(var1, new float[]{(var2 + var4) / 2.0F, (var3 + var5) / 2.0F});
   }

   public float[] markPoint(String var1) {
      return this.marks.get(var1);
   }

   public void testClick(float var1, float var2, int var3) {
      double var4 = var1 * this.u / this.densityX;
      double var6 = var2 * this.u / this.densityY;
      this.mouseClicked(var4, var6, var3);
      this.mouseReleased(var4, var6, var3);
   }

   public void testClickMark(String var1) {
      float[] var2 = this.marks.get(var1);
      if (var2 != null) {
         this.testClick(var2[0], var2[1], 0);
      }
   }

   public void testType(String var1) {
      for (char var5 : var1.toCharArray()) {
         this.charTyped(var5, 0);
      }
   }

   public void testKey(int var1) {
      this.keyPressed(var1, 0, 0);
   }

   private float dx(double var1) {
      return (float)(var1 * this.densityX / this.u);
   }

   private float dy(double var1) {
      return (float)(var1 * this.densityY / this.u);
   }

   public boolean isMouseOver(double var1, double var3) {
      return var1 >= 0.0 && var1 < 800.0 && var3 >= 0.0 && var3 < 528.0;
   }

   private AppWindow.Zone topZone(float var1, float var2) {
      for (int var3 = this.zones.size() - 1; var3 >= 0; var3--) {
         AppWindow.Zone var4 = this.zones.get(var3);
         if (var4.wheel == null && var4.contains(var1, var2)) {
            return var4;
         }
      }

      return null;
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (this.inTransition()) {
         return true;
      } else {
         this.mx = this.dx(var1);
         this.my = this.dy(var3);
         AppWindow.Zone var6 = this.topZone(this.mx, this.my);
         this.down = true;
         this.downButton = var5;
         this.pressed = var6;
         if (var6 != null && var6.field != null && var5 == 0) {
            this.focus = var6.field;
            this.placeCaret(var6, this.mx);
         } else if ((var6 == null || !var6.absorb || var6.click != null) && (var6 == null || var6.field == null)) {
            this.focus = null;
         }

         return true;
      }
   }

   private void placeCaret(AppWindow.Zone var1, float var2) {
      boolean var3 = this.playerFont;
      this.playerFont = var1.field.player;

      try {
         this.placeCaretIn(var1, var2);
      } finally {
         this.playerFont = var3;
      }
   }

   private void placeCaretIn(AppWindow.Zone var1, float var2) {
      AppWindow.Field var3 = var1.field;
      float var4 = var1.x1 - var1.x0 - 16.0F;
      float var5 = this.tw(var3.text.substring(0, var3.cursor), 16.0F);
      float var6 = this.fieldSize(var3);
      var5 = this.tw(var3.text.substring(0, var3.cursor), var6);
      float var7 = Math.max(0.0F, var5 - var4 + 4.0F);
      float var8 = var2 - (var1.x0 + 8.0F) + var7;
      int var9 = var3.text.length();

      for (int var10 = 0; var10 <= var3.text.length(); var10++) {
         if (this.tw(var3.text.substring(0, var10), var6) >= var8) {
            var9 = var10;
            break;
         }
      }

      var3.move(var9, false);
   }

   protected float fieldSize(AppWindow.Field var1) {
      return 16.0F;
   }

   public boolean mouseReleased(double var1, double var3, int var5) {
      this.mx = this.dx(var1);
      this.my = this.dy(var3);
      AppWindow.Zone var6 = this.pressed;
      boolean var7 = this.down;
      this.down = false;
      this.pressed = null;
      if (!var7 || var6 == null) {
         return true;
      } else if (!var6.contains(this.mx, this.my)) {
         return true;
      } else {
         if (var5 == 0 && var6.click != null) {
            var6.click.run();
         } else if (var5 == 1 && var6.alt != null) {
            var6.alt.run();
         }

         return true;
      }
   }

   @Override
   public void mouseCaptureCancelled(double var1, double var3, int var5) {
      this.down = false;
      this.pressed = null;
   }

   public boolean mouseScrolled(double var1, double var3, double var5) {
      float var7 = this.dx(var1);
      float var8 = this.dy(var3);

      for (int var9 = this.zones.size() - 1; var9 >= 0; var9--) {
         AppWindow.Zone var10 = this.zones.get(var9);
         if (var10.wheel != null && var10.contains(var7, var8)) {
            var10.wheel.accept(var5 > 0.0 ? 1 : -1);
            return true;
         }
      }

      return false;
   }

   public void mouseMoved(double var1, double var3) {
      this.mx = this.dx(var1);
      this.my = this.dy(var3);
   }

   public boolean charTyped(char var1, int var2) {
      if (this.focus == null) {
         return false;
      } else {
         this.focus.insert(String.valueOf(var1));
         return true;
      }
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      AppWindow.Field var4 = this.focus;
      if (var4 == null) {
         return false;
      } else {
         boolean var5 = (var3 & 2) != 0;
         boolean var6 = (var3 & 1) != 0;
         switch (var1) {
            case 65:
               if (var5) {
                  var4.anchor = 0;
                  var4.cursor = var4.text.length();
               }
               break;
            case 67:
               if (var5 && var4.hasSelection()) {
                  Minecraft.getInstance().keyboardHandler.setClipboard(var4.selected());
               }
               break;
            case 86:
               if (var5) {
                  var4.insert(Minecraft.getInstance().keyboardHandler.getClipboard());
               }
               break;
            case 88:
               if (var5 && var4.hasSelection()) {
                  Minecraft.getInstance().keyboardHandler.setClipboard(var4.selected());
                  var4.deleteSelection();
               }
               break;
            case 257:
            case 335:
               if (var4.onEnter != null) {
                  var4.onEnter.run();
               }
               break;
            case 259:
               if (var4.hasSelection()) {
                  var4.deleteSelection();
               } else if (var4.cursor > 0) {
                  var4.text = var4.text.substring(0, var4.cursor - 1) + var4.text.substring(var4.cursor);
                  var4.cursor = var4.anchor = var4.cursor - 1;
               }
               break;
            case 261:
               if (var4.hasSelection()) {
                  var4.deleteSelection();
               } else if (var4.cursor < var4.text.length()) {
                  var4.text = var4.text.substring(0, var4.cursor) + var4.text.substring(var4.cursor + 1);
               }
               break;
            case 262:
               var4.move(var5 ? wordRight(var4) : var4.cursor + 1, var6);
               break;
            case 263:
               var4.move(var5 ? wordLeft(var4) : var4.cursor - 1, var6);
               break;
            case 268:
               var4.move(0, var6);
               break;
            case 269:
               var4.move(var4.text.length(), var6);
               break;
            default:
               return false;
         }

         return true;
      }
   }

   private static int wordLeft(AppWindow.Field var0) {
      int var1 = var0.cursor;

      while (var1 > 0 && var0.text.charAt(var1 - 1) == ' ') {
         var1--;
      }

      while (var1 > 0 && var0.text.charAt(var1 - 1) != ' ') {
         var1--;
      }

      return var1;
   }

   private static int wordRight(AppWindow.Field var0) {
      int var1 = var0.cursor;

      while (var1 < var0.text.length() && var0.text.charAt(var1) == ' ') {
         var1++;
      }

      while (var1 < var0.text.length() && var0.text.charAt(var1) != ' ') {
         var1++;
      }

      return var1;
   }

   @Override
   public boolean capturesKeyboard() {
      return this.focus != null;
   }

   @Override
   public boolean handleBack() {
      if (this.backInApp()) {
         return true;
      } else {
         this.startClosing();
         return true;
      }
   }

   protected boolean backInApp() {
      return false;
   }

   protected void closeApp() {
      this.startClosing();
   }

   public void setFocused(boolean var1) {
      this.focused = var1;
   }

   public boolean isFocused() {
      return this.focused;
   }

   @Override
   public void close() {
      this.onClosed();
   }

   public void filesDropped(List<Path> var1) {
   }

   protected void onClosed() {
   }

   public static final class Field {
      public String text = "";
      public int cursor;
      public int anchor;
      public String hint = "";
      public int max = 200;
      public boolean numeric;
      public Runnable onEnter;
      public boolean player;

      public Field(String var1, int var2) {
         this.hint = var1;
         this.max = var2;
      }

      public void set(String var1) {
         this.text = var1 == null ? "" : var1;
         this.cursor = this.anchor = this.text.length();
      }

      public void clear() {
         this.set("");
      }

      private boolean hasSelection() {
         return this.cursor != this.anchor;
      }

      private void deleteSelection() {
         int var1 = Math.min(this.cursor, this.anchor);
         int var2 = Math.max(this.cursor, this.anchor);
         this.text = this.text.substring(0, var1) + this.text.substring(var2);
         this.cursor = this.anchor = var1;
      }

      public void insert(String var1) {
         if (this.hasSelection()) {
            this.deleteSelection();
         }

         StringBuilder var2 = new StringBuilder();

         for (char var6 : var1.toCharArray()) {
            if (var6 >= ' ' && var6 != 127 && var6 != 167 && (!this.numeric || var6 >= '0' && var6 <= '9')) {
               var2.append(var6);
            }
         }

         int var7 = this.max - this.text.length();
         if (var7 > 0 && var2.length() != 0) {
            String var8 = var2.length() > var7 ? var2.substring(0, var7) : var2.toString();
            this.text = this.text.substring(0, this.cursor) + var8 + this.text.substring(this.cursor);
            this.cursor = this.anchor = this.cursor + var8.length();
         }
      }

      public String selected() {
         return this.hasSelection() ? this.text.substring(Math.min(this.cursor, this.anchor), Math.max(this.cursor, this.anchor)) : "";
      }

      private void move(int var1, boolean var2) {
         this.cursor = Math.max(0, Math.min(this.text.length(), var1));
         if (!var2) {
            this.anchor = this.cursor;
         }
      }
   }

   private static final class Zone {
      float x0;
      float y0;
      float x1;
      float y1;
      Runnable click;
      Runnable alt;
      IntConsumer wheel;
      AppWindow.Field field;
      boolean absorb;

      boolean contains(float var1, float var2) {
         return var1 >= this.x0 && var1 < this.x1 && var2 >= this.y0 && var2 < this.y1;
      }
   }
}
