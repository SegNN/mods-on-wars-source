package com.flpv.client.kpk;

import com.flpv.client.kpk.app.Apps;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.kpk.app.AvatarCache;
import com.flpv.client.kpk.app.CameraApp;
import com.flpv.client.kpk.app.ItemIcons;
import com.flpv.network.FLPVKpkStateC2SPacket;
import com.flpv.network.FLPVNetwork;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import org.joml.Vector2f;
import org.lwjgl.glfw.GLFW;

public final class TabletScreen extends Screen {
   private final TabletRenderer renderer;
   private final TabletDesktop desktop;
   private final TabletHomeMenu homeMenu;
   private float closeProgress;
   private long lastFrame = System.nanoTime();
   private boolean closing;
   private boolean disposed;
   private boolean stateSent;
   private double lastMouseX = Double.NaN;
   private double lastMouseY = Double.NaN;
   private double dragDX;
   private double dragDY;
   private TabletMapWindow map;
   private TabletWindow app;
   private MenuSection current;

   public TabletScreen() throws IOException {
      super(Component.translatable("screen.kpk"));
      this.renderer = new TabletRenderer();
      this.desktop = new TabletDesktop();
      this.homeMenu = new TabletHomeMenu();
      this.desktop.addWindow(this.homeMenu);
      this.homeMenu.setSectionHandler(this::openSection);
      if (TabletMemory.unlocked()) {
         this.homeMenu.unlockNow();
      }

      MenuSection var1 = TabletMemory.section();
      if (var1 != null) {
         this.openSection(var1);
         if (this.app instanceof AppWindow var2) {
            var2.showAtOnce();
         }
      }
   }

   void openSection(MenuSection var1) {
      if (TabletAccess.visible(var1)) {
         if (var1 == MenuSection.TERRITORIES && this.map == null && this.app == null) {
            this.map = new TabletMapWindow(this::closeMap);
            this.current = var1;
            this.desktop.openApp(this.map);
         } else if (this.app == null && this.map == null) {
            TabletWindow var2 = Apps.create(var1, this::closeApp);
            if (var2 != null) {
               this.app = var2;
               this.current = var1;
               if (var2 instanceof AppWindow var3) {
                  Vector2f var4 = this.homeMenu.origin(var1);
                  var3.setOpenOrigin(var4.x, var4.y);
               }

               this.desktop.openApp(this.app);
            }
         }
      }
   }

   public void switchTo(MenuSection var1) {
      if (!this.closing) {
         this.removeApp();
         this.closeMap();
         this.current = null;
         this.openSection(var1);
         if (this.app instanceof AppWindow var2) {
            var2.showAtOnce();
         }
      }
   }

   private void closeMap() {
      if (this.map != null) {
         this.desktop.removeWindow(this.map);
         this.map = null;
         this.current = null;
      }
   }

   private void closeApp() {
      this.removeApp();
      this.current = null;
   }

   private void removeApp() {
      if (this.app != null) {
         TabletWindow var1 = this.app;
         this.app = null;
         this.desktop.removeWindow(var1);
         var1.close();
      }
   }

   public void openChild(Function<Runnable, ? extends TabletWindow> var1) {
      MenuSection var2 = this.current;
      if (!this.closing && this.app != null && var2 != null) {
         this.removeApp();
         this.app = (TabletWindow)var1.apply(() -> {
            this.removeApp();
            this.current = null;
            this.openSection(var2);
         });
         this.desktop.openApp(this.app);
      }
   }

   TabletWindow appWindow() {
      return this.app;
   }

   public TabletDesktop desktop() {
      return this.desktop;
   }

   public TabletHomeMenu homeMenu() {
      return this.homeMenu;
   }

   boolean pickupFinished() {
      return this.renderer.pickupFinished();
   }

   float readingProgress() {
      return this.renderer.readingProgress();
   }

   float fullscreenProgress() {
      return this.renderer.fullscreenProgress();
   }

   TabletSurfaceView surfaceView() {
      return this.renderer.surfaceView();
   }

   TabletMapWindow mapWindow() {
      return this.map;
   }

   boolean closing() {
      return this.closing;
   }

   protected void init() {
      if (this.disposed) {
         this.minecraft.tell(this::takeAgain);
      } else {
         GLFW.glfwSetInputMode(this.minecraft.getWindow().getWindow(), 208897, 212995);
         this.lastMouseX = this.lastMouseY = Double.NaN;
         if (!this.stateSent && !this.closing) {
            this.stateSent = true;
            TabletSounds.take();
            FLPVNetwork.sendToServerSafe(new FLPVKpkStateC2SPacket(true));
            AppsClient.onTabletOpened();
         }
      }
   }

   private void takeAgain() {
      if (this.minecraft.screen == this) {
         try {
            this.minecraft.setScreen(new TabletScreen());
         } catch (IOException var2) {
            this.minecraft.setScreen(null);
         }
      }
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      if (!this.disposed) {
         long var5 = System.nanoTime();
         float var7 = Math.min((float)(var5 - this.lastFrame) / 1.0E9F, 0.1F);
         this.lastFrame = var5;
         if (this.closing) {
            this.closeProgress = Math.min(1.0F, this.closeProgress + var7 / 0.32F);
         }

         if (this.closeProgress >= 1.0F) {
            this.minecraft.setScreen(null);
         } else {
            this.renderer.render(var1, this.desktop, this.width, this.height, this.closeProgress, var7);
         }
      }
   }

