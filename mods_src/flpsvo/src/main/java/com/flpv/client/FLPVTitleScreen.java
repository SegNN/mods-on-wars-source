package com.flpv.client;

import com.flpv.client.gui.menu.FLPVCaseScreen;
import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.gui.menu.FLPVShopScreen;
import com.flpv.client.gui.menu.FLPVTitleBaseScreen;
import com.flpv.client.gui.menu.FLPVTopBar;
import com.flpv.network.FLPVSyncUserDataPacket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class FLPVTitleScreen extends FLPVTitleBaseScreen {
   private final List<FLPVTitleScreen.SmokeParticle> particles = new ArrayList<>();

   public static void syncInventoryFromServer(List<String> var0, List<FLPVSyncUserDataPacket.ItemData> var1) {
      ArrayList var2 = new ArrayList();
      String var3 = null;

      for (FLPVSyncUserDataPacket.ItemData var5 : var1) {
         FLPVTitleScreen.Rarity var6 = FLPVTitleScreen.Rarity.COMMON;

         try {
            var6 = FLPVTitleScreen.Rarity.valueOf(var5.rarity().toUpperCase(Locale.ROOT));
         } catch (Exception var8) {
         }

         FLPVTitleScreen.InventoryItem var7 = new FLPVTitleScreen.InventoryItem(var5.name(), var6, var5.type(), var5.patchId(), var5.knifeId(), var5.count());
         var7.durationDays = var5.durationDays();
         var7.equipped = var0.contains(var5.name());
         if (var7.equipped && (var5.patchId() != null || var5.type() != null && (var5.type().equals("Патч") || var5.type().contains("нашив")))) {
            var3 = var5.patchId() != null && !var5.patchId().isEmpty() ? var5.patchId() : var5.name();
         }

         var2.add(var7);
      }

      if (var3 != null) {
         FLPVClientData.equippedPatch = var3;
      }

      FLPVClientData.cachedInventory.clear();
      FLPVClientData.cachedInventory.addAll(var2);
      FLPVClientData.inventorySynced = true;
   }

   public static void handleOpenCaseResponse(String var0, String var1, String var2, String var3, String var4, int var5, String var6) {
      Minecraft var7 = Minecraft.getInstance();
      if (var7.screen instanceof FLPVCaseScreen var8) {
         var8.onServerReward(var0, var1, var2, var3, var4, var5, var6);
      } else {
         FLPVCaseScreen var10 = new FLPVCaseScreen(var6);
         var7.setScreen(var10);
         var10.onServerReward(var0, var1, var2, var3, var4, var5, var6);
      }
   }

   public static boolean isSecondaryWeapon(String var0) {
      if (var0 == null) {
         return false;
      } else {
         String var1 = var0.toLowerCase(Locale.ROOT);
         return var1.contains("рпо") || var1.contains("m72") || var1.contains("рпг") || var1.contains("law") || var1.contains("шмель");
      }
   }

   public static void handlePurchaseResult(int var0, boolean var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var2.screen instanceof FLPVShopScreen var3) {
         var3.onPurchaseResult(var0, var1);
      }
   }

   public FLPVTitleScreen() {
      super(Component.literal("FrontPole Main Menu"), FLPVTopBar.NavTab.NONE);

      for (int var1 = 0; var1 < 30; var1++) {
         this.particles.add(new FLPVTitleScreen.SmokeParticle((float)(Math.random() * 1920.0), (float)(Math.random() * 1080.0)));
      }
   }

   @Override
   protected void renderMenuContent(GuiGraphics var1, int var2, int var3, int var4, int var5, float var6) {
      FLPVMenusDesign.drawFullscreenBackground(var1, FLPVMenusDesign.TEX_BACKGROUND, var2, var3);

      for (FLPVTitleScreen.SmokeParticle var8 : this.particles) {
         var8.update(var2, var3);
         var8.render(var1);
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }

   @Override
   protected boolean shouldRenderSunRays() {
      return true;
   }

   public static class InventoryItem {
      public String name;
      public FLPVTitleScreen.Rarity rarity;
      public String type;
      public String patchId;
      public String knifeId;
      public int count;
      public int durationDays;
      public boolean equipped;

      public InventoryItem(String var1, FLPVTitleScreen.Rarity var2, String var3) {
         this(var1, var2, var3, null, null, 1);
      }

      public InventoryItem(String var1, FLPVTitleScreen.Rarity var2, String var3, int var4) {
         this(var1, var2, var3, null, null, var4);
      }

      public InventoryItem(String var1, FLPVTitleScreen.Rarity var2, String var3, String var4) {
         this(var1, var2, var3, var4, null, 1);
      }

      public InventoryItem(String var1, FLPVTitleScreen.Rarity var2, String var3, String var4, String var5, int var6) {
         this.name = var1;
         this.rarity = var2;
         this.type = var3;
         this.patchId = var4;
         this.knifeId = var5;
         this.count = var6;
      }

      public String name() {
         return this.name;
      }

      public FLPVTitleScreen.Rarity rarity() {
         return this.rarity;
      }

      public String type() {
         return this.type;
      }

      public String patchId() {
         return this.patchId;
      }

      public String knifeId() {
         return this.knifeId;
      }

      public int count() {
         return this.count;
      }

      public int durationDays() {
         return this.durationDays;
      }

      public boolean equipped() {
         return this.equipped;
      }
   }

   public static enum Rarity {
      COMMON("Обычный", -5924732),
      UNCOMMON("Необычный", -11141291),
      RARE("Редкий", -11184641),
      EPIC("Эпический", -5635926),
      CLASSIFIED("Засекреченный", -43521),
      COVERT("Тайное", -43691);

      private final String label;
      private final int color;

      private Rarity(String var3, int var4) {
         this.label = var3;
         this.color = var4;
      }

      public String label() {
         return this.label;
      }

      public int color() {
         return this.color;
      }
   }

   private static final class SmokeParticle {
      float x;
      float y;
      float vx;
      float vy;
      float size;
      float alpha;
      int life;
      int maxLife;

      SmokeParticle(float var1, float var2) {
         this.respawn(var1, var2);
      }

      void respawn(float var1, float var2) {
         this.x = var1;
         this.y = var2;
         this.vx = (float)(Math.random() * 0.3F - 0.15F);
         this.vy = (float)(-(Math.random() * 0.4F + 0.1F));
         this.size = (float)(Math.random() * 80.0 + 60.0);
         this.alpha = (float)(Math.random() * 0.03F + 0.015F);
         this.maxLife = (int)(Math.random() * 200.0 + 150.0);
         this.life = this.maxLife;
      }

      void update(int var1, int var2) {
         this.x = this.x + this.vx;
         this.y = this.y + this.vy;
         this.life--;
         if (this.life <= 0 || this.y < -this.size) {
            this.respawn((float)(Math.random() * var1), var2 + 50);
         }
      }

      void render(GuiGraphics var1) {
         float var2 = (float)this.life / this.maxLife;
         float var3 = this.alpha * (var2 < 0.2F ? var2 / 0.2F : (1.0F - var2 < 0.2F ? (1.0F - var2) / 0.2F : 1.0F));
         int var4 = (int)(var3 * 255.0F) << 24 | 1183757;
         var1.fill(
            (int)(this.x - this.size / 2.0F), (int)(this.y - this.size / 2.0F), (int)(this.x + this.size / 2.0F), (int)(this.y + this.size / 2.0F), var4
         );
      }
   }
}
