package com.flpv.client;

import com.flpv.FLPV;
import com.flpv.FLPVSoundEvents;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

final class SideScene {
   private static final float W = 1920.0F;
   private static final float H = 1080.0F;
   private static final String DIR = "textures/gui/team/scene/";
   static final float STRIP0 = 0.424F;
   static final float STRIP1 = 0.576F;
   private static final float[][] LAMPS = new float[][]{{821.0F, 648.0F, 230.0F, 0.0F}, {1231.0F, 639.0F, 250.0F, 1.0F}, {1757.0F, 440.0F, 190.0F, 1.0F}};
   private static final float[][] EXHAUST = new float[][]{{330.0F, 500.0F, 0.0F}, {900.0F, 560.0F, 0.0F}, {1130.0F, 560.0F, 1.0F}, {1880.0F, 540.0F, 1.0F}};
   private static final String[][] MEN = new String[][]{{"nato_3", "nato_2", "nato_1"}, {"rf_3", "rf_2", "rf_1"}};
   private static final int ROWS = 16;
   private static final int SHELL_COLS = 8;
   private static final int SHELL_FRAMES = 48;
   private static final float SHELL_LIFE = 5.2F;
   private static final float SOUND_LATE = 0.42F;
   private static final float[][] FALL = new float[][]{
      {985.0F, 655.0F, 2.1F}, {640.0F, 640.0F, 1.7F}, {1075.0F, 640.0F, 1.5F}, {1660.0F, 630.0F, 1.8F}, {905.0F, 650.0F, 1.9F}, {330.0F, 630.0F, 1.6F}
   };
   private final List<SideScene.Shell> shells = new ArrayList<>();
   private float nextShell = 1.5F;
   private float light;
   private float jolt;
   private int fallen;
   static final float LEAVE = 2.9F;
   static final float SHOT = 0.5F;
   static final float HIT = 0.58F;
   private static final float[][] MUZZLE = new float[][]{{1310.0F, 385.5F}, {844.0F, 387.5F}};
   private static final float[][][] STRIKE = new float[][][]{
      {{1450.0F, 860.0F, 3.3F, 0.0F}, {1150.0F, 800.0F, 2.3F, 0.11F}, {1770.0F, 830.0F, 2.7F, 0.21F}},
      {{470.0F, 860.0F, 3.3F, 0.0F}, {770.0F, 800.0F, 2.3F, 0.11F}, {150.0F, 830.0F, 2.7F, 0.21F}}
   };
   private final List<SideScene.Shell> strikes = new ArrayList<>();
   private boolean fired;
   private final float[] soft = new float[3];
   private final float[] speed = new float[3];
   private static final int COLS = 48;
   private static final int LINES = 20;
   private final Map<String, float[]> at = new HashMap<>();
   private final Map<String, SideScene.Man> men = new HashMap<>();
   private final Map<String, SideScene.Man> turrets = new HashMap<>();
   private final Map<String, ResourceLocation> tex = new HashMap<>();
   private int rotorCols;
   private int rotorFrames;
   private boolean ok;
   private final float[] hover = new float[2];
   private final float[][] alert = new float[2][3];
   private final float[] turn = new float[2];
   private float mouseX;
   private float mouseY;
   private long began = -1L;
   private long last;
   private float t;
   private float dt;
   private float k;
   private float ox;
   private float oy;
   private float side;
   private Matrix4f pose;
   private static final int STRIP = 16777216;
   private final ConcurrentLinkedQueue<SideScene.Read> read = new ConcurrentLinkedQueue<>();
   private final AtomicLong heldBytes = new AtomicLong();
   private volatile boolean closed;
   private volatile Throwable broken;
   private SideScene.Read taking;
   private SideScene.Sheet sheet;
   private int row;
   private int missing;

   SideScene() {
      try (InputStreamReader var1 = new InputStreamReader(
            Minecraft.getInstance().getResourceManager().open(new ResourceLocation("flpv", "textures/gui/team/scene/scene.json")), StandardCharsets.UTF_8
         )) {
         JsonObject var2 = JsonParser.parseReader(var1).getAsJsonObject();

         for (String var6 : new String[]{"far", "ground", "nato", "rf", "heli"}) {
            this.at.put(var6, box(var2.getAsJsonArray(var6)));
         }

         JsonObject var13 = var2.getAsJsonObject("rotor");
         this.at.put("rotor", box(var13.getAsJsonArray("at")));
         this.rotorCols = var13.get("cols").getAsInt();
         this.rotorFrames = var13.get("frames").getAsInt();
         JsonObject var14 = var2.getAsJsonObject("men");
         JsonObject var15 = var2.getAsJsonObject("turrets");

         for (String var7 : var14.keySet()) {
            this.men.put(var7, this.sheet(var7, var14.getAsJsonObject(var7)));
         }

         for (String var19 : var15.keySet()) {
            this.turrets.put(var19, this.sheet(var19 + "_t", var15.getAsJsonObject(var19)));
         }

         for (String var9 : new String[]{"sky", "mist", "puffs", "glow", "far", "ground", "nato", "rf", "heli", "rotor", "blast"}) {
            this.texture(var9);
         }

         this.read();
      } catch (Throwable var12) {
         FLPV.LOGGER.warn("[FLPV] side scene: {}", var12.toString());
      }
   }

   private SideScene.Man sheet(String var1, JsonObject var2) {
      float[] var3 = box(var2.getAsJsonArray("at"));
      int var4 = var2.get("cols").getAsInt();
      int var5 = var2.get("frames").getAsInt();
      return new SideScene.Man(this.texture(var1), var3[0], var3[1], var3[2] - var3[0], var3[3] - var3[1], var4, (var5 + var4 - 1) / var4, var5);
   }

   private static float[] box(JsonArray var0) {
      return new float[]{var0.get(0).getAsFloat(), var0.get(1).getAsFloat(), var0.get(2).getAsFloat(), var0.get(3).getAsFloat()};
   }

   private ResourceLocation texture(String var1) {
      return this.tex.computeIfAbsent(var1, var0 -> new ResourceLocation("flpv", "textures/gui/team/scene/" + var0 + ".png"));
   }

   private void read() {
      ArrayList<Entry<String, ResourceLocation>> var1 = new ArrayList<>(new HashMap<>(this.tex).entrySet());
      var1.sort(Comparator.comparingInt(var0 -> var0.getKey().endsWith("_t") ? 0 : 1));
      this.missing = var1.size();
      AtomicInteger var2 = new AtomicInteger();
      ResourceManager var3 = Minecraft.getInstance().getResourceManager();

      for (int var4 = 0; var4 < 2; var4++) {
         Thread var5 = new Thread(() -> {
            int var4x;
            try {
               while (!this.closed && this.broken == null && (var4x = var2.getAndIncrement()) < var1.size()) {
                  try (InputStream var5x = var3.open((ResourceLocation)((Entry)var1.get(var4x)).getValue())) {
                     SideScene.Read var6 = new SideScene.Read((String)((Entry)var1.get(var4x)).getKey(), NativeImage.read(var5x));
                     this.heldBytes.addAndGet(var6.bytes());
                     this.read.add(var6);
                  }

                  while (this.heldBytes.get() > 75497472L && !this.closed) {
                     Thread.sleep(5L);
                  }
               }
            } catch (Throwable var10) {
               this.broken = var10;
            }

            if (this.closed) {
               this.drop();
            }
         }, "FLPV side scene " + var4);
         var5.setDaemon(true);
         var5.start();
      }
   }

