package com.flpv.inbound.client.fx.layer;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.client.fx.smoke.SmokeGrid;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.ProfilerFiller;

public final class FxAtlas extends SimplePreparableReloadListener<NativeImage[]> {
   public static final FxAtlas INSTANCE = new FxAtlas();
   private static final int CELL = 64;
   private static final int COLS = 16;
   private static final int ROWS = 132;
   static final int WIDTH = 1024;
   static final int HEIGHT = 8448;
   public static final int FIREBALL_FRAMES = 48;
   public static final int FIREBALL_BURN = 32;
   public static final int BALL_FRAMES = 16;
   public static final int FIREBALL_SIZE = 256;
   private static final int PUFF_SIZE = 128;
   private static final int FIREBALL_ROW = 36;
   private static final int FIREBALL_FLOW_ROW = 84;
   public static final int FIREBALL_COLUMNS = 4;
   public static final float FIREBALL_U = 0.25F;
   public static final float FIREBALL_V = 0.030303031F;
   public static final float FIREBALL_TOP = 0.27272728F;
   public static final int FIREBALL_FLOW_COLUMNS = 8;
   public static final int FIREBALL_FLOW_SIZE = 128;
   public static final float FIREBALL_FLOW = 16.0F;
   public static final float FIREBALL_FLOW_U = 0.125F;
   public static final float FIREBALL_FLOW_V = 0.015151516F;
   public static final float FIREBALL_FLOW_TOP = 0.6363636F;
   public static final int MIPS = 4;
   private static final List<FxAtlas.Slot> SLOTS = new ArrayList<>();
   private static final FxAtlas.Sprite[] SMOKE = new FxAtlas.Sprite[16];
   private static final FxAtlas.Sprite[] FIRE = new FxAtlas.Sprite[8];
   private static final FxAtlas.Sprite[] PUFFS = new FxAtlas.Sprite[8];
   private static final FxAtlas.Sprite[] FIREBALL = new FxAtlas.Sprite[48];
   private static final FxAtlas.Sprite[] FIREBALL_MIRRORED = new FxAtlas.Sprite[48];
   private static final FxAtlas.Sprite RING;
   private static final FxAtlas.Sprite FLASH;
   private static final FxAtlas.Sprite GLOW;
   private static final FxAtlas.Sprite DISC;
   private static final FxAtlas.Sprite SPARK;
   private static final FxAtlas.Sprite FLAKE;
   private static final FxAtlas.Sprite PAPER;
   public static final int PUFF6_FRAMES = 16;
   public static final int PUFF6_COLUMNS = 8;
   public static final float PUFF6_TOP = 0.060606062F;
   public static final float PUFF6_STEP = 0.030303031F;
   public static final float PUFF6_U = 0.125F;
   public static final float PUFF6_V = 0.015151516F;
   public static final float PUFF6_FLOW = 32.0F;
   private static final FxAtlas.Sprite[] PUFF6 = new FxAtlas.Sprite[16];
   private static final FxAtlas.Sprite[] PUFF6_MIRRORED = new FxAtlas.Sprite[16];
   private static final FxAtlas.Sprite[] BALL = new FxAtlas.Sprite[16];
   private static final ResourceLocation BALL_LIGHT = Inbound.id("textures/fx/particle/ball.json");
   private static volatile float[] ballShown = linear(1.0F, 1.0F);
   private static final ResourceLocation FIREBALL_LIGHT = Inbound.id("textures/fx/particle/fireball.json");
   private static final ResourceLocation PUFF6_DATA = Inbound.id("textures/fx/particle/puff6.json");
   private static volatile FxAtlas.Fireball fireball = FxAtlas.Fireball.FALLBACK;
   private static volatile float[] puffGrowth = linear(1.0F, 3.0F);
   private static volatile float[] puffLight = new float[]{0.25F, 0.79F, 0.5F};
   public static final int SPRAY6_ROW = 24;
   private static final FxAtlas.Sprite[] SPRAY6;
   private static final FxAtlas.Sprite[] SPRAY6_MIRRORED;
   private static final ResourceLocation SPRAY6_DATA;
   private static volatile float[] sprayGrowth;
   static final FxAtlas.Clubs EJECT;
   static final FxAtlas.Clubs CRUSH;
   static final FxAtlas.Clubs AIR;
   private static volatile int sprayLast;
   private int id = -1;
   static final double TURBULENT = 0.6666666666666666;
   private static volatile int puffLast;
   private static final FxAtlas.Sprite WHITE;
   private static volatile float[] emission;
   static final int CELL4 = 4;
   static final int MEANS = 7;
   private static final int TW = 256;
   private static final int TH = 2112;

