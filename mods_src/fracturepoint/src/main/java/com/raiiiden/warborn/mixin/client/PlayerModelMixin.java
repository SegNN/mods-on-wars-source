package com.raiiiden.warborn.mixin.client;

import com.raiiiden.warborn.client.event.ClientKeyEvents;
import com.raiiiden.warborn.common.item.WBArmorItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({PlayerModel.class})
public abstract class PlayerModelMixin<T extends LivingEntity> {
   @Inject(
      method = {"setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V"},
      at = {@At("TAIL")}
   )
   public void warborn$injectArmAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
      if (entity instanceof Player player) {
         Minecraft mc = Minecraft.getInstance();
         if (player != mc.cameraEntity || !mc.options.getCameraType().isFirstPerson()) {
            ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
            if (helmet.is(ClientKeyEvents.HAS_TOGGLE_TAG)) {
               int animTick = player.getPersistentData().getInt("NVG_ANIM_TICK");
               if (animTick > 0) {
                  PlayerModel<?> model = (PlayerModel<?>)(Object)this;
                  if (animTick == 1) {
                     player.getPersistentData().putFloat("NVG_ANIM_START_X", model.leftArm.xRot);
                     player.getPersistentData().putFloat("NVG_ANIM_START_Y", model.leftArm.yRot);
                  }

                  float startX = player.getPersistentData().getFloat("NVG_ANIM_START_X");
                  float startY = player.getPersistentData().getFloat("NVG_ANIM_START_Y");
                  float duration = 16.0F;
                  float half = 8.0F;
                  float progress;
                  if (animTick <= half) {
                     progress = animTick / half;
                  } else {
                     progress = (16.0F - animTick) / half;
                  }

                  progress = cubicEase(progress);
                  float baseRot = helmet.getItem() instanceof WBArmorItem hi && hi.isTopOpen(helmet) ? -160.0F : -130.0F;
                  float targetX = (float)Math.toRadians(headPitch + baseRot);
                  targetX = clamp(targetX, (float)Math.toRadians(-220.0), (float)Math.toRadians(130.0));
                  float newX = startX + (targetX - startX) * progress;
                  float maxSway = 30.0F;
                  float targetY = (float)Math.toRadians(netHeadYaw * 0.5F);
                  targetY = clamp(targetY, (float)Math.toRadians(-maxSway), (float)Math.toRadians(maxSway));
                  float newY = startY + (targetY - startY) * progress;
                  float newZ = 0.0F;
                  model.leftArm.xRot = newX;
                  model.leftArm.yRot = newY;
                  model.leftArm.zRot = newZ;
                  model.leftSleeve.xRot = newX;
                  model.leftSleeve.yRot = newY;
                  model.leftSleeve.zRot = newZ;
               }
            }
         }
      }
   }

   private static float clamp(float value, float min, float max) {
      return Math.max(min, Math.min(max, value));
   }

   private static float cubicEase(float t) {
      return t * t * (3.0F - 2.0F * t);
   }
}
