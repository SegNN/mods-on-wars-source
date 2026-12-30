package com.raiiiden.warborn.client.screen;

import com.raiiiden.warborn.common.object.BackpackMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class BackpackScreen extends AbstractContainerScreen<BackpackMenu> {
   private static final ResourceLocation BACKPACK_TEXTURE = new ResourceLocation("minecraft", "textures/gui/container/shulker_box.png");

   public BackpackScreen(BackpackMenu menu, Inventory playerInventory, Component title) {
      super(menu, playerInventory, title);
      this.imageWidth = 176;
      this.imageHeight = 222;
      this.inventoryLabelY = this.imageHeight - 150;
   }

   public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(guiGraphics);
      int slotSize = 18;
      int startX = (this.width - this.imageWidth) / 2 + 10;
      int startY = (this.height - this.imageHeight) / 2 + 20;

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            int x = startX + col * slotSize;
            int y = startY + row * slotSize;
            guiGraphics.fill(x, y, x + slotSize, y + slotSize, -11184811);
         }
      }

      super.render(guiGraphics, mouseX, mouseY, partialTick);
      this.renderTooltip(guiGraphics, mouseX, mouseY);
   }

   protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
      int i = (this.width - this.imageWidth) / 2;
      int j = (this.height - this.imageHeight) / 2;
      guiGraphics.blit(BACKPACK_TEXTURE, i, j, 0, 0, this.imageWidth, 180);
   }
}