   public static FxAtlas.Sprite puff6(int var0, boolean var1) {
      return (var1 ? PUFF6_MIRRORED : PUFF6)[Mth.clamp(var0, 0, 15)];
   }

   public static FxAtlas.Sprite spray6(int var0, boolean var1) {
      return (var1 ? SPRAY6_MIRRORED : SPRAY6)[Mth.clamp(var0, 0, 15)];
   }

   private static FxAtlas.Clubs clubs(SmokeGrid.Look var0) {
      return switch (var0) {
         case EJECTA -> EJECT;
         case CRUSH -> CRUSH;
         case AIRBURST -> AIR;
         case SMOKE -> null;
      };
   }

   public static FxAtlas.Sprite club(SmokeGrid.Look var0, int var1, boolean var2) {
      FxAtlas.Clubs var3 = clubs(var0);
      return var3 == null ? puff6(var1, var2) : (var2 ? var3.mirrored : var3.frames)[Mth.clamp(var1, 0, 15)];
   }

   public static double lifeFrame(SmokeGrid.Look var0, double var1) {
      FxAtlas.Clubs var3 = clubs(var0);
      return var3 == null ? 0.0 : at(var3.life, Mth.clamp(var1, 0.0, 1.0), 0, 15);
   }

   public static double growthFrame(SmokeGrid.Look var0, double var1) {
      FxAtlas.Clubs var3 = clubs(var0);
      return var3 == null ? puffFrame(var1) : Math.min(at(var3.growth, var1, 0, 15), (double)var3.last);
   }

   static float[] parseLife(Reader var0) {
      return numbers(JsonParser.parseReader(var0).getAsJsonObject().getAsJsonArray("life"), 16);
   }

   public static double sprayFrame(double var0) {
      return Math.min(at(sprayGrowth, var0, 0, 15), (double)sprayLast);
   }

   public static FxAtlas.Sprite ball(float var0) {
      return BALL[Mth.clamp((int)(var0 * 16.0F), 0, 15)];
   }

   public static float ballLight(float var0) {
      return ballShown[Mth.clamp((int)(var0 * 16.0F), 0, 15)];
   }

   private FxAtlas() {
   }

   private static FxAtlas.Sprite slot(String var0, int var1, int var2, int var3, int var4) {
      SLOTS.add(new FxAtlas.Slot(Inbound.id("textures/" + var0 + ".png"), var1, var2, var3, var4));
      return new FxAtlas.Sprite(var1 / 1024.0F, var2 / 8448.0F, (var1 + var3) / 1024.0F, (var2 + var4) / 8448.0F);
   }

   public static FxAtlas.Sprite smoke(int var0) {
      return SMOKE[var0];
   }

   public static FxAtlas.Sprite fire(int var0) {
      return FIRE[var0];
   }

   public static FxAtlas.Sprite spark() {
      return SPARK;
   }

   public static FxAtlas.Sprite flake() {
      return FLAKE;
   }

   public static FxAtlas.Sprite paper() {
      return PAPER;
   }

   public static FxAtlas.Sprite flash() {
      return FLASH;
   }

   public static FxAtlas.Sprite ring() {
      return RING;
   }

   public static double fireballFrame(double var0, double var2, double var4) {
      return fireballFrameOf(fireball, var0, var2, var4);
   }

