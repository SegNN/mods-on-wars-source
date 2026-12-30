package com.flpv.mixin;

import com.flpv.client.view.FpBody;
import com.flpv.kit.KitData;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({HumanoidArmorLayer.class})
public abstract class FpArmorLayerMixin {
   @Inject(
      method = {"renderArmorPiece", "m_117118_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$noHelmet(PoseStack var1, MultiBufferSource var2, LivingEntity var3, EquipmentSlot var4, int var5, HumanoidModel<?> var6, CallbackInfo var7) {
      if (var4 == EquipmentSlot.HEAD && (FpBody.ownEyes(var3) || KitData.covered(var3.getItemBySlot(var4)))) {
         var7.cancel();
      }
   }

   @Inject(
      method = {"setPartVisibility", "m_117125_"},
      at = {@At("TAIL")},
      remap = false,
      require = 0
   )
   private void flpv$noSleeves(HumanoidModel<?> var1, EquipmentSlot var2, CallbackInfo var3) {
      if (FpBody.drawing()) {
         var1.head.visible = var1.hat.visible = false;
         if (FpBody.armHidden(true)) {
            var1.rightArm.visible = false;
         }

         if (FpBody.armHidden(false)) {
            var1.leftArm.visible = false;
         }
      }
   }
}
