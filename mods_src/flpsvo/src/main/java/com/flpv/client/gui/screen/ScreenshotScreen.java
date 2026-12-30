package com.flpv.client.gui.screen;

import com.flpv.client.screenshot.ImageTransferable;
import com.flpv.client.ui.FLPVUi;
import com.flpv.network.AdminRequestScreenshotPacket;
import com.flpv.network.DeleteScreenshotPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.RequestCapturedDataPacket;
import com.flpv.network.RequestScreenshotListPacket;
import com.flpv.network.ScreenshotListPacket;
import com.mojang.blaze3d.platform.NativeImage;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class ScreenshotScreen extends Screen {
   private static final Map<String, ResourceLocation> textureCache = new ConcurrentHashMap<>();
   private static final Map<String, DynamicTexture> loadedTextures = new ConcurrentHashMap<>();
   private static final Map<String, Integer> imageWidths = new ConcurrentHashMap<>();
   private static final Map<String, Integer> imageHeights = new ConcurrentHashMap<>();
   private List<ScreenshotListPacket.Entry> entries;
   private final List<String> onlinePlayers = new ArrayList<>();
   private ScreenshotListPacket.Entry selectedEntry = null;
   private String loadingFilename = null;
   private int chunksReceived = 0;
   private int totalChunks = 0;
   private byte[] loadedBytes = null;
   private double scrollOffsetLeft = 0.0;
   private double scrollOffsetRight = 0.0;

   public ScreenshotScreen(List<ScreenshotListPacket.Entry> var1) {
      super(Component.literal("Screenshot Viewer"));
      this.entries = var1;
   }

   public void updateEntries(List<ScreenshotListPacket.Entry> var1) {
      this.entries = var1;
      if (this.selectedEntry != null) {
         boolean var2 = false;

         for (ScreenshotListPacket.Entry var4 : var1) {
            if (var4.getFilename().equals(this.selectedEntry.getFilename())) {
               var2 = true;
               break;
            }
         }

         if (!var2) {
            this.selectedEntry = null;
         }
      }

      this.clampScrolls();
   }

   public void updateDownloadProgress(String var1, int var2, int var3) {
      if (this.selectedEntry != null && this.selectedEntry.getFilename().equals(var1)) {
         this.loadingFilename = var1;
         this.chunksReceived = var2;
         this.totalChunks = var3;
      }
   }

   public void onScreenshotDataReceived(String var1, byte[] var2) {
      if (this.selectedEntry != null && this.selectedEntry.getFilename().equals(var1)) {
         try {
            this.loadedBytes = var2;
            ResourceLocation var3 = textureCache.remove(var1);
            if (var3 != null && this.minecraft != null) {
               this.minecraft.getTextureManager().release(var3);
            }

            DynamicTexture var4 = loadedTextures.remove(var1);
            if (var4 != null) {
               var4.close();
            }

            ByteArrayInputStream var5 = new ByteArrayInputStream(var2);
            NativeImage var6 = NativeImage.read(var5);
            DynamicTexture var7 = new DynamicTexture(var6);
            String var8 = var1.toLowerCase().replaceAll("[^a-z0-9/._-]", "_");
            ResourceLocation var9 = new ResourceLocation("flpv", "captured_" + var8);
            if (this.minecraft != null) {
               this.minecraft.getTextureManager().register(var9, var7);
            }

            textureCache.put(var1, var9);
            loadedTextures.put(var1, var7);
            imageWidths.put(var1, var6.getWidth());
            imageHeights.put(var1, var6.getHeight());
            if (var1.equals(this.loadingFilename)) {
               this.loadingFilename = null;
            }
         } catch (Exception var10) {
            var10.printStackTrace();
            if (var1.equals(this.loadingFilename)) {
               this.loadingFilename = null;
            }
         }
      }
   }

   protected void init() {
      super.init();
      this.refreshOnlinePlayers();
      this.clampScrolls();
   }

   private void refreshOnlinePlayers() {
      this.onlinePlayers.clear();
      if (this.minecraft != null && this.minecraft.getConnection() != null) {
         for (PlayerInfo var2 : this.minecraft.getConnection().getOnlinePlayers()) {
            this.onlinePlayers.add(var2.getProfile().getName());
         }
      }
   }

   private void clampScrolls() {
      int var1 = this.height - 50;
      int var2 = this.entries.size() * 28;
      double var3 = Math.max(0, var2 - var1);
      this.scrollOffsetLeft = Math.max(0.0, Math.min(this.scrollOffsetLeft, var3));
      int var5 = this.onlinePlayers.size() * 25;
      double var6 = Math.max(0, var5 - var1);
      this.scrollOffsetRight = Math.max(0.0, Math.min(this.scrollOffsetRight, var6));
   }

   private void selectEntry(ScreenshotListPacket.Entry var1) {
      this.selectedEntry = var1;
      this.loadedBytes = null;
      String var2 = var1.getFilename();
      if (!textureCache.containsKey(var2)) {
         this.loadingFilename = var2;
         this.chunksReceived = 0;
         this.totalChunks = 0;
         FLPVNetwork.CHANNEL.sendToServer(new RequestCapturedDataPacket(var2));
      }
   }

   private void copySelectedToClipboard() {
      if (this.loadedBytes != null) {
         try {
            ByteArrayInputStream var1 = new ByteArrayInputStream(this.loadedBytes);
            BufferedImage var2 = ImageIO.read(var1);
            if (var2 != null) {
               ImageTransferable var3 = new ImageTransferable(var2);
               Toolkit.getDefaultToolkit().getSystemClipboard().setContents(var3, null);
               if (this.minecraft != null && this.minecraft.player != null) {
                  this.minecraft.player.sendSystemMessage(Component.literal("§a[ScreenshotMod] Снимок скопирован в буфер обмена!"));
               }
            }
         } catch (Exception var4) {
            var4.printStackTrace();
         }
      }
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      this.renderBackground(var1);
      int var5 = FLPVUi.getThemeColor();
      FLPVUi.text(var1, this.font, "\ud83d\udcbe АРХИВ СНИМКОВ (by FULLFUD)", 12, 10, var5);
      FLPVUi.text(var1, this.font, "\ud83d\udc65 В СЕТИ", this.width - 142, 10, var5);
      int var6 = this.height - 50;
      FLPVUi.panel(var1, 5, 23, 140, this.height - 48);
      var1.enableScissor(5, 25, 145, this.height - 27);

      for (int var7 = 0; var7 < this.entries.size(); var7++) {
         ScreenshotListPacket.Entry var8 = this.entries.get(var7);
         int var9 = 27 + var7 * 28 - (int)this.scrollOffsetLeft;
         boolean var10 = var2 >= 5 && var2 <= 145 && var3 >= 25 && var3 <= this.height - 25 && var3 >= var9 && var3 < var9 + 26;
         boolean var11 = this.selectedEntry != null && this.selectedEntry.getFilename().equals(var8.getFilename());
         if (var11) {
            var1.fill(7, var9, 143, var9 + 26, var5 & 16777215 | 1073741824);
         } else if (var10) {
            var1.fill(7, var9, 143, var9 + 26, 369098751);
         }

         FLPVUi.text(var1, this.font, var8.getPlayerName(), 10, var9 + 2, var11 ? var5 : -1);
         FLPVUi.text(var1, this.font, var8.getDateTime(), 10, var9 + 14, -5924732);
      }

      var1.disableScissor();
      int var30 = this.entries.size() * 28;
      if (var30 > var6) {
         double var31 = var30 - var6;
         int var37 = Math.max(10, var6 * var6 / var30);
         int var40 = 25 + (int)(this.scrollOffsetLeft * (var6 - var37) / var31);
         var1.fill(142, 25, 144, this.height - 27, 553648127);
         var1.fill(142, var40, 144, var40 + var37, var5 & 16777215 | -1442840576);
      }

      FLPVUi.panel(var1, this.width - 145, 23, 140, this.height - 48);
      var1.enableScissor(this.width - 145, 25, this.width - 5, this.height - 27);

      for (int var32 = 0; var32 < this.onlinePlayers.size(); var32++) {
         String var34 = this.onlinePlayers.get(var32);
         int var38 = 27 + var32 * 25 - (int)this.scrollOffsetRight;
         boolean var41 = var2 >= this.width - 145
            && var2 <= this.width - 5
            && var3 >= 25
            && var3 <= this.height - 25
            && var3 >= var38
            && var3 < var38 + 23;
         if (var41) {
            var1.fill(this.width - 143, var38, this.width - 7, var38 + 23, 285212671);
         }

         FLPVUi.text(var1, this.font, var34, this.width - 140, var38 + 7, -1);
         int var12 = this.width - 48;
         int var13 = var38 + 4;
         boolean var14 = var2 >= var12 && var2 <= var12 + 38 && var3 >= var13 && var3 <= var13 + 16 && var3 >= 25 && var3 <= this.height - 25;
         FLPVUi.control(var1, var12, var13, 38, 16, var14, false);
         var1.drawCenteredString(this.font, "Снять", var12 + 19, var13 + 4, var14 ? -1 : -5924732);
      }

      var1.disableScissor();
      int var33 = this.onlinePlayers.size() * 25;
      if (var33 > var6) {
         double var35 = var33 - var6;
         int var42 = Math.max(10, var6 * var6 / var33);
         int var44 = 25 + (int)(this.scrollOffsetRight * (var6 - var42) / var35);
         var1.fill(this.width - 7, 25, this.width - 5, this.height - 27, 553648127);
         var1.fill(this.width - 7, var44, this.width - 5, var44 + var42, var5 & 16777215 | -1442840576);
      }

      short var36 = 150;
      int var39 = this.width - 150;
      byte var43 = 23;
      int var45 = this.height - 25;
      int var46 = var39 - var36;
      int var47 = var45 - var43;
      FLPVUi.panel(var1, var36, var43, var46, var47);
      if (this.selectedEntry == null) {
         var1.drawCenteredString(this.font, "Выберите снимок из архива слева", this.width / 2, this.height / 2 - 10, -5924732);
         var1.drawCenteredString(this.font, "Или запросите новый у игрока справа", this.width / 2, this.height / 2 + 10, -10594999);
      } else {
         String var15 = this.selectedEntry.getFilename();
         if (var15.equals(this.loadingFilename)) {
            int var16 = this.totalChunks > 0 ? this.chunksReceived * 100 / this.totalChunks : 0;
            var1.drawCenteredString(this.font, "Загрузка изображения... " + var16 + "%", this.width / 2, this.height / 2, var5);
         } else if (textureCache.containsKey(var15)) {
            ResourceLocation var49 = textureCache.get(var15);
            int var17 = imageWidths.getOrDefault(var15, 1920);
            int var18 = imageHeights.getOrDefault(var15, 1080);
            double var19 = (double)var17 / var18;
            double var21 = (double)var46 / var47;
            int var23;
            int var24;
            if (var19 > var21) {
               var23 = var46 - 8;
               var24 = (int)(var23 / var19);
            } else {
               var24 = var47 - 8;
               var23 = (int)(var24 * var19);
            }

            int var25 = var36 + (var46 - var23) / 2;
            int var26 = var43 + (var47 - var24) / 2;
            var1.blit(var49, var25, var26, var23, var24, 0.0F, 0.0F, var17, var18, var17, var18);
         } else {
            var1.drawCenteredString(this.font, "Не удалось загрузить скриншот", this.width / 2, this.height / 2, -43691);
         }
      }

      int var48 = this.height - 21;
      int var50 = this.height - 5;
      int var51 = var50 - var48;
      int var52 = this.width / 2 - 125;
      int var53 = this.width / 2 - 45;
      boolean var20 = var2 >= var52 && var2 <= var53 && var3 >= var48 && var3 <= var50;
      FLPVUi.control(var1, var52, var48, var53 - var52, var51, var20, false);
      var1.drawCenteredString(this.font, "\ud83d\udd04 Обновить", (var52 + var53) / 2, var48 + 4, -1);
      int var54 = this.width / 2 - 40;
      int var22 = this.width / 2 + 40;
      boolean var55 = this.selectedEntry != null
         && !this.selectedEntry.getFilename().equals(this.loadingFilename)
         && textureCache.containsKey(this.selectedEntry.getFilename());
      boolean var56 = var55 && var2 >= var54 && var2 <= var22 && var3 >= var48 && var3 <= var50;
      FLPVUi.control(var1, var54, var48, var22 - var54, var51, var56, false);
      var1.drawCenteredString(this.font, "\ud83d\udccb Копировать", (var54 + var22) / 2, var48 + 4, var55 ? -1 : -10594999);
      int var57 = this.width / 2 + 45;
      int var58 = this.width / 2 + 125;
      boolean var27 = this.selectedEntry != null;
      boolean var28 = var27 && var2 >= var57 && var2 <= var58 && var3 >= var48 && var3 <= var50;
      if (var27) {
         int var29 = var28 ? -46518 : -1432804830;
         var1.fill(var57, var48, var58, var50, var29);
         FLPVUi.outline(var1, var57, var48, var58 - var57, var51, 1442840575);
         if (var28) {
            var1.fill(var57 + 1, var48 + 1, var58 - 1, var48 + 3, -46518);
         }
      } else {
         FLPVUi.control(var1, var57, var48, var58 - var57, var51, false, false);
      }

      var1.drawCenteredString(this.font, "\ud83d\uddd1️ Удалить", (var57 + var58) / 2, var48 + 4, var27 ? -1 : -10594999);
      super.render(var1, var2, var3, var4);
   }

   public boolean mouseScrolled(double var1, double var3, double var5) {
      if (var1 >= 5.0 && var1 <= 145.0) {
         this.scrollOffsetLeft -= var5 * 16.0;
         this.clampScrolls();
         return true;
      } else if (var1 >= this.width - 145 && var1 <= this.width - 5) {
         this.scrollOffsetRight -= var5 * 16.0;
         this.clampScrolls();
         return true;
      } else {
         return super.mouseScrolled(var1, var3, var5);
      }
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (var5 == 0) {
         if (var1 >= 5.0 && var1 <= 145.0 && var3 >= 25.0 && var3 <= this.height - 25) {
            for (int var6 = 0; var6 < this.entries.size(); var6++) {
               int var7 = 27 + var6 * 28 - (int)this.scrollOffsetLeft;
               if (var3 >= var7 && var3 < var7 + 26) {
                  this.selectEntry(this.entries.get(var6));
                  return true;
               }
            }
         }

         if (var1 >= this.width - 145 && var1 <= this.width - 5 && var3 >= 25.0 && var3 <= this.height - 25) {
            for (int var23 = 0; var23 < this.onlinePlayers.size(); var23++) {
               int var25 = 27 + var23 * 25 - (int)this.scrollOffsetRight;
               int var8 = this.width - 48;
               int var9 = var25 + 4;
               if (var1 >= var8 && var1 <= var8 + 38 && var3 >= var9 && var3 <= var9 + 16) {
                  String var10 = this.onlinePlayers.get(var23);
                  FLPVNetwork.CHANNEL.sendToServer(new AdminRequestScreenshotPacket(var10));
                  return true;
               }
            }
         }

         int var24 = this.height - 21;
         int var26 = this.height - 5;
         int var27 = this.width / 2 - 125;
         int var28 = this.width / 2 - 45;
         if (var1 >= var27 && var1 <= var28 && var3 >= var24 && var3 <= var26) {
            FLPVNetwork.CHANNEL.sendToServer(new RequestScreenshotListPacket());
            this.refreshOnlinePlayers();
            return true;
         }

         int var29 = this.width / 2 - 40;
         int var11 = this.width / 2 + 40;
         if (this.selectedEntry != null && var1 >= var29 && var1 <= var11 && var3 >= var24 && var3 <= var26) {
            this.copySelectedToClipboard();
            return true;
         }

         short var12 = 150;
         int var13 = this.width - 150;
         byte var14 = 23;
         int var15 = this.height - 25;
         if (this.selectedEntry != null && var1 >= var12 && var1 <= var13 && var3 >= var14 && var3 <= var15) {
            this.copySelectedToClipboard();
            return true;
         }

         int var16 = this.width / 2 + 45;
         int var17 = this.width / 2 + 125;
         if (this.selectedEntry != null && var1 >= var16 && var1 <= var17 && var3 >= var24 && var3 <= var26) {
            String var18 = this.selectedEntry.getFilename();
            FLPVNetwork.CHANNEL.sendToServer(new DeleteScreenshotPacket(var18));
            ResourceLocation var19 = textureCache.remove(var18);
            if (var19 != null && this.minecraft != null) {
               this.minecraft.getTextureManager().release(var19);
            }

            DynamicTexture var20 = loadedTextures.remove(var18);
            if (var20 != null) {
               try {
                  var20.close();
               } catch (Exception var22) {
               }
            }

            imageWidths.remove(var18);
            imageHeights.remove(var18);
            this.selectedEntry = null;
            this.loadedBytes = null;
            return true;
         }
      }

      return super.mouseClicked(var1, var3, var5);
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void removed() {
      for (Entry var2 : textureCache.entrySet()) {
         if (this.minecraft != null) {
            this.minecraft.getTextureManager().release((ResourceLocation)var2.getValue());
         }
      }

      for (DynamicTexture var6 : loadedTextures.values()) {
         try {
            var6.close();
         } catch (Exception var4) {
            var4.printStackTrace();
         }
      }

      loadedTextures.clear();
      textureCache.clear();
      imageWidths.clear();
      imageHeights.clear();
      super.removed();
   }
}