   void load() {
      if (!this.ok && !this.closed && this.missing != 0) {
         try {
            if (this.broken != null) {
               throw new IllegalStateException(this.broken);
            }

            int var1 = 16777216;

            while (var1 > 0) {
               if (this.taking == null) {
                  this.taking = this.read.poll();
                  if (this.taking == null) {
                     return;
                  }

                  this.sheet = new SideScene.Sheet();
                  this.row = 0;
                  TextureUtil.prepareImage(this.sheet.getId(), this.taking.image.getWidth(), this.taking.image.getHeight());
               }

               NativeImage var2 = this.taking.image;
               int var3 = var2.getWidth();
               int var4 = Math.min(var2.getHeight() - this.row, Math.max(1, var1 / (var3 * 4)));
               this.sheet.bind();
               var2.upload(0, 0, this.row, 0, this.row, var3, var4, false, false);
               var1 -= var4 * var3 * 4;
               this.row += var4;
               if (this.row >= var2.getHeight()) {
                  Minecraft.getInstance().getTextureManager().register(this.tex.get(this.taking.name), this.sheet);
                  this.sheet.setFilter(true, false);
                  if (!this.taking.name.equals("sky") && !this.taking.name.equals("mist")) {
                     RenderSystem.texParameter(3553, 10242, 33071);
                  }

                  RenderSystem.texParameter(3553, 10243, 33071);
                  this.heldBytes.addAndGet(-this.taking.bytes());
                  var2.close();
                  this.taking = null;
                  this.sheet = null;
                  if (--this.missing == 0) {
                     this.ok = true;
                     return;
                  }
               }
            }
         } catch (RuntimeException var5) {
            FLPV.LOGGER.warn("[FLPV] side scene: {}", var5.toString());
            this.drop();
            this.closed = true;
         }
      }
   }

   private void drop() {
      SideScene.Read var1;
      while ((var1 = this.read.poll()) != null) {
         var1.image.close();
      }
   }

   boolean ready() {
      return this.ok;
   }

   void release() {
      this.closed = true;
      this.drop();
      if (this.taking != null) {
         this.taking.image.close();
         this.sheet.releaseId();
         this.taking = null;
      }

      for (ResourceLocation var2 : this.tex.values()) {
         Minecraft.getInstance().getTextureManager().release(var2);
      }

      this.tex.clear();
      this.ok = false;
   }

   float hover(boolean var1) {
      return Mth.clamp(this.soft[var1 ? 0 : 1], 0.0F, 1.0F);
   }

   private void spring(int var1, float var2, float var3) {
      float var4 = (float)Math.exp(-var3 * this.dt);
      float var5 = this.soft[var1] - var2;
      float var6 = (this.speed[var1] + var3 * var5) * this.dt;
      this.speed[var1] = (this.speed[var1] - var3 * var6) * var4;
      this.soft[var1] = var2 + (var5 + var6) * var4;
   }

   float time() {
      return this.t;
   }

   void draw(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, int var7, float var8) {
      long var9 = Util.getNanos();
      if (this.began < 0L) {
         this.began = var9;
         this.last = var9;
      }

      this.dt = Mth.clamp((float)(var9 - this.last) * 1.0E-9F, 0.0F, 0.1F);
      this.last = var9;
      this.t = (float)(var9 - this.began) * 1.0E-9F;
      float var11 = var7 < 0 ? 0.0F : var8 * 2.9F;
      if (var7 >= 0) {
         var6 = var7;
      }

      this.spring(2, var6 < 0 ? 0.0F : (var6 == 0 ? -1.0F : 1.0F), 5.5F);

      for (int var12 = 0; var12 < 2; var12++) {
         this.spring(var12, var6 == var12 ? 1.0F : 0.0F, 8.0F);
         this.hover[var12] = Mth.clamp(this.hover[var12] + (var6 == var12 ? this.dt / 0.28F : -this.dt / 0.35F), 0.0F, 1.0F);
         this.turn[var12] = Mth.clamp(
            this.turn[var12] + (var6 == var12 ? (var7 == var12 ? this.dt / 0.4F : (this.hover[var12] > 0.4F ? this.dt / 1.15F : 0.0F)) : -this.dt / 1.5F),
            0.0F,
            1.0F
         );

         for (int var13 = 0; var13 < 3; var13++) {
            float var14 = var13 == 1 ? 0.0F : (var13 == 0 ? 0.35F : 0.6F);
            this.alert[var12][var13] = Mth.clamp(
               this.alert[var12][var13] + (var6 == var12 ? (this.hover[var12] > var14 ? this.dt / 0.5F : 0.0F) : -this.dt / 0.75F), 0.0F, 1.0F
            );
         }
      }

      this.fire();
      if (var7 >= 0) {
         this.shoot(var7, var11);
      }

      float var19 = 1.0F - (float)Math.exp(-this.dt * 5.0F);
      this.mouseX = this.mouseX + (Mth.clamp((float)var4 / var2 * 2.0F - 1.0F, -1.0F, 1.0F) - this.mouseX) * var19;
      this.mouseY = this.mouseY + (Mth.clamp((float)var5 / var3 * 2.0F - 1.0F, -1.0F, 1.0F) - this.mouseY) * var19;
      this.k = Math.max(var2 / 1920.0F, var3 / 1080.0F);
      this.ox = (var2 - 1920.0F * this.k) / 2.0F;
      this.oy = (var3 - 1080.0F * this.k) * 0.82F;
      this.side = Mth.clamp((var2 / this.k / 2.0F - 24.0F) / 936.0F, 0.5F, 1.0F);
      if (var11 > 0.0F) {
         float var20 = 1.0F + 0.3F * ease(Math.min(1.0F, var11 / 2.7F));
         float var22 = var2 * (var7 == 0 ? 0.02F : 0.98F);
         float var15 = var3 * 0.74F;
         this.k *= var20;
         this.ox = var22 + (this.ox - var22) * var20;
         this.oy = var15 + (this.oy - var15) * var20;
      }

      this.ox = this.ox + this.jolt * (float)Math.sin(this.t * 53.0F) * this.k;
      this.oy = this.oy + this.jolt * (float)Math.sin(this.t * 67.0F + 1.0F) * this.k;
      this.pose = var1.pose().last().pose();
      var1.flush();
      var1.fill(0, 0, var2, var3, -13948888);
      var1.flush();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableDepthTest();
      RenderSystem.disableCull();

      try {
         RenderSystem.setShader(SoftTex::get);
         this.behind();
         if (var7 < 0) {
            for (int var21 = 0; var21 < 2; var21++) {
               this.half(var21, 0.0F);
            }
         } else {
            this.half(1 - var7, 0.0F);
            this.strike(1 - var7, var11 - 0.58F);
            this.half(var7, var11);
            this.muzzle(var7, var11 - 0.5F);
         }

         this.front();
      } finally {
         RenderSystem.defaultBlendFunc();
         RenderSystem.enableCull();
         RenderSystem.enableDepthTest();
      }

      this.shades(var1, var2, var3, var7, var11);
   }

