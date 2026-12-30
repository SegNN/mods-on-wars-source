package com.fpsvo.client.menu;

import com.fpsvo.FPSVO;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.InputStream;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class SvoMenuScene {
   private static final int RED = 16747576;
   private static final int GREEN = 7602022;
   private static final SvoMenuScene.Place[] PLACES = new SvoMenuScene.Place[]{
      new SvoMenuScene.Place(
         new SvoMenuScene.Lamp[]{
            new SvoMenuScene.Lamp(0.146F, 0.5F, 0.16F, 0.5F, 7.0F, 0.7F),
            new SvoMenuScene.Lamp(0.468F, 0.507F, 0.11F, 0.45F, 9.0F, 0.7F),
            new SvoMenuScene.Lamp(0.337F, 0.237F, 0.1F, 0.26F, 2.4F, 0.4F),
            new SvoMenuScene.Lamp(0.428F, 0.233F, 0.08F, 0.22F, 3.0F, 0.4F)
         },
         new float[][]{{0.775F, 0.5F, 0.06F, 0.2F}, {0.872F, 0.56F, 0.05F, 0.16F}},
         new SvoMenuScene.Way[]{
            new SvoMenuScene.Way(0.156F, 0.481F, 0.396F, 0.407F, 16747576),
            new SvoMenuScene.Way(0.167F, 0.463F, 0.448F, 0.38F, 16747576),
            new SvoMenuScene.Way(0.469F, 0.481F, 0.219F, 0.389F, 7602022),
            new SvoMenuScene.Way(0.219F, 0.477F, 0.469F, 0.435F, 16747576),
            new SvoMenuScene.Way(0.458F, 0.481F, 0.198F, 0.435F, 7602022)
         },
         new float[]{0.04F, 0.5F, 0.495F, 1.0F},
         new float[]{0.52F, 0.45F, 1.0F, 0.16F},
         14081780,
         0.8F,
         0.34F
      ),
      new SvoMenuScene.Place(
         new SvoMenuScene.Lamp[]{
            new SvoMenuScene.Lamp(0.091F, 0.43F, 0.34F, 0.07F, 0.7F, 0.8F),
            new SvoMenuScene.Lamp(0.514F, 0.54F, 0.035F, 0.3F, 1.3F, 0.3F),
            new SvoMenuScene.Lamp(0.66F, 0.535F, 0.035F, 0.3F, 1.3F, 0.3F)
         },
         new float[][]{{0.782F, 0.55F, 0.06F, 0.22F}, {0.912F, 0.6F, 0.05F, 0.17F}},
         new SvoMenuScene.Way[]{
            new SvoMenuScene.Way(0.02F, 0.5F, 0.36F, 0.33F, 16747576),
            new SvoMenuScene.Way(0.03F, 0.49F, 0.3F, 0.27F, 16747576),
            new SvoMenuScene.Way(0.45F, 0.47F, 0.08F, 0.33F, 7602022)
         },
         new float[]{0.02F, 0.42F, 0.5F, 0.55F},
         new float[]{0.32F, 0.35F, 0.8F, 0.3F},
         16772060,
         0.75F,
         0.3F
      ),
      new SvoMenuScene.Place(
         new SvoMenuScene.Lamp[]{
            new SvoMenuScene.Lamp(0.414F, 0.634F, 0.1F, 0.22F, 1.1F, 0.5F), new SvoMenuScene.Lamp(0.646F, 0.49F, 0.05F, 0.3F, -1.1F, 0.0F)
         },
         new float[][]{{0.778F, 0.55F, 0.065F, 0.22F}, {0.943F, 0.62F, 0.055F, 0.17F}},
         new SvoMenuScene.Way[]{new SvoMenuScene.Way(0.02F, 0.52F, 0.3F, 0.4F, 16747576), new SvoMenuScene.Way(0.3F, 0.5F, 0.02F, 0.37F, 7602022)},
         new float[]{0.02F, 0.3F, 0.52F, 0.45F},
         new float[]{0.92F, 1.5F, 1.9F, 0.62F},
         15134458,
         0.88F,
         0.26F
      ),
      new SvoMenuScene.Place(
         new SvoMenuScene.Lamp[]{
            new SvoMenuScene.Lamp(0.84F, 0.64F, 0.15F, 0.55F, 8.0F, 0.8F),
            new SvoMenuScene.Lamp(0.865F, 0.4F, 0.11F, 0.4F, 6.0F, 0.6F),
            new SvoMenuScene.Lamp(0.03F, 0.25F, 0.16F, 0.3F, 5.0F, 0.6F)
         },
         new float[][]{{0.762F, 0.55F, 0.06F, 0.2F}, {0.935F, 0.6F, 0.05F, 0.17F}},
         new SvoMenuScene.Way[]{
            new SvoMenuScene.Way(0.25F, 0.56F, 0.42F, 0.07F, 16747576),
            new SvoMenuScene.Way(0.255F, 0.56F, 0.335F, 0.04F, 16747576),
            new SvoMenuScene.Way(0.535F, 0.51F, 0.4F, 0.05F, 7602022),
            new SvoMenuScene.Way(0.53F, 0.51F, 0.455F, 0.03F, 7602022)
         },
         new float[]{0.18F, 0.56F, 0.52F, 1.0F},
         new float[]{0.46F, 0.4F, 0.9F, 0.2F},
         12241128,
         0.7F,
         0.34F
      )
   };
   static final int COUNT = PLACES.length;
   private static final float[][] ROTOR = new float[][]{{-0.050175F, -0.205111F, 0.084029F}, {-0.083207F, 0.100574F, 0.020387F}, {0.0F, -0.14064F, 0.087174F}};
   private static ShaderInstance shader;
   private static SvoMenuScene.Pic[] pics;
   private static volatile NativeImage heliImage;
   private static int heliId;
   private static int first = -1;
   private static int lastStroke = -2;
   private static ExecutorService reader;
   private static boolean broken;
   private static long lastDraw;
   private static long epoch;
   private static double before;
   private static double boomAt = -9.0;
   private static double nextFlash;
   private static double nextBurst;
   private static float mx;
   private static float my;
   private static final float[] boom = new float[4];
   private static final SvoMenuScene.Shot[] shots = new SvoMenuScene.Shot[]{
      new SvoMenuScene.Shot(), new SvoMenuScene.Shot(), new SvoMenuScene.Shot(), new SvoMenuScene.Shot()
   };
   private static final Random random = new Random();

   private SvoMenuScene() {
   }

   @SubscribeEvent
   public static void registerShaders(RegisterShadersEvent var0) {
      try {
         var0.registerShader(
            new ShaderInstance(var0.getResourceProvider(), new ResourceLocation("fpsvo", "menu_scene"), DefaultVertexFormat.POSITION_TEX), var0x -> shader = var0x
         );
      } catch (Exception var2) {
         FPSVO.LOGGER.error("fpsvo: the backgrounds of the menu stand still: their shader did not load", var2);
      }
   }

   private static NativeImage read(String var0) {
      try {
         NativeImage var2;
         try (InputStream var1 = SvoMenuScene.class.getResourceAsStream("/assets/fpsvo/textures/gui/menu/" + var0)) {
            var2 = var1 == null ? null : NativeImage.read(var1);
         }

         return var2;
      } catch (Throwable var6) {
         FPSVO.LOGGER.warn("fpsvo: the picture {} of the menu was not read: {}", var0, var6.toString());
         return null;
      }
   }

   private static void ask(int var0) {
      SvoMenuScene.Pic var1 = pics[var0];
      if (!var1.asked) {
         var1.asked = true;
         if (reader == null) {
            reader = Executors.newSingleThreadExecutor(var0x -> {
               Thread var1x = new Thread(var0x, "fpsvo-menu-pictures");
               var1x.setDaemon(true);
               var1x.setPriority(2);
               return var1x;
            });
         }

         reader.execute(() -> {
            if (heliImage == null && heliId == 0) {
               heliImage = read("heli.png");
            }

            NativeImage var2 = read("scene_" + (var0 + 1) + "_map.jpg");
            var1.img = read("scene_" + (var0 + 1) + ".jpg");
            var1.map = var2;
            var1.read = true;
         });
      }
   }

   private static int upload(NativeImage var0) {
      int var1 = TextureUtil.generateTextureId();
      TextureUtil.prepareImage(var1, var0.getWidth(), var0.getHeight());
      var0.upload(0, 0, 0, 0, 0, var0.getWidth(), var0.getHeight(), true, true, false, true);
      return var1;
   }

   private static void takeOne() {
      if (heliImage != null && heliId == 0) {
         heliId = upload(heliImage);
         heliImage = null;
      }

      for (SvoMenuScene.Pic var3 : pics) {
         if (var3.read && !var3.ready() && var3.img != null && var3.map != null) {
            var3.imgId = upload(var3.img);
            var3.mapId = upload(var3.map);
            var3.img = var3.map = null;
            return;
         }
      }
   }

   private static void free() {
      if (pics != null) {
         for (SvoMenuScene.Pic var3 : pics) {
            if (var3.imgId != 0) {
               TextureUtil.releaseTextureId(var3.imgId);
            }

            if (var3.mapId != 0) {
               TextureUtil.releaseTextureId(var3.mapId);
            }

            NativeImage var4 = var3.img;
            NativeImage var5 = var3.map;
            if (var4 != null) {
               var4.close();
            }

            if (var5 != null) {
               var5.close();
            }
         }

         if (heliId != 0) {
            TextureUtil.releaseTextureId(heliId);
         }

         heliId = 0;
         pics = null;
      }
   }

   public static void idleTick() {
      if (pics != null && Util.getMillis() - lastDraw >= 5000L) {
         for (SvoMenuScene.Pic var3 : pics) {
            if (var3.asked && !var3.read) {
               return;
            }
         }

         free();
      }
   }

   static void begin(int var0) {
      first = var0;
   }

   static String state() {
      double var0 = SvoMenuTrack.now();
      return String.format(
         Locale.ROOT,
         "track %.2f s, background %d, next %.2f, loud %.2f, stroke %d, ready %s",
         var0,
         place(var0, 0) + 1,
         SvoMenuTrack.coming(var0),
         SvoMenuTrack.loud(var0),
         SvoMenuTrack.stroke(var0),
         ready()
      );
   }

   static int ready() {
      int var0 = 0;
      if (pics != null) {
         for (SvoMenuScene.Pic var4 : pics) {
            if (var4.ready()) {
               var0++;
            }
         }
      }

      return var0;
   }

   private static int place(double var0, int var2) {
      if (first < 0) {
         SvoLastSeen.Data var3 = SvoLastSeen.get();
         first = Math.floorMod(var3.starts++, COUNT);
         SvoLastSeen.save();
      }

      return Math.floorMod(first + SvoMenuTrack.scene(var0) + var2, COUNT);
   }

   static boolean paint(GuiGraphics var0, float var1, float var2) {
      long var3 = Util.getMillis();
      if (pics == null) {
         pics = new SvoMenuScene.Pic[COUNT];

         for (int var5 = 0; var5 < COUNT; var5++) {
            pics[var5] = new SvoMenuScene.Pic();
         }

         epoch = var3;
         nextBurst = 0.0;
         nextFlash = 0.0;
         before = 0.0;
         boomAt = -9.0;

         for (SvoMenuScene.Shot var8 : shots) {
            var8.way = null;
         }
      }

      lastDraw = var3;
      double var20 = SvoMenuTrack.now();
      double var21 = (var3 - epoch) / 1000.0 + 40.0;
      int var9 = place(var20, 0);
      int var10 = place(var20, 1);
      ask(var9);
      ask(var10);
      if (pics[var10].read) {
         for (int var11 = 0; var11 < COUNT; var11++) {
            ask(var11);
         }
      }

      takeOne();
      float var22 = (float)Math.max(0.0, Math.min(0.1, var21 - before));
      before = var21;
      mx = mx + (Mth.clamp(var1, -1.0F, 1.0F) - mx) * (1.0F - (float)Math.exp(-var22 * 2.8F));
      my = my + (Mth.clamp(var2, -1.0F, 1.0F) - my) * (1.0F - (float)Math.exp(-var22 * 2.8F));
      if (!pics[var9].ready()) {
         if (!pics[var10].ready()) {
            return false;
         }

         var9 = var10;
      }

      var0.flush();
      float var12 = var9 != var10 && pics[var10].ready() ? SvoMenuTrack.coming(var20) : 0.0F;

      try {
         RenderSystem.disableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.disableCull();
         if (!broken && shader != null) {
            events(var12 > 0.5F ? var10 : var9, var20, var21);
            live(var9, 1.0F, var20, var21, SvoMenuTrack.share(var20));
            if (var12 > 0.0F) {
               live(var10, var12, var20, var21, 0.0F);
            }
         } else {
            still(var0, var9, 1.0F);
            if (var12 > 0.0F) {
               still(var0, var10, var12);
            }
         }
      } catch (Throwable var17) {
         broken = true;
         FPSVO.LOGGER.error("fpsvo: the backgrounds of the menu stand still: they failed to draw", var17);
      } finally {
         RenderSystem.enableCull();
         RenderSystem.depthMask(true);
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      }

      return true;
   }

   private static void events(int var0, double var1, double var3) {
      SvoMenuScene.Place var5 = PLACES[var0];
      float var6 = SvoMenuTrack.loud(var1);
      int var7 = SvoMenuTrack.stroke(var1);
      boolean var8 = var7 != lastStroke && lastStroke != -2 && var7 >= 0;
      lastStroke = var7;
      if (var8 || var3 >= nextFlash) {
         float var9 = var8 ? 0.55F + 0.75F * SvoMenuTrack.strength(var7) : 0.25F + 0.35F * random.nextFloat();
         boom[0] = var5.boom[0] + random.nextFloat() * (var5.boom[1] - var5.boom[0]);
         boom[1] = var5.boom[2] + (random.nextFloat() - 0.5F) * 0.04F;
         boom[2] = 0.05F + random.nextFloat() * 0.06F + (var8 ? 0.05F : 0.0F);
         boom[3] = var9 * var5.boom[3];
         boomAt = var3;
         nextFlash = var3 + 2.2 + random.nextDouble() * 5.0 * (1.2 - var6);
      }

      if (var3 >= nextBurst) {
         SvoMenuScene.Way var13 = var5.ways[random.nextInt(var5.ways.length)];
         float var10 = (random.nextFloat() - 0.5F) * 0.03F;
         int var11 = 2 + random.nextInt(3);

         for (int var12 = 0; var12 < var11; var12++) {
            shots[var12].way = var13;
            shots[var12].from = var3 + var12 * 0.11;
            shots[var12].lean = var10 + (random.nextFloat() - 0.5F) * 0.006F;
         }

         nextBurst = var3 + 0.9 + random.nextDouble() * (3.4 - 2.6 * var6);
      }
   }

   private static void set(String var0, float var1, float var2, float var3, float var4) {
      shader.safeGetUniform(var0).set(var1, var2, var3, var4);
   }

   private static float play(double var0) {
      return (float)(Math.sin(var0) * 0.5 + Math.sin(var0 * 2.37 + 1.3) * 0.3 + Math.sin(var0 * 5.11 + 4.0) * 0.2);
   }

   private static void live(int var0, float var1, double var2, double var4, float var6) {
      SvoMenuScene.Place var7 = PLACES[var0];
      Window var8 = Minecraft.getInstance().getWindow();
      float var9 = (float)Math.max(1, var8.getWidth()) / Math.max(1, var8.getHeight()) * 9.0F / 16.0F;
      float var10 = SvoMenuTrack.loud(var2);
      float var11 = SvoMenuTrack.bass(var2);
      float var12 = SvoMenuTrack.ring(var2);
      float var13 = Math.min(1.0F, var9);
      float var14 = Math.min(1.0F, 1.0F / var9);
      float var15 = var6 * var6 * (3.0F - 2.0F * var6);
      float var16 = var0 % 2 == 0 ? 0.972F - 0.026F * var15 : 0.946F + 0.026F * var15;
      set("View", (mx * 0.85F + (float)Math.sin(var4 * 0.23) * 0.3F) * 0.013F, (my * 0.55F + (float)Math.cos(var4 * 0.19) * 0.22F) * 0.013F, var7.still, var1);
      set("Crop", 0.5F + (1.0F - var13) * 0.3F, 0.5F, var13 * var16, var14 * var16);
      set("Clock", (float)(var4 % 3600.0), var10, var12, 1.7777778F);

      for (int var17 = 0; var17 < 4; var17++) {
         SvoMenuScene.Lamp var18 = var17 < var7.lamps.length ? var7.lamps[var17] : null;
         float var19 = 0.0F;
         if (var18 != null) {
            var19 = var18.speed < 0.0F
               ? (Math.floorMod((long)(var4 * -var18.speed * 10.0), 10L) < 2L ? var18.power * 2.0F : -var18.power)
               : var18.power * (play(var4 * var18.speed + var17 * 2.0) * 0.5F * (1.0F + var11 * var18.bass) + var12 * 0.45F * var18.bass);
         }

         set("Lamp" + var17, var18 == null ? 0.0F : var18.u, var18 == null ? 0.0F : var18.v, var18 == null ? 1.0F : var18.r, var19);
         SvoMenuScene.Shot var20 = shots[var17];
         float var21 = var20.way == null ? 1.0F : (float)((var4 - var20.from) * 1.7);
         if (!(var21 <= 0.0F) && !(var21 >= 1.0F)) {
            float var22 = Math.min(1.0F, var21 + 0.13F);
            float var23 = var20.way.x1 - var20.way.x0;
            float var24 = var20.way.y1 - var20.way.y0 + var20.lean;
            float var25 = (1.0F - var21 * var21 * var21) * 1.1F;
            set("Shot" + var17, var20.way.x0 + var23 * var22, var20.way.y0 + var24 * var22, var20.way.x0 + var23 * var21, var20.way.y0 + var24 * var21);
            set(
               "Tint" + var17,
               (var20.way.colour >> 16 & 0xFF) / 255.0F * var25,
               (var20.way.colour >> 8 & 0xFF) / 255.0F * var25,
               (var20.way.colour & 0xFF) / 255.0F * var25,
               0.13F
            );
         } else {
            set("Shot" + var17, 0.0F, 0.0F, 0.0F, 0.0F);
            set("Tint" + var17, 0.0F, 0.0F, 0.0F, 0.0F);
         }
      }

      for (int var26 = 0; var26 < 2; var26++) {
         set("Man" + var26, var7.men[var26][0], var7.men[var26][1], var7.men[var26][2], var7.men[var26][3]);
      }

      set("Boom", boom[0], boom[1], boom[2], (float)(boom[3] * Math.exp(-Math.max(0.0, var4 - boomAt) * 5.5)));
      boolean var27 = var0 == 3;
      set("Beam0", 0.252F, 0.575F, (float)(Math.sin(var4 * 0.21) * 0.55 + 0.1), var27 ? 0.26F + 0.16F * var10 : 0.0F);
      set("Beam1", 0.535F, 0.555F, (float)(Math.sin(var4 * 0.17 + 2.0) * 0.5 - 0.22), var27 ? 0.22F + 0.16F * var10 : 0.0F);
      set("Snow", var7.snow[0], var7.snow[1], var7.snow[2], var7.snow[3]);
      set("SnowCol", (var7.snowColour >> 16 & 0xFF) / 255.0F, (var7.snowColour >> 8 & 0xFF) / 255.0F, (var7.snowColour & 0xFF) / 255.0F, var7.snowPower);
      set("RotA", ROTOR[0][0], ROTOR[0][1], ROTOR[0][2], (float)(-(var4 * 8.0 % (Math.PI * 2))));
      set("RotB", ROTOR[1][0], ROTOR[1][1], ROTOR[1][2], var0 == 2 ? 1.0F : 0.0F);
      set("RotC", ROTOR[2][0], ROTOR[2][1], ROTOR[2][2], 0.0F);
      float var28 = (float)(var4 % 26.0 / 19.0);
      float var29 = var0 == 1 && heliId != 0 && var28 < 1.2F ? 0.036F : 0.0F;
      float var30 = (float)Math.sin(var4 * 0.9) * 0.004F;
      set("Fly0", 0.86F - var28 * 0.98F, 0.105F + var28 * 0.07F + var30, var29, var29 * 16.0F / 9.0F * 120.0F / 320.0F);
      set("Fly1", 0.945F - var28 * 0.98F, 0.07F + var28 * 0.066F - var30, var29 * 0.8F, var29 * 0.8F * 16.0F / 9.0F * 120.0F / 320.0F);
      set("Haze", 0.9F, 0.64F, 0.5F, 0.34F);
      shader.setSampler("Img", pics[var0].imgId);
      shader.setSampler("Map", pics[var0].mapId);
      shader.setSampler("Heli", heliId);
      RenderSystem.setShader(() -> shader);
      BufferBuilder var31 = Tesselator.getInstance().getBuilder();
      var31.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
      var31.vertex(-1.0, -1.0, 0.0).uv(0.0F, 1.0F).endVertex();
      var31.vertex(1.0, -1.0, 0.0).uv(1.0F, 1.0F).endVertex();
      var31.vertex(1.0, 1.0, 0.0).uv(1.0F, 0.0F).endVertex();
      var31.vertex(-1.0, 1.0, 0.0).uv(0.0F, 0.0F).endVertex();
      BufferUploader.drawWithShader(var31.end());
   }

   private static void still(GuiGraphics var0, int var1, float var2) {
      float var3 = var0.guiWidth();
      float var4 = var0.guiHeight();
      float var5 = var3 / Math.max(1.0F, var4) * 9.0F / 16.0F;
      float var6 = Math.min(1.0F, var5) / 2.0F;
      float var7 = Math.min(1.0F, 1.0F / var5) / 2.0F;
      float var8 = 0.5F + (0.5F - var6) * 0.6F;
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShader(GameRenderer::getPositionTexShader);
      RenderSystem.setShaderTexture(0, pics[var1].imgId);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, var2);
      Matrix4f var9 = var0.pose().last().pose();
      BufferBuilder var10 = Tesselator.getInstance().getBuilder();
      var10.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
      var10.vertex(var9, 0.0F, var4, 0.0F).uv(var8 - var6, 0.5F + var7).endVertex();
      var10.vertex(var9, var3, var4, 0.0F).uv(var8 + var6, 0.5F + var7).endVertex();
      var10.vertex(var9, var3, 0.0F, 0.0F).uv(var8 + var6, 0.5F - var7).endVertex();
      var10.vertex(var9, 0.0F, 0.0F, 0.0F).uv(var8 - var6, 0.5F - var7).endVertex();
      BufferUploader.drawWithShader(var10.end());
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
   }

   private record Lamp(float u, float v, float r, float power, float speed, float bass) {
   }

   private static final class Pic {
      volatile NativeImage img;
      volatile NativeImage map;
      volatile boolean asked;
      volatile boolean read;
      int imgId;
      int mapId;

      boolean ready() {
         return this.imgId != 0 && this.mapId != 0;
      }
   }

   private record Place(
      SvoMenuScene.Lamp[] lamps, float[][] men, SvoMenuScene.Way[] ways, float[] boom, float[] snow, int snowColour, float snowPower, float still
   ) {
   }

   private static final class Shot {
      SvoMenuScene.Way way;
      double from;
      float lean;
   }

   private record Way(float x0, float y0, float x1, float y1, int colour) {
   }
}