   static double fireballFrameOf(FxAtlas.Fireball var0, double var1, double var3, double var5) {
      byte var7 = 48;
      double var8 = at(var0.burn, 1.0, 0, var7 - 1);
      if (var1 < 1.0) {
         return Math.min(at(var0.burn, var1, 0, var7 - 1), var8);
      } else {
         int var10 = (int)Math.floor(var8);
         double var11 = at(var0.kelvin, var8);
         double var13 = 798.0;
         if (var5 > var13 && var11 > var13) {
            var3 = var13 + (var3 - var13) * (var11 - var13) / (var5 - var13);
         }

         if (var3 >= var11) {
            return var8;
         } else {
            int var15 = var10 + 1;
            if (var15 > var7 - 1) {
               return var7 - 1;
            } else {
               while (var15 < var7 - 1 && var0.kelvin[var15] > var3) {
                  var15++;
               }

               return var15 == var10 + 1
                  ? var8 + (var15 - var8) * (var11 - var3) / Math.max(var11 - var0.kelvin[var15], 1.0E-6)
                  : Math.min(
                     (double)(var7 - 1), var15 - 1 + (var0.kelvin[var15 - 1] - var3) / Math.max((double)(var0.kelvin[var15 - 1] - var0.kelvin[var15]), 1.0E-6)
                  );
            }
         }
      }
   }

   public static FxAtlas.Sprite fireballAt(double var0, boolean var2) {
      return (var2 ? FIREBALL_MIRRORED : FIREBALL)[Mth.clamp((int)var0, 0, 47)];
   }

   public static float fireballMix(double var0) {
      double var2 = Mth.clamp(var0, 0.0, 47.0);
      return (float)(var2 - Math.floor(var2));
   }

   public static float fireLightAt(double var0) {
      return (float)at(fireball.fire, var0);
   }

   public static double fireballHalf(double var0) {
      return at(fireball.half, var0);
   }

   public static double puffFrame(double var0) {
      return Math.min(at(puffGrowth, var0, 0, 15), (double)puffLast);
   }

   static int turbulentLast(float[] var0) {
      if (var0 != null && var0.length != 0) {
         int var1 = 0;

         for (int var2 = 1; var2 < var0.length; var2++) {
            if (var0[var2] > var0[var1]) {
               var1 = var2;
            }
         }

         for (int var3 = var1 + 1; var3 < var0.length; var3++) {
            if (var0[var3] < 0.6666666666666666 * var0[var1]) {
               return var3 - 1;
            }
         }

         return var0.length - 1;
      } else {
         return 15;
      }
   }

   private static double at(float[] var0, double var1) {
      double var3 = Math.max(0.0, Math.min((double)(var0.length - 1), var1));
      int var5 = Math.min(var0.length - 2, (int)var3);
      return var0[var5] + (var0[var5 + 1] - var0[var5]) * (var3 - var5);
   }

   private static double at(float[] var0, double var1, int var3, int var4) {
      if (var1 <= var0[0]) {
         return var3;
      } else {
         for (int var5 = 0; var5 < var0.length - 1; var5++) {
            if (var1 <= var0[var5 + 1]) {
               return var5 + (var1 - var0[var5]) / Math.max((double)(var0[var5 + 1] - var0[var5]), 1.0E-9);
            }
         }

         return var4;
      }
   }

   static FxAtlas.Fireball parseFire(Reader var0) {
      JsonObject var1 = JsonParser.parseReader(var0).getAsJsonObject();
      if (var1.has("flow") && var1.get("flow").getAsFloat() == 16.0F) {
         return new FxAtlas.Fireball(
            numbers(var1.getAsJsonArray("fire"), 48),
            numbers(var1.getAsJsonArray("burn"), 48),
            numbers(var1.getAsJsonArray("kelvin"), 48),
            numbers(var1.getAsJsonArray("half"), 48)
         );
      } else {
         throw new IllegalArgumentException("fireball flow " + var1.get("flow"));
      }
   }

   static float[] parseDetail(Reader var0) {
      JsonObject var1 = JsonParser.parseReader(var0).getAsJsonObject();
      return var1.has("detail") ? numbers(var1.getAsJsonArray("detail"), 16) : null;
   }

   static float[] parseGrowth(Reader var0) {
      return numbers(JsonParser.parseReader(var0).getAsJsonObject().getAsJsonArray("growth"), 16);
   }

   static float[] parseLight(Reader var0) {
      JsonObject var1 = JsonParser.parseReader(var0).getAsJsonObject();
      return new float[]{var1.get("flow").getAsFloat() / var1.get("tile").getAsFloat(), var1.get("front").getAsFloat(), var1.get("diffuse").getAsFloat()};
   }