   public void mouseMoved(double var1, double var3) {
      double var5 = var1 * this.minecraft.getWindow().getScreenWidth() / this.width;
      double var7 = var3 * this.minecraft.getWindow().getScreenHeight() / this.height;
      this.dragDX = this.dragDY = 0.0;
      if (this.app instanceof CameraApp && Double.isFinite(this.lastMouseX) && !this.closing && this.minecraft.isWindowActive() && this.minecraft.player != null) {
         double var23 = (Double)this.minecraft.options.sensitivity().get() * 0.6 + 0.2;
         double var24 = var23 * var23 * var23 * 8.0;
         this.minecraft
            .player
            .turn((var5 - this.lastMouseX) * var24, (var7 - this.lastMouseY) * var24 * (this.minecraft.options.invertYMouse().get() ? -1 : 1));
         this.lastMouseX = var5;
         this.lastMouseY = var7;
      } else {
         if (Double.isFinite(this.lastMouseX) && !this.closing && this.minecraft.isWindowActive()) {
            double var9 = this.desktop.cursor().x();
            double var11 = this.desktop.cursor().y();
            double var13 = 1.0;
            double var15 = 1.0;
            TabletSurfaceView var17 = this.renderer.surfaceView();
            if (var17 != null) {
               float var18 = Math.max(0.0F, Math.min(1.0F, this.renderer.fullscreenProgress()));
               double var19 = Math.max(0.01, (double)var17.scaleX()) * this.minecraft.getWindow().getScreenWidth() / this.minecraft.getWindow().getWidth();
               double var21 = Math.max(0.01, (double)var17.scaleY()) * this.minecraft.getWindow().getScreenHeight() / this.minecraft.getWindow().getHeight();
               var13 = 1.0 + (1.0 / var19 - 1.0) * var18;
               var15 = 1.0 + (1.0 / var21 - 1.0) * var18;
            }

            this.desktop.moveCursor((var5 - this.lastMouseX) * var13, (var7 - this.lastMouseY) * var15);
            this.dragDX = this.desktop.cursor().x() - var9;
            this.dragDY = this.desktop.cursor().y() - var11;
         }

         this.lastMouseX = var5;
         this.lastMouseY = var7;
      }
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (!this.desktop.keyboardCaptured() && ClientEvents.TOGGLE.matchesMouse(var5)) {
         this.onClose();
         return true;
      } else if (var5 == 1 && this.app instanceof CameraApp && !this.closing) {
         this.desktop.back();
         return true;
      } else {
         if (!this.closing) {
            this.renderer.press(true, this.desktop.cursor().y());
            this.desktop.mouseClicked(var5);
         }

         return true;
      }
   }

   public boolean mouseReleased(double var1, double var3, int var5) {
      this.renderer.press(false, 0.0);
      this.desktop.mouseReleased(var5);
      return true;
   }

   public boolean mouseDragged(double var1, double var3, int var5, double var6, double var8) {
      if (!this.closing) {
         this.desktop.mouseDragged(var5, this.dragDX, this.dragDY);
      }

      return true;
   }

   public boolean mouseScrolled(double var1, double var3, double var5) {
      if (!this.closing) {
         this.desktop.mouseScrolled(var5);
      }

      return true;
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (var1 == 256 && !this.closing && this.desktop.back()) {
         return true;
      } else if (var1 != 256 && (this.desktop.keyboardCaptured() || !ClientEvents.TOGGLE.isActiveAndMatches(InputConstants.getKey(var1, var2)))) {
         if (!this.closing) {
            this.desktop.keyPressed(var1, var2, var3);
         }

         return true;
      } else {
         this.onClose();
         return true;
      }
   }

   public boolean keyReleased(int var1, int var2, int var3) {
      this.desktop.keyReleased(var1, var2, var3);
      return true;
   }

   public boolean charTyped(char var1, int var2) {
      if (!this.closing) {
         this.desktop.charTyped(var1, var2);
      }

      return true;
   }

   public void onClose() {
      if (!this.closing) {
         this.desktop.releaseMouseButtons();
         this.renderer.press(false, 0.0);
         TabletSounds.away();
         this.tellServer();
      }

      this.closing = true;
   }

   public void onFilesDrop(List<Path> var1) {
      if (this.app instanceof AppWindow var2) {
         var2.filesDropped(var1);
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void tick() {
      if (this.minecraft.player == null || !this.minecraft.player.isAlive()) {
         this.minecraft.setScreen(null);
      }
   }

   public void removed() {
      if (!this.disposed) {
         TabletMemory.save(this.current, !this.homeMenu.isLocked());
      }

      if (!this.disposed) {
         this.disposed = true;
         this.desktop.close();
         this.renderer.close();
         if (MinimapHud.enabled()) {
            MapFog.release();
         } else {
            MapStore.release();
         }

         TabletText.clear();
         AvatarCache.clear();
         ItemIcons.clear();
      }

      long var1 = this.minecraft.getWindow().getWindow();
      GLFW.glfwSetInputMode(var1, 208897, 212993);
      this.tellServer();
      if (this.minecraft.player != null) {
         this.minecraft.gameRenderer.itemInHandRenderer.itemUsed(InteractionHand.MAIN_HAND);
      }
   }

   private void tellServer() {
      if (this.stateSent) {
         this.stateSent = false;
         FLPVNetwork.sendToServerSafe(new FLPVKpkStateC2SPacket(false));
      }
   }
}
