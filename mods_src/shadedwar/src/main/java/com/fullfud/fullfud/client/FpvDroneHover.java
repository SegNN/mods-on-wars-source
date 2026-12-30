package com.fullfud.fullfud.client;

import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.common.item.FpvBatteryItem;
import com.fullfud.fullfud.common.item.FpvControllerItem;
import com.fullfud.fullfud.common.item.FpvGogglesItem;
import com.fullfud.fullfud.common.item.FpvThermalCameraItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderGuiEvent.Post;

@OnlyIn(Dist.CLIENT)
public final class FpvDroneHover {
   private FpvDroneHover() {
   }

   public static FpvDroneHover.Action action(FpvDroneEntity drone) {
      Minecraft minecraft = Minecraft.getInstance();
      if (drone != null
         && minecraft.player != null
         && minecraft.getCameraEntity() == minecraft.player
         && !FpvGogglesFeed.wearingGoggles(minecraft)
         && minecraft.hitResult instanceof EntityHitResult hit
         && hit.getEntity() == drone) {
         ItemStack held = minecraft.player.getMainHandItem();
         if (held.isEmpty()) {
            return !minecraft.player.isShiftKeyDown() && !drone.isArmed() && drone.hasBattery() ? FpvDroneHover.Action.REMOVE_BATTERY : FpvDroneHover.Action.NONE;
         } else if (held.getItem() instanceof FpvBatteryItem) {
            return drone.hasBattery() ? FpvDroneHover.Action.NONE : FpvDroneHover.Action.INSERT_BATTERY;
         } else if (held.getItem() instanceof FpvGogglesItem) {
            return FpvDroneHover.Action.LINK_GOGGLES;
         } else if (held.getItem() instanceof FpvControllerItem) {
            return FpvDroneHover.Action.LINK_CONTROLLER;
         } else {
            return held.getItem() instanceof FpvThermalCameraItem && !drone.hasThermalCamera() ? FpvDroneHover.Action.FIT_THERMAL : FpvDroneHover.Action.NONE;
         }
      } else {
         return FpvDroneHover.Action.NONE;
      }
   }

   public static int highlightOverlay(float partialTick) {
      return OverlayTexture.pack(OverlayTexture.u(0.25F + 0.45F * pulse(partialTick)), OverlayTexture.v(false));
   }

   public static int ghostOverlay(float partialTick) {
      return OverlayTexture.pack(OverlayTexture.u(0.8F + 0.2F * pulse(partialTick)), OverlayTexture.v(false));
   }

   private static float pulse(float partialTick) {
      Minecraft minecraft = Minecraft.getInstance();
      float time = (float)(minecraft.level != null ? minecraft.level.getGameTime() : 0L) + partialTick;
      return 0.5F + 0.5F * Mth.sin(time * 0.35F);
   }

   static void onRenderGui(Post event) {
      Minecraft minecraft = Minecraft.getInstance();
      if (!minecraft.options.hideGui
         && minecraft.screen == null
         && minecraft.hitResult instanceof EntityHitResult hit
         && hit.getEntity() instanceof FpvDroneEntity drone) {
         FpvDroneHover.Action action = action(drone);
         if (action != FpvDroneHover.Action.NONE) {
            Component text = action == FpvDroneHover.Action.REMOVE_BATTERY
               ? Component.translatable(action.key, new Object[]{Math.round(drone.getBatteryCharge() * 100.0F)})
               : Component.translatable(action.key);
            GuiGraphics graphics = event.getGuiGraphics();
            int x = graphics.guiWidth() / 2;
            int y = graphics.guiHeight() / 2 + 12;
            graphics.drawCenteredString(minecraft.font, text, x, y, -858464);
         }
      }
   }

   public static enum Action {
      NONE(null),
      REMOVE_BATTERY("hint.fullfud.fpv.remove_battery"),
      INSERT_BATTERY("hint.fullfud.fpv.insert_battery"),
      LINK_GOGGLES("hint.fullfud.fpv.link_goggles"),
      LINK_CONTROLLER("hint.fullfud.fpv.link_controller"),
      FIT_THERMAL("hint.fullfud.fpv.fit_thermal");

      private final String key;

      private Action(String key) {
         this.key = key;
      }

      public boolean highlightsPack() {
         return this == REMOVE_BATTERY || this == INSERT_BATTERY;
      }
   }
}
