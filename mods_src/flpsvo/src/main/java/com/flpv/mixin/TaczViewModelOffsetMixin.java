package com.flpv.mixin;

import com.flpv.client.FLPVViewModelOffset;
import com.flpv.client.view.ArmaGunHands;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.client.model.BedrockGunModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.tacz.guns.client.event.FirstPersonRenderGunEvent"},
   remap = false
)
public class TaczViewModelOffsetMixin {
   @Inject(
      method = {"applyFirstPersonGunTransform"},
      at = {@At("TAIL")},
      remap = false,
      require = 0
   )
   private static void flpv$viewModelOffset(LocalPlayer var0, ItemStack var1, PoseStack var2, BedrockGunModel var3, float var4, CallbackInfo var5) {
      try {
         FLPVViewModelOffset.apply(var0, var2, var4);
      } catch (Throwable var7) {
      }
   }

   @Inject(
      method = {"applyFirstPersonGunTransform"},
      at = {@At("HEAD")},
      remap = false,
      require = 0
   )
   private static void flpv$steadyAfterReload(LocalPlayer var0, ItemStack var1, PoseStack var2, BedrockGunModel var3, float var4, CallbackInfo var5) {
      try {
         ArmaGunHands.steadyAfterReload(var0, var3, var4);
      } catch (Throwable var7) {
      }
   }
}
