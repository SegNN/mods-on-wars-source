package com.raiiiden.warborn.client.gui;

import com.raiiiden.warborn.client.patch.PatchAdjustClientState;
import com.raiiiden.warborn.client.patch.PatchArmorTypeAdjustments;
import com.raiiiden.warborn.common.item.WBArmorItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class PatchAdjustScreen extends Screen {
   private static final float STEP = 0.01F;
   private static final float SCALE_STEP = 0.005F;

   public PatchAdjustScreen() {
      super(Component.translatable("warborn.gui.patch_adjust_title"));
   }

   public static void openFromPlayer() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         String slot = "chest";
         String armorType = readArmorType(mc.player.getItemBySlot(EquipmentSlot.CHEST));
         if (armorType.isEmpty()) {
            armorType = readArmorType(mc.player.getItemBySlot(EquipmentSlot.HEAD));
            slot = "head";
         }

         PatchAdjustClientState.setActive(armorType, slot);
         mc.setScreen(new PatchAdjustScreen());
      }
   }

   private static String readArmorType(ItemStack stack) {
      return stack.getItem() instanceof WBArmorItem armorItem ? armorItem.getArmorType() : "";
   }

   protected void init() {
      this.syncActiveFromPlayer();
   }

   private void syncActiveFromPlayer() {
      if (this.minecraft != null && this.minecraft.player != null) {
         EquipmentSlot slot = "head".equals(PatchAdjustClientState.getActiveSlot()) ? EquipmentSlot.HEAD : EquipmentSlot.CHEST;
         String armorType = readArmorType(this.minecraft.player.getItemBySlot(slot));
         if (!armorType.isEmpty()) {
            PatchAdjustClientState.setActive(armorType, PatchAdjustClientState.getActiveSlot());
         }
      }
   }

   public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
      int panelW = 300;
      int panelH = 150;
      int x = 8;
      int y = 8;
      gfx.fill(x, y, x + panelW, y + panelH, -871362544);
      gfx.renderOutline(x, y, panelW, panelH, -10496);
      PatchArmorTypeAdjustments.Offset base = PatchAdjustClientState.activeBase();
      PatchAdjustClientState.LiveAdjust live = PatchAdjustClientState.activeLive();
      int ty = y + 8;
      gfx.drawString(this.font, Component.translatable("warborn.gui.patch_adjust_title"), x + 8, ty, -10496, false);
      ty += 12;
      gfx.drawString(
         this.font,
         Component.translatable("warborn.gui.patch_adjust_armor", new Object[]{PatchAdjustClientState.getActiveArmorType()}),
         x + 8,
         ty,
         16777215,
         false
      );
      ty += 10;
      gfx.drawString(
         this.font, Component.translatable("warborn.gui.patch_adjust_slot", new Object[]{PatchAdjustClientState.getActiveSlot()}), x + 8, ty, 11184810, false
      );
      ty += 12;
      gfx.drawString(this.font, this.formatLine("X", base.x() + live.dx), x + 8, ty, 5635925, false);
      ty += 10;
      gfx.drawString(this.font, this.formatLine("Y", base.y() + live.dy), x + 8, ty, 5635925, false);
      ty += 10;
      gfx.drawString(this.font, this.formatLine("Z", base.z() + live.dz), x + 8, ty, 5635925, false);
      ty += 10;
      gfx.drawString(this.font, this.formatLine("S", base.scale() + live.dscale), x + 8, ty, 5635925, false);
      ty += 12;
      gfx.drawString(this.font, Component.translatable("warborn.gui.patch_adjust_hint"), x + 8, ty, 8947848, false);
      super.render(gfx, mouseX, mouseY, partialTick);
   }

   private Component formatLine(String axis, float value) {
      return Component.literal(axis + ": " + String.format("%.3f", value));
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (keyCode == 256) {
         this.onClose();
         return true;
      } else if (keyCode == 258) {
         PatchAdjustClientState.toggleSlot();
         this.syncActiveFromPlayer();
         return true;
      } else if (keyCode == 67) {
         this.copyValuesToChat();
         return true;
      } else if (keyCode == 82) {
         PatchAdjustClientState.resetActive();
         return true;
      } else {
         boolean fine = hasShiftDown();
         float step = fine ? 0.0019999999F : 0.01F;
         float scaleStep = fine ? 9.999999E-4F : 0.005F;
         if (keyCode == 263) {
            PatchAdjustClientState.nudgeX(-step);
            return true;
         } else if (keyCode == 262) {
            PatchAdjustClientState.nudgeX(step);
            return true;
         } else if (keyCode == 265) {
            PatchAdjustClientState.nudgeY(step);
            return true;
         } else if (keyCode == 264) {
            PatchAdjustClientState.nudgeY(-step);
            return true;
         } else if (keyCode == 90) {
            PatchAdjustClientState.nudgeZ(step);
            return true;
         } else if (keyCode == 88) {
            PatchAdjustClientState.nudgeZ(-step);
            return true;
         } else if (keyCode == 44) {
            PatchAdjustClientState.nudgeScale(-scaleStep);
            return true;
         } else if (keyCode == 46) {
            PatchAdjustClientState.nudgeScale(scaleStep);
            return true;
         } else {
            return super.keyPressed(keyCode, scanCode, modifiers);
         }
      }
   }

   private void copyValuesToChat() {
      if (this.minecraft != null && this.minecraft.player != null) {
         this.minecraft.player.displayClientMessage(PatchAdjustClientState.copyComponent(), false);
      }
   }

   public boolean isPauseScreen() {
      return false;
   }
}