   public static float[] puff6Light() {
      return puffLight;
   }

   private static float[] numbers(JsonArray var0, int var1) {
      if (var0 != null && var0.size() == var1) {
         float[] var2 = new float[var1];

         for (int var3 = 0; var3 < var1; var3++) {
            var2[var3] = var0.get(var3).getAsFloat();
         }

         return var2;
      } else {
         throw new IllegalArgumentException("frames " + (var0 == null ? 0 : var0.size()) + ", expected " + var1);
      }
   }

   private static float[] linear(float var0, float var1) {
      return linear(var0, var1, 16);
   }

   private static float[] linear(float var0, float var1, int var2) {
      float[] var3 = new float[var2];

      for (int var4 = 0; var4 < var3.length; var4++) {
         var3[var4] = var0 + (var1 - var0) * var4 / (var3.length - 1);
      }

      return var3;
   }

   public static FxAtlas.Sprite puff(int var0) {
      return PUFFS[var0];
   }

   public static FxAtlas.Sprite disc() {
      return DISC;
   }

   public static FxAtlas.Sprite white() {
      return WHITE;
   }

   public static FxAtlas.Sprite glow() {
      return GLOW;
   }

   public int id() {
      return this.id;
   }

   public NativeImage[] prepare(ResourceManager var1, ProfilerFiller var2) {
      int[][] var3 = new int[5][];

      for (int var4 = 0; var4 <= 4; var4++) {
         var3[var4] = new int[(1024 >> var4) * (8448 >> var4)];
      }

      for (FxAtlas.Slot var5 : SLOTS) {
         place(var1, var5, var3);
      }

      fireball = read(var1, FIREBALL_LIGHT, FxAtlas::parseFire, FxAtlas.Fireball.FALLBACK);
      puffGrowth = read(var1, PUFF6_DATA, FxAtlas::parseGrowth, linear(1.0F, 3.0F));
      puffLast = turbulentLast(read(var1, PUFF6_DATA, FxAtlas::parseDetail, (float[])null));
      sprayGrowth = read(var1, SPRAY6_DATA, FxAtlas::parseGrowth, linear(1.0F, 3.0F));
      sprayLast = turbulentLast(read(var1, SPRAY6_DATA, FxAtlas::parseDetail, (float[])null));

      for (FxAtlas.Clubs var7 : new FxAtlas.Clubs[]{EJECT, CRUSH, AIR}) {
         var7.life = read(var1, var7.data, FxAtlas::parseLife, linear(0.0F, 1.0F, 16));
         var7.growth = read(var1, var7.data, FxAtlas::parseGrowth, linear(1.0F, 3.0F, 16));
         var7.last = turbulentLast(read(var1, var7.data, FxAtlas::parseDetail, (float[])null));
      }

      ballShown = read(var1, BALL_LIGHT, var0 -> numbers(JsonParser.parseReader(var0).getAsJsonObject().getAsJsonArray("fire"), 16), linear(1.0F, 1.0F));
      puffLight = read(var1, PUFF6_DATA, FxAtlas::parseLight, new float[]{0.25F, 0.79F, 0.5F});
      emission = emissionTable(var3[0]);
      NativeImage[] var10 = new NativeImage[5];

      for (int var12 = 0; var12 <= 4; var12++) {
         var10[var12] = image(var3[var12], 1024 >> var12, 8448 >> var12);
      }

      return var10;
   }

