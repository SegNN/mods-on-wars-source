package com.flpv.client.gui.reforger;

import com.flpv.client.hangar.VehiclePics;
import com.flpv.ivf.IvfFleet;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent.Opening;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

public final class TrunkScreen extends ReforgerInventoryScreen<ChestMenu> {
   private static final String KEY = "container.ivf.trunk";
   private static final int SLOTS = 27;
   private static final int COLUMNS = 6;
   private String name = "";
   private ResourceLocation picture;
   private static final int BUTTON_H = 17;
   private static final String[] BUTTONS = new String[]{"Забрать всё", "Сложить всё"};

   public TrunkScreen(ChestMenu var1, Inventory var2, Component var3) {
      super(var1, var2, var3);
      Entity var4 = vehicle(Minecraft.getInstance());
      String var5 = var4 == null ? null : IvfFleet.modelId(var4);
      if (var5 != null) {
         this.name = IvfFleet.name(var5);
         this.picture = VehiclePics.side(var5);
      }
   }

   private static Entity vehicle(Minecraft var0) {
      if (var0.hitResult instanceof EntityHitResult var1 && IvfFleet.isIvfVehicle(var1.getEntity())) {
         return var1.getEntity();
      } else {
         Entity var4 = null;

         for (Entity var3 : var0.level.getEntities(var0.player, var0.player.getBoundingBox().inflate(7.0), IvfFleet::isIvfVehicle)) {
            if (var4 == null || var3.distanceToSqr(var0.player) < var4.distanceToSqr(var0.player)) {
               var4 = var3;
            }
         }

         return var4;
      }
   }

   @Override
   protected int own(Slot var1) {
      return var1.index < 27 ? -1 - var1.index : var1.index - 18;
   }

   @Override
   protected int[] boxCell(int var1) {
      int var2 = this.getSlotSize() + this.getSlotGap();
      return new int[]{this.getLeftPanelX() + 10 + var1 % 6 * var2, this.getLeftPanelY() + 32 + var1 / 6 * var2};
   }

   @Override
   protected boolean ownThings() {
      return false;
   }

   @Override
   public boolean hasBackpackEquipped() {
      return false;
   }

   private int used() {
      int var1 = 0;

      for (int var2 = 0; var2 < 27; var2++) {
         if (((ChestMenu)this.menu).getSlot(var2).hasItem()) {
            var1++;
         }
      }

      return var1;
   }

   private int under() {
      return this.boxCell(26)[1] + this.getSlotSize() + 12;
   }

   private int pictureH() {
      return this.picture == null ? 0 : Math.round((this.getLeftPanelW() - 20) * 240.0F / 640.0F);
   }

