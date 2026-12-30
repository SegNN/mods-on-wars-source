package com.flpv.client.kpk;

import com.flpv.FLPV;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;

public class AppHostScreen extends Screen {
   protected final AppWindow app;
   private long lastFrame = System.nanoTime();

   public AppHostScreen(Component var1, Function<Runnable, AppWindow> var2) {
      super(var1);
      this.app = (AppWindow)var2.apply(() -> {
         if (this.minecraft != null) {
            this.minecraft.setScreen(null);
         }
      });
   }

   public AppWindow window() {
      return this.app;
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      long var5 = System.nanoTime();
      float var7 = Math.min((float)(var5 - this.lastFrame) / 1.0E9F, 0.1F);
      this.lastFrame = var5;

      try {
         draw(this.app, var1, var2, var3, var7);
      } catch (Throwable var9) {
         FLPV.LOGGER.error("FrontPole: window {} failed to render", this.getTitle().getString(), var9);
         if (this.minecraft != null) {
            this.minecraft.execute(() -> this.minecraft.setScreen(null));
         }
      }
   }

   public static void draw(AppWindow var0, GuiGraphics var1, double var2, double var4, float var6) {
      Window var7 = Minecraft.getInstance().getWindow();
      TabletSurfaceView var8 = TabletSurfaceView.fullscreen(var7.getWidth(), var7.getHeight());
      var1.flush();
      Matrix4f var9 = new Matrix4f(RenderSystem.getProjectionMatrix());
      VertexSorting var10 = RenderSystem.getVertexSorting();
      PoseStack var11 = RenderSystem.getModelViewStack();
      var11.pushPose();
      var11.setIdentity();
      RenderSystem.applyModelViewMatrix();

      try {
         RenderSystem.setProjectionMatrix(var8.projection(), VertexSorting.DISTANCE_TO_ORIGIN);
         RenderSystem.disableDepthTest();
         RenderSystem.disableCull();
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         var0.prepareSurface(var8);
         var0.render(var1, var2 * 800.0 / Math.max(1, var7.getGuiScaledWidth()), var4 * 528.0 / Math.max(1, var7.getGuiScaledHeight()), var6);
         var0.renderSurfaceOverlay(var8);
      } finally {
         RenderSystem.disableScissor();
         RenderSystem.setProjectionMatrix(var9, var10);
         var11.popPose();
         RenderSystem.applyModelViewMatrix();
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
      }
   }

   private double desktopX(double var1) {
      return var1 * 800.0 / Math.max(1, this.width);
   }

   private double desktopY(double var1) {
      return var1 * 528.0 / Math.max(1, this.height);
   }

   public void removed() {
      super.removed();
      this.app.close();
   }

   public void mouseMoved(double var1, double var3) {
      this.app.mouseMoved(this.desktopX(var1), this.desktopY(var3));
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      this.app.mouseClicked(this.desktopX(var1), this.desktopY(var3), var5);
      return true;
   }

   public boolean mouseReleased(double var1, double var3, int var5) {
      this.app.mouseReleased(this.desktopX(var1), this.desktopY(var3), var5);
      return true;
   }

   public boolean mouseScrolled(double var1, double var3, double var5) {
      this.app.mouseScrolled(this.desktopX(var1), this.desktopY(var3), var5);
      return true;
   }

   public boolean charTyped(char var1, int var2) {
      return this.app.charTyped(var1, var2) || super.charTyped(var1, var2);
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (var1 == 256) {
         this.app.handleBack();
         return true;
      } else {
         return this.app.keyPressed(var1, var2, var3) || super.keyPressed(var1, var2, var3);
      }
   }

   public boolean isPauseScreen() {
      return false;
   }
}