   private static float[] emissionTable(int[] var0) {
      float[] var1 = new float[256];

      for (int var2 = 0; var2 < 256; var2++) {
         var1[var2] = (float)Math.pow(var2 / 255.0, 2.2);
      }

      float[] var12 = new float[3784704];

      for (int var3 = 0; var3 < 8448; var3++) {
         for (int var4 = 0; var4 < 1024; var4++) {
            int var5 = var0[var3 * 1024 + var4];
            int var6 = var5 >>> 24 & 0xFF;
            if (var6 != 0) {
               int var7 = var5 & 0xFF;
               int var8 = var5 >> 8 & 0xFF;
               int var9 = var5 >> 16 & 0xFF;
               int var10 = (var3 / 4 * 256 + var4 / 4) * 7;
               float var11 = var6 / 255.0F;
               var12[var10] += var11 * var1[Math.min(255, Math.round(255.0F * var7 / var6))];
               var12[var10 + 1] = var12[var10 + 1] + var11 * var1[Math.min(255, Math.round(255.0F * var8 / var6))];
               var12[var10 + 2] = var12[var10 + 2] + var11 * var1[Math.min(255, Math.round(255.0F * var9 / var6))];
               var12[var10 + 3] = var12[var10 + 3] + var1[var7];
               var12[var10 + 4] = var12[var10 + 4] + var1[var8];
               var12[var10 + 5] = var12[var10 + 5] + var1[var9];
               var12[var10 + 6] = var12[var10 + 6] + var11;
            }
         }
      }

      float[] var13 = new float[3799488];

      for (int var14 = 0; var14 < 2112; var14++) {
         for (int var15 = 0; var15 < 256; var15++) {
            int var16 = (var14 * 257 + var15 + 1) * 7;

            for (int var17 = 0; var17 < 7; var17++) {
               var13[var16 + var17] = var13[var16 - 7 + var17] + var12[(var14 * 256 + var15) * 7 + var17];
            }
         }
      }

      return var13;
   }

   static void emissionFrom(int[] var0) {
      emission = emissionTable(var0);
   }

   public static boolean means(float var0, float var1, float var2, float var3, float[] var4) {
      float[] var5 = emission;
      if (var5 == null) {
         return false;
      } else {
         int var6 = Mth.clamp((int)Math.floor(Math.min(var0, var2) * 256.0F + 0.001), 0, 255);
         int var7 = Mth.clamp((int)Math.floor(Math.min(var1, var3) * 2112.0F + 0.001), 0, 2111);
         int var8 = Mth.clamp((int)Math.ceil(Math.max(var0, var2) * 256.0F - 0.001), var6 + 1, 256);
         int var9 = Mth.clamp((int)Math.ceil(Math.max(var1, var3) * 2112.0F - 0.001), var7 + 1, 2112);
         float var10 = (var8 - var6) * (var9 - var7) * 16.0F;

         for (int var11 = 0; var11 < 7; var11++) {
            var4[var11] = 0.0F;
         }

         for (int var13 = var7; var13 < var9; var13++) {
            for (int var12 = 0; var12 < 7; var12++) {
               var4[var12] += var5[(var13 * 257 + var8) * 7 + var12] - var5[(var13 * 257 + var6) * 7 + var12];
            }
         }

         for (int var14 = 0; var14 < 7; var14++) {
            var4[var14] /= var10;
         }

         return true;
      }
   }

   public void apply(NativeImage[] var1, ResourceManager var2, ProfilerFiller var3) {
      if (this.id < 0) {
         this.id = TextureUtil.generateTextureId();
      }

      TextureUtil.prepareImage(this.id, 4, 1024, 8448);

      for (int var4 = 0; var4 < var1.length; var4++) {
         NativeImage var5 = var1[var4];
         var5.upload(var4, 0, 0, 0, 0, var5.getWidth(), var5.getHeight(), true, true, true, true);
      }
   }

   private static <T> T read(ResourceManager var0, ResourceLocation var1, Function<Reader, T> var2, T var3) {
      Optional var4 = var0.getResource(var1);
      if (var4.isPresent()) {
         try {
            Object var6;
            try (InputStreamReader var5 = new InputStreamReader(((Resource)var4.get()).open(), StandardCharsets.UTF_8)) {
               var6 = var2.apply(var5);
            }

            return (T)var6;
         } catch (IOException | RuntimeException var10) {
            Inbound.LOG.warn("{} could not be read: flipbook timing falls back to defaults", var1, var10);
            return (T)var3;
         }
      } else {
         Inbound.LOG.warn("{} not found: flipbook timing falls back to defaults", var1);
         return (T)var3;
      }
   }

