package com.flpv.mixin;

import com.flpv.client.view.SightHold;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.tacz.guns.client.renderer.item.GunItemRendererWrapper"},
   remap = false,
   priority = 1500
)
public class TaczSightHoldAfterMixin {
   @Inject(
      method = {"renderFirstPerson"},
      at = {@At("HEAD")},
      remap = false,
      require = 0
   )
   private void flpv$sightHoldAfter(
      LocalPlayer var1, ItemStack var2, ItemDisplayContext var3, PoseStack var4, MultiBufferSource var5, int var6, float var7, CallbackInfo var8
   ) {
      try {
         SightHold.after(var1, var4, var7);
      } catch (Throwable var10) {
      }
   }
}
