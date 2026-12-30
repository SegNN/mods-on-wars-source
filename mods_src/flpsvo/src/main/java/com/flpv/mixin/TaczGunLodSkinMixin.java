package com.flpv.mixin;

import com.flpv.client.gunskin.GunSkinRender;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.util.RenderDistance;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.tacz.guns.client.renderer.item.GunItemRendererWrapper"},
   remap = false
)
public abstract class TaczGunLodSkinMixin {
   @Unique
   private static boolean flpv$skinned;

   @Inject(
      method = {"m_108829_"},
      at = {@At("HEAD")},
      remap = false,
      require = 0
   )
   private void flpv$noteSkin(ItemStack var1, ItemDisplayContext var2, PoseStack var3, MultiBufferSource var4, int var5, int var6, CallbackInfo var7) {
      flpv$skinned = GunSkinRender.skinNear(var1, var2, var3);
   }

   @Inject(
      method = {"m_108829_"},
      at = {@At("RETURN")},
      remap = false,
      require = 0
   )
   private void flpv$forgetSkin(ItemStack var1, ItemDisplayContext var2, PoseStack var3, MultiBufferSource var4, int var5, int var6, CallbackInfo var7) {
      flpv$skinned = false;
   }

   @Redirect(
      method = {"lambda$renderByItem$6"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/tacz/guns/util/RenderDistance;inRenderHighPolyModelDistance(Lcom/mojang/blaze3d/vertex/PoseStack;)Z"
      ),
      remap = false,
      require = 0
   )
   private static boolean flpv$fullModelForSkin(PoseStack var0) {
      return flpv$skinned || RenderDistance.inRenderHighPolyModelDistance(var0);
   }
}