   private static void place(ResourceManager var0, FxAtlas.Slot var1, int[][] var2) {
      Optional var3 = var0.getResource(var1.texture);
      if (var3.isEmpty()) {
         Inbound.LOG.warn("Effect texture {} not found: its slot stays empty", var1.texture);
      } else {
         int[] var4;
         try (InputStream var5 = ((Resource)var3.get()).open()) {
            NativeImage var6 = NativeImage.read(var5);

            try {
               var4 = fit(var6, var1.w, var1.h);
            } catch (Throwable var11) {
               if (var6 != null) {
                  try {
                     var6.close();
                  } catch (Throwable var10) {
                     var11.addSuppressed(var10);
                  }
               }

               throw var11;
            }

            if (var6 != null) {
               var6.close();
            }
         } catch (IOException | RuntimeException var13) {
            Inbound.LOG.warn("Effect texture {} could not be read: its slot stays empty", var1.texture, var13);
            return;
         }

         int var14 = var1.w;
         int var15 = var1.h;
         int var7 = 0;

         while (true) {
            put(var2[var7], 1024 >> var7, var1, var7, var4);
            if (var7 == 4) {
               return;
            }

            var4 = half(var4, var14, var15);
            var14 >>= 1;
            var15 >>= 1;
            var7++;
         }
      }
   }

   private static int[] fit(NativeImage var0, int var1, int var2) {
      int var3 = var0.getWidth();
      int var4 = var0.getHeight();
      int[] var5 = new int[var3 * var4];

      for (int var6 = 0; var6 < var4; var6++) {
         for (int var7 = 0; var7 < var3; var7++) {
            var5[var6 * var3 + var7] = premultiply(var0.getPixelRGBA(var7, var6));
         }
      }

      if (var3 == var1 && var4 == var2) {
         return var5;
      } else {
         int[] var9 = new int[var1 * var2];

         for (int var10 = 0; var10 < var2; var10++) {
            for (int var8 = 0; var8 < var1; var8++) {
               var9[var10 * var1 + var8] = sample(var5, var3, var4, (var8 + 0.5F) * var3 / var1 - 0.5F, (var10 + 0.5F) * var4 / var2 - 0.5F);
            }
         }

         return var9;
      }
   }

   private static void put(int[] var0, int var1, FxAtlas.Slot var2, int var3, int[] var4) {
      int var5 = Math.max(1, var2.w >> var3);
      int var6 = Math.max(1, var2.h >> var3);
      int var7 = var2.x >> var3;
      int var8 = var2.y >> var3;

      for (int var9 = 0; var9 < var6; var9++) {
         System.arraycopy(var4, var9 * var5, var0, (var8 + var9) * var1 + var7, var5);
      }
   }

   private static int premultiply(int var0) {
      int var1 = var0 >>> 24;
      int var2 = (var0 & 0xFF) * var1 / 255;
      int var3 = (var0 >> 8 & 0xFF) * var1 / 255;
      int var4 = (var0 >> 16 & 0xFF) * var1 / 255;
      return var1 << 24 | var4 << 16 | var3 << 8 | var2;
   }

   private static int sample(int[] var0, int var1, int var2, float var3, float var4) {
      int var5 = (int)Math.floor(var3);
      int var6 = (int)Math.floor(var4);
      float var7 = var3 - var5;
      float var8 = var4 - var6;
      int var9 = at(var0, var1, var2, var5, var6);
      int var10 = at(var0, var1, var2, var5 + 1, var6);
      int var11 = at(var0, var1, var2, var5, var6 + 1);
      int var12 = at(var0, var1, var2, var5 + 1, var6 + 1);
      int var13 = 0;

      for (byte var14 = 0; var14 < 32; var14 += 8) {
         float var15 = (var9 >>> var14 & 0xFF) * (1.0F - var7) + (var10 >>> var14 & 0xFF) * var7;
         float var16 = (var11 >>> var14 & 0xFF) * (1.0F - var7) + (var12 >>> var14 & 0xFF) * var7;
         var13 |= Math.round(var15 * (1.0F - var8) + var16 * var8) << var14;
      }

      return var13;
   }

   private static int at(int[] var0, int var1, int var2, int var3, int var4) {
      return var0[Mth.clamp(var4, 0, var2 - 1) * var1 + Mth.clamp(var3, 0, var1 - 1)];
   }