   @Override
   protected void renderLeft(GuiGraphics var1, int var2, int var3, float var4) {
      int var5 = this.getLeftPanelX();
      int var6 = this.getLeftPanelY();
      int var7 = this.getLeftPanelW();
      int var8 = this.used();
      this.renderCustomPanel(var1, var5, var6, var7, this.getLeftPanelH(), var4);
      this.renderSectionHeader(var1, var5 + 10, var6 + 9, var7 - 20, "Багажник", var8 + " из 27", var4);

      for (int var9 = 0; var9 < 27; var9++) {
         int[] var10 = this.boxCell(var9);
         this.renderCustomSlot(var1, var10[0], var10[1], this.getSlotSize(), this.getSlotSize(), var2, var3, var4);
      }

      int var14 = var5 + 10;
      int var15 = var7 - 20;
      int var11 = this.under();
      int var12 = var8 == 27 ? -2070182 : -2307672;
      var1.fill(var14, var11, var14 + var15, var11 + 3, InventoryCards.fade(-871757560, var4));
      var1.fill(var14, var11, var14 + Math.round(var15 * var8 / 27.0F), var11 + 3, InventoryCards.fade(var12, var4));

      for (int var13 = 0; var13 < 2; var13++) {
         this.button(var1, var13, var2, var3, var4);
      }

      int var16 = this.rect(1)[1] + 17 + 12;
      if (!this.name.isEmpty() && var16 + this.pictureH() + 24 <= var6 + this.getLeftPanelH()) {
         var1.fill(var14, var16, var14 + var15, var16 + 1, InventoryCards.fade(-12963544, var4));
         InventoryCards.text(var1, InventoryCards.fit(this.name, 9.0F, var15), var14, var16 + 9, 9.0F, -923173, var4);
         if (this.picture != null) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, var4);
            RenderSystem.setShaderTexture(0, this.picture);
            RenderSystem.texParameter(3553, 10240, 9729);
            RenderSystem.texParameter(3553, 10241, 9729);
            var1.blit(this.picture, var14, var16 + 20, var15, this.pictureH(), 0.0F, 0.0F, 1, 1, 1, 1);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         }
      }
   }

   private int[] rect(int var1) {
      int var2 = this.getLeftPanelX() + 10;
      int var3 = this.getLeftPanelW() - 20;
      int var4 = (var3 - 4) / 2;
      return new int[]{var1 == 0 ? var2 : var2 + var3 - var4, this.under() + 11, var4, 17};
   }

   private boolean over(int var1, double var2, double var4) {
      int[] var6 = this.rect(var1);
      return var2 >= var6[0] && var2 < var6[0] + var6[2] && var4 >= var6[1] && var4 < var6[1] + var6[3];
   }

   private boolean works(int var1) {
      for (int var2 = var1 * 27; var2 < var1 * 27 + 27; var2++) {
         if (((ChestMenu)this.menu).getSlot(var2).hasItem()) {
            return true;
         }
      }

      return false;
   }

   private void button(GuiGraphics var1, int var2, int var3, int var4, float var5) {
      int[] var6 = this.rect(var2);
      boolean var7 = this.works(var2);
      boolean var8 = var7 && this.over(var2, var3, var4);
      this.renderCustomSlot(var1, var6[0], var6[1], var6[2], var6[3], var8 ? var3 : -1, var4, var5);
      InventoryCards.text(
         var1,
         BUTTONS[var2],
         var6[0] + (var6[2] - InventoryCards.width(BUTTONS[var2], 7.5F)) / 2.0F,
         var6[1] + (var6[3] - 5.2F) / 2.0F,
         7.5F,
         var8 ? -998837 : (var7 ? -923173 : -7108486),
         var5
      );
   }

   @Override
   public boolean mouseClicked(double var1, double var3, int var5) {
      float var6 = this.uiScale();
      if (var5 == 0 && ((ChestMenu)this.menu).getCarried().isEmpty()) {
         for (int var7 = 0; var7 < 2; var7++) {
            if (this.over(var7, var1 / var6, var3 / var6)) {
               if (this.works(var7)) {
                  this.press(var7);
               }

               return true;
            }
         }
      }

      return super.mouseClicked(var1, var3, var5);
   }

   void press(int var1) {
      if (this.minecraft != null && this.minecraft.player != null && this.minecraft.gameMode != null) {
         this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
         int var2 = var1 * 27;

         for (int var3 = var2 + 27; var2 < var3; var2++) {
            Slot var4 = ((ChestMenu)this.menu).getSlot(var2);
            if (var4.hasItem()) {
               this.minecraft.gameMode.handleInventoryMouseClick(((ChestMenu)this.menu).containerId, var2, 0, ClickType.QUICK_MOVE, this.minecraft.player);
            }
         }
      }
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT}
   )
   public static final class Opener {
      @SubscribeEvent
      public static void onOpening(Opening var0) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null
            && var0.getNewScreen() instanceof ContainerScreen var2
            && ((ChestMenu)var2.getMenu()).getRowCount() == 3
            && var2.getTitle().getContents() instanceof TranslatableContents var3
            && "container.ivf.trunk".equals(var3.getKey())) {
            var0.setNewScreen(new TrunkScreen((ChestMenu)var2.getMenu(), var1.player.getInventory(), var2.getTitle()));
         }
      }
   }
}
