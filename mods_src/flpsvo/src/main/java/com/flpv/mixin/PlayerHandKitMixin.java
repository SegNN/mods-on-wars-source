package com.flpv.mixin;

import com.flpv.kit.client.KitArms;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({PlayerRenderer.class})
public abstract class PlayerHandKitMixin {
   @Inject(
      method = {"renderHand", "m_117775_"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/entity/player/PlayerRenderer;setModelProperties(Lnet/minecraft/client/player/AbstractClientPlayer;)V",
         shift = Shift.AFTER
      ), @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/entity/player/PlayerRenderer;m_117818_(Lnet/minecraft/client/player/AbstractClientPlayer;)V",
         shift = Shift.AFTER
      )},
      remap = false,
      require = 0
   )
   private void flpv$noSkinSleeve(
      PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, ModelPart var5, ModelPart var6, CallbackInfo var7
   ) {
      if (KitArms.sleeved(var4)) {
         var6.visible = false;
      }
   }

   @Inject(
      method = {"renderRightHand", "m_117770_"},
      at = {@At("TAIL")},
      remap = false,
      require = 0
   )
   private void flpv$rightKit(PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, CallbackInfo var5) {
      KitArms.draw(var1, var2, var3, var4, (HumanoidModel<?>)((PlayerRenderer)(Object)this).getModel(), true);
   }

   @Inject(
      method = {"renderLeftHand", "m_117813_"},
      at = {@At("TAIL")},
      remap = false,
      require = 0
   )
   private void flpv$leftKit(PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, CallbackInfo var5) {
      KitArms.draw(var1, var2, var3, var4, (HumanoidModel<?>)((PlayerRenderer)(Object)this).getModel(), false);
   }
}