   private static int[] half(int[] var0, int var1, int var2) {
      int var3 = var1 >> 1;
      int var4 = var2 >> 1;
      int[] var5 = new int[var3 * var4];

      for (int var6 = 0; var6 < var4; var6++) {
         for (int var7 = 0; var7 < var3; var7++) {
            int var8 = 2 * var6 * var1 + 2 * var7;
            int var9 = var0[var8];
            int var10 = var0[var8 + 1];
            int var11 = var0[var8 + var1];
            int var12 = var0[var8 + var1 + 1];
            int var13 = 0;

            for (byte var14 = 0; var14 < 32; var14 += 8) {
               int var15 = (var9 >>> var14 & 0xFF) + (var10 >>> var14 & 0xFF) + (var11 >>> var14 & 0xFF) + (var12 >>> var14 & 0xFF);
               var13 |= (var15 + 2) / 4 << var14;
            }

            var5[var6 * var3 + var7] = var13;
         }
      }

      return var5;
   }

   private static NativeImage image(int[] var0, int var1, int var2) {
      NativeImage var3 = new NativeImage(var1, var2, false);

      for (int var4 = 0; var4 < var2; var4++) {
         for (int var5 = 0; var5 < var1; var5++) {
            var3.setPixelRGBA(var5, var4, var0[var4 * var1 + var5]);
         }
      }

      return var3;
   }

   static {
      for (int var0 = 0; var0 < SMOKE.length; var0++) {
         SMOKE[var0] = slot(String.format(Locale.ROOT, "fx/particle/smoke_%02d", var0), var0 * 64, 0, 64, 64);
      }

      for (int var7 = 0; var7 < FIRE.length; var7++) {
         FIRE[var7] = slot(String.format(Locale.ROOT, "fx/particle/fire_%02d", var7), var7 * 64, 64, 64, 64);
      }

      int var8 = FIRE.length * 64;
      FLASH = slot("fx/particle/flash", var8, 64, 64, 64);
      GLOW = slot("far/glow", var8 + 64, 64, 64, 64);
      DISC = slot("far/disc", var8 + 128, 64, 32, 32);
      SPARK = slot("fx/particle/spark", var8 + 128 + 32, 64, 16, 16);
      FLAKE = slot("fx/particle/flake", var8 + 192, 64, 16, 16);
      PAPER = slot("fx/particle/paper", var8 + 192 + 16, 64, 16, 16);
      FxAtlas.Sprite var1 = slot("nuke/puffs", 0, 128, 256, 128);
      float var2 = (var1.u1 - var1.u0) / 4.0F;
      float var3 = (var1.v1 - var1.v0) / 2.0F;

      for (int var4 = 0; var4 < PUFFS.length; var4++) {
         float var5 = var1.u0 + var4 % 4 * var2;
         float var6 = var1.v0 + var4 / 4 * var3;
         PUFFS[var4] = new FxAtlas.Sprite(var5, var6, var5 + var2, var6 + var3);
      }

      RING = slot("fx/particle/ring", 256, 128, 128, 128);

      for (int var9 = 0; var9 < 48; var9++) {
         FIREBALL[var9] = slot(String.format(Locale.ROOT, "fx/particle/fireball_%02d", var9), var9 % 4 * 256, 2304 + var9 / 4 * 256, 256, 256);
         slot(String.format(Locale.ROOT, "fx/particle/fireballv_%02d", var9), var9 % 8 * 128, 5376 + var9 / 8 * 128, 128, 128);
         FxAtlas.Sprite var13 = FIREBALL[var9];
         FIREBALL_MIRRORED[var9] = new FxAtlas.Sprite(var13.u1, var13.v0, var13.u0, var13.v1);
      }

      for (int var10 = 0; var10 < 16; var10++) {
         int var14 = var10 % 8 * 128;
         int var16 = 512 + var10 / 8 * 128;
         PUFF6[var10] = slot(String.format(Locale.ROOT, "fx/particle/puff6a_%02d", var10), var14, var16, 128, 128);
         PUFF6_MIRRORED[var10] = new FxAtlas.Sprite(PUFF6[var10].u1, PUFF6[var10].v0, PUFF6[var10].u0, PUFF6[var10].v1);
         slot(String.format(Locale.ROOT, "fx/particle/puff6b_%02d", var10), var14, var16 + 256, 128, 128);
         slot(String.format(Locale.ROOT, "fx/particle/puff6v_%02d", var10), var14, var16 + 512, 128, 128);
      }

      SPRAY6 = new FxAtlas.Sprite[16];
      SPRAY6_MIRRORED = new FxAtlas.Sprite[16];
      SPRAY6_DATA = Inbound.id("textures/fx/particle/spray6.json");
      sprayGrowth = linear(1.0F, 3.0F);

      for (int var11 = 0; var11 < 16; var11++) {
         int var15 = var11 % 8 * 128;
         int var17 = 1536 + var11 / 8 * 128;
         SPRAY6[var11] = slot(String.format(Locale.ROOT, "fx/particle/spray6a_%02d", var11), var15, var17, 128, 128);
         SPRAY6_MIRRORED[var11] = new FxAtlas.Sprite(SPRAY6[var11].u1, SPRAY6[var11].v0, SPRAY6[var11].u0, SPRAY6[var11].v1);
         slot(String.format(Locale.ROOT, "fx/particle/spray6b_%02d", var11), var15, var17 + 256, 128, 128);
         slot(String.format(Locale.ROOT, "fx/particle/spray6v_%02d", var11), var15, var17 + 512, 128, 128);
      }

      EJECT = new FxAtlas.Clubs("eject", 96);
      CRUSH = new FxAtlas.Clubs("crush", 108);
      AIR = new FxAtlas.Clubs("air", 120);
      sprayLast = 15;

      for (int var12 = 0; var12 < 16; var12++) {
         BALL[var12] = slot(String.format(Locale.ROOT, "fx/particle/ball_%02d", var12), var12 % 8 * 128, 1280 + var12 / 8 * 128, 128, 128);
      }

      puffLast = 15;
      WHITE = new FxAtlas.Sprite(
         (DISC.u0 + DISC.u1) / 2.0F - 9.765625E-4F,
         (DISC.v0 + DISC.v1) / 2.0F - 1.18371216E-4F,
         (DISC.u0 + DISC.u1) / 2.0F + 9.765625E-4F,
         (DISC.v0 + DISC.v1) / 2.0F + 1.18371216E-4F
      );
   }

