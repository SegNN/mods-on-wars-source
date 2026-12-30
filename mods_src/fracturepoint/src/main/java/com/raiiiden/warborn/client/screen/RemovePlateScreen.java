package com.raiiiden.warborn.client.screen;

import com.raiiiden.warborn.common.item.ArmorPlateItem;
import com.raiiiden.warborn.common.network.ModNetworking;
import com.raiiiden.warborn.common.object.capability.PlateHolderCapability;
import com.raiiiden.warborn.common.object.capability.PlateHolderProvider;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.LazyOptional;

public class RemovePlateScreen extends Screen {
   public RemovePlateScreen() {
      super(Component.literal("Remove Plates"));
   }

   protected void init() {
      int centerX = this.width / 2;
      int centerY = this.height / 2;
      this.addRenderableWidget(
         Button.builder(Component.literal("Remove Front Plate"), btn -> this.tryRemove(true)).bounds(centerX - 75, centerY - 20, 150, 20).build()
      );
      this.addRenderableWidget(
         Button.builder(Component.literal("Remove Back Plate"), btn -> this.tryRemove(false)).bounds(centerX - 75, centerY + 10, 150, 20).build()
      );
   }

   private void tryRemove(boolean front) {
      Player player = this.minecraft.player;
      if (player != null) {
         ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
         if (!chest.isEmpty() && ArmorPlateItem.isPlateCompatible(chest)) {
            boolean canRemove = false;
            LazyOptional<PlateHolderCapability> capOpt = chest.getCapability(PlateHolderProvider.CAP);
            if (capOpt.isPresent()) {
               PlateHolderCapability cap = (PlateHolderCapability)capOpt.orElse(null);
               if (cap != null) {
                  if (front && cap.hasFrontPlate()) {
                     canRemove = true;
                  } else if (!front && cap.hasBackPlate()) {
                     canRemove = true;
                  }
               }
            }

            if (!canRemove) {
               String plateType = front ? "front" : "back";
               player.displayClientMessage(Component.literal("No " + plateType + " plate to remove."), true);
            } else {
               ModNetworking.sendRemovePlatePacket(front);
               this.onClose();
            }
         } else {
            player.displayClientMessage(Component.literal("You must wear a compatible chestplate."), true);
         }
      }
   }

   public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
      this.renderBackground(graphics);
      super.render(graphics, mouseX, mouseY, partialTicks);
      graphics.drawCenteredString(this.font, "Plate Removal", this.width / 2, this.height / 2 - 40, 16777215);
   }

   public boolean isPauseScreen() {
      return false;
   }
}
