package com.flpv.client.hud;

import com.flpv.FLPV;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.ui.FLPVFont;
import com.flpv.compat.FLPVVehicleFlipIv;
import com.flpv.ivf.IvfTrackedRighting;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVVehicleFlipHud {
   public static final KeyMapping ACTION = new KeyMapping("key.flpv.vehicle_action", KeyConflictContext.IN_GAME, Type.KEYSYM, 70, "key.categories.flpv");
   private static final int DISC = 920586;
   private static final int TRACK = 15722198;
   private static final int SAND = 14469544;
   private static final int TEXT = 15722198;
   private static final int MUTED = 10720898;
   private static final int GOOD = 6273119;
   private static final int BAD = 15224890;
   private static final int ON_SAND = 1709069;
   private static final ResourceLocation ICON_FLIP = new ResourceLocation("flpv", "textures/gui/vehicle_action/flip.png");
   private static final ResourceLocation ICON_PUSH = new ResourceLocation("flpv", "textures/gui/vehicle_action/push.png");
   private static final int SEGMENTS = 24;
   private static final double REACH = 6.0;
   private static int targetId = -1;
   private static boolean flipped;
   private static boolean sending;
   private static int sentId = -1;
   private static int autoId = -1;
   private static double autoX;
   private static double autoY;
   private static double autoZ;
   private static int autoTicks;
   private static int holdTicks;
   private static int serverPermille;
   private static int serverState = -1;
   private static String message = "";
   private static long messageAt;
   private static float shown;
   private static boolean ivfLooked;
   private static Method ivfKey;
   private static Method ivfFlip;
   private static Method ivfShove;
   private static int[] ivfFlipState = new int[5];
   private static int[] ivfShoveState = new int[3];
   private static boolean wantShown;
   private static boolean iconPush;
   private static int accent = 14469544;
   private static float target;
   private static float alpha;
   private static String caption = "";
   private static String sub = "";
   private static boolean badge;
   private static long lastFrame;

   private FLPVVehicleFlipHud() {
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         int var2 = var1.readInt();
         short var3 = var1.readShort();
         byte var4 = var1.readByte();
         String var5 = var1.readUtf(80);
         serverPermille = var3;
         serverState = var4;
         if (var4 != 0) {
            if (var4 == 1 || !var5.isEmpty()) {
               message = var5;
               messageAt = System.currentTimeMillis();
            }

            if (var4 == 1) {
               shown = 1.0F;
            }
         }
      }
   }

   private static void reset() {
      autoId = -1;
      if (sending) {
         AppsClient.send("flip", 2);
      }

      sending = false;
      targetId = -1;
      flipped = false;
      holdTicks = 0;
      serverState = -1;
   }

   private static void scan(Minecraft var0) {
      targetId = -1;
      flipped = false;
      Vec3 var1 = var0.player.getEyePosition();
      Vec3 var2 = var1.add(var0.player.getLookAngle().scale(6.0));
      double var3 = Double.MAX_VALUE;
      AABB var5 = var0.player.getBoundingBox().inflate(8.0);

      for (Entity var7 : var0.level.getEntities(var0.player, var5, IvfTrackedRighting::isTracked)) {
         boolean var8 = sending && serverState == 0 && var7.getId() == sentId || var7.getId() == autoId;
         if (var7.getPassengers().isEmpty() && (var8 || IvfTrackedRighting.overturned(var7))) {
            AABB var9 = var7.getBoundingBox().inflate(0.6);
            double var10;
            if (var9.contains(var1)) {
               var10 = 0.0;
            } else if (var8) {
               var10 = var9.distanceToSqr(var1);
               if (var10 > 64.0) {
                  continue;
               }
            } else {
               Optional var12 = var9.clip(var1, var2);
               if (var12.isEmpty()) {
                  continue;
               }

               var10 = ((Vec3)var12.get()).distanceToSqr(var1);
            }

            if (!(var10 >= var3)) {
               var3 = var10;
               targetId = var7.getId();
               flipped = true;
            }
         }
      }

      if (ModList.get().isLoaded("mts")) {
         for (Entity var14 : var0.level.getEntities(var0.player, var5, var0x -> var0x.getClass().getName().equals("mcinterface1201.BuilderEntityExisting"))) {
            boolean var15 = sending && serverState == 0 && var14.getId() == sentId || var14.getId() == autoId;
            AABB var16 = var14.getBoundingBox().inflate(0.6);
            double var17;
            if (var16.contains(var1)) {
               var17 = 0.0;
            } else if (var15) {
               var17 = var16.distanceToSqr(var1);
               if (var17 > 64.0) {
                  continue;
               }
            } else {
               Optional var18 = var16.clip(var1, var2);
               if (var18.isEmpty()) {
                  continue;
               }

               var17 = ((Vec3)var18.get()).distanceToSqr(var1);
            }

            if (!(var17 >= var3)) {
               Object var19 = FLPVVehicleFlipIv.vehicleOfEntity(var14);
               if (var19 != null && !FLPVVehicleFlipIv.occupied(var19) && (var15 || FLPVVehicleFlipIv.overturned(var19))) {
                  var3 = var17;
                  targetId = var14.getId();
                  flipped = true;
               }
            }
         }
      }
   }

   public static int findNearbyOverturned(Minecraft var0) {
      if (var0.player != null && var0.level != null && !var0.player.isPassenger()) {
         int var1 = -1;
         double var2 = 49.0;
         if (ModList.get().isLoaded("mts")) {
            Vec3 var4 = var0.player.getEyePosition();
            AABB var5 = var0.player.getBoundingBox().inflate(7.0);

            try {
               for (Entity var7 : var0.level
                  .getEntities(var0.player, var5, var0x -> var0x.getClass().getName().equals("mcinterface1201.BuilderEntityExisting"))) {
                  double var8 = var7.getBoundingBox().inflate(0.6).distanceToSqr(var4);
                  if (!(var8 >= var2)) {
                     Object var10 = FLPVVehicleFlipIv.vehicleOfEntity(var7);
                     if (var10 != null && !FLPVVehicleFlipIv.occupied(var10) && FLPVVehicleFlipIv.overturned(var10)) {
                        var1 = var7.getId();
                        var2 = var8;
                     }
                  }
               }
            } catch (Throwable var11) {
            }
         }

         Vec3 var12 = var0.player.getEyePosition();

         for (Entity var14 : var0.level.getEntities(var0.player, var0.player.getBoundingBox().inflate(7.0), IvfTrackedRighting::isTracked)) {
            double var15 = var14.getBoundingBox().inflate(0.6).distanceToSqr(var12);
            if (!(var15 >= var2) && var14.getPassengers().isEmpty() && IvfTrackedRighting.overturned(var14)) {
               var1 = var14.getId();
               var2 = var15;
            }
         }

         if (var1 < 0) {
            var1 = ivfOverturned();
         }

         return var1;
      } else {
         return -1;
      }
   }

   private static int ivfOverturned() {
      try {
         Class var0 = ivfApi();
         return var0 == null ? -1 : (Integer)var0.getMethod("overturnedTarget").invoke(null);
      } catch (Throwable var1) {
         return -1;
      }
   }

   private static Class<?> ivfApi() {
      for (String var3 : new String[]{"ivf.forge.client.FlipBackApi", "ivf.forge.client.FlipBackClient"}) {
         try {
            Class var4 = Class.forName(var3);
            var4.getMethod("overturnedTarget");
            return var4;
         } catch (Throwable var5) {
         }
      }

      return null;
   }

   private static void ivfResolve() {
      if (!ivfLooked) {
         ivfLooked = true;

         try {
            Class var0 = Class.forName("ivf.forge.client.FlipBackApi");
            ivfKey = var0.getMethod("externalKey", boolean.class);
            ivfFlip = var0.getMethod("flipState");
            ivfShove = var0.getMethod("shoveState");
         } catch (Throwable var1) {
            ivfShove = null;
            ivfFlip = null;
            ivfKey = null;
         }
      }
   }

   private static void ivfTick(boolean var0) {
      ivfResolve();
      if (ivfKey != null) {
         try {
            ivfKey.invoke(null, var0);
            ivfFlipState = (int[])ivfFlip.invoke(null);
            ivfShoveState = (int[])ivfShove.invoke(null);
         } catch (Throwable var2) {
            FLPV.LOGGER.warn("IVF vehicle actions dropped from the widget: {}", var2.toString());
            ivfKey = null;
            ivfFlipState = new int[5];
            ivfShoveState = new int[3];
         }
      }
   }

   public static boolean startAuto(int var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var1.level != null && var0 >= 0) {
         Entity var2 = var1.level.getEntity(var0);
         if (var2 == null || !var2.getClass().getName().equals("mcinterface1201.BuilderEntityExisting") && !IvfTrackedRighting.isTracked(var2)) {
            try {
               Class var3 = ivfApi();
               if (var3 != null && (Boolean)var3.getMethod("startAuto", int.class).invoke(null, var0)) {
                  return true;
               }
            } catch (Throwable var4) {
               FLPV.LOGGER.warn("IVF flip-back could not be started: {}", var4.toString());
            }

            return false;
         } else {
            autoId = var0;
            autoX = var1.player.getX();
            autoY = var1.player.getY();
            autoZ = var1.player.getZ();
            autoTicks = 0;
            serverState = -1;
            sending = false;
            var1.player.displayClientMessage(Component.literal("§e[Техника] Ставим на колёса: не отходите, ЛКМ или ПКМ — отмена."), true);
            return true;
         }
      } else {
         return false;
      }
   }

   private static void stopAuto() {
      autoId = -1;
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null && var1.level != null) {
            boolean var2 = var1.screen == null && ACTION.isDown();
            ivfTick(var2);
            if (var1.screen == null && !var1.player.isPassenger() && !var1.player.isSpectator() && var1.player.isAlive()) {
               if (autoId >= 0) {
                  autoTicks++;
                  double var3 = var1.player.getX() - autoX;
                  double var5 = var1.player.getY() - autoY;
                  double var7 = var1.player.getZ() - autoZ;
                  boolean var9 = var3 * var3 + var5 * var5 + var7 * var7 > 6.25
                     || autoTicks > 10 && (var1.options.keyUse.isDown() || var1.options.keyAttack.isDown())
                     || sending && serverState >= 1
                     || autoTicks > 260;
                  if (var9) {
                     stopAuto();
                  }
               }

               if (var1.player.tickCount % 3 == 0 || autoId >= 0 || sending && targetId < 0) {
                  scan(var1);
               }

               boolean var10 = flipped && targetId >= 0 && (autoId >= 0 || var2);
               if (var10) {
                  holdTicks++;
                  if (holdTicks >= 3 && holdTicks % 4 == 3) {
                     int var4 = targetId;
                     AppsClient.send("flip", 1, var1x -> var1x.writeInt(var4));
                     sending = true;
                     sentId = var4;
                  }
               } else {
                  if (sending) {
                     AppsClient.send("flip", 2);
                  }

                  sending = false;
                  holdTicks = 0;
               }
            } else {
               reset();
            }
         } else {
            reset();
         }
      }
   }

   private static String keyName() {
      int var0 = ACTION.getKey().getValue();
      if (ACTION.getKey().getType() != Type.KEYSYM || (var0 < 65 || var0 > 90) && (var0 < 48 || var0 > 57)) {
         String var1 = ACTION.getTranslatedKeyMessage().getString();
         return var1.length() > 6 ? var1.substring(0, 6) : var1.toUpperCase(Locale.ROOT);
      } else {
         return String.valueOf((char)var0);
      }
   }

   private static boolean pick(Minecraft var0) {
      long var1 = System.currentTimeMillis();
      boolean var3 = !message.isEmpty() && var1 - messageAt < 2600L;
      if (var3) {
         boolean var10 = serverState == 1;
         set(false, var10 ? 6273119 : 15224890, 1.0F, var10 ? "ГОТОВО" : "НЕ ПОЛУЧИЛОСЬ", message, false);
         return true;
      } else if (flipped && targetId >= 0) {
         boolean var9 = var0.level != null && IvfTrackedRighting.isTracked(var0.level.getEntity(targetId));
         String var11 = var9 ? "гусеницы" : "колёса";
         boolean var6 = sending && serverState == 0;
         float var7 = var6 ? serverPermille / 1000.0F : 0.0F;
         if (var6) {
            int var8 = Math.max(0, Math.round(10.0F * (1.0F - var7)));
            set(false, 14469544, var7, "СТАВИМ НА " + var11.toUpperCase(Locale.ROOT), "ещё " + var8 + " с — не отпускайте " + keyName(), false);
         } else {
            set(false, 14469544, 0.0F, "УДЕРЖИВАЙ — ПЕРЕВЕРНУТЬ", "10 с, чтобы поставить на " + var11, true);
         }

         return true;
      } else {
         int[] var4 = ivfFlipState;
         if (var4 != null && var4.length >= 5 && var4[1] != 0) {
            switch (var4[1]) {
               case 1:
                  set(false, 14469544, 0.0F, "УДЕРЖИВАЙ — ПЕРЕВЕРНУТЬ", Math.max(1, var4[3] / 20) + " с, чтобы поставить на колёса", true);
                  break;
               case 2:
                  set(
                     false,
                     14469544,
                     var4[2] / 1000.0F,
                     "СТАВИМ НА КОЛЁСА",
                     "ещё " + (int)Math.ceil((1.0 - var4[2] / 1000.0) * var4[3] / 20.0 - 1.0E-9) + " с — не отпускайте " + keyName(),
                     false
                  );
                  break;
               case 3:
                  set(false, 6273119, 1.0F, "ГОТОВО", "Техника поставлена на колёса", false);
                  break;
               default:
                  set(false, 15224890, 0.0F, I18n.get("hud.ivf.flip.stop." + var4[4], new Object[0]), "", false);
            }

            return true;
         } else {
            int[] var5 = ivfShoveState;
            if (var5 != null && var5.length >= 3 && var5[1] != 0) {
               switch (var5[1]) {
                  case 1:
                     set(true, 14469544, 0.0F, "УДЕРЖИВАЙ — ВЫТОЛКАТЬ", "техника застряла", true);
                     break;
                  case 2:
                     set(true, 14469544, var5[2] / 1000.0F, "УДЕРЖИВАЙ — ВЫТОЛКАТЬ", "толкаем...", true);
                     break;
                  case 3:
                     set(true, 6273119, 1.0F, "ТОЛЧОК!", "если не выехала — ещё раз", false);
                     break;
                  default:
                     set(true, 10720898, var5[2] / 1000.0F, "ПЕРЕВЕДИ ДУХ", "следующий толчок через секунду", false);
               }

               return true;
            } else {
               return false;
            }
         }
      }
   }

   private static void set(boolean var0, int var1, float var2, String var3, String var4, boolean var5) {
      iconPush = var0;
      accent = var1;
      target = Mth.clamp(var2, 0.0F, 1.0F);
      caption = var3;
      sub = var4 == null ? "" : var4;
      badge = var5;
   }

   public static void render(Minecraft var0, GuiGraphics var1, int var2, int var3) {
      long var4 = System.nanoTime();
      float var6 = lastFrame == 0L ? 0.016F : Math.min(0.1F, (float)(var4 - lastFrame) / 1.0E9F);
      lastFrame = var4;
      boolean var7 = wantShown;
      wantShown = var0.player != null && !var0.options.hideGui && pick(var0);
      if (wantShown && !var7 && alpha < 0.05F) {
         shown = target;
      }

      alpha = Mth.clamp(alpha + (wantShown ? var6 * 7.0F : -var6 * 5.0F), 0.0F, 1.0F);
      if (alpha <= 0.01F) {
         shown = 0.0F;
      } else {
         float var8 = 1.0F - (float)Math.exp(-var6 * 14.0F);
         shown = target < shown - 0.25F ? target : shown + (target - shown) * var8;
         draw(var0, var1, var2, var3);
      }
   }

   private static int argb(int var0, float var1) {
      return Mth.clamp(Math.round(var1 * 255.0F), 0, 255) << 24 | var0 & 16777215;
   }

   private static void draw(Minecraft var0, GuiGraphics var1, int var2, int var3) {
      double var4 = var0.getWindow().getGuiScale();
      float var6 = (float)(1.0 / var4);
      float var7 = (float)Mth.clamp(var0.getWindow().getHeight() * 0.055 / var4, 16.0, 34.0);
      float var8 = var2 / 2.0F;
      float var9 = var3 / 2.0F;
      float var10 = alpha;
      var1.flush();
      PoseStack var11 = var1.pose();
      Matrix4f var12 = var11.last().pose();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableDepthTest();
      RenderSystem.disableCull();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      BufferBuilder var13 = Tesselator.getInstance().getBuilder();
      var13.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
      float var14 = var7 * 0.8F;
      band(var13, var12, var8, var9, 0.0F, var14, 0.0F, (float) (Math.PI * 2), argb(920586, 0.8F * var10), argb(920586, 0.66F * var10));
      band(var13, var12, var8, var9, var14, var14 + var6, 0.0F, (float) (Math.PI * 2), argb(920586, 0.66F * var10), argb(920586, 0.0F));
      band(var13, var12, var8, var9, var14 - var6, var14, 0.0F, (float) (Math.PI * 2), argb(15722198, 0.0F), argb(15722198, 0.18F * var10));
      float var15 = Math.max(2.0F * var6, var7 * 0.1F);
      float var16 = var7 - var15;
      float var17 = var7;
      float var18 = (float) (Math.PI / 12);
      float var19 = Math.max(var6 * 1.5F / var7, var18 * 0.16F);
      float var20 = shown * 24.0F;

      for (int var21 = 0; var21 < 24; var21++) {
         float var22 = (float) (-Math.PI / 2) + var21 * var18 + var19 / 2.0F;
         float var23 = var22 + var18 - var19;
         float var24 = Mth.clamp(var20 - var21, 0.0F, 1.0F);
         float var25 = var22 + (var23 - var22) * var24;
         if (var24 < 1.0F) {
            ring(var13, var12, var8, var9, var16, var17, var25, var23, argb(15722198, 0.3F * var10), var6);
         }

         if (var24 > 0.0F) {
            ring(var13, var12, var8, var9, var16, var17, var22, var25, argb(accent, 0.95F * var10), var6);
         }
      }

      BufferUploader.drawWithShader(var13.end());
      ResourceLocation var37 = iconPush ? ICON_PUSH : ICON_FLIP;
      smooth(var0, var37);
      float var38 = var14 * 0.74F;
      RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
      RenderSystem.setShaderTexture(0, var37);
      var13.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      int var39 = argb(accent == 10720898 ? 10720898 : 15722198, var10);
      int var40 = var39 >> 16 & 0xFF;
      int var41 = var39 >> 8 & 0xFF;
      int var26 = var39 & 0xFF;
      int var27 = var39 >>> 24 & 0xFF;
      var13.vertex(var12, var8 - var38, var9 + var38, 0.0F).uv(0.0F, 1.0F).color(var40, var41, var26, var27).endVertex();
      var13.vertex(var12, var8 + var38, var9 + var38, 0.0F).uv(1.0F, 1.0F).color(var40, var41, var26, var27).endVertex();
      var13.vertex(var12, var8 + var38, var9 - var38, 0.0F).uv(1.0F, 0.0F).color(var40, var41, var26, var27).endVertex();
      var13.vertex(var12, var8 - var38, var9 - var38, 0.0F).uv(0.0F, 0.0F).color(var40, var41, var26, var27).endVertex();
      BufferUploader.drawWithShader(var13.end());
      FLPVFont var28 = FLPVFont.get(9.0F);
      FLPVFont var29 = FLPVFont.get(7.0F);
      float var30 = var9 + var7 + 6.0F;
      float var31 = var28.getWidth(caption);
      if (badge) {
         String var32 = keyName();
         float var33 = Math.max(11.0F, var29.getWidth(var32) + 6.0F);
         float var34 = 11.0F;
         float var35 = 4.0F;
         float var36 = var8 - (var33 + var35 + var31) / 2.0F;
         RenderSystem.setShader(GameRenderer::getPositionColorShader);
         var13.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
         rect(var13, var12, var36, var30 - 1.5F, var33, var34, argb(14469544, 0.95F * var10), var6);
         BufferUploader.drawWithShader(var13.end());
         var29.drawCentered(var11, var32, var36 + var33 / 2.0F, var30 + 1.0F, argb(1709069, var10));
         var28.drawWithShadow(var11, caption, var36 + var33 + var35, var30, argb(15722198, var10));
      } else {
         var28.drawCenteredWithShadow(var11, caption, var8, var30, argb(accent == 14469544 ? 15722198 : accent, var10));
      }

      if (!sub.isEmpty()) {
         var29.drawCenteredWithShadow(var11, sub, var8, var30 + 13.0F, argb(10720898, var10));
      }

      RenderSystem.enableCull();
      RenderSystem.enableDepthTest();
      RenderSystem.disableBlend();
   }

   private static void band(BufferBuilder var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float var7, int var8, int var9) {
      int var10 = Math.max(2, (int)Math.ceil(Math.abs(var7 - var6) / (float) (Math.PI * 2) * 96.0F));
      float var11 = (var7 - var6) / var10;

      for (int var12 = 0; var12 < var10; var12++) {
         float var13 = var6 + var12 * var11;
         float var14 = var13 + var11;
         float var15 = Mth.cos(var13);
         float var16 = Mth.sin(var13);
         float var17 = Mth.cos(var14);
         float var18 = Mth.sin(var14);
         v(var0, var1, var2 + var15 * var4, var3 + var16 * var4, var8);
         v(var0, var1, var2 + var15 * var5, var3 + var16 * var5, var9);
         v(var0, var1, var2 + var17 * var5, var3 + var18 * var5, var9);
         v(var0, var1, var2 + var15 * var4, var3 + var16 * var4, var8);
         v(var0, var1, var2 + var17 * var5, var3 + var18 * var5, var9);
         v(var0, var1, var2 + var17 * var4, var3 + var18 * var4, var8);
      }
   }

   private static void ring(BufferBuilder var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float var7, int var8, float var9) {
      if (!(var7 - var6 < 1.0E-4F)) {
         int var10 = var8 & 16777215;
         band(var0, var1, var2, var3, var4 - var9, var4, var6, var7, var10, var8);
         band(var0, var1, var2, var3, var4, var5, var6, var7, var8, var8);
         band(var0, var1, var2, var3, var5, var5 + var9, var6, var7, var8, var10);
      }
   }

   private static void rect(BufferBuilder var0, Matrix4f var1, float var2, float var3, float var4, float var5, int var6, float var7) {
      int var8 = var6 & 16777215;
      quad(var0, var1, var2, var3, var2 + var4, var3 + var5, var6, var6, var6, var6);
      quad(var0, var1, var2 - var7, var3, var2, var3 + var5, var8, var6, var6, var8);
      quad(var0, var1, var2 + var4, var3, var2 + var4 + var7, var3 + var5, var6, var8, var8, var6);
      quad(var0, var1, var2, var3 - var7, var2 + var4, var3, var8, var8, var6, var6);
      quad(var0, var1, var2, var3 + var5, var2 + var4, var3 + var5 + var7, var6, var6, var8, var8);
   }

   private static void quad(BufferBuilder var0, Matrix4f var1, float var2, float var3, float var4, float var5, int var6, int var7, int var8, int var9) {
      v(var0, var1, var2, var3, var6);
      v(var0, var1, var4, var3, var7);
      v(var0, var1, var4, var5, var8);
      v(var0, var1, var2, var3, var6);
      v(var0, var1, var4, var5, var8);
      v(var0, var1, var2, var5, var9);
   }

   private static void v(BufferBuilder var0, Matrix4f var1, float var2, float var3, int var4) {
      var0.vertex(var1, var2, var3, 0.0F).color(var4 >> 16 & 0xFF, var4 >> 8 & 0xFF, var4 & 0xFF, var4 >>> 24 & 0xFF).endVertex();
   }

   private static void smooth(Minecraft var0, ResourceLocation var1) {
      int var2 = var0.getTextureManager().getTexture(var1).getId();
      RenderSystem.bindTexture(var2);
      short var3 = 3553;
      if (GL11.glGetTexParameteri(var3, 33085) != 4) {
         GL11.glTexParameteri(var3, 33085, 4);
         GL11.glTexParameteri(var3, 33083, 4);
         GL30.glGenerateMipmap(var3);
         GL11.glTexParameteri(var3, 10241, 9987);
         GL11.glTexParameteri(var3, 10240, 9729);
      }
   }

   public static String describe() {
      return "target="
         + targetId
         + " flipped="
         + flipped
         + " sending="
         + sending
         + " permille="
         + serverPermille
         + " state="
         + serverState
         + " ivfFlip="
         + (ivfFlipState.length > 1 ? ivfFlipState[1] : -1)
         + " ivfShove="
         + (ivfShoveState.length > 1 ? ivfShoveState[1] : -1);
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class ModEvents {
      @SubscribeEvent
      public static void keys(RegisterKeyMappingsEvent var0) {
         var0.register(FLPVVehicleFlipHud.ACTION);
      }
   }
}