   static final class Clubs {
      final String prefix;
      final int row;
      final FxAtlas.Sprite[] frames = new FxAtlas.Sprite[16];
      final FxAtlas.Sprite[] mirrored = new FxAtlas.Sprite[16];
      final ResourceLocation data;
      volatile float[] life = FxAtlas.linear(0.0F, 1.0F, 16);
      volatile float[] growth = FxAtlas.linear(1.0F, 3.0F, 16);
      volatile int last = 15;

      Clubs(String var1, int var2) {
         this.prefix = var1;
         this.row = var2;
         this.data = Inbound.id("textures/fx/particle/" + var1 + "6.json");

         for (int var3 = 0; var3 < 16; var3++) {
            int var4 = var3 % 8 * 128;
            int var5 = var2 * 64 + var3 / 8 * 128;
            this.frames[var3] = FxAtlas.slot(String.format(Locale.ROOT, "fx/particle/%s6a_%02d", var1, var3), var4, var5, 128, 128);
            this.mirrored[var3] = new FxAtlas.Sprite(this.frames[var3].u1, this.frames[var3].v0, this.frames[var3].u0, this.frames[var3].v1);
            FxAtlas.slot(String.format(Locale.ROOT, "fx/particle/%s6b_%02d", var1, var3), var4, var5 + 256, 128, 128);
            FxAtlas.slot(String.format(Locale.ROOT, "fx/particle/%s6v_%02d", var1, var3), var4, var5 + 512, 128, 128);
         }
      }
   }

   record Fireball(float[] fire, float[] burn, float[] kelvin, float[] half) {
      static final FxAtlas.Fireball FALLBACK = new FxAtlas.Fireball(
         FxAtlas.linear(1.0F, 1.0F, 48), FxAtlas.linear(0.0F, 2.0F, 48), FxAtlas.linear(1500.0F, 600.0F, 48), FxAtlas.linear(1.3F, 1.3F, 48)
      );
   }

   private record Slot(ResourceLocation texture, int x, int y, int w, int h) {
   }

   public record Sprite(float u0, float v0, float u1, float v1) {
      public float vMid() {
         return (this.v0 + this.v1) * 0.5F;
      }
   }
}
