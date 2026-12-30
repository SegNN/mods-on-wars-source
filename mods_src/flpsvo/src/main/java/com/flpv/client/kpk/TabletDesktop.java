package com.flpv.client.kpk;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public final class TabletDesktop implements AutoCloseable {
   private static final ResourceLocation CURSOR = new ResourceLocation("kpk", "textures/cursor.png");
   private TextureTarget target;
   private final List<TabletWindow> windows = new ArrayList<>();
   private TabletWindow focused;
   private final Map<Integer, TabletWindow> captures = new HashMap<>();
   private final Set<Integer> pressedButtons = new HashSet<>();
   private final TabletCursor cursor = new TabletCursor();
   private static final int SIDE_BAND = 70;
   private static final int SIDE_EDGE = 637534208;
   private static final int TOP_BAND = 40;
   private static final int TOP_EDGE = 369098752;

   public TabletDesktop() {
      this.ensureTarget();
   }

   private void ensureTarget() {
      Window var1 = Minecraft.getInstance().getWindow();
      int var2 = Math.max(2, Math.min(4, (int)Math.ceil(Math.max(var1.getWidth() / 800.0, var1.getHeight() / 528.0))));
      int var3 = 800 * var2;
      int var4 = 528 * var2;
      if (this.target == null || this.target.width != var3 || this.target.height != var4) {
         if (this.target != null) {
            this.target.destroyBuffers();
         }

         this.target = new TextureTarget(var3, var4, true, Minecraft.ON_OSX);
         this.target.setClearColor(0.0F, 0.0F, 0.0F, 1.0F);
         this.target.setFilterMode(9729);
      }
   }

   public void addWindow(TabletWindow var1) {
      this.windows.add(var1);
   }

   public void openApp(TabletWindow var1) {
      this.windows.add(var1);
      if (this.focused != null) {
         this.focused.setFocused(false);
      }

      this.focused = var1;
      var1.setFocused(true);
   }

   public float fullscreen() {
      return this.windows.isEmpty() ? 0.0F : this.windows.get(this.windows.size() - 1).fullscreen();
   }

   public boolean back() {
      return !this.windows.isEmpty() && this.windows.get(this.windows.size() - 1).handleBack();
   }

   private int firstVisible() {
      for (int var1 = this.windows.size() - 1; var1 > 0; var1--) {
         if (this.windows.get(var1).isOpaque()) {
            return var1;
         }
      }

      return 0;
   }

   public void removeWindow(TabletWindow var1) {
      this.windows.remove(var1);
      if (this.focused == var1) {
         this.focused.setFocused(false);
         this.focused = null;
      }

      this.captures.entrySet().removeIf(var2 -> {
         if (var2.getValue() != var1) {
            return false;
         } else {
            var1.mouseCaptureCancelled(this.cursor.x(), this.cursor.y(), var2.getKey());
            return true;
         }
      });
   }

   public TabletCursor cursor() {
      return this.cursor;
   }

   public void moveCursor(double var1, double var3) {
      this.cursor.move(var1, var3);

      for (TabletWindow var6 : this.windows) {
         var6.mouseMoved(this.cursor.x(), this.cursor.y());
      }
   }

   public void render(float var1) {
      this.ensureTarget();
      RenderSystem.colorMask(true, true, true, true);
      this.target.clear(Minecraft.ON_OSX);
      this.target.bindWrite(true);
      RenderSystem.colorMask(true, true, true, false);

      try {
         RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F, 800.0F, 528.0F, 0.0F, -1000.0F, 1000.0F), VertexSorting.ORTHOGRAPHIC_Z);
         RenderSystem.disableDepthTest();
         GuiGraphics var2 = new GuiGraphics(Minecraft.getInstance(), Minecraft.getInstance().renderBuffers().bufferSource());

         for (int var3 = this.firstVisible(); var3 < this.windows.size(); var3++) {
            this.windows.get(var3).render(var2, this.cursor.x(), this.cursor.y(), var1);
         }

         var2.flush();
         drawVignette(var2.pose().last().pose());
      } finally {
         RenderSystem.colorMask(true, true, true, true);
      }

      RenderSystem.bindTexture(this.target.getColorTextureId());
      GL30.glGenerateMipmap(3553);
      GL11.glTexParameteri(3553, 10241, 9987);
      GL11.glTexParameteri(3553, 10240, 9729);
   }

   private static void drawVignette(Matrix4f var0) {
      float var1 = 800.0F;
      float var2 = 528.0F;
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      BufferBuilder var3 = Tesselator.getInstance().getBuilder();
      var3.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
      band(var3, var0, 0.0F, 0.0F, 70.0F, var2, 637534208, 0, 0, 637534208);
      band(var3, var0, var1 - 70.0F, 0.0F, var1, var2, 0, 637534208, 637534208, 0);
      band(var3, var0, 0.0F, 0.0F, var1, 40.0F, 369098752, 369098752, 0, 0);
      band(var3, var0, 0.0F, var2 - 40.0F, var1, var2, 0, 0, 369098752, 369098752);
      BufferUploader.drawWithShader(var3.end());
   }

   private static void band(BufferBuilder var0, Matrix4f var1, float var2, float var3, float var4, float var5, int var6, int var7, int var8, int var9) {
      var0.vertex(var1, var2, var5, 0.0F).color(var9).endVertex();
      var0.vertex(var1, var4, var5, 0.0F).color(var8).endVertex();
      var0.vertex(var1, var4, var3, 0.0F).color(var7).endVertex();
      var0.vertex(var1, var2, var3, 0.0F).color(var6).endVertex();
   }

   public int texture() {
      return this.target.getColorTextureId();
   }

   public void prepareSurface(TabletSurfaceView var1) {
      for (int var2 = this.firstVisible(); var2 < this.windows.size(); var2++) {
         this.windows.get(var2).prepareSurface(var1);
      }
   }

   public void renderSurfaceOverlays(TabletSurfaceView var1) {
      for (int var2 = this.firstVisible(); var2 < this.windows.size(); var2++) {
         this.windows.get(var2).renderSurfaceOverlay(var1);
      }

      if (!KpkCameraFeed.showing()) {
         Vector2f var19 = var1.project(0.0, 0.0);
         Vector2f var3 = var1.project(800.0, 528.0);
         int var4 = Minecraft.getInstance().getWindow().getHeight();
         int var5 = (int)Math.floor(Math.min(var19.x, var3.x));
         int var6 = (int)Math.ceil(Math.max(var19.x, var3.x));
         int var7 = (int)Math.floor(Math.min(var19.y, var3.y));
         int var8 = (int)Math.ceil(Math.max(var19.y, var3.y));
         RenderSystem.enableScissor(Math.max(0, var5), Math.max(0, var4 - var8), Math.max(0, var6 - var5), Math.max(0, var8 - var7));
         RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
         RenderSystem.setShaderTexture(0, CURSOR);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         float var9 = Math.max(0.01F, var1.scaleX());
         float var10 = Math.max(0.01F, var1.scaleY());
         float var11 = Math.min(1.0F, Math.min(var9, var10));
         float var12 = var11 / var9;
         float var13 = var11 / var10;
         float var14 = (float)this.cursor.x() - 8.0F * var12;
         float var15 = (float)this.cursor.y() - 2.0F * var13;
         float var16 = 48.0F * var12;
         float var17 = 48.0F * var13;
         BufferBuilder var18 = Tesselator.getInstance().getBuilder();
         var18.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
         TabletHomeMenu.vertex(var18, var1, var14, var15 + var17, 0.0F, 1.0F);
         TabletHomeMenu.vertex(var18, var1, var14 + var16, var15 + var17, 1.0F, 1.0F);
         TabletHomeMenu.vertex(var18, var1, var14 + var16, var15, 1.0F, 0.0F);
         TabletHomeMenu.vertex(var18, var1, var14, var15, 0.0F, 0.0F);
         BufferUploader.drawWithShader(var18.end());
         RenderSystem.disableScissor();
      }
   }

   TabletHomeMenu homeMenu() {
      return this.windows.stream().filter(var0 -> var0 instanceof TabletHomeMenu).map(var0 -> (TabletHomeMenu)var0).findFirst().orElseThrow();
   }

   public boolean mouseClicked(int var1) {
      if (var1 >= 0 && var1 <= 7) {
         if (!this.pressedButtons.add(var1)) {
            return true;
         } else {
            TabletSounds.playClick();
            double var2 = this.cursor.x();
            double var4 = this.cursor.y();

            for (int var6 = this.windows.size() - 1; var6 >= 0; var6--) {
               TabletWindow var7 = this.windows.get(var6);
               if (var7.isMouseOver(var2, var4)) {
                  if (this.focused != null) {
                     this.focused.setFocused(false);
                  }

                  this.focused = var7;
                  this.focused.setFocused(true);
                  this.windows.remove(var6);
                  this.windows.add(var7);
                  if (var7.mouseClicked(var2, var4, var1)) {
                     this.captures.put(var1, var7);
                  }

                  return true;
               }
            }

            if (this.focused != null) {
               this.focused.setFocused(false);
            }

            this.focused = null;
            return true;
         }
      } else {
         return false;
      }
   }

   public boolean isMouseButtonDown(int var1) {
      return this.pressedButtons.contains(var1);
   }

   public boolean mouseReleased(int var1) {
      if (!this.pressedButtons.remove(var1)) {
         return false;
      } else {
         TabletWindow var2 = this.captures.remove(var1);
         return var2 != null && var2.mouseReleased(this.cursor.x(), this.cursor.y(), var1);
      }
   }

   public boolean mouseDragged(int var1, double var2, double var4) {
      TabletWindow var6 = this.captures.get(var1);
      return var6 != null && var6.mouseDragged(this.cursor.x(), this.cursor.y(), var1, var2, var4);
   }

   public boolean mouseScrolled(double var1) {
      double var3 = this.cursor.x();
      double var5 = this.cursor.y();

      for (int var7 = this.windows.size() - 1; var7 >= 0; var7--) {
         TabletWindow var8 = this.windows.get(var7);
         if (var8.isMouseOver(var3, var5) && var8.mouseScrolled(var3, var5, var1)) {
            return true;
         }
      }

      return false;
   }

   public boolean keyboardCaptured() {
      return this.focused != null && this.focused.capturesKeyboard();
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      return this.focused != null && this.focused.keyPressed(var1, var2, var3);
   }

   public boolean keyReleased(int var1, int var2, int var3) {
      return this.focused != null && this.focused.keyReleased(var1, var2, var3);
   }

   public boolean charTyped(char var1, int var2) {
      return this.focused != null && this.focused.charTyped(var1, var2);
   }

   public void releaseMouseButtons() {
      HashMap<Integer, TabletWindow> var1 = new HashMap<>(this.captures);
      this.captures.clear();
      this.pressedButtons.clear();
      var1.forEach((var1x, var2) -> var2.mouseCaptureCancelled(this.cursor.x(), this.cursor.y(), var1x));
   }

   @Override
   public void close() {
      this.releaseMouseButtons();
      if (this.focused != null) {
         this.focused.setFocused(false);
      }

      this.windows.forEach(TabletWindow::close);
      this.target.destroyBuffers();
      this.windows.clear();
      this.focused = null;
   }
}