   private void behind() {
      float var1 = -this.mouseX * 5.0F;
      float var2 = -this.mouseY * 3.0F;
      float var3 = 2520.0F;
      float var4 = 700.0F;
      float var5 = this.t * 0.0032F;
      this.quad("sky", -300.0F + var1, -14.0F + var2, var3, var4, var5, 0.0F, var5 + 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F);
      this.smoke(905.0F + var1 * 1.4F, 560.0F, 0.9F, 0.1F, 0);
      this.smoke(1610.0F + var1 * 1.4F, 545.0F, 1.1F, -0.07F, 5);
      this.flat("far", -this.mouseX * 9.0F, -this.mouseY * 4.0F, 1.03F, 1.0F);

      for (SideScene.Shell var7 : this.shells) {
         this.burst(var7, -this.mouseX * 10.0F);
      }

      this.mist(560.0F, 170.0F, this.t * 0.006F, 0.55F, 1.0F, -this.mouseX * 11.0F);
      this.helicopter();
      this.flat("ground", -this.mouseX * 14.0F, -this.mouseY * 6.0F, 1.035F, 1.0F);
   }

   private void half(int var1, float var2) {
      float var3 = this.hover(var1 == 0);
      float var4 = this.hover(var1 != 0);
      float var5 = ease(Mth.clamp((this.t - 0.05F) / 0.75F, 0.0F, 1.0F));
      float var6 = var1 == 0 ? -1.0F : 1.0F;
      float var7 = 0.8F + 0.24F * var3 - 0.1F * var4 + 0.22F * this.light;
      float var8 = var6 * 170.0F * (1.0F - var5);

      for (float[] var12 : EXHAUST) {
         if ((int)var12[2] == var1) {
            this.exhaust(var12[0] + var8 - this.mouseX * 15.0F, var12[1], var3, var6);
         }
      }

      float var23 = var3 * ((float)Math.sin(this.t * 61.0F) * 0.7F + (float)Math.sin(this.t * 47.0F) * 0.4F);
      float[] var26 = this.at.get(var1 == 0 ? "nato" : "rf");
      var23 -= 5.0F * (float)(Math.sin(Math.min(1.0F, this.hover[var1] * 1.2F) * Math.PI) * Math.exp(-this.turn[var1] * 6.0F));
      float var27 = var2 <= 0.5F ? 0.0F : (float)(Math.min(1.0F, (var2 - 0.5F) / 0.035F) * Math.exp(-(var2 - 0.5F) * 5.5F));
      var23 -= 5.0F * var27 * (float)Math.cos((var2 - 0.5F) * 17.0F);
      this.placed(var1 == 0 ? "nato" : "rf", var26, var8 - this.mouseX * 17.0F, var23 - this.mouseY * 7.0F, var7, var5);
      float var28 = (0.5F - 0.5F * (float)Math.cos(this.t * 0.75F + var1)) * (1.0F - Mth.clamp(var2 / 0.35F, 0.0F, 1.0F));
      float var13 = this.turn[var1] * (1.0F - 0.09F * var28) + (1.0F - this.turn[var1]) * 0.07F * var28;
      this.turret(this.turrets.get(var1 == 0 ? "nato" : "rf"), var13, var8 - this.mouseX * 17.0F + var6 * 15.0F * var27, var23 - this.mouseY * 7.0F, var7, var5);
      additive();

      for (float[] var17 : LAMPS) {
         if ((int)var17[3] == var1) {
            float var18 = var3 <= 0.0F ? 0.0F : (var3 < 0.75F ? ((int)(this.t * 23.0F) % 3 == 0 ? 0.35F : 1.0F) * var3 : 1.0F);
            float var19 = var5 * (0.28F + 0.72F * var18) * (0.96F + 0.04F * (float)Math.sin(this.t * 9.0F + var17[0]));
            float var20 = var17[2] * (0.62F + 0.55F * var18);
            float var21 = this.sx(var17[0]) + var8 - this.mouseX * 17.0F;
            float var22 = this.sy(var17[1]) + var23 - this.mouseY * 7.0F;
            this.quad("glow", var21 - var20 / 2.0F, var22 - var20 / 2.0F, var20, var20, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, 0.95F, 0.84F, var19, var19);
         }
      }

      RenderSystem.defaultBlendFunc();
      this.mist(800.0F, 150.0F, -this.t * 0.009F + var1 * 0.37F, 0.2F, var5, -this.mouseX * 20.0F);

      for (int var29 = 0; var29 < 3; var29++) {
         this.man(this.men.get(MEN[var1][var29]), var1, var29, var3, var7);
      }
   }

   private void front() {
      this.mist(905.0F, 220.0F, this.t * 0.013F, 0.3F, 1.0F, -this.mouseX * 40.0F);
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      BufferBuilder var1 = Tesselator.getInstance().getBuilder();
      var1.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

      for (int var2 = 0; var2 < 70; var2++) {
         float var3 = rnd(var2, 1);
         float var4 = rnd(var2, 2);
         float var5 = rnd(var2, 3);
         float var6 = 0.4F + var5;
         float var7 = 9.0F + 8.0F * var3;
         float var8 = (this.t / var7 + var4) % 1.0F;
         float var9 = (rnd(var2, 4) * 2100.0F + var8 * var7 * (26.0F + 44.0F * var3)) % 2100.0F
            - 90.0F
            + (float)Math.sin(this.t * (0.6F + var3) + var2) * 16.0F
            - this.mouseX * 34.0F * var6;
         float var10 = (1.0F - var8) * 1180.0F - 50.0F + (float)Math.cos(this.t * 0.8F + var2 * 2.0F) * 10.0F;
         boolean var11 = var2 % 7 == 0;
         float var12 = (var11 ? 2.6F : 3.4F) * var6;
         float var13 = Math.min(1.0F, Math.min(var8, 1.0F - var8) * 6.0F) * (var11 ? 0.55F + 0.45F * (float)Math.sin(this.t * 13.0F + var2 * 5.0F) : 0.34F);
         int var14 = Math.round(255.0F * Mth.clamp(var13, 0.0F, 1.0F)) << 24 | (var11 ? 16752714 : 13616828);
         float var15 = this.gx(var9);
         float var16 = this.gy(var10);
         float var17 = this.gx(var9 + var12);
         float var18 = this.gy(var10 + var12);
         var1.vertex(this.pose, var15, var18, 0.0F).color(var14).endVertex();
         var1.vertex(this.pose, var17, var18, 0.0F).color(var14).endVertex();
         var1.vertex(this.pose, var17, var16, 0.0F).color(var14).endVertex();
         var1.vertex(this.pose, var15, var16, 0.0F).color(var14).endVertex();
      }

      BufferUploader.drawWithShader(var1.end());
   }

