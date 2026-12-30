package com.flpv.client;

import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.gui.menu.FLPVTopBar;
import com.flpv.client.ui.FLPVFont;
import com.flpv.client.ui.UiFont;
import com.flpv.network.FLPVAuthRequestPacket;
import com.flpv.network.FLPVNetwork;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import java.awt.Toolkit;
import java.awt.im.InputContext;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public final class FLPVAuthScreen extends Screen {
   private static boolean isRegistered = false;
   private static boolean hasStatus = false;
   private static String lastErrorMessage = "";
   private static boolean waitingForServer = false;
   private static boolean showPassword = false;
   private EditBox passwordEdit;
   private EditBox confirmPasswordEdit;
   private float submitHover = 0.0F;
   private float showHover = 0.0F;
   public static boolean demo;
   private final long opened = Util.getMillis();
   private static long waking;
   private long lastFrame;
   private long lastKey;
   private long failed;
   private float beat;
   private int typed;
   private int lastBeat;
   private static final int CANVAS_W = 1920;
   private static final int CANVAS_H = 1080;
   private long lastStatusRequestTime = 0L;
   private static final int FRAME_W = 780;
   private static final int FRAME_X = 570;
   private static final int FIELD_X = 660;
   private static final int FIELD_W = 600;
   private static final int FIELD_H = 68;
   private static final int KEY_W = 112;
   private static final int KEY_H = 38;
   private static final int GOLD = -2307672;
   private static final int DIM = -7699842;
   private static final int RED = -1552326;
   private static final int WHITE = -1;
   private static float seen;
   private float tall;
   private static final ResourceLocation GLOW = new ResourceLocation("flpv", "textures/gui/team/scene/glow.png");

   public FLPVAuthScreen() {
      super(Component.literal("FrontPole Auth"));
   }

   public static void resetState() {
      hasStatus = false;
      waitingForServer = false;
      isRegistered = false;
      lastErrorMessage = "";
      showPassword = false;
      waking = 0L;
   }

   public static void handleStatus(boolean var0) {
      boolean var1 = !hasStatus || isRegistered != var0;
      isRegistered = var0;
      hasStatus = true;
      waitingForServer = false;
      lastErrorMessage = "";
      if (var1) {
         Minecraft var2 = Minecraft.getInstance();
         if (var2.screen instanceof FLPVAuthScreen var3) {
            var3.rebuildWidgetsPreservingText();
         }
      }
   }

   public static void handleResponse(boolean var0, String var1) {
      waitingForServer = false;
      if (var0) {
         FLPVClientData.authenticated = true;
         Minecraft var2 = Minecraft.getInstance();
         if (var2.screen instanceof FLPVAuthScreen) {
            if (waking == 0L) {
               waking = Util.getMillis();
            }

            return;
         }

         var2.setScreen(null);
         FLPVTeamSelectScreen.openIfNeeded();
      } else {
         lastErrorMessage = var1;
         if (Minecraft.getInstance().screen instanceof FLPVAuthScreen var4) {
            var4.failed = Util.getMillis();
         }
      }
   }

   private void leave() {
      waking = 0L;
      WakeUp.start();
      this.minecraft.setScreen(null);
      FLPVTeamSelectScreen.openIfNeeded();
   }

   public void removed() {
      if (waking != 0L) {
         waking = 0L;
         WakeUp.start();
      }

      super.removed();
   }

   private float getScale() {
      if (this.minecraft == null) {
         return 1.0F;
      } else {
         int var1 = this.minecraft.getWindow().getGuiScaledWidth();
         int var2 = this.minecraft.getWindow().getGuiScaledHeight();
         float var3 = var1 / 1920.0F;
         float var4 = var2 / 1080.0F;
         return Math.min(var3, var4);
      }
   }

   private float getOffsetX() {
      if (this.minecraft == null) {
         return 0.0F;
      } else {
         int var1 = this.minecraft.getWindow().getGuiScaledWidth();
         int var2 = this.minecraft.getWindow().getGuiScaledHeight();
         float var3 = this.getScale();
         return (var1 - 1920.0F * var3) / 2.0F;
      }
   }

   private float getOffsetY() {
      if (this.minecraft == null) {
         return 0.0F;
      } else {
         int var1 = this.minecraft.getWindow().getGuiScaledWidth();
         int var2 = this.minecraft.getWindow().getGuiScaledHeight();
         float var3 = this.getScale();
         return (var2 - 1080.0F * var3) / 2.0F;
      }
   }

   protected void init() {
      this.rebuildWidgetsPreservingText();
      if (!hasStatus) {
         this.lastStatusRequestTime = System.currentTimeMillis();

         try {
            if (!demo) {
               FLPVNetwork.CHANNEL.sendToServer(new FLPVAuthRequestPacket("__REQUEST_STATUS__"));
            }
         } catch (Throwable var2) {
         }
      }
   }

   private void rebuildWidgetsPreservingText() {
      String var1 = this.passwordEdit != null ? this.passwordEdit.getValue() : "";
      String var2 = this.confirmPasswordEdit != null ? this.confirmPasswordEdit.getValue() : "";
      boolean var3 = this.passwordEdit != null ? this.passwordEdit.isFocused() : true;
      boolean var4 = this.confirmPasswordEdit != null && this.confirmPasswordEdit.isFocused();
      this.clearWidgets();
      byte var5 = 68;
      this.passwordEdit = new FLPVAuthScreen.FLPVEditBox(this.font, 660, passY(), 600, var5, Component.literal("ПАРОЛЬ"), true);
      if (!var1.isEmpty()) {
         this.passwordEdit.setValue(var1);
      }

      this.passwordEdit.setFocused(var3);
      if (var3) {
         this.setFocused(this.passwordEdit);
      }

      this.addRenderableWidget(this.passwordEdit);
      if (!isRegistered) {
         this.confirmPasswordEdit = new FLPVAuthScreen.FLPVEditBox(this.font, 660, confY(), 600, var5, Component.literal("ПОВТОРИТЕ ПАРОЛЬ"), true);
         if (!var2.isEmpty()) {
            this.confirmPasswordEdit.setValue(var2);
         }

         this.confirmPasswordEdit.setFocused(var4);
         if (var4) {
            this.setFocused(this.confirmPasswordEdit);
         }

         this.addRenderableWidget(this.confirmPasswordEdit);
      } else {
         this.confirmPasswordEdit = null;
      }
   }

   public void tick() {
      super.tick();
      if (waking != 0L) {
         if (Util.getMillis() - waking > 750L) {
            this.leave();
         }
      } else {
         if (!hasStatus) {
            long var1 = System.currentTimeMillis();
            if (var1 - this.lastStatusRequestTime > 1000L) {
               this.lastStatusRequestTime = var1;

               try {
                  if (!demo) {
                     FLPVNetwork.CHANNEL.sendToServer(new FLPVAuthRequestPacket("__REQUEST_STATUS__"));
                  }
               } catch (Throwable var4) {
               }
            }
         }
      }
   }

   private void onSubmit() {
      if (!waitingForServer && hasStatus && waking == 0L) {
         String var1 = this.passwordEdit.getValue().trim();
         if (var1.isEmpty()) {
            lastErrorMessage = "Пароль не может быть пустым";
            this.failed = Util.getMillis();
         } else {
            if (!isRegistered) {
               String var2 = this.confirmPasswordEdit.getValue().trim();
               if (!var1.equals(var2)) {
                  lastErrorMessage = "Пароли не совпадают!";
                  this.failed = Util.getMillis();
                  return;
               }
            }

            waitingForServer = true;
            lastErrorMessage = "";
            if (!demo) {
               FLPVNetwork.CHANNEL.sendToServer(new FLPVAuthRequestPacket(var1));
            }
         }
      }
   }

   private static int frameH() {
      return hasStatus && !isRegistered ? 520 : 376;
   }

   private static int top() {
      return 540 - frameH() / 2;
   }

   private static int passY() {
      return top() + (isRegistered ? 156 : 172);
   }

   private static int confY() {
      return passY() + 112;
   }

   private static int keyY() {
      return top() + frameH() - 76;
   }

   private static float near(float var0, float var1, float var2, float var3) {
      return var0 + (var1 - var0) * (1.0F - (float)Math.exp(-var2 * var3));
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      float var5 = this.getScale();
      float var6 = this.getOffsetX();
      float var7 = this.getOffsetY();
      int var8 = (int)((var2 - var6) / var5);
      int var9 = (int)((var3 - var7) / var5);
      long var10 = Util.getMillis();
      float var12 = this.lastFrame == 0L ? 0.0F : Mth.clamp((float)(var10 - this.lastFrame) / 1000.0F, 0.0F, 0.1F);
      float var13 = (float)(var10 - this.opened) / 1000.0F;
      this.lastFrame = var10;
      int var14 = this.passwordEdit.getValue().length() + (this.confirmPasswordEdit == null ? 0 : this.confirmPasswordEdit.getValue().length());
      if (var14 != this.typed) {
         this.typed = var14;
         this.lastKey = var10;
      }

      var1.fill(0, 0, this.width, this.height, -16382717);
      PoseStack var15 = var1.pose();
      var15.pushPose();
      var15.translate(-var15.last().pose().m30(), -var15.last().pose().m31(), -var15.last().pose().m32());
      this.dark(var1, var10, var13);
      var15.pushPose();
      var15.translate(var6, var7, 0.0F);
      var15.scale(var5, var5, 1.0F);
      float var16 = this.failed == 0L ? 0.0F : (float)(Math.sin((var10 - this.failed) * 0.045) * 20.0 * Math.exp(-(var10 - this.failed) / 150.0));
      float var17 = waking == 0L ? 0.0F : WakeUp.ease((float)(var10 - waking - 150L) / 600.0F);
      var15.translate(var16, 0.0F, 0.0F);
      UiFont.enterCaps();

      try {
         this.frame(var1, var8, var9, var4, var10, var12, var13, var17);
      } finally {
         UiFont.exitCaps();
      }

      var15.popPose();
      var15.popPose();
   }

   private void dark(GuiGraphics var1, long var2, float var4) {
      float var5 = this.width;
      float var6 = this.height;
      float var7 = 0.5F + 0.5F * (float)Math.sin(var4 * 1.35F);
      float var8 = Mth.clamp(1.0F - (float)(var2 - this.lastKey) / 900.0F, 0.0F, 1.0F);
      float var9 = this.failed == 0L ? 0.0F : Mth.clamp(1.0F - (float)(var2 - this.failed) / 700.0F, 0.0F, 1.0F);
      float var10 = WakeUp.ease(var4 / 1.4F) * (waking == 0L ? 1.0F : 1.0F - WakeUp.ease((float)(var2 - waking) / 600.0F));
      float var11 = var5 * 0.03F * (float)Math.sin(var4 * 0.45F);
      soft(
         var1,
         var5 * 0.5F + var11,
         var6 * 0.42F,
         var5 * 1.9F,
         var6 * 2.1F,
         Math.round(var10 * Math.min(240.0F, 112.0F + 40.0F * var7 + 56.0F * var8 + 64.0F * var9)) << 24 | (var9 > 0.0F ? 9312782 : 3811868)
      );
      soft(var1, var5 * 0.5F - var11, var6 * 0.06F, var5 * 1.3F, var6 * 1.1F, Math.round(var10 * (40.0F + 20.0F * var7 + 32.0F * var8)) << 24 | 7887410);

      for (int var12 = 0; var12 < 18; var12++) {
         float var13 = var12 * 0.618F % 1.0F;
         float var14 = var13 + 0.05F * (float)Math.sin(var4 * (0.21F + 0.1F * var13) + var12 * 2.1F);
         float var15 = var12 * 0.37F % 1.0F + 0.06F * (float)Math.cos(var4 * 0.17F + var12);
         float var16 = var6 * (0.03F + 0.09F * (var12 * 0.27F % 1.0F));
         soft(
            var1,
            var5 * var14,
            var6 * var15,
            var16 * 1.6F,
            var16,
            Math.round(var10 * (18.0F + 32.0F * (0.5F + 0.5F * (float)Math.sin(var4 * 0.7F + var12 * 1.7F)))) << 24 | 7887410
         );
      }
   }

   private static void soft(GuiGraphics var0, float var1, float var2, float var3, float var4, int var5) {
      RenderSystem.setShader(SoftTex::get);
      RenderSystem.setShaderTexture(0, GLOW);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      AbstractTexture var6 = Minecraft.getInstance().getTextureManager().getTexture(GLOW);
      var6.setFilter(true, false);
      Matrix4f var7 = var0.pose().last().pose();
      BufferBuilder var8 = Tesselator.getInstance().getBuilder();
      var8.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      var8.vertex(var7, var1 - var3 / 2.0F, var2 + var4 / 2.0F, 0.0F).uv(0.0F, 1.0F).color(var5).endVertex();
      var8.vertex(var7, var1 + var3 / 2.0F, var2 + var4 / 2.0F, 0.0F).uv(1.0F, 1.0F).color(var5).endVertex();
      var8.vertex(var7, var1 + var3 / 2.0F, var2 - var4 / 2.0F, 0.0F).uv(1.0F, 0.0F).color(var5).endVertex();
      var8.vertex(var7, var1 - var3 / 2.0F, var2 - var4 / 2.0F, 0.0F).uv(0.0F, 0.0F).color(var5).endVertex();
      BufferUploader.drawWithShader(var8.end());
   }

   private static int fade(int var0, float var1) {
      return Math.round((var0 >>> 24) * Mth.clamp(var1, 0.0F, 1.0F)) << 24 | var0 & 16777215;
   }

   private static void text(GuiGraphics var0, float var1, String var2, float var3, float var4, int var5, float var6, int var7) {
      if (!(var6 < 0.03F) && !var2.isEmpty()) {
         FLPVFont var8 = FLPVFont.get(var1);
         float var9 = var7 == 0 ? var3 : (var7 == 1 ? var3 - var8.width(var2) / 2.0F : var3 - var8.width(var2));
         var8.draw(var0.pose(), var2, var9, var4 - var8.getLineHeight() / 2.0F, fade(var5, var6));
      }
   }

   private void frame(GuiGraphics var1, int var2, int var3, float var4, long var5, float var7, float var8, float var9) {
      float var10 = WakeUp.ease((var8 - 0.3F) / 0.7F);
      this.tall = this.tall == 0.0F ? frameH() : near(this.tall, frameH(), 9.0F, var7);
      seen = WakeUp.ease((var8 - 0.8F) / 0.5F) * (1.0F - var9);
      if (!(var10 <= 0.0F)) {
         short var11 = 960;
         int var12 = Math.round(780.0F * var10);
         int var13 = var11 - var12 / 2;
         int var14 = Math.round(this.tall);
         int var15 = 540 - var14 / 2;
         int var16 = var13 + var12;
         int var17 = var15 + var14;
         float var18 = 1.0F - var9;
         var1.fill(var13, var15, var16, var17, fade(-267646200, var18));
         FLPVMenusDesign.drawOutline(var1, var13, var15, var12, var14, 1, fade(-13620447, var18));
         int var19 = fade(-2307672, var18);

         for (int var20 = 0; var20 < 4; var20++) {
            int var21 = (var20 & 1) == 0 ? var13 : var16 - 36;
            int var22 = var20 < 2 ? var15 : var17 - 4;
            int var23 = (var20 & 1) == 0 ? var13 : var16 - 4;
            int var24 = var20 < 2 ? var15 : var17 - 36;
            var1.fill(var21, var22, var21 + 36, var22 + 4, var19);
            var1.fill(var23, var20 < 2 ? var24 + 4 : var24, var23 + 4, var20 < 2 ? var24 + 36 : var24 + 32, var19);
         }

         boolean var27 = waking != 0L;
         boolean var28 = !var27 && !lastErrorMessage.isEmpty() && this.lastKey <= this.failed;
         int var29 = top();
         text(var1, 46.0F, "FRONTPOLE", var11, var29 + 58, -2307672, seen, 1);
         String var30 = var27
            ? "Открой глаза"
            : (
               waitingForServer
                  ? "Ты приходишь в себя..."
                  : (
                     !hasStatus
                        ? "Ищем твой пульс..."
                        : (var28 ? lastErrorMessage : (isRegistered ? "Введи пароль, чтобы очнуться" : "Ты здесь впервые. Придумай пароль"))
                  )
            );
         text(
            var1, FLPVFont.get(25.0F).width(var30) > 700 ? 18.0F : 25.0F, var30, var11, var29 + 108, var28 && !waitingForServer ? -1552326 : -7699842, seen, 1
         );
         if (hasStatus) {
            boolean var31 = isCapsLockOn();
            field(var1, passY(), this.passwordEdit.isFocused(), var28);
            text(var1, 17.0F, getKeyboardLayoutLanguage(), 678.0F, passY() + 34.0F, -7699842, seen, 0);
            if (var31) {
               text(var1, 17.0F, "CAPS", 710.0F, passY() + 34.0F, -1552326, seen, 0);
            }

            this.showHover = near(this.showHover, showHit(var2, var3) ? 1.0F : 0.0F, 14.0F, var7);
            text(
               var1,
               17.0F,
               showPassword ? "СКРЫТЬ" : "ПОКАЗАТЬ",
               1244.0F,
               passY() + 34.0F,
               FLPVTopBar.interpolateColor(-7699842, -2307672, this.showHover),
               seen,
               2
            );
            if (this.confirmPasswordEdit != null) {
               text(var1, 19.0F, "Повтори, чтобы не забыть", var11, confY() - 20, -7699842, seen, 1);
               field(var1, confY(), this.confirmPasswordEdit.isFocused(), var28);
            }

            if (seen > 0.03F) {
               super.render(var1, var2, var3, var4);
            }

            int var25 = keyY();
            short var26 = 1148;
            this.submitHover = near(this.submitHover, submitHit(var2, var3) && !waitingForServer && !var27 ? 1.0F : 0.0F, 14.0F, var7);
            var1.fill(var26, var25, var26 + 112, var25 + 38, fade(-2307672, seen * this.submitHover));
            FLPVMenusDesign.drawOutline(var1, var26, var25, 112, 38, 1, fade(-2307672, seen * 0.55F));
            text(var1, 22.0F, "ENTER", var26 + 56.0F, var25 + 19.0F, FLPVTopBar.interpolateColor(-2307672, -15462132, this.submitHover), seen, 1);
         }

         text(var1, 22.0F, this.minecraft.getUser().getName(), 660.0F, keyY() + 19.0F, -7699842, seen, 0);
         this.pulse(var1, keyY() - 40, var5, var7, WakeUp.ease((var8 - 0.8F) / 0.5F), var9);
      }
   }

   private static void field(GuiGraphics var0, int var1, boolean var2, boolean var3) {
      var0.fill(660, var1, 1260, var1 + 68, fade(-15001837, seen));
      var0.fill(660, var1 + 68 - 3, 1260, var1 + 68, fade(var3 ? -1552326 : (var2 ? -2307672 : -11910602), seen));
   }

   private void pulse(GuiGraphics var1, float var2, long var3, float var5, float var6, float var7) {
      float var8 = waking != 0L
         ? 1.7F
         : (waitingForServer ? 2.1F : (!hasStatus ? 0.45F : 0.8F + 0.7F * Mth.clamp(1.0F - (float)(var3 - this.lastKey) / 1500.0F, 0.0F, 1.0F)));
      this.beat += var8 * var5;
      if ((int)(this.beat + 0.62F) != this.lastBeat) {
         this.lastBeat = (int)(this.beat + 0.62F);
         WakeUp.heart(0.16F, 1.0F);
      }

      if (!(var6 <= 0.02F)) {
         float var9 = this.getScale();
         float var10 = this.width / var9 / 2.0F;
         float var11 = 300.0F + (var10 - 300.0F) * var7;
         float var12 = (this.height * 0.53F - this.getOffsetY()) / var9;
         float var13 = this.height * 0.05F / var9;
         float var14 = 3.0F + 3.0F * var7;
         int var15 = fade(this.failed != 0L && var3 - this.failed < 900L ? -1552326 : FLPVTopBar.interpolateColor(-16776, -6446, var7), var6);
         short var16 = 240;
         float var17 = 0.0F;
         float var18 = 0.0F;

         for (int var19 = 0; var19 <= var16; var19++) {
            float var20 = (float)var19 / var16;
            float var21 = var20 * 2.0F - 1.0F;
            float var22 = 960.0F + var21 * var11;
            float var23 = Mth.lerp(var7, var2, var12 + var13 * (var21 * var11 / var10) * (var21 * var11 / var10))
               - ecg((this.beat - (1.0F - var20) * 2.4F + 1000.0F) % 1.0F) * 34.0F * (1.0F - var7);
            if (var19 > 0) {
               stroke(var1, var18, var17, var22, var23, var14, var15);
            }

            var17 = var23;
            var18 = var22;
         }
      }
   }

   static void stroke(GuiGraphics var0, float var1, float var2, float var3, float var4, float var5, int var6) {
      float var7 = var3 - var1;
      float var8 = var4 - var2;
      float var9 = var5 / 2.0F / Math.max(0.001F, (float)Math.sqrt(var7 * var7 + var8 * var8));
      float var10 = -var8 * var9;
      float var11 = var7 * var9;
      float var12 = var7 * 0.08F;
      float var13 = var8 * 0.08F;
      Matrix4f var14 = var0.pose().last().pose();
      VertexConsumer var15 = var0.bufferSource().getBuffer(RenderType.gui());
      var15.vertex(var14, var1 - var10 - var12, var2 - var11 - var13, 0.0F).color(var6).endVertex();
      var15.vertex(var14, var1 + var10 - var12, var2 + var11 - var13, 0.0F).color(var6).endVertex();
      var15.vertex(var14, var3 + var10 + var12, var4 + var11 + var13, 0.0F).color(var6).endVertex();
      var15.vertex(var14, var3 - var10 + var12, var4 - var11 + var13, 0.0F).color(var6).endVertex();
   }

   private static void bar(GuiGraphics var0, float var1, float var2, float var3, float var4, int var5) {
      Matrix4f var6 = var0.pose().last().pose();
      VertexConsumer var7 = var0.bufferSource().getBuffer(RenderType.gui());
      var7.vertex(var6, var1, var2, 0.0F).color(var5).endVertex();
      var7.vertex(var6, var1, var4, 0.0F).color(var5).endVertex();
      var7.vertex(var6, var3, var4, 0.0F).color(var5).endVertex();
      var7.vertex(var6, var3, var2, 0.0F).color(var5).endVertex();
   }

   static float ecg(float var0) {
      float var1 = 0.14F * bump(var0, 0.2F, 0.035F) + 0.28F * bump(var0, 0.62F, 0.06F);
      return var1 - 0.18F * bump(var0, 0.345F, 0.012F) + 1.0F * bump(var0, 0.38F, 0.014F) - 0.34F * bump(var0, 0.415F, 0.014F);
   }

   private static float bump(float var0, float var1, float var2) {
      float var3 = (var0 - var1) / var2;
      return (float)Math.exp(-var3 * var3);
   }

   private static boolean showHit(int var0, int var1) {
      return var0 >= 1140 && var0 <= 1260 && var1 >= passY() && var1 <= passY() + 68;
   }

   private static boolean submitHit(int var0, int var1) {
      return var0 >= 1148 && var0 <= 1260 && var1 >= keyY() && var1 <= keyY() + 38;
   }

   private void focus(EditBox var1) {
      this.passwordEdit.setFocused(var1 == this.passwordEdit);
      if (this.confirmPasswordEdit != null) {
         this.confirmPasswordEdit.setFocused(var1 == this.confirmPasswordEdit);
      }

      this.setFocused(var1);
      FLPVMenusDesign.playClickSound();
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (var5 != 0) {
         return false;
      } else if (hasStatus && !waitingForServer && waking == 0L) {
         float var6 = this.getScale();
         int var7 = (int)((var1 - this.getOffsetX()) / var6);
         int var8 = (int)((var3 - this.getOffsetY()) / var6);
         if (showHit(var7, var8)) {
            showPassword = !showPassword;
            FLPVMenusDesign.playClickSound();
         } else if (var7 >= 660 && var7 <= 1260 && var8 >= passY() && var8 <= passY() + 68) {
            this.focus(this.passwordEdit);
         } else if (this.confirmPasswordEdit != null && var7 >= 660 && var7 <= 1260 && var8 >= confY() && var8 <= confY() + 68) {
            this.focus(this.confirmPasswordEdit);
         } else if (submitHit(var7, var8)) {
            this.onSubmit();
            FLPVMenusDesign.playClickSound();
         }

         return true;
      } else {
         return true;
      }
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (var1 == 256 || waking != 0L) {
         return true;
      } else if (var1 != 257 && var1 != 335) {
         return super.keyPressed(var1, var2, var3);
      } else {
         this.onSubmit();
         FLPVMenusDesign.playClickSound();
         return true;
      }
   }

   public boolean charTyped(char var1, int var2) {
      return super.charTyped(var1, var2);
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }

   public boolean isPauseScreen() {
      return false;
   }

   public static String getKeyboardLayoutLanguage() {
      try {
         if (System.getProperty("os.name").toLowerCase().contains("win")) {
            return FLPVAuthScreen.WinKeyboardHelper.getLanguage();
         }
      } catch (Throwable var2) {
      }

      try {
         InputContext var0 = InputContext.getInstance();
         if (var0 != null && var0.getLocale() != null) {
            return var0.getLocale().getLanguage().toUpperCase();
         }
      } catch (Throwable var1) {
      }

      return "??";
   }

   private static boolean isCapsLockOn() {
      try {
         if (System.getProperty("os.name").toLowerCase().contains("win")) {
            return (FLPVAuthScreen.WinKeyboardHelper.WinUser32.INSTANCE.GetKeyState(20) & 1) != 0;
         }
      } catch (Throwable var2) {
      }

      try {
         return Toolkit.getDefaultToolkit().getLockingKeyState(20);
      } catch (Throwable var1) {
         return false;
      }
   }

   public static class FLPVEditBox extends EditBox {
      private final FLPVFont customFont = FLPVFont.get(26.0F);
      private final boolean isPassword;

      public FLPVEditBox(Font var1, int var2, int var3, int var4, int var5, Component var6, boolean var7) {
         super(var1, var2, var3, var4, var5, var6);
         this.isPassword = var7;
         this.setBordered(false);
         this.setMaxLength(32);
      }

      public void renderWidget(GuiGraphics var1, int var2, int var3, float var4) {
         if (this.isVisible()) {
            String var5 = this.getValue();
            boolean var6 = this.isPassword && !FLPVAuthScreen.showPassword;
            float var7 = this.getX() + this.width / 2.0F;
            float var8 = this.getY() + this.height / 2.0F;
            float var9 = this.width - 250.0F;
            float var10;
            if (var6) {
               int var15 = var5.length();
               float var12 = Math.min(27.0F, var9 / Math.max(1, var15));
               float var13 = Math.min(8.0F, var12 * 0.36F);
               var10 = var15 * var12;

               for (int var14 = 0; var14 < var15; var14++) {
                  dot(var1, var7 - var10 / 2.0F + (var14 + 0.5F) * var12, var8, var13, FLPVAuthScreen.fade(-1, FLPVAuthScreen.seen));
               }
            } else {
               FLPVFont var11 = this.customFont.width(var5) > var9 ? FLPVFont.get(16.0F) : this.customFont;
               var10 = var11.width(var5);
               var11.draw(var1.pose(), var5, var7 - var10 / 2.0F, var8 - var11.getLineHeight() / 2.0F, FLPVAuthScreen.fade(-1, FLPVAuthScreen.seen));
            }

            if (this.isFocused() && System.currentTimeMillis() / 500L % 2L == 0L) {
               FLPVAuthScreen.bar(
                  var1, var7 + var10 / 2.0F + 3.0F, var8 - 17.0F, var7 + var10 / 2.0F + 6.0F, var8 + 17.0F, FLPVAuthScreen.fade(-2307672, FLPVAuthScreen.seen)
               );
            }
         }
      }

      private static void dot(GuiGraphics var0, float var1, float var2, float var3, int var4) {
         for (int var5 = 0; var5 < 8; var5++) {
            float var6 = -var3 + var5 * var3 / 4.0F;
            float var7 = var6 + var3 / 8.0F;
            float var8 = (float)Math.sqrt(Math.max(0.0F, var3 * var3 - var7 * var7));
            FLPVAuthScreen.bar(var0, var1 - var8, var2 + var6, var1 + var8, var2 + var6 + var3 / 4.0F, var4);
         }
      }
   }

   private static class WinKeyboardHelper {
      public static String getLanguage() {
         try {
            Pointer var0 = FLPVAuthScreen.WinKeyboardHelper.WinUser32.INSTANCE.GetKeyboardLayout(0);
            long var1 = Pointer.nativeValue(var0);
            int var3 = (int)(var1 & 65535L);
            int var4 = var3 & 0xFF;
            switch (var4) {
               case 7:
                  return "DE";
               case 8:
               case 11:
               case 13:
               case 14:
               case 15:
               case 17:
               case 18:
               case 19:
               case 20:
               case 22:
               case 23:
               case 24:
               case 26:
               case 27:
               case 28:
               case 29:
               case 30:
               case 31:
               case 32:
               case 33:
               default:
                  return String.format("0x%02X", var4);
               case 9:
                  return "EN";
               case 10:
                  return "ES";
               case 12:
                  return "FR";
               case 16:
                  return "IT";
               case 21:
                  return "PL";
               case 25:
                  return "RU";
               case 34:
                  return "UA";
               case 35:
                  return "BY";
            }
         } catch (Throwable var5) {
            return "??";
         }
      }

      private interface WinUser32 extends Library {
         FLPVAuthScreen.WinKeyboardHelper.WinUser32 INSTANCE = (FLPVAuthScreen.WinKeyboardHelper.WinUser32)Native.load(
            "user32", FLPVAuthScreen.WinKeyboardHelper.WinUser32.class
         );

         Pointer GetKeyboardLayout(int var1);

         boolean GetKeyboardLayoutName(char[] var1);

         short GetKeyState(int var1);
      }
   }
}