   private void shades(GuiGraphics var1, int var2, int var3, int var4, float var5) {
      float var6 = 0.21F + 0.23F * this.soft[2];
      float var7 = 0.21F - 0.23F * this.soft[2];
      float var8 = 0.3F * ease(Mth.clamp((var5 - 0.1F) / 0.9F, 0.0F, 1.0F));
      float var9 = var5 <= 0.0F ? 0.0F : ease(Mth.clamp((var5 - 2.9F + 0.55F) / 0.5F, 0.0F, 1.0F)) * 2.0F;
      if (var4 == 0) {
         var7 += var8;
      } else if (var4 == 1) {
         var6 += var8;
      }

      float var10 = var4 == 0 ? 0.7F : 0.3F;
      var1.flush();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      BufferBuilder var11 = Tesselator.getInstance().getBuilder();
      var11.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

      for (int var12 = 0; var12 < 20; var12++) {
         for (int var13 = 0; var13 < 48; var13++) {
            for (int var14 = 0; var14 < 4; var14++) {
               float var15 = (var13 + (var14 != 1 && var14 != 2 ? 0 : 1)) / 48.0F;
               float var16 = (var12 + (var14 < 2 ? 1 : 0)) / 20.0F;
               float var17 = Math.abs(var15 * 2.0F - 1.0F);
               float var18 = 1.0F - Mth.clamp(var6 + (var7 - var6) * smooth(0.16F, 0.84F, var15), 0.0F, 1.0F);
               var18 *= (1.0F - 0.62F * smooth(0.72F, 1.0F, var16)) * (1.0F - 0.24F * smooth(0.22F, 0.0F, var16)) * (1.0F - 0.26F * smooth(0.72F, 1.0F, var17));
               if (var9 > 0.0F) {
                  float var19 = (var15 - var10) * 1.5F;
                  float var20 = var16 - 0.42F;
                  var18 *= 1.0F - Mth.clamp(var9 - 1.0F + Math.min(1.0F, (float)Math.sqrt(var19 * var19 + var20 * var20)), 0.0F, 1.0F);
               }

               var11.vertex(this.pose, var2 * var15, var3 * var16, 0.0F).color(shade(1.0F - var18)).endVertex();
            }
         }
      }

      BufferUploader.drawWithShader(var11.end());
   }

   private static int shade(float var0) {
      return Math.round(255.0F * Mth.clamp(var0, 0.0F, 1.0F)) << 24 | 591879;
   }

   private void shoot(int var1, float var2) {
      if (!(var2 < 0.5F)) {
         this.light = Math.max(this.light, (float)Math.exp(-(var2 - 0.5F) * 7.0F));
         this.jolt = this.jolt + (10.0F * (float)Math.exp(-(var2 - 0.5F) * 6.0F) + (var2 < 0.58F ? 0.0F : 8.0F * (float)Math.exp(-(var2 - 0.58F) * 3.6F)));
         if (!this.fired) {
            this.fired = true;
            ResourceLocation var3 = new ResourceLocation("ivf", var1 == 0 ? "abrams.cannon" : "t72.cannon");
            boolean var4 = Minecraft.getInstance().getSoundManager().getSoundEvent(var3) != null;
            sound(var4 ? SoundEvent.createVariableRangeEvent(var3) : (SoundEvent)FLPVSoundEvents.AIRSTRIKE_BOOM_MORTAR.get(), 1.0F, 0.4F);
         }

         if (!(var2 < 0.58F) && this.strikes.isEmpty()) {
            for (float[] var6 : STRIKE[var1]) {
               SideScene.Shell var7 = new SideScene.Shell();
               var7.x = this.sx(var6[0]);
               var7.y = this.sy(var6[1]);
               var7.size = var6[2] * (0.4F + 0.6F * this.side);
               var7.flip = this.strikes.size() == 1;
               var7.at = this.t + var6[3] - 0.09F;
               this.strikes.add(var7);
            }

            sound((SoundEvent)FLPVSoundEvents.AIRSTRIKE_BOOM_CORE.get(), 0.92F, 0.34F);
         }
      }
   }

   static void sound(SoundEvent var0, float var1, float var2) {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(var0, var1, var2));
   }

   private void strike(int var1, float var2) {
      if (!(var2 < 0.0F) && !this.strikes.isEmpty()) {
         for (int var3 = 0; var3 < this.strikes.size(); var3++) {
            if (var2 >= STRIKE[1 - var1][var3][3]) {
               this.burst(this.strikes.get(var3), -this.mouseX * 17.0F);
               this.fireball(this.strikes.get(var3), var2 - STRIKE[1 - var1][var3][3], var3 * 40);
            }
         }

         float var18 = this.strikes.get(0).x;
         float var4 = 760.0F;
         begin(this.texture("puffs"));
         BufferBuilder var5 = Tesselator.getInstance().getBuilder();

         for (int var6 = 0; var6 < 60; var6++) {
            float var7 = (var6 % 10 + rnd(var6, 61)) / 10.0F;
            float var8 = (var6 / 10 + rnd(var6, 62)) / 6.0F;
            float var9 = 1920.0F * (var1 == 1 ? 0.51F + 0.55F * var7 : 0.49F - 0.55F * var7);
            float var10 = 130.0F + 960.0F * var8;
            float var11 = (var9 - var18) / 760.0F;
            float var12 = (var10 - var4) / 760.0F;
            float var13 = (float)Math.sqrt(var11 * var11 + var12 * var12);
            float var14 = var2 - 0.17F - 0.55F * var13;
            if (!(var14 <= 0.0F)) {
               float var15 = 1.0F - (float)Math.exp(-var14 * 2.3F);
               float var16 = (float)Math.exp(-var14 * 4.2F) * Math.max(0.0F, 1.0F - 0.8F * var13);
               float var17 = 0.15F + 0.1F * rnd(var6, 64) + 0.05F * (1.0F - var8);
               this.puff(
                  var5,
                  var18 + (var9 - var18) * (0.55F + 0.45F * var15) - this.mouseX * 19.0F,
                  var4 + (var10 - var4) * (0.55F + 0.45F * var15) - 34.0F * var14,
                  (300.0F + 430.0F * var15) * (0.75F + 0.5F * rnd(var6, 63)),
                  var6 & 3,
                  rnd(var6, 65) * 6.28F + var14 * (rnd(var6, 66) - 0.5F) * 0.5F,
                  var17 + 0.75F * var16,
                  var17 * 0.96F + 0.42F * var16,
                  var17 * 0.92F + 0.16F * var16,
                  Math.min(1.0F, var14 * 4.5F) * 0.95F
               );
            }
         }

         BufferUploader.drawWithShader(var5.end());
      }
   }

   private void fireball(SideScene.Shell var1, float var2, int var3) {
      if (!(var2 > 0.75F)) {
         additive();
         begin(this.texture("puffs"));
         BufferBuilder var4 = Tesselator.getInstance().getBuilder();
         float var5 = 1.0F - (float)Math.exp(-var2 * 9.0F);
         float var6 = Math.min(1.0F, var2 / 0.55F);
         float var7 = Math.min(1.0F, var2 * 30.0F) * (1.0F - var6) * (1.0F - var6 * 0.5F);

         for (int var8 = 0; var8 < 18; var8++) {
            float var9 = rnd(var8, var3 + 91) * 6.28F;
            float var10 = var5 * var1.size * (12.0F + 62.0F * rnd(var8, var3 + 92));
            float var11 = Mth.clamp(1.15F - var6 * 1.3F - 0.35F * rnd(var8, var3 + 94), 0.0F, 1.0F);
            this.puff(
               var4,
               var1.x - this.mouseX * 17.0F + (float)Math.cos(var9) * var10 * 1.25F,
               var1.y - var1.size * (22.0F + 40.0F * var5) + (float)Math.sin(var9) * var10 * 0.8F,
               var1.size * (34.0F + 92.0F * var5) * (0.7F + 0.6F * rnd(var8, var3 + 93)),
               var8 & 3,
               var9 + var2 * 2.0F,
               1.0F,
               0.2F + 0.58F * var11 * var11,
               0.03F + 0.55F * var11 * var11 * var11,
               var7 * 0.8F
            );
         }

         BufferUploader.drawWithShader(var4.end());
         RenderSystem.defaultBlendFunc();
      }
   }

   private void muzzle(int var1, float var2) {
      if (!(var2 < 0.0F) && !(var2 > 1.5F)) {
         float var3 = var1 == 0 ? 1.0F : -1.0F;
         float var4 = this.sx(MUZZLE[var1][0]) - this.mouseX * 17.0F;
         float var5 = this.sy(MUZZLE[var1][1]) - this.mouseY * 7.0F;
         float var6 = (float)Math.exp(-var2 * 13.0F);
         begin(this.texture("puffs"));
         BufferBuilder var7 = Tesselator.getInstance().getBuilder();

         for (int var8 = 0; var8 < 26; var8++) {
            boolean var9 = var8 % 4 == 3;
            float var10 = (1.0F - (float)Math.exp(-var2 * (2.6F + 2.0F * rnd(var8, 71)))) * (var9 ? 120.0F : 90.0F + 330.0F * rnd(var8, 72));
            float var11 = var9 ? (var8 % 8 == 3 ? 1.35F : -1.35F) : (rnd(var8, 73) - 0.5F) * 0.55F;
            float var12 = 1.0F - var2 / 1.5F;
            float var13 = 46.0F + 250.0F * (float)Math.sqrt(var2) * (0.6F + 0.6F * rnd(var8, 74));
            float var14 = 0.42F + 0.16F * rnd(var8, 75);
            float var15 = (float)Math.exp(-var2 * 8.0F);
            this.puff(
               var7,
               var4 + var3 * (float)Math.cos(var11) * var10,
               var5 + (float)Math.sin(var11) * var10 * 0.8F - 46.0F * var2 * var2,
               var13,
               var8 & 3,
               rnd(var8, 76) * 6.28F + var2,
               Math.min(1.0F, var14 + 0.55F * var15),
               Math.min(1.0F, var14 * 0.97F + 0.34F * var15),
               Math.min(1.0F, var14 * 0.94F + 0.12F * var15),
               Math.min(1.0F, var2 * 22.0F) * var12 * var12 * 0.62F
            );
         }

         BufferUploader.drawWithShader(var7.end());
         if (!(var6 < 0.01F)) {
            additive();
            begin(this.texture("puffs"));

            for (int var16 = 0; var16 < 27; var16++) {
               float var18 = var16 % 9 / 8.0F;
               float var19 = 1.0F - 0.3F * (var16 / 9);
               float var20 = (150.0F - 82.0F * var18) * (0.75F + 5.0F * var2) * var19;
               float var21 = var3 * (10.0F + 330.0F * var18) * (0.8F + 3.0F * var2);
               this.puff(
                  var7,
                  var4 + var21,
                  var5 + (rnd(var16, 77) - 0.5F) * 26.0F * var18,
                  var20,
                  var16 & 3,
                  rnd(var16, 78) * 6.28F,
                  1.0F,
                  var16 < 9 ? 0.5F : (var16 < 18 ? 0.76F : 1.0F),
                  var16 < 9 ? 0.16F : (var16 < 18 ? 0.4F : 0.92F),
                  var6 * (1.0F - 0.55F * var18)
               );
            }

            BufferUploader.drawWithShader(var7.end());

            for (int var17 = 0; var17 < 3; var17++) {
               this.quad(
                  "glow",
                  var4 + var3 * 60.0F - 330.0F,
                  var5 - 270.0F,
                  660.0F,
                  540.0F,
                  0.0F,
                  0.0F,
                  1.0F,
                  1.0F,
                  1.0F,
                  0.9F - 0.1F * var17,
                  0.74F - 0.2F * var17,
                  var6,
                  var6
               );
            }

            this.quad("glow", var4 - 1250.0F, var5 - 950.0F, 2500.0F, 1900.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, 0.84F, 0.6F, var6, var6);
            RenderSystem.defaultBlendFunc();
         }
      }
   }

   void rays(GuiGraphics var1, float var2, float var3, float var4, int var5, float var6, float var7) {
      if (!(var6 <= 0.004F)) {
         this.pose = var1.pose().last().pose();
         var1.flush();
         RenderSystem.enableBlend();
         RenderSystem.disableDepthTest();
         RenderSystem.disableCull();
         additive();
         RenderSystem.setShader(GameRenderer::getPositionColorShader);
         BufferBuilder var8 = Tesselator.getInstance().getBuilder();
         var8.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
         int var9 = Math.round(255.0F * Mth.clamp(var6, 0.0F, 1.0F)) << 24 | var5 & 16777215;
         int var10 = var5 & 16777215;

         for (int var11 = 0; var11 < 18; var11++) {
            float var12 = var7 + var11 * 0.349066F;
            float var13 = 0.055F + 0.05F * rnd(var11, 81);
            float var14 = var4 * (0.72F + 0.28F * rnd(var11, 82));

            for (byte var15 = -1; var15 <= 1; var15 += 2) {
               var8.vertex(this.pose, var2, var3, 0.0F).color(var9).endVertex();
               var8.vertex(this.pose, var2 + (float)Math.cos(var12) * var14, var3 + (float)Math.sin(var12) * var14, 0.0F).color(var10).endVertex();
               var8.vertex(this.pose, var2 + (float)Math.cos(var12 + var15 * var13) * var14, var3 + (float)Math.sin(var12 + var15 * var13) * var14, 0.0F)
                  .color(var10)
                  .endVertex();
            }
         }

         BufferUploader.drawWithShader(var8.end());
         begin(this.texture("glow"));
         float var16 = var4 * 1.15F;
         float var17 = (var5 >> 16 & 0xFF) / 255.0F;
         float var18 = (var5 >> 8 & 0xFF) / 255.0F;
         float var19 = (var5 & 0xFF) / 255.0F;
         float var20 = Math.min(1.0F, var6 * 1.3F);
         var8.vertex(this.pose, var2 - var16, var3 + var16, 0.0F).uv(0.0F, 1.0F).color(var17, var18, var19, var20).endVertex();
         var8.vertex(this.pose, var2 + var16, var3 + var16, 0.0F).uv(1.0F, 1.0F).color(var17, var18, var19, var20).endVertex();
         var8.vertex(this.pose, var2 + var16, var3 - var16, 0.0F).uv(1.0F, 0.0F).color(var17, var18, var19, var20).endVertex();
         var8.vertex(this.pose, var2 - var16, var3 - var16, 0.0F).uv(0.0F, 0.0F).color(var17, var18, var19, var20).endVertex();
         BufferUploader.drawWithShader(var8.end());
         RenderSystem.defaultBlendFunc();
         RenderSystem.enableCull();
         RenderSystem.enableDepthTest();
      }
   }

   private void helicopter() {
      float[] var1 = this.at.get("heli");
      float[] var2 = this.at.get("rotor");
      float var3 = ease(Mth.clamp(this.t / 1.6F, 0.0F, 1.0F));
      float var4 = ease(this.hover[0]);
      float var5 = (float)Math.sin(this.t * 0.31F) * 34.0F - 260.0F * (1.0F - var3) - this.mouseX * 8.0F + 26.0F * var4;
      float var6 = (float)Math.sin(this.t * 0.83F) * 7.0F + (float)Math.sin(this.t * 0.37F) * 5.0F - this.mouseY * 4.0F + 10.0F * var4 + 24.0F;
      float var7 = (float)Math.sin(this.t * 0.31F + 1.2F) * 0.022F + 0.03F * var4;
      float var8 = (var1[0] + var1[2]) / 2.0F;
      float var9 = var2[1] + (var2[3] - var2[1]) * 0.6F;
      float var10 = 0.92F;
      this.turned("heli", var1, var5, var6, var7, var8, var9, 0.0F, 0.0F, 1.0F, 1.0F, var10);
      int var11 = (int)(this.t * 21.0F) % this.rotorFrames;
      int var12 = (this.rotorFrames + this.rotorCols - 1) / this.rotorCols;
      float var13 = (float)(var11 % this.rotorCols) / this.rotorCols;
      float var14 = (float)(var11 / this.rotorCols) / var12;
      this.turned("rotor", var2, var5, var6, var7, var8, var9, var13, var14, var13 + 1.0F / this.rotorCols, var14 + 1.0F / var12, var10);
   }

   private void fire() {
      if (this.t > this.nextShell) {
         SideScene.Shell var1 = new SideScene.Shell();
         float[] var2 = FALL[this.fallen < 1 ? 0 : 1 + (int)(rnd(this.fallen, 41) * (FALL.length - 1.001F))];
         var1.x = var2[0] + (rnd(this.fallen, 42) - 0.5F) * 90.0F;
         var1.y = var2[1];
         var1.size = var2[2] * (0.85F + 0.3F * rnd(this.fallen, 43));
         var1.flip = rnd(this.fallen, 44) > 0.5F;
         var1.at = this.t;
         this.shells.add(var1);
         this.nextShell = this.t + 4.6F + 4.6F * rnd(++this.fallen, 45);
      }

      this.light = 0.0F;
      this.jolt = 0.0F;

      for (SideScene.Shell var5 : this.shells) {
         float var3 = this.t - var5.at;
         this.light = Math.max(this.light, (float)Math.exp(-var3 * 4.2F) * Math.min(1.0F, var5.size / 1.9F));
         if (!(var3 < 0.42F)) {
            this.jolt = this.jolt + 3.2F * var5.size / 1.9F * (float)Math.exp(-(var3 - 0.42F) * 4.5F);
            if (!var5.heard) {
               var5.heard = true;
               Minecraft.getInstance()
                  .getSoundManager()
                  .play(SimpleSoundInstance.forUI((SoundEvent)FLPVSoundEvents.AIRSTRIKE_BOOM_DISTANT.get(), 0.85F + 0.2F * rnd(this.fallen, 46), 0.3F));
            }
         }
      }

      this.shells.removeIf(var1x -> this.t - var1x.at > 5.2F);
   }

   private void burst(SideScene.Shell var1, float var2) {
      float var3 = this.t - var1.at;
      float var4 = Mth.clamp((float)Math.sqrt(Math.max(0.0F, var3) / 5.2F) * 48.0F - 0.6F, 0.0F, 47.0F);
      float var5 = 240.0F * var1.size;
      float var6 = 288.0F * var1.size;
      float var7 = var1.x - var5 / 2.0F + var2;
      float var8 = var1.y - var6 + 12.0F * var1.size;
      int var9 = (int)var4;
      this.shell(var9, var7, var8, var5, var6, var1.flip, 1.0F);
      if (var9 + 1 < 48) {
         this.shell(var9 + 1, var7, var8, var5, var6, var1.flip, var4 - var9);
      }

      float var10 = (float)Math.exp(-var3 * 5.0F);
      additive();
      if (var10 > 0.02F) {
         float var11 = 560.0F * var1.size;
         this.quad(
            "glow",
            var1.x + var2 - var11,
            var1.y - 60.0F * var1.size - var11 * 0.8F,
            2.0F * var11,
            1.6F * var11,
            0.0F,
            0.0F,
            1.0F,
            1.0F,
            1.0F,
            0.8F,
            0.52F,
            0.75F * var10,
            0.75F * var10
         );
      }

      if (var3 < 2.0F) {
         for (int var19 = 0; var19 < 16; var19++) {
            float var12 = (rnd(var19, this.fallen + 50) - 0.5F) * 2.5F;
            float var13 = (240.0F + 330.0F * rnd(var19, this.fallen + 51)) * var1.size / 1.9F;
            float var14 = 3.0F + 5.0F * rnd(var19, this.fallen + 52);
            float var15 = 0.9F + 1.0F * rnd(var19, this.fallen + 53);
            if (!(var3 > var15)) {
               float var16 = 1.0F - var3 / var15;
               float var17 = var1.x + var2 + (float)Math.sin(var12) * var13 * var3;
               float var18 = var1.y - 20.0F - (float)Math.cos(var12) * var13 * var3 + 210.0F * var3 * var3;
               this.quad(
                  "glow",
                  var17 - var14 * 2.0F,
                  var18 - var14 * 2.0F,
                  var14 * 4.0F,
                  var14 * 4.0F,
                  0.0F,
                  0.0F,
                  1.0F,
                  1.0F,
                  1.0F,
                  0.55F + 0.3F * var16,
                  0.22F * var16,
                  var16,
                  var16
               );
            }
         }
      }

      RenderSystem.defaultBlendFunc();
   }

   private void shell(int var1, float var2, float var3, float var4, float var5, boolean var6, float var7) {
      if (!(var7 <= 0.01F)) {
         float var8 = 0.125F;
         float var9 = 0.16666667F;
         float var10 = var1 % 8 * var8;
         float var11 = var1 / 8 * var9;
         float var12 = var8 / 240.0F;
         float var13 = var9 / 288.0F;
         float var14 = var10 + var12;
         float var15 = var10 + var8 - var12;
         this.quad(
            "blast", var2, var3, var4, var5, var6 ? var15 : var14, var11 + var13, var6 ? var14 : var15, var11 + var9 - var13, 1.0F, 1.0F, 1.0F, var7, var7
         );
      }
   }

   private void turret(SideScene.Man var1, float var2, float var3, float var4, float var5, float var6) {
      if (var1 != null) {
         float var7 = Mth.clamp(var2, 0.0F, 1.0F) * (var1.frames - 1);
         float var8 = Math.min(1.0F, var5);
         float var9 = this.sx(var1.x) + var3;
         float var10 = this.sx(var1.x + var1.w) + var3;
         float var11 = this.sy(var1.y) + var4;
         float var12 = this.sy(var1.y + var1.h) + var4;

         for (int var13 = 0; var13 < 2; var13++) {
            int var14 = Math.min(var1.frames - 1, (int)var7 + var13);
            float var15 = var13 == 0 ? var6 : var6 * (var7 - (int)var7);
            float var16 = (float)(var14 % var1.cols) / var1.cols;
            float var17 = (float)(var14 / var1.cols) / var1.rows;
            float var18 = 0.5F / (var1.w * var1.cols);
            float var19 = 0.5F / (var1.h * var1.rows);
            if (!(var15 <= 0.01F)) {
               begin(var1.tex);
               BufferBuilder var20 = Tesselator.getInstance().getBuilder();
               float var21 = var16 + var18;
               float var22 = var16 + 1.0F / var1.cols - var18;
               float var23 = var17 + var19;
               float var24 = var17 + 1.0F / var1.rows - var19;
               var20.vertex(this.pose, this.gx(var9), this.gy(var12), 0.0F).uv(var21, var24).color(var8, var8, var8, var15).endVertex();
               var20.vertex(this.pose, this.gx(var10), this.gy(var12), 0.0F).uv(var22, var24).color(var8, var8, var8, var15).endVertex();
               var20.vertex(this.pose, this.gx(var10), this.gy(var11), 0.0F).uv(var22, var23).color(var8, var8, var8, var15).endVertex();
               var20.vertex(this.pose, this.gx(var9), this.gy(var11), 0.0F).uv(var21, var23).color(var8, var8, var8, var15).endVertex();
               BufferUploader.drawWithShader(var20.end());
            }
         }
      }
   }

   private void man(SideScene.Man var1, int var2, int var3, float var4, float var5) {
      if (var1 != null) {
         float var6 = ease(Mth.clamp((this.t - 0.28F - 0.11F * (2 - var3)) / 0.55F, 0.0F, 1.0F));
         if (!(var6 <= 0.0F)) {
            float var7 = Mth.clamp(this.alert[var2][var3], 0.0F, 1.0F) * (var1.frames - 1);
            this.man(var1, var2, var3, var5, var6, Math.min(var1.frames - 1, (int)var7));
            if (var7 - (int)var7 > 0.02F) {
               this.man(var1, var2, var3, var5, var6 * (var7 - (int)var7), Math.min(var1.frames - 1, (int)var7 + 1));
            }
         }
      }
   }

   private void man(SideScene.Man var1, int var2, int var3, float var4, float var5, int var6) {
      float var7 = ease(Mth.clamp((this.t - 0.28F - 0.11F * (2 - var3)) / 0.55F, 0.0F, 1.0F));
      float var8 = (float)(var6 % var1.cols) / var1.cols;
      float var9 = (float)(var6 / var1.cols) / var1.rows;
      float var10 = 1.0F / var1.cols;
      float var11 = 1.0F / var1.rows;
      float var12 = var2 * 3 + var3;
      float var13 = (float)Math.sin(this.t * (1.55F + 0.14F * var12) + var12 * 1.9F);
      float var14 = (float)Math.sin(this.t * (0.62F + 0.07F * var12) + var12 * 2.6F);
      float var15 = (float)Math.sin(this.t * (0.47F + 0.05F * var12) + var12);
      float var16 = 1.0F + 0.04F * ease(this.alert[var2][var3]);
      float var17 = 22.0F + 6.0F * var3;
      float var18 = var1.y + var1.h - 6.0F;
      float var19 = var1.x + var1.w / 2.0F;
      float var20 = (var2 == 0 ? -1 : 1) * 60.0F * (1.0F - var7) - this.mouseX * var17;
      float var21 = 26.0F * (1.0F - var7) - this.mouseY * var17 * 0.35F + 6.0F * ease(this.alert[var2][var3]);
      begin(var1.tex);
      BufferBuilder var22 = Tesselator.getInstance().getBuilder();
      float var23 = Math.min(1.0F, var4 * 1.05F);

      for (int var24 = 0; var24 < 16; var24++) {
         for (int var25 = 0; var25 < 4; var25++) {
            float var26 = (var24 + (var25 != 0 && var25 != 1 ? 0 : 1)) / 16.0F;
            float var27 = var25 != 1 && var25 != 2 ? 0.0F : 1.0F;
            float var28 = 1.0F - var26;
            float var29 = smooth(0.42F, 0.66F, var28);
            float var30 = smooth(0.7F, 0.86F, var28);
            float var31 = var1.x + var1.w * var27;
            float var32 = var1.y + var1.h * var26;
            var31 = var19 + (var31 - var19) * (1.0F + 0.006F * var13 * var29 * (1.0F - var30)) + 3.4F * var14 * var28 * var28 + 1.3F * var15 * var30;
            var32 = var32 - 2.5F * var13 * var29 - 0.8F * var15 * var30;
            var31 = var19 + (var31 - var19) * var16 + var20;
            var32 = var18 + (var32 - var18) * var16 + var21;
            float var33 = var8 + var10 * Mth.clamp(var27, 0.0015F, 0.9985F);
            float var34 = var9 + var11 * Mth.clamp(var26, 0.0015F, 0.9985F);
            var22.vertex(this.pose, this.gx(this.sx(var31)), this.gy(this.sy(var32)), 0.0F)
               .uv(var33, var34)
               .color(var23, var23, var23, var5)
               .endVertex();
         }
      }

      BufferUploader.drawWithShader(var22.end());
   }

   private void smoke(float var1, float var2, float var3, float var4, int var5) {
      begin(this.texture("puffs"));
      BufferBuilder var6 = Tesselator.getInstance().getBuilder();
      byte var7 = 22;

      for (int var8 = 0; var8 < var7; var8++) {
         float var9 = (this.t / 24.0F + (var8 + rnd(var8, var5)) / var7) % 1.0F;
         float var10 = var9 * 560.0F * var3;
         float var11 = (46.0F + 210.0F * var9) * var3 * (0.8F + 0.4F * rnd(var8, var5 + 1));
         float var12 = var1 + var4 * var10 * (1.0F + var9 * 1.6F) + (float)Math.sin(this.t * 0.23F + var8 * 1.7F) * 16.0F * var9;
         float var13 = Math.min(1.0F, var9 * 7.0F) * (1.0F - var9) * 0.62F;
         this.puff(
            var6,
            var12,
            var2 - var10,
            var11,
            var8 & 3,
            rnd(var8, var5 + 2) * 6.28F + this.t * (rnd(var8, var5 + 3) - 0.5F) * 0.18F,
            0.33F + 0.18F * var9,
            var13
         );
      }

      BufferUploader.drawWithShader(var6.end());
   }

   private void exhaust(float var1, float var2, float var3, float var4) {
      if (!(var3 <= 0.02F)) {
         begin(this.texture("puffs"));
         BufferBuilder var5 = Tesselator.getInstance().getBuilder();

         for (int var6 = 0; var6 < 12; var6++) {
            float var7 = (this.t / 2.6F + var6 / 12.0F) % 1.0F;
            float var8 = 34.0F + 150.0F * var7;
            this.puff(
               var5,
               var1 + var4 * 46.0F * var7 + (float)Math.sin(this.t * 0.9F + var6 * 2.1F) * 9.0F,
               var2 - 150.0F * var7,
               var8,
               var6 & 3,
               var6 * 1.3F + this.t * 0.3F,
               0.62F,
               var3 * Math.min(1.0F, var7 * 6.0F) * (1.0F - var7) * 0.42F
            );
         }

         BufferUploader.drawWithShader(var5.end());
      }
   }

   private void puff(BufferBuilder var1, float var2, float var3, float var4, int var5, float var6, float var7, float var8) {
      this.puff(var1, var2, var3, var4, var5, var6, var7, var7 * 0.97F, var7 * 0.95F, var8);
   }

   private void puff(BufferBuilder var1, float var2, float var3, float var4, int var5, float var6, float var7, float var8, float var9, float var10) {
      float var11 = (float)Math.cos(var6) * var4 / 2.0F;
      float var12 = (float)Math.sin(var6) * var4 / 2.0F;
      float var13 = var5 * 0.25F;
      float[][] var14 = new float[][]{{-1.0F, 1.0F}, {1.0F, 1.0F}, {1.0F, -1.0F}, {-1.0F, -1.0F}};

      for (float[] var18 : var14) {
         var1.vertex(this.pose, this.gx(var2 + var18[0] * var11 - var18[1] * var12), this.gy(var3 + var18[0] * var12 + var18[1] * var11), 0.0F)
            .uv(var13 + (var18[0] + 1.0F) * 0.125F, (var18[1] + 1.0F) / 2.0F)
            .color(var7, var8, var9, var10)
            .endVertex();
      }
   }

   private void mist(float var1, float var2, float var3, float var4, float var5, float var6) {
      this.quad("mist", -60.0F + var6, var1 - var2 / 2.0F, 2040.0F, var2, var3, 0.0F, var3 + 1.25F, 1.0F, 1.0F, 1.0F, 1.0F, var4 * var5, var4 * var5);
   }

   private void flat(String var1, float var2, float var3, float var4, float var5) {
      float[] var6 = this.at.get(var1);
      float var7 = 960.0F + (var6[0] - 960.0F) * var4 + var2;
      float var8 = 960.0F + (var6[2] - 960.0F) * var4 + var2;
      float var9 = 640.0F + (var6[1] - 640.0F) * var4 + var3;
      float var10 = 640.0F + (var6[3] - 640.0F) * var4 + var3;
      this.quad(var1, var7, var9, var8 - var7, var10 - var9, 0.0F, 0.0F, 1.0F, 1.0F, var5, var5, var5, 1.0F, 1.0F);
   }

   private void placed(String var1, float[] var2, float var3, float var4, float var5, float var6) {
      float var7 = Math.min(1.0F, var5);
      float var8 = this.sx(var2[0]) + var3;
      float var9 = this.sx(var2[2]) + var3;
      float var10 = this.sy(var2[1]) + var4;
      float var11 = this.sy(var2[3]) + var4;
      this.quad(var1, var8, var10, var9 - var8, var11 - var10, 0.0F, 0.0F, 1.0F, 1.0F, var7, var7, var7, var6, var6);
   }

   private void turned(
      String var1, float[] var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10, float var11, float var12
   ) {
      begin(this.texture(var1));
      BufferBuilder var13 = Tesselator.getInstance().getBuilder();
      float var14 = (float)Math.cos(var5);
      float var15 = (float)Math.sin(var5);
      float[][] var16 = new float[][]{
         {var2[0], var2[3], var8, var11}, {var2[2], var2[3], var10, var11}, {var2[2], var2[1], var10, var9}, {var2[0], var2[1], var8, var9}
      };

      for (float[] var20 : var16) {
         float var21 = var20[0] - var6;
         float var22 = var20[1] - var7;
         var13.vertex(
               this.pose, this.gx(this.sx(var6 + var21 * var14 - var22 * var15 + var3)), this.gy(this.sy(var7 + var21 * var15 + var22 * var14 + var4)), 0.0F
            )
            .uv(var20[2], var20[3])
            .color(var12, var12, var12, 1.0F)
            .endVertex();
      }

      BufferUploader.drawWithShader(var13.end());
   }

   private void quad(
      String var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12,
      float var13,
      float var14
   ) {
      begin(this.texture(var1));
      BufferBuilder var15 = Tesselator.getInstance().getBuilder();
      var15.vertex(this.pose, this.gx(var2), this.gy(var3 + var5), 0.0F).uv(var6, var9).color(var10, var11, var12, var14).endVertex();
      var15.vertex(this.pose, this.gx(var2 + var4), this.gy(var3 + var5), 0.0F).uv(var8, var9).color(var10, var11, var12, var14).endVertex();
      var15.vertex(this.pose, this.gx(var2 + var4), this.gy(var3), 0.0F).uv(var8, var7).color(var10, var11, var12, var13).endVertex();
      var15.vertex(this.pose, this.gx(var2), this.gy(var3), 0.0F).uv(var6, var7).color(var10, var11, var12, var13).endVertex();
      BufferUploader.drawWithShader(var15.end());
   }

   private static void begin(ResourceLocation var0) {
      RenderSystem.setShader(SoftTex::get);
      RenderSystem.setShaderTexture(0, var0);
      Tesselator.getInstance().getBuilder().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
   }

   private static void additive() {
      RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
   }

   private float gx(float var1) {
      return this.ox + var1 * this.k;
   }

   private float gy(float var1) {
      return this.oy + var1 * this.k;
   }

   private float sx(float var1) {
      return 960.0F + (var1 - 960.0F) * this.side;
   }

   private float sy(float var1) {
      return 950.0F + (var1 - 950.0F) * this.side;
   }

   private static float ease(float var0) {
      return var0 * var0 * (3.0F - 2.0F * var0);
   }

   private static float smooth(float var0, float var1, float var2) {
      return ease(Mth.clamp((var2 - var0) / (var1 - var0), 0.0F, 1.0F));
   }

   private static float rnd(int var0, int var1) {
      int var2 = var0 * 374761393 + var1 * 668265263;
      var2 = (var2 ^ var2 >>> 13) * 1274126177;
      return ((var2 ^ var2 >>> 16) & 65535) / 65536.0F;
   }

   private record Man(ResourceLocation tex, float x, float y, float w, float h, int cols, int rows, int frames) {
   }

   private record Read(String name, NativeImage image) {
      long bytes() {
         return 4L * this.image.getWidth() * this.image.getHeight();
      }
   }

   private static final class Sheet extends AbstractTexture {
      public void load(ResourceManager var1) {
      }
   }

   private static final class Shell {
      float x;
      float y;
      float size;
      float at;
      boolean flip;
      boolean heard;
   }
}
